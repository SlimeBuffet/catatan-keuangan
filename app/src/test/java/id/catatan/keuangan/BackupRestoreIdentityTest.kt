package id.catatan.keuangan

import android.content.Context
import id.catatan.keuangan.data.AppRepository
import id.catatan.keuangan.data.exportBackup
import id.catatan.keuangan.data.importBackup
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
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
    }
}
