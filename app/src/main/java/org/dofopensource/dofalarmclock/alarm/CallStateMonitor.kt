@file:Suppress("DEPRECATION")

package org.dofopensource.dofalarmclock.alarm

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.telephony.PhoneStateListener
import android.telephony.TelephonyManager
import androidx.core.content.ContextCompat

class CallStateMonitor(
    context: Context,
) {
    private val appContext = context.applicationContext
    private val telephonyManager =
        appContext.getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager
    private var phoneStateListener: PhoneStateListener? = null

    var isCallAware: Boolean = false
        private set

    var isInCall: Boolean = false
        private set

    @Suppress("DEPRECATION")
    fun start(onCallStateChanged: (Boolean) -> Unit) {
        stop()
        val manager = telephonyManager
        if (!hasPhonePermission() || manager == null) {
            isCallAware = false
            isInCall = false
            return
        }

        val listener = object : PhoneStateListener() {
            override fun onCallStateChanged(state: Int, phoneNumber: String?) {
                val inCall = state == TelephonyManager.CALL_STATE_RINGING ||
                    state == TelephonyManager.CALL_STATE_OFFHOOK
                isInCall = inCall
                onCallStateChanged(inCall)
            }
        }

        val started = runCatching {
            isInCall = manager.callState == TelephonyManager.CALL_STATE_RINGING ||
                manager.callState == TelephonyManager.CALL_STATE_OFFHOOK
            manager.listen(listener, PhoneStateListener.LISTEN_CALL_STATE)
        }.isSuccess

        if (started) {
            phoneStateListener = listener
            isCallAware = true
            onCallStateChanged(isInCall)
        } else {
            runCatching {
                manager.listen(listener, PhoneStateListener.LISTEN_NONE)
            }
            phoneStateListener = null
            isCallAware = false
            isInCall = false
        }
    }

    @Suppress("DEPRECATION")
    fun stop() {
        val listener = phoneStateListener ?: return
        runCatching {
            telephonyManager?.listen(listener, PhoneStateListener.LISTEN_NONE)
        }
        phoneStateListener = null
    }

    private fun hasPhonePermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            appContext,
            Manifest.permission.READ_PHONE_STATE,
        ) == PackageManager.PERMISSION_GRANTED
    }
}
