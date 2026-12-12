package id.catatan.keuangan.data

import androidx.room.withTransaction
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

// ---------------------------------------------------------------------------
// DTO cadangan JSON v3 — field/kunci SAMA dengan ekspor aplikasi web (SCHEMA.md)
// ---------------------------------------------------------------------------

@Serializable
data class PriceItemDto(
    val name: String,
    val quantity: Int = 1,
    val unitPrice: Long,
    val variant: String? = null,
    val source: String = "manual"
)

@Serializable
data class ProfileDto(
    val id: Long,
    val name: String,
    val role: String,
    val email: String? = null,
    val color: String = "#0B5D43",
    val space: String = "pribadi"
)

@Serializable
data class WalletDto(
    val id: Long,
    val nickname: String,
    val bankKey: String,
    val bankName: String,
    val owner: String,
    val space: String,
    val balance: Long,
    val archived: Boolean = false,
    val createdAt: Long = 0L
)

@Serializable
data class CategoryDto(
    val id: Long,
    val name: String,
    val kind: String,
    val icon: String,
    val color: String,
    val isCustom: Boolean = false,
    val createdAt: Long = 0L,
    /** Induk sub-kategori (code 6); null untuk kategori lama / tingkat atas. */
    val parentId: Long? = null
)

@Serializable
data class TransactionDto(
    val id: Long,
    val kind: String,
    val amount: Long,
    val date: String,
    val categoryId: Long,
    val walletId: Long,
    val note: String = "",
    val priceItem: PriceItemDto? = null,
    val enteredBy: String,
    val space: String,
    val createdAt: Long = 0L
)

@Serializable
data class TransferDto(
    val id: Long,
    val kind: String,
    val amount: Long,
    val date: String,
    val fromWalletId: Long,
    val toWalletId: Long,
    val note: String = "",
    val enteredBy: String,
    val space: String,
    val createdAt: Long = 0L
)

@Serializable
data class BudgetDto(
    val categoryId: Long,
    val month: String,
    val limitAmount: Long,
    val owner: String,
    val rollover: Boolean = true,
    val space: String
)

@Serializable
data class WishDto(
    val id: Long = 0,
    val name: String,
    val icon: String = "star",
    val color: String = "#14532D",
    val targetAmount: Long,
    val deadline: String? = null,
    val owner: String,
    val space: String,
    val achieved: Boolean = false,
    val createdAt: Long = 0L
)

@Serializable
data class DepositDto(
    val wishId: Long,
    val walletId: Long,
    val amount: Long,
    val date: String,
    val createdAt: Long = 0L
)

@Serializable
data class DebtDto(
    val id: Long = 0,
    val kind: String,
    val personName: String,
    val amount: Long,
    val paidAmount: Long = 0,
    val dueDate: String? = null,
    val note: String = "",
    val space: String,
    val createdAt: Long = 0L
)

@Serializable
data class DebtPaymentDto(
    val id: Long = 0,
    val debtId: Long,
    val amount: Long,
    val date: String,
    val transactionId: Long? = null,
    val createdAt: Long = 0L
)

@Serializable
data class BillDto(
    val id: Long = 0,
    val name: String,
    val amount: Long,
    val dueDay: Int,
    val space: String,
    val categoryId: Long? = null,
    val color: String = "#78716C",
    val icon: String = "receipt",
    val isSubscription: Boolean = false,
    val presetKey: String = "lainnya",
    val reminderDays: Int = 3,
    val walletId: Long? = null,
    val active: Boolean = true,
    val createdAt: Long = 0L
)

@Serializable
data class BillPaymentDto(
    val billId: Long,
    val month: String,
    val paidAt: Long = 0L,
    val transactionId: Long? = null
)

@Serializable
data class PriceEntryDto(
    val id: Long = 0,
    val itemKey: String,
    val itemName: String,
    val variant: String? = null,
    val quantity: Int = 1,
    val unitPrice: Long,
    val date: String,
    val source: String = "manual",
    val space: String,
    val enteredBy: String,
    val transactionId: Long? = null,
    val createdAt: Long = 0L
)

