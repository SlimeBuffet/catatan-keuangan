package id.catatan.keuangan.util

import java.security.MessageDigest
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import kotlin.math.abs

/** Format Rupiah bertitik: 1250000 -> "Rp 1.250.000". Uang selalu Long, jangan float. */
fun formatRupiah(amount: Long): String {
    val neg = amount < 0
    var n = abs(amount)
    if (n == 0L) return "Rp 0"
    val sb = StringBuilder()
    var count = 0
    while (n > 0) {
        if (count == 3) { sb.append('.'); count = 0 }
        sb.append(('0'.code + (n % 10).toInt()).toChar())
        n /= 10
        count++
    }
    return (if (neg) "-Rp " else "Rp ") + sb.reverse().toString()
}

/** "1.250.000" -> 1250000. Mengabaikan "Rp", spasi, dan karakter non-digit. */
fun parseRupiah(text: String): Long {
    val digits = text.filter { it.isDigit() }
    if (digits.isEmpty()) return 0L
    return digits.toLongOrNull() ?: Long.MAX_VALUE
}

/**
 * Format ulang teks yang sedang diketik menjadi bertitik, mis. ketik "1250000"
 * tampil "1.250.000". Dipakai di semua kolom jumlah.
 */
fun formatRupiahTyping(digitsOnly: String): String {
    val digits = digitsOnly.filter { it.isDigit() }.trimStart('0')
    if (digits.isEmpty()) return ""
    val value = digits.toLongOrNull() ?: return digits
    return formatRupiah(value).removePrefix("Rp ").removePrefix("-Rp ")
}

/**
 * Rupiah ringkas untuk ruang sempit (sel kalender): di bawah Rp 1 jt tampil
 * penuh bertitik ("999.999"); Rp 1 jt ke atas disingkat ("1,25 jt", "2 jt",
 * "12,5 jt"); Rp 1 M ke atas ("1,2 M"). Tanpa "Rp", tanpa tanda — pemanggil
 * yang menambahkan "+" / "−". Koma desimal Indonesia, tanpa float.
 */
fun formatRupiahCompact(amount: Long): String {
    val neg = amount < 0
    val n = abs(amount)
    val body = when {
        n < 1_000_000L -> formatRupiah(n).removePrefix("Rp ")
        n < 1_000_000_000L -> compactUnit(n, 1_000_000L, "jt")
        else -> compactUnit(n, 1_000_000_000L, "M")
    }
    return (if (neg) "-" else "") + body
}

private fun compactUnit(n: Long, unit: Long, suffix: String): String {
    val whole = n / unit
    val frac = (n % unit) * 100 / unit // 0..99
    val fracStr = when {
        frac == 0L -> ""
        frac % 10L == 0L -> ",${frac / 10}"
        else -> ",${frac.toString().padStart(2, '0')}"
    }
    return "$whole$fracStr $suffix"
}

fun todayIso(): String = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE)
fun monthIso(date: LocalDate = LocalDate.now()): String =
    date.format(DateTimeFormatter.ofPattern("yyyy-MM"))

fun monthName(month: String): String {
    val ym = YearMonth.parse(month)
    val names = arrayOf(
        "Januari", "Februari", "Maret", "April", "Mei", "Juni",
        "Juli", "Agustus", "September", "Oktober", "November", "Desember"
    )
    return "${names[ym.monthValue - 1]} ${ym.year}"
}

fun dateDisplay(iso: String): String {
    return try {
        val d = LocalDate.parse(iso)
        val names = arrayOf(
            "Januari", "Februari", "Maret", "April", "Mei", "Juni",
            "Juli", "Agustus", "September", "Oktober", "November", "Desember"
        )
        "${d.dayOfMonth} ${names[d.monthValue - 1]} ${d.year}"
    } catch (e: Exception) {
        iso
    }
}

fun dayNameShort(iso: String): String {
    return try {
        val d = LocalDate.parse(iso)
        arrayOf("Sen", "Sel", "Rab", "Kam", "Jum", "Sab", "Min")[d.dayOfWeek.value - 1]
    } catch (e: Exception) {
        ""
    }
}

/** SHA-256 hex dari (salt + ":" + nilai). Kata sandi/PIN tidak pernah disimpan mentah. */
fun sha256Hex(input: String): String {
    val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
    return digest.joinToString("") { "%02x".format(it) }
}

