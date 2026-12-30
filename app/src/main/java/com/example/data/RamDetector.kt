package com.example.data

import android.app.ActivityManager
import android.content.Context
import java.util.Locale

data class DeviceRamProfile(
    val totalRamGb: Double,
    val availableRamGb: Double,
    val recommendedLite: Boolean,
    val label: String,
)

object RamDetector {
    fun inspect(context: Context): DeviceRamProfile {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val info = ActivityManager.MemoryInfo()
        am?.getMemoryInfo(info)
        val totalGb = info.totalMem / (1024.0 * 1024.0 * 1024.0)
        val availGb = info.availMem / (1024.0 * 1024.0 * 1024.0)
        val recommendLite = totalGb in 0.1..3.35
        val label = String.format(Locale.US, "%.1f GB RAM", totalGb)
        return DeviceRamProfile(
            totalRamGb = totalGb,
            availableRamGb = availGb,
            recommendedLite = recommendLite,
            label = label,
        )
    }
}