@Serializable
data class BackupDto(
    val version: Int,
    val exportedAt: Long,
    val mode: String,
    val bersamaActive: Boolean,
    val inviteStatus: String,
    val portfolioName: String,
    val profiles: List<ProfileDto> = emptyList(),
    val wallets: List<WalletDto> = emptyList(),
    val categories: List<CategoryDto> = emptyList(),
    val transactions: List<TransactionDto> = emptyList(),
    val transfers: List<TransferDto> = emptyList(),
    val budgets: List<BudgetDto> = emptyList(),
    val wishes: List<WishDto> = emptyList(),
    val deposits: List<DepositDto> = emptyList(),
    val debts: List<DebtDto> = emptyList(),
    val debtPayments: List<DebtPaymentDto> = emptyList(),
    val bills: List<BillDto> = emptyList(),
    val billPayments: List<BillPaymentDto> = emptyList(),
    val priceEntries: List<PriceEntryDto> = emptyList()
)

data class BackupSummary(
    val version: Int,
    val mode: String,
    val transactionCount: Int,
    val walletCount: Int,
    val categoryCount: Int,
    val profileCount: Int
)

object BackupCodec {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        prettyPrint = true
    }

    /** Validasi mentah SEBELUM data disentuh: version 1/2/3/4 + kunci wajib. */
    fun validateRaw(text: String): Result<BackupSummary> {
        return try {
            val root = json.parseToJsonElement(text).jsonObject
            val version = root["version"]?.jsonPrimitive?.intOrNull
                ?: return Result.failure(IllegalArgumentException("File ini bukan cadangan Catatan Keuangan (tidak ada nomor versi)."))
            if (version !in 1..4) {
                return Result.failure(IllegalArgumentException("Versi cadangan $version tidak dikenali. File ini bukan cadangan Catatan Keuangan."))
            }
            for (key in listOf("transactions", "wallets", "categories")) {
                val el = root[key] ?: return Result.failure(
                    IllegalArgumentException("File ini bukan cadangan Catatan Keuangan (tidak ada bagian \"$key\"). Data lama tetap utuh.")
                )
                if (el !is JsonObject && el.jsonArrayOrNull() == null) {
                    return Result.failure(IllegalArgumentException("Bagian \"$key\" di file ini rusak."))
                }
            }
            // Tolak amount pecahan/negatif di SEMUA field uang, mentah sebelum parse:
            // transactions.amount, wallets.balance (juga tolak negatif), transfers.amount,
            // budgets.limitAmount, wishes.targetAmount, deposits.amount, debts.amount +
            // paidAmount, bills.amount, priceEntries.unitPrice, dan priceItem di transaksi.
            // Bila priceItem ada, amount transaksi harus == quantity x unitPrice.
            fun fail(msg: String): Result<BackupSummary> =
                Result.failure(IllegalArgumentException(msg))
            // Cek satu field Long di satu objek: harus bilangan bulat (tanpa '.'/','), dan
            // bila allowNegative=false nilainya tidak boleh negatif.
            fun checkLong(obj: JsonObject, field: String, label: String, allowNegative: Boolean = false): String? {
                val el = obj[field] ?: return null
                if (el !is JsonPrimitive) return null
                val raw = el.content
                if (raw.contains('.') || raw.contains(',')) return "Ada $label pecahan di file ini. Jumlah harus bilangan bulat Rupiah."
                val v = raw.toLongOrNull() ?: return "Ada $label yang bukan angka di file ini."
                if (!allowNegative && v < 0) return "Ada $label negatif di file ini."
                return null
            }
            fun checkArray(key: String, field: String, label: String, allowNegative: Boolean = false): String? {
                val arr = root[key]?.jsonArray ?: return null
                for (el in arr) {
                    val err = checkLong(el.jsonObject, field, label, allowNegative) ?: continue
                    return err
                }
                return null
            }
            val txs = root["transactions"]!!.jsonArray
            for (el in txs) {
                val obj = el.jsonObject
                checkLong(obj, "amount", "jumlah uang")?.let { return fail(it) }
                val priceItemEl = obj["priceItem"]
                val priceItem = if (priceItemEl is JsonObject) priceItemEl else null
                if (priceItem != null) {
                    checkLong(priceItem, "unitPrice", "harga satuan di struk")?.let { return fail(it) }
                    val qtyRaw = (priceItem["quantity"] as? JsonPrimitive)?.content
                    val qty = qtyRaw?.toIntOrNull()
                    if (qtyRaw != null && (qty == null || qty <= 0)) {
                        return fail("Ada jumlah barang di struk yang tidak valid di file ini.")
                    }
                    val amount = (obj["amount"] as? JsonPrimitive)?.content?.toLongOrNull()
                    val unit = (priceItem["unitPrice"] as? JsonPrimitive)?.content?.toLongOrNull()
                    if (amount != null && unit != null && qty != null) {
                        val expected = try {
                            Math.multiplyExact(qty.toLong(), unit)
                        } catch (_: ArithmeticException) {
                            return fail("Jumlah barang x harga satuan di struk terlalu besar untuk disimpan.")
                        }
                        if (amount != expected) {
                            return fail("Ada jumlah transaksi yang tidak sama dengan jumlah barang x harga satuan di struk.")
                        }
                    }
                }
            }
            val wallets = root["wallets"]!!.jsonArray
            for (el in wallets) {
                checkLong(el.jsonObject, "balance", "saldo dompet")?.let { return fail(it) }
            }
            checkArray("transfers", "amount", "jumlah pindah uang")?.let { return fail(it) }
            checkArray("budgets", "limitAmount", "batas belanja")?.let { return fail(it) }
            checkArray("wishes", "targetAmount", "target cita-cita")?.let { return fail(it) }
            checkArray("deposits", "amount", "setoran cita-cita")?.let { return fail(it) }
            checkArray("debts", "amount", "jumlah utang/piutang")?.let { return fail(it) }
            checkArray("debts", "paidAmount", "jumlah utang/piutang yang sudah dibayar")?.let { return fail(it) }
            checkArray("debtPayments", "amount", "pembayaran utang/piutang")?.let { return fail(it) }
            checkArray("bills", "amount", "jumlah tagihan")?.let { return fail(it) }
            checkArray("priceEntries", "unitPrice", "harga satuan di daftar harga")?.let { return fail(it) }
            for (el in root["priceEntries"]?.jsonArray ?: emptyList()) {
                val qtyRaw = (el.jsonObject["quantity"] as? JsonPrimitive)?.content
                val qty = qtyRaw?.toIntOrNull()
                if (qtyRaw != null && (qty == null || qty <= 0)) {
                    return fail("Ada jumlah barang di daftar harga yang tidak valid di file ini.")
                }
            }
            val mode = root["mode"]?.jsonPrimitive?.content ?: "bersama"
            Result.success(
                BackupSummary(
                    version = version,
                    mode = mode,
                    transactionCount = txs.size,
                    walletCount = wallets.size,
                    categoryCount = root["categories"]!!.jsonArray.size,
                    profileCount = root["profiles"]?.jsonArray?.size ?: 0
                )
            )
        } catch (e: IllegalArgumentException) {
            Result.failure(e)
        } catch (e: Exception) {
            Result.failure(IllegalArgumentException("File ini bukan cadangan Catatan Keuangan atau rusak (${e.message}). Data lama tetap utuh."))
        }
    }

    private fun kotlinx.serialization.json.JsonElement.jsonArrayOrNull() =
        try { jsonArray } catch (e: Exception) { null }

    fun parse(text: String): BackupDto {
        val dto = json.decodeFromString<BackupDto>(text)
        // v1/v2 tanpa space -> semua jadi "bersama"
        if (dto.version < 3) {
            return dto.copy(
                mode = "bersama",
                wallets = dto.wallets.map { it.copy(space = "bersama") },
                transactions = dto.transactions.map { it.copy(space = "bersama") },
                transfers = dto.transfers.map { it.copy(space = "bersama") },
                budgets = dto.budgets.map { it.copy(space = "bersama") },
                wishes = dto.wishes.map { it.copy(space = "bersama") },
                debts = dto.debts.map { it.copy(space = "bersama") },
                bills = dto.bills.map { it.copy(space = "bersama") },
                priceEntries = dto.priceEntries.map { it.copy(space = "bersama") }
            )
        }
        return dto
    }

    fun encode(dto: BackupDto): String = json.encodeToString(BackupDto.serializer(), dto)
}