fun newSalt(): String {
    val bytes = ByteArray(16)
    java.security.SecureRandom().nextBytes(bytes)
    return bytes.joinToString("") { "%02x".format(it) }
}

/**
 * PBKDF2-HMAC-SHA256 for new password/PIN hashes.
 * The same stored "salt:hash" envelope is retained for backward compatibility.
 */
private const val SECRET_HASH_ITERATIONS = 210_000

fun hashSecret(secret: String, salt: String): String {
    val spec = PBEKeySpec(
        secret.toCharArray(),
        salt.toByteArray(Charsets.UTF_8),
        SECRET_HASH_ITERATIONS,
        256
    )
    return try {
        SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
            .generateSecret(spec).encoded
            .joinToString("") { "%02x".format(it) }
    } finally {
        spec.clearPassword()
    }
}

/** Result of checking a stored secret hash; LEGACY_SHA256 is upgraded after successful login. */
enum class SecretHashStatus { INVALID, PBKDF2, LEGACY_SHA256 }

/** Checks the current PBKDF2 format first, then the historical salted SHA-256 format. */
fun verifySecretStatus(secret: String, salt: String, expectedHash: String): SecretHashStatus {
    val expected = expectedHash.toByteArray(Charsets.US_ASCII)
    val current = hashSecret(secret, salt).toByteArray(Charsets.US_ASCII)
    if (MessageDigest.isEqual(current, expected)) return SecretHashStatus.PBKDF2

    val legacy = sha256Hex("$salt:$secret").toByteArray(Charsets.US_ASCII)
    return if (MessageDigest.isEqual(legacy, expected)) {
        SecretHashStatus.LEGACY_SHA256
    } else {
        SecretHashStatus.INVALID
    }
}

/** Backward-compatible boolean verifier for existing call sites and tests. */
fun verifySecret(secret: String, salt: String, expectedHash: String): Boolean =
    verifySecretStatus(secret, salt, expectedHash) != SecretHashStatus.INVALID

// ---------------------------------------------------------------------------
// Matematika Batas Belanja
// ---------------------------------------------------------------------------

enum class BudgetStatus { AMAN, HAMPIR_HABIS, LEWAT_BATAS }

fun budgetStatusLabel(s: BudgetStatus): String = when (s) {
    BudgetStatus.AMAN -> "Aman"
    BudgetStatus.HAMPIR_HABIS -> "Hampir habis"
    BudgetStatus.LEWAT_BATAS -> "Lewat batas"
}

/** Status di 75%: terpakai >= 100% -> Lewat batas; >= 75% -> Hampir habis. */
fun budgetStatus(spent: Long, limit: Long): BudgetStatus {
    if (limit <= 0) return BudgetStatus.AMAN
    val ratio = spent.toDouble() / limit.toDouble()
    return when {
        ratio >= 1.0 -> BudgetStatus.LEWAT_BATAS
        ratio >= 0.75 -> BudgetStatus.HAMPIR_HABIS
        else -> BudgetStatus.AMAN
    }
}

/** Sisa yang bisa dipakai = batas + sisa bulan lalu yang dibawa - terpakai. */
fun budgetRemaining(limit: Long, spent: Long, carriedIn: Long): Long =
    limit + carriedIn - spent

/** Sisa per hari = sisa dibagi hari tersisa di bulan ini (minimal 1 hari). */
fun budgetPerDay(remaining: Long, daysLeft: Int): Long =
    if (daysLeft <= 0) remaining else remaining / daysLeft

/** Sisa bulan lalu yang dibawa ke bulan ini (rollover): maks(sisa, 0). */
fun rolloverFrom(lastRemaining: Long): Long = if (lastRemaining > 0) lastRemaining else 0L

/** Saran batas dari data sendiri: rata-rata pengeluaran 3 bulan terakhir yang ada
 *  pengeluaran, digabung dengan bulan lalu bila ada. Mengembalikan 0 bila tak ada data. */
fun suggestBudget(monthlySpent: List<Long>): Long {
    val nonZero = monthlySpent.filter { it > 0 }
    if (nonZero.isEmpty()) return 0L
    return nonZero.sum() / nonZero.size
}

