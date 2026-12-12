package id.catatan.keuangan.data

import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.nio.ByteBuffer
import java.security.GeneralSecurityException
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * Password-protected backup envelope.
 *
 * Layout: magic(4) | format(1) | PBKDF2 iterations(4) | salt(16) | nonce(12) | AES-GCM ciphertext+tag.
 * The header is authenticated as GCM AAD. This protects backup files at rest,
 * but does not encrypt the live Room database.
 */
object BackupEncryption {
    const val MIN_PASSWORD_LENGTH = 8
    const val MAX_FILE_BYTES = 32 * 1024 * 1024

    private const val FORMAT_VERSION: Byte = 1
    private const val PBKDF2_ITERATIONS = 210_000
    private const val MIN_ACCEPTED_ITERATIONS = 210_000
    private const val MAX_ACCEPTED_ITERATIONS = 600_000
    private const val KEY_BITS = 256
    private const val SALT_BYTES = 16
    private const val NONCE_BYTES = 12
    private const val TAG_BITS = 128
    private const val TAG_BYTES = TAG_BITS / 8
    private const val HEADER_BYTES = 4 + 1 + 4 + SALT_BYTES + NONCE_BYTES
    private val MAGIC = byteArrayOf(0x43, 0x4b, 0x42, 0x4b) // CKBK

    fun isEncrypted(bytes: ByteArray): Boolean =
        bytes.size >= MAGIC.size && MAGIC.indices.all { bytes[it] == MAGIC[it] }

    /**
     * Encrypts the serialized JSON payload. The supplied password char array
     * is cleared before returning, including on failure.
     */
    fun encrypt(plainText: ByteArray, password: CharArray): ByteArray {
        try {
            require(password.size >= MIN_PASSWORD_LENGTH) {
                "Kata sandi cadangan minimal $MIN_PASSWORD_LENGTH karakter."
            }
            require(plainText.size <= MAX_FILE_BYTES - HEADER_BYTES - TAG_BYTES) {
                "Ukuran cadangan melebihi batas ${MAX_FILE_BYTES / (1024 * 1024)} MB."
            }

            val random = SecureRandom()
            val salt = ByteArray(SALT_BYTES).also { random.nextBytes(it) }
            val nonce = ByteArray(NONCE_BYTES).also { random.nextBytes(it) }
            val header = ByteBuffer.allocate(HEADER_BYTES)
                .put(MAGIC)
                .put(FORMAT_VERSION)
                .putInt(PBKDF2_ITERATIONS)
                .put(salt)
                .put(nonce)
                .array()

            val keyBytes = deriveKey(password, salt, PBKDF2_ITERATIONS)
            try {
                val cipher = Cipher.getInstance("AES/GCM/NoPadding")
                cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(keyBytes, "AES"), GCMParameterSpec(TAG_BITS, nonce))
                cipher.updateAAD(header)
                val encrypted = cipher.doFinal(plainText)
                return ByteBuffer.allocate(header.size + encrypted.size)
                    .put(header)
                    .put(encrypted)
                    .array()
            } finally {
                keyBytes.fill(0)
            }
        } finally {
            password.fill(Char.MIN_VALUE)
        }
    }

    /**
     * Decrypts a CKBK file. A wrong password and damaged ciphertext intentionally
     * produce the same user-facing error.
     */
    fun decrypt(fileBytes: ByteArray, password: CharArray): ByteArray {
        try {
            require(password.size >= MIN_PASSWORD_LENGTH) {
                "Kata sandi cadangan minimal $MIN_PASSWORD_LENGTH karakter."
            }
            if (!isEncrypted(fileBytes) || fileBytes.size < HEADER_BYTES + TAG_BYTES || fileBytes.size > MAX_FILE_BYTES) {
                throw IOException("Format file cadangan terenkripsi tidak valid.")
            }

            val buffer = ByteBuffer.wrap(fileBytes)
            val magic = ByteArray(MAGIC.size).also { buffer.get(it) }
            if (!magic.contentEquals(MAGIC)) throw IOException("Format file cadangan tidak dikenali.")
            val version = buffer.get()
            if (version != FORMAT_VERSION) throw IOException("Versi file cadangan terenkripsi tidak didukung.")
            val iterations = buffer.int
            if (iterations !in MIN_ACCEPTED_ITERATIONS..MAX_ACCEPTED_ITERATIONS) {
                throw IOException("Parameter keamanan file cadangan tidak valid.")
            }
            val salt = ByteArray(SALT_BYTES).also { buffer.get(it) }
            val nonce = ByteArray(NONCE_BYTES).also { buffer.get(it) }
            val header = fileBytes.copyOfRange(0, HEADER_BYTES)
            val ciphertext = fileBytes.copyOfRange(HEADER_BYTES, fileBytes.size)

            val keyBytes = deriveKey(password, salt, iterations)
            try {
                val cipher = Cipher.getInstance("AES/GCM/NoPadding")
                cipher.init(Cipher.DECRYPT_MODE, SecretKeySpec(keyBytes, "AES"), GCMParameterSpec(TAG_BITS, nonce))
                cipher.updateAAD(header)
                return cipher.doFinal(ciphertext)
            } catch (_: GeneralSecurityException) {
                throw IOException("Kata sandi salah atau file cadangan rusak.")
            } finally {
                keyBytes.fill(0)
            }
        } finally {
            password.fill(Char.MIN_VALUE)
        }
    }

    /** Read a document-provider stream without allowing unbounded allocation. */
    fun readBounded(input: InputStream): ByteArray {
        val output = ByteArrayOutputStream()
        val buffer = ByteArray(8 * 1024)
        var total = 0
        while (true) {
            val read = input.read(buffer)
            if (read < 0) break
            if (read == 0) continue
            total += read
            if (total > MAX_FILE_BYTES) {
                throw IOException("File cadangan terlalu besar. Batas ukuran adalah ${MAX_FILE_BYTES / (1024 * 1024)} MB.")
            }
            output.write(buffer, 0, read)
        }
        return output.toByteArray()
    }

    private fun deriveKey(password: CharArray, salt: ByteArray, iterations: Int): ByteArray {
        val spec = PBEKeySpec(password, salt, iterations, KEY_BITS)
        return try {
            SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }
}