/** Ekspor seluruh data Room menjadi BackupDto v4, termasuk histori pembayaran utang. */
suspend fun exportBackup(repo: AppRepository): BackupDto {
    val s = repo.settings.current()
    // Keep all Room reads on one database snapshot while users may still edit records.
    return repo.db.withTransaction {
        val profiles = repo.db.profiles().all().map {
        ProfileDto(it.id, it.name, it.role, it.email, it.color, it.space)
    }
    val wallets = repo.db.wallets().all().map {
        WalletDto(it.id, it.nickname, it.bankKey, it.bankName, it.owner, it.space, it.balance, it.archived, it.createdAt)
    }
    val categories = repo.db.categories().all().map {
        CategoryDto(it.id, it.name, it.kind, it.icon, it.color, it.isCustom, it.createdAt, it.parentId)
    }
    val txDtos = repo.db.transactions().all().map {
        TransactionDto(
            id = it.id, kind = it.kind, amount = it.amount, date = it.date,
            categoryId = it.categoryId, walletId = it.walletId, note = it.note,
            priceItem = if (it.priceItemName != null) PriceItemDto(
                name = it.priceItemName!!,
                quantity = it.priceItemQuantity ?: 1,
                unitPrice = it.priceItemUnitPrice ?: it.amount,
                variant = it.priceItemVariant,
                source = it.priceItemSource ?: "manual"
            ) else null,
            enteredBy = it.enteredBy, space = it.space, createdAt = it.createdAt
        )
    }
    val transfers = repo.db.transfers().all().map {
        TransferDto(it.id, it.kind, it.amount, it.date, it.fromWalletId, it.toWalletId, it.note, it.enteredBy, it.space, it.createdAt)
    }
    val budgetDtos = repo.db.budgets().all().map {
        BudgetDto(it.categoryId, it.month, it.limitAmount, it.owner, it.rollover, it.space)
    }
    val wishDtos = repo.db.wishes().all().map {
        WishDto(it.id, it.name, it.icon, it.color, it.targetAmount, it.deadline, it.owner, it.space, it.achieved, it.createdAt)
    }
    val deposits = repo.db.wishes().allDeposits().map {
        DepositDto(it.wishId, it.walletId, it.amount, it.date, it.createdAt)
    }
    val debts = repo.db.debts().all().map {
        DebtDto(it.id, it.kind, it.personName, it.amount, it.paidAmount, it.dueDate, it.note, it.space, it.createdAt)
    }
    val debtPayments = repo.db.debts().allPayments().map {
        DebtPaymentDto(it.id, it.debtId, it.amount, it.date, it.transactionId, it.createdAt)
    }
    val bills = repo.db.bills().all().map {
        BillDto(it.id, it.name, it.amount, it.dueDay, it.space, it.categoryId, it.color, it.icon, it.isSubscription, it.presetKey, it.reminderDays, it.walletId, it.active, it.createdAt)
    }
    val billPayments = repo.db.bills().allPayments().map {
        BillPaymentDto(it.billId, it.month, it.paidAt, it.transactionId)
    }
    val priceEntries = repo.db.prices().all().map {
        PriceEntryDto(it.id, it.itemKey, it.itemName, it.variant, it.quantity, it.unitPrice, it.date, it.source, it.space, it.enteredBy, it.transactionId, it.createdAt)
    }
        BackupDto(
        version = 4,
        exportedAt = System.currentTimeMillis(),
        mode = s.mode,
        bersamaActive = s.bersamaActive,
        inviteStatus = s.inviteStatus,
        portfolioName = s.portfolioName,
        profiles = profiles,
        wallets = wallets,
        categories = categories.ifEmpty { SeedCategories.all.map { CategoryDto(it.id, it.name, it.kind, it.icon, it.color, it.isCustom, it.createdAt, it.parentId) } },
        transactions = txDtos,
        transfers = transfers,
        budgets = budgetDtos,
        wishes = wishDtos,
        deposits = deposits,
        debts = debts,
        debtPayments = debtPayments,
        bills = bills,
        billPayments = billPayments,
        priceEntries = priceEntries
        )
    }
}

