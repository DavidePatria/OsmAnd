package net.osmand.plus.plugins.junction

import android.app.PendingIntent
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.Parcel
import android.os.ResultReceiver
import androidx.appcompat.app.AlertDialog
import androidx.lifecycle.Lifecycle
import net.osmand.PlatformUtil
import net.osmand.plus.BuildConfig
import net.osmand.plus.OsmandApplication
import net.osmand.plus.R
import java.util.UUID

/** Optional foreground handoff only. Garmin transport stays in the separate APK. */
class JunctionCompanionStarter {
    private val main = Handler(Looper.getMainLooper())
    private var prompt: AlertDialog? = null
    private var attempt: String? = null
    private var cancellation: PendingIntent? = null
    private var handoffDeadline: Runnable? = null
    private var pendingFailure: Pair<Int, Boolean>? = null

    fun dismissPrompt(app: OsmandApplication) {
        app.runInUIThread { reset() }
    }

    private fun reset() {
        attempt = null
        pendingFailure = null
        handoffDeadline?.let { main.removeCallbacks(it) }
        handoffDeadline = null
        try { cancellation?.send() } catch (_: PendingIntent.CanceledException) { }
        cancellation = null
        prompt?.dismiss()
        prompt = null
    }

    fun onNavigationStarted(app: OsmandApplication, plugin: JunctionPlugin) {
        app.runInUIThread {
            reset()
            if (plugin.autoStart.getModeValue(app.routingHelper.appMode)) connect(app, plugin)
        }
    }

    fun onNavigationStopped(app: OsmandApplication) {
        val stoppedAttempt = attempt
        main.post {
            // Native arrival clears following before marking the route finished in the same
            // routing transaction. Observe after it completes, rather than cutting off arrival.
            val helper = app.routingHelper
            val state = synchronized(helper) { helper.isFollowingMode to helper.isRouteWasFinished }
            if (attempt != stoppedAttempt || state.first) return@post
            if (state.second) {
                prompt?.dismiss()
                // An open watch may keep displaying native arrival; silence still expires in
                // the bridge. Cancellation, pause, plugin disable and a new start stop it.
            } else reset()
        }
    }

    fun onMapResumed(app: OsmandApplication, plugin: JunctionPlugin) {
        // Let Android finish resuming after the transparent handoff or permission screen.
        main.post { showPendingFailure(app, plugin) }
    }

    fun onMapDestroyed() {
        prompt?.dismiss()
        prompt = null
    }

    /** Also available from plugin settings, so timeout retry never requires the bridge screen. */
    fun connect(app: OsmandApplication, plugin: JunctionPlugin) {
        if (app.packageName != "net.osmand.plus.junction") return
        app.runInUIThread {
            if (!plugin.isEnabled) return@runInUIThread
            if (!app.routingHelper.isFollowingMode) {
                app.showToastMessage(R.string.junction_companion_navigation_required)
                return@runInUIThread
            }
            val activity = app.osmandMap.mapView.mapActivity
            if (activity == null || !activity.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) return@runInUIThread
            reset()
            if (plugin.autoOpenWatch.getModeValue(app.routingHelper.appMode)) {
                start(app, plugin, false)
                return@runInUIThread
            }
            val dialog = AlertDialog.Builder(activity)
                .setTitle(R.string.junction_companion_prompt_title)
                .setMessage(R.string.junction_companion_prompt_message)
                .setPositiveButton(R.string.junction_companion_go) { _, _ -> start(app, plugin, false) }
                .setNegativeButton(R.string.shared_string_cancel, null)
                .create()
            show(dialog)
        }
    }