fun daysLeftInMonth(date: LocalDate = LocalDate.now()): Int {
    val ym = YearMonth.of(date.year, date.monthValue)
    return ym.lengthOfMonth() - date.dayOfMonth + 1
}

// ---------------------------------------------------------------------------
// Foto Struk — penggabungan pita (strip) horizontal yang tumpang-tindih
// ---------------------------------------------------------------------------

/**
 * Gabung dua pita teks struk yang tumpang-tindih: cari potongan akhir pita A yang
 * sama dengan awal pita B (minimal [minOverlap] baris sama berurutan), buang
 * duplikat sambungannya. Bila tidak ada tumpang-tindih, pita digabung apa adanya.
 * Logika sama seperti aplikasi web.
 */
fun mergeReceiptStrips(a: List<String>, b: List<String>, minOverlap: Int = 2): List<String> {
    if (a.isEmpty()) return b
    if (b.isEmpty()) return a
    val maxOverlap = minOf(a.size, b.size)
    for (overlap in maxOverlap downTo minOverlap) {
        val tail = a.takeLast(overlap)
        val head = b.take(overlap)
        if (tail == head) return a + b.drop(overlap)
    }
    // Tumpang-tindih sebagian: baris terakhir A adalah awalan baris pertama B atau sebaliknya
    for (overlap in maxOverlap downTo 1) {
        val tail = a.takeLast(overlap)
        val head = b.take(overlap)
        if (tail == head) return a + b.drop(overlap)
    }
    return a + b
}

/** Gabung banyak pita berurutan. */
fun mergeReceiptStripsAll(strips: List<List<String>>): List<String> {
    var result: List<String> = emptyList()
    for (strip in strips) result = mergeReceiptStrips(result, strip)
    return result
}

// ---------------------------------------------------------------------------
// Foto Struk — parsing baris barang
// ---------------------------------------------------------------------------

data class ParsedReceiptLine(
    val name: String,
    val quantity: Int,
    val unitPrice: Long,
    val lineTotal: Long
)

/** Bersihkan angka harga dari teks struk: "15.000", "15,000", "Rp15.000" -> 15000. */
fun parsePriceText(raw: String): Long? {
    val cleaned = raw.replace("Rp", "", ignoreCase = true)
        .replace(" ", "").replace(".", "").replace(",", "")
    if (cleaned.isEmpty() || !cleaned.all { it.isDigit() }) return null
    return cleaned.toLongOrNull()
}

private val LINE_PRICE_REGEX = Regex("""^(.*?)\s+(\d{1,3}(?:[.,]\d{3})+|\d{4,})\s*$""")
private val QTY_REGEX = Regex("""(\d+)\s*[xX]\s*(\d{1,3}(?:[.,]\d{3})+|\d+)""")
/** Pola "NAMA Nx HARGA" pada baris utuh: qty N sebelum harga akhir ("GULA PASIR 2x 17.500"). */
private val QTY_FULL_REGEX = Regex("""^(.+?)\s+(\d+)\s*[xX]\s*(\d{1,3}(?:[.,]\d{3})+|\d+)\s*$""")
/** Pola "Nx" di ujung nama setelah harga akhir dipotong ("GULA PASIR 2x"). */
private val QTY_TRAILING_REGEX = Regex("""(\d+)\s*[xX]\s*$""")

private fun safeReceiptLineTotal(quantity: Int, unitPrice: Long): Long? {
    if (quantity <= 0 || unitPrice <= 0L) return null
    return try {
        Math.multiplyExact(quantity.toLong(), unitPrice)
    } catch (_: ArithmeticException) {
        null
    }
}

/**
 * Tebak satu baris struk menjadi barang. Mengembalikan null bila baris bukan barang
 * (mis. "TOTAL", "TUNAI", "KEMBALI", nama toko, tanggal).
 * Contoh yang dikenali: "BERAS 5KG 52.000", "GULA PASIR 2x 17.500", "AQUA GALON 19.000".
 */
