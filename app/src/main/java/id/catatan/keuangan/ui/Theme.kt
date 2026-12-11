package id.catatan.keuangan.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Celebration
import androidx.compose.material.icons.filled.Checkroom
import androidx.compose.material.icons.filled.ChildCare
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Computer
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.Cookie
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.DirectionsBike
import androidx.compose.material.icons.filled.DirectionsBus
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Fastfood
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Flight
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Hotel
import androidx.compose.material.icons.filled.LocalCafe
import androidx.compose.material.icons.filled.LocalDrink
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.LocalGroceryStore
import androidx.compose.material.icons.filled.LocalLaundryService
import androidx.compose.material.icons.filled.LocalParking
import androidx.compose.material.icons.filled.LocalPharmacy
import androidx.compose.material.icons.filled.LocalTaxi
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.MonitorHeart
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.OilBarrel
import androidx.compose.material.icons.filled.Park
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.PropaneTank
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.ShoppingBasket
import androidx.compose.material.icons.filled.SmokingRooms
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Store
import androidx.compose.material.icons.filled.Train
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.catatan.keuangan.R

// Token desain arah C "Kontemporer" (code 8, 2026-12-07, keputusan pengguna):
// Minimalism & Swiss Style light — navy, slate, biru aksen, latar abu terang.
// Menggantikan palet lama "Buku kas" (Latar #FAF7F2, Navy #14532D).
// Sumber: research_notes/arahan-desain-modern-20261207 (MASTER.md Kontemporer).
// Semua pasangan teks/latar di bawah lolos 4,5:1 (WCAG 2.2, diuji di
// ThemeTokensTest) — kecuali Merah di atas MerahMuda (3,95:1), yang
// ditangani token MerahTeks di bawah.
// Aturan sentuh: NATIVE 48dp — pengecualian 36px DESIGN.md adalah untuk
// aplikasi WEB dan TIDAK berlaku di APK (preceden code 7).
val Latar = Color(0xFFF8FAFC)
val Navy = Color(0xFF0F172A)
val Slate = Color(0xFF334155)
val BiruAksen = Color(0xFF0369A1)
val BiruMuda = Color(0xFFE0F2FE)
val AbuMuda = Color(0xFFE8ECF1)
val Garis = Color(0xFFE2E8F0)
/** Destruktif / Keluar — #DC2626 (4,83:1 di putih). */
val Merah = Color(0xFFDC2626)
val MerahMuda = Color(0xFFFEE2E2)
/**
 * Teks merah kecil di atas kartu MerahMuda — #B91C1C (5,30:1).
 * Merah #DC2626 di sana hanya 3,95:1 (GAGAL 4,5:1), jadi dua titik
 * (peringatan Beranda, izin kamera Foto Struk) memakai token ini.
 * Preseden yang sama dipakai aplikasi web arah C (--out-ink).
 */
val MerahTeks = Color(0xFFB91C1C)
/** Teks utama di latar terang — #020617 (19,28:1 di Latar). */
val Tinta = Color(0xFF020617)
/** Teks sekunder — #475569 (7,24:1 di Latar). */
val AbuTeks = Color(0xFF475569)
val KuningCuti = Color(0xFFCA8A04)
/** Status "Hampir habis" — 5,02:1 di putih. */
val AmberGelap = Color(0xFFB45309)
/** Placeholder/disabled/dekorasi saja — BUKAN teks. */
val AbuNonTeks = Color(0xFFA8A29E)
/** Teks tersier / label chip (= warna kategori Rokok). */
val AbuGelap = Color(0xFF44403C)
/** Teks nama libur/cuti — KuningCuti sebagai teks hanya 2,94:1 (P0-8); KuningTeks ≈5,9:1. */
val KuningTeks = Color(0xFF854D0E)

/** Radius tombol 8dp + radius dialog 16dp (DESIGN-REVISION.md §1.6). */
val ButtonShape = androidx.compose.foundation.shape.RoundedCornerShape(8.dp)
val DialogShape = androidx.compose.foundation.shape.RoundedCornerShape(16.dp)

