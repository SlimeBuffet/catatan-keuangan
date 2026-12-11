package id.catatan.keuangan.data

import android.content.Context
import androidx.room.Room
import androidx.room.withTransaction
import id.catatan.keuangan.util.budgetRemaining
import id.catatan.keuangan.util.hashSecret
import id.catatan.keuangan.util.newSalt
import id.catatan.keuangan.util.rolloverFrom
import id.catatan.keuangan.util.sha256Hex
import id.catatan.keuangan.util.todayIso
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate
import java.time.YearMonth

class AppRepository(context: Context) {

    val db: AppDatabase = Room.databaseBuilder(
        context.applicationContext, AppDatabase::class.java, "catatan-keuangan.db"
    ).addMigrations(MIGRATION_1_2).build()
    // Code 6: fallbackToDestructiveMigration DIHAPUS — data pengguna tidak
    // boleh hilang saat naik versi DB. Migrasi 1→2 (parentId + warna + Motor)
    // terdaftar di atas; tanpa migrasi yang cocok Room akan menolak buka DB
    // daripada menghapusnya diam-diam.

    val settings = SettingsStore(context)

    // ---- Aliran data ----
    val profilesFlow: Flow<List<Profile>> = db.profiles().allFlow()
    val walletsFlow: Flow<List<Wallet>> = db.wallets().allFlow()
    val categoriesFlow: Flow<List<Category>> = db.categories().allFlow()
    val transactionsFlow: Flow<List<Transaction>> = db.transactions().allFlow()
    val billsFlow: Flow<List<Bill>> = db.bills().allFlow()
    val debtsFlow: Flow<List<Debt>> = db.debts().allFlow()
    val wishesFlow: Flow<List<Wish>> = db.wishes().allFlow()
    val budgetsFlow: Flow<List<Budget>> = db.budgets().allFlow()

    suspend fun ensureSeeded() {
        val existing = db.categories().all()
        if (existing.isEmpty()) {
            db.categories().insertAll(SeedCategories.all)
            return
        }
        backfillBuiltins(existing)
    }

    /**
     * Backfill kategori bawaan baru untuk pengguna lama (code 6, Opsi B).
     * ensureSeeded() lama hanya mengisi bila tabel kosong. Di sini:
     * - kategori 2 "Transport & Bensin" → "Bensin" + anak Motor (transaksi TIDAK dipindah);
     * - kategori bawaan yang hilang (Motor + anak + Perawatan Diri) disisipkan
     *   dengan id seed bila kosong, kalau tidak id kosong berikutnya;
     * - warna Tagihan lama #7C5CBF → #0F766E bila migrasi SQL belum sempat
     *   (pengaman ganda; migrasi 1→2 sudah melakukannya).
     */
    suspend fun backfillBuiltins(existing: List<Category>) {
        val byId = existing.associateBy { it.id }
        val cat2 = byId[2L]
        if (cat2 != null && cat2.name == "Transport & Bensin") {
            val motorId = byId.values.firstOrNull { it.name == "Motor" && it.kind == "keluar" }?.id
                ?: computeBuiltinBackfill(existing).firstOrNull { it.name == "Motor" }?.id
            db.categories().update(cat2.copy(name = "Bensin", parentId = motorId ?: SubcategoryIds.MOTOR))
        }
        val cat5 = byId[5L]
        if (cat5 != null && cat5.color.equals("#7C5CBF", ignoreCase = true)) {
            db.categories().update(cat5.copy(color = "#0F766E"))
        }
        val afterRename = db.categories().all()
        val inserts = computeBuiltinBackfill(afterRename)
        if (inserts.isNotEmpty()) db.categories().insertAll(inserts)
    }

    // ---- Kategori (tambah sendiri / hapus) ----
    // Mirip aplikasi web (addCategory / deleteCategory): kategori buatan
    // pengguna disimpan dengan isCustom = true dan id mulai 23 (id bawaan
    // 1–22 tidak boleh dipakai ulang/diubah). Kategori bawaan tidak bisa
    // dihapus; kategori buatan hanya bisa dihapus bila belum dipakai di
    // transaksi, batas belanja, atau tagihan.