fun parseReceiptLine(rawLine: String): ParsedReceiptLine? {
    val line = rawLine.trim()
    if (line.length < 3) return null
    val upper = line.uppercase()
    val skipWords = listOf(
        "TOTAL", "SUBTOTAL", "SUB TOTAL", "TUNAI", "KEMBALI", "KEMBALIAN",
        "DISKON", "DISC", "PAJAK", "PPN", "BAYAR", "TERIMA KASIH", "KASIR",
        "STRUK", "NOTA", "JL.", "JALAN", "TELP", "TELPON", "NPWP", "KEMBALI:"
    )
    if (skipWords.any { upper.contains(it) }) return null
    // Pola "NAMA Nx HARGA" dikenali SEBELUM harga akhir dipotong: di baris utuh,
    // angka setelah "x" adalah harga satuan (bukan bagian nama). Contoh:
    // "GULA PASIR 2x 17.500" -> nama "GULA PASIR", qty 2, satuan 17.500, total 35.000.
    // (Dulu LINE_PRICE_REGEX memotong harga dulu sehingga "2x" tertinggal di nama
    // dan QTY_REGEX — yang menuntut angka setelah "x" — tidak pernah cocok.)
    val qtyFull = QTY_FULL_REGEX.find(line)
    if (qtyFull != null) {
        val cleanName = qtyFull.groupValues[1].trim()
        val qty = qtyFull.groupValues[2].toIntOrNull() ?: 1
        val unit = parsePriceText(qtyFull.groupValues[3]) ?: return null
        if (cleanName.length < 2 || qty <= 0 || unit <= 0) return null
        val lineTotal = safeReceiptLineTotal(qty, unit) ?: return null
        return ParsedReceiptLine(cleanName, qty, unit, lineTotal)
    }
    val m = LINE_PRICE_REGEX.find(line) ?: return null
    val namePart = m.groupValues[1].trim()
    val priceText = m.groupValues[2]
    if (namePart.length < 2) return null
    val lineTotal = parsePriceText(priceText) ?: return null
    if (lineTotal <= 0) return null
    // Pola "Nx" yang tertinggal di ujung nama setelah harga akhir dipotong,
    // mis. "GULA PASIR 2x" + harga 17.500 -> qty 2, satuan 17.500, total 35.000.
    val trailingQty = QTY_TRAILING_REGEX.find(namePart)
    if (trailingQty != null) {
        val qty = trailingQty.groupValues[1].toIntOrNull() ?: 1
        val cleanName = namePart.replace(QTY_TRAILING_REGEX, "").trim().trim('-', ':', '.')
        if (cleanName.length >= 2 && qty > 0) {
            val total = safeReceiptLineTotal(qty, lineTotal) ?: return null
            return ParsedReceiptLine(cleanName, qty, lineTotal, total)
        }
    }
    val qtyMatch = QTY_REGEX.find(namePart)
    return if (qtyMatch != null) {
        val qty = qtyMatch.groupValues[1].toIntOrNull() ?: 1
        val unit = parsePriceText(qtyMatch.groupValues[2]) ?: lineTotal
        val cleanName = namePart.replace(QTY_REGEX, "").trim().trim('-', ':', '.')
        if (cleanName.length < 2) null
        else {
            val total = safeReceiptLineTotal(qty, unit) ?: return null
            ParsedReceiptLine(cleanName, qty, unit, total)
        }
    } else {
        ParsedReceiptLine(namePart, 1, lineTotal, lineTotal)
    }
}

/**
 * Match a whole word or phrase, not an arbitrary substring.
 * This prevents brand names such as "Gudang Garam" from matching "udang".
 */
private fun containsWholePhrase(text: String, phrase: String): Boolean {
    val needle = phrase.trim().replace(Regex("\\s+"), " ")
    if (needle.isEmpty()) return false
    var from = 0
    while (from <= text.length - needle.length) {
        val index = text.indexOf(needle, startIndex = from, ignoreCase = true)
        if (index < 0) return false
        val end = index + needle.length
        val leftBoundary = index == 0 || !text[index - 1].isLetterOrDigit()
        val rightBoundary = end == text.length || !text[end].isLetterOrDigit()
        if (leftBoundary && rightBoundary) return true
        from = index + 1
    }
    return false
}

/** Tebak kelompok pengeluaran umum dari nama barang (dipakai Foto Struk + saran kategori).
 *  Code 6: mengenal anak Motor (oli → Oli, servis/bengkel → Servis,
 *  pajak/STNK → Pajak & STNK, parkir/tol → Parkir & Tol) dan Perawatan Diri
 *  (lotion/sampo/sabun mandi — tadinya ditebak ke Rumah Tangga/Kesehatan,
 *  sumber keluhan Vaseline 2026-12-06). */
