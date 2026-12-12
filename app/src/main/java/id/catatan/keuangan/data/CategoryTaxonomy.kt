package id.catatan.keuangan.data

/**
 * Katalog kategori keluarga dengan kelompok utama, bukan rincian barang.
 *
 * ID negatif dipakai khusus untuk kategori bawaan tambahan agar tidak
 * menabrak ID kategori lama (1–28) maupun kategori buatan pengguna (29+).
 * Kategori ini adalah baris database biasa dan ikut masuk ke backup.
 */
object CompleteCategoryTaxonomy {
    const val UNCLASSIFIED_ID: Long = -1300L

    private fun c(
        id: Long,
        name: String,
        kind: String,
        icon: String,
        color: String,
        parentId: Long? = null
    ) = Category(
        id = id,
        name = name,
        kind = kind,
        icon = icon,
        color = color,
        isCustom = false,
        createdAt = 0L,
        parentId = parentId
    )

    /** Tambahan kelompok utama; kategori lama tetap dipakai. */
    /** Broad family expense/income groups only. Item details stay on the transaction/receipt line. */
    val additions: List<Category> = listOf(
        c(-1120, "Anak & Keluarga", "keluar", "child-care", "#DB2777"),
        c(-1130, "Perjalanan & Liburan", "keluar", "flight", "#0284C7"),
        c(-1140, "Pekerjaan & Usaha", "keluar", "briefcase", "#0E7C86"),
        c(-1150, "Pajak & Asuransi", "keluar", "receipt", "#78716C"),
        c(-1160, "Hewan Peliharaan", "keluar", "pets", "#92400E"),
        c(-1170, "Biaya Bank", "keluar", "account-balance", "#44403C"),
        c(-1240, "Pendapatan Sampingan", "masuk", "briefcase", "#0B5D43"),
        c(-1250, "Sewa & Pendapatan Aset", "masuk", "home", "#0E7C86"),
        c(UNCLASSIFIED_ID, "Perlu Ditinjau", "keluar", "layout-grid", "#78716C")
    )

    /**
     * Tambahkan hanya kategori yang belum ada. Jika kategori bernama sama
     * sudah dibuat pengguna, referensikan ID yang ada untuk relasi induk;
     * jangan membuat duplikat. Bila ID negatif lama terpakai, cari slot
     * negatif lain. ID kategori buatan (positif) tidak disentuh.
     */
    fun missingFrom(existing: List<Category>): List<Category> {
        val byName = existing.associateBy { it.kind to it.name.trim().lowercase() }
        val usedIds = existing.map { it.id }.toMutableSet()
        val resolvedIds = linkedMapOf<Long, Long>()
        var fallbackId = -2000L

        for (seed in additions) {
            val existingMatch = byName[seed.kind to seed.name.trim().lowercase()]
            val resolved = when {
                existingMatch != null -> existingMatch.id
                seed.id !in usedIds -> seed.id
                else -> {
                    while (fallbackId in usedIds) fallbackId--
                    fallbackId--
                }
            }
            resolvedIds[seed.id] = resolved
            if (existingMatch == null) usedIds += resolved
        }

        return additions.filter { seed ->
            byName[seed.kind to seed.name.trim().lowercase()] == null
        }.map { seed ->
            val parent = seed.parentId?.let { parentId ->
                resolvedIds[parentId] ?: existing.firstOrNull { it.id == parentId }?.id ?: parentId
            }
            seed.copy(id = resolvedIds.getValue(seed.id), parentId = parent)
        }
    }
}
