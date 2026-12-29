package ir.tizandish.backupmaster

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.IOException

class ApkStreamCopierTest {
    @Test
    fun copiesLargeInputInChunksAndPreservesEveryByte() {
        val source = ByteArray(900_123) { index -> (index % 251).toByte() }
        val destination = ByteArrayOutputStream()
        val stats = ApkStreamCopier.copy(ByteArrayInputStream(source), destination)

        assertEquals(source.size.toLong(), stats.bytes)
        assertArrayEquals(source, destination.toByteArray())
        ApkStreamCopier.verify(ByteArrayInputStream(destination.toByteArray()), stats)
    }

    @Test
    fun verificationRejectsCorruptedOutput() {
        val expected = ApkStreamCopier.copy(
            ByteArrayInputStream("original apk bytes".toByteArray()),
            ByteArrayOutputStream()
        )
        assertThrows(IOException::class.java) {
            ApkStreamCopier.verify(ByteArrayInputStream("corrupted apk bytes".toByteArray()), expected)
        }
    }

    @Test
    fun zeroByteInputHasStableSha256() {
        val stats = ApkStreamCopier.copy(ByteArrayInputStream(byteArrayOf()), ByteArrayOutputStream())
        assertEquals(0L, stats.bytes)
        assertEquals("e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855", stats.sha256)
    }
}
