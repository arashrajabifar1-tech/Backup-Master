package ir.tizandish.backupmaster

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Build
import java.util.Locale

class AppsRepository(private val context: Context) {
    fun loadInstalledApps(includeSystemApps: Boolean = false): List<InstalledApp> {
        val packageManager = context.packageManager
        val installed = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            packageManager.getInstalledApplications(PackageManager.ApplicationInfoFlags.of(0L))
        } else {
            @Suppress("DEPRECATION")
            packageManager.getInstalledApplications(0)
        }

        return installed.mapNotNull { applicationInfo ->
            if (applicationInfo.packageName == context.packageName) return@mapNotNull null

            val isUpdatedSystemApp = applicationInfo.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP != 0
            val isSystemApp = applicationInfo.flags and ApplicationInfo.FLAG_SYSTEM != 0 && !isUpdatedSystemApp
            if (!includeSystemApps && isSystemApp) return@mapNotNull null

            val apkPaths = buildList {
                applicationInfo.sourceDir?.takeIf(String::isNotBlank)?.let(::add)
                applicationInfo.splitSourceDirs?.filter(String::isNotBlank)?.let(::addAll)
            }.distinct()
            if (apkPaths.isEmpty()) return@mapNotNull null

            try {
                val packageInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    packageManager.getPackageInfo(
                        applicationInfo.packageName,
                        PackageManager.PackageInfoFlags.of(0L)
                    )
                } else {
                    @Suppress("DEPRECATION")
                    packageManager.getPackageInfo(applicationInfo.packageName, 0)
                }
                val versionCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    packageInfo.longVersionCode
                } else {
                    @Suppress("DEPRECATION")
                    packageInfo.versionCode.toLong()
                }
                InstalledApp(
                    packageName = applicationInfo.packageName,
                    label = applicationInfo.loadLabel(packageManager)?.toString()
                        ?.takeIf(String::isNotBlank) ?: applicationInfo.packageName,
                    versionName = packageInfo.versionName.orEmpty(),
                    versionCode = versionCode,
                    isSystemApp = isSystemApp,
                    apkPaths = apkPaths
                )
            } catch (_: PackageManager.NameNotFoundException) {
                null
            } catch (_: SecurityException) {
                null
            }
        }.sortedBy { it.label.lowercase(Locale.getDefault()) }
    }
}
