package id.catatan.keuangan

import id.catatan.keuangan.data.BackupCodec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * File cadangan UJI — data sintetis buatan sendiri mengikuti SCHEMA.md.
 * BUKAN data pengguna asli.
 */
class BackupTest {

    private val syntheticV3 = """
    {
      "version": 3,
      "exportedAt": 1765000000000,
      "mode": "bersama",
      "bersamaActive": true,
      "inviteStatus": "none",
      "portfolioName": "Keluarga Uji",
      "profiles": [
        {"id": 1, "name": "Suami Uji", "role": "suami", "email": "suami@uji.id", "color": "#0B5D43", "space": "pribadi"}
      ],
      "wallets": [
        {"id": 1, "nickname": "BCA Uji", "bankKey": "bca", "bankName": "BCA", "owner": "bersama", "space": "bersama", "balance": 1000000, "archived": false, "createdAt": 1765000000000},
        {"id": 2, "nickname": "Tunai Uji", "bankKey": "tunai", "bankName": "Tunai", "owner": "bersama", "space": "bersama", "balance": 250000, "archived": false, "createdAt": 1765000000000}
      ],
      "categories": [
        {"id": 1, "name": "Makan & Minum", "kind": "keluar", "icon": "utensils", "color": "#E8720C", "isCustom": false, "createdAt": 0},
        {"id": 11, "name": "Gaji", "kind": "masuk", "icon": "briefcase", "color": "#0B5D43", "isCustom": false, "createdAt": 0}
      ],
      "transactions": [
        {"id": 1, "kind": "masuk", "amount": 5000000, "date": "2026-12-01", "categoryId": 11, "walletId": 1, "note": "Gaji uji", "priceItem": null, "enteredBy": "suami", "space": "bersama", "createdAt": 1765000000000},
        {"id": 2, "kind": "keluar", "amount": 52000, "date": "2026-12-02", "categoryId": 1, "walletId": 2, "note": "Beras uji", "priceItem": {"name": "Beras 5 kg", "quantity": 1, "unitPrice": 52000, "variant": null, "source": "struk"}, "enteredBy": "suami", "space": "bersama", "createdAt": 1765000000000}
      ],
      "transfers": [],
      "budgets": [
        {"categoryId": 1, "month": "2026-12", "limitAmount": 1000000, "owner": "bersama", "rollover": true, "space": "bersama"}
      ],
      "wishes": [],
      "deposits": [],
      "debts": [],
      "bills": [],
      "billPayments": [],
      "priceEntries": [
        {"id": 1, "itemKey": "beras 5 kg|", "itemName": "Beras 5 kg", "variant": null, "quantity": 1, "unitPrice": 52000, "date": "2026-12-02", "source": "struk", "space": "bersama", "enteredBy": "suami", "transactionId": 2, "createdAt": 1765000000000}
      ]
    }
    """.trimIndent()

    @Test
    fun validateSyntheticV3_ok() {
        val result = BackupCodec.validateRaw(syntheticV3)
        assertTrue(result.isSuccess)
        val summary = result.getOrThrow()
        assertEquals(3, summary.version)
        assertEquals("bersama", summary.mode)
        assertEquals(2, summary.transactionCount)
        assertEquals(2, summary.walletCount)
        assertEquals(2, summary.categoryCount)
        assertEquals(1, summary.profileCount)
    }

    @Test
    fun parseSyntheticV3_roundTrip() {
        val dto = BackupCodec.parse(syntheticV3)
        assertEquals(3, dto.version)
        assertEquals("Keluarga Uji", dto.portfolioName)
        assertEquals(2, dto.transactions.size)
        assertEquals(52000L, dto.transactions[1].amount)
        assertEquals("Beras 5 kg", dto.transactions[1].priceItem?.name)
        assertEquals(1000000L, dto.budgets[0].limitAmount)
        // Encode ulang lalu parse lagi: struktur harus tetap sama
        val encoded = BackupCodec.encode(dto)
        val again = BackupCodec.parse(encoded)
        assertEquals(dto.transactions.size, again.transactions.size)
        assertEquals(dto.wallets[0].balance, again.wallets[0].balance)
        assertTrue(encoded.contains("\"version\": 3"))
        assertTrue(encoded.contains("\"transactions\""))
        assertTrue(encoded.contains("\"priceEntries\""))
    }