    private fun start(app: OsmandApplication, plugin: JunctionPlugin, setup: Boolean) {
        val activity = app.osmandMap.mapView.mapActivity ?: return
        if (!plugin.isEnabled || !app.routingHelper.isFollowingMode ||
            !activity.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) return
        reset()
        val target = if (setup) SETUP_ACTIVITY else START_ACTIVITY
        val bridge = listOfNotNull(
            if (BuildConfig.DEBUG) TEST_BRIDGE else null,
            if (BuildConfig.DEBUG) DIAGNOSTIC_BRIDGE else null,
            BRIDGE
        )
            .firstOrNull {
                // Intent.resolveActivity returns an explicit component even when it is absent.
                val info = app.packageManager.resolveActivity(Intent().setClassName(it, target), 0)?.activityInfo
                info?.packageName == it && info.name == target && info.enabled && info.exported &&
                    info.applicationInfo.enabled
            }
        if (bridge == null) {
            app.showToastMessage(R.string.junction_companion_start_manually)
            return
        }
        val session = UUID.randomUUID().toString().replace("-", "")
        attempt = session
        val receiver = object : ResultReceiver(main) {
            @Suppress("DEPRECATION")
            override fun onReceiveResult(code: Int, data: Bundle?) {
                val stop = data?.getParcelable<PendingIntent>(CANCEL)
                val helper = app.routingHelper
                val navigationActive = synchronized(helper) { helper.isFollowingMode || helper.isRouteWasFinished }
                if (attempt != session || !plugin.isEnabled || !navigationActive) {
                    try { stop?.send() } catch (_: PendingIntent.CanceledException) { }
                    return
                }
                when (code) {
                    1 -> {
                        cancellation = stop
                        handoffDeadline?.let { main.removeCallbacks(it) }
                        handoffDeadline = Runnable {
                            if (attempt == session) failure(app, plugin, R.string.junction_companion_timeout, false)
                        }.also { main.postDelayed(it, 35_000) }
                    }
                    2 -> {
                        handoffDeadline?.let { main.removeCallbacks(it) }
                        handoffDeadline = null
                        prompt?.dismiss()
                        app.showToastMessage(R.string.junction_companion_ready)
                    }
                    3 -> failure(app, plugin, R.string.junction_companion_timeout, false)
                    4 -> {
                        if (setup) {
                            // Keep the explicit setup screen usable while the user chooses a watch.
                            handoffDeadline?.let { main.removeCallbacks(it) }
                            handoffDeadline = null
                            prompt?.dismiss()
                        } else failure(app, plugin, R.string.junction_companion_setup_required, true)
                    }
                    5 -> failure(app, plugin, R.string.junction_companion_failed, false)
                    6 -> reset()
                    7 -> {
                        reset()
                        app.showToastMessage(R.string.junction_companion_busy)
                    }
                }
            }
        }
        // Send the platform receiver, not this app's anonymous Parcelable subclass.
        // The bridge must be able to unmarshal it without loading OsmAnd classes.
        val parcel = Parcel.obtain()
        val remoteReceiver = try {
            receiver.writeToParcel(parcel, 0)
            parcel.setDataPosition(0)
            ResultReceiver.CREATOR.createFromParcel(parcel)
        } finally {
            parcel.recycle()
        }
        show(AlertDialog.Builder(activity)
            .setTitle(R.string.junction_plugin_name)
            .setMessage(R.string.junction_companion_connecting)
            .setNegativeButton(R.string.shared_string_cancel) { _, _ -> reset() }
            .setOnCancelListener { reset() }
            .create())
        // Only a missing handoff acknowledgement uses this guard; the bridge owns its 30s limit.
        if (!setup) {
            handoffDeadline = Runnable {
                if (attempt == session) failure(app, plugin, R.string.junction_companion_failed, false)
            }.also { main.postDelayed(it, 10_000) }
        }
        try {
            // For-result supplies Android's authenticated callingPackage to the bridge.
            activity.startActivityForResult(Intent().setClassName(bridge, target)
                .putExtra(SESSION, session).putExtra(FEEDBACK, remoteReceiver)
                .putExtra(OPEN_WATCH, plugin.autoOpenWatch.getModeValue(app.routingHelper.appMode)), 61580)
        } catch (error: Exception) {
            LOG.warn("Junction companion could not start", error)
            failure(app, plugin, R.string.junction_companion_failed, false)
        }
    }

    private fun failure(app: OsmandApplication, plugin: JunctionPlugin, message: Int, setup: Boolean) {
        reset()
        pendingFailure = message to setup
        showPendingFailure(app, plugin)
    }

    private fun showPendingFailure(app: OsmandApplication, plugin: JunctionPlugin) {
        val (message, setup) = pendingFailure ?: return
        val activity = app.osmandMap.mapView.mapActivity ?: return
        if (!plugin.isEnabled || !app.routingHelper.isFollowingMode ||
            !activity.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) return
        pendingFailure = null
        show(AlertDialog.Builder(activity)
            .setTitle(R.string.junction_plugin_name)
            .setMessage(message)
            .setPositiveButton(if (setup) R.string.junction_companion_setup else R.string.retry) { _, _ ->
                start(app, plugin, setup)
            }
            .setNegativeButton(R.string.shared_string_cancel, null)
            .create())
    }

    private fun show(dialog: AlertDialog) {
        prompt = dialog
        dialog.setOnDismissListener { if (prompt === dialog) prompt = null }
        dialog.show()
    }

    companion object {
        private const val BRIDGE = "net.osmand.junction.bridge.debug"
        private const val TEST_BRIDGE = "net.osmand.junction.bridge.physicaltest"
        private const val DIAGNOSTIC_BRIDGE = "net.osmand.junction.bridge.diagnostics"
        private const val START_ACTIVITY = "net.osmand.junction.bridge.StandaloneStartActivity"
        private const val SETUP_ACTIVITY = "net.osmand.junction.bridge.NavigationActivity"
        private const val SESSION = "junction_standalone_session"
        private const val FEEDBACK = "junction_standalone_feedback"
        private const val CANCEL = "junction_standalone_cancel"
        private const val OPEN_WATCH = "junction_standalone_open_watch"
        private val LOG = PlatformUtil.getLog(JunctionCompanionStarter::class.java)
    }
}
