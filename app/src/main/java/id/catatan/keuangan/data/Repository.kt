package id.catatan.keuangan.data

import android.content.Context
import androidx.room.Room
import androidx.room.withTransaction
import id.catatan.keuangan.util.budgetRemaining
import id.catatan.keuangan.util.hashSecret
import id.catatan.keuangan.util.newSalt
import id.catatan.keuangan.util.rolloverFrom
import id.catatan.keuangan.util.sha256Hex
import id.catatan.keuangan.util.SecretHashStatus
import id.catatan.keuangan.util.verifySecretStatus
import id.catatan.keuangan.util.todayIso
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate
import java.time.YearMonth

class AppRepository(context: Context) {

    val db: AppDatabase = Room.databaseBuilder(
        context.applicationContext, AppDatabase::class.java, "catatan-keuangan.db"
    ).addMigrations(MIGRATION_1_2, MIGRATION_2_3).build()
    // Code 6: fallbackToDestructiveMigration DIHAPUS — data pengguna tidak
    // boleh hilang saat naik versi DB. Migrasi 1→2 (kategori) dan 2→3
    // (durable restore journal) terdaftar di atas; tanpa migrasi yang cocok Room akan menolak buka DB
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

    /**
     * Pastikan kategori lama, kategori bawaan Code 6, dan taksonomi lengkap
     * tersedia. Semua penyisipan dijalankan atomik dan idempoten; kategori
     * yang sudah ada (termasuk kategori buatan pengguna) tidak ditimpa.
     */
    suspend fun ensureSeeded() {
        db.withTransaction {
            val existing = db.categories().all()
            if (existing.isEmpty()) {
                db.categories().insertAll(SeedCategories.all)
            } else {
                backfillBuiltins(existing)
            }

            val current = db.categories().all()
            val additions = CompleteCategoryTaxonomy.missingFrom(current)
            if (additions.isNotEmpty()) {
                db.categories().insertAll(additions)
            }
        }
    }