fun guessCategoryId(itemName: String): Int {
    val n = itemName.lowercase().trim()
    return when {
        // Tagihan & utilitas rumah: dipisah agar tak tercampur dengan belanja.
        listOf("token listrik", "pln", "tagihan listrik", "listrik bulanan").any { containsWholePhrase(n, it) } -> 5
        listOf("pdam", "tagihan air", "air ledeng").any { containsWholePhrase(n, it) } -> 5
        listOf("wifi rumah", "internet rumah", "indihome", "biznet", "first media", "myrepublic").any { containsWholePhrase(n, it) } -> 5
        listOf("netflix", "spotify", "youtube premium", "disney+", "prime video", "google one", "icloud").any { containsWholePhrase(n, it) } -> 5
        listOf("pulsa", "voucher telepon", "isi ulang pulsa").any { containsWholePhrase(n, it) } -> 20
        listOf("paket data", "kuota", "top up data").any { containsWholePhrase(n, it) } -> 20

        // Makanan: kelompok khusus mendahului fallback bahan pokok.
        listOf("pesan antar", "gofood", "grabfood", "shopeefood", "delivery makanan").any { containsWholePhrase(n, it) } -> 1
        listOf("restoran", "rumah makan", "warung makan", "makan di luar", "katering").any { containsWholePhrase(n, it) } -> 1
        listOf("kopi", "coffee", "cafe", "kafe", "espresso", "latte").any { containsWholePhrase(n, it) } -> 1
        listOf("teh botol", "minuman", "jus ", "juice", "soda", "air mineral").any { containsWholePhrase(n, it) } -> 1
        listOf("wortel", "bayam", "kangkung", "brokoli", "tomat", "kentang", "bawang", "cabai",
            "cabe", "apel", "jeruk", "pisang", "anggur", "pepaya", "semangka", "buah").any { containsWholePhrase(n, it) } -> 1
        listOf("ayam", "daging", "ikan", "udang", "cumi", "sosis", "bakso", "sapi", "kambing").any { containsWholePhrase(n, it) } -> 1
        listOf("ketumbar", "merica", "lada", "kunyit", "jahe", "kemiri", "ketumbar", "bumbu").any { containsWholePhrase(n, it) } -> 1
        listOf("roti", "bakery", "donat", "kue", "bolu", "pastry").any { containsWholePhrase(n, it) } -> 1
        listOf("susu", "yogurt", "keju", "mentega", "butter").any { containsWholePhrase(n, it) } -> 1
        listOf("beras", "gula", "minyak goreng", "telur", "mie", "mi instan", "indomie",
            "santan", "kecap", "saos", "saus", "snack", "camilan").any { containsWholePhrase(n, it) } -> 1

        // Biaya kendaraan disarankan ke satu kategori utama; rincian barang/jasa
        // tetap tersimpan pada nama item/transaksi, bukan menjadi subkategori default.
        listOf(
            "oli", "oil", "pelumas", "bengkel", "servis", "service",
            "ganti ban", "ban motor", "pajak kendaraan", "pajak motor",
            "pajak mobil", "stnk", "bpkb", "parkir", "toll", "tol ",
            "e-toll", "bbm mobil", "pertalite", "pertamax", "solar",
            "bensin", "ojek", "motor"
        ).any { containsWholePhrase(n, it) } -> 23
        listOf("gas", "lpg", "elpiji").any { containsWholePhrase(n, it) } -> 16

        // Air minum dan kebersihan rumah.
        listOf("aqua", "galon", "air minum", "le minerale", "vit", "club").any { containsWholePhrase(n, it) } -> 17
        listOf("laundry", "cuci kiloan", "dry clean").any { containsWholePhrase(n, it) } -> 6
        listOf("sabun cuci", "deterjen", "pembersih", "tisu", "karbol", "pemutih").any { containsWholePhrase(n, it) } -> 6

        // Perawatan diri dan kesehatan.
        listOf("perawatan diri", "sampo", "shampo", "lotion", "bedak", "parfum", "pasta gigi",
            "odol", "sikat gigi", "sabun mandi", "sabun cair", "deodoran", "sunscreen",
            "skincare", "serum", "moisturizer", "toner").any { containsWholePhrase(n, it) } -> 28
        listOf("dokter gigi", "klinik gigi", "tambal gigi", "cabut gigi").any { containsWholePhrase(n, it) } -> 4
        listOf("rumah sakit", "rawat inap", "ugd").any { containsWholePhrase(n, it) } -> 4
        listOf("bpjs kesehatan", "iuran bpjs").any { containsWholePhrase(n, it) } -> 4
        listOf("vitamin", "suplemen").any { containsWholePhrase(n, it) } -> 4
        listOf("obat", "apotek", "farmasi").any { containsWholePhrase(n, it) } -> 4
        listOf("dokter", "konsultasi medis", "klinik").any { containsWholePhrase(n, it) } -> 4

        // Anak, peliharaan, perjalanan, dan pekerjaan/usaha.
        listOf("popok", "pampers", "diapers").any { containsWholePhrase(n, it) } -> -1120
        listOf("susu bayi", "formula bayi", "mpasi").any { containsWholePhrase(n, it) } -> -1120
        listOf("daycare", "pengasuh", "babysitter").any { containsWholePhrase(n, it) } -> -1120
        listOf("makanan kucing", "makanan anjing", "pakan hewan", "pasir kucing").any { containsWholePhrase(n, it) } -> -1160
        listOf("dokter hewan", "klinik hewan", "vaksin hewan").any { containsWholePhrase(n, it) } -> -1160
        listOf("tiket pesawat", "airline", "boarding pass").any { containsWholePhrase(n, it) } -> -1130
        listOf("hotel", "penginapan", "homestay", "guest house").any { containsWholePhrase(n, it) } -> -1130
        listOf("bahan baku", "stok barang", "barang dagangan").any { containsWholePhrase(n, it) } -> -1140
        listOf("ongkir", "jasa kirim", "logistik", "ekspedisi").any { containsWholePhrase(n, it) } -> -1140
        listOf("iklan", "ads", "promosi").any { containsWholePhrase(n, it) } -> -1140
        listOf("admin bank", "biaya admin", "biaya transfer").any { containsWholePhrase(n, it) } -> -1170

        // Istilah umum: hindari membuat kategori dari merek atau nama barang.
        // Letakkan setelah aturan khusus (mis. makanan hewan) agar tidak salah klasifikasi.
        listOf("makan", "makanan", "food").any { containsWholePhrase(n, it) } -> 1

        // Kategori umum yang tetap dipakai untuk struk sederhana.
        listOf("rokok", "kretek", "filter").any { containsWholePhrase(n, it) } -> 19
        listOf("jajan", "coklat", "permen", "es krim", "ciki").any { containsWholePhrase(n, it) } -> 18
        listOf("baju", "celana", "kaos", "sepatu", "sandal").any { containsWholePhrase(n, it) } -> 9
        listOf("sabun", "deterjen", "pembersih", "tisu").any { containsWholePhrase(n, it) } -> 6
        else -> -1300 // Perlu Ditinjau; jangan menebak kategori untuk OCR yang tidak dikenali.
    }
}