    /** Tambah kategori buatan sendiri. Kembalikan Ok(id baru) atau Error(pesan). */
    suspend fun addCategory(name: String, kind: String, icon: String, color: String, parentId: Long? = null): AddResult {
        val cleanName = name.trim()
        validateCategoryName(cleanName)?.let { return AddResult.Error(it) }
        if (kind != "masuk" && kind != "keluar") {
            return AddResult.Error("Jenis kategori harus Uang Masuk atau Uang Keluar.")
        }
        if (!CategoryCatalog.iconKeys.contains(icon)) {
            return AddResult.Error("Ikon \"$icon\" tidak dikenal. Pilih ikon dari daftar.")
        }
        val cleanColor = color.trim().uppercase()
        if (!isValidHexColor(cleanColor)) {
            return AddResult.Error("Warna tidak dikenal. Pilih warna dari daftar.")
        }
        val existing = db.categories().all()
        if (existing.any { it.kind == kind && it.name.trim().equals(cleanName, ignoreCase = true) }) {
            return AddResult.Error("Kategori \"$cleanName\" sudah ada untuk ${if (kind == "masuk") "Uang Masuk" else "Uang Keluar"}.")
        }
        if (parentId != null) {
            val parent = existing.firstOrNull { it.id == parentId }
                ?: return AddResult.Error("Kategori induk tidak ditemukan.")
            if (parent.kind != kind) {
                return AddResult.Error("Induk \"${parent.name}\" itu untuk ${if (parent.kind == "masuk") "Uang Masuk" else "Uang Keluar"}, bukan $kind.")
            }
            if (parent.parentId != null) {
                return AddResult.Error("Kategori \"${parent.name}\" sudah jadi anak — sub-kategori hanya satu tingkat.")
            }
        }
        val newId = nextCustomCategoryId(existing.map { it.id })
        db.categories().insert(
            Category(id = newId, name = cleanName, kind = kind, icon = icon, color = cleanColor, isCustom = true, parentId = parentId)
        )
        return AddResult.Ok(newId)
    }

    /** Hapus kategori buatan sendiri. Ditolak bila bawaan atau sudah dipakai. */
    suspend fun deleteCategory(id: Long): AddResult {
        val cat = db.categories().byId(id)
            ?: return AddResult.Error("Kategori tidak ditemukan.")
        val reason = categoryDeleteBlockReason(
            cat,
            txCount = db.categories().countTransactions(id),
            budgetCount = db.categories().countBudgets(id),
            billCount = db.categories().countBills(id),
            childCount = db.categories().countChildren(id)
        )
        if (reason != null) return AddResult.Error(reason)
        db.categories().deleteById(id)
        return AddResult.Ok(id)
    }

    // ---- Profil & login ----
    // PIN boleh kosong (null): PIN hanya untuk buka kunci setelah aplikasi
    // terkunci otomatis 5 menit, jadi tidak ditanyakan saat daftar — pengguna
    // membuatnya nanti di Pengaturan → Profil & Keamanan → "Buat PIN".
    // Profil tanpa PIN tidak pernah dikunci (lihat checkLockOnResume).
    suspend fun createProfile(name: String, role: String, email: String?, password: String, pin: String?): Long {
        val salt = newSalt()
        val passHash = "$salt:${hashSecret(password, salt)}"
        val pinHash = pin?.takeIf { it.isNotEmpty() }?.let {
            val pinSalt = newSalt()
            "$pinSalt:${hashSecret(it, pinSalt)}"
        }
        return db.profiles().insert(
            Profile(name = name, role = role, email = email?.lowercase(), passwordHash = passHash, pinHash = pinHash)
        )
    }

    /** Profil berdasarkan email (untuk menolak email ganda saat daftar). */
    suspend fun profileByEmail(email: String): Profile? =
        db.profiles().byEmail(email.trim().lowercase())

    /** Apakah profil ini sudah punya PIN (untuk kunci otomatis + label tombol). */
    suspend fun hasPin(profileId: Long): Boolean =
        db.profiles().byId(profileId)?.pinHash != null

    /** Buat PIN pertama kali (profil yang daftar tanpa PIN). */
    suspend fun setPin(profileId: Long, newPin: String) {
        val p = db.profiles().byId(profileId) ?: return
        val salt = newSalt()
        db.profiles().update(p.copy(pinHash = "$salt:${hashSecret(newPin, salt)}"))
    }

