package id.catatan.keuangan.data

// ---------------------------------------------------------------------------
// Sub-kategori (Opsi B, code 6) — logika murni, bisa diuji unit di JVM.
// ---------------------------------------------------------------------------

/** Id kategori induk baru Motor + anak-anaknya (Seed.kt). */
object SubcategoryIds {
    const val MOTOR: Long = 23L
    const val BENSIN: Long = 2L // id lama "Transport & Bensin", dijadikan anak Motor
    const val OLI: Long = 24L
    const val SERVIS: Long = 25L
    const val PAJAK_STNK: Long = 26L
    const val PARKIR_TOL: Long = 27L
    const val PERAWATAN_DIRI: Long = 28L
}

/**
 * Id kategori tingkat atas dari satu kategori: bila kategori punya induk,
 * kembalikan id induknya; bila tidak, kembalikan id-nya sendiri.
 * Rantai dijaga maksimal 1 tingkat (induk tidak boleh punya induk lagi),
 * tapi loop ini aman bila data lama menyimpang.
 */
fun topLevelCategoryId(cat: Category, byId: Map<Long, Category>): Long {
    var current = cat
    var guard = 0
    while (current.parentId != null && guard < 5) {
        val parent = byId[current.parentId] ?: break
        current = parent
        guard++
    }
    return current.id
}

/** Semua anak langsung dari satu induk, urut id. */
fun childCategoryIds(parentId: Long, cats: List<Category>): List<Long> =
    cats.filter { it.parentId == parentId }.map { it.id }.sorted()

/**
 * Urutan pemilih kategori yang berkelompok (induk → anak): kategori tingkat
 * atas urut id; tiap anak langsung menyusul induknya. Dipakai pemilih di
 * Catat Uang, Foto Struk, dan Batas Belanja.
 */
fun orderedCategoriesForPicker(cats: List<Category>, kind: String): List<Category> {
    val ofKind = cats.filter { it.kind == kind }
    val byId = ofKind.associateBy { it.id }
    val tops = ofKind.filter { it.parentId == null || byId[it.parentId] == null }.sortedBy { it.id }
    val out = mutableListOf<Category>()
    for (top in tops) {
        out += top
        out += ofKind.filter { it.parentId == top.id }.sortedBy { it.id }
    }
    // Pengaman: kategori yang induknya tidak ada di daftar tetap tampil.
    for (c in ofKind) if (c !in out) out += c
    return out
}

/**
 * Hitung sisipan backfill kategori bawaan baru untuk pengguna lama.
 * ensureSeeded() lama hanya mengisi bila tabel kosong — pengguna lama tidak
 * pernah mendapat Motor + anak + Perawatan Diri. Fungsi ini, dari daftar
 * kategori yang sudah ada, mengembalikan kategori bawaan yang HILANG
 * (dicocokkan nama + jenis, seperti aplikasi web) beserta id yang harus
 * dipakai: id seed bila masih kosong, kalau tidak id kosong berikutnya
 * (max + 1) supaya kategori buatan pengguna (id 23+) tidak pernah tertimpa.
 * Kategori 2 yang masih bernama lama "Transport & Bensin" BUKAN sisipan —
 * namanya diubah jadi "Bensin" + parentId Motor oleh pemanggil (lihat
 * Repository.backfillBuiltins).
 */
fun computeBuiltinBackfill(existing: List<Category>): List<Category> {
    val usedIds = existing.map { it.id }.toMutableSet()
    val byNameKind = existing.map { it.name.trim().lowercase() to it.kind }.toSet()
    var maxId = usedIds.maxOrNull() ?: 0L
    fun nextFreeId(preferred: Long): Long {
        if (preferred !in usedIds) return preferred
        maxId += 1
        return maxId
    }
    // Motor dulu — anak-anak butuh id Motor yang sebenarnya.
    var motorId: Long? = existing.firstOrNull { it.name == "Motor" && it.kind == "keluar" }?.id
    val inserts = mutableListOf<Category>()
    if (motorId == null) {
        motorId = nextFreeId(SubcategoryIds.MOTOR)
        usedIds += motorId
        inserts += SeedCategories.all.first { it.id == SubcategoryIds.MOTOR }.copy(id = motorId)
    }
    val motor = motorId!!
    for (seed in SeedCategories.all) {
        if (seed.id == SubcategoryIds.MOTOR) continue
        if (seed.id <= CategoryCatalog.BUILTIN_MAX_ID && seed.name.trim().lowercase() to seed.kind !in byNameKind) {
            // Kategori bawaan yang hilang — tapi id 2 (Bensin) tidak disisipkan:
            // id 2 sudah ada di pengguna lama (sebagai "Transport & Bensin").
            if (seed.id == SubcategoryIds.BENSIN) continue
            val id = nextFreeId(seed.id)
            usedIds += id
            val parentId = if (seed.parentId != null) motor else null
            inserts += seed.copy(id = id, parentId = parentId)
        }
    }
    return inserts
}

/**
 * Everyday category choices: expose only broad parent categories.
 *
 * Detailed child rows remain in Room so historical transactions and backups
 * stay compatible, but routine entry should not overwhelm users with them.
 * A custom category without a valid parent remains visible as a top-level item.
 */
fun broadCategoriesForPicker(cats: List<Category>, kind: String): List<Category> {
    val ofKind = cats.filter { it.kind == kind }
    val byId = ofKind.associateBy { it.id }
    val retiredLegacyGroups = setOf(22L) // Servis & Pajak Motor is represented by Motor now.
    return ofKind
        .filter { it.id !in retiredLegacyGroups && (it.parentId == null || byId[it.parentId] == null) }
        .sortedBy { it.id }
}

/** Apakah satu warna hex tergolong ungu (untuk test anti-ungu P0-1). */
fun isPurpleHex(hex: String): Boolean {
    val clean = hex.trim().removePrefix("#")
    if (clean.length != 6) return false
    val r = clean.substring(0, 2).toIntOrNull(16) ?: return false
    val g = clean.substring(2, 4).toIntOrNull(16) ?: return false
    val b = clean.substring(4, 6).toIntOrNull(16) ?: return false
    // Ungu: biru dominan, merah menengah, hijau paling kecil (rona ~260–300°).
    return b > r && b > g && r > g && (b - g) >= 40
}