/**
 * Hitung grand total seluruh item struk dengan pemeriksaan overflow.
 * null berarti ada kuantitas/harga yang tidak valid atau total melampaui Long.
 */
fun safeReceiptLineSum(lines: List<Pair<Int, Long>>): Long? {
    var total = 0L
    for ((quantity, unitPrice) in lines) {
        val lineTotal = safeReceiptLineTotal(quantity, unitPrice) ?: return null
        total = try {
            Math.addExact(total, lineTotal)
        } catch (_: ArithmeticException) {
            return null
        }
    }
    return total
}

/** Selisih total struk vs jumlah baris: positif = struk lebih besar dari baris. */
fun receiptTotalDiff(receiptTotal: Long, lineSum: Long): Long = receiptTotal - lineSum
 
private val RECEIPT_TOTAL_LABEL = Regex(
    """\b(?:GRAND\s*TOTAL|TOTAL(?:\s+(?:BAYAR|BELANJA|TAGIHAN))?|JUMLAH(?:\s+BAYAR)?)\b""",
    RegexOption.IGNORE_CASE
)
private val RECEIPT_MONEY_AFTER_LABEL = Regex("""(?:RP\s*)?([0-9][0-9.,]*)""", RegexOption.IGNORE_CASE)

/**
 * Ambil grand total dari satu baris OCR. Baris subtotal, total pajak,
 * total diskon dan total barang sengaja tidak dipakai sebagai grand total.
 */