    @Test
    fun parseV4_preservesDebtPaymentHistory() {
        val v4 = syntheticV3
            .replace("\"version\": 3", "\"version\": 4")
            .replace(
                "\"debts\": [],",
                "\"debts\": [{\"id\": 7, \"kind\": \"utang\", \"personName\": \"Teman Uji\", \"amount\": 300000, \"paidAmount\": 100000, \"space\": \"bersama\"}],"
            )
            .replace(
                "\"bills\": [],",
                "\"debtPayments\": [{\"id\": 9, \"debtId\": 7, \"amount\": 100000, \"date\": \"2026-12-03\", \"transactionId\": 3}],\n      \"bills\": [],"
            )

        assertTrue(BackupCodec.validateRaw(v4).isSuccess)
        val dto = BackupCodec.parse(v4)
        assertEquals(4, dto.version)
        assertEquals(1, dto.debtPayments.size)
        assertEquals(7L, dto.debtPayments[0].debtId)
        assertEquals(100000L, dto.debtPayments[0].amount)
        val roundTrip = BackupCodec.parse(BackupCodec.encode(dto))
        assertEquals(dto.debtPayments, roundTrip.debtPayments)
    }

    @Test
    fun validate_rejectsForeignFile() {
        val foreign = """{"name": "bukan cadangan", "data": [1, 2, 3]}"""
        val result = BackupCodec.validateRaw(foreign)
        assertTrue(result.isFailure)
    }

    @Test
    fun validate_rejectsWrongVersion() {
        val bad = syntheticV3.replace("\"version\": 3", "\"version\": 9")
        assertTrue(BackupCodec.validateRaw(bad).isFailure)
    }

    @Test
    fun validate_rejectsFractionalAmount() {
        val bad = syntheticV3.replace("\"amount\": 52000", "\"amount\": 52000.5")
        assertTrue(BackupCodec.validateRaw(bad).isFailure)
    }

    @Test
    fun validate_rejectsNegativeAmount() {
        val bad = syntheticV3.replace("\"amount\": 52000", "\"amount\": -52000")
        assertTrue(BackupCodec.validateRaw(bad).isFailure)
    }

    @Test
    fun validate_rejectsMissingKeys() {
        val bad = """{"version": 3, "transactions": []}"""
        assertTrue(BackupCodec.validateRaw(bad).isFailure)
    }

    @Test
    fun validate_rejectsNegativeWalletBalance() {
        val bad = syntheticV3.replace("\"balance\": 1000000", "\"balance\": -1000000")
        assertTrue(BackupCodec.validateRaw(bad).isFailure)
    }

    @Test
    fun validate_rejectsFractionalWalletBalance() {
        val bad = syntheticV3.replace("\"balance\": 1000000", "\"balance\": 1000000.5")
        assertTrue(BackupCodec.validateRaw(bad).isFailure)
    }

    @Test
    fun validate_rejectsNegativeTransferAmount() {
        val bad = syntheticV3.replace(
            "\"transfers\": [],",
            "\"transfers\": [{\"id\": 1, \"kind\": \"pindah\", \"amount\": -50000, \"date\": \"2026-12-03\", \"fromWalletId\": 1, \"toWalletId\": 2, \"note\": \"\", \"enteredBy\": \"suami\", \"space\": \"bersama\", \"createdAt\": 1765000000000}],"
        )
        assertTrue(BackupCodec.validateRaw(bad).isFailure)
    }

    @Test
    fun validate_rejectsNegativeBudgetLimit() {
        val bad = syntheticV3.replace("\"limitAmount\": 1000000", "\"limitAmount\": -1000000")
        assertTrue(BackupCodec.validateRaw(bad).isFailure)
    }

    @Test
    fun validate_rejectsNegativeBillAmount() {
        val bad = syntheticV3.replace(
            "\"bills\": [],",
            "\"bills\": [{\"id\": 1, \"name\": \"Listrik Uji\", \"amount\": -150000, \"dueDay\": 20, \"space\": \"bersama\", \"categoryId\": null, \"color\": \"#78716C\", \"icon\": \"receipt\", \"isSubscription\": false, \"presetKey\": \"lainnya\", \"reminderDays\": 3, \"walletId\": null, \"active\": true, \"createdAt\": 1765000000000}],"
        )
        assertTrue(BackupCodec.validateRaw(bad).isFailure)
    }

