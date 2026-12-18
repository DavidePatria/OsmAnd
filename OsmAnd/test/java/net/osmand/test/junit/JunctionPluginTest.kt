package net.osmand.test.junit

import android.os.SystemClock
import android.view.View
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import net.osmand.plus.OsmandApplication
import net.osmand.plus.R
import net.osmand.plus.activities.MapActivity
import net.osmand.plus.plugins.PluginsHelper
import net.osmand.plus.plugins.junction.JunctionPlugin
import net.osmand.plus.plugins.junction.JunctionSnapshotProvider
import net.osmand.plus.settings.fragments.BaseSettingsFragment
import net.osmand.plus.settings.fragments.SettingsScreenType
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.*
import org.junit.Assume.assumeFalse
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** Exercises real plugin dispatch and provider ownership without replacing a user's route. */
@RunWith(AndroidJUnit4::class)
class JunctionPluginTest {

	private val instrumentation = InstrumentationRegistry.getInstrumentation()
	private lateinit var app: OsmandApplication
	private lateinit var plugin: JunctionPlugin
	private var initiallyEnabled = false

	@Before
	fun prepare() {
		app = instrumentation.targetContext.applicationContext as OsmandApplication
		val deadline = SystemClock.elapsedRealtime() + 60_000
		while (app.isApplicationInitializing && SystemClock.elapsedRealtime() < deadline) {
			SystemClock.sleep(100)
		}
		assertFalse("Application initialization timed out", app.isApplicationInitializing)
		assumeFalse("Run on an idle development app", app.routingHelper.isFollowingMode)
		plugin = checkNotNull(PluginsHelper.getPlugin(JunctionPlugin::class.java))
		initiallyEnabled = plugin.isEnabled
	}

	@After
	fun restore() {
		if (::plugin.isInitialized) setEnabled(initiallyEnabled)
	}

	@Test
	fun disabledPluginOmitsSnapshot() {
		setEnabled(false)
		repeat(3) {
			assertNull(PluginsHelper.getNavigationSnapshot())
			assertNull(plugin.getNavigationSnapshot())
		}
	}

	@Test
	fun enabledPluginUsesExistingWrapperAndReenableStartsFreshSession() {
		setEnabled(true)
		val first = checkNotNull(PluginsHelper.getNavigationSnapshot())
		assertEquals(1, first.getInt("version"))
		assertTrue(first.containsKey("capturedElapsedMs"))
		assertTrue(first.containsKey("exportAgeMs"))
		assertFalse(first.containsKey("mapRouteE6"))
		val firstScene = JSONObject(checkNotNull(first.getString("sceneJson")))
		setEnabled(false)
		assertNull(PluginsHelper.getNavigationSnapshot())
		setEnabled(true)
		val second = checkNotNull(PluginsHelper.getNavigationSnapshot())
		val secondScene = JSONObject(checkNotNull(second.getString("sceneJson")))
		assertNotEquals(firstScene.getString("session"), secondScene.getString("session"))
	}

	@Test
	fun closedProviderCannotResumeOnMainOrBinderThread() {
		lateinit var provider: JunctionSnapshotProvider
		instrumentation.runOnMainSync {
			provider = JunctionSnapshotProvider(app)
			assertNotNull(provider.snapshot())
			provider.close()
			provider.close()
			assertNull(provider.snapshot())
		}
		assertNull(provider.snapshot())
	}

	@Test
	fun existingPerProfileStartupChoiceSurvivesDisableAndReenable() {
		val mode = app.routingHelper.appMode
		val original = plugin.autoStart.getModeValue(mode)
		val originalOpen = plugin.autoOpenWatch.getModeValue(mode)
		try {
			plugin.autoStart.setModeValue(mode, !original)
			plugin.autoOpenWatch.setModeValue(mode, !originalOpen)
			setEnabled(false)
			setEnabled(true)
			assertEquals(!original, plugin.autoStart.getModeValue(mode))
			assertEquals(!originalOpen, plugin.autoOpenWatch.getModeValue(mode))
		} finally {
			plugin.autoStart.setModeValue(mode, original)
			plugin.autoOpenWatch.setModeValue(mode, originalOpen)
		}
	}

	@Test
	fun pluginSettingsEditTheExistingProfilePreference() {
		setEnabled(true)
		val mode = app.settings.APPLICATION_MODE.get()
		val original = plugin.autoStart.getModeValue(mode)
		val originalOpen = plugin.autoOpenWatch.getModeValue(mode)
		try {
			ActivityScenario.launch(MapActivity::class.java).use { scenario ->
				scenario.onActivity { activity ->
					assertTrue(BaseSettingsFragment.showInstance(activity, SettingsScreenType.JUNCTION_SETTINGS))
				}
				instrumentation.waitForIdleSync()
				scenario.onActivity { activity ->
					val fragment = checkNotNull(activity.supportFragmentManager
						.findFragmentByTag(SettingsScreenType.JUNCTION_SETTINGS.fragmentName))
					val row = fragment.requireView().findViewById<View>(R.id.junction_auto_start_row)
					assertTrue(row.isShown)
					val connect = fragment.requireView().findViewById<View>(R.id.junction_connect_row)
					assertTrue(connect.isShown)
					assertEquals(View.GONE, connect.findViewById<View>(R.id.switch_widget).visibility)
					assertTrue(row.performClick())
					assertEquals(!original, plugin.autoStart.getModeValue(mode))
					val openRow = fragment.requireView().findViewById<View>(R.id.junction_open_watch_row)
					assertTrue(openRow.isShown)
					assertTrue(openRow.performClick())
					assertEquals(!originalOpen, plugin.autoOpenWatch.getModeValue(mode))
				}
				if (InstrumentationRegistry.getArguments().getString("junctionScreenshot") == "true") {
					// Capture after the fragment's enter transition has settled.
					SystemClock.sleep(600)
					instrumentation.waitForIdleSync()
					val screenshot = checkNotNull(instrumentation.uiAutomation.takeScreenshot())
					val file = checkNotNull(app.getExternalFilesDir(null)).resolve("junction-plugin-settings.png")
					file.outputStream().use { screenshot.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
					screenshot.recycle()
				}
			}
		} finally {
			plugin.autoStart.setModeValue(mode, original)
			plugin.autoOpenWatch.setModeValue(mode, originalOpen)
		}
	}

	private fun setEnabled(enabled: Boolean) {
		instrumentation.runOnMainSync {
			assertTrue(PluginsHelper.enablePlugin(null, app, plugin, enabled))
		}
	}
}
