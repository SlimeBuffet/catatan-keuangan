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

/** Accepts new PBKDF2 hashes and legacy salted SHA-256 hashes during migration. */
fun verifySecret(secret: String, salt: String, expectedHash: String): Boolean {
    val expected = expectedHash.toByteArray(Charsets.US_ASCII)
    val current = hashSecret(secret, salt).toByteArray(Charsets.US_ASCII)
    if (MessageDigest.isEqual(current, expected)) return true

    val legacy = sha256Hex("$salt:$secret").toByteArray(Charsets.US_ASCII)
    return MessageDigest.isEqual(legacy, expected)
}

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
        return ParsedReceiptLine(cleanName, qty, unit, qty.toLong() * unit)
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
            return ParsedReceiptLine(cleanName, qty, lineTotal, qty.toLong() * lineTotal)
        }
    }
    val qtyMatch = QTY_REGEX.find(namePart)
    return if (qtyMatch != null) {
        val qty = qtyMatch.groupValues[1].toIntOrNull() ?: 1
        val unit = parsePriceText(qtyMatch.groupValues[2]) ?: lineTotal
        val cleanName = namePart.replace(QTY_REGEX, "").trim().trim('-', ':', '.')
        if (cleanName.length < 2) null
        else ParsedReceiptLine(cleanName, qty, unit, lineTotal)
    } else {
        ParsedReceiptLine(namePart, 1, lineTotal, lineTotal)
    }
}

/** Tebak kategori dari nama barang (dipakai Foto Struk + saran kategori).
 *  Code 6: mengenal anak Motor (oli → Oli, servis/bengkel → Servis,
 *  pajak/STNK → Pajak & STNK, parkir/tol → Parkir & Tol) dan Perawatan Diri
 *  (lotion/sampo/sabun mandi — tadinya ditebak ke Rumah Tangga/Kesehatan,
 *  sumber keluhan Vaseline 2026-12-06). */
fun guessCategoryId(itemName: String): Int {
    val n = itemName.lowercase()
    return when {
        listOf("gas", "lpg", "elpiji").any { n.contains(it) } -> 16
        listOf("aqua", "galon", "air minum", "le minerale", "vit", "club").any { n.contains(it) } -> 17
        listOf("beras", "gula", "minyak", "telur", "sayur", "lauk", "ayam", "daging", "ikan",
            "roti", "susu", "kopi", "teh", "makan", "nasi", "mie", "indomie", "buah",
            "santan", "kecap", "saos", "bumbu", "snack", "camilan").any { n.contains(it) } -> 1
        listOf("oli", "oil").any { n.contains(it) } -> 24
        listOf("bengkel", "servis", "service", "ganti ban", "ban motor").any { n.contains(it) } -> 25
        listOf("pajak", "stnk", "bpkb").any { n.contains(it) } -> 26
        listOf("parkir", "toll", "tol ").any { n.contains(it) } -> 27
        listOf("bensin", "pertalite", "pertamax", "solar", "ojek", "motor").any { n.contains(it) } -> 2
        listOf("sampo", "shampo", "lotion", "vaseline", "bedak", "parfum", "pasta gigi",
            "odol", "sikat gigi", "sabun mandi", "sabun cair", "deodoran", "sunscreen").any { n.contains(it) } -> 28
        listOf("sabun", "deterjen", "pembersih", "tisu").any { n.contains(it) } -> 6
        listOf("pulsa", "kuota", "internet", "token", "listrik").any { n.contains(it) } -> 20
        listOf("rokok", "kretek", "filter").any { n.contains(it) } -> 19
        listOf("jajan", "coklat", "permen", "es krim", "ciki").any { n.contains(it) } -> 18
        listOf("obat", "vitamin", "dokter", "apotek").any { n.contains(it) } -> 4
        listOf("baju", "celana", "kaos", "sepatu", "sandal").any { n.contains(it) } -> 9
        else -> 3 // Belanja
    }
}

/** Selisih total struk vs jumlah baris: positif = struk lebih besar dari baris. */
fun receiptTotalDiff(receiptTotal: Long, lineSum: Long): Long = receiptTotal - lineSum
