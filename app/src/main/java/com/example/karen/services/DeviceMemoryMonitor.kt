package com.example.karen.services

import android.app.ActivityManager
import android.content.Context
import android.os.Debug
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.delay

data class MemorySnapshot(
    val appPssMb: Int,
    val deviceAvailableMb: Int,
    val deviceTotalMb: Int,
    val isLowMemory: Boolean
)

/**
 * Reads live device and process memory figures for the Settings RAM readout.
 */
class DeviceMemoryMonitor(private val context: Context) {

    fun currentSnapshot(): MemorySnapshot {
        val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        activityManager.getMemoryInfo(memInfo)

        val debugMemInfo = Debug.MemoryInfo()
        Debug.getMemoryInfo(debugMemInfo)
        val pssKb = debugMemInfo.totalPss

        return MemorySnapshot(
            appPssMb = (pssKb / 1024).coerceAtLeast(0),
            deviceAvailableMb = (memInfo.availMem / (1024L * 1024L)).toInt(),
            deviceTotalMb = (memInfo.totalMem / (1024L * 1024L)).toInt(),
            isLowMemory = memInfo.lowMemory
        )
    }

    fun observeMemory(intervalMs: Long = 2000L): Flow<MemorySnapshot> = flow {
        while (true) {
            emit(currentSnapshot())
            delay(intervalMs)
        }
    }
}