    private fun checkSecret(stored: String?, secret: String): Boolean {
        if (stored == null) return false
        val parts = stored.split(":")
        if (parts.size != 2) return false
        return hashSecret(secret, parts[0]) == parts[1]
    }

    suspend fun login(email: String, password: String): Profile? {
        val p = db.profiles().byEmail(email.trim().lowercase()) ?: return null
        return if (checkSecret(p.passwordHash, password)) p else null
    }

    suspend fun checkPin(profileId: Long, pin: String): Boolean {
        val p = db.profiles().byId(profileId) ?: return false
        return checkSecret(p.pinHash, pin)
    }

    suspend fun changePassword(profileId: Long, oldPassword: String, newPassword: String): Boolean {
        val p = db.profiles().byId(profileId) ?: return false
        if (!checkSecret(p.passwordHash, oldPassword)) return false
        val salt = newSalt()
        db.profiles().update(p.copy(passwordHash = "$salt:${hashSecret(newPassword, salt)}"))
        return true
    }

    suspend fun changePin(profileId: Long, oldPin: String, newPin: String): Boolean {
        val p = db.profiles().byId(profileId) ?: return false
        if (!checkSecret(p.pinHash, oldPin)) return false
        val salt = newSalt()
        db.profiles().update(p.copy(pinHash = "$salt:${hashSecret(newPin, salt)}"))
        return true
    }

    suspend fun setPasswordForLegacyProfile(profileId: Long, newPassword: String, newPin: String) {
        val p = db.profiles().byId(profileId) ?: return
        val salt = newSalt()
        val pinSalt = newSalt()
        db.profiles().update(
            p.copy(
                passwordHash = "$salt:${hashSecret(newPassword, salt)}",
                pinHash = "$pinSalt:${hashSecret(newPin, pinSalt)}"
            )
        )
    }

    // ---- Transaksi uang (semua tulis dalam satu transaksi DB) ----

    sealed class AddResult {
        data class Ok(val id: Long) : AddResult()
        data class Error(val message: String) : AddResult()
    }

    /**
     * Tambah transaksi Masuk/Keluar + sesuaikan saldo dompet dalam satu transaksi DB.
     * Ditolak: jumlah <= 0, kategori arah berlawanan, dompet dari space lain.
     */
    suspend fun addTransaction(t: Transaction, priceEntry: PriceEntry? = null): AddResult {
        if (t.amount <= 0) return AddResult.Error("Jumlah harus lebih dari Rp 0.")
        val cat = db.categories().byId(t.categoryId)
            ?: return AddResult.Error("Kategori tidak ditemukan.")
        if (cat.kind != t.kind) {
            return AddResult.Error(
                if (t.kind == "masuk") "Kategori ${cat.name} itu untuk Uang Keluar, bukan Uang Masuk. Pilih kategori Uang Masuk."
                else "Kategori ${cat.name} itu untuk Uang Masuk, bukan Uang Keluar. Pilih kategori Uang Keluar."
            )
        }
        val wallet = db.wallets().byId(t.walletId)
            ?: return AddResult.Error("Dompet tidak ditemukan.")
        if (wallet.space != t.space) {
            return AddResult.Error("Dompet ini bukan dompet ${spaceLabel(t.space)}. Pilih dompet yang sama ruangnya.")
        }
        var newId = 0L
        db.withTransaction {
            newId = db.transactions().insert(t)
            val delta = if (t.kind == "masuk") t.amount else -t.amount
            db.wallets().adjustBalance(t.walletId, delta)
            if (priceEntry != null) db.prices().insert(priceEntry.copy(transactionId = newId))
        }
        return AddResult.Ok(newId)
    }