fun parseReceiptTotalLine(rawLine: String): Long? {
    val upper = rawLine.uppercase()
    if (
        Regex("""\bSUB\s*TOTAL\b""").containsMatchIn(upper) ||
        Regex("""\bTOTAL\s+(?:ITEM|DISKON|PPN|PAJAK|SEBELUM)\b""").containsMatchIn(upper)
    ) return null

    val label = RECEIPT_TOTAL_LABEL.find(rawLine) ?: return null
    val remaining = rawLine.substring(label.range.last + 1)
    val numeric = RECEIPT_MONEY_AFTER_LABEL.findAll(remaining).lastOrNull()
        ?.groupValues?.getOrNull(1) ?: return null
    return parsePriceText(numeric)?.takeIf { it > 0L }
}

/** Ambil baris grand total terakhir agar subtotal atau total item awal tidak menang. */
fun guessReceiptTotal(lines: List<String>): Long? =
    lines.asReversed().firstNotNullOfOrNull(::parseReceiptTotalLine)

private val RECEIPT_ISO_DATE = Regex("""\b(20\d{2})[-/.](\d{1,2})[-/.](\d{1,2})\b""")
private val RECEIPT_DMY_DATE = Regex("""\b(\d{1,2})[-/.](\d{1,2})[-/.](20\d{2}|\d{2})\b""")
private val RECEIPT_MONTH_DATE = Regex(
    """\b(\d{1,2})\s+(jan(?:uari)?|feb(?:ruari)?|mar(?:et)?|apr(?:il)?|mei|jun(?:i)?|jul(?:i)?|agu(?:stus)?|sep(?:tember)?|okt(?:ober)?|nov(?:ember)?|des(?:ember)?)\s+(20\d{2}|\d{2})\b""",
    RegexOption.IGNORE_CASE
)
private val INDONESIAN_MONTHS = mapOf(
    "jan" to 1, "januari" to 1,
    "feb" to 2, "februari" to 2,
    "mar" to 3, "maret" to 3,
    "apr" to 4, "april" to 4,
    "mei" to 5,
    "jun" to 6, "juni" to 6,
    "jul" to 7, "juli" to 7,
    "agu" to 8, "agustus" to 8,
    "sep" to 9, "september" to 9,
    "okt" to 10, "oktober" to 10,
    "nov" to 11, "november" to 11,
    "des" to 12, "desember" to 12
)

private fun validReceiptDate(year: Int, month: Int, day: Int): String? =
    try {
        java.time.LocalDate.of(year, month, day).toString()
    } catch (_: Exception) {
        null
    }

/**
 * Deteksi tanggal struk format Indonesia (DD/MM/YYYY, DD-MM-YY,
 * YYYY-MM-DD, atau 11 Desember 2026). Hanya saran; pengguna tetap bisa
 * mengganti tanggal melalui date picker.
 */
fun parseReceiptDateText(rawLine: String): String? {
    RECEIPT_ISO_DATE.find(rawLine)?.let { match ->
        return validReceiptDate(
            match.groupValues[1].toInt(),
            match.groupValues[2].toInt(),
            match.groupValues[3].toInt()
        )
    }
    RECEIPT_DMY_DATE.find(rawLine)?.let { match ->
        val rawYear = match.groupValues[3].toInt()
        val year = if (match.groupValues[3].length == 2) 2000 + rawYear else rawYear
        return validReceiptDate(year, match.groupValues[2].toInt(), match.groupValues[1].toInt())
    }
    RECEIPT_MONTH_DATE.find(rawLine)?.let { match ->
        val rawYear = match.groupValues[3].toInt()
        val year = if (match.groupValues[3].length == 2) 2000 + rawYear else rawYear
        val month = INDONESIAN_MONTHS[match.groupValues[2].lowercase()] ?: return null
        return validReceiptDate(year, month, match.groupValues[1].toInt())
    }
    return null
}

fun guessReceiptDate(lines: List<String>): String? =
    lines.firstNotNullOfOrNull(::parseReceiptDateText)

