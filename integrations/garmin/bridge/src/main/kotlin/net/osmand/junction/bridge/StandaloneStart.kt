package net.osmand.junction.bridge

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.ResultReceiver

/** Small v1 startup contract. The receiver is a caller-supplied, per-attempt capability. */
internal object StandaloneStart {
    const val SESSION = "junction_standalone_session"
    const val FEEDBACK = "junction_standalone_feedback"
    const val CANCEL = "junction_standalone_cancel"
    const val OPEN_WATCH = "junction_standalone_open_watch"
    const val ACCEPTED = 1
    const val READY = 2
    const val TIMED_OUT = 3
    const val SETUP_REQUIRED = 4
    const val FAILED = 5
    const val STOPPED = 6
    const val BUSY = 7

    fun session(intent: Intent): String? = intent.getStringExtra(SESSION)
        ?.takeIf { it.matches(Regex("[a-f0-9]{32}")) }

    @Suppress("DEPRECATION")
    fun feedback(intent: Intent): ResultReceiver? = intent.getParcelableExtra(FEEDBACK)

    fun accepted(context: Context, session: String): Bundle = Bundle().apply {
        val intent = Intent(context, StandaloneStopReceiver::class.java)
            .setData(Uri.parse("junction-session:$session")).putExtra(SESSION, session)
        putParcelable(CANCEL, PendingIntent.getBroadcast(context, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE))
    }
}

/** Cancels only the matching automatic attempt; never starts a stopped service. */
class StandaloneStopReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val session = StandaloneStart.session(intent) ?: return
        val prefs = context.getSharedPreferences(NavigationService.PREFS, Context.MODE_PRIVATE)
        if (prefs.getString(StandaloneStart.SESSION, null) == session) {
            context.stopService(Intent(context, NavigationService::class.java))
        }
    }
}
