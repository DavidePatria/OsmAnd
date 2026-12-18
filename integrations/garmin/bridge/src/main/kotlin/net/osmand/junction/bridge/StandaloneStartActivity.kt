package net.osmand.junction.bridge

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle

/** Transparent, authenticated foreground handoff after OsmAnd's explicit Go action. */
class StandaloneStartActivity : Activity() {
    private var dispatched = false

    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        if (callingPackage != NavigationService.OSMAND || StandaloneStart.session(intent) == null ||
            StandaloneStart.feedback(intent) == null || state != null) finish()
    }

    override fun onResume() {
        super.onResume()
        if (isFinishing || dispatched) return
        dispatched = true
        val feedback = StandaloneStart.feedback(intent) ?: return finish()
        if (Build.VERSION.SDK_INT >= 31 &&
            checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED) {
            feedback.send(StandaloneStart.SETUP_REQUIRED, null)
            finish()
            return
        }
        try {
            val start = Intent(this, NavigationService::class.java)
                .putExtra(StandaloneStart.SESSION, StandaloneStart.session(intent))
                .putExtra(StandaloneStart.FEEDBACK, feedback)
                .putExtra(StandaloneStart.OPEN_WATCH, intent.getBooleanExtra(StandaloneStart.OPEN_WATCH, false))
            // Existing opt-in desk transport remains debug-only.
            if (BuildConfig.DEBUG && getSharedPreferences(NavigationService.PREFS, MODE_PRIVATE)
                    .getBoolean("deskTethered", false)) start.putExtra("transport", "tethered")
            if (Build.VERSION.SDK_INT >= 26) startForegroundService(start) else startService(start)
        } catch (_: Exception) {
            feedback.send(StandaloneStart.FAILED, null)
        }
        finish()
    }
}
