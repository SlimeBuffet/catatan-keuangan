package id.catatan.keuangan.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import id.catatan.keuangan.data.AppRepository
import id.catatan.keuangan.data.Budget
import id.catatan.keuangan.data.Category
import id.catatan.keuangan.data.Profile
import id.catatan.keuangan.data.SettingsStore
import id.catatan.keuangan.data.Transaction
import id.catatan.keuangan.data.Wallet
import id.catatan.keuangan.util.budgetRemaining
import id.catatan.keuangan.util.rolloverFrom
import id.catatan.keuangan.util.todayIso
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.LocalDate

/**
 * Satu ViewModel untuk seluruh aplikasi (data kecil, 2 pengguna).
 * Menyimpan: pengaturan, profil login, space aktif, kunci otomatis 5 menit,
 * dan data form Catat Uang (jenis + tanggal yang diketuk di kalender).
 */
class AppViewModel(app: Application) : AndroidViewModel(app) {

    val repo = AppRepository(app)

    val ready = MutableStateFlow(false)
    val initializationError = MutableStateFlow<String?>(null)
    private val initializationMutex = Mutex()

    val settings: StateFlow<SettingsStore.Settings> =
        repo.settings.flow.stateIn(viewModelScope, SharingStarted.Eagerly, SettingsStore.Settings())

    val profiles: StateFlow<List<Profile>> =
        repo.profilesFlow.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val wallets: StateFlow<List<Wallet>> =
        repo.walletsFlow.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val categories: StateFlow<List<Category>> =
        repo.categoriesFlow.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val transactions: StateFlow<List<Transaction>> =
        repo.transactionsFlow.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    /** Transaksi yang terlihat di space aktif. */
    val visibleTransactions: StateFlow<List<Transaction>> = combine(
        transactions, settings
    ) { txs, s -> txs.filter { it.space == s.activeSpace } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    /** Dompet yang terlihat di space aktif. */
    val visibleWallets: StateFlow<List<Wallet>> = combine(
        wallets, settings
    ) { ws, s -> ws.filter { it.space == s.activeSpace } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val me: StateFlow<Profile?> = combine(profiles, settings) { ps, s ->
        ps.firstOrNull { it.id == s.loggedInProfileId }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    /**
     * Jumlah batas belanja bulan ini yang TERLEWATI (badge drawer, P1-4).
     * Anak sub-kategori ikut dijumlahkan ke induk (tanpa dobel-hitung);
     * rollover bulan lalu ikut dihitung seperti di layar Batas Belanja.
     */
    val overBudgetCount: StateFlow<Int> = combine(
        repo.budgetsFlow, transactions, settings, categories
    ) { budgets, txs, s, cats ->
        val month = LocalDate.now().let { "${it.year}-${it.monthValue.toString().padStart(2, '0')}" }
        val prev = java.time.YearMonth.parse(month).minusMonths(1).toString()
        budgets.filter { it.month == month }.count { b ->
            val ids = listOf(b.categoryId) + cats.filter { it.parentId == b.categoryId }.map { it.id }
            fun spent(m: String) = txs.filter {
                it.kind == "keluar" && it.categoryId in ids && it.date.startsWith(m) && it.space == s.activeSpace
            }.sumOf { it.amount }
            val prevB = budgets.firstOrNull { it.categoryId == b.categoryId && it.month == prev }
            val carried = if (prevB?.rollover == true) rolloverFrom(budgetRemaining(prevB.limitAmount, spent(prev), 0L)) else 0L
            spent(month) > b.limitAmount + carried
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, 0)

    // ---- Status layar ----
    val locked = MutableStateFlow(false)
    val message = MutableStateFlow<String?>(null)
    val pendingInviteToken = MutableStateFlow<String?>(null)

    // ---- Form Catat Uang (diisi dari Beranda / Kalender / Riwayat) ----
    val addKind = MutableStateFlow("keluar")
    val addDate = MutableStateFlow(todayIso())
    val editTxId = MutableStateFlow<Long?>(null)

    fun openAdd(kind: String, date: String = todayIso()) {
        addKind.value = kind
        addDate.value = date
        editTxId.value = null
    }

    fun openEdit(txId: Long) {
        editTxId.value = txId
    }

    fun showMessage(text: String) { message.value = text }
    fun clearMessage() { message.value = null }

    init {
        retryInitialization()
    }

    /**
     * Replay any committed restore journal and finish normal initialization
     * before the UI exposes settings and financial records.
     */
    fun beginRestore() {
        ready.value = false
        initializationError.value = null
    }

    fun completeRestore() {
        ready.value = true
        initializationError.value = null
    }

    fun retryInitialization() {
        // Switch the UI gate synchronously; do not briefly expose mixed
        // Room/DataStore state while recovery is scheduled on the ViewModel scope.
        ready.value = false
        initializationError.value = null
        viewModelScope.launch {
            initializationMutex.withLock {
                try {
                    repo.recoverPendingRestore()
                    repo.ensureSeeded()
                    ready.value = true
                } catch (error: Exception) {
                    initializationError.value =
                        error.message ?: "Penyimpanan data belum bisa dipulihkan."
                }
            }
        }
    }

    fun touchActive() {
        viewModelScope.launch { repo.settings.touchActive() }
    }

    /** Dipanggil saat aplikasi kembali ke depan: kunci bila sudah > 5 menit tidak dipakai.
     *  Profil yang belum punya PIN TIDAK PERNAH dikunci — tidak ada yang bisa
     *  membukanya — jadi cukup perbarui waktu aktif. */
    fun checkLockOnResume() {
        viewModelScope.launch {
            val s = repo.settings.current()
            val id = s.loggedInProfileId ?: return@launch
            if (!s.setupDone) return@launch
            val idleMs = System.currentTimeMillis() - s.lastActiveAt
            if (s.lastActiveAt > 0 && idleMs > 5 * 60 * 1000) {
                if (repo.hasPin(id)) {
                    locked.value = true
                } else {
                    repo.settings.touchActive()
                }
            } else {
                repo.settings.touchActive()
            }
        }
    }

    fun unlock() {
        locked.value = false
        touchActive()
    }

    fun logout() {
        viewModelScope.launch {
            repo.settings.setLoggedInProfile(null)
            locked.value = false
        }
    }

    fun setActiveSpace(space: String) {
        viewModelScope.launch { repo.settings.setActiveSpace(space) }
    }

    /** Hari ini, untuk tombol "Hari ini" di form. */
    fun isToday(dateIso: String): Boolean = dateIso == todayIso()

    fun monthOf(dateIso: String): String = dateIso.substring(0, 7)

    fun today(): LocalDate = LocalDate.now()
}
