package ir.tizandish.backupmaster

import java.io.InputStream
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

internal object BackupNames {
    fun safeSegment(value: String): String {
        val cleaned = value.trim()
            .replace(Regex("[^A-Za-z0-9._-]"), "_")
            .replace(Regex("\\.{2,}"), "_")
            .trim('.', '_')
            .take(80)
        return cleaned.ifBlank { "item" }
    }

    fun apkEntryName(index: Int, sourceName: String): String {
        val base = sourceName.substringBeforeLast('.', sourceName)
            .ifBlank { "package" }
        val cleaned = safeSegment(base).take(64)
        return "${index.toString().padStart(2, '0')}-${cleaned}.apk"
    }

    fun batchFolderName(epochMillis: Long): String =
        SimpleDateFormat("yyyyMMdd-HHmmss-SSS", Locale.US).format(Date(epochMillis))

    /** Reads in bounded chunks; suitable for large APKs without loading them into memory. */
    fun sha256(input: InputStream): Pair<Long, String> {
        val digest = MessageDigest.getInstance("SHA-256")
        val buffer = ByteArray(64 * 1024)
        var totalBytes = 0L
        while (true) {
            val count = input.read(buffer)
            if (count < 0) break
            if (count == 0) continue
            digest.update(buffer, 0, count)
            totalBytes += count
        }
        val hex = digest.digest().joinToString("") { byte ->
            "%02x".format(Locale.US, byte.toInt() and 0xff)
        }
        return totalBytes to hex
    }
}
