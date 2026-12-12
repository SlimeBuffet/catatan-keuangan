package id.catatan.keuangan

import android.content.Context
import id.catatan.keuangan.data.AppRepository
import id.catatan.keuangan.data.RestoreJournal
import id.catatan.keuangan.data.exportBackup
import id.catatan.keuangan.data.importBackup
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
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
class BackupRestoreIdentityTest {

    private lateinit var context: Context
    private lateinit var repo: AppRepository

    @Before
    fun setUp() = runBlocking {
        context = RuntimeEnvironment.getApplication()
        context.deleteDatabase("catatan-keuangan.db")
        repo = AppRepository(context)
        repo.ensureSeeded()
    }

    @After
    fun tearDown() {
        if (::repo.isInitialized) repo.db.close()
        if (::context.isInitialized) context.deleteDatabase("catatan-keuangan.db")
    }

    @Test
    fun restoreUsesRestoredRoleWhenEmailMatchesCurrentDeviceAccount() = runBlocking {
        val activeId = repo.createProfile(
            name = "Akun Perangkat",
            role = "suami",
            email = "role-change@example.test",
            password = "password-baru-2026",
            pin = "1234"
        )
        repo.settings.setLoggedInProfile(activeId)
        repo.settings.setMode("pribadi")
        repo.settings.setActiveSpace("pribadi_suami")

        val exported = exportBackup(repo)
        val changedRoleProfile = exported.profiles.single().copy(
            id = 88L,
            role = "istri",
            email = "role-change@example.test"
        )
        importBackup(repo, exported.copy(profiles = listOf(changedRoleProfile)))

        val restored = repo.db.profiles().byId(88L)
        assertNotNull(restored)
        assertEquals("istri", restored!!.role)
        assertNotNull(restored.passwordHash)
        assertNotNull(restored.pinHash)
        assertNotNull(repo.login("role-change@example.test", "password-baru-2026"))
        assertTrue(repo.checkPin(88L, "1234"))
        assertEquals(88L, repo.settings.current().loggedInProfileId)
        assertEquals("pribadi_istri", repo.settings.current().activeSpace)
        assertNull(repo.db.restoreJournal().pending())
    }

    @Test
    fun pendingRestoreJournalReplaysAllSettingsAtomicallyAfterRepositoryRestart() = runBlocking {
        val profileId = repo.createProfile(
            name = "Akun Pemulihan",
            role = "istri",
            email = "pemulihan@example.test",
            password = "password-pemulihan-2026",
            pin = null
        )
        repo.settings.setMode("bersama")
        repo.settings.setBersamaActive(false)
        repo.settings.setActiveSpace("bersama")
        repo.settings.setLoggedInProfile(profileId)
        repo.settings.setInvite("hash-lama", 123456L, "pending")
        repo.settings.setPortfolioName("Portofolio Lama")
        repo.settings.setSetupDone(true)

        // Simulate process death after Room committed its new ledger and journal,
        // but before DataStore received the matching settings.
        repo.db.restoreJournal().put(
            RestoreJournal(
                mode = "pribadi",
                bersamaActive = true,
                activeSpace = "pribadi_istri",
                loggedInProfileId = profileId,
                portfolioName = "Portofolio Pulih",
                lastActiveAt = 1765500000000L
            )
        )
        repo.db.close()
        repo = AppRepository(context)

        assertTrue(repo.recoverPendingRestore())
        val restored = repo.settings.current()
        assertEquals("pribadi", restored.mode)
        assertTrue(restored.bersamaActive)
        assertEquals("pribadi_istri", restored.activeSpace)
        assertEquals(profileId, restored.loggedInProfileId)
        assertEquals("Portofolio Pulih", restored.portfolioName)
        assertTrue(restored.setupDone)
        assertEquals(1765500000000L, restored.lastActiveAt)
        assertNull(restored.inviteHash)
        assertNull(restored.inviteExpiresAt)
        assertEquals("none", restored.inviteStatus)
        assertNull(repo.db.restoreJournal().pending())

        assertFalse(repo.recoverPendingRestore())
        assertEquals("Portofolio Pulih", repo.settings.current().portfolioName)
    }

    @Test
    fun restoreKeepsCurrentDeviceCredentialsAndReattachesSessionByRole() = runBlocking {
        val activeId = repo.createProfile(
            name = "Akun Perangkat",
            role = "suami",
            email = "akun-baru@example.test",
            password = "password-baru-2026",
            pin = "1234"
        )
        repo.settings.setLoggedInProfile(activeId)
        repo.settings.setMode("pribadi")
        repo.settings.setActiveSpace("pribadi_suami")

        val exported = exportBackup(repo)
        val originalProfile = exported.profiles.single()
        val restorePayload = exported.copy(
            profiles = listOf(originalProfile.copy(id = 77L, email = "email-lama@example.test"))
        )

        importBackup(repo, restorePayload)

        val restored = repo.db.profiles().byId(77L)
        assertNotNull(restored)
        assertEquals("akun-baru@example.test", restored!!.email)
        assertNotNull(restored.passwordHash)
        assertNotNull(restored.pinHash)
        assertNotNull(repo.login("akun-baru@example.test", "password-baru-2026"))
        assertTrue(repo.checkPin(77L, "1234"))
        assertEquals(77L, repo.settings.current().loggedInProfileId)
        assertEquals("pribadi_suami", repo.settings.current().activeSpace)
        assertNull(repo.db.restoreJournal().pending())
    }
}