    /** Edit transaksi: balikkan efek lama, terapkan efek baru, dalam satu transaksi DB. */
    suspend fun updateTransaction(old: Transaction, new: Transaction): AddResult {
        if (new.amount <= 0) return AddResult.Error("Jumlah harus lebih dari Rp 0.")
        val cat = db.categories().byId(new.categoryId)
            ?: return AddResult.Error("Kategori tidak ditemukan.")
        if (cat.kind != new.kind) return AddResult.Error("Kategori ${cat.name} tidak cocok dengan jenis transaksi ini.")
        db.withTransaction {
            val oldDelta = if (old.kind == "masuk") old.amount else -old.amount
            db.wallets().adjustBalance(old.walletId, -oldDelta)
            val newDelta = if (new.kind == "masuk") new.amount else -new.amount
            db.wallets().adjustBalance(new.walletId, newDelta)
            db.transactions().update(new)
        }
        return AddResult.Ok(new.id)
    }

    /** Hapus transaksi: balikkan efek saldo, lalu hapus. */
    suspend fun deleteTransaction(id: Long) {
        val t = db.transactions().byId(id) ?: return
        db.withTransaction {
            val delta = if (t.kind == "masuk") t.amount else -t.amount
            db.wallets().adjustBalance(t.walletId, -delta)
            db.transactions().deleteById(id)
        }
    }

    /** Duplikat transaksi (Catat Lagi Seperti Ini) — tanggal hari ini, pencatat sama. */
    suspend fun duplicateTransaction(id: Long, enteredBy: String): AddResult {
        val t = db.transactions().byId(id) ?: return AddResult.Error("Transaksi tidak ditemukan.")
        return addTransaction(
            t.copy(id = 0, date = todayIso(), enteredBy = enteredBy, createdAt = System.currentTimeMillis())
        )
    }

    /** Transfer antar dompet: kurangi asal + tambah tujuan + catat. Bukan Masuk/Keluar. */
    suspend fun addTransfer(t: Transfer): AddResult {
        if (t.amount <= 0) return AddResult.Error("Jumlah harus lebih dari Rp 0.")
        val from = db.wallets().byId(t.fromWalletId)
            ?: return AddResult.Error("Dompet asal tidak ditemukan.")
        val to = db.wallets().byId(t.toWalletId)
            ?: return AddResult.Error("Dompet tujuan tidak ditemukan.")
        if (from.id == to.id) return AddResult.Error("Dompet asal dan tujuan tidak boleh sama.")
        if (from.space != to.space) {
            return AddResult.Error("Pindah uang tidak bisa antar ruang yang berbeda (${spaceLabel(from.space)} ke ${spaceLabel(to.space)}).")
        }
        if (t.space != from.space) {
            return AddResult.Error("Transfer ini harus dicatat di ${spaceLabel(from.space)}.")
        }
        db.withTransaction {
            db.wallets().adjustBalance(from.id, -t.amount)
            db.wallets().adjustBalance(to.id, t.amount)
            db.transfers().insert(t)
        }
        return AddResult.Ok(0)
    }

    // ---- Dompet ----
    suspend fun addWallet(w: Wallet): Long = db.wallets().insert(w)
    suspend fun updateWallet(w: Wallet) = db.wallets().update(w)
    suspend fun walletById(id: Long): Wallet? = db.wallets().byId(id)

    // ---- Batas Belanja ----
    suspend fun setBudget(b: Budget) { db.budgets().insert(b) }
    suspend fun removeBudget(categoryId: Long, month: String) { db.budgets().delete(categoryId, month) }
    suspend fun budgetsForMonth(month: String): List<Budget> = db.budgets().byMonth(month)

    /** Terpakai kategori di bulan itu (sesuai filter space; null = semua space).
     *  Bila kategori ini induk, terpakai anak-anaknya ikut dijumlahkan ke induk
     *  — TANPA dobel-hitung (tiap transaksi hanya di satu kategori). */
    suspend fun spentForCategory(categoryId: Long, month: String, space: String?): Long {
        val cats = db.categories().all()
        val ids = listOf(categoryId) + cats.filter { it.parentId == categoryId }.map { it.id }
        return if (space == null) db.transactions().spentByCategoryIdsMonthAllSpaces(ids, month)
        else db.transactions().spentByCategoryIdsMonth(ids, month, space)
    }

    /** Sisa bulan lalu (untuk rollover): batas + sisa lalu - terpakai lalu, minimal 0. */
    suspend fun carriedInFor(categoryId: Long, month: String, space: String?): Long {
        val prev = YearMonth.parse(month).minusMonths(1).toString()
        val prevBudget = db.budgets().one(categoryId, prev) ?: return 0L
        if (!prevBudget.rollover) return 0L
        val spentPrev = spentForCategory(categoryId, prev, space)
        return rolloverFrom(budgetRemaining(prevBudget.limitAmount, spentPrev, 0L))
    }