// PENTING 2026-12-06: SEMUA token turunan M3 WAJIB di-override eksplisit.
// Default lightColorScheme() mengandung ungu: secondaryContainer #E8DEF8,
// surfaceContainerLow #F7F2FA, surfaceContainerHigh #ECE6F0, inverseSurface
// #322F35 — itulah yang membuat drawer aktif, semua dialog, dan DatePicker
// tampil keunguan ("jelek") dibanding aplikasi web. Jangan pernah mengandalkan
// default M3 untuk satu pun warna permukaan/wadah.
internal val LightColors = lightColorScheme(
    primary = Navy,
    onPrimary = Color.White,
    primaryContainer = BiruMuda,
    onPrimaryContainer = Navy,
    secondary = Slate,
    onSecondary = Color.White,
    secondaryContainer = BiruMuda,
    onSecondaryContainer = Navy,
    tertiary = Navy,
    onTertiary = Color.White,
    tertiaryContainer = BiruMuda,
    onTertiaryContainer = Navy,
    background = Latar,
    onBackground = Tinta,
    surface = Color.White,
    onSurface = Tinta,
    surfaceVariant = AbuMuda,
    onSurfaceVariant = AbuTeks,
    surfaceTint = Navy,
    inverseSurface = Tinta,
    inverseOnSurface = Latar,
    inversePrimary = BiruMuda,
    error = Merah,
    onError = Color.White,
    errorContainer = MerahMuda,
    onErrorContainer = MerahTeks,
    outline = Garis,
    outlineVariant = AbuMuda,
    scrim = Color.Black,
    surfaceBright = Color.White,
    surfaceDim = AbuMuda,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color.White,
    surfaceContainer = AbuMuda,
    surfaceContainerHigh = Color.White,
    surfaceContainerHighest = AbuMuda
)

/**
 * Huruf brand arah C "Kontemporer" (code 8): Outfit untuk judul + angka
 * uang, Work Sans untuk isi. Keduanya berkas TTF STATIS (Regular 400 +
 * Bold 700), OFL, self-hosted — menggantikan Plus Jakarta Sans.
 */
val Outfit = FontFamily(
    Font(R.font.outfit, FontWeight.Normal),
    Font(R.font.outfit, FontWeight.Bold)
)
val WorkSans = FontFamily(
    Font(R.font.work_sans, FontWeight.Normal),
    Font(R.font.work_sans, FontWeight.Bold)
)

/**
 * Bila false, huruf brand gagal dimuat (resource hilang/rusak) — pakai huruf
 * sistem. Diatur SEKALI di MainActivity.onCreate (probe getFont dalam
 * try/catch) sebelum setContent. Default true supaya perilaku normal tidak
 * berubah. 2026-12-06: huruf brand gagal dimuat di POCO pengguna dan
 * menutup aplikasi di frame pertama; pengaman ini menjamin hal itu tidak
 * bisa terulang — aplikasi tetap terbuka dengan huruf sistem.
 */
@Volatile var useBrandFont: Boolean = true

/** Pilih huruf judul: brand bila tersedia, huruf sistem bila tidak. Murni, bisa diuji unit. */
fun chooseFontFamily(brandAvailable: Boolean): FontFamily =
    if (brandAvailable) Outfit else FontFamily.Default

/** Pilih huruf isi: brand bila tersedia, huruf sistem bila tidak. Murni, bisa diuji unit. */
fun chooseBodyFontFamily(brandAvailable: Boolean): FontFamily =
    if (brandAvailable) WorkSans else FontFamily.Default

/** Huruf judul + angka uang. */
fun appFontFamily(): FontFamily = chooseFontFamily(useBrandFont)

/** Huruf isi/body. */
fun appBodyFontFamily(): FontFamily = chooseBodyFontFamily(useBrandFont)

fun appTypography(): Typography {
    val ff = appFontFamily()
    val bf = appBodyFontFamily()
    return Typography(
        displayLarge = TextStyle(fontFamily = ff, fontWeight = FontWeight.Bold, fontSize = 34.sp, lineHeight = 40.sp),
        headlineMedium = TextStyle(fontFamily = ff, fontWeight = FontWeight.Bold, fontSize = 24.sp, lineHeight = 30.sp),
        headlineSmall = TextStyle(fontFamily = ff, fontWeight = FontWeight.Bold, fontSize = 20.sp, lineHeight = 26.sp),
        titleLarge = TextStyle(fontFamily = ff, fontWeight = FontWeight.Bold, fontSize = 18.sp, lineHeight = 24.sp),
        titleMedium = TextStyle(fontFamily = ff, fontWeight = FontWeight.Bold, fontSize = 16.sp, lineHeight = 22.sp),
        // Arah C: isi/body memakai Work Sans (bukan huruf sistem).
        bodyLarge = TextStyle(fontFamily = bf, fontSize = 16.sp, lineHeight = 24.sp),
        bodyMedium = TextStyle(fontFamily = bf, fontSize = 14.sp, lineHeight = 20.sp),
        // Code 6: bodySmall/labelSmall M3 di-override (sebelumnya komponen M3
        // internal — supporting text, DatePicker — memakai default sistem).
        // Aturan keras: tidak ada teks informasi <12sp kecuali calendarNet (9sp)
        // dan label grafik (11sp, nilainya selalu terulang di legenda).
        bodySmall = TextStyle(fontFamily = bf, fontSize = 12.sp, lineHeight = 16.sp),
        labelSmall = TextStyle(fontFamily = ff, fontWeight = FontWeight.Bold, fontSize = 11.sp, lineHeight = 14.sp),
        labelLarge = TextStyle(fontFamily = ff, fontWeight = FontWeight.Bold, fontSize = 14.sp, lineHeight = 20.sp)
    )
}

