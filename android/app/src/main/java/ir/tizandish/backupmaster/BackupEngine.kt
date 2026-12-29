package ir.tizandish.backupmaster

import android.content.ContentResolver
import android.context.Context
import android.net.Uri
import android.provider.DocumentsContract
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileInputStream
import java.io.IOException

 data class AppBackupResult(
    val packageName: String,
    val success: Boolean,
    val apkCount: Int,
    val bytesWritten: Long,
    val detail: String
)

data class BackupSummary(
    val batchFolder: String,
    val results: List<AppBackupResult>
) {
    val successfulApps: Int get() = results.count { it.success }
    val failedApps: Int get() = results.count { !it.success }
    val bytesWritten: Long get() = results.sumOf { it.bytesWritten }
}

class BackupEngine(private val context: Context) {
    private val resolver: ContentResolver = context.contentResolver

    fun backup(
        apps: List<InstalledApp>,
        destinationTree: Uri,
        onProgress: (completed: Int, total: Int, currentLabel: String) -> Unit = { _, _, _ -> }
    ): BackupSummary {
        require(apps.isNotEmpty()) { "هیچ برنامه‌ای برای پشتیبان‌گیری انتخاب نشده است." }

        val rootId = DocumentsContract.getTreeDocumentId(destinationTree)
        val rootDocument = DocumentsContract.buildDocumentUriUsingTree(destinationTree, rootId)
        val backupRoot = findOrCreateDirectory(destinationTree, rootDocument, "Backup_Master")
        val batchFolder = BackupNames.batchFolderName(System.currentTimeMillis())
        val batchDocument = createDirectory(backupRoot, batchFolder)
        val results = ArrayList<AppBackupResult>(apps.size)

        apps.forEachIndexed { index, app ->
            onProgress(index, apps.size, app.label)
            val result = try {
                backupOneApp(app, batchDocument)
            } catch (error: Exception) {
                AppBackupResult(
                    packageName = app.packageName,
                    success = false,
                    apkCount = 0,
                    bytesWritten = 0L,
                    detail = error.message?.take(240) ?: error.javaClass.simpleName
                )
            }
            results += result
            onProgress(index + 1, apps.size, app.label)
        }

        return BackupSummary(batchFolder, results)
    }

    private fun backupOneApp(
        app: InstalledApp,
        batchDocument: Uri
    ): AppBackupResult {
        val appFolder = createDirectory(batchDocument, BackupNames.safeSegment(app.packageName))
        val copiedFiles = JSONArray()
        var totalBytes = 0L
        var copiedCount = 0

        app.apkPaths.forEachIndexed { index, rawPath ->
            val source = File(rawPath)
            if (!source.isFile || !source.canRead() || source.length() <= 0L) {
                throw IOException("فایل APK قابل‌خواندن نیست: ${source.name}")
            }
            val targetName = BackupNames.apkEntryName(index, source.name)
            val targetUri = DocumentsContract.createDocument(
                resolver,
                appFolder,
                APK_MIME_TYPE,
                targetName
            ) ?: throw IOException("ساخت فایل مقصد ناموفق بود: $targetName")

            val sourceStats = FileInputStream(source).use { input ->
                val output = resolver.openOutputStream(targetUri, "w")
                    ?: throw IOException("بازکردن فایل مقصد ناموفق بود: $targetName")
                output.use { destinationStream -> ApkStreamCopier.copy(input, destinationStream) }
            }

            resolver.openInputStream(targetUri)?.use { savedStream ->
                ApkStreamCopier.verify(savedStream, sourceStats)
            } ?: throw IOException("خواندن مجدد فایل ذخیره‌شده ممکن نیست: $targetName")

            totalBytes += sourceStats.bytes
            copiedCount++
            copiedFiles.put(
                JSONObject()
                    .put("name", targetName)
                    .put("bytes", sourceStats.bytes)
                    .put("sha256", sourceStats.sha256)
            )
        }

        if (copiedCount == 0) throw IOException("هیچ فایل APK معتبری پیدا نشد.")

        val manifest = JSONObject()
            .put("schema_version", 1)
            .put("backup_scope", "apk_only")
            .put("private_app_data_included", false)
            .put("package_name", app.packageName)
            .put("app_label", app.label)
            .put("version_name", app.versionName)
            .put("version_code", app.versionCode)
            .put("created_at_epoch_ms", System.currentTimeMillis())
            .put("apk_files", copiedFiles)

        val manifestUri = DocumentsContract.createDocument(
            resolver,
            appFolder,
            "application/json",
            "manifest.json"
        ) ?: throw IOException("ساخت manifest ناموفق بود.")
        resolver.openOutputStream(manifestUri, "w")?.bufferedWriter(Charsets.UTF_8)?.use {
            it.write(manifest.toString(2))
        } ?: throw IOException("ذخیره manifest ناموفق بود.")

        return AppBackupResult(
            packageName = app.packageName,
            success = true,
            apkCount = copiedCount,
            bytesWritten = totalBytes,
            detail = "APKها ذخیره و با SHA-256 بررسی شدند."
        )
    }

    private fun findOrCreateDirectory(treeUri: Uri, parent: Uri, name: String): Uri {
        val parentId = DocumentsContract.getDocumentId(parent)
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentId)
        resolver.query(
            childrenUri,
            arrayOf(
                DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                DocumentsContract.Document.COLUMN_MIME_TYPE
            ),
            null,
            null,
            null
        )?.use { cursor ->
            val idColumn = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
            val nameColumn = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
            val mimeColumn = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_MIME_TYPE)
            while (cursor.moveToNext()) {
                if (idColumn >= 0 && nameColumn >= 0 && mimeColumn >= 0 &&
                    cursor.getString(nameColumn) == name &&
                    cursor.getString(mimeColumn) == DocumentsContract.Document.MIME_TYPE_DIR
                ) {
                    return DocumentsContract.buildDocumentUriUsingTree(treeUri, cursor.getString(idColumn))
                }
            }
        }
        return createDirectory(parent, name)
    }

    private fun createDirectory(parent: Uri, name: String): Uri =
        DocumentsContract.createDocument(
            resolver,
            parent,
            DocumentsContract.Document.MIME_TYPE_DIR,
            name
        ) ?: throw IOException("ساخت پوشه ناموفق بود: $name")

    companion object {
        private const val APK_MIME_TYPE = "application/vnd.android.package-archive"
    }
}