/** Impor: ganti SELURUH data dengan isi file (hanya setelah validasi + konfirmasi). */
suspend fun importBackup(repo: AppRepository, dto: BackupDto) {
    // Backup deliberately never contains password/PIN hashes. Keep the currently
    // authenticated local account credentials and attach them to the matching
    // restored member (email first, then role). Other restored profiles must
    // create their own credentials before they can log in on this device.
    val settingsBeforeRestore = repo.settings.current()
    val currentProfile = settingsBeforeRestore.loggedInProfileId?.let { repo.db.profiles().byId(it) }
    val targetProfile = currentProfile?.let { current ->
        dto.profiles.firstOrNull { it.email?.equals(current.email, ignoreCase = true) == true }
            ?: dto.profiles.firstOrNull { it.role == current.role }
    }
    // If email matching finds the same person under an updated role, the restored
    // profile's role is authoritative for selecting the private space.
    val restoredSessionRole = targetProfile?.role ?: currentProfile?.role
    val restoredSessionProfileId = when {
        currentProfile == null -> null
        targetProfile != null -> targetProfile.id
        else -> (dto.profiles.maxOfOrNull { it.id } ?: 0L) + 1L
    }
    val restoredActiveSpace = if (dto.mode == "pribadi") {
        if (restoredSessionRole == "istri") "pribadi_istri" else "pribadi_suami"
    } else {
        "bersama"
    }
    val restoreJournal = RestoreJournal(
        mode = dto.mode,
        bersamaActive = dto.bersamaActive,
        activeSpace = restoredActiveSpace,
        loggedInProfileId = restoredSessionProfileId,
        portfolioName = dto.portfolioName,
        lastActiveAt = System.currentTimeMillis()
    )

    repo.replaceAllData {
        val db = repo.db
        db.categories().insertAll(
            dto.categories.map { Category(it.id, it.name, it.kind, it.icon, it.color, it.isCustom, it.createdAt, it.parentId) }
        )
        for (p in dto.profiles) {
            val isCurrentSession = currentProfile != null && p.id == restoredSessionProfileId
            db.profiles().insert(
                Profile(
                    id = p.id,
                    name = p.name,
                    role = p.role,
                    email = if (isCurrentSession) currentProfile?.email ?: p.email else p.email,
                    passwordHash = if (isCurrentSession) currentProfile?.passwordHash else null,
                    pinHash = if (isCurrentSession) currentProfile?.pinHash else null,
                    color = p.color,
                    space = p.space
                )
            )
        }
        // A valid current session is never silently orphaned, even if its role
        // is absent from an older backup.
        if (currentProfile != null && dto.profiles.none { it.id == restoredSessionProfileId }) {
            db.profiles().insert(currentProfile.copy(id = restoredSessionProfileId!!))
        }
        for (w in dto.wallets) {
            db.wallets().insert(Wallet(id = w.id, nickname = w.nickname, bankKey = w.bankKey, bankName = w.bankName, owner = w.owner, space = w.space, balance = w.balance, archived = w.archived, createdAt = w.createdAt))
        }
        for (t in dto.transactions) {
            db.transactions().insert(
                Transaction(
                    id = t.id, kind = t.kind, amount = t.amount, date = t.date,
                    categoryId = t.categoryId, walletId = t.walletId, note = t.note,
                    priceItemName = t.priceItem?.name, priceItemQuantity = t.priceItem?.quantity,
                    priceItemUnitPrice = t.priceItem?.unitPrice, priceItemVariant = t.priceItem?.variant,
                    priceItemSource = t.priceItem?.source, enteredBy = t.enteredBy, space = t.space, createdAt = t.createdAt
                )
            )
        }
        for (t in dto.transfers) {
            db.transfers().insert(Transfer(id = t.id, kind = t.kind, amount = t.amount, date = t.date, fromWalletId = t.fromWalletId, toWalletId = t.toWalletId, note = t.note, enteredBy = t.enteredBy, space = t.space, createdAt = t.createdAt))
        }
        for (b in dto.budgets) {
            db.budgets().insert(Budget(categoryId = b.categoryId, month = b.month, limitAmount = b.limitAmount, owner = b.owner, rollover = b.rollover, space = b.space))
        }
        for (w in dto.wishes) {
            db.wishes().insert(Wish(id = w.id, name = w.name, icon = w.icon, color = w.color, targetAmount = w.targetAmount, deadline = w.deadline, owner = w.owner, space = w.space, achieved = w.achieved, createdAt = w.createdAt))
        }
        for (d in dto.deposits) {
            db.wishes().insertDeposit(WishDeposit(wishId = d.wishId, walletId = d.walletId, amount = d.amount, date = d.date, createdAt = d.createdAt))
        }
        for (d in dto.debts) {
            db.debts().insert(Debt(id = d.id, kind = d.kind, personName = d.personName, amount = d.amount, paidAmount = d.paidAmount, dueDate = d.dueDate, note = d.note, space = d.space, createdAt = d.createdAt))
        }
        for (p in dto.debtPayments) {
            db.debts().insertPayment(
                DebtPayment(id = p.id, debtId = p.debtId, amount = p.amount, date = p.date, transactionId = p.transactionId, createdAt = p.createdAt)
            )
        }
        for (b in dto.bills) {
            db.bills().insert(Bill(id = b.id, name = b.name, amount = b.amount, dueDay = b.dueDay, space = b.space, categoryId = b.categoryId, color = b.color, icon = b.icon, isSubscription = b.isSubscription, presetKey = b.presetKey, reminderDays = b.reminderDays, walletId = b.walletId, active = b.active, createdAt = b.createdAt))
        }
        for (p in dto.billPayments) {
            db.bills().markPaid(BillPayment(billId = p.billId, month = p.month, paidAt = p.paidAt, transactionId = p.transactionId))
        }
        for (p in dto.priceEntries) {
            db.prices().insert(PriceEntry(id = p.id, itemKey = p.itemKey, itemName = p.itemName, variant = p.variant, quantity = p.quantity, unitPrice = p.unitPrice, date = p.date, source = p.source, space = p.space, enteredBy = p.enteredBy, transactionId = p.transactionId, createdAt = p.createdAt))
        }
        // This marker commits atomically with the complete replacement ledger.
        db.restoreJournal().put(restoreJournal)
    }
    // If the DataStore edit fails or Android kills the process, the marker
    // survives. Startup replays the edit before any financial screen is shown.
    repo.recoverPendingRestore()
    // Backup versi lama mungkin belum berisi kategori tambahan. Jalankan
    // backfill yang idempoten setelah restore agar katalog terbaru tersedia
    // langsung tanpa menimpa ID kategori/transaksi dari file backup.
    repo.ensureSeeded()
}