    @Test
    fun validate_rejectsNegativeWishTargetAndDebt() {
        val badWish = syntheticV3.replace(
            "\"wishes\": [],",
            "\"wishes\": [{\"id\": 1, \"name\": \"Motor Uji\", \"icon\": \"star\", \"color\": \"#14532D\", \"targetAmount\": -5000000, \"deadline\": null, \"owner\": \"bersama\", \"space\": \"bersama\", \"achieved\": false, \"createdAt\": 1765000000000}],"
        )
        assertTrue(BackupCodec.validateRaw(badWish).isFailure)
        val badDebt = syntheticV3.replace(
            "\"debts\": [],",
            "\"debts\": [{\"id\": 1, \"kind\": \"utang\", \"personName\": \"Budi Uji\", \"amount\": -200000, \"paidAmount\": 0, \"dueDate\": null, \"note\": \"\", \"space\": \"bersama\", \"createdAt\": 1765000000000}],"
        )
        assertTrue(BackupCodec.validateRaw(badDebt).isFailure)
    }

    @Test
    fun validate_rejectsFractionalDepositAndPriceEntry() {
        val badDeposit = syntheticV3.replace(
            "\"deposits\": [],",
            "\"deposits\": [{\"wishId\": 1, \"walletId\": 1, \"amount\": 100000.5, \"date\": \"2026-12-03\", \"createdAt\": 1765000000000}],"
        )
        assertTrue(BackupCodec.validateRaw(badDeposit).isFailure)
        val badPrice = syntheticV3.replace("\"unitPrice\": 52000", "\"unitPrice\": -52000")
        assertTrue(BackupCodec.validateRaw(badPrice).isFailure)
    }

    @Test
    fun validate_rejectsPriceItemMismatch() {
        // priceItem 1 x 52.000 tapi amount transaksi 50.000 -> tidak cocok, tolak.
        val bad = syntheticV3.replace("\"amount\": 52000", "\"amount\": 50000")
        assertTrue(BackupCodec.validateRaw(bad).isFailure)
    }

    @Test
    fun validate_acceptsPriceItemQuantityTwo() {
        // priceItem 2 x 17.500 == amount 35.000 -> sah.
        val ok = syntheticV3
            .replace("\"amount\": 52000", "\"amount\": 35000")
            .replace(
                "\"priceItem\": {\"name\": \"Beras 5 kg\", \"quantity\": 1, \"unitPrice\": 52000, \"variant\": null, \"source\": \"struk\"}",
                "\"priceItem\": {\"name\": \"Gula Pasir\", \"quantity\": 2, \"unitPrice\": 17500, \"variant\": null, \"source\": \"struk\"}"
            )
        assertTrue(BackupCodec.validateRaw(ok).isSuccess)
    }

    @Test
    fun validate_acceptsNegativeIdsForBuiltInCategoryTaxonomy() {
        val withNewCategoryIds = syntheticV3
            .replace("\"id\": 1, \"name\": \"Makan & Minum\"", "\"id\": -1000, \"name\": \"Bahan Pokok\"")
            .replace("\"categoryId\": 1", "\"categoryId\": -1000")
        val result = BackupCodec.validateRaw(withNewCategoryIds)
        assertTrue(result.isSuccess)
        val dto = BackupCodec.parse(withNewCategoryIds)
        assertEquals(-1000L, dto.categories[0].id)
        assertEquals(-1000L, dto.transactions[1].categoryId)
    }

    @Test
    fun validate_rejectsOverflowingReceiptQuantityTimesUnitPrice() {
        val overflow = syntheticV3
            .replace("\"amount\": 52000", "\"amount\": 1")
            .replace("\"quantity\": 1, \"unitPrice\": 52000", "\"quantity\": 2147483647, \"unitPrice\": 9223372036854775807")
        assertTrue(BackupCodec.validateRaw(overflow).isFailure)
    }

    @Test
    fun parseV2_mapsAllToBersama() {
        val v2 = syntheticV3
            .replace("\"version\": 3", "\"version\": 2")
            .replace("\"space\": \"bersama\"", "\"space\": \"pribadi_suami\"")
        val dto = BackupCodec.parse(v2)
        assertEquals("bersama", dto.mode)
        assertTrue(dto.transactions.all { it.space == "bersama" })
        assertTrue(dto.wallets.all { it.space == "bersama" })
        assertFalse(dto.transactions.any { it.space == "pribadi_suami" })
    }
}
