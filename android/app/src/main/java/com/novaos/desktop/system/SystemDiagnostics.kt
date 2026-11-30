package com.novaos.desktop.system

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.provider.Settings
import java.io.File
import java.util.Locale

data class DeviceSnapshot(
    val manufacturer: String,
    val model: String,
    val device: String,
    val hardware: String,
    val androidVersion: String,
    val sdkInt: Int,
    val securityPatch: String,
    val abis: List<String>,
    val cpuCores: Int,
    val totalRamMb: Long,
    val availRamMb: Long,
    val lowMemory: Boolean,
    val totalStorageGb: Double,
    val availStorageGb: Double,
    val batteryPct: Int,
    val isCharging: Boolean,
    val networkLabel: String,
)

data class ApkArchiveInspection(
    val fileName: String,
    val fileSizeBytes: Long,
    val validApk: Boolean,
    val packageName: String?,
    val versionName: String?,
    val requestedPermissions: List<String>,
    val honestStatus: String,
)

data class VirtualizationProbe(
    val android13OrNewer: Boolean,
    val avfSystemFeatureDeclared: Boolean,
    val kvmDeviceExists: Boolean,
    val kvmReadableByApp: Boolean,
    val guestVmAvailable: Boolean,
    val summary: String,
)

data class InstalledAppInfo(
    val label: String,
    val packageName: String,
)

object SystemDiagnostics {
    fun readDeviceSnapshot(context: Context): DeviceSnapshot {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        am.getMemoryInfo(memInfo)

        val stat = StatFs(Environment.getDataDirectory().path)
        val totalStorageBytes = stat.totalBytes.toDouble()
        val availStorageBytes = stat.availableBytes.toDouble()
        val gb = 1024.0 * 1024.0 * 1024.0

        val batteryIntent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val batteryPct = if (level >= 0 && scale > 0) (level * 100) / scale else -1
        val status = batteryIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL

        val networkLabel = readNetworkLabel(context)

        return DeviceSnapshot(
            manufacturer = Build.MANUFACTURER ?: "Unknown",
            model = Build.MODEL ?: "Unknown",
            device = Build.DEVICE ?: "Unknown",
            hardware = Build.HARDWARE ?: "Unknown",
            androidVersion = Build.VERSION.RELEASE ?: "Unknown",
            sdkInt = Build.VERSION.SDK_INT,
            securityPatch = Build.VERSION.SECURITY_PATCH ?: "Unknown",
            abis = Build.SUPPORTED_ABIS?.toList() ?: emptyList(),
            cpuCores = Runtime.getRuntime().availableProcessors(),
            totalRamMb = memInfo.totalMem / (1024L * 1024L),
            availRamMb = memInfo.availMem / (1024L * 1024L),
            lowMemory = memInfo.lowMemory,
            totalStorageGb = totalStorageBytes / gb,
            availStorageGb = availStorageBytes / gb,
            batteryPct = batteryPct,
            isCharging = isCharging,
            networkLabel = networkLabel,
        )
    }

    fun probeVirtualization(context: Context): VirtualizationProbe {
        val android13OrNewer = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
        val avfFeature = context.packageManager.hasSystemFeature("android.software.virtualization_framework")
        val kvmFile = File("/dev/kvm")
        val kvmExists = runCatching { kvmFile.exists() }.getOrDefault(false)
        val kvmReadable = runCatching { kvmFile.canRead() }.getOrDefault(false)

        // Standard unrooted Android APKs cannot boot an isolated second Android OS guest directly.
        val summary = when {
            avfFeature && kvmReadable ->
                "Device reports AVF feature and readable /dev/kvm. NOVA OS still runs as a standard unrooted workspace app and does not boot an unverified guest OS image."
            avfFeature ->
                "Device declares android.software.virtualization_framework, but /dev/kvm is not accessible to ordinary unrooted apps. Original Android remains untouched."
            else ->
                "AVF virtualization feature is not exposed on this device/firmware. NOVA OS operates safely as a native Android workspace without root or fake guest VMs."
        }

        return VirtualizationProbe(
            android13OrNewer = android13OrNewer,
            avfSystemFeatureDeclared = avfFeature,
            kvmDeviceExists = kvmExists,
            kvmReadableByApp = kvmReadable,
            guestVmAvailable = false,
            summary = summary,
        )
    }

    fun loadInstalledApps(context: Context): List<InstalledAppInfo> {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN, null).addCategory(Intent.CATEGORY_LAUNCHER)
        val resolved = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0L))
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(intent, 0)
        }
        val ownPackage = context.packageName
        return resolved
            .mapNotNull { info ->
                val pkg = info.activityInfo?.packageName ?: return@mapNotNull null
                if (pkg == ownPackage) return@mapNotNull null
                val label = info.loadLabel(pm)?.toString()?.takeIf { it.isNotBlank() } ?: pkg
                InstalledAppInfo(label = label, packageName = pkg)
            }
            .distinctBy { it.packageName }
            .sortedBy { it.label.lowercase(Locale.US) }
    }

    fun launchInstalledApp(context: Context, packageName: String): Boolean {
        val launchIntent = context.packageManager.getLaunchIntentForPackage(packageName) ?: return false
        launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return runCatching {
            context.startActivity(launchIntent)
            true
        }.getOrDefault(false)
    }

    fun inspectApkArchive(context: Context, apkFile: File): ApkArchiveInspection {
        if (!apkFile.isFile) {
            return ApkArchiveInspection(
                fileName = apkFile.name,
                fileSizeBytes = 0L,
                validApk = false,
                packageName = null,
                versionName = null,
                requestedPermissions = emptyList(),
                honestStatus = "File not found in NOVA storage.",
            )
        }
        val pm = context.packageManager
        val pkgInfo = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageArchiveInfo(
                    apkFile.absolutePath,
                    PackageManager.PackageInfoFlags.of(PackageManager.GET_PERMISSIONS.toLong()),
                )
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageArchiveInfo(apkFile.absolutePath, PackageManager.GET_PERMISSIONS)
            }
        }.getOrNull()

        if (pkgInfo == null) {
            return ApkArchiveInspection(
                fileName = apkFile.name,
                fileSizeBytes = apkFile.length(),
                validApk = false,
                packageName = null,
                versionName = null,
                requestedPermissions = emptyList(),
                honestStatus = "Not a valid Android APK archive (stored only, not installed).",
            )
        }
        val perms = pkgInfo.requestedPermissions?.toList() ?: emptyList()
        return ApkArchiveInspection(
            fileName = apkFile.name,
            fileSizeBytes = apkFile.length(),
            validApk = true,
            packageName = pkgInfo.packageName,
            versionName = pkgInfo.versionName ?: "unknown",
            requestedPermissions = perms,
            honestStatus = "Verified APK archive metadata. Stored in NOVA workspace only — NOT installed in an isolated Android VM.",
        )
    }

    fun openAndroidSystemSettings(context: Context, action: String = Settings.ACTION_SETTINGS): Boolean {
        val intent = Intent(action).apply {
            if (action == Settings.ACTION_APPLICATION_DETAILS_SETTINGS) {
                data = Uri.fromParts("package", context.packageName, null)
            }
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    private fun readNetworkLabel(context: Context): String {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return "Offline"
        val network = cm.activeNetwork ?: return "Offline"
        val caps = cm.getNetworkCapabilities(network) ?: return "Offline"
        return when {
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "Cellular"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "Ethernet"
            else -> "Online"
        }
    }
}