    /** Saran batas: rata-rata pengeluaran 3 bulan terakhir yang ada pengeluaran + bulan lalu. */
    suspend fun suggestLimit(categoryId: Long, month: String, space: String?): Long {
        val ym = YearMonth.parse(month)
        val months = (1..3).map { ym.minusMonths(it.toLong()).toString() }
        val spent = months.map { spentForCategory(categoryId, it, space) }
        val nonZero = spent.filter { it > 0 }
        if (nonZero.isEmpty()) return 0L
        return nonZero.sum() / nonZero.size
    }

    // ---- Tagihan ----
    suspend fun addBill(b: Bill): Long = db.bills().insert(b)
    suspend fun updateBill(b: Bill) = db.bills().update(b)
    suspend fun deleteBill(id: Long) = db.bills().deleteById(id)
    suspend fun billById(id: Long): Bill? = db.bills().byId(id)

    enum class BillStatus { TERLEWAT, JATUH_TEMPO, AKAN_DATANG, TERBAYAR, NONAKTIF }

    fun billStatus(bill: Bill, paidThisMonth: Boolean, today: LocalDate = LocalDate.now()): BillStatus {
        if (!bill.active) return BillStatus.NONAKTIF
        if (paidThisMonth) return BillStatus.TERBAYAR
        return when {
            today.dayOfMonth > bill.dueDay -> BillStatus.TERLEWAT
            today.dayOfMonth == bill.dueDay -> BillStatus.JATUH_TEMPO
            else -> BillStatus.AKAN_DATANG
        }
    }

    fun billStatusLabel(s: BillStatus): String = when (s) {
        BillStatus.TERLEWAT -> "Terlewat"
        BillStatus.JATUH_TEMPO -> "Jatuh tempo"
        BillStatus.AKAN_DATANG -> "Akan datang"
        BillStatus.TERBAYAR -> "Terbayar"
        BillStatus.NONAKTIF -> "Nonaktif"
    }

    /** Bayar tagihan: catat transaksi Keluar dari dompet + tandai lunas bulan ini. */
    suspend fun payBill(bill: Bill, walletId: Long, enteredBy: String, month: String): AddResult {
        val wallet = db.wallets().byId(walletId)
            ?: return AddResult.Error("Dompet tidak ditemukan.")
        if (bill.space != "bersama" && wallet.space != bill.space) {
            return AddResult.Error("Tagihan ini milik ${spaceLabel(bill.space)}, tidak bisa dibayar dari dompet ${spaceLabel(wallet.space)}.")
        }
        val catId = bill.categoryId ?: 5L // Tagihan
        val result = addTransaction(
            Transaction(
                kind = "keluar", amount = bill.amount, date = todayIso(),
                categoryId = catId, walletId = walletId, note = "Bayar ${bill.name}",
                enteredBy = enteredBy, space = wallet.space
            )
        )
        if (result is AddResult.Ok) {
            db.bills().markPaid(BillPayment(billId = bill.id, month = month, transactionId = result.id))
        }
        return result
    }

    suspend fun unpayBill(billId: Long, month: String) = db.bills().unmarkPaid(billId, month)
    suspend fun billPaymentsForMonth(month: String): List<BillPayment> = db.bills().paymentsForMonth(month)

    // ---- Cita-cita ----
    suspend fun addWish(w: Wish): Long = db.wishes().insert(w)
    suspend fun updateWish(w: Wish) = db.wishes().update(w)
    suspend fun deleteWish(id: Long) = db.wishes().deleteById(id)
    suspend fun savedForWish(wishId: Long): Long = db.wishes().savedFor(wishId)

