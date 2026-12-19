package com.example.adhan

import android.content.Context
import android.os.PowerManager

object AdhanWakeLock {
    private var cpuWakeLock: PowerManager.WakeLock? = null
    private var screenWakeLock: PowerManager.WakeLock? = null

    @Synchronized
    fun acquireCpuWake(context: Context, timeoutMs: Long = 30_000L) {
        releaseCpuWake()
        val pm = context.applicationContext.getSystemService(Context.POWER_SERVICE) as PowerManager
        val wl = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "aldanaf:adhan_cpu_wake").apply {
            setReferenceCounted(false)
        }
        runCatching { wl.acquire(timeoutMs) }
        cpuWakeLock = wl
    }

    @Synchronized
    fun releaseCpuWake() {
        runCatching {
            cpuWakeLock?.let {
                if (it.isHeld) it.release()
            }
        }
        cpuWakeLock = null
    }

    @Synchronized
    fun acquireScreenWake(context: Context, timeoutMs: Long = 45_000L) {
        releaseScreenWake()
        val pm = context.applicationContext.getSystemService(Context.POWER_SERVICE) as PowerManager
        @Suppress("DEPRECATION")
        val flags = PowerManager.SCREEN_BRIGHT_WAKE_LOCK or
            PowerManager.ACQUIRE_CAUSES_WAKEUP or
            PowerManager.ON_AFTER_RELEASE
        val wl = pm.newWakeLock(flags, "aldanaf:adhan_screen_wake").apply {
            setReferenceCounted(false)
        }
        runCatching { wl.acquire(timeoutMs) }
        screenWakeLock = wl
    }

    @Synchronized
    fun releaseScreenWake() {
        runCatching {
            screenWakeLock?.let {
                if (it.isHeld) it.release()
            }
        }
        screenWakeLock = null
    }
}

