package ir.tizandish.backupmaster

import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.security.MessageDigest
import java.util.Locale

internal data class CopyStats(val bytes: Long, val sha256: String)

/** Streaming copy with a bounded buffer; verification is performed by re-reading the saved document. */
internal object ApkStreamCopier {
    fun copy(source: InputStream, destination: OutputStream): CopyStats {
        val digest = MessageDigest.getInstance("SHA-256")
        val buffer = ByteArray(64 * 1024)
        var totalBytes = 0L
        while (true) {
            val count = source.read(buffer)
            if (count < 0) break
            if (count == 0) continue
            destination.write(buffer, 0, count)
            digest.update(buffer, 0, count)
            totalBytes += count
        }
        return CopyStats(
            bytes = totalBytes,
            sha256 = digest.digest().joinToString("") {
                "%02x".format(Locale.US, it.toInt() and 0xff)
            }
        )
    }

    fun verify(saved: InputStream, expected: CopyStats) {
        val actual = BackupNames.sha256(saved)
        if (actual.first != expected.bytes || actual.second != expected.sha256) {
            throw IOException("بررسی صحت فایل ذخیره‌شده ناموفق بود.")
        }
    }
}