@Composable
fun CatatanKeuanganTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = LightColors, typography = appTypography(), content = content)
}

/**
 * Ukuran huruf adaptif untuk angka uang besar (Beranda Sisa, saldo dompet,
 * total donut): 34sp muat sampai "Rp 999.999.999"; lebih panjang turun ke
 * 28sp lalu 24sp — angka tidak boleh terpotong tanpa jejak (P1-10).
 * Fungsi murni, bisa diuji unit.
 */
fun adaptiveMoneyFontSize(text: String): Int = when {
    text.length <= 14 -> 34
    text.length <= 17 -> 28
    else -> 24
}

fun parseColor(hex: String): Color {
    return try {
        val clean = hex.removePrefix("#")
        val v = clean.toLong(16)
        if (clean.length == 6) Color(0xFF000000 or v) else Color(v)
    } catch (e: Exception) {
        // P2-5: fallback diam-diam = warna salah = data salah. Catat ke log.
        android.util.Log.w("CatatanKeuangan", "Warna rusak \"$hex\", dipakai Navy sebagai pengganti.")
        Navy
    }
}

/** Kontras WCAG 2.2 (luminansi relatif) — dipakai initialTextColor, murni. */
fun contrastRatio(hexA: String, hexB: String): Double {
    fun lum(hex: String): Double {
        val c = hex.removePrefix("#")
        if (c.length != 6) return 0.0
        val (r, g, b) = Triple(
            c.substring(0, 2).toIntOrNull(16) ?: 0,
            c.substring(2, 4).toIntOrNull(16) ?: 0,
            c.substring(4, 6).toIntOrNull(16) ?: 0
        )
        fun lin(v: Int): Double {
            val s = v / 255.0
            return if (s <= 0.03928) s / 12.92 else Math.pow((s + 0.055) / 1.055, 2.4)
        }
        return 0.2126 * lin(r) + 0.7152 * lin(g) + 0.0722 * lin(b)
    }
    val (l1, l2) = listOf(lum(hexA), lum(hexB)).sortedDescending()
    return (l1 + 0.05) / (l2 + 0.05)
}

/**
 * Warna huruf chip inisial brand (P0-7): putih HANYA bila kontras ≥4,5:1
 * di atas warna brand; bila tidak, pakai Tinta. Bukti: putih di Jago
 * #FFD100 = 1,46:1; PLN #FACC15 = 1,53:1; GoPay #00AED6 = 2,62:1 — semua
 * gagal dibaca. Fungsi murni, diuji per brand di ThemeTokensTest.
 */
fun initialTextColor(bgHex: String): Color {
    val white = "#FFFFFF"
    return if (contrastRatio(white, bgHex) >= 4.5) Color.White else Tinta
}

/**
 * Padanan Material Icons terdekat dari nama ikon Lucide di SCHEMA.md.
 * Bukan emoji, bukan logo tiruan. Setiap kunci di CategoryCatalog harus
 * punya padanan di sini — bila tidak ada, dipakai ikon struk generik.
 *
 * Perbaikan 2026-12-06 (Opsi A): tiga pemetaan lama salah dan diperbaiki:
 * - "cigarette" (Rokok) dulu memakai LocalGasStation yang sama dengan Gas/LPG;
 *   kini SmokingRooms (ikon rokok yang benar, seperti di aplikasi web).
 * - "cylinder" (Gas / LPG) dulu memakai LocalGasStation (pom bensin);
 *   kini PropaneTank (tabung gas — bendanya sendiri).
 * - "layout-grid" (Lainnya) dulu memakai AccountBalance (ikon bank);
 *   kini GridView (kisi — bendanya sendiri).
 * - "heart-pulse" (Kesehatan) dulu Favorite (hati polos);
 *   kini MonitorHeart (hati + garis denyut).
 */
