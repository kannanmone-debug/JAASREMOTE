package com.example.jaasremote.domain.diagnostics

import android.util.Log
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Structured diagnostic logger for JAAS Remote connection & command tracing.
 * Security rule: NEVER log private keys, client/server certificates, or pairing codes/secrets.
 */
interface RemoteLogger {
    fun d(tag: String, message: String)
    fun w(tag: String, message: String)
    fun e(tag: String, message: String, throwable: Throwable? = null)
}

@Singleton
class AndroidRemoteLogger @Inject constructor() : RemoteLogger {
    override fun d(tag: String, message: String) {
        runCatching { Log.d("JAAS/$tag", message) }
    }

    override fun w(tag: String, message: String) {
        runCatching { Log.w("JAAS/$tag", message) }
    }

    override fun e(tag: String, message: String, throwable: Throwable?) {
        runCatching {
            if (throwable != null) Log.e("JAAS/$tag", message, throwable)
            else Log.e("JAAS/$tag", message)
        }
    }
}
