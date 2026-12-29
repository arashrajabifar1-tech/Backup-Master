package ir.tizandish.backupmaster

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream

class BackupNamesTest {
    @Test
    fun safeSegmentRemovesPathSeparatorsAndTraversal() {
        assertEquals("com.example.app", BackupNames.safeSegment("com.example.app"))
        assertEquals("etc_passwd", BackupNames.safeSegment("../../etc/passwd"))
        assertEquals("item", BackupNames.safeSegment("..."))
    }

    @Test
    fun apkEntryNamesAreIndexedAndHaveApkExtension() {
        assertEquals("00-base.apk", BackupNames.apkEntryName(0, "base.apk"))
        assertEquals("01-split_config.arm64.apk", BackupNames.apkEntryName(1, "split_config.arm64.apk"))
        assertTrue(BackupNames.apkEntryName(12, "bad/name.apk").startsWith("12-bad_name"))
    }

    @Test
    fun batchFolderNamesAreSortableAndHaveNoPathCharacters() {
        val first = BackupNames.batchFolderName(1_800_000_000_000L)
        val second = BackupNames.batchFolderName(1_800_000_001_000L)
        assertTrue(first < second)
        assertTrue(first.matches(Regex("[0-9-]+")))
    }

    @Test
    fun sha256StreamsAndReturnsByteCount() {
        val (size, hash) = BackupNames.sha256(ByteArrayInputStream("abc".toByteArray()))
        assertEquals(3L, size)
        assertEquals("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad", hash)
    }

    @Test
    fun sha256HandlesEmptyInput() {
        val (size, hash) = BackupNames.sha256(ByteArrayInputStream(byteArrayOf()))
        assertEquals(0L, size)
        assertEquals("e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855", hash)
    }
}
