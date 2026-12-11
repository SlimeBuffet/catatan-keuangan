package id.catatan.keuangan

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import id.catatan.keuangan.ui.AppViewModel
import id.catatan.keuangan.ui.CrashLog
import id.catatan.keuangan.ui.CrashLogScreen
import id.catatan.keuangan.ui.useBrandFont
import id.catatan.keuangan.ui.AbuTeks
import id.catatan.keuangan.ui.BiruMuda
import id.catatan.keuangan.ui.Navy
import id.catatan.keuangan.ui.Latar
import id.catatan.keuangan.ui.Merah
import id.catatan.keuangan.ui.Tinta
import id.catatan.keuangan.ui.appFontFamily
import id.catatan.keuangan.ui.BatasScreen
import id.catatan.keuangan.ui.BerandaScreen
import id.catatan.keuangan.ui.CatatUangScreen
import id.catatan.keuangan.ui.CategoryManageScreen
import id.catatan.keuangan.ui.CitaCitaScreen
import id.catatan.keuangan.ui.DompetScreen
import id.catatan.keuangan.ui.FotoStrukScreen
import id.catatan.keuangan.ui.InviteScreen
import id.catatan.keuangan.ui.KalenderScreen
import id.catatan.keuangan.ui.LaporanScreen
import id.catatan.keuangan.ui.LockScreen
import id.catatan.keuangan.ui.LoginScreen
import id.catatan.keuangan.ui.PengaturanScreen
import id.catatan.keuangan.ui.RiwayatScreen
import id.catatan.keuangan.ui.SetupScreen
import id.catatan.keuangan.ui.TagihanScreen
import id.catatan.keuangan.ui.UtangScreen
import id.catatan.keuangan.ui.CatatanKeuanganTheme
import kotlinx.coroutines.launch

data class MenuItem(val route: String, val label: String, val icon: ImageVector, val badge: (() -> Int)? = null)

// Opsi A (keputusan audit §4 no. 1): drawer dipersingkat ke 9 menu inti +
// bagian "Lainnya" (Foto Struk, Kelola Kategori, Pengaturan). Ikon unik
// semua — dulu Utang = Laporan (DateRange) dan Tagihan = Struk (Receipt).
// Batas Belanja punya badge jumlah batas yang terlewati bulan ini.
val MENU_ITEMS = listOf(
    MenuItem("beranda", "Beranda", Icons.Filled.Home),
    MenuItem("riwayat", "Riwayat Uang", Icons.Filled.List),
    MenuItem("kalender", "Kalender", Icons.Filled.CalendarMonth),
    MenuItem("batas", "Batas Belanja", Icons.Filled.ShoppingCart),
    MenuItem("dompet", "Dompet", Icons.Filled.AccountBalanceWallet),
    MenuItem("tagihan", "Tagihan Bulanan", Icons.Filled.Receipt),
    MenuItem("citacita", "Cita-cita", Icons.Filled.Star),
    MenuItem("utang", "Utang & Pinjaman", Icons.Filled.Handshake),
    MenuItem("laporan", "Laporan Uang", Icons.Filled.BarChart)
)

// Empat tujuan yang paling sering dipakai berada di navigasi bawah ponsel.
// Modul lain tetap tersedia melalui drawer agar tab utama tidak terlalu padat.
val BOTTOM_NAV_ITEMS = listOf(
    MenuItem("beranda", "Beranda", Icons.Filled.Home),
    MenuItem("riwayat", "Riwayat", Icons.Filled.List),
    MenuItem("batas", "Batas", Icons.Filled.ShoppingCart),
    MenuItem("laporan", "Laporan", Icons.Filled.BarChart)
)
val BOTTOM_NAV_ROUTES = BOTTOM_NAV_ITEMS.map { it.route }.toSet()

val MENU_LAINNYA = listOf(
    MenuItem("struk", "Foto Struk", Icons.Filled.CameraAlt),
    MenuItem("kategori", "Kelola Kategori", Icons.Filled.Category),
    MenuItem("pengaturan", "Pengaturan", Icons.Filled.Settings)
)

fun titleFor(route: String?): String = when (route) {
    "beranda" -> "Beranda"
    "riwayat" -> "Riwayat Uang"
    "kalender" -> "Kalender"
    "batas" -> "Batas Belanja"
    "kategori" -> "Kelola Kategori"
    "dompet" -> "Dompet, Bank & E-Wallet"
    "tagihan" -> "Tagihan Bulanan"
    "citacita" -> "Cita-cita"
    "utang" -> "Utang & Pinjaman"
    "laporan" -> "Laporan Uang"
    "struk" -> "Foto Struk"
    "pengaturan" -> "Pengaturan"
    "catat" -> "Catat Uang"
    else -> "Catatan Keuangan"
}

class MainActivity : ComponentActivity() {

