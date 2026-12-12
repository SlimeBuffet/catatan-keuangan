package id.catatan.keuangan.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.catatan.keuangan.data.AppRepository
import id.catatan.keuangan.data.PriceEntry
import id.catatan.keuangan.data.Transaction
import id.catatan.keuangan.data.broadCategoriesForPicker
import id.catatan.keuangan.util.budgetRemaining
import id.catatan.keuangan.util.dateDisplay
import id.catatan.keuangan.util.formatRupiah
import id.catatan.keuangan.util.monthIso
import id.catatan.keuangan.util.todayIso
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CatatUangScreen(vm: AppViewModel, onDone: () -> Unit) {
    val categories by vm.categories.collectAsStateWithLifecycle()
    val wallets by vm.wallets.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val me by vm.me.collectAsStateWithLifecycle()
    val scope = androidx.compose.runtime.rememberCoroutineScope()

    val editId by vm.editTxId.collectAsStateWithLifecycle()
    val startKind by vm.addKind.collectAsStateWithLifecycle()
    val startDate by vm.addDate.collectAsStateWithLifecycle()

    // P0-2 (BUG EDIT): dulu form diinisialisasi dari editingTx.value lewat
    // remember(editId) padahal nilainya masih null saat komposisi pertama
    // (dimuat async) — form edit menampilkan nilai DEFAULT (jumlah 0,
    // kategori default, tanggal hari ini, dompet pertama). Sekarang: form
    // TIDAK tampil sebelum transaksi edit tiba (skeleton), lalu field diisi
    // SEKALI dari nilai aslinya.
    val editingTx = remember { mutableStateOf<Transaction?>(null) }
    LaunchedEffect(editId) {
        editingTx.value = if (editId != null) vm.repo.db.transactions().byId(editId!!) else null
    }
    var fieldsReady by remember(editId) { mutableStateOf(editId == null) }

    var kind by remember(editId) { mutableStateOf(startKind) }
    var amount by remember(editId) { mutableLongStateOf(0L) }
    var date by remember(editId) { mutableStateOf(startDate) }
    var categoryId by remember(editId) { mutableLongStateOf(if (startKind == "masuk") 11L else 1L) }
    var walletId by remember(editId) { mutableStateOf<Long?>(null) }
    var note by remember(editId) { mutableStateOf("") }
    var priceItemName by remember(editId) { mutableStateOf("") }
    var showDatePicker by remember { mutableStateOf(false) }
    var overBudget by remember { mutableStateOf<Triple<Long, Long, Long>?>(null) } // catId, limit, spentSetelah
    var pendingSave by remember { mutableStateOf<(() -> Unit)?>(null) }
    var showAddCategory by remember { mutableStateOf(false) }
    var showCategoryPicker by remember { mutableStateOf(false) }
    var categorySearch by remember { mutableStateOf("") }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    var amountError by remember { mutableStateOf<String?>(null) }

    // Isi field SEKALI saat transaksi edit tiba (bukan dari remember kosong).
    LaunchedEffect(editingTx.value) {
        val tx = editingTx.value
        if (editId != null && tx != null && !fieldsReady) {
            kind = tx.kind
            amount = tx.amount
            date = tx.date
            categoryId = tx.categoryId
            walletId = tx.walletId
            note = tx.note
            priceItemName = tx.priceItemName ?: ""
            fieldsReady = true
        }
    }

    val catsForKind = broadCategoriesForPicker(categories, kind)
    val byId = categories.associateBy { it.id }
    // Existing detailed categories are shown through their broad parent label.
    val selectedCategory = byId[categoryId]?.let { current ->
        current.parentId?.let { byId[it] } ?: current
    } ?: catsForKind.firstOrNull()
    val visibleWallets = wallets.filter { it.space == settings.activeSpace }
    // Dompet default: pertama di ruang aktif, begitu daftar dompet tiba.
    LaunchedEffect(visibleWallets) {
        if (walletId == null) walletId = visibleWallets.firstOrNull()?.id
    }
    val isEditing = editingTx.value != null
    val amountValid = amount > 0
    val canSave = fieldsReady && amountValid && walletId != null && !saving

    fun doSave(moveFromCategoryId: Long? = null, raiseLimitTo: Long? = null) {
        val wid = walletId
        if (amount <= 0) {
            amountError = "Isi dulu jumlahnya, harus lebih dari Rp 0."
            return
        }
        if (wid == null) {
            vm.showMessage("Pilih dompet dulu. Kalau belum ada dompet, tambahkan di layar Dompet.")
            return
        }
        saving = true
        scope.launch {
            if (raiseLimitTo != null) {
                val month = monthIso(LocalDate.parse(date))
                val existing = vm.repo.db.budgets().one(categoryId, month)
                if (existing != null) {
                    vm.repo.setBudget(existing.copy(limitAmount = raiseLimitTo))
                }
            }
            val tx = Transaction(
                id = editingTx.value?.id ?: 0,
                kind = kind, amount = amount, date = date,
                categoryId = categoryId, walletId = wid, note = note,
                priceItemName = priceItemName.ifBlank { null },
                priceItemQuantity = if (priceItemName.isBlank()) null else 1,
                priceItemUnitPrice = if (priceItemName.isBlank()) null else amount,
                priceItemVariant = null,
                priceItemSource = if (priceItemName.isBlank()) null else "manual",
                enteredBy = me?.role ?: "suami", space = settings.activeSpace,
                createdAt = editingTx.value?.createdAt ?: System.currentTimeMillis()
            )
            val priceEntry = priceItemName.takeIf { it.isNotBlank() }?.let { name ->
                PriceEntry(
                    itemKey = name.trim().lowercase() + "|",
                    itemName = name.trim(),
                    quantity = 1,
                    unitPrice = amount,
                    date = date,
                    source = "manual",
                    space = settings.activeSpace,
                    enteredBy = me?.role ?: "suami",
                    transactionId = editingTx.value?.id
                )
            }
            val result = if (isEditing) {
                vm.repo.updateTransaction(editingTx.value!!, tx, priceEntry)
            } else {
                vm.repo.addTransaction(tx, priceEntry)
            }
            saving = false
            when (result) {
                is AppRepository.AddResult.Ok -> {
                    vm.showMessage("Sudah dicatat.")
                    onDone()
                }
                is AppRepository.AddResult.Error -> vm.showMessage(result.message)
            }
        }
    }

    /** Cek batas belanja sebelum simpan; bila lewat, tanya dulu (tidak memblokir). */
    fun saveWithBudgetCheck() {
        if (kind != "keluar" || isEditing) {
            doSave()
            return
        }
        scope.launch {
            val month = monthIso(LocalDate.parse(date))
            val budget = vm.repo.db.budgets().one(categoryId, month)
            if (budget == null) {
                doSave()
                return@launch
            }
            val spent = vm.repo.spentForCategory(categoryId, month, settings.activeSpace)
            val carried = vm.repo.carriedInFor(categoryId, month, settings.activeSpace)
            val remaining = budgetRemaining(budget.limitAmount, spent, carried)
            if (amount > remaining) {
                overBudget = Triple(categoryId, budget.limitAmount + carried, spent + amount)
                pendingSave = { doSave() }
            } else {
                doSave()
            }
        }
    }

    // Edit belum dimuat: skeleton, JANGAN form kosong/default (P0-2).
    if (editId != null && !fieldsReady) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            SpacerH(48)
            CircularProgressIndicator(color = Navy)
            SpacerH(12)
            Text("Memuat catatan…", color = AbuTeks, fontSize = 13.sp)
        }
        return
    }

    LazyColumn(
        modifier = Modifier
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .imePadding()
    ) {
        item {
            Text(
                text = if (isEditing) "Ubah Catatan" else if (kind == "masuk") "Catat Uang Masuk" else "Catat Uang Keluar",
                style = androidx.compose.material3.MaterialTheme.typography.headlineSmall
            )
            SpacerH(12)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for ((k, label) in listOf("masuk" to "Uang Masuk", "keluar" to "Uang Keluar")) {
                    FilterChip(
                        selected = kind == k,
                        onClick = {
                            kind = k
                            // P1-11: ganti jenis SELALU reset kategori ke pertama
                            // dari jenis baru — tambah MAUPUN edit (dulu edit
                            // mempertahankan kategori arah berlawanan).
                            val first = catsForKindFor(kind, categories)
                            categoryId = first
                        },
                        label = { Text(label) },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = BiruMuda, selectedLabelColor = Navy),
                        modifier = Modifier.testTag("chip_jenis_$k")
                    )
                }
            }
            SpacerH(8)
            AmountField(
                value = amount,
                onValueChange = { amount = it; if (it > 0) amountError = null },
                label = "Jumlah",
                error = amountError,
                enabled = !saving,
                modifier = Modifier.testTag("input_jumlah")
            )
            SpacerH(8)
            // Tanggal: label + ikon kalender + tombol "Hari ini" (P1-11).
            Text("Tanggal", fontWeight = FontWeight.Bold)
            SpacerH(4)
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedButton(
                    onClick = { showDatePicker = true },
                    modifier = Modifier.weight(1f).height(48.dp),
                    enabled = !saving
                ) {
                    Icon(Icons.Filled.CalendarMonth, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(dateDisplay(date))
                }
                if (!vm.isToday(date)) {
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = { date = todayIso() },
                        colors = ButtonDefaults.buttonColors(containerColor = Navy),
                        enabled = !saving
                    ) { Text("Hari ini") }
                }
            }
            SpacerH(12)
            Text("Kategori", fontWeight = FontWeight.Bold)
            SpacerH(4)
            OutlinedButton(
                onClick = { categorySearch = ""; showCategoryPicker = true },
                modifier = Modifier.fillMaxWidth().height(52.dp),
                enabled = !saving
            ) {
                if (selectedCategory != null) {
                    CategoryIconChip(selectedCategory.icon, selectedCategory.color, 32)
                    Spacer(Modifier.width(10.dp))
                }
                Text(selectedCategory?.name ?: "Pilih kategori")
            }
            TextButton(
                onClick = { showAddCategory = true },
                enabled = !saving
            ) { Text("+ Tambah kategori") }
            if (showAddCategory) {
                AddCategoryDialog(
                    vm = vm,
                    initialKind = kind,
                    onClose = { showAddCategory = false },
                    onSaved = { newId -> categoryId = newId }
                )
            }
            SpacerH(12)
            Text("Dompet", fontWeight = FontWeight.Bold)
            SpacerH(4)
            if (visibleWallets.isEmpty()) {
                Text("Belum ada dompet di ruang ini. Tambahkan dompet dulu di layar Dompet.", color = Merah, fontSize = 13.sp)
            } else {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(visibleWallets) { w ->
                        FilterChip(
                            selected = walletId == w.id,
                            onClick = { walletId = w.id },
                            label = { Text("${w.nickname} (${formatRupiah(w.balance)})") },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = BiruMuda, selectedLabelColor = Navy)
                        )
                    }
                }
            }
            SpacerH(12)
            OutlinedTextField(
                value = priceItemName, onValueChange = { priceItemName = it },
                label = { Text("Nama barang (boleh kosong, mis. Beras 5 kg)") },
                singleLine = true, modifier = Modifier.fillMaxWidth(), enabled = !saving
            )
            SpacerH(8)
            OutlinedTextField(
                value = note, onValueChange = { note = it },
                label = { Text("Catatan (boleh kosong)") },
                singleLine = true, modifier = Modifier.fillMaxWidth(), enabled = !saving
            )
            SpacerH(16)
            Button(
                onClick = { saveWithBudgetCheck() },
                modifier = Modifier.fillMaxWidth().height(56.dp).testTag("btn_simpan"),
                colors = ButtonDefaults.buttonColors(containerColor = Navy),
                enabled = canSave,
                shape = ButtonShape
            ) {
                if (saving) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), color = androidx.compose.ui.graphics.Color.White)
                    Spacer(Modifier.width(8.dp))
                }
                Text("Simpan", fontSize = 16.sp)
            }
            if (!amountValid) {
                SpacerH(4)
                Text("Isi dulu jumlahnya, harus lebih dari Rp 0.", color = Merah, fontSize = 13.sp)
            }
            SpacerH(8)
            OutlinedButton(
                onClick = onDone,
                modifier = Modifier.fillMaxWidth().height(48.dp),
                enabled = !saving,
                shape = ButtonShape
            ) { Text("Batalkan") }
            if (isEditing) {
                SpacerH(8)
                OutlinedButton(
                    onClick = {
                        scope.launch {
                            val r = vm.repo.duplicateTransaction(editingTx.value!!.id, me?.role ?: "suami")
                            when (r) {
                                is AppRepository.AddResult.Ok -> {
                                    vm.showMessage("Sudah dicatat lagi seperti ini (tanggal hari ini).")
                                    onDone()
                                }
                                is AppRepository.AddResult.Error -> vm.showMessage(r.message)
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    enabled = !saving,
                    shape = ButtonShape
                ) { Text("Catat Lagi Seperti Ini") }
                SpacerH(8)
                OutlinedButton(
                    onClick = { showDeleteConfirm = true },
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    enabled = !saving,
                    shape = ButtonShape
                ) { Text("Hapus catatan ini", color = Merah) }
            }
            SpacerH(24)
        }
    }

    if (showCategoryPicker) {
        val query = categorySearch.trim()
        val filteredCategories = catsForKind.filter {
            query.isBlank() || it.name.contains(query, ignoreCase = true)
        }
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
                    if (filteredCategories.isEmpty()) {
                        Text("Kategori tidak ditemukan. Coba kata lain atau tambah kategori baru.")
                    } else {
                        LazyColumn(modifier = Modifier.height(320.dp)) {
                            items(filteredCategories, key = { it.id }) { category ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            categoryId = category.id
                                            showCategoryPicker = false
                                        }
                                        .padding(vertical = 8.dp),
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
            confirmButton = {
                TextButton(onClick = { showCategoryPicker = false }) { Text("Tutup") }
            },
            shape = DialogShape
        )
    }

    if (showDeleteConfirm && isEditing) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Hapus catatan ini?") },
            text = { Text("Catatan ${formatRupiah(amount)} (${byId[categoryId]?.name ?: ""}, ${dateDisplay(date)}) akan dihapus dan saldo dompet disesuaikan. Tidak bisa dikembalikan.") },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        scope.launch {
                            when (val result = vm.repo.deleteTransaction(editingTx.value!!.id)) {
                                is AppRepository.AddResult.Ok -> {
                                    vm.showMessage("Catatan sudah dihapus, saldo dompet disesuaikan.")
                                    onDone()
                                }
                                is AppRepository.AddResult.Error -> vm.showMessage(result.message)
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Merah)
                ) { Text("Hapus") }
            },
            dismissButton = { TextButton(onClick = { showDeleteConfirm = false }) { Text("Batalkan") } },
            shape = DialogShape
        )
    }

    if (showDatePicker) {
        val state = rememberDatePickerState(
            initialSelectedDateMillis = try {
                LocalDate.parse(date).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
            } catch (e: Exception) {
                System.currentTimeMillis()
            }
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let {
                        date = Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()).toLocalDate().toString()
                    }
                    showDatePicker = false
                }) { Text("Pilih") }
            },
            dismissButton = { TextButton(onClick = { showDatePicker = false }) { Text("Batalkan") } },
            shape = DialogShape
        ) {
            DatePicker(state = state)
        }
    }

    // Dialog over-budget: TIDAK memblokir — pengguna boleh simpan saja.
    // P2-18: 3 aksi disusun VERTIKAL (bukan 2 berdampingan di dismissButton —
    // meluber di 360dp). Label "Ambil dari kategori lain" diganti JUJUR:
    // fitur pemindahan batas sungguhan belum ada — yang terjadi adalah simpan
    // saja + atur batas nanti di Batas Belanja (keputusan audit §4 no. 5).
    if (overBudget != null) {
        val (catId, totalLimit, spentAfter) = overBudget!!
        val cat = categories.firstOrNull { it.id == catId }
        AlertDialog(
            onDismissRequest = { overBudget = null },
            title = { Text("Batas ${cat?.name ?: ""} akan terlewati") },
            text = {
                Column {
                    Text("Batas bulan ini ${formatRupiah(totalLimit)}, setelah dicatat terpakai jadi ${formatRupiah(spentAfter)}. Tetap simpan?")
                }
            },
            confirmButton = {
                Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            overBudget = null
                            pendingSave?.invoke()
                            pendingSave = null
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = Navy)
                    ) { Text("Simpan saja") }
                    OutlinedButton(
                        onClick = {
                            overBudget = null
                            pendingSave?.invoke()
                            pendingSave = null
                            vm.showMessage("Tersimpan. Batas kategori lain bisa diubah di layar Batas Belanja.")
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Simpan saja, atur batas nanti") }
                    OutlinedButton(
                        onClick = {
                            overBudget = null
                            val month = monthIso(LocalDate.parse(date))
                            scope.launch {
                                val existing = vm.repo.db.budgets().one(catId, month)
                                if (existing != null) {
                                    vm.repo.setBudget(existing.copy(limitAmount = spentAfter))
                                }
                            }
                            pendingSave?.invoke()
                            pendingSave = null
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Naikkan batas bulan ini") }
                }
            },
            dismissButton = { TextButton(onClick = { overBudget = null }) { Text("Batalkan") } },
            shape = DialogShape
        )
    }
}

/** Kategori pertama dari satu jenis (pemilih berkelompok) — dipakai saat ganti jenis. */
private fun catsForKindFor(kind: String, categories: List<id.catatan.keuangan.data.Category>): Long {
    val ordered = broadCategoriesForPicker(categories, kind)
    return ordered.firstOrNull()?.id ?: if (kind == "masuk") 11L else 1L
}