fun categoryIcon(lucideName: String): ImageVector = when (lucideName) {
    // Bawaan 22 kategori (Seed.kt)
    "utensils" -> Icons.Filled.Restaurant
    "bike" -> Icons.Filled.DirectionsBike
    "shopping-basket" -> Icons.Filled.ShoppingBasket
    "heart-pulse" -> Icons.Filled.MonitorHeart
    "receipt" -> Icons.Filled.Receipt
    "home" -> Icons.Filled.Home
    "graduation-cap" -> Icons.Filled.School
    "clapperboard" -> Icons.Filled.Movie
    "shirt" -> Icons.Filled.Checkroom
    "layout-grid" -> Icons.Filled.GridView
    "briefcase" -> Icons.Filled.Work
    "store" -> Icons.Filled.Store
    "gift" -> Icons.Filled.CardGiftcard
    "trending-up" -> Icons.Filled.TrendingUp
    "circle-plus" -> Icons.Filled.AddCircle
    "cylinder" -> Icons.Filled.PropaneTank
    "glass-water" -> Icons.Filled.LocalDrink
    "cookie" -> Icons.Filled.Cookie
    "cigarette" -> Icons.Filled.SmokingRooms
    "wifi" -> Icons.Filled.Wifi
    "heart-handshake" -> Icons.Filled.Handshake
    "wrench" -> Icons.Filled.Build
    "oil-barrel" -> Icons.Filled.OilBarrel
    "description" -> Icons.Filled.Description
    // Pilihan tambahan di pemilih ikon (CategoryCatalog)
    "fastfood" -> Icons.Filled.Fastfood
    "local-cafe" -> Icons.Filled.LocalCafe
    "directions-car" -> Icons.Filled.DirectionsCar
    "local-gas-station" -> Icons.Filled.LocalGasStation
    "directions-bus" -> Icons.Filled.DirectionsBus
    "train" -> Icons.Filled.Train
    "local-taxi" -> Icons.Filled.LocalTaxi
    "local-parking" -> Icons.Filled.LocalParking
    "flight" -> Icons.Filled.Flight
    "hotel" -> Icons.Filled.Hotel
    "cleaning-services" -> Icons.Filled.CleaningServices
    "local-laundry-service" -> Icons.Filled.LocalLaundryService
    "bolt" -> Icons.Filled.Bolt
    "water-drop" -> Icons.Filled.WaterDrop
    "credit-card" -> Icons.Filled.CreditCard
    "local-grocery-store" -> Icons.Filled.LocalGroceryStore
    "shopping-bag" -> Icons.Filled.ShoppingBag
    "medical-services" -> Icons.Filled.MedicalServices
    "local-pharmacy" -> Icons.Filled.LocalPharmacy
    "book" -> Icons.Filled.Book
    "sports-esports" -> Icons.Filled.SportsEsports
    "music-note" -> Icons.Filled.MusicNote
    "fitness-center" -> Icons.Filled.FitnessCenter
    "spa" -> Icons.Filled.Spa
    "content-cut" -> Icons.Filled.ContentCut
    "pets" -> Icons.Filled.Pets
    "child-care" -> Icons.Filled.ChildCare
    "celebration" -> Icons.Filled.Celebration
    "park" -> Icons.Filled.Park
    "computer" -> Icons.Filled.Computer
    "headphones" -> Icons.Filled.Headphones
    "camera" -> Icons.Filled.CameraAlt
    "phone-android" -> Icons.Filled.PhoneAndroid
    "savings" -> Icons.Filled.Savings
    "account-balance" -> Icons.Filled.AccountBalance
    "attach-money" -> Icons.Filled.AttachMoney
    else -> Icons.Filled.Receipt
}

/** Chip bulat berisi ikon kategori dengan warna kategori. */
@Composable
fun CategoryIconChip(iconName: String, colorHex: String, sizeDp: Int = 40) {
    Box(
        modifier = Modifier
            .size(sizeDp.dp)
            .clip(CircleShape)
            .background(parseColor(colorHex).copy(alpha = 0.15f)),
        contentAlignment = Alignment.Center
    ) {
        androidx.compose.material3.Icon(
            imageVector = categoryIcon(iconName),
            contentDescription = null,
            tint = parseColor(colorHex),
            modifier = Modifier.size((sizeDp * 0.55).dp)
        )
    }
}

