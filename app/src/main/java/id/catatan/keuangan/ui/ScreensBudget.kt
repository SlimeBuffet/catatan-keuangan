package id.catatan.keuangan.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.catatan.keuangan.data.Budget
import id.catatan.keuangan.data.Wallet
import id.catatan.keuangan.data.WalletOptions
import id.catatan.keuangan.data.broadCategoriesForPicker
import id.catatan.keuangan.util.budgetPerDay
import id.catatan.keuangan.util.budgetRemaining
import id.catatan.keuangan.util.budgetStatus
import id.catatan.keuangan.util.budgetStatusLabel
import id.catatan.keuangan.util.daysLeftInMonth
import id.catatan.keuangan.util.formatRupiah
import id.catatan.keuangan.util.monthIso
import id.catatan.keuangan.util.monthName
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth

// ---------------------------------------------------------------------------
// Batas Belanja
// ---------------------------------------------------------------------------

@Composable
fun BatasScreen(vm: AppViewModel, onNavigate: (String) -> Unit = {}) {
    val categories by vm.categories.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val scope = androidx.compose.runtime.rememberCoroutineScope()

    var month by remember { mutableStateOf(monthIso()) }
    var period by remember { mutableStateOf("bulan") } // bulan | minggu
    var ownerFilter by remember { mutableStateOf("semua") } // semua | bersama | suami | istri

    val budgetsState = remember { mutableStateOf<List<Budget>>(emptyList()) }
    val spentState = remember { mutableStateOf<Map<Long, Long>>(emptyMap()) }
    val carriedState = remember { mutableStateOf<Map<Long, Long>>(emptyMap()) }
    val suggestState = remember { mutableStateOf<Map<Long, Long>>(emptyMap()) }
    val lastMonthState = remember { mutableStateOf<Triple<Long, Long, Long>?>(null) } // batas, pakai, sisa

    var loaded by remember { mutableStateOf(false) }

    LaunchedEffect(month, ownerFilter, settings.activeSpace) {
        val budgets = vm.repo.budgetsForMonth(month)
        budgetsState.value = budgets
        val spent = mutableMapOf<Long, Long>()
        val carried = mutableMapOf<Long, Long>()
        val suggest = mutableMapOf<Long, Long>()
        for (b in budgets) {
            if (ownerFilter != "semua" && b.owner != ownerFilter) continue
            // Key by budget row ID: one category may have separate limits in
            // multiple spaces or for multiple owners in the same month.
            spent[b.id] = vm.repo.spentForCategory(b.categoryId, month, b.space)
            carried[b.id] = vm.repo.carriedInFor(b.categoryId, month, b.space, b.owner)
            suggest[b.id] = vm.repo.suggestLimit(b.categoryId, month, b.space)
        }
        spentState.value = spent
        carriedState.value = carried
        suggestState.value = suggest
        // Ringkasan bulan lalu mengikuti filter pemilik dan space tiap budget.
        val prev = YearMonth.parse(month).minusMonths(1).toString()
        val prevBudgets = vm.repo.budgetsForMonth(prev)
            .filter { ownerFilter == "semua" || it.owner == ownerFilter }
        var pLimit = 0L
        var pSpent = 0L
        for (b in prevBudgets) pLimit += b.limitAmount
        // The same category/space can have separate owners' limits; count its
        // actual spending only once in the aggregate summary.
        for (b in prevBudgets.distinctBy { it.categoryId to it.space }) {
            pSpent += vm.repo.spentForCategory(b.categoryId, prev, b.space)
        }
        lastMonthState.value = Triple(pLimit, pSpent, pLimit - pSpent)
        loaded = true
    }

    val budgets = budgetsState.value.filter { ownerFilter == "semua" || it.owner == ownerFilter }
    val keluarCats = categories.filter { it.kind == "keluar" }
    val withBudget = budgets.mapNotNull { b -> keluarCats.firstOrNull { it.id == b.categoryId }?.let { it to b } }
    // P2-13: "Belum ada batas" menghormati filter pemilik — kategori yang
    // sudah punya batas untuk pemilik lain TIDAK muncul sebagai "belum ada".
    val withoutBudget = id.catatan.keuangan.data.broadCategoriesForPicker(
        keluarCats.filter { c ->
            when (ownerFilter) {
                "semua" -> budgets.none { it.categoryId == c.id }
                else -> budgets.none { it.categoryId == c.id && it.owner == ownerFilter }
            }
        }, "keluar"
    )

    var showAdd by remember { mutableStateOf(false) }
    var addCategoryId by remember { mutableStateOf<Long?>(null) }
    var addLimit by remember { mutableLongStateOf(0L) }
    var addOwner by remember { mutableStateOf("bersama") }
    var deleteTarget by remember { mutableStateOf<Pair<id.catatan.keuangan.data.Category, Budget>?>(null) }

    LazyColumn(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
        item {
            MonthStepper(month = month, onMonthChange = { month = it })
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for ((key, label) in listOf("bulan" to "Bulan", "minggu" to "Minggu")) {
                    FilterChip(
                        selected = period == key, onClick = { period = key }, label = { Text(label) },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = BiruMuda, selectedLabelColor = Navy)
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for ((key, label) in listOf("semua" to "Semua", "bersama" to "Bersama", "suami" to "Suami", "istri" to "Istri")) {
                    FilterChip(
                        selected = ownerFilter == key, onClick = { ownerFilter = key }, label = { Text(label) },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = BiruMuda, selectedLabelColor = Navy)
                    )
                }
            }
            lastMonthState.value?.let { (limit, spent, sisa) ->
                if (limit > 0) {
                    Text(
                        text = "Bulan lalu (${monthName(YearMonth.parse(month).minusMonths(1).toString())}): batas ${formatRupiah(limit)}, terpakai ${formatRupiah(spent)}, sisa ${formatRupiah(sisa)}" +
                            if (sisa > 0) " dibawa ke bulan ini." else ".",
                        fontSize = 13.sp, color = AbuTeks,
                        modifier = Modifier.padding(vertical = 4.dp)
                    )
                }
            }
            SpacerH(8)
        }
        if (!loaded) {
            item { LoadingSkeleton(lines = 3) }
        } else if (withBudget.isEmpty()) {
            item { EmptyState("Belum ada batas belanja di bulan ini. Tambahkan batas untuk kategori yang sering dipakai.") }
        } else {
            items(withBudget) { (cat, budget) ->
                val spent = spentState.value[budget.id] ?: 0L
                val carried = carriedState.value[budget.id] ?: 0L
                val remaining = budgetRemaining(budget.limitAmount, spent, carried)
                // P1-20: "Minggu" = sisa hari sampai Minggu (bukan selalu 7).
                val daysLeft = if (period == "minggu") {
                    ((7 - LocalDate.now().dayOfWeek.value) % 7) + 1
                } else daysLeftInMonth()
                val perDay = budgetPerDay(remaining, daysLeft)
                val status = budgetStatus(spent, budget.limitAmount + carried)
                val suggest = suggestState.value[budget.id] ?: 0L
                val parentName = cat.parentId?.let { pid -> categories.firstOrNull { it.id == pid }?.name }
                Card(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    colors = CardDefaults.cardColors(containerColor = androidx.compose.material3.MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CategoryIconChip(cat.icon, cat.color)
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (parentName != null) "$parentName › ${cat.name}" else cat.name,
                                    fontWeight = FontWeight.Bold, fontFamily = appFontFamily()
                                )
                                Text(
                                    text = "Batas ${formatRupiah(budget.limitAmount)}" +
                                        if (carried > 0) " + sisa lalu ${formatRupiah(carried)}" else "" +
                                        " • ${vm.repo.ownerLabel(budget.owner)}",
                                    fontSize = 12.sp, color = AbuTeks
                                )
                            }
                            Text(
                                text = budgetStatusLabel(status),
                                color = when (status) {
                                    id.catatan.keuangan.util.BudgetStatus.AMAN -> Navy
                                    id.catatan.keuangan.util.BudgetStatus.HAMPIR_HABIS -> AmberGelap
                                    id.catatan.keuangan.util.BudgetStatus.LEWAT_BATAS -> Merah
                                },
                                fontWeight = FontWeight.Bold, fontSize = 13.sp
                            )
                            IconButton(onClick = { deleteTarget = cat to budget }) {
                                Icon(Icons.Filled.Delete, contentDescription = "Hapus batas ${cat.name}")
                            }
                        }
                        SpacerH(8)
                        val total = (budget.limitAmount + carried).coerceAtLeast(1)
                        LinearProgressIndicator(
                            progress = { (spent.toFloat() / total.toFloat()).coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth().height(8.dp),
                            color = when (status) {
                                id.catatan.keuangan.util.BudgetStatus.AMAN -> Navy
                                id.catatan.keuangan.util.BudgetStatus.HAMPIR_HABIS -> AmberGelap
                                id.catatan.keuangan.util.BudgetStatus.LEWAT_BATAS -> Merah
                            }
                        )
                        SpacerH(8)
                        // Sisa BESAR dulu (DESIGN.md), baru rincian.
                        Text(
                            text = "Sisa ${formatRupiah(remaining)}",
                            fontSize = 20.sp, fontWeight = FontWeight.Bold, fontFamily = appFontFamily(),
                            color = if (remaining < 0) Merah else Navy
                        )
                        Text("Terpakai ${formatRupiah(spent)} dari ${formatRupiah(budget.limitAmount + carried)}", fontSize = 13.sp)
                        Text(
                            text = "Sisa per hari: ${formatRupiah(perDay)} (${if (period == "minggu") "sampai Minggu" else "sampai akhir bulan"})",
                            fontSize = 13.sp, color = AbuTeks
                        )
                        if (suggest > 0 && suggest != budget.limitAmount) {
                            Text(
                                text = "Saran dari catatanmu: ${formatRupiah(suggest)} (rata-rata 3 bulan terakhir).",
                                fontSize = 12.sp, color = AbuTeks
                            )
                            TextButton(onClick = {
                                scope.launch {
                                    vm.repo.setBudget(budget.copy(limitAmount = suggest))
                                }
                            }) { Text("Pakai saran ini") }
                        }
                    }
                }
            }
        }
        item {
            SpacerH(8)
            Button(
                onClick = { showAdd = true },
                modifier = Modifier.fillMaxWidth().height(48.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Navy)
            ) {
                Icon(Icons.Filled.Add, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Tambah batas belanja")
            }
            SpacerH(8)
            OutlinedButton(
                onClick = { onNavigate("kategori") },
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) { Text("Kelola Kategori") }
            SpacerH(16)
        }
        if (withoutBudget.isNotEmpty()) {
            item {
                SectionTitle("Belum ada batas")
                Text(
                    text = "Kategori di bawah ini belum punya batas belanja di bulan ini. Atur batas supaya pengeluaranmu terpantau.",
                    fontSize = 13.sp, color = AbuTeks
                )
            }
            items(withoutBudget) { cat ->
                val parentName = cat.parentId?.let { pid -> categories.firstOrNull { it.id == pid }?.name }
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CategoryIconChip(cat.icon, cat.color, 36)
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = if (parentName != null) "$parentName › ${cat.name}" else cat.name,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedButton(onClick = {
                        addCategoryId = cat.id
                        addLimit = 0L
                        showAdd = true
                    }) { Text("Atur batas") }
                }
            }
        }
        item { SpacerH(24) }
    }

    // P1-3: hapus batas harus dikonfirmasi.
    if (deleteTarget != null) {
        val (cat, budget) = deleteTarget!!
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("Hapus batas ${cat.name}?") },
            text = { Text("Batas ${formatRupiah(budget.limitAmount)} untuk ${monthName(month)} akan dihapus. Catatan yang sudah ada tidak berubah.") },
            confirmButton = {
                Button(
                    onClick = {
                        deleteTarget = null
                        scope.launch { vm.repo.removeBudget(budget.id) }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Merah)
                ) { Text("Hapus") }
            },
            dismissButton = { TextButton(onClick = { deleteTarget = null }) { Text("Batalkan") } },
            shape = DialogShape
        )
    }

    if (showAdd) {
        var selCat by remember { mutableLongStateOf(addCategoryId ?: (withoutBudget.firstOrNull()?.id ?: 1L)) }
        var limit by remember { mutableLongStateOf(addLimit) }
        var owner by remember { mutableStateOf(addOwner) }
        var limitError by remember { mutableStateOf<String?>(null) }
        var suggestForSel by remember { mutableLongStateOf(0L) }
        var showCategoryPicker by remember { mutableStateOf(false) }
        var categorySearch by remember { mutableStateOf("") }
        LaunchedEffect(selCat, month, settings.activeSpace) {
            suggestForSel = vm.repo.suggestLimit(selCat, month, settings.activeSpace)
        }
        val byId = categories.associateBy { it.id }
        val categoryOptions = broadCategoriesForPicker(keluarCats, "keluar")
        val selectedCategory = categoryOptions.firstOrNull { it.id == selCat }
            ?: categoryOptions.firstOrNull { it.id == (byId[selCat]?.parentId ?: selCat) }
        AlertDialog(
            onDismissRequest = { showAdd = false; addCategoryId = null },
            title = { Text("Tambah batas belanja") },
            text = {
                Column {
                    Text("Kategori", fontWeight = FontWeight.Bold)
                    SpacerH(4)
                    OutlinedButton(
                        onClick = { categorySearch = ""; showCategoryPicker = true },
                        modifier = Modifier.fillMaxWidth().height(52.dp)
                    ) {
                        selectedCategory?.let {
                            CategoryIconChip(it.icon, it.color, 30)
                            Spacer(Modifier.width(8.dp))
                        }
                        Text(selectedCategory?.name ?: "Pilih kategori")
                    }
                    SpacerH(8)
                    AmountField(
                        value = limit,
                        onValueChange = { limit = it; if (it > 0) limitError = null },
                        label = "Batas per bulan",
                        error = limitError
                    )
                    if (suggestForSel > 0) {
                        Text("Saran dari catatanmu: ${formatRupiah(suggestForSel)}.", fontSize = 12.sp, color = AbuTeks)
                        TextButton(onClick = { limit = suggestForSel; limitError = null }) { Text("Pakai saran") }
                    }
                    SpacerH(8)
                    Text("Pemilik batas", fontWeight = FontWeight.Bold)
                    androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                for ((key, label) in listOf("bersama" to "Bersama", "suami" to "Suami", "istri" to "Istri")) {
                                    FilterChip(
                                        selected = owner == key, onClick = { owner = key }, label = { Text(label) },
                                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = BiruMuda, selectedLabelColor = Navy)
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (limit <= 0) {
                            limitError = "Isi dulu batasnya, harus lebih dari Rp 0."
                            return@Button
                        }
                        scope.launch {
                            vm.repo.setBudget(
                                Budget(
                                    categoryId = selCat, month = month, limitAmount = limit,
                                    owner = owner, rollover = true, space = settings.activeSpace
                                )
                            )
                        }
                        showAdd = false
                        addCategoryId = null
                    },
                    enabled = limit > 0,
                    colors = ButtonDefaults.buttonColors(containerColor = Navy)
                ) { Text("Simpan") }
            },
            dismissButton = { TextButton(onClick = { showAdd = false; addCategoryId = null }) { Text("Batalkan") } },
            shape = DialogShape
        )
        if (showCategoryPicker) {
            val query = categorySearch.trim()
            val filtered = categoryOptions.filter { query.isBlank() || it.name.contains(query, ignoreCase = true) }
            AlertDialog(
                onDismissRequest = { showCategoryPicker = false },
                title = { Text("Pilih kategori") },
                text = {
                    Column {
                        OutlinedTextField(
                            value = categorySearch,
                            onValueChange = { categorySearch = it },
                            label = { Text("Cari kategori") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        SpacerH(8)
                        if (filtered.isEmpty()) {
                            Text("Kategori tidak ditemukan. Coba kata lain.")
                        } else {
                            LazyColumn(modifier = Modifier.height(320.dp)) {
                                items(filtered, key = { it.id }) { category ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .clickable {
                                                selCat = category.id
                                                showCategoryPicker = false
                                            }
                                            .padding(vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        CategoryIconChip(category.icon, category.color, 36)
                                        Spacer(Modifier.width(12.dp))
                                        Text(category.name, fontWeight = FontWeight.Medium)
                                    }
                                }
                            }
                        }
                    }
                },
                confirmButton = { TextButton(onClick = { showCategoryPicker = false }) { Text("Tutup") } },
                shape = DialogShape
            )
        }
    }
}

// ---------------------------------------------------------------------------
// Dompet
// ---------------------------------------------------------------------------

@Composable
fun DompetScreen(vm: AppViewModel) {
    val wallets by vm.wallets.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    var showAdd by remember { mutableStateOf(false) }
    var showTransfer by remember { mutableStateOf(false) }
    var transferKind by remember { mutableStateOf("pindah") }
    var transferFrom by remember { mutableStateOf<Long?>(null) }

    val visible = wallets.filter { it.space == settings.activeSpace }
    val groups = listOf("Bank", "E-Wallet", "Tunai", "Lainnya")
    val byType: Map<String, List<Wallet>> = groups.associateWith { type ->
        visible.filter { WalletOptions.typeOf(it.bankKey) == type }
    }
    val hasEWallet = (byType["E-Wallet"] ?: emptyList()).isNotEmpty()
    var editTarget by remember { mutableStateOf<Wallet?>(null) }

    LazyColumn(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
        item {
            SpaceSwitcher(
                activeSpace = settings.activeSpace, mode = settings.mode,
                bersamaActive = settings.bersamaActive, myRole = vm.me.collectAsStateWithLifecycle().value?.role ?: "suami",
                onSelect = { vm.setActiveSpace(it) }
            )
            val totalText = formatRupiah(visible.sumOf { it.balance })
            Text(
                text = "Total di semua dompet: $totalText",
                fontWeight = FontWeight.Bold, fontFamily = appFontFamily(),
                fontSize = adaptiveMoneyFontSize(totalText).coerceAtMost(20).sp
            )
            SpacerH(8)
            // Satu tombol utama saja (DESIGN.md) — dulu dua tombol hijau
            // berdampingan.
            Button(
                onClick = { showAdd = true },
                modifier = Modifier.fillMaxWidth().height(48.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Navy),
                shape = ButtonShape
            ) { Text("+ Tambah Dompet") }
            SpacerH(12)
            // Pindah uang sebagai DAFTAR BARIS dalam satu kartu (bukan 4 ubin
            // 2x2) — dulu empat aksi ubin; sekarang baris 48dp.
            SectionTitle("Pindah Uang")
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = androidx.compose.material3.MaterialTheme.colorScheme.surface)
            ) {
                Column {
                    val transferActions = listOf(
                        "pindah" to "Pindah Antar Dompet",
                        "tarik_tunai" to "Tarik Tunai",
                        "setor_tunai" to "Setor Tunai"
                    ) + if (hasEWallet) listOf("topup" to "Top Up E-Wallet") else emptyList()
                    for ((kind, label) in transferActions) {
                        val enabled = visible.size >= 2
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .clickable(enabled = enabled) { transferKind = kind; showTransfer = true }
                                .padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = label,
                                modifier = Modifier.weight(1f),
                                color = if (enabled) Tinta else AbuNonTeks
                            )
                            Text("›", color = if (enabled) AbuTeks else AbuNonTeks, fontSize = 18.sp)
                        }
                    }
                    if (visible.size < 2) {
                        Text(
                            text = "Pindah uang butuh minimal 2 dompet di ruang ini.",
                            fontSize = 13.sp, color = AbuTeks,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
            }
            SpacerH(8)
        }
        for (group in groups) {
            val list = byType[group] ?: emptyList()
            item {
                Text(
                    text = "$group — ${formatRupiah(list.sumOf { it.balance })}",
                    fontWeight = FontWeight.Bold, fontFamily = appFontFamily(),
                    modifier = Modifier.padding(vertical = 8.dp)
                )
            }
            if (list.isEmpty()) {
                // Grup kosong tetap tampil, redup — bukan hilang diam-diam.
                item {
                    Text(
                        text = "Belum ada dompet $group di ruang ini.",
                        fontSize = 13.sp, color = AbuNonTeks,
                        modifier = Modifier.padding(start = 4.dp, bottom = 4.dp)
                    )
                }
            } else {
                items(list) { w ->
                    val isEWallet = WalletOptions.typeOf(w.bankKey) == "E-Wallet"
                    val balanceText = formatRupiah(w.balance)
                    Card(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        colors = CardDefaults.cardColors(containerColor = androidx.compose.material3.MaterialTheme.colorScheme.surface)
                    ) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            BrandLogoOrChip(w.bankName, w.bankKey, brandColor(w.bankKey))
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${w.nickname} • ${w.bankName}", fontWeight = FontWeight.Bold, maxLines = 2)
                                Text(vm.repo.ownerLabel(w.owner), fontSize = 12.sp, color = AbuTeks)
                            }
                            Text(
                                balanceText, fontWeight = FontWeight.Bold, fontFamily = appFontFamily(),
                                fontSize = if (balanceText.length > 14) 12.sp else 14.sp,
                                maxLines = 1
                            )
                            Spacer(Modifier.width(4.dp))
                            // P1-22: edit dompet (nama + saldo manual).
                            IconButton(onClick = { editTarget = w }) {
                                Icon(Icons.Filled.Edit, contentDescription = "Ubah dompet ${w.nickname}")
                            }
                            // P2-14: "Top Up" hanya bila ada ≥1 e-wallet DAN
                            // dompet ini bukan e-wallet itu sendiri.
                            if (hasEWallet && !isEWallet) {
                                TextButton(onClick = { transferKind = "topup"; transferFrom = w.id; showTransfer = true }) {
                                    Text("Top Up", fontSize = 14.sp)
                                }
                            }
                        }
                    }
                }
            }
        }
        if (visible.isEmpty()) {
            item { EmptyState("Belum ada dompet di ruang ini. Tambahkan dompet dulu — mis. BCA, Tunai, atau GoPay.") }
        }
        item { SpacerH(24) }
    }

    if (showAdd) {
        WalletFormDialog(
            vm = vm,
            onClose = { showAdd = false },
            onSaved = { showAdd = false }
        )
    }
    if (editTarget != null) {
        WalletEditDialog(vm = vm, wallet = editTarget!!, onClose = { editTarget = null })
    }
    if (showTransfer) {
        TransferDialog(
            vm = vm,
            kind = transferKind,
            presetFromId = transferFrom,
            onClose = { showTransfer = false; transferFrom = null }
        )
    }
}