    /** Setor ke cita-cita: kurangi dompet + tambah simpanan. Bukan Keluar. */
    suspend fun depositToWish(wishId: Long, walletId: Long, amount: Long): AddResult {
        if (amount <= 0) return AddResult.Error("Jumlah setor harus lebih dari Rp 0.")
        val wish = db.wishes().byId(wishId) ?: return AddResult.Error("Cita-cita tidak ditemukan.")
        val wallet = db.wallets().byId(walletId) ?: return AddResult.Error("Dompet tidak ditemukan.")
        if (wallet.space != wish.space) {
            return AddResult.Error("Dompet ini bukan dompet ${spaceLabel(wish.space)}.")
        }
        db.withTransaction {
            db.wallets().adjustBalance(walletId, -amount)
            db.wishes().insertDeposit(WishDeposit(wishId = wishId, walletId = walletId, amount = amount, date = todayIso()))
        }
        return AddResult.Ok(0)
    }

    // ---- Utang ----
    suspend fun addDebt(d: Debt): Long = db.debts().insert(d)
    suspend fun updateDebt(d: Debt) = db.debts().update(d)
    suspend fun deleteDebt(id: Long) = db.debts().deleteById(id)

    /** Catat pembayaran utang; bila dari dompet, dicatat juga sebagai transaksi Keluar. */
    suspend fun payDebt(debtId: Long, amount: Long, walletId: Long?, enteredBy: String, space: String): AddResult {
        if (amount <= 0) return AddResult.Error("Jumlah harus lebih dari Rp 0.")
        val debt = db.debts().byId(debtId) ?: return AddResult.Error("Utang tidak ditemukan.")
        var txId: Long? = null
        if (walletId != null) {
            val wallet = db.wallets().byId(walletId) ?: return AddResult.Error("Dompet tidak ditemukan.")
            if (wallet.space != debt.space) {
                return AddResult.Error("Utang ini milik ${spaceLabel(debt.space)}, tidak bisa dibayar dari dompet ${spaceLabel(wallet.space)}.")
            }
            val kind = if (debt.kind == "utang") "keluar" else "masuk"
            val catId = if (debt.kind == "utang") 10L else 15L // Lainnya
            val r = addTransaction(
                Transaction(kind = kind, amount = amount, date = todayIso(), categoryId = catId,
                    walletId = walletId, note = "Bayar ${debt.kind} ke ${debt.personName}",
                    enteredBy = enteredBy, space = space)
            )
            if (r is AddResult.Error) return r
            txId = (r as AddResult.Ok).id
        }
        db.withTransaction {
            db.debts().insertPayment(DebtPayment(debtId = debtId, amount = amount, date = todayIso(), transactionId = txId))
            db.debts().update(debt.copy(paidAmount = debt.paidAmount + amount))
        }
        return AddResult.Ok(0)
    }

    // ---- Harga (price entries) ----
    suspend fun addPriceEntry(p: PriceEntry) = db.prices().insert(p)
    suspend fun allPriceEntries(): List<PriceEntry> = db.prices().all()
    suspend fun priceHistory(itemKey: String): List<PriceEntry> = db.prices().historyFor(itemKey)

    // ---- Ringkasan ----
    suspend fun monthSummary(month: String, space: String): Pair<Long, Long> {
        val masuk = db.transactions().sumByKindMonth("masuk", month, space)
        val keluar = db.transactions().sumByKindMonth("keluar", month, space)
        return masuk to keluar
    }

    suspend fun dayTransactions(date: String, space: String): List<Transaction> =
        db.transactions().byDate(date, space)

    suspend fun transactionsForMonth(month: String): List<Transaction> =
        db.transactions().byMonth(month)

    fun spaceLabel(space: String): String = when (space) {
        "bersama" -> "Uang Bersama"
        "pribadi_suami" -> "Uang Pribadi Suami"
        "pribadi_istri" -> "Uang Pribadi Istri"
        else -> space
    }

    fun ownerLabel(owner: String): String = when (owner) {
        "suami" -> "Suami"
        "istri" -> "Istri"
        "bersama" -> "Bersama"
        else -> owner
    }

    // ---- Invite pasangan (tautan saja) ----
    /** Buat token undangan 32-byte; hanya hash SHA-256 yang disimpan. */
    suspend fun createInviteToken(): String {
        val bytes = ByteArray(32)
        java.security.SecureRandom().nextBytes(bytes)
        val token = bytes.joinToString("") { "%02x".format(it) }
        val expiresAt = System.currentTimeMillis() + 7L * 24 * 60 * 60 * 1000
        settings.setInvite(sha256Hex(token), expiresAt, "pending")
        return token
    }

