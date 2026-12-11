package id.catatan.keuangan.data

/**
 * Katalog kategori rumah tangga yang lebih lengkap.
 *
 * ID negatif dipakai khusus untuk kategori bawaan tambahan agar tidak
 * menabrak ID kategori lama (1–28) maupun kategori buatan pengguna (29+).
 * Kategori ini adalah baris database biasa dan ikut masuk ke backup.
 */
object CompleteCategoryTaxonomy {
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

    /** Tambahan pengeluaran + pemasukan; kategori lama tetap dipakai. */
    val additions: List<Category> = listOf(
        // ── MAKAN & MINUM (kategori induk lama: 1) ─────────────────────
        c(-1000, "Bahan Pokok", "keluar", "shopping-basket", "#E8720C", 1),
        c(-1001, "Sayur & Buah", "keluar", "fastfood", "#1E9E6A", 1),
        c(-1002, "Daging & Ikan", "keluar", "fastfood", "#B91C1C", 1),
        c(-1003, "Bumbu & Bahan Masak", "keluar", "utensils", "#92400E", 1),
        c(-1004, "Roti & Kue", "keluar", "cookie", "#C77F1A", 1),
        c(-1005, "Susu & Produk Olahan", "keluar", "glass-water", "#0284C7", 1),
        c(-1006, "Makan di Luar", "keluar", "local-cafe", "#E8720C", 1),
        c(-1007, "Pesan Antar Makanan", "keluar", "fastfood", "#DC2626", 1),
        c(-1008, "Minuman", "keluar", "glass-water", "#0284C7", 1),
        c(-1009, "Kopi & Kafe", "keluar", "local-cafe", "#92400E", 1),

        // ── BELANJA (kategori induk lama: 3) ───────────────────────────
        c(-1010, "Kebutuhan Harian", "keluar", "shopping-basket", "#1E9E6A", 3),
        c(-1011, "Perlengkapan Rumah", "keluar", "home", "#B07D2B", 3),
        c(-1012, "Elektronik", "keluar", "computer", "#2563EB", 3),
        c(-1013, "Belanja Marketplace", "keluar", "shopping-bag", "#E8720C", 3),
        c(-1014, "Perlengkapan Dapur", "keluar", "utensils", "#92400E", 3),
        c(-1015, "Perlengkapan Pribadi", "keluar", "shopping-bag", "#0E7C86", 3),

        // ── KESEHATAN (kategori induk lama: 4) ──────────────────────────
        c(-1020, "Dokter & Konsultasi", "keluar", "medical-services", "#DC2626", 4),
        c(-1021, "Obat & Apotek", "keluar", "local-pharmacy", "#B91C1C", 4),
        c(-1022, "Rumah Sakit", "keluar", "medical-services", "#DC2626", 4),
        c(-1023, "Perawatan Gigi", "keluar", "medical-services", "#0E7C86", 4),
        c(-1024, "Perawatan Mata", "keluar", "medical-services", "#0284C7", 4),
        c(-1025, "Laboratorium & Tes", "keluar", "medical-services", "#0E7C86", 4),
        c(-1026, "Vitamin & Suplemen", "keluar", "local-pharmacy", "#1E9E6A", 4),
        c(-1027, "BPJS Kesehatan", "keluar", "receipt", "#1E9E6A", 4),

        // ── TAGIHAN (kategori induk lama: 5) ────────────────────────────
        c(-1030, "Listrik & Token", "keluar", "bolt", "#CA8A04", 5),
        c(-1031, "Air & PDAM", "keluar", "water-drop", "#0284C7", 5),
        c(-1032, "Internet Rumah", "keluar", "wifi", "#0E7490", 5),
        c(-1033, "Telepon & TV Kabel", "keluar", "phone-android", "#2563EB", 5),
        c(-1034, "Langganan Digital", "keluar", "computer", "#0E7C86", 5),
        c(-1035, "Iuran Lingkungan", "keluar", "home", "#365314", 5),
        c(-1036, "Biaya Admin Tagihan", "keluar", "receipt", "#78716C", 5),

        // ── RUMAH TANGGA (kategori induk lama: 6) ───────────────────────
        c(-1040, "Sewa & Kontrak Rumah", "keluar", "home", "#92400E", 6),
        c(-1041, "Laundry", "keluar", "local-laundry-service", "#0E7C86", 6),
        c(-1042, "Kebersihan Rumah", "keluar", "cleaning-services", "#1E9E6A", 6),
        c(-1043, "Perbaikan Rumah", "keluar", "wrench", "#92400E", 6),
        c(-1044, "Perabot Rumah", "keluar", "home", "#B07D2B", 6),
        c(-1045, "Keamanan Rumah", "keluar", "home", "#365314", 6),

        // ── PENDIDIKAN (kategori induk lama: 7) ─────────────────────────
        c(-1050, "Biaya Sekolah", "keluar", "graduation-cap", "#0E7C86", 7),
        c(-1051, "Kuliah & Kampus", "keluar", "graduation-cap", "#2563EB", 7),
        c(-1052, "Buku & Alat Tulis", "keluar", "book", "#92400E", 7),
        c(-1053, "Kursus & Pelatihan", "keluar", "graduation-cap", "#0E7C86", 7),
        c(-1054, "Seragam & Perlengkapan", "keluar", "shirt", "#365314", 7),
        c(-1055, "Ujian & Sertifikasi", "keluar", "description", "#78716C", 7),

        // ── HIBURAN (kategori induk lama: 8) ───────────────────────────
        c(-1060, "Film & Bioskop", "keluar", "clapperboard", "#DC2626", 8),
        c(-1061, "Musik", "keluar", "music-note", "#0E7C86", 8),
        c(-1062, "Game & Aplikasi", "keluar", "sports-esports", "#2563EB", 8),
        c(-1063, "Hobi & Koleksi", "keluar", "camera", "#92400E", 8),
        c(-1064, "Rekreasi", "keluar", "park", "#1E9E6A", 8),
        c(-1065, "Konser & Acara", "keluar", "celebration", "#C77F1A", 8),

        // ── PAKAIAN (kategori induk lama: 9) ────────────────────────────
        c(-1070, "Baju & Pakaian", "keluar", "shirt", "#2563EB", 9),
        c(-1071, "Sepatu & Sandal", "keluar", "shopping-bag", "#0E7C86", 9),
        c(-1072, "Tas & Aksesori", "keluar", "shopping-bag", "#DB2777", 9),
        c(-1073, "Jahit & Permak", "keluar", "content-cut", "#92400E", 9),

        // ── MOTOR & KENDARAAN (kategori induk lama: 23) ─────────────────
        c(-1080, "BBM Mobil", "keluar", "local-gas-station", "#CA8A04", 23),
        c(-1081, "Servis Mobil", "keluar", "wrench", "#6B5B45", 23),
        c(-1082, "Pajak Mobil", "keluar", "description", "#0E7490", 23),
        c(-1083, "Asuransi Kendaraan", "keluar", "receipt", "#365314", 23),
        c(-1084, "Cuci Kendaraan", "keluar", "water-drop", "#0284C7", 23),

        // ── PERAWATAN DIRI (kategori induk lama: 28) ────────────────────
        c(-1090, "Skincare", "keluar", "spa", "#DB2777", 28),
        c(-1091, "Haircare", "keluar", "content-cut", "#92400E", 28),
        c(-1092, "Bodycare", "keluar", "spa", "#DB2777", 28),
        c(-1093, "Kosmetik & Makeup", "keluar", "spa", "#C77F1A", 28),
        c(-1094, "Salon & Barber", "keluar", "content-cut", "#0E7C86", 28),
        c(-1095, "Spa & Pijat", "keluar", "spa", "#DB2777", 28),

        // ── KOMUNIKASI & DIGITAL (kategori induk lama: 20) ──────────────
        c(-1100, "Pulsa", "keluar", "phone-android", "#0284C7", 20),
        c(-1101, "Paket Data", "keluar", "wifi", "#0E7490", 20),
        c(-1102, "Aplikasi & Software", "keluar", "computer", "#2563EB", 20),
        c(-1103, "Cloud Storage", "keluar", "computer", "#0E7C86", 20),
        c(-1104, "Domain & Hosting", "keluar", "computer", "#365314", 20),

        // ── SOSIAL & IBADAH (kategori induk lama: 21) ────────────────────
        c(-1110, "Zakat", "keluar", "heart-handshake", "#365314", 21),
        c(-1111, "Sedekah & Donasi", "keluar", "heart-handshake", "#1E9E6A", 21),
        c(-1112, "Ibadah", "keluar", "heart-handshake", "#365314", 21),
        c(-1113, "Bantuan Keluarga", "keluar", "heart-handshake", "#0E7C86", 21),
        c(-1114, "Hadiah & Sumbangan", "keluar", "gift", "#C77F1A", 21),

        // ── ANAK & KELUARGA (induk baru) ────────────────────────────────
        c(-1120, "Anak & Keluarga", "keluar", "child-care", "#DB2777"),
        c(-1121, "Susu & Makanan Bayi", "keluar", "glass-water", "#0284C7", -1120),
        c(-1122, "Popok & Perlengkapan Bayi", "keluar", "child-care", "#DB2777", -1120),
        c(-1123, "Daycare & Pengasuh", "keluar", "child-care", "#0E7C86", -1120),
        c(-1124, "Mainan Anak", "keluar", "sports-esports", "#C77F1A", -1120),
        c(-1125, "Kebutuhan Anak", "keluar", "shopping-bag", "#DB2777", -1120),
        c(-1126, "Kegiatan Anak", "keluar", "celebration", "#1E9E6A", -1120),

        // ── PERJALANAN & AKOMODASI (induk baru) ─────────────────────────
        c(-1130, "Perjalanan & Akomodasi", "keluar", "flight", "#0284C7"),
        c(-1131, "Tiket Pesawat", "keluar", "flight", "#2563EB", -1130),
        c(-1132, "Tiket Kereta & Bus", "keluar", "train", "#0E7C86", -1130),
        c(-1133, "Hotel & Penginapan", "keluar", "hotel", "#92400E", -1130),
        c(-1134, "Visa & Dokumen Perjalanan", "keluar", "description", "#78716C", -1130),
        c(-1135, "Wisata & Tur", "keluar", "park", "#1E9E6A", -1130),
        c(-1136, "Transportasi Lokal", "keluar", "local-taxi", "#0284C7", -1130),

        // ── PEKERJAAN & USAHA (pengeluaran usaha, induk baru) ───────────
        c(-1140, "Pekerjaan & Operasional Usaha", "keluar", "briefcase", "#0E7C86"),
        c(-1141, "Bahan Baku", "keluar", "shopping-basket", "#92400E", -1140),
        c(-1142, "Stok & Barang Dagangan", "keluar", "store", "#1E9E6A", -1140),
        c(-1143, "Peralatan Kerja", "keluar", "computer", "#2563EB", -1140),
        c(-1144, "Iklan & Pemasaran", "keluar", "trending-up", "#DB2777", -1140),
        c(-1145, "Pengiriman & Logistik", "keluar", "local-taxi", "#0E7C86", -1140),
        c(-1146, "Biaya Operasional Usaha", "keluar", "briefcase", "#78716C", -1140),

        // ── PAJAK & ASURANSI (induk baru) ───────────────────────────────
        c(-1150, "Pajak & Asuransi", "keluar", "receipt", "#78716C"),
        c(-1151, "Pajak Penghasilan", "keluar", "description", "#92400E", -1150),
        c(-1152, "Pajak Kendaraan", "keluar", "description", "#0E7490", -1150),
        c(-1153, "Asuransi Jiwa", "keluar", "receipt", "#365314", -1150),
        c(-1154, "Asuransi Properti", "keluar", "home", "#B07D2B", -1150),

        // ── HEWAN PELIHARAAN (induk baru) ───────────────────────────────
        c(-1160, "Hewan Peliharaan", "keluar", "pets", "#92400E"),
        c(-1161, "Makanan Hewan", "keluar", "pets", "#C77F1A", -1160),
        c(-1162, "Dokter & Klinik Hewan", "keluar", "medical-services", "#DC2626", -1160),
        c(-1163, "Vaksin & Obat Hewan", "keluar", "local-pharmacy", "#1E9E6A", -1160),
        c(-1164, "Grooming & Perawatan Hewan", "keluar", "spa", "#0E7C86", -1160),
        c(-1165, "Perlengkapan Hewan", "keluar", "shopping-bag", "#92400E", -1160),

        // ── BIAYA KEUANGAN (arus kas non-konsumsi; tetap dibedakan namanya) ─
        c(-1170, "Biaya & Kewajiban Keuangan", "keluar", "account-balance", "#44403C"),
        c(-1171, "Biaya Admin Bank", "keluar", "account-balance", "#78716C", -1170),
        c(-1172, "Biaya Transfer", "keluar", "credit-card", "#0E7C86", -1170),
        c(-1173, "Bunga Pinjaman", "keluar", "credit-card", "#B91C1C", -1170),
        c(-1174, "Pembayaran Pokok Utang", "keluar", "account-balance", "#92400E", -1170),
        c(-1175, "Setoran Tabungan", "keluar", "savings", "#0E7C86", -1170),

        // ── PENDAPATAN: Gaji, Usaha, Bonus, Investasi (induk lama) ───────
        c(-1200, "Gaji Pokok", "masuk", "briefcase", "#0B5D43", 11),
        c(-1201, "Tunjangan", "masuk", "briefcase", "#1E9E6A", 11),
        c(-1202, "Lembur", "masuk", "briefcase", "#0E7C86", 11),
        c(-1203, "THR", "masuk", "gift", "#C77F1A", 11),
        c(-1210, "Penjualan Produk", "masuk", "store", "#1E9E6A", 12),
        c(-1211, "Pendapatan Jasa", "masuk", "briefcase", "#0E7C86", 12),
        c(-1212, "Komisi Usaha", "masuk", "trending-up", "#2563EB", 12),
        c(-1213, "Proyek & Freelance", "masuk", "computer", "#0E7C86", 12),
        c(-1220, "Bonus Kinerja", "masuk", "gift", "#C77F1A", 13),
        c(-1221, "Hadiah", "masuk", "gift", "#DB2777", 13),
        c(-1222, "Cashback & Reward", "masuk", "credit-card", "#0E7C86", 13),
        c(-1223, "Referral", "masuk", "trending-up", "#1E9E6A", 13),
        c(-1230, "Bunga Deposito", "masuk", "savings", "#0E7C86", 14),
        c(-1231, "Dividen", "masuk", "trending-up", "#1E9E6A", 14),
        c(-1232, "Kupon Obligasi", "masuk", "account-balance", "#2563EB", 14),
        c(-1233, "Keuntungan Investasi", "masuk", "trending-up", "#0E7C86", 14),

        // ── PENDAPATAN TAMBAHAN (kelompok induk baru) ───────────────────
        c(-1240, "Pendapatan Sampingan", "masuk", "briefcase", "#0B5D43"),
        c(-1241, "Freelance & Gig", "masuk", "computer", "#0E7C86", -1240),
        c(-1242, "Komisi & Afiliasi", "masuk", "trending-up", "#2563EB", -1240),
        c(-1243, "Royalti", "masuk", "description", "#92400E", -1240),

        c(-1250, "Sewa & Royalti", "masuk", "home", "#0E7C86"),
        c(-1251, "Sewa Properti", "masuk", "home", "#B07D2B", -1250),
        c(-1252, "Sewa Kendaraan & Barang", "masuk", "directions-car", "#2563EB", -1250),

        c(-1260, "Penjualan & Pengembalian", "masuk", "shopping-bag", "#1E9E6A"),
        c(-1261, "Penjualan Barang Bekas", "masuk", "shopping-bag", "#0E7C86", -1260),
        c(-1262, "Penjualan Aset", "masuk", "account-balance", "#92400E", -1260),
        c(-1263, "Refund & Pengembalian Dana", "masuk", "receipt", "#1E9E6A", -1260),
        c(-1264, "Reimburse", "masuk", "receipt", "#0E7C86", -1260),

        c(-1270, "Penerimaan Piutang", "masuk", "account-balance", "#0E7C86"),
        c(-1271, "Pelunasan Piutang", "masuk", "account-balance", "#0E7C86", -1270)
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
