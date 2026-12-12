package id.catatan.keuangan

import android.content.Context
import id.catatan.keuangan.data.AppRepository
import id.catatan.keuangan.data.Profile
import id.catatan.keuangan.util.sha256Hex
import id.catatan.keuangan.util.verifySecret
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class SecretHashUpgradeTest {
    private lateinit var context: Context
    private lateinit var repo: AppRepository

    @Before
    fun setUp() = runBlocking {
        context = RuntimeEnvironment.getApplication()
        context.deleteDatabase("catatan-keuangan.db")
        repo = AppRepository(context)
    }

    @After
    fun tearDown() {
        if (::repo.isInitialized) repo.db.close()
        if (::context.isInitialized) context.deleteDatabase("catatan-keuangan.db")
    }

    @Test
    fun successfulLegacyPasswordLoginUpgradesHashToPbkdf2() = runBlocking {
        val password = "legacy-password-2026"
        val legacySalt = "legacy-password-salt"
        val legacyHash = sha256Hex("$legacySalt:$password")
        val id = repo.db.profiles().insert(
            Profile(
                name = "Akun Lama",
                role = "suami",
                email = "legacy@example.test",
                passwordHash = "$legacySalt:$legacyHash"
            )
        )

        assertNotNull(repo.login("legacy@example.test", password))

        val stored = repo.db.profiles().byId(id)!!.passwordHash!!
        assertNotEquals("$legacySalt:$legacyHash", stored)
        val parts = stored.split(":")
        assertTrue(parts.size == 2)
        assertTrue(verifySecret(password, parts[0], parts[1]))
        assertFalse(verifySecret("wrong-password", parts[0], parts[1]))
    }

    @Test
    fun successfulLegacyPinCheckUpgradesHashToPbkdf2() = runBlocking {
        val pin = "1234"
        val legacySalt = "legacy-pin-salt"
        val legacyHash = sha256Hex("$legacySalt:$pin")
        val id = repo.db.profiles().insert(
            Profile(
                name = "Akun Lama",
                role = "istri",
                pinHash = "$legacySalt:$legacyHash"
            )
        )

        assertTrue(repo.checkPin(id, pin))

        val stored = repo.db.profiles().byId(id)!!.pinHash!!
        assertNotEquals("$legacySalt:$legacyHash", stored)
        val parts = stored.split(":")
        assertTrue(parts.size == 2)
        assertTrue(verifySecret(pin, parts[0], parts[1]))
        assertFalse(verifySecret("9999", parts[0], parts[1]))
    }

    @Test
    fun invalidLegacyPasswordDoesNotRewriteStoredHash() = runBlocking {
        val legacySalt = "unchanged-salt"
        val legacyPassword = "correct-legacy-password"
        val legacyHash = "$legacySalt:${sha256Hex("$legacySalt:$legacyPassword")}"
        val id = repo.db.profiles().insert(
            Profile(
                name = "Akun Lama",
                role = "suami",
                email = "unchanged@example.test",
                passwordHash = legacyHash
            )
        )

        assertTrue(repo.login("unchanged@example.test", "wrong-password") == null)
        assertTrue(repo.db.profiles().byId(id)!!.passwordHash == legacyHash)
    }
}