/**
 * Logo resmi brand — dipakai bila file logonya tersedia, kalau tidak ada
 * kembali ke chip inisial warna brand di bawah.
 *
 * ATURAN (keputusan pengguna 2026-12-06): bila ada logo resmi, pakai logo
 * resminya saja — jangan chip inisial, jangan gambar ulang/tiruan.
 *
 * Cara pakai: taruh file logo RESMI (dari sumber resmi brand, tanpa diubah
 * warnanya/bentuknya, latar transparan) di res/drawable/ dengan nama
 * `logo_<kunci>` — mis. `logo_bca.png`, `logo_gopay.png`,
 * `logo_bpjs_kesehatan.png`, `logo_pln.png`. Aplikasi otomatis memakai
 * file itu; selama file belum ada, chip inisial tetap jadi fallback.
 * Kunci yang dipakai: bankKey dompet (bca, bri, mandiri, gopay, dana, ovo,
 * ...) atau presetKey tagihan (pln, pdam, indihome, netflix, ...).
 * Lihat LOGO-RESMI.md di root proyek untuk daftar lengkap logo yang masih
 * menunggu file resminya.
 *
 * Logo ditampilkan apa adanya (tanpa tint, tanpa ubah warna/bentuk) di atas
 * lingkaran putih dengan ruang kosong di sekelilingnya — hanya penempatan,
 * bukan perubahan isi logonya.
 */
/**
 * Daftar eksplisit aset logo resmi yang tersedia di APK. Tidak memakai
 * getIdentifier(packageName) agar resource tetap ditemukan di test context
 * Robolectric yang kadang memakai suffix .test.
 */
private val officialBrandLogoResources = mapOf(
    "bca" to R.drawable.logo_bca,
    "gopay" to R.drawable.logo_gopay,
    "shopeepay" to R.drawable.logo_shopeepay,
    "jago" to R.drawable.logo_jago,
    "spotify" to R.drawable.logo_spotify,
    "netflix" to R.drawable.logo_netflix,
    "youtube_premium" to R.drawable.logo_youtube_premium,
    "google_one" to R.drawable.logo_google_one
)

@Composable
fun rememberBrandLogoResId(key: String): Int {
    val normalized = key.lowercase().replace('-', '_').replace(' ', '_')
    return remember(normalized) { officialBrandLogoResources[normalized] ?: 0 }
}

/**
 * Logo resmi jika aset first-party tersedia. Jika belum ada, tampilkan ikon
 * institusi generik netral dan nama provider — bukan logo rekaan, inisial
 * berwarna, atau paket logo pihak ketiga.
 */
@Composable
fun BrandLogoOrChip(name: String, key: String, colorHex: String, sizeDp: Int = 40) {
    val resId = rememberBrandLogoResId(key)
    if (resId != 0) {
        Box(
            modifier = Modifier
                .size(sizeDp.dp)
                .clip(CircleShape)
                .background(Color.White),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(resId),
                contentDescription = name,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .size((sizeDp * 0.72).dp)
                    .padding(2.dp)
            )
        }
    } else {
        BrandInitialChip(name, colorHex, sizeDp)
    }
}

/** Placeholder netral jika provider belum memiliki aset logo resmi. */
@Composable
@Suppress("UNUSED_PARAMETER")
fun BrandInitialChip(name: String, colorHex: String, sizeDp: Int = 40) {
    Box(
        modifier = Modifier
            .size(sizeDp.dp)
            .clip(CircleShape)
            .background(AbuMuda),
        contentAlignment = Alignment.Center
    ) {
        androidx.compose.material3.Icon(
            imageVector = Icons.Filled.AccountBalance,
            contentDescription = name,
            tint = AbuTeks,
            modifier = Modifier.size((sizeDp * 0.52).dp)
        )
    }
}

/** Warna brand bank/e-wallet untuk chip inisial. */
fun brandColor(bankKey: String): String = when (bankKey) {
    "bca" -> "#0060AF"
    "bri" -> "#00529C"
    "mandiri" -> "#003D79"
    "bni" -> "#F15A23"
    "btn" -> "#005BAA"
    "cimb" -> "#ED1C24"
    "danamon" -> "#009444"
    "permata" -> "#00A651"
    "bsi" -> "#00A39D"
    "jago" -> "#FFD100"
    "seabank" -> "#FF6B00"
    "gopay" -> "#00AED6"
    "dana" -> "#108EE9"
    // OVO: warna brand aslinya #4C3494 itu UNGU — aplikasi ini tidak memakai
    // ungu (keputusan audit §4 no. 2, opsi b): chip Tinta sementara sampai
    // file logo resmi OVO tersedia. Jangan kembalikan ungu diam-diam.
    "ovo" -> "#1C1917"
    "shopeepay" -> "#EE4D2D"
    "linkaja" -> "#E31E24"
    "tunai" -> "#365314"
    else -> "#78716C"
}
