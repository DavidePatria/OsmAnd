package net.osmand.plus.plugins.junction

import android.app.Activity
import android.os.Bundle
import net.osmand.plus.OsmandApplication
import net.osmand.plus.R
import net.osmand.plus.activities.MapActivity
import net.osmand.plus.plugins.OsmandPlugin
import net.osmand.plus.settings.fragments.SettingsScreenType

/** Owns the optional exporter and launcher. Garmin transport remains in the companion APK. */
class JunctionPlugin(app: OsmandApplication) : OsmandPlugin(app) {

	val autoStart = registerBooleanPreference("junction_auto_start", false).makeProfile().cache()
	val autoOpenWatch = registerBooleanPreference("junction_auto_open_watch", false).makeProfile().cache()
	private val starter = JunctionCompanionStarter()
	private val providerLock = Any()
	private var acceptingSnapshots = false
	private var provider: JunctionSnapshotProvider? = null

	override fun getId(): String = ID

	override fun getName(): String = app.getString(R.string.junction_plugin_name)

	override fun getDescription(linksEnabled: Boolean): CharSequence =
		app.getString(R.string.junction_plugin_description)

	override fun getSettingsScreenType(): SettingsScreenType = SettingsScreenType.JUNCTION_SETTINGS

	override fun init(app: OsmandApplication, activity: Activity?): Boolean {
		if (!super.init(app, activity)) return false
		synchronized(providerLock) { acceptingSnapshots = true }
		return true
	}

	override fun disable(app: OsmandApplication) {
		val previous = synchronized(providerLock) {
			acceptingSnapshots = false
			provider.also { provider = null }
		}
		previous?.close()
		starter.dismissPrompt(app)
		super.disable(app)
	}

	override fun onFollowingModeChanged(following: Boolean) {
		if (following) starter.onNavigationStarted(app, this) else starter.onNavigationStopped(app)
	}

	fun connectToWatch() = starter.connect(app, this)

	override fun mapActivityResume(activity: MapActivity) = starter.onMapResumed(app, this)

	override fun mapActivityDestroy(activity: MapActivity) = starter.onMapDestroyed()

	override fun getNavigationSnapshot(): Bundle? {
		val current = synchronized(providerLock) {
			if (!acceptingSnapshots) return null
			provider ?: JunctionSnapshotProvider(app).also { provider = it }
		}
		// Never hold providerLock while the Binder thread waits for the UI observation.
		val snapshot = current.snapshot() ?: Bundle().apply {
			putInt("version", 1)
			putString("status", "unavailable")
		}
		return synchronized(providerLock) {
			if (acceptingSnapshots && provider === current) snapshot else null
		}
	}

	companion object {
		const val ID = "osmand.junction"
	}
}
