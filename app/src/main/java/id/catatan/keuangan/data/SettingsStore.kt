package id.catatan.keuangan.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "pengaturan")

/** Pengaturan kecil di DataStore (bukan Room): mode, space aktif, invite, kunci otomatis. */
class SettingsStore(private val context: Context) {

    companion object {
        val MODE = stringPreferencesKey("mode") // bersama | pribadi
        val BERSAMA_ACTIVE = booleanPreferencesKey("bersama_active")
        val ACTIVE_SPACE = stringPreferencesKey("active_space") // bersama | pribadi_suami | pribadi_istri
        val SETUP_DONE = booleanPreferencesKey("setup_done")
        val LOGGED_IN_PROFILE = longPreferencesKey("logged_in_profile")
        val LAST_ACTIVE_AT = longPreferencesKey("last_active_at")
        val INVITE_HASH = stringPreferencesKey("invite_hash")
        val INVITE_EXPIRES_AT = longPreferencesKey("invite_expires_at")
        val INVITE_STATUS = stringPreferencesKey("invite_status") // none | pending | accepted | rejected | expired | revoked
        val PORTFOLIO_NAME = stringPreferencesKey("portfolio_name")
    }

    data class Settings(
        val mode: String = "bersama",
        val bersamaActive: Boolean = false,
        val activeSpace: String = "bersama",
        val setupDone: Boolean = false,
        val loggedInProfileId: Long? = null,
        val lastActiveAt: Long = 0L,
        val inviteHash: String? = null,
        val inviteExpiresAt: Long? = null,
        val inviteStatus: String = "none",
        val portfolioName: String = "Keuangan Keluarga"
    )

    val flow: Flow<Settings> = context.settingsDataStore.data.map { p ->
        Settings(
            mode = p[MODE] ?: "bersama",
            bersamaActive = p[BERSAMA_ACTIVE] ?: false,
            activeSpace = p[ACTIVE_SPACE] ?: "bersama",
            setupDone = p[SETUP_DONE] ?: false,
            loggedInProfileId = p[LOGGED_IN_PROFILE],
            lastActiveAt = p[LAST_ACTIVE_AT] ?: 0L,
            inviteHash = p[INVITE_HASH],
            inviteExpiresAt = p[INVITE_EXPIRES_AT],
            inviteStatus = p[INVITE_STATUS] ?: "none",
            portfolioName = p[PORTFOLIO_NAME] ?: "Keuangan Keluarga"
        )
    }

    suspend fun current(): Settings = flow.first()

    /**
     * Apply every preference affected by backup restore in one DataStore
     * transaction. The Room journal is cleared only after this edit succeeds.
     */
    suspend fun applyRestore(journal: RestoreJournal) = context.settingsDataStore.edit { prefs ->
        prefs[MODE] = journal.mode
        prefs[BERSAMA_ACTIVE] = journal.bersamaActive
        prefs[ACTIVE_SPACE] = journal.activeSpace
        prefs[SETUP_DONE] = true
        if (journal.loggedInProfileId == null) {
            prefs.remove(LOGGED_IN_PROFILE)
        } else {
            prefs[LOGGED_IN_PROFILE] = journal.loggedInProfileId
        }
        prefs[LAST_ACTIVE_AT] = journal.lastActiveAt
        prefs.remove(INVITE_HASH)
        prefs.remove(INVITE_EXPIRES_AT)
        prefs[INVITE_STATUS] = "none"
        prefs[PORTFOLIO_NAME] = journal.portfolioName
    }

    suspend fun setMode(mode: String) = context.settingsDataStore.edit { it[MODE] = mode }
    suspend fun setBersamaActive(v: Boolean) = context.settingsDataStore.edit { it[BERSAMA_ACTIVE] = v }
    suspend fun setActiveSpace(space: String) = context.settingsDataStore.edit { it[ACTIVE_SPACE] = space }
    suspend fun setSetupDone(v: Boolean) = context.settingsDataStore.edit { it[SETUP_DONE] = v }
    suspend fun setLoggedInProfile(id: Long?) = context.settingsDataStore.edit {
        if (id == null) it.remove(LOGGED_IN_PROFILE) else it[LOGGED_IN_PROFILE] = id
    }
    suspend fun touchActive() = context.settingsDataStore.edit { it[LAST_ACTIVE_AT] = System.currentTimeMillis() }
    suspend fun setInvite(hash: String?, expiresAt: Long?, status: String) =
        context.settingsDataStore.edit {
            if (hash == null) it.remove(INVITE_HASH) else it[INVITE_HASH] = hash
            if (expiresAt == null) it.remove(INVITE_EXPIRES_AT) else it[INVITE_EXPIRES_AT] = expiresAt
            it[INVITE_STATUS] = status
        }
    suspend fun setPortfolioName(name: String) = context.settingsDataStore.edit { it[PORTFOLIO_NAME] = name }
}
