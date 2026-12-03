package com.ares.client.performance

import android.app.ActivityManager
import android.content.Context

enum class PerformancePreset(
    val displayName: String,
    val resolutionScale: Float,
    val renderDistance: Int,
    val particles: String,
    val entityDistancePercent: Int,
    val fancyGraphics: Boolean
) {
    LOW_END("Low-End Android", 0.60f, 6, "minimal", 50, false),
    BATTERY_SAVER("Battery Conscious", 0.70f, 6, "decreased", 75, false),
    BALANCED("Balanced", 0.80f, 8, "decreased", 100, false),
    COMPETITIVE("Neon Competitive", 1.0f, 10, "minimal", 100, true)
}

data class DeviceMemorySnapshot(
    val totalRamMb: Int,
    val availableRamMb: Int,
    val recommendedMaxAllocMb: Int
)

object AresPerformanceMonitor {
    fun getMemorySnapshot(context: Context): DeviceMemorySnapshot {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val info = ActivityManager.MemoryInfo()
        am.getMemoryInfo(info)
        val totalMb = (info.totalMem / (1024L * 1024L)).toInt()
        val availMb = (info.availMem / (1024L * 1024L)).toInt()
        val recommended = (totalMb * 0.45f).toInt().coerceIn(1024, 4096)
        return DeviceMemorySnapshot(totalMb, availMb, recommended)
    }

    fun buildJvmPerformanceArgs(ramMb: Int): List<String> = listOf(
        "-Xms${(ramMb / 2).coerceAtLeast(512)}M",
        "-Xmx${ramMb}M",
        "-XX:+UseG1GC",
        "-XX:+ParallelRefProcEnabled",
        "-XX:MaxGCPauseMillis=100",
        "-XX:+UnlockExperimentalVMOptions",
        "-XX:G1NewSizePercent=20",
        "-XX:G1ReservePercent=20",
        "-XX:InitiatingHeapOccupancyPercent=15"
    )
}
