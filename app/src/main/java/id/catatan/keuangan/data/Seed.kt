package id.catatan.keuangan.data

/** Seed 29 kategori — id 1–22 dipertahankan agar cadangan v3 cocok; id 23–28 bawaan baru code 6 (Opsi B). */
object SeedCategories {
    val all: List<Category> = listOf(
        Category(1, "Makan & Minum", "keluar", "utensils", "#E8720C"),
        Category(2, "Bensin", "keluar", "bike", "#2563EB", parentId = 23L),
        Category(3, "Belanja", "keluar", "shopping-basket", "#1E9E6A"),
        Category(4, "Kesehatan", "keluar", "heart-pulse", "#E5487C"),
        Category(5, "Tagihan", "keluar", "receipt", "#0F766E"),
        Category(6, "Rumah Tangga", "keluar", "home", "#B07D2B"),
        Category(7, "Pendidikan", "keluar", "graduation-cap", "#0E7C86"),
        Category(8, "Hiburan", "keluar", "clapperboard", "#D64545"),
        Category(9, "Pakaian", "keluar", "shirt", "#5B8DEF"),
        Category(10, "Lainnya", "keluar", "layout-grid", "#5C6B63"),
        Category(11, "Gaji", "masuk", "briefcase", "#0B5D43"),
        Category(12, "Usaha", "masuk", "store", "#1E9E6A"),
        Category(13, "Bonus", "masuk", "gift", "#C77F1A"),
        Category(14, "Investasi", "masuk", "trending-up", "#0E7C86"),
        Category(15, "Lainnya", "masuk", "circle-plus", "#5C6B63"),
        Category(16, "Gas / LPG", "keluar", "cylinder", "#B45309"),
        Category(17, "Air Minum / Galon", "keluar", "glass-water", "#0284C7"),
        Category(18, "Jajan", "keluar", "cookie", "#92400E"),
        Category(19, "Rokok", "keluar", "cigarette", "#44403C"),
        Category(20, "Pulsa & Internet", "keluar", "wifi", "#0E7490"),
        Category(21, "Sosial & Ibadah", "keluar", "heart-handshake", "#365314"),
        Category(22, "Servis & Pajak Motor", "keluar", "wrench", "#6B5B45"),
        // Bawaan baru code 6 (Opsi B, disetujui 2026-12-06): induk Motor + anak-anaknya.
        // Id 2 "Bensin" dijadikan anak Motor (transaksinya TIDAK dipindah).
        // Id 22 "Servis & Pajak Motor" TETAP apa adanya (transaksinya tidak dipindah).
        Category(23, "Motor", "keluar", "bike", "#1D4ED8"),
        Category(24, "Oli", "keluar", "oil-barrel", "#92400E", parentId = 23L),
        Category(25, "Servis", "keluar", "wrench", "#6B5B45", parentId = 23L),
        Category(26, "Pajak & STNK", "keluar", "description", "#0E7490", parentId = 23L),
        Category(27, "Parkir & Tol", "keluar", "local-parking", "#365314", parentId = 23L),
        // Perawatan Diri: lotion, sampo, sabun mandi — tadinya ditebak ke Rumah Tangga/Kesehatan.
        Category(28, "Perawatan Diri", "keluar", "spa", "#DB2777")
    )
}

/** Preset tagihan (presetKey dari aplikasi web) + warna brand + label. */
object BillPresets {
    data class Preset(val key: String, val label: String, val color: String)
    val all: List<Preset> = listOf(
        Preset("pln", "PLN", "#FACC15"),
        Preset("pdam", "PDAM", "#0284C7"),
        Preset("indihome", "IndiHome", "#DC2626"),
        Preset("biznet", "Biznet", "#1D4ED8"),
        Preset("firstmedia", "First Media", "#2563EB"),
        Preset("myrepublic", "MyRepublic", "#BE185D"),
        Preset("orbit", "Orbit", "#0E7490"),
        Preset("bpjs-kesehatan", "BPJS Kesehatan", "#16A34A"),
        Preset("bpjs-ketenagakerjaan", "BPJS Ketenagakerjaan", "#15803D"),
        Preset("netflix", "Netflix", "#B91C1C"),
        Preset("spotify", "Spotify", "#16A34A"),
        Preset("youtube-premium", "YouTube Premium", "#DC2626"),
        Preset("disney-plus", "Disney+", "#1D4ED8"),
        Preset("vidio", "Vidio", "#0EA5E9"),
        Preset("prime-video", "Prime Video", "#0EA5E9"),
        Preset("apple-music", "Apple Music", "#DC2626"),
        Preset("icloud", "iCloud", "#0EA5E9"),
        Preset("google-one", "Google One", "#2563EB"),
        Preset("canva", "Canva", "#00C4CC"),
        Preset("microsoft-365", "Microsoft 365", "#EA580C"),
        Preset("cicilan", "Cicilan", "#78716C"),
        Preset("sekolah", "Sekolah", "#0E7C86"),
        Preset("pajak", "Pajak", "#92400E"),
        Preset("iuran", "Iuran", "#365314"),
        Preset("lainnya", "Lainnya", "#78716C")
    )
    fun labelFor(key: String): String = all.firstOrNull { it.key == key }?.label ?: key
    fun colorFor(key: String): String = all.firstOrNull { it.key == key }?.color ?: "#78716C"
}

/** E-wallet yang dikenal + bank umum untuk pilihan cepat. */
object WalletOptions {
    data class Option(val bankKey: String, val bankName: String, val type: String)
    val banks: List<Option> = listOf(
        Option("bca", "BCA", "Bank"),
        Option("bri", "BRI", "Bank"),
        Option("mandiri", "Mandiri", "Bank"),
        Option("bni", "BNI", "Bank"),
        Option("btn", "BTN", "Bank"),
        Option("cimb", "CIMB Niaga", "Bank"),
        Option("danamon", "Danamon", "Bank"),
        Option("permata", "Permata", "Bank"),
        Option("bsi", "BSI", "Bank"),
        Option("jago", "Jago", "Bank"),
        Option("seabank", "SeaBank", "Bank"),
        Option("bank-lain", "Bank Lainnya", "Bank")
    )
    val ewallets: List<Option> = listOf(
        Option("gopay", "GoPay", "E-Wallet"),
        Option("dana", "DANA", "E-Wallet"),
        Option("ovo", "OVO", "E-Wallet"),
        Option("shopeepay", "ShopeePay", "E-Wallet"),
        Option("linkaja", "LinkAja", "E-Wallet"),
        Option("ewallet-lain", "E-Wallet Lainnya", "E-Wallet")
    )
    val cash: List<Option> = listOf(Option("tunai", "Tunai", "Tunai"))
    val other: List<Option> = listOf(Option("lainnya", "Lainnya", "Lainnya"))

    fun all(): List<Option> = banks + ewallets + cash + other
    fun typeOf(bankKey: String): String =
        all().firstOrNull { it.bankKey == bankKey }?.type ?: "Lainnya"
    fun nameOf(bankKey: String): String =
        all().firstOrNull { it.bankKey == bankKey }?.bankName ?: bankKey
}
