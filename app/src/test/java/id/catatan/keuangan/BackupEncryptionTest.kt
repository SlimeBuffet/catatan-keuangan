package id.catatan.keuangan

import id.catatan.keuangan.data.BackupEncryption
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

class BackupEncryptionTest {

    private val payload = """{"version":4,"transactions":[],"wallets":[],"categories":[]}"""
        .toByteArray(Charsets.UTF_8)

    @Test
    fun encryptedBackup_roundTripsAndDoesNotExposeJsonPayload() {
        val encrypted = BackupEncryption.encrypt(payload, "KataSandiUji-2026".toCharArray())

        assertTrue(BackupEncryption.isEncrypted(encrypted))
        assertFalse(String(encrypted, Charsets.ISO_8859_1).contains("\"transactions\""))
        assertArrayEquals(payload, BackupEncryption.decrypt(encrypted, "KataSandiUji-2026".toCharArray()))
    }

    @Test
    fun wrongPassword_isRejected() {
        val encrypted = BackupEncryption.encrypt(payload, "KataSandiUji-2026".toCharArray())
        try {
            BackupEncryption.decrypt(encrypted, "KataSandiSalah-2026".toCharArray())
            throw AssertionError("Wrong password must not decrypt a backup.")
        } catch (expected: IOException) {
            assertTrue(expected.message!!.contains("Kata sandi salah"))
        }
    }

    @Test
    fun tamperedCiphertext_isRejected() {
        val encrypted = BackupEncryption.encrypt(payload, "KataSandiUji-2026".toCharArray())
        encrypted[encrypted.lastIndex] = (encrypted.last().toInt() xor 1).toByte()
        try {
            BackupEncryption.decrypt(encrypted, "KataSandiUji-2026".toCharArray())
            throw AssertionError("Tampered ciphertext must not decrypt.")
        } catch (expected: IOException) {
            assertTrue(expected.message!!.contains("Kata sandi salah"))
        }
    }

    @Test
    fun legacyJsonIsNotMisidentifiedAsEncrypted() {
        assertFalse(BackupEncryption.isEncrypted(payload))
    }

    @Test
    fun boundedReaderReadsNormalDocument() {
        assertArrayEquals(payload, BackupEncryption.readBounded(payload.inputStream()))
    }

    @Test
    fun encryptionRejectsShortPassword() {
        try {
            BackupEncryption.encrypt(payload, "short".toCharArray())
            throw AssertionError("Short backup passwords must be rejected.")
        } catch (expected: IllegalArgumentException) {
            assertTrue(expected.message!!.contains("minimal"))
        }
    }
}