    private val vm: AppViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        // Penangkap kerusakan: pasang SEBELUM apa pun, supaya kerusakan saat
        // ViewModel dibuat atau layar pertama digambar ikut tercatat.
        CrashLog.install(this)
        // Probe huruf brand: bila gagal dimuat (resource hilang/rusak — crash
        // 2026-12-06 di frame pertama), pakai huruf sistem. Probe ini memakai
        // jalur pemuatan yang persis sama dengan yang dipakai Compose, jadi
        // bila probe lolos, pemuatan di layar pun lolos (ter-cache sistem).
        // Probe TIDAK BOLEH ikut menutup aplikasi: tangkap segalanya.
        useBrandFont = try {
            androidx.core.content.res.ResourcesCompat.getFont(this, R.font.outfit) != null &&
                androidx.core.content.res.ResourcesCompat.getFont(this, R.font.work_sans) != null
        } catch (_: Throwable) {
            false
        }
        super.onCreate(savedInstanceState)
        handleDeepLink(intent)
        setContent {
            CatatanKeuanganTheme {
                AppRoot(vm = vm)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleDeepLink(intent)
    }

    override fun onResume() {
        super.onResume()
        vm.checkLockOnResume()
    }

    override fun onPause() {
        super.onPause()
        vm.touchActive()
    }

    /** Deep link undangan: catatankeuangan://undang?token=... */
    private fun handleDeepLink(intent: Intent?) {
        val data = intent?.data ?: return
        if (data.scheme == "catatankeuangan" && data.host == "undang") {
            val token = data.getQueryParameter("token")
            if (!token.isNullOrBlank()) {
                vm.pendingInviteToken.value = token
            }
        }
    }
}

// Kepala navigation drawer: logo Jolly + nama aplikasi. Diekstrak dari
// AppRoot supaya bisa di-render langsung di test regresi crash P0
// (call site ketiga painterResource). Judul dibiarkan wrap ke 2 baris
// bila drawer sempit (ponsel 320dp) — teks tidak boleh terpotong
// (pro-rules: text reflow, jangan clip).
// Logo dekoratif: nama aplikasi sudah tertulis persis di sebelahnya,
// jadi contentDescription null (disembunyikan dari TalkBack).
@Composable
fun DrawerHeader() {
    // P2-3: Jolly (ikon aplikasi) di kepala drawer.
    Row(
        modifier = Modifier.padding(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 8.dp),
        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
    ) {
        Image(
            painter = androidx.compose.ui.res.painterResource(id.catatan.keuangan.R.drawable.jolly_logo),
            contentDescription = null,
            modifier = Modifier.size(48.dp).testTag("LogoJolly")
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = "Catatan Keuangan",
            style = androidx.compose.material3.MaterialTheme.typography.titleLarge
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppRoot(vm: AppViewModel) {
    val settings by vm.settings.collectAsStateWithLifecycle()
    val locked by vm.locked.collectAsStateWithLifecycle()
    val pendingToken by vm.pendingInviteToken.collectAsStateWithLifecycle()
    val message by vm.message.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val navController = rememberNavController()
    // Android's medium/expanded width starts at 600dp; use a rail rather than a bottom bar.
    val useNavigationRail = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp >= 600
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)

    // Bila ada catatan kerusakan dari pembukaan sebelumnya, tampilkan dulu
    // layar catatan itu — sebelum layar setup/login — supaya pengguna bisa
    // menyalin/membagikannya. Tombol "Lanjutkan" masuk ke alur normal.
    val context = androidx.compose.ui.platform.LocalContext.current
    var crashLog by remember { mutableStateOf(CrashLog.read(context)) }
    var crashDismissed by remember { mutableStateOf(false) }
    if (crashLog != null && !crashDismissed) {
        CrashLogScreen(
            log = crashLog!!,
            onContinue = { crashDismissed = true },
            onCleared = { crashLog = null; crashDismissed = true }
        )
        return
    }

    LaunchedEffect(message) {
        message?.let {
            snackbarHostState.showSnackbar(it)
            vm.clearMessage()
        }
    }

    // Layar Masuk di awal (sebelum setup selesai): pengguna yang sudah punya
    // akun (mis. pasang ulang) bisa masuk tanpa harus daftar ulang.
    var firstOpenLogin by remember { mutableStateOf(false) }

    Surface(modifier = Modifier.fillMaxSize()) {
        when {
            !settings.setupDone -> {
                if (firstOpenLogin) {
                    LoginScreen(vm = vm, onRegister = { firstOpenLogin = false })
                } else {
                    SetupScreen(vm = vm, onFinished = {}, onLogin = { firstOpenLogin = true })
                }
            }
            pendingToken != null -> {
                InviteScreen(vm = vm, token = pendingToken!!, onDone = {
                    vm.pendingInviteToken.value = null
                })
            }
            settings.loggedInProfileId == null -> {
                LoginScreen(vm = vm)
            }
            locked -> {
                LockScreen(vm = vm)
            }
            else -> {
                val backStack by navController.currentBackStackEntryAsState()
                val currentRoute = backStack?.destination?.route ?: "beranda"
                ModalNavigationDrawer(
                    drawerState = drawerState,
                    drawerContent = {
                        // Warna eksplisit (jangan default M3): lembar drawer krem,
                        // menu aktif hijau muda — default M3 memberi latar ungu
                        // muda (#E8DEF8) pada menu aktif, menyimpang dari DESIGN.md.
                        ModalDrawerSheet(drawerContainerColor = Latar) {
                            DrawerHeader()
                            val me by vm.me.collectAsStateWithLifecycle()
                            val overBudget by vm.overBudgetCount.collectAsStateWithLifecycle()
                            me?.let {
                                Text(
                                    text = "${it.name} • ${if (it.role == "suami") "Suami" else "Istri"}",
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                                )
                            }
                            fun go(route: String) {
                                scope.launch { drawerState.close() }
                                navController.navigate(route) {
                                    // P1-2: jangan menumpuk back-stack — selalu
                                    // kembali ke Beranda dulu, satu salinan.
                                    popUpTo("beranda") { inclusive = false }
                                    launchSingleTop = true
                                }
                            }
                            for (item in MENU_ITEMS) {
                                NavigationDrawerItem(
                                    label = { Text(item.label) },
                                    selected = currentRoute == item.route,
                                    onClick = { go(item.route) },
                                    icon = { Icon(item.icon, contentDescription = null) },
                                    // P1-4: badge Batas Belanja — jumlah batas
                                    // yang terlewati bulan ini (angka merah).
                                    badge = if (item.route == "batas" && overBudget > 0) {
                                        {
                                            androidx.compose.material3.Badge(
                                                containerColor = Merah,
                                                contentColor = androidx.compose.ui.graphics.Color.White
                                            ) { Text(overBudget.toString()) }
                                        }
                                    } else null,
                                    colors = NavigationDrawerItemDefaults.colors(
                                        selectedContainerColor = BiruMuda,
                                        selectedIconColor = Navy,
                                        selectedTextColor = Navy,
                                        unselectedIconColor = AbuTeks,
                                        unselectedTextColor = Tinta
                                    )
                                )
                            }
                            Text(
                                text = "Lainnya",
                                style = androidx.compose.material3.MaterialTheme.typography.labelLarge,
                                // Kontras (arah C): label memakai AbuTeks
                                // (#475569) ~7,2:1 di Latar — lolos 4,5:1.
                                // Ikon tak terpilih juga AbuTeks.
                                color = AbuTeks,
                                modifier = Modifier.padding(start = 16.dp, top = 12.dp, bottom = 4.dp)
                            )
                            for (item in MENU_LAINNYA) {
                                NavigationDrawerItem(
                                    label = { Text(item.label) },
                                    selected = currentRoute == item.route,
                                    onClick = { go(item.route) },
                                    icon = { Icon(item.icon, contentDescription = null) },
                                    colors = NavigationDrawerItemDefaults.colors(
                                        selectedContainerColor = BiruMuda,
                                        selectedIconColor = Navy,
                                        selectedTextColor = Navy,
                                        unselectedIconColor = AbuTeks,
                                        unselectedTextColor = Tinta
                                    )
                                )
                            }
                            // P2-7: Keluar menempel di bawah drawer.
                            Spacer(Modifier.weight(1f))
                            NavigationDrawerItem(
                                label = { Text("Keluar") },
                                selected = false,
                                onClick = {
                                    scope.launch { drawerState.close() }
                                    vm.logout()
                                },
                                icon = { Icon(Icons.Filled.Logout, contentDescription = null) },
                                colors = NavigationDrawerItemDefaults.colors(
                                    selectedContainerColor = BiruMuda,
                                    selectedIconColor = Navy,
                                    selectedTextColor = Navy,
                                    unselectedIconColor = AbuTeks,
                                    unselectedTextColor = Tinta
                                )
                            )
                            Spacer(Modifier.height(8.dp))
                        }
                    }
                ) {
                    Scaffold(
                        snackbarHost = { SnackbarHost(snackbarHostState) },
                        bottomBar = {
                            if (currentRoute in BOTTOM_NAV_ROUTES && !useNavigationRail) {
                                NavigationBar(
                                    modifier = Modifier.testTag("BottomNavigation"),
                                    containerColor = Latar
                                ) {
                                    BOTTOM_NAV_ITEMS.forEach { item ->
                                        NavigationBarItem(
                                            selected = currentRoute == item.route,
                                            onClick = {
                                                if (currentRoute != item.route) {
                                                    navController.navigate(item.route) {
                                                        popUpTo("beranda") { saveState = true }
                                                        launchSingleTop = true
                                                        restoreState = true
                                                    }
                                                }
                                            },
                                            icon = { Icon(item.icon, contentDescription = null) },
                                            label = { Text(item.label) },
                                            modifier = Modifier.testTag("BottomNav_${item.route}"),
                                            colors = NavigationBarItemDefaults.colors(
                                                selectedIconColor = Navy,
                                                selectedTextColor = Navy,
                                                indicatorColor = BiruMuda,
                                                unselectedIconColor = AbuTeks,
                                                unselectedTextColor = AbuTeks
                                            )
                                        )
                                    }
                                }
                            }
                        },
                        topBar = {
                            TopAppBar(
                                title = {
                                    Text(
                                        titleFor(currentRoute),
                                        fontFamily = appFontFamily(),
                                        fontWeight = FontWeight.Bold
                                    )
                                },
                                navigationIcon = {
                                    if (currentRoute in BOTTOM_NAV_ROUTES) {
                                        IconButton(onClick = { scope.launch { drawerState.open() } }) {
                                            Icon(Icons.Filled.Menu, contentDescription = "Buka menu")
                                        }
                                    } else {
                                        IconButton(onClick = { navController.popBackStack() }) {
                                            Icon(Icons.Filled.ArrowBack, contentDescription = "Kembali")
                                        }
                                    }
                                },
                                actions = {
                                    // Drawer juga dapat dibuka dari halaman sekunder,
                                    // tanpa mengorbankan tombol kembali di sisi kiri.
                                    // Form catat uang tidak diberi shortcut ini agar
                                    // draft yang sedang diisi tidak mudah terbuang.
                                    if (currentRoute !in BOTTOM_NAV_ROUTES && currentRoute != "catat") {
                                        IconButton(onClick = { scope.launch { drawerState.open() } }) {
                                            Icon(Icons.Filled.Menu, contentDescription = "Buka menu")
                                        }
                                    }
                                }
                            )
                        }
                    ) { padding ->
                        Row(
                            modifier = Modifier.fillMaxSize().padding(padding)
                        ) {
                            if (useNavigationRail && currentRoute != "catat") {
                                NavigationRail(
                                    modifier = Modifier.testTag("PrimaryNavigationRail"),
                                    containerColor = Latar
                                ) {
                                    BOTTOM_NAV_ITEMS.forEach { item ->
                                        NavigationRailItem(
                                            selected = currentRoute == item.route,
                                            onClick = {
                                                if (currentRoute != item.route) {
                                                    navController.navigate(item.route) {
                                                        popUpTo("beranda") { saveState = true }
                                                        launchSingleTop = true
                                                        restoreState = true
                                                    }
                                                }
                                            },
                                            icon = { Icon(item.icon, contentDescription = null) },
                                            label = { Text(item.label) },
                                            modifier = Modifier.testTag("RailNav_${item.route}"),
                                            colors = NavigationRailItemDefaults.colors(
                                                selectedIconColor = Navy,
                                                selectedTextColor = Navy,
                                                indicatorColor = BiruMuda,
                                                unselectedIconColor = AbuTeks,
                                                unselectedTextColor = AbuTeks
                                            )
                                        )
                                    }
                                }
                            }
                            NavHost(
                                navController = navController,
                                startDestination = "beranda",
                                modifier = Modifier.weight(1f)
                            ) {
                            composable("beranda") {
                                BerandaScreen(vm = vm, onNavigate = { navController.navigate(it) })
                            }
                            composable("riwayat") {
                                RiwayatScreen(vm = vm, onNavigate = { navController.navigate(it) })
                            }
                            composable("kalender") {
                                KalenderScreen(vm = vm, onNavigate = { navController.navigate(it) })
                            }
                            composable("batas") { BatasScreen(vm = vm, onNavigate = { navController.navigate(it) }) }
                            composable("kategori") { CategoryManageScreen(vm = vm) }
                            composable("dompet") { DompetScreen(vm = vm) }
                            composable("tagihan") { TagihanScreen(vm = vm) }
                            composable("citacita") { CitaCitaScreen(vm = vm) }
                            composable("utang") { UtangScreen(vm = vm) }
                            composable("laporan") {
                                LaporanScreen(vm = vm, onNavigate = { navController.navigate(it) })
                            }
                            composable("struk") {
                                FotoStrukScreen(vm = vm, onDone = { navController.popBackStack() })
                            }
                            composable("pengaturan") { PengaturanScreen(vm = vm) }
                            composable("catat") {
                                CatatUangScreen(vm = vm, onDone = { navController.popBackStack() })
                            }
                            }
                        }
                    }
                }
            }
        }
    }
}
