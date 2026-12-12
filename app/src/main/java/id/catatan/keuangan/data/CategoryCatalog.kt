package id.catatan.keuangan.data

/**
 * Katalog ikon + warna untuk kategori — data murni, tanpa Compose.
 *
 * Kunci ikon adalah nama ikon Lucide dari SCHEMA.md / aplikasi web, supaya
 * kategori buatan sendiri di APK memakai kunci yang sama dengan web dan
 * tetap cocok saat cadangan v3 dipulihkan di kedua aplikasi.
 * Padanan gambarnya (Material Icons) ada di ui/Theme.kt: categoryIcon().
 * Setiap kunci HARUS punya padanan di sana — bila tidak ada, tampil ikon
 * struk generik, jadi jangan menambah kunci di sini tanpa menambah
 * padanannya di categoryIcon().
 */
data class CategoryIconOption(val key: String, val label: String)

data class CategoryColorOption(val hex: String, val label: String)

object CategoryCatalog {

    /** Id bawaan 1–28 (Seed.kt) tidak boleh dipakai ulang / diubah. Code 6: 23–28 bawaan baru (Motor + anak + Perawatan Diri). */
    const val BUILTIN_MAX_ID: Long = 28L

    /** Nama kategori maksimal 30 huruf — sama dengan aplikasi web. */
    const val MAX_NAME_LENGTH: Int = 30

    /**
     * Pilihan ikon di form "Tambah Kategori". Label bahasa sehari-hari.
     * Semua kunci di bawah ini terverifikasi ada di
     * material-icons-extended 1.7.0 (2.132 ikon filled) dan punya padanan
     * di categoryIcon() — dicek dari classes.jar, bukan dari ingatan.
     */
    val iconOptions: List<CategoryIconOption> = listOf(
        // Makan & minum
        CategoryIconOption("utensils", "Makan & Minum"),
        CategoryIconOption("fastfood", "Makanan Cepat Saji"),
        CategoryIconOption("local-cafe", "Kopi & Kafe"),
        CategoryIconOption("cookie", "Jajan & Camilan"),
        CategoryIconOption("glass-water", "Air Minum"),
        // Kendaraan & perjalanan
        CategoryIconOption("bike", "Motor"),
        CategoryIconOption("directions-car", "Mobil"),
        CategoryIconOption("local-gas-station", "Pom Bensin"),
        CategoryIconOption("directions-bus", "Bus"),
        CategoryIconOption("train", "Kereta"),
        CategoryIconOption("local-taxi", "Taksi"),
        CategoryIconOption("local-parking", "Parkir"),
        CategoryIconOption("flight", "Liburan"),
        CategoryIconOption("hotel", "Penginapan"),
        // Rumah & tagihan
        CategoryIconOption("home", "Rumah Tangga"),
        CategoryIconOption("cleaning-services", "Kebersihan"),
        CategoryIconOption("local-laundry-service", "Laundry"),
        CategoryIconOption("cylinder", "Gas / LPG"),
        CategoryIconOption("bolt", "Listrik"),
        CategoryIconOption("water-drop", "Air / PDAM"),
        CategoryIconOption("receipt", "Tagihan"),
        CategoryIconOption("credit-card", "Kartu Kredit"),
        // Belanja
        CategoryIconOption("shopping-basket", "Belanja"),
        CategoryIconOption("local-grocery-store", "Belanja Harian"),
        CategoryIconOption("shopping-bag", "Tas & Belanja"),
        CategoryIconOption("shirt", "Pakaian"),
        // Kesehatan
        CategoryIconOption("heart-pulse", "Kesehatan"),
        CategoryIconOption("medical-services", "Layanan Kesehatan"),
        CategoryIconOption("local-pharmacy", "Obat & Apotek"),
        // Pendidikan, hiburan, lain-lain
        CategoryIconOption("graduation-cap", "Pendidikan"),
        CategoryIconOption("book", "Buku"),
        CategoryIconOption("clapperboard", "Hiburan"),
        CategoryIconOption("sports-esports", "Game"),
        CategoryIconOption("music-note", "Musik"),
        CategoryIconOption("fitness-center", "Olahraga"),
        CategoryIconOption("spa", "Perawatan Diri"),
        CategoryIconOption("content-cut", "Salon"),
        CategoryIconOption("pets", "Hewan Peliharaan"),
        CategoryIconOption("child-care", "Anak"),
        CategoryIconOption("celebration", "Pesta & Acara"),
        CategoryIconOption("park", "Rekreasi"),
        CategoryIconOption("computer", "Komputer"),
        CategoryIconOption("headphones", "Audio"),
        CategoryIconOption("camera", "Kamera"),
        CategoryIconOption("phone-android", "HP & Gadget"),
        CategoryIconOption("wifi", "Pulsa & Internet"),
        CategoryIconOption("cigarette", "Rokok"),
        CategoryIconOption("heart-handshake", "Sosial & Ibadah"),
        CategoryIconOption("wrench", "Servis & Perbaikan"),
        CategoryIconOption("oil-barrel", "Oli"),
        CategoryIconOption("description", "Dokumen & STNK"),
        // Uang masuk
        CategoryIconOption("briefcase", "Gaji & Kerja"),
        CategoryIconOption("store", "Usaha & Toko"),
        CategoryIconOption("gift", "Hadiah & Bonus"),
        CategoryIconOption("trending-up", "Investasi"),
        CategoryIconOption("savings", "Tabungan"),
        CategoryIconOption("account-balance", "Bank"),
        CategoryIconOption("attach-money", "Uang"),
        // Penutup
        CategoryIconOption("layout-grid", "Lainnya"),
        CategoryIconOption("circle-plus", "Lainnya (+)")
    )

    val iconKeys: Set<String> = iconOptions.map { it.key }.toSet()

    /**
     * Pilihan warna kategori. Tanpa ungu — sesuai DESIGN.md (aplikasi ini
     * tidak memakai ungu-biru). Code 6: warna ungu bawaan lama (Tagihan
     * #7C5CBF) diganti #0F766E lewat migrasi 1→2 + backfill, jadi tidak ada
     * lagi ungu di seed maupun di pilihan.
     */
    val colorOptions: List<CategoryColorOption> = listOf(
        CategoryColorOption("#E8720C", "Oranye"),
        CategoryColorOption("#DC2626", "Merah"),
        CategoryColorOption("#B91C1C", "Merah Bata"),
        CategoryColorOption("#CA8A04", "Kuning"),
        CategoryColorOption("#C77F1A", "Kuning Emas"),
        CategoryColorOption("#92400E", "Cokelat"),
        CategoryColorOption("#1E9E6A", "Hijau"),
        CategoryColorOption("#0B5D43", "Hijau Tua"),
        CategoryColorOption("#365314", "Hijau Zaitun"),
        CategoryColorOption("#0E7C86", "Teal"),
        CategoryColorOption("#0F766E", "Teal Tua"),
        CategoryColorOption("#0284C7", "Biru"),
        CategoryColorOption("#2563EB", "Biru Tua"),
        CategoryColorOption("#DB2777", "Merah Muda Tua"),
        CategoryColorOption("#44403C", "Abu Gelap"),
        CategoryColorOption("#78716C", "Abu Hangat")
    )

    val colorHexes: Set<String> = colorOptions.map { it.hex }.toSet()

    /** Warna + ikon default untuk kategori baru bila pengguna tidak memilih. */
    const val DEFAULT_ICON: String = "layout-grid"
    const val DEFAULT_COLOR: String = "#78716C"
}
