package cn.local.waves.core

import android.util.Log

object AppLog {
    private const val TAG = "WavesAssistant"
    private const val CAPACITY = 512
    private val ring = ArrayDeque<String>()

    fun i(tag: String, message: String) = record("I", tag, message)

    fun w(tag: String, message: String) = record("W", tag, message)

    fun e(tag: String, message: String, error: Throwable? = null) {
        record("E", tag, message + (error?.let { " :: ${it.message}" } ?: ""))
        error?.let { Log.w(TAG, it) }
    }

    fun snapshot(): List<String> = synchronized(ring) { ring.toList() }

    private fun record(level: String, tag: String, message: String) {
        Log.d(TAG, "[$level][$tag] $message")
        synchronized(ring) {
            if (ring.size >= CAPACITY) ring.removeFirst()
            ring.addLast("${System.currentTimeMillis()} $level [$tag] $message")
        }
    }
}