/** Ubah dompet (P1-22): nama panggilan + saldo manual, dengan konfirmasi. */
@Composable
private fun WalletEditDialog(vm: AppViewModel, wallet: Wallet, onClose: () -> Unit) {
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    var nickname by remember { mutableStateOf(wallet.nickname) }
    var balance by remember { mutableLongStateOf(wallet.balance) }
    var confirm by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onClose,
        title = { Text("Ubah Dompet") },
        text = {
            Column {
                OutlinedTextField(
                    value = nickname, onValueChange = { nickname = it },
                    label = { Text("Nama panggilan") }, singleLine = true,
                    modifier = Modifier.fillMaxWidth(), enabled = !saving
                )
                SpacerH(8)
                AmountField(value = balance, onValueChange = { balance = it }, label = "Saldo (isi manual)", enabled = !saving)
                SpacerH(8)
                Text(
                    "Saldo di sini diisi manual. Mengubahnya TIDAK mengubah riwayat catatan uangmu — hanya angka saldo dompet ini.",
                    fontSize = 13.sp, color = AbuTeks
                )
                if (confirm) {
                    SpacerH(8)
                    Text(
                        "Simpan perubahan ini? Saldo ${wallet.nickname} berubah dari ${formatRupiah(wallet.balance)} menjadi ${formatRupiah(balance)}.",
                        fontSize = 13.sp, color = Merah
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (!confirm) { confirm = true; return@Button }
                    saving = true
                    scope.launch {
                        vm.repo.updateWallet(wallet.copy(nickname = nickname.ifBlank { wallet.nickname }, balance = balance))
                        vm.showMessage("Dompet sudah diubah.")
                        onClose()
                    }
                },
                enabled = !saving && nickname.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = Navy)
            ) { Text(if (confirm) "Ya, Simpan" else "Simpan") }
        },
        dismissButton = { TextButton(onClick = onClose) { Text("Batalkan") } },
        shape = DialogShape
    )
}

