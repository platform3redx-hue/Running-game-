package com.example.game.system

import android.app.ActivityManager
import android.content.Context
import java.util.Locale

data class RamCheckResult(
    val isSupported: Boolean,
    val totalRamBytes: Long,
    val formattedRamGb: String,
    val minRequiredLabel: String = "3 GB"
)

object DeviceCapabilityChecker {
    /**
     * Devices marketed as 3 GB RAM report ~2.55–2.92 GiB usable kernel totalMem after modem/GPU carveout,
     * whereas 2 GB RAM devices report <= ~1.98 GiB. Threshold of 2,450 MiB reliably blocks <= 2 GB devices
     * while allowing all 3 GB+ RAM devices to run smoothly.
     */
    const val MIN_REQUIRED_BYTES: Long = 2_450L * 1024L * 1024L

    fun checkRam(context: Context): RamCheckResult {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val info = ActivityManager.MemoryInfo()
        am?.getMemoryInfo(info)
        val total = info.totalMem
        val gb = total.toDouble() / (1024.0 * 1024.0 * 1024.0)
        val formatted = String.format(Locale.US, "%.1f GB", gb)
        return RamCheckResult(
            isSupported = isRamSupported(total),
            totalRamBytes = total,
            formattedRamGb = formatted
        )
    }

    fun isRamSupported(totalRamBytes: Long): Boolean {
        return totalRamBytes >= MIN_REQUIRED_BYTES
    }
}