    /**
     * Complete a restore whose Room transaction committed before its DataStore
     * settings update finished. The journal is removed only after the atomic
     * DataStore edit succeeds, so retrying after process death is safe.
     */
    suspend fun recoverPendingRestore(): Boolean {
        val journal = db.restoreJournal().pending() ?: return false
        settings.applyRestore(journal)
        db.withTransaction {
            db.restoreJournal().deleteAll()
        }
        return true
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

    private fun secretHashStatus(stored: String?, secret: String): SecretHashStatus {
        if (stored == null) return SecretHashStatus.INVALID
        val parts = stored.split(":")
        if (parts.size != 2) return SecretHashStatus.INVALID
        return verifySecretStatus(secret, parts[0], parts[1])
    }

    private fun checkSecret(stored: String?, secret: String): Boolean =
        secretHashStatus(stored, secret) != SecretHashStatus.INVALID

    /** Successful legacy authentication upgrades the old fast hash without asking for a reset. */
    suspend fun login(email: String, password: String): Profile? {
        val p = db.profiles().byEmail(email.trim().lowercase()) ?: return null
        return when (secretHashStatus(p.passwordHash, password)) {
            SecretHashStatus.INVALID -> null
            SecretHashStatus.PBKDF2 -> p
            SecretHashStatus.LEGACY_SHA256 -> {
                val salt = newSalt()
                val upgraded = p.copy(passwordHash = "$salt:${hashSecret(password, salt)}")
                db.profiles().update(upgraded)
                upgraded
            }
        }
    }

    /** PIN is convenience-lock protection; upgrade legacy hashes on successful use too. */
    suspend fun checkPin(profileId: Long, pin: String): Boolean {
        val p = db.profiles().byId(profileId) ?: return false
        return when (secretHashStatus(p.pinHash, pin)) {
            SecretHashStatus.INVALID -> false
            SecretHashStatus.PBKDF2 -> true
            SecretHashStatus.LEGACY_SHA256 -> {
                val salt = newSalt()
                db.profiles().update(p.copy(pinHash = "$salt:${hashSecret(pin, salt)}"))
                true
            }
        }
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
        if (t.kind != "masuk" && t.kind != "keluar") return AddResult.Error("Jenis transaksi tidak dikenal.")
        val cat = db.categories().byId(t.categoryId)
            ?: return AddResult.Error("Kategori tidak ditemukan.")
        if (cat.kind != t.kind) {
            return AddResult.Error(
                if (t.kind == "masuk") "Kategori ${cat.name} itu untuk Uang Keluar, bukan Uang Masuk. Pilih kategori Uang Masuk."
                else "Kategori ${cat.name} itu untuk Uang Masuk, bukan Uang Keluar. Pilih kategori Uang Keluar."
            )
        }

        var result: AddResult = AddResult.Error("Transaksi tidak dapat disimpan.")
        db.withTransaction {
            val wallet = db.wallets().byId(t.walletId)
            if (wallet == null) {
                result = AddResult.Error("Dompet tidak ditemukan.")
                return@withTransaction
            }
            if (wallet.space != t.space) {
                result = AddResult.Error("Dompet ini bukan dompet ${spaceLabel(t.space)}. Pilih dompet yang sama ruangnya.")
                return@withTransaction
            }
            if (t.kind == "keluar" && db.wallets().withdrawIfEnough(t.walletId, t.amount) == 0) {
                result = AddResult.Error("Saldo dompet tidak cukup untuk transaksi ini.")
                return@withTransaction
            }

            if (t.kind == "masuk" && db.wallets().increaseBalanceIfSafe(t.walletId, t.amount) == 0) {
                result = AddResult.Error("Saldo dompet akan melewati batas maksimum Rupiah yang dapat disimpan.")
                return@withTransaction
            }

            val newId = db.transactions().insert(t)
            if (priceEntry != null) db.prices().insert(priceEntry.copy(transactionId = newId))
            result = AddResult.Ok(newId)
        }
        return result
    }

    /**
     * Simpan seluruh baris satu struk sebagai satu operasi keuangan atomik.
     * Tidak ada transaksi maupun mutasi saldo yang tertinggal bila satu
     * kategori, dompet, atau item tidak valid.
     */
    suspend fun addReceiptTransactionsAtomically(
        entries: List<Pair<Transaction, PriceEntry>>
    ): AddResult {
        if (entries.isEmpty()) return AddResult.Error("Tidak ada barang untuk disimpan.")

        val first = entries.first().first
        if (first.kind != "keluar") {
            return AddResult.Error("Foto struk hanya boleh membuat transaksi Uang Keluar.")
        }

        var totalAmount = 0L
        for ((transaction, _) in entries) {
            if (transaction.kind != "keluar") {
                return AddResult.Error("Semua baris struk harus berupa Uang Keluar.")
            }
            if (transaction.amount <= 0) {
                return AddResult.Error("Setiap barang harus memiliki jumlah lebih dari Rp 0.")
            }
            if (transaction.walletId != first.walletId || transaction.space != first.space) {
                return AddResult.Error("Semua barang dalam satu struk harus memakai dompet dan ruang yang sama.")
            }
            try {
                totalAmount = Math.addExact(totalAmount, transaction.amount)
            } catch (_: ArithmeticException) {
                return AddResult.Error("Total struk terlalu besar untuk disimpan.")
            }
        }

        var result: AddResult = AddResult.Error("Struk tidak dapat disimpan.")
        db.withTransaction {
            val wallet = db.wallets().byId(first.walletId)
            if (wallet == null) {
                result = AddResult.Error("Dompet tidak ditemukan.")
                return@withTransaction
            }
            if (wallet.space != first.space) {
                result = AddResult.Error("Dompet tidak sesuai dengan ruang aktif.")
                return@withTransaction
            }

            for ((transaction, priceEntry) in entries) {
                val category = db.categories().byId(transaction.categoryId)
                if (category == null || category.kind != "keluar") {
                    result = AddResult.Error("Kategori untuk barang \"${transaction.priceItemName ?: "struk"}\" tidak ditemukan atau bukan kategori Uang Keluar.")
                    return@withTransaction
                }
                val expectedItemTotal = try {
                    Math.multiplyExact(priceEntry.quantity.toLong(), priceEntry.unitPrice)
                } catch (_: ArithmeticException) {
                    result = AddResult.Error("Jumlah atau harga barang terlalu besar.")
                    return@withTransaction
                }
                if (
                    priceEntry.quantity <= 0 || priceEntry.unitPrice <= 0 ||
                    priceEntry.itemName.isBlank() || priceEntry.space != first.space ||
                    priceEntry.date != transaction.date ||
                    priceEntry.itemName.trim() != transaction.priceItemName?.trim() ||
                    transaction.priceItemQuantity != priceEntry.quantity ||
                    transaction.priceItemUnitPrice != priceEntry.unitPrice ||
                    transaction.amount != expectedItemTotal
                ) {
                    result = AddResult.Error("Data harga barang \"${priceEntry.itemName}\" tidak konsisten dengan transaksi struk.")
                    return@withTransaction
                }
            }

            if (db.wallets().withdrawIfEnough(first.walletId, totalAmount) == 0) {
                result = AddResult.Error("Saldo dompet tidak cukup untuk menyimpan seluruh struk sebesar ${id.catatan.keuangan.util.formatRupiah(totalAmount)}.")
                return@withTransaction
            }

            var firstId = 0L
            for ((transaction, priceEntry) in entries) {
                val transactionId = db.transactions().insert(transaction)
                if (firstId == 0L) firstId = transactionId
                db.prices().insert(priceEntry.copy(transactionId = transactionId))
            }
            result = AddResult.Ok(firstId)
        }
        return result
    }

    /** Edit transaksi: balikkan efek lama, terapkan efek baru, dalam satu transaksi DB. */
    /** Edit transaksi: balikkan efek lama, terapkan efek baru, dan perbarui riwayat barang secara atomik. */
    suspend fun updateTransaction(
        old: Transaction,
        new: Transaction,
        priceEntry: PriceEntry? = null
    ): AddResult {
        if (new.id != old.id) return AddResult.Error("ID transaksi tidak boleh berubah saat diedit.")
        if (new.amount <= 0) return AddResult.Error("Jumlah harus lebih dari Rp 0.")
        if (new.kind != "masuk" && new.kind != "keluar") return AddResult.Error("Jenis transaksi tidak dikenal.")
        val cat = db.categories().byId(new.categoryId)
            ?: return AddResult.Error("Kategori tidak ditemukan.")
        if (cat.kind != new.kind) return AddResult.Error("Kategori ${cat.name} tidak cocok dengan jenis transaksi ini.")

        if (priceEntry != null) {
            val expectedTotal = try {
                Math.multiplyExact(priceEntry.quantity.toLong(), priceEntry.unitPrice)
            } catch (_: ArithmeticException) {
                return AddResult.Error("Jumlah atau harga barang terlalu besar.")
            }
            if (
                priceEntry.quantity <= 0 || priceEntry.unitPrice <= 0 ||
                priceEntry.itemName.isBlank() || priceEntry.space != new.space ||
                priceEntry.date != new.date ||
                priceEntry.itemName.trim() != new.priceItemName?.trim() ||
                new.priceItemQuantity != priceEntry.quantity ||
                new.priceItemUnitPrice != priceEntry.unitPrice ||
                new.amount != expectedTotal
            ) {
                return AddResult.Error("Data harga barang tidak konsisten dengan transaksi.")
            }
        }

        var result: AddResult = AddResult.Error("Transaksi tidak dapat diperbarui.")
        db.withTransaction {
            val persisted = db.transactions().byId(old.id)
            if (persisted == null) {
                result = AddResult.Error("Transaksi lama tidak ditemukan. Muat ulang daftar transaksi.")
                return@withTransaction
            }
            if (db.bills().paymentByTransactionId(persisted.id) != null ||
                db.debts().paymentByTransactionId(persisted.id) != null
            ) {
                result = AddResult.Error("Transaksi ini adalah pembayaran tagihan/utang. Ubah dari menu pembayaran agar catatan tetap sinkron.")
                return@withTransaction
            }

            val previousWallet = db.wallets().byId(persisted.walletId)
            if (previousWallet == null) {
                result = AddResult.Error("Dompet transaksi lama tidak ditemukan.")
                return@withTransaction
            }
            val nextWallet = db.wallets().byId(new.walletId)
            if (nextWallet == null) {
                result = AddResult.Error("Dompet baru tidak ditemukan.")
                return@withTransaction
            }
            if (nextWallet.space != new.space) {
                result = AddResult.Error("Dompet baru tidak sesuai dengan ruang transaksi.")
                return@withTransaction
            }
            if (persisted.kind != "masuk" && persisted.kind != "keluar") {
                result = AddResult.Error("Jenis transaksi lama tidak dikenal; saldo tidak diubah.")
                return@withTransaction
            }

            // Remove the old effect safely. An income cannot be reversed after its
            // funds have already been spent from that wallet.
            if (persisted.kind == "masuk") {
                if (db.wallets().withdrawIfEnough(persisted.walletId, persisted.amount) == 0) {
                    result = AddResult.Error("Saldo dari uang masuk ini sudah terpakai. Catatan tidak dapat dikurangi atau dipindahkan karena akan membuat saldo dompet negatif.")
                    return@withTransaction
                }
            } else if (db.wallets().increaseBalanceIfSafe(persisted.walletId, persisted.amount) == 0) {
                result = AddResult.Error("Pengembalian transaksi akan melewati batas maksimum saldo Rupiah.")
                return@withTransaction
            }

            val newEffectApplied = if (new.kind == "keluar") {
                db.wallets().withdrawIfEnough(new.walletId, new.amount) > 0
            } else {
                db.wallets().increaseBalanceIfSafe(new.walletId, new.amount) > 0
            }

            if (!newEffectApplied) {
                // Roll back the old effect explicitly; Room commits normal returns.
                val rollbackSucceeded = if (persisted.kind == "masuk") {
                    db.wallets().increaseBalanceIfSafe(persisted.walletId, persisted.amount) > 0
                } else {
                    db.wallets().withdrawIfEnough(persisted.walletId, persisted.amount) > 0
                }
                check(rollbackSucceeded) { "Gagal membatalkan perubahan saldo transaksi; transaksi Room harus di-rollback." }
                result = if (new.kind == "masuk") {
                    AddResult.Error("Saldo dompet baru akan melewati batas maksimum Rupiah yang dapat disimpan.")
                } else {
                    AddResult.Error("Saldo dompet tidak cukup setelah perubahan transaksi.")
                }
                return@withTransaction
            }

            db.transactions().update(new)
            db.prices().deleteByTransactionId(new.id)
            if (priceEntry != null) db.prices().insert(priceEntry.copy(transactionId = new.id))
            result = AddResult.Ok(new.id)
        }
        return result
    }

    /** Hapus transaksi hanya setelah dampak saldo dapat dibalik tanpa membuat saldo negatif. */
    private suspend fun deleteTransactionInTransaction(id: Long): Boolean {
        val transaction = db.transactions().byId(id) ?: return true
        val wallet = db.wallets().byId(transaction.walletId) ?: return false

        when (transaction.kind) {
            "masuk" -> {
                // Do not erase an income record after its proceeds have already been spent.
                if (db.wallets().withdrawIfEnough(wallet.id, transaction.amount) == 0) return false
            }
            "keluar" -> {
                if (db.wallets().increaseBalanceIfSafe(wallet.id, transaction.amount) == 0) return false
            }
            else -> return false
        }

        db.bills().paymentByTransactionId(id)?.let { payment ->
            db.bills().unmarkPaid(payment.billId, payment.month)
        }
        db.debts().paymentByTransactionId(id)?.let { payment ->
            db.debts().byId(payment.debtId)?.let { debt ->
                db.debts().update(debt.copy(paidAmount = (debt.paidAmount - payment.amount).coerceAtLeast(0L)))
            }
            db.debts().deletePaymentById(payment.id)
        }
        db.prices().deleteByTransactionId(id)
        db.transactions().deleteById(id)
        return true
    }

    suspend fun deleteTransaction(id: Long): AddResult {
        var deleted = false
        db.withTransaction { deleted = deleteTransactionInTransaction(id) }
        return if (deleted) AddResult.Ok(id) else {
            AddResult.Error("Saldo dompet sudah tidak cukup untuk membalikkan uang masuk ini. Catatan tidak dihapus agar saldo tidak menjadi negatif.")
        }
    }

    /** Duplikat transaksi (Catat Lagi Seperti Ini) — tanggal hari ini, pencatat sama. */
    suspend fun duplicateTransaction(id: Long, enteredBy: String): AddResult {
        val t = db.transactions().byId(id) ?: return AddResult.Error("Transaksi tidak ditemukan.")
        val date = todayIso()
        val priceEntry = t.priceItemName?.let { name ->
            PriceEntry(
                itemKey = name.trim().lowercase() + "|" + (t.priceItemVariant ?: ""),
                itemName = name.trim(),
                quantity = t.priceItemQuantity ?: 1,
                unitPrice = t.priceItemUnitPrice ?: t.amount,
                variant = t.priceItemVariant,
                date = date,
                source = t.priceItemSource ?: "manual",
                space = t.space,
                enteredBy = enteredBy
            )
        }
        return addTransaction(
            t.copy(id = 0, date = date, enteredBy = enteredBy, createdAt = System.currentTimeMillis()),
            priceEntry
        )
    }

    /** Transfer antar dompet: kurangi asal + tambah tujuan + catat. Bukan Masuk/Keluar. */
    suspend fun addTransfer(t: Transfer): AddResult {
        if (t.amount <= 0) return AddResult.Error("Jumlah harus lebih dari Rp 0.")
        if (t.fromWalletId == t.toWalletId) return AddResult.Error("Dompet asal dan tujuan tidak boleh sama.")
        var result: AddResult = AddResult.Error("Transfer tidak dapat disimpan.")
        db.withTransaction {
            val from = db.wallets().byId(t.fromWalletId)
            val to = db.wallets().byId(t.toWalletId)
            if (from == null) {
                result = AddResult.Error("Dompet asal tidak ditemukan.")
                return@withTransaction
            }
            if (to == null) {
                result = AddResult.Error("Dompet tujuan tidak ditemukan.")
                return@withTransaction
            }
            if (from.space != to.space) {
                result = AddResult.Error("Pindah uang tidak bisa antar ruang yang berbeda (${spaceLabel(from.space)} ke ${spaceLabel(to.space)}).")
                return@withTransaction
            }
            if (t.space != from.space) {
                result = AddResult.Error("Transfer ini harus dicatat di ${spaceLabel(from.space)}.")
                return@withTransaction
            }
            if (db.wallets().withdrawIfEnough(from.id, t.amount) == 0) {
                result = AddResult.Error("Saldo dompet asal tidak cukup untuk transfer ini.")
                return@withTransaction
            }
            if (db.wallets().increaseBalanceIfSafe(to.id, t.amount) == 0) {
                val restored = db.wallets().increaseBalanceIfSafe(from.id, t.amount) > 0
                check(restored) { "Gagal mengembalikan saldo asal transfer; transaksi Room harus di-rollback." }
                result = AddResult.Error("Saldo dompet tujuan akan melewati batas maksimum Rupiah yang dapat disimpan.")
                return@withTransaction
            }
            db.transfers().insert(t)
            result = AddResult.Ok(0)
        }
        return result
    }

    // ---- Dompet ----
    suspend fun addWallet(w: Wallet): Long = db.wallets().insert(w)
    suspend fun updateWallet(w: Wallet) = db.wallets().update(w)
    suspend fun walletById(id: Long): Wallet? = db.wallets().byId(id)

    // ---- Batas Belanja ----
    suspend fun setBudget(b: Budget) {
        require(b.limitAmount > 0) { "Batas belanja harus lebih dari Rp 0." }
        db.withTransaction {
            // One logical budget per category/month/owner/space. Clean up any
            // historical duplicates while keeping the stable row ID.
            val existing = db.budgets().byScope(b.categoryId, b.month, b.owner, b.space)
                .firstOrNull()
            db.budgets().deleteByScope(b.categoryId, b.month, b.owner, b.space)
            db.budgets().insert(b.copy(id = existing?.id ?: 0L))
        }
    }
    suspend fun removeBudget(id: Long) {
        db.budgets().deleteById(id)
    }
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
    suspend fun carriedInFor(
        categoryId: Long,
        month: String,
        space: String?,
        owner: String? = null
    ): Long {
        val prev = YearMonth.parse(month).minusMonths(1).toString()
        val prevBudget = db.budgets().one(categoryId, prev, space, owner) ?: return 0L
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
        if (month.length != 7) return AddResult.Error("Bulan pembayaran tidak valid.")
        var result: AddResult = AddResult.Error("Pembayaran tagihan tidak dapat disimpan.")
        db.withTransaction {
            val currentBill = db.bills().byId(bill.id)
            if (currentBill == null) {
                result = AddResult.Error("Tagihan tidak ditemukan.")
                return@withTransaction
            }
            if (!currentBill.active) {
                result = AddResult.Error("Tagihan ini sudah tidak aktif.")
                return@withTransaction
            }
            if (currentBill.amount <= 0) {
                result = AddResult.Error("Jumlah tagihan harus lebih dari Rp 0.")
                return@withTransaction
            }
            if (db.bills().paymentByMonth(currentBill.id, month) != null) {
                result = AddResult.Error("Tagihan ini sudah ditandai lunas untuk bulan tersebut.")
                return@withTransaction
            }
            val wallet = db.wallets().byId(walletId)
            if (wallet == null) {
                result = AddResult.Error("Dompet tidak ditemukan.")
                return@withTransaction
            }
            if (currentBill.space != "bersama" && wallet.space != currentBill.space) {
                result = AddResult.Error("Tagihan ini milik ${spaceLabel(currentBill.space)}, tidak bisa dibayar dari dompet ${spaceLabel(wallet.space)}.")
                return@withTransaction
            }
            val categoryId = currentBill.categoryId ?: 5L
            val category = db.categories().byId(categoryId)
            if (category == null || category.kind != "keluar") {
                result = AddResult.Error("Kategori pengeluaran tagihan tidak ditemukan atau tidak valid.")
                return@withTransaction
            }
            if (db.wallets().withdrawIfEnough(walletId, currentBill.amount) == 0) {
                result = AddResult.Error("Saldo dompet tidak cukup untuk membayar tagihan ini.")
                return@withTransaction
            }

            val transactionId = db.transactions().insert(
                Transaction(
                    kind = "keluar", amount = currentBill.amount, date = todayIso(),
                    categoryId = categoryId, walletId = walletId, note = "Bayar ${currentBill.name}",
                    enteredBy = enteredBy, space = wallet.space
                )
            )
            db.bills().markPaid(BillPayment(billId = currentBill.id, month = month, transactionId = transactionId))
            result = AddResult.Ok(transactionId)
        }
        return result
    }

    suspend fun unpayBill(billId: Long, month: String): AddResult {
        var result: AddResult = AddResult.Error("Status pembayaran tagihan tidak dapat diperbarui.")
        db.withTransaction {
            val payment = db.bills().paymentByMonth(billId, month)
            if (payment == null) {
                result = AddResult.Ok(0)
                return@withTransaction
            }
            val transactionDeleted = payment.transactionId?.let { deleteTransactionInTransaction(it) } ?: true
            if (!transactionDeleted) {
                result = AddResult.Error("Pembayaran tidak dapat dibatalkan karena saldo dompet tidak cukup untuk memulihkan transaksi terkait.")
                return@withTransaction
            }
            db.bills().unmarkPaid(billId, month)
            result = AddResult.Ok(payment.transactionId ?: 0L)
        }
        return result
    }
    suspend fun billPaymentsForMonth(month: String): List<BillPayment> = db.bills().paymentsForMonth(month)

    // ---- Cita-cita ----
    suspend fun addWish(w: Wish): Long = db.wishes().insert(w)
    suspend fun updateWish(w: Wish) = db.wishes().update(w)
    /**
     * Hapus target dan kembalikan seluruh setoran ke dompet asal.
     * Pengembalian dan penghapusan catatan berjalan atomik agar saldo tidak hilang.
     */
    /**
     * Hapus target dan kembalikan seluruh setoran ke dompet asal.
     * Refund dipreflight per dompet agar kegagalan satu refund tidak meninggalkan
     * sebagian saldo berubah; seluruh perubahan tetap di satu transaksi Room.
     */
    suspend fun deleteWish(id: Long): AddResult {
        var result: AddResult = AddResult.Error("Cita-cita tidak dapat dihapus.")
        try {
            db.withTransaction {
                if (db.wishes().byId(id) == null) {
                    result = AddResult.Error("Cita-cita tidak ditemukan.")
                    return@withTransaction
                }
                val deposits = db.wishes().depositsForWish(id)
                val refunds = linkedMapOf<Long, Long>()
                for (deposit in deposits) {
                    if (deposit.amount <= 0L) {
                        result = AddResult.Error("Ada setoran yang tidak valid. Cita-cita tidak dihapus agar catatan uang tetap aman.")
                        return@withTransaction
                    }
                    val nextTotal = try {
                        Math.addExact(refunds[deposit.walletId] ?: 0L, deposit.amount)
                    } catch (_: ArithmeticException) {
                        result = AddResult.Error("Total pengembalian setoran terlalu besar untuk disimpan.")
                        return@withTransaction
                    }
                    refunds[deposit.walletId] = nextTotal
                }

                for ((walletId, totalRefund) in refunds) {
                    val wallet = db.wallets().byId(walletId)
                    if (wallet == null) {
                        result = AddResult.Error("Dompet asal setoran tidak ditemukan. Cita-cita tidak dihapus agar dana tidak hilang.")
                        return@withTransaction
                    }
                    if (wallet.balance < 0L || wallet.balance > Long.MAX_VALUE - totalRefund) {
                        result = AddResult.Error("Pengembalian setoran akan melewati batas maksimum saldo dompet. Cita-cita tidak dihapus.")
                        return@withTransaction
                    }
                }

                for ((walletId, totalRefund) in refunds) {
                    check(db.wallets().increaseBalanceIfSafe(walletId, totalRefund) > 0) {
                        "Saldo dompet berubah saat pengembalian setoran. Operasi dibatalkan."
                    }
                }
                db.wishes().deleteDepositsForWish(id)
                db.wishes().deleteById(id)
                result = AddResult.Ok(id)
            }
        } catch (error: IllegalStateException) {
            result = AddResult.Error(error.message ?: "Pengembalian setoran gagal. Cita-cita tidak dihapus.")
        }
        return result
    }
    suspend fun savedForWish(wishId: Long): Long = db.wishes().savedFor(wishId)

    /** Setor ke cita-cita: kurangi dompet + tambah simpanan. Bukan Keluar. */
    suspend fun depositToWish(wishId: Long, walletId: Long, amount: Long): AddResult {
        if (amount <= 0) return AddResult.Error("Jumlah setor harus lebih dari Rp 0.")
        var result: AddResult = AddResult.Error("Setoran tidak dapat disimpan.")
        db.withTransaction {
            val wish = db.wishes().byId(wishId)
            if (wish == null) {
                result = AddResult.Error("Cita-cita tidak ditemukan.")
                return@withTransaction
            }
            val wallet = db.wallets().byId(walletId)
            if (wallet == null) {
                result = AddResult.Error("Dompet tidak ditemukan.")
                return@withTransaction
            }
            if (wallet.space != wish.space) {
                result = AddResult.Error("Dompet ini bukan dompet ${spaceLabel(wish.space)}.")
                return@withTransaction
            }
            if (db.wallets().withdrawIfEnough(walletId, amount) == 0) {
                result = AddResult.Error("Saldo dompet tidak cukup untuk setoran ini.")
                return@withTransaction
            }
            db.wishes().insertDeposit(
                WishDeposit(wishId = wishId, walletId = walletId, amount = amount, date = todayIso())
            )
            result = AddResult.Ok(0)
        }
        return result
    }

    // ---- Utang ----
    suspend fun addDebt(d: Debt): Long = db.debts().insert(d)
    suspend fun updateDebt(d: Debt) = db.debts().update(d)
    /** Menghapus catatan utang dan histori pembayaran terpisah; transaksi kas tetap disimpan. */
    suspend fun deleteDebt(id: Long) {
        db.withTransaction {
            db.debts().deletePaymentsForDebt(id)
            db.debts().deleteById(id)
        }
    }

    /** Catat pembayaran utang; bila dari dompet, dicatat juga sebagai transaksi Keluar. */
    suspend fun payDebt(debtId: Long, amount: Long, walletId: Long?, enteredBy: String, space: String): AddResult {
        if (amount <= 0) return AddResult.Error("Jumlah harus lebih dari Rp 0.")
        var result: AddResult = AddResult.Error("Pembayaran utang/piutang tidak dapat disimpan.")
        db.withTransaction {
            val debt = db.debts().byId(debtId)
            if (debt == null) {
                result = AddResult.Error("Utang tidak ditemukan.")
                return@withTransaction
            }
            if (space != debt.space) {
                result = AddResult.Error("Pembayaran harus dicatat di ruang ${spaceLabel(debt.space)}.")
                return@withTransaction
            }
            if (debt.kind != "utang" && debt.kind != "piutang") {
                result = AddResult.Error("Jenis utang/piutang tidak dikenal.")
                return@withTransaction
            }
            val remaining = (debt.amount - debt.paidAmount).coerceAtLeast(0L)
            if (amount > remaining) {
                result = AddResult.Error("Pembayaran melebihi sisa ${debt.kind}: ${id.catatan.keuangan.util.formatRupiah(remaining)}.")
                return@withTransaction
            }

            var transactionId: Long? = null
            if (walletId != null) {
                val wallet = db.wallets().byId(walletId)
                if (wallet == null) {
                    result = AddResult.Error("Dompet tidak ditemukan.")
                    return@withTransaction
                }
                if (wallet.space != debt.space) {
                    result = AddResult.Error("Utang ini milik ${spaceLabel(debt.space)}, tidak bisa dibayar dari dompet ${spaceLabel(wallet.space)}.")
                    return@withTransaction
                }
                val kind = if (debt.kind == "utang") "keluar" else "masuk"
                val categoryId = if (debt.kind == "utang") 10L else 15L
                val category = db.categories().byId(categoryId)
                if (category == null || category.kind != kind) {
                    result = AddResult.Error("Kategori pembayaran utang/piutang tidak tersedia.")
                    return@withTransaction
                }
                if (kind == "keluar" && db.wallets().withdrawIfEnough(walletId, amount) == 0) {
                    result = AddResult.Error("Saldo dompet tidak cukup untuk membayar utang ini.")
                    return@withTransaction
                }
                if (kind == "masuk" && db.wallets().increaseBalanceIfSafe(walletId, amount) == 0) {
                    result = AddResult.Error("Saldo dompet akan melewati batas maksimum Rupiah yang dapat disimpan.")
                    return@withTransaction
                }
                transactionId = db.transactions().insert(
                    Transaction(
                        kind = kind, amount = amount, date = todayIso(), categoryId = categoryId,
                        walletId = walletId, note = "Bayar ${debt.kind} ke ${debt.personName}",
                        enteredBy = enteredBy, space = space
                    )
                )

            }
            db.debts().insertPayment(
                DebtPayment(debtId = debtId, amount = amount, date = todayIso(), transactionId = transactionId)
            )
            db.debts().update(debt.copy(paidAmount = debt.paidAmount + amount))
            result = AddResult.Ok(transactionId ?: 0L)
        }
        return result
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
            db.restoreJournal().deleteAll()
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