@Composable
fun WalletFormDialog(vm: AppViewModel, onClose: () -> Unit, onSaved: () -> Unit) {
    val settings by vm.settings.collectAsStateWithLifecycle()
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    var type by remember { mutableStateOf("Bank") }
    var selected by remember { mutableStateOf(WalletOptions.banks.first()) }
    var customName by remember { mutableStateOf("") }
    var nickname by remember { mutableStateOf("") }
    var owner by remember { mutableStateOf("bersama") }
    var balance by remember { mutableLongStateOf(0L) }

    val options = when (type) {
        "Bank" -> WalletOptions.banks
        "E-Wallet" -> WalletOptions.ewallets
        "Tunai" -> WalletOptions.cash
        else -> WalletOptions.other
    }
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text("Tambah Dompet") },
        text = {
            Column {
                Text("Jenis dompet", fontWeight = FontWeight.Bold)
                // P0-4: baris chip jenis dompet bisa meluber di 360dp.
                androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            for (t in listOf("Bank", "E-Wallet", "Tunai", "Lainnya")) {
                                FilterChip(
                                    selected = type == t,
                                    onClick = {
                                        type = t
                                        selected = when (t) {
                                            "Bank" -> WalletOptions.banks.first()
                                            "E-Wallet" -> WalletOptions.ewallets.first()
                                            "Tunai" -> WalletOptions.cash.first()
                                            else -> WalletOptions.other.first()
                                        }
                                    },
                                    label = { Text(t) },
                                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = BiruMuda, selectedLabelColor = Navy)
                                )
                            }
                        }
                    }
                }
                SpacerH(8)
                Text("Pilih ${type.lowercase()}", fontWeight = FontWeight.Bold)
                androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(options) { o ->
                        FilterChip(
                            selected = selected.bankKey == o.bankKey, onClick = { selected = o }, label = { Text(o.bankName) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = BiruMuda, selectedLabelColor = Navy)
                        )
                    }
                }
                if (selected.bankKey == "ewallet-lain" || selected.bankKey == "bank-lain") {
                    SpacerH(8)
                    OutlinedTextField(
                        value = customName, onValueChange = { customName = it },
                        label = { Text("Nama e-wallet / bank (mis. i.Saku)") },
                        singleLine = true, modifier = Modifier.fillMaxWidth()
                    )
                }
                SpacerH(8)
                OutlinedTextField(
                    value = nickname, onValueChange = { nickname = it },
                    label = { Text("Nama panggilan (mis. BCA Gajian)") },
                    singleLine = true, modifier = Modifier.fillMaxWidth()
                )
                SpacerH(8)
                Text("Pemilik", fontWeight = FontWeight.Bold)
                androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            for ((key, label) in listOf("bersama" to "Bersama", "suami" to "Suami", "istri" to "Istri")) {
                                FilterChip(
                                    selected = owner == key, onClick = { owner = key }, label = { Text(label) },
                                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = BiruMuda, selectedLabelColor = Navy)
                                )
                            }
                        }
                    }
                }
                SpacerH(8)
                AmountField(value = balance, onValueChange = { balance = it }, label = "Saldo awal (isi manual)")
            }
        },
        confirmButton = {
            Button(onClick = {
                val bankName = when {
                    selected.bankKey == "ewallet-lain" || selected.bankKey == "bank-lain" ->
                        customName.ifBlank { selected.bankName }
                    else -> selected.bankName
                }
                val nick = nickname.ifBlank { bankName }
                scope.launch {
                    vm.repo.addWallet(
                        Wallet(
                            nickname = nick, bankKey = selected.bankKey, bankName = bankName,
                            owner = owner, space = settings.activeSpace, balance = balance
                        )
                    )
                }
                onSaved()
            }) { Text("Simpan") }
        },
        dismissButton = { TextButton(onClick = onClose) { Text("Batalkan") } }
    )
}

