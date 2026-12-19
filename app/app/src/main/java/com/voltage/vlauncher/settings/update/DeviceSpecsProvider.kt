package com.voltage.vlauncher.settings.update

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.util.DisplayMetrics
import android.view.WindowManager
import java.io.File
import java.util.Locale

data class DeviceSpecs(
    val deviceName: String,
    val manufacturer: String,
    val model: String,
    val chipset: String,
    val ramTotalGb: String,
    val ramAvailableGb: String,
    val storageTotalGb: String,
    val storageAvailableGb: String,
    val androidVersion: String,
    val sdkInt: Int,
    val securityPatch: String,
    val screenResolution: String,
    val refreshRateHz: String,
    val cpuAbi: String
)

object DeviceSpecsProvider {

    fun collect(context: Context): DeviceSpecs {
        val manufacturer = Build.MANUFACTURER
            .replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString() }
        val model = Build.MODEL
        val deviceName = if (model.startsWith(manufacturer, ignoreCase = true)) {
            model
        } else {
            "$manufacturer $model"
        }

        val chipset = readChipset()
        val (ramTotal, ramAvail) = readRam(context)
        val (storageTotal, storageAvail) = readStorage()
        val (resolution, refreshRate) = readDisplay(context)
        val securityPatch = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            Build.VERSION.SECURITY_PATCH.ifBlank { "Не указан" }
        } else {
            "Не указан"
        }

        return DeviceSpecs(
            deviceName = deviceName,
            manufacturer = manufacturer,
            model = model,
            chipset = chipset,
            ramTotalGb = ramTotal,
            ramAvailableGb = ramAvail,
            storageTotalGb = storageTotal,
            storageAvailableGb = storageAvail,
            androidVersion = Build.VERSION.RELEASE ?: "Неизвестно",
            sdkInt = Build.VERSION.SDK_INT,
            securityPatch = securityPatch,
            screenResolution = resolution,
            refreshRateHz = refreshRate,
            cpuAbi = Build.SUPPORTED_ABIS.firstOrNull() ?: "Неизвестно"
        )
    }

    private fun readChipset(): String {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val soc = Build.SOC_MODEL
            if (!soc.isNullOrBlank() && soc != Build.UNKNOWN) {
                return soc
            }
        }
        return runCatching {
            val cpuInfo = File("/proc/cpuinfo").readLines()
            cpuInfo.firstOrNull { it.startsWith("Hardware") }
                ?.substringAfter(":")
                ?.trim()
                ?.takeIf { it.isNotBlank() }
        }.getOrNull() ?: Build.HARDWARE.ifBlank { "Неизвестно" }
    }

    private fun readRam(context: Context): Pair<String, String> {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val info = ActivityManager.MemoryInfo()
        am.getMemoryInfo(info)
        val totalGb = info.totalMem / (1024.0 * 1024.0 * 1024.0)
        val availGb = info.availMem / (1024.0 * 1024.0 * 1024.0)
        return String.format(Locale.getDefault(), "%.1f ГБ", totalGb) to
            String.format(Locale.getDefault(), "%.1f ГБ", availGb)
    }

    private fun readStorage(): Pair<String, String> {
        val stat = StatFs(Environment.getDataDirectory().path)
        val totalBytes = stat.blockCountLong * stat.blockSizeLong
        val availBytes = stat.availableBlocksLong * stat.blockSizeLong
        val totalGb = totalBytes / (1024.0 * 1024.0 * 1024.0)
        val availGb = availBytes / (1024.0 * 1024.0 * 1024.0)
        return String.format(Locale.getDefault(), "%.0f ГБ", totalGb) to
            String.format(Locale.getDefault(), "%.1f ГБ", availGb)
    }

    @Suppress("DEPRECATION")
    private fun readDisplay(context: Context): Pair<String, String> {
        val wm = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
        val metrics = DisplayMetrics()
        val display = wm.defaultDisplay
        display.getRealMetrics(metrics)
        val resolution = "${metrics.widthPixels} × ${metrics.heightPixels}"
        val hz = String.format(Locale.getDefault(), "%.0f Гц", display.refreshRate)
        return resolution to hz
    }
}