    suspend fun verifyInviteToken(token: String): Boolean {
        val s = settings.current()
        if (s.inviteStatus != "pending") return false
        val exp = s.inviteExpiresAt ?: return false
        if (System.currentTimeMillis() > exp) {
            settings.setInvite(s.inviteHash, exp, "expired")
            return false
        }
        return s.inviteHash == sha256Hex(token)
    }

    suspend fun acceptInvite() {
        val s = settings.current()
        settings.setBersamaActive(true)
        settings.setMode("bersama")
        settings.setInvite(s.inviteHash, s.inviteExpiresAt, "accepted")
    }

    suspend fun rejectInvite() {
        val s = settings.current()
        settings.setInvite(s.inviteHash, s.inviteExpiresAt, "rejected")
    }

    suspend fun revokeInvite() {
        settings.setInvite(null, null, "revoked")
    }

    // ---- Hapus semua (untuk impor cadangan) ----
    suspend fun replaceAllData(action: suspend () -> Unit) {
        db.withTransaction {
            db.transactions().deleteAll()
            db.transfers().deleteAll()
            db.wallets().deleteAll()
            db.categories().deleteAll()
            db.budgets().deleteAll()
            db.bills().deleteAll()
            db.bills().deleteAllPayments()
            db.debts().deleteAll()
            db.debts().deleteAllPayments()
            db.wishes().deleteAll()
            db.wishes().deleteAllDeposits()
            db.prices().deleteAll()
            db.profiles().deleteAll()
            action()
        }
    }
}

// ---------------------------------------------------------------------------
// Aturan kategori — fungsi murni (tanpa database), bisa diuji unit di JVM.
// ---------------------------------------------------------------------------

/** Id berikutnya untuk kategori buatan: 23 bila belum ada, kalau tidak max+1. */
fun nextCustomCategoryId(existingIds: Collection<Long>): Long =
    (existingIds.maxOrNull() ?: 0L).coerceAtLeast(CategoryCatalog.BUILTIN_MAX_ID) + 1

/** Nama kategori: tidak kosong, maksimal 30 huruf (sama dengan aplikasi web). */
fun validateCategoryName(name: String): String? {
    val clean = name.trim()
    if (clean.isEmpty()) return "Isi dulu nama kategorinya."
    if (clean.length > CategoryCatalog.MAX_NAME_LENGTH) {
        return "Nama kategori maksimal ${CategoryCatalog.MAX_NAME_LENGTH} huruf."
    }
    return null
}

/** Warna hex bentuk #RRGGBB (mis. #E8720C). */
fun isValidHexColor(color: String): Boolean {
    val clean = color.trim()
    if (clean.length != 7 || !clean.startsWith("#")) return false
    return clean.substring(1).all { it in '0'..'9' || it in 'a'..'f' || it in 'A'..'F' }
}

/**
 * Alasan kategori TIDAK boleh dihapus, atau null bila boleh dihapus.
 * Bawaan (id 1–22) tidak pernah bisa dihapus; buatan sendiri hanya bisa
 * dihapus bila belum dipakai di transaksi, batas belanja, atau tagihan.
 */
fun categoryDeleteBlockReason(
    cat: Category,
    txCount: Long,
    budgetCount: Long,
    billCount: Long,
    childCount: Long = 0
): String? {
    if (!cat.isCustom || cat.id <= CategoryCatalog.BUILTIN_MAX_ID) {
        return "Kategori bawaan \"${cat.name}\" tidak bisa dihapus."
    }
    if (childCount > 0) {
        return "Kategori \"${cat.name}\" masih punya $childCount sub-kategori, jadi tidak bisa dihapus. Hapus dulu sub-kategorinya."
    }
    if (txCount > 0) {
        return "Kategori \"${cat.name}\" sudah dipakai di $txCount catatan, jadi tidak bisa dihapus."
    }
    if (budgetCount > 0) {
        return "Kategori \"${cat.name}\" sudah punya batas belanja, jadi tidak bisa dihapus."
    }
    if (billCount > 0) {
        return "Kategori \"${cat.name}\" sudah dipakai di tagihan, jadi tidak bisa dihapus."
    }
    return null
}