@Composable
fun TransferDialog(vm: AppViewModel, kind: String, presetFromId: Long?, onClose: () -> Unit) {
    val wallets by vm.wallets.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val me by vm.me.collectAsStateWithLifecycle()
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val visible = wallets.filter { it.space == settings.activeSpace }
    var fromId by remember { mutableStateOf(presetFromId ?: visible.firstOrNull()?.id) }
    var toId by remember { mutableStateOf<Long?>(visible.firstOrNull { it.id != fromId }?.id) }
    var amount by remember { mutableLongStateOf(0L) }
    var note by remember { mutableStateOf("") }
    var transferKind by remember { mutableStateOf(kind) }

    val kindLabel = when (transferKind) {
        "tarik_tunai" -> "Tarik Tunai"
        "setor_tunai" -> "Setor Tunai"
        "topup" -> "Top Up E-Wallet"
        else -> "Pindah Antar Dompet"
    }
    val fromWallet = visible.firstOrNull { it.id == fromId }
    val amountError = when {
        amount <= 0 -> "Isi dulu jumlahnya, harus lebih dari Rp 0."
        fromWallet != null && amount > fromWallet.balance -> "Saldo ${fromWallet.nickname} hanya ${formatRupiah(fromWallet.balance)} — kurang dari jumlah ini."
        fromId == null || toId == null -> "Pilih dompet asal dan tujuan dulu."
        else -> null
    }
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(kindLabel) },
        text = {
            Column {
                Text("Pindah uang ini tidak dihitung sebagai Uang Masuk atau Uang Keluar.", fontSize = 13.sp, color = AbuTeks)
                SpacerH(8)
                Text("Jenis pindah", fontWeight = FontWeight.Bold)
                // P0-4: baris chip jenis pindah meluber di 360dp.
                androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            for ((k, label) in listOf("tarik_tunai" to "Tarik Tunai", "setor_tunai" to "Setor Tunai", "topup" to "Top Up", "pindah" to "Pindah")) {
                                FilterChip(
                                    selected = transferKind == k, onClick = { transferKind = k }, label = { Text(label) },
                                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = BiruMuda, selectedLabelColor = Navy)
                                )
                            }
                        }
                    }
                }
                SpacerH(8)
                Text("Dari dompet", fontWeight = FontWeight.Bold)
                androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(visible) { w ->
                        FilterChip(
                            selected = fromId == w.id,
                            onClick = { fromId = w.id; if (toId == w.id) toId = null },
                            label = { Text("${w.nickname} (${formatRupiah(w.balance)})") },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = BiruMuda, selectedLabelColor = Navy)
                        )
                    }
                }
                SpacerH(8)
                Text("Ke dompet", fontWeight = FontWeight.Bold)
                androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(visible.filter { it.id != fromId }) { w ->
                        FilterChip(
                            selected = toId == w.id, onClick = { toId = w.id }, label = { Text(w.nickname) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = BiruMuda, selectedLabelColor = Navy)
                        )
                    }
                }
                SpacerH(8)
                AmountField(value = amount, onValueChange = { amount = it }, label = "Jumlah", error = amountError)
                SpacerH(8)
                OutlinedTextField(
                    value = note, onValueChange = { note = it },
                    label = { Text("Catatan (boleh kosong)") }, singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val from = fromId; val to = toId
                    if (from == null || to == null || amountError != null) return@Button
                    scope.launch {
                        val result = vm.repo.addTransfer(
                            id.catatan.keuangan.data.Transfer(
                                kind = transferKind, amount = amount, date = id.catatan.keuangan.util.todayIso(),
                                fromWalletId = from, toWalletId = to, note = note,
                                enteredBy = me?.role ?: "suami", space = settings.activeSpace
                            )
                        )
                        when (result) {
                            is id.catatan.keuangan.data.AppRepository.AddResult.Ok -> {
                                vm.showMessage("Uang sudah dipindah.")
                                onClose()
                            }
                            is id.catatan.keuangan.data.AppRepository.AddResult.Error -> vm.showMessage(result.message)
                        }
                    }
                },
                enabled = amountError == null,
                colors = ButtonDefaults.buttonColors(containerColor = Navy)
            ) { Text("Simpan") }
        },
        dismissButton = { TextButton(onClick = onClose) { Text("Batalkan") } },
        shape = DialogShape
    )
}
