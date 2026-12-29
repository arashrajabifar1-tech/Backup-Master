package ir.tizandish.backupmaster

data class InstalledApp(
    val packageName: String,
    val label: String,
    val versionName: String,
    val versionCode: Long,
    val isSystemApp: Boolean,
    val apkPaths: List<String>
)
