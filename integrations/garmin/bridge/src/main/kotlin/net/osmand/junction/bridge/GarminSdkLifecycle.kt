package net.osmand.junction.bridge

import android.content.Context
import com.garmin.android.connectiq.ConnectIQ

/** Keeps only the opt-in debug ADB transport alive between bounded navigation sessions. */
internal object GarminSdkLifecycle {
    private var retained: ConnectIQ? = null
    private var owner: Any? = null
    private var listener: ConnectIQ.ConnectIQListener? = null
    private var ready = false
    private var error: ConnectIQ.IQSdkErrorStatus? = null

    fun checkTransport(tethered: Boolean) {
        // Switching the SDK singleton also shuts it down. End the debug process before
        // switching to wireless, so no live ADB thread can call a cleared SDK receiver.
        check(retained == null || tethered) { "Restart the debug app before switching from ADB to wireless" }
    }

    fun initialize(sdk: ConnectIQ, context: Context, tethered: Boolean,
                   client: Any, callback: ConnectIQ.ConnectIQListener) {
        if (!BuildConfig.DEBUG || !tethered) {
            sdk.initialize(context, false, callback)
            return
        }
        check(owner == null || owner === client) { "Another debug SDK client is active" }
        owner = client
        listener = callback
        if (retained === sdk) {
            if (ready) callback.onSdkReady()
            error?.let { callback.onInitializeError(it) }
            return
        }
        retained = sdk
        // SDK 2.4.0 shutdown clears its receiver but leaves the ADB server thread alive.
        // A later socket callback then dereferences null. Keep one application-owned
        // receiver; release all navigation listeners/work when their session ends.
        sdk.initialize(context.applicationContext, false, object : ConnectIQ.ConnectIQListener {
            override fun onSdkReady() {
                ready = true
                error = null
                listener?.onSdkReady()
            }
            override fun onInitializeError(status: ConnectIQ.IQSdkErrorStatus) {
                ready = false
                error = status
                listener?.onInitializeError(status)
            }
            override fun onSdkShutDown() {
                ready = false
                retained = null
                listener?.onSdkShutDown()
            }
        })
    }

    fun release(sdk: ConnectIQ, context: Context, tethered: Boolean, client: Any) {
        if (BuildConfig.DEBUG && tethered && retained === sdk) {
            if (owner === client) {
                owner = null
                listener = null
                sdk.unregisterAllForEvents()
            }
        } else sdk.shutdown(context)
    }
}
