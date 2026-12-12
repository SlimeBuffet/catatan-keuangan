package id.catatan.keuangan.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.catatan.keuangan.data.AppRepository
import id.catatan.keuangan.data.Bill
import id.catatan.keuangan.data.BillPresets
import id.catatan.keuangan.data.Debt
import id.catatan.keuangan.data.Wish
import id.catatan.keuangan.util.dateDisplay
import id.catatan.keuangan.util.formatRupiah
import id.catatan.keuangan.util.monthIso
import id.catatan.keuangan.util.todayIso
import kotlinx.coroutines.launch
import java.time.LocalDate

// ---------------------------------------------------------------------------
// Tagihan Bulanan
// ---------------------------------------------------------------------------

@Composable
fun TagihanScreen(vm: AppViewModel) {
    val billsOrNull by vm.repo.billsFlow.collectAsStateWithLifecycle(initialValue = null)
    val bills = billsOrNull ?: emptyList()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val wallets by vm.wallets.collectAsStateWithLifecycle()
    val me by vm.me.collectAsStateWithLifecycle()
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val month = monthIso()
    val today = LocalDate.now()

    val paid = remember { mutableStateOf<Set<Long>>(emptySet()) }
    LaunchedEffect(month) {
        paid.value = vm.repo.billPaymentsForMonth(month).map { it.billId }.toSet()
    }

    val visible = bills.filter { it.space == settings.activeSpace || (settings.activeSpace == "bersama" && it.space == "bersama") }
    val withStatus = visible.map { it to vm.repo.billStatus(it, paid.value.contains(it.id), today) }
    val order = mapOf(
        AppRepository.BillStatus.TERLEWAT to 0,
        AppRepository.BillStatus.JATUH_TEMPO to 1,
        AppRepository.BillStatus.AKAN_DATANG to 2,
        AppRepository.BillStatus.TERBAYAR to 3,
        AppRepository.BillStatus.NONAKTIF to 4
    )
    val sorted = withStatus.sortedWith(
        compareBy(
            { order[it.second] ?: 3 },
            { it.first.dueDay }
        )
    )
    var showAdd by remember { mutableStateOf(false) }
    var payBill by remember { mutableStateOf<Bill?>(null) }
    var deleteTarget by remember { mutableStateOf<Bill?>(null) }

    LazyColumn(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
        item {
            SpaceSwitcher(
                activeSpace = settings.activeSpace, mode = settings.mode,
                bersamaActive = settings.bersamaActive, myRole = me?.role ?: "suami",
                onSelect = { vm.setActiveSpace(it) }
            )
            Text(
                text = "Tagihan bulan ${id.catatan.keuangan.util.monthName(month)} — diurutkan dari yang paling mendesak.",
                fontSize = 13.sp, color = AbuTeks
            )
            SpacerH(8)
            Button(
                onClick = { showAdd = true },
                modifier = Modifier.fillMaxWidth().height(48.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Navy),
                shape = ButtonShape
            ) {
                Icon(Icons.Filled.Add, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Tambah Tagihan")
            }
            SpacerH(8)
        }
        if (billsOrNull == null) {
            item { LoadingSkeleton(lines = 3) }
        } else if (sorted.isEmpty()) {
            item { EmptyState("Belum ada tagihan. Tambahkan tagihan rutin — mis. PLN, PDAM, atau langganan.") }
        } else {
            items(sorted) { (bill, status) ->
                val daysLeft = bill.dueDay - today.dayOfMonth
                val reminder = when {
                    status == AppRepository.BillStatus.TERLEWAT -> "Sudah lewat ${-daysLeft} hari"
                    status == AppRepository.BillStatus.JATUH_TEMPO -> "Jatuh tempo hari ini"
                    daysLeft == 3 || daysLeft == 1 -> "Jatuh tempo ${if (daysLeft == 1) "besok" else "3 hari lagi"} — ingat bayar"
                    daysLeft > 0 -> "Jatuh tempo ${daysLeft} hari lagi (tgl ${bill.dueDay})"
                    else -> "Tanggal ${bill.dueDay} tiap bulan"
                }
                Card(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    colors = CardDefaults.cardColors(containerColor = androidx.compose.material3.MaterialTheme.colorScheme.surface)
                ) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        BrandLogoOrChip(BillPresets.labelFor(bill.presetKey), bill.presetKey, bill.color)
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(bill.name, fontWeight = FontWeight.Bold, maxLines = 1)
                            Text(
                                text = "${formatRupiah(bill.amount)} • $reminder",
                                fontSize = 12.sp, color = AbuTeks
                            )
                            Text(
                                text = vm.repo.billStatusLabel(status),
                                fontSize = 12.sp,
                                color = when (status) {
                                    AppRepository.BillStatus.TERLEWAT -> Merah
                                    AppRepository.BillStatus.JATUH_TEMPO -> Merah
                                    AppRepository.BillStatus.TERBAYAR -> Navy
                                    else -> AbuTeks
                                },
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            if (status == AppRepository.BillStatus.TERBAYAR) {
                                TextButton(onClick = {
                                    scope.launch {
                                        when (val result = vm.repo.unpayBill(bill.id, month)) {
                                            is AppRepository.AddResult.Ok -> paid.value = paid.value - bill.id
                                            is AppRepository.AddResult.Error -> vm.showMessage(result.message)
                                        }
                                    }
                                }) { Text("Batal lunas", fontSize = 14.sp) }
                            } else {
                                Button(
                                    onClick = { payBill = bill },
                                    colors = ButtonDefaults.buttonColors(containerColor = Navy)
                                ) { Text("Bayar", fontSize = 13.sp) }
                            }
                            IconButton(onClick = { deleteTarget = bill }) {
                                Icon(Icons.Filled.Delete, contentDescription = "Hapus tagihan ${bill.name}")
                            }
                        }
                    }
                }
            }
        }
        item { SpacerH(24) }
    }

    if (showAdd) {
        BillFormDialog(vm = vm, onClose = { showAdd = false })
    }
    // P1-3: hapus tagihan harus dikonfirmasi.
    if (deleteTarget != null) {
        val bill = deleteTarget!!
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("Hapus tagihan \"${bill.name}\"?") },
            text = { Text("Tagihan ${formatRupiah(bill.amount)} tiap tanggal ${bill.dueDay} akan dihapus. Riwayat pembayaran yang sudah tercatat tidak berubah.") },
            confirmButton = {
                Button(
                    onClick = {
                        deleteTarget = null
                        scope.launch { vm.repo.deleteBill(bill.id) }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Merah)
                ) { Text("Hapus") }
            },
            dismissButton = { TextButton(onClick = { deleteTarget = null }) { Text("Batalkan") } },
            shape = DialogShape
        )
    }
    if (payBill != null) {
        val bill = payBill!!
        var walletId by remember { mutableStateOf<Long?>(wallets.filter { it.space == settings.activeSpace }.firstOrNull()?.id) }
        var payError by remember { mutableStateOf<String?>(null) }
        var paying by remember { mutableStateOf(false) }
        val selectedWallet = wallets.firstOrNull { it.id == walletId }
        val insufficient = selectedWallet != null && selectedWallet.balance < bill.amount
        AlertDialog(
            onDismissRequest = { payBill = null },
            title = { Text("Bayar ${bill.name}") },
            text = {
                Column {
                    Text("Jumlah: ${formatRupiah(bill.amount)}", fontWeight = FontWeight.Bold)
                    Text("Dibayar dari dompet mana?", fontSize = 13.sp, color = AbuTeks)
                    SpacerH(8)
                    val visibleWallets = wallets.filter { it.space == settings.activeSpace }
                    // P2-9: dulu daftar dompet tinggi tetap 180dp di dalam
                    // dialog — sekarang chip LazyRow fleksibel.
                    androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(visibleWallets) { w ->
                            FilterChip(
                                selected = walletId == w.id,
                                onClick = { walletId = w.id; payError = null },
                                label = { Text("${w.nickname} (${formatRupiah(w.balance)})") },
                                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = BiruMuda, selectedLabelColor = Navy)
                            )
                        }
                    }
                    if (insufficient) {
                        SpacerH(8)
                        Text(
                            "Saldo ${selectedWallet!!.nickname} hanya ${formatRupiah(selectedWallet.balance)} — kurang ${formatRupiah(bill.amount - selectedWallet.balance)} untuk membayar tagihan ini.",
                            color = Merah, fontSize = 13.sp
                        )
                    }
                    if (payError != null) {
                        SpacerH(8)
                        Text(payError!!, color = Merah, fontSize = 13.sp)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val wid = walletId
                        if (wid == null) {
                            payError = "Pilih dompet dulu."
                            return@Button
                        }
                        if (insufficient) return@Button
                        paying = true
                        scope.launch {
                            val r = vm.repo.payBill(bill, wid, me?.role ?: "suami", month)
                            paying = false
                            when (r) {
                                is AppRepository.AddResult.Ok -> {
                                    paid.value = paid.value + bill.id
                                    vm.showMessage("${bill.name} sudah dibayar.")
                                    payBill = null
                                }
                                is AppRepository.AddResult.Error -> payError = r.message
                            }
                        }
                    },
                    enabled = !paying && walletId != null && !insufficient,
                    colors = ButtonDefaults.buttonColors(containerColor = Navy)
                ) {
                    if (paying) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), color = androidx.compose.ui.graphics.Color.White)
                        Spacer(Modifier.width(8.dp))
                    }
                    Text("Bayar sekarang")
                }
            },
            dismissButton = { TextButton(onClick = { payBill = null }) { Text("Batalkan") } },
            shape = DialogShape
        )
    }
}

@Composable
fun BillFormDialog(vm: AppViewModel, onClose: () -> Unit) {
    val settings by vm.settings.collectAsStateWithLifecycle()
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    var presetKey by remember { mutableStateOf("pln") }
    var customName by remember { mutableStateOf("") }
    var amount by remember { mutableLongStateOf(0L) }
    var amountError by remember { mutableStateOf<String?>(null) }
    var dueDay by remember { mutableIntStateOf(1) }
    var isSubscription by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onClose,
        title = { Text("Tambah Tagihan") },
        text = {
            Column {
                Text("Jenis tagihan", fontWeight = FontWeight.Bold)
                SpacerH(4)
                androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(BillPresets.all) { p ->
                        FilterChip(
                            selected = presetKey == p.key, onClick = { presetKey = p.key },
                            label = { Text(p.label) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = BiruMuda, selectedLabelColor = Navy)
                        )
                    }
                }
                if (presetKey == "lainnya") {
                    SpacerH(8)
                    OutlinedTextField(
                        value = customName, onValueChange = { customName = it },
                        label = { Text("Nama tagihan") }, singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                SpacerH(8)
                AmountField(
                    value = amount,
                    onValueChange = { amount = it; if (it > 0) amountError = null },
                    label = "Jumlah tiap bulan",
                    error = amountError
                )
                SpacerH(8)
                OutlinedTextField(
                    value = dueDay.toString(),
                    onValueChange = { dueDay = it.filter { c -> c.isDigit() }.toIntOrNull()?.coerceIn(1, 31) ?: 1 },
                    label = { Text("Jatuh tempo tanggal (1–31)") },
                    singleLine = true, modifier = Modifier.fillMaxWidth(),
                    // P1-13: catatan jelas + validasi inline, bukan angka
                    // bebas tanpa penjelasan.
                    supportingText = { Text("Tanggal tagihan jatuh tempo tiap bulan. Kalau bulan itu tanggalnya tidak ada (mis. 31 di Februari), tagihan dianggap jatuh tempo di akhir bulan.") }
                )
                SpacerH(8)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    androidx.compose.material3.Checkbox(
                        checked = isSubscription,
                        onCheckedChange = { isSubscription = it }
                    )
                    Text("Langganan (otomatis tiap bulan)")
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (amount <= 0) {
                        amountError = "Isi dulu jumlah tagihannya, harus lebih dari Rp 0."
                        return@Button
                    }
                    val name = if (presetKey == "lainnya") customName.ifBlank { "Tagihan Lainnya" } else BillPresets.labelFor(presetKey)
                    scope.launch {
                        vm.repo.addBill(
                            Bill(
                                name = name, amount = amount, dueDay = dueDay,
                                space = settings.activeSpace, categoryId = 5L,
                                color = BillPresets.colorFor(presetKey), icon = "receipt",
                                isSubscription = isSubscription, presetKey = presetKey, reminderDays = 3
                            )
                        )
                    }
                    onClose()
                },
                enabled = amount > 0,
                colors = ButtonDefaults.buttonColors(containerColor = Navy)
            ) { Text("Simpan") }
        },
        dismissButton = { TextButton(onClick = onClose) { Text("Batalkan") } },
        shape = DialogShape
    )
}

// ---------------------------------------------------------------------------
// Cita-cita
// ---------------------------------------------------------------------------

@Composable
fun CitaCitaScreen(vm: AppViewModel) {
    val wishesOrNull by vm.repo.wishesFlow.collectAsStateWithLifecycle(initialValue = null)
    val wishes = wishesOrNull ?: emptyList()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val wallets by vm.wallets.collectAsStateWithLifecycle()
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    var showAdd by remember { mutableStateOf(false) }
    var depositWish by remember { mutableStateOf<Wish?>(null) }
    var deleteTarget by remember { mutableStateOf<Wish?>(null) }
    val savedMap = remember { mutableStateOf<Map<Long, Long>>(emptyMap()) }
    LaunchedEffect(wishes) {
        val m = mutableMapOf<Long, Long>()
        for (w in wishes) m[w.id] = vm.repo.savedForWish(w.id)
        savedMap.value = m
    }
    val visible = wishes.filter { it.space == settings.activeSpace }

    LazyColumn(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
        item {
            SpaceSwitcher(
                activeSpace = settings.activeSpace, mode = settings.mode,
                bersamaActive = settings.bersamaActive, myRole = vm.me.collectAsStateWithLifecycle().value?.role ?: "suami",
                onSelect = { vm.setActiveSpace(it) }
            )
            Button(
                onClick = { showAdd = true },
                modifier = Modifier.fillMaxWidth().height(48.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Navy),
                shape = ButtonShape
            ) {
                Icon(Icons.Filled.Add, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Tambah Cita-cita")
            }
            SpacerH(8)
        }
        if (wishesOrNull == null) {
            item { LoadingSkeleton(lines = 2) }
        } else if (visible.isEmpty()) {
            item { EmptyState("Belum ada cita-cita. Mis. beli motor, umroh, atau dana darurat.") }
        } else {
            items(visible) { wish ->
                val saved = savedMap.value[wish.id] ?: 0L
                val pct = if (wish.targetAmount > 0) (saved.toFloat() / wish.targetAmount.toFloat()).coerceIn(0f, 1f) else 0f
                Card(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    colors = CardDefaults.cardColors(containerColor = androidx.compose.material3.MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            BrandInitialChip(wish.name, wish.color)
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(wish.name, fontWeight = FontWeight.Bold, fontFamily = appFontFamily())
                                Text(
                                    text = "Target ${formatRupiah(wish.targetAmount)}" +
                                        (wish.deadline?.let { " • sampai ${dateDisplay(it)}" } ?: ""),
                                    fontSize = 12.sp, color = AbuTeks
                                )
                            }
                            if (wish.achieved) {
                                // "Tercapai" dengan ikon centang + latar hijau muda.
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .background(BiruMuda, androidx.compose.foundation.shape.RoundedCornerShape(12.dp))
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = Navy, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Tercapai", color = Navy, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                }
                            }
                        }
                        SpacerH(8)
                        LinearProgressIndicator(progress = { pct }, modifier = Modifier.fillMaxWidth().height(8.dp), color = Navy)
                        SpacerH(4)
                        Text("Terkumpul ${formatRupiah(saved)} dari ${formatRupiah(wish.targetAmount)} (${(pct * 100).toInt()}%)", fontSize = 13.sp)
                        // Kurang berapa lagi sampai target.
                        val remaining = (wish.targetAmount - saved).coerceAtLeast(0)
                        Text(
                            text = if (remaining > 0) "Kurang ${formatRupiah(remaining)} lagi." else "Target tercapai!",
                            fontSize = 13.sp,
                            color = if (remaining > 0) AbuTeks else Navy,
                            fontWeight = if (remaining > 0) FontWeight.Normal else FontWeight.Bold
                        )
                        SpacerH(8)
                        // Aksi dua baris: Setor + Tandai, lalu Hapus.
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { depositWish = wish },
                                colors = ButtonDefaults.buttonColors(containerColor = Navy),
                                modifier = Modifier.weight(1f).height(48.dp),
                                shape = ButtonShape
                            ) { Text("Setor", fontSize = 14.sp) }
                            OutlinedButton(
                                onClick = {
                                    scope.launch { vm.repo.updateWish(wish.copy(achieved = !wish.achieved)) }
                                },
                                modifier = Modifier.weight(1f).height(48.dp),
                                shape = ButtonShape
                            ) { Text(if (wish.achieved) "Batalkan tercapai" else "Tandai Tercapai", fontSize = 14.sp) }
                        }
                        SpacerH(8)
                        OutlinedButton(
                            onClick = { deleteTarget = wish },
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                            shape = ButtonShape
                        ) { Text("Hapus cita-cita", color = Merah, fontSize = 14.sp) }
                    }
                }
            }
        }
        item { SpacerH(24) }
    }

    if (showAdd) {
        var name by remember { mutableStateOf("") }
        var target by remember { mutableLongStateOf(0L) }
        var owner by remember { mutableStateOf("bersama") }
        var addError by remember { mutableStateOf<String?>(null) }
        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text("Tambah Cita-cita") },
            text = {
                Column {
                    OutlinedTextField(
                        value = name, onValueChange = { name = it },
                        label = { Text("Nama cita-cita (mis. Beli Motor)") },
                        singleLine = true, modifier = Modifier.fillMaxWidth(),
                        isError = addError != null
                    )
                    SpacerH(8)
                    AmountField(
                        value = target,
                        onValueChange = { target = it; if (it > 0) addError = null },
                        label = "Target uang",
                        error = if (target <= 0 && addError != null) addError else null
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
                    if (addError != null) {
                        SpacerH(8)
                        Text(addError!!, color = Merah, fontSize = 13.sp)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (name.isBlank()) { addError = "Isi dulu nama cita-citanya."; return@Button }
                        if (target <= 0) { addError = "Isi dulu target uangnya, harus lebih dari Rp 0."; return@Button }
                        scope.launch {
                            vm.repo.addWish(
                                Wish(name = name, targetAmount = target, owner = owner, space = settings.activeSpace)
                            )
                        }
                        showAdd = false
                    },
                    enabled = name.isNotBlank() && target > 0,
                    colors = ButtonDefaults.buttonColors(containerColor = Navy)
                ) { Text("Simpan") }
            },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text("Batalkan") } },
            shape = DialogShape
        )
    }
    // P1-3: hapus cita-cita dikonfirmasi + menyebut uang yang sudah terkumpul.
    if (deleteTarget != null) {
        val wish = deleteTarget!!
        val saved = savedMap.value[wish.id] ?: 0L
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("Hapus cita-cita \"${wish.name}\"?") },
            text = { Text("Cita-cita ini akan dihapus. Uang yang sudah terkumpul ${formatRupiah(saved)} tetap di dompet — hanya targetnya yang hilang.") },
            confirmButton = {
                Button(
                    onClick = {
                        deleteTarget = null
                        scope.launch {
                            when (val result = vm.repo.deleteWish(wish.id)) {
                                is AppRepository.AddResult.Ok -> vm.showMessage("Cita-cita dihapus dan seluruh setoran dikembalikan ke dompet asal.")
                                is AppRepository.AddResult.Error -> vm.showMessage(result.message)
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Merah)
                ) { Text("Hapus") }
            },
            dismissButton = { TextButton(onClick = { deleteTarget = null }) { Text("Batalkan") } },
            shape = DialogShape
        )
    }
    if (depositWish != null) {
        val wish = depositWish!!
        var walletId by remember { mutableStateOf<Long?>(wallets.filter { it.space == settings.activeSpace }.firstOrNull()?.id) }
        var amount by remember { mutableLongStateOf(0L) }
        var depositError by remember { mutableStateOf<String?>(null) }
        val selectedWallet = wallets.firstOrNull { it.id == walletId }
        val insufficient = selectedWallet != null && amount > selectedWallet.balance
        AlertDialog(
            onDismissRequest = { depositWish = null },
            title = { Text("Setor ke ${wish.name}") },
            text = {
                Column {
                    Text("Setoran ini mengurangi saldo dompet, tapi BUKAN Uang Keluar.", fontSize = 13.sp, color = AbuTeks)
                    SpacerH(8)
                    val visibleWallets = wallets.filter { it.space == settings.activeSpace }
                    // P2-9: dulu daftar dompet tinggi tetap 150dp — chip LazyRow.
                    androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(visibleWallets) { w ->
                            FilterChip(
                                selected = walletId == w.id, onClick = { walletId = w.id },
                                label = { Text("${w.nickname} (${formatRupiah(w.balance)})") },
                                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = BiruMuda, selectedLabelColor = Navy)
                            )
                        }
                    }
                    SpacerH(8)
                    AmountField(
                        value = amount,
                        onValueChange = { amount = it; if (it > 0) depositError = null },
                        label = "Jumlah setor",
                        error = when {
                            amount <= 0 && depositError != null -> depositError
                            insufficient -> "Saldo ${selectedWallet!!.nickname} hanya ${formatRupiah(selectedWallet.balance)} — kurang dari jumlah setor ini."
                            else -> null
                        }
                    )
                    if (depositError != null && amount > 0 && !insufficient) {
                        SpacerH(4)
                        Text(depositError!!, color = Merah, fontSize = 13.sp)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val wid = walletId
                        if (wid == null) { depositError = "Pilih dompet dulu."; return@Button }
                        if (amount <= 0) { depositError = "Isi dulu jumlah setornya, harus lebih dari Rp 0."; return@Button }
                        if (insufficient) return@Button
                        scope.launch {
                            val r = vm.repo.depositToWish(wish.id, wid, amount)
                            when (r) {
                                is AppRepository.AddResult.Ok -> {
                                    savedMap.value = savedMap.value + (wish.id to ((savedMap.value[wish.id] ?: 0L) + amount))
                                    vm.showMessage("Setoran sudah masuk ke ${wish.name}.")
                                    depositWish = null
                                }
                                is AppRepository.AddResult.Error -> depositError = r.message
                            }
                        }
                    },
                    enabled = amount > 0 && walletId != null && !insufficient,
                    colors = ButtonDefaults.buttonColors(containerColor = Navy)
                ) { Text("Setor") }
            },
            dismissButton = { TextButton(onClick = { depositWish = null }) { Text("Batalkan") } },
            shape = DialogShape
        )
    }
}

// ---------------------------------------------------------------------------
// Utang & Pinjaman
// ---------------------------------------------------------------------------

@Composable
fun UtangScreen(vm: AppViewModel) {
    val debtsOrNull by vm.repo.debtsFlow.collectAsStateWithLifecycle(initialValue = null)
    val debts = debtsOrNull ?: emptyList()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val wallets by vm.wallets.collectAsStateWithLifecycle()
    val me by vm.me.collectAsStateWithLifecycle()
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    var showAdd by remember { mutableStateOf(false) }
    var payDebt by remember { mutableStateOf<Debt?>(null) }
    var deleteTarget by remember { mutableStateOf<Debt?>(null) }

    val visible = debts.filter { it.space == settings.activeSpace }
    // Belum lunas & lewat jatuh tempo di atas, lunas di bawah
    val sorted = visible.sortedWith(
        compareBy(
            { it.paidAmount >= it.amount },
            { it.dueDate ?: "9999-12-31" }
        )
    )
    // Ringkasan total yang masih berjalan.
    val totalUtangSisa = visible.filter { it.kind == "utang" }.sumOf { (it.amount - it.paidAmount).coerceAtLeast(0) }
    val totalPiutangSisa = visible.filter { it.kind == "piutang" }.sumOf { (it.amount - it.paidAmount).coerceAtLeast(0) }

    LazyColumn(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
        item {
            SpaceSwitcher(
                activeSpace = settings.activeSpace, mode = settings.mode,
                bersamaActive = settings.bersamaActive, myRole = me?.role ?: "suami",
                onSelect = { vm.setActiveSpace(it) }
            )
            // Ringkasan: berapa utang & piutang yang masih berjalan.
            Text(
                text = "Masih berjalan — Utang: ${formatRupiah(totalUtangSisa)} • Piutang (dipinjami): ${formatRupiah(totalPiutangSisa)}",
                fontSize = 13.sp, color = AbuTeks
            )
            SpacerH(8)
            Button(
                onClick = { showAdd = true },
                modifier = Modifier.fillMaxWidth().height(48.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Navy),
                shape = ButtonShape
            ) {
                Icon(Icons.Filled.Add, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Catat Utang / Pinjaman")
            }
            SpacerH(8)
        }
        if (debtsOrNull == null) {
            item { LoadingSkeleton(lines = 2) }
        } else if (sorted.isEmpty()) {
            item { EmptyState("Belum ada utang atau pinjaman.") }
        } else {
            items(sorted) { debt ->
                val remaining = debt.amount - debt.paidAmount
                val done = remaining <= 0
                val overdue = !done && debt.dueDate != null && debt.dueDate < todayIso()
                Card(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    colors = CardDefaults.cardColors(containerColor = androidx.compose.material3.MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${if (debt.kind == "utang") "Utang ke" else "Pinjaman ke"} ${debt.personName}",
                                    fontWeight = FontWeight.Bold, fontFamily = appFontFamily()
                                )
                                Text(
                                    text = "Total ${formatRupiah(debt.amount)} • Sudah dibayar ${formatRupiah(debt.paidAmount)} • Sisa ${formatRupiah(remaining)}",
                                    fontSize = 12.sp, color = AbuTeks
                                )
                                debt.dueDate?.let {
                                    Text(
                                        text = "Jatuh tempo ${dateDisplay(it)}" + if (overdue) " — sudah lewat" else "",
                                        fontSize = 12.sp,
                                        color = if (overdue) Merah else AbuTeks,
                                        fontWeight = if (overdue) FontWeight.Bold else FontWeight.Normal
                                    )
                                }
                                if (debt.note.isNotBlank()) Text(debt.note, fontSize = 12.sp, color = AbuTeks)
                            }
                            if (done) {
                                Text("Lunas", color = Navy, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }
                        }
                        if (!done) {
                            SpacerH(8)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { payDebt = debt },
                                    colors = ButtonDefaults.buttonColors(containerColor = Navy),
                                    modifier = Modifier.weight(1f).height(48.dp),
                                    shape = ButtonShape
                                ) { Text("Catat Pembayaran", fontSize = 14.sp) }
                                OutlinedButton(
                                    onClick = { deleteTarget = debt },
                                    modifier = Modifier.weight(1f).height(48.dp),
                                    shape = ButtonShape
                                ) { Text("Hapus", color = Merah, fontSize = 14.sp) }
                            }
                        }
                    }
                }
            }
        }
        item { SpacerH(24) }
    }

    // P1-3: hapus utang/piutang dikonfirmasi.
    if (deleteTarget != null) {
        val debt = deleteTarget!!
        val remaining = (debt.amount - debt.paidAmount).coerceAtLeast(0)
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("Hapus ${if (debt.kind == "utang") "utang ke" else "pinjaman ke"} ${debt.personName}?") },
            text = { Text("Catatan ini akan dihapus. Sisa ${formatRupiah(remaining)} ikut hilang dari ringkasan — riwayat pembayaran yang sudah dicatat sebagai transaksi tidak berubah.") },
            confirmButton = {
                Button(
                    onClick = {
                        deleteTarget = null
                        scope.launch { vm.repo.deleteDebt(debt.id) }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Merah)
                ) { Text("Hapus") }
            },
            dismissButton = { TextButton(onClick = { deleteTarget = null }) { Text("Batalkan") } },
            shape = DialogShape
        )
    }

    if (showAdd) {
        var kind by remember { mutableStateOf("utang") }
        var person by remember { mutableStateOf("") }
        var amount by remember { mutableLongStateOf(0L) }
        var dueDate by remember { mutableStateOf("") }
        var note by remember { mutableStateOf("") }
        var addError by remember { mutableStateOf<String?>(null) }
        var showDatePicker by remember { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text("Catat Utang / Pinjaman") },
            text = {
                Column {
                    // P0-4: baris chip jenis utang meluber di 360dp.
                    androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                for ((k, label) in listOf("utang" to "Utang (saya berutang)", "piutang" to "Pinjaman (saya meminjami)")) {
                                    FilterChip(
                                        selected = kind == k, onClick = { kind = k }, label = { Text(label) },
                                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = BiruMuda, selectedLabelColor = Navy)
                                    )
                                }
                            }
                        }
                    }
                    SpacerH(8)
                    OutlinedTextField(
                        value = person, onValueChange = { person = it },
                        label = { Text("Nama orang") }, singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        isError = addError != null && person.isBlank()
                    )
                    SpacerH(8)
                    AmountField(
                        value = amount,
                        onValueChange = { amount = it; if (it > 0) addError = null },
                        label = "Jumlah",
                        error = if (amount <= 0 && addError != null) addError else null
                    )
                    SpacerH(8)
                    // P1-13: jatuh tempo dipilih dari kalender, bukan ketik bebas.
                    Text("Jatuh tempo (boleh kosong)", fontWeight = FontWeight.Bold)
                    SpacerH(4)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedButton(
                            onClick = { showDatePicker = true },
                            modifier = Modifier.weight(1f).height(48.dp),
                            shape = ButtonShape
                        ) {
                            Icon(Icons.Filled.CalendarMonth, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(if (dueDate.isBlank()) "Pilih tanggal" else dateDisplay(dueDate))
                        }
                        if (dueDate.isNotBlank()) {
                            Spacer(Modifier.width(8.dp))
                            TextButton(onClick = { dueDate = "" }) { Text("Kosongkan") }
                        }
                    }
                    SpacerH(8)
                    OutlinedTextField(
                        value = note, onValueChange = { note = it },
                        label = { Text("Catatan (boleh kosong)") }, singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (addError != null) {
                        SpacerH(8)
                        Text(addError!!, color = Merah, fontSize = 13.sp)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (person.isBlank()) { addError = "Isi dulu nama orangnya."; return@Button }
                        if (amount <= 0) { addError = "Isi dulu jumlahnya, harus lebih dari Rp 0."; return@Button }
                        scope.launch {
                            vm.repo.addDebt(
                                Debt(
                                    kind = kind, personName = person, amount = amount,
                                    dueDate = dueDate.ifBlank { null }, note = note,
                                    space = settings.activeSpace
                                )
                            )
                        }
                        showAdd = false
                    },
                    enabled = person.isNotBlank() && amount > 0,
                    colors = ButtonDefaults.buttonColors(containerColor = Navy)
                ) { Text("Simpan") }
            },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text("Batalkan") } },
            shape = DialogShape
        )
        if (showDatePicker) {
            val state = androidx.compose.material3.rememberDatePickerState(
                initialSelectedDateMillis = try {
                    LocalDate.parse(dueDate.ifBlank { todayIso() }).atStartOfDay(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()
                } catch (e: Exception) {
                    System.currentTimeMillis()
                }
            )
            androidx.compose.material3.DatePickerDialog(
                onDismissRequest = { showDatePicker = false },
                confirmButton = {
                    TextButton(onClick = {
                        state.selectedDateMillis?.let {
                            dueDate = java.time.Instant.ofEpochMilli(it).atZone(java.time.ZoneId.systemDefault()).toLocalDate().toString()
                        }
                        showDatePicker = false
                    }) { Text("Pilih") }
                },
                dismissButton = { TextButton(onClick = { showDatePicker = false }) { Text("Batalkan") } },
                shape = DialogShape
            ) {
                androidx.compose.material3.DatePicker(state = state)
            }
        }
    }
    if (payDebt != null) {
        val debt = payDebt!!
        val remaining = debt.amount - debt.paidAmount
        var amount by remember { mutableLongStateOf(0L) }
        var useWallet by remember { mutableStateOf(true) }
        var walletId by remember { mutableStateOf<Long?>(wallets.filter { it.space == settings.activeSpace }.firstOrNull()?.id) }
        var payError by remember { mutableStateOf<String?>(null) }
        val selectedWallet = wallets.firstOrNull { it.id == walletId }
        val overRemaining = amount > remaining
        val insufficient = useWallet && selectedWallet != null && amount > selectedWallet.balance
        AlertDialog(
            onDismissRequest = { payDebt = null },
            title = { Text("Catat Pembayaran") },
            text = {
                Column {
                    Text("Sisa ${if (debt.kind == "utang") "utang" else "pinjaman"}: ${formatRupiah(remaining)}", fontWeight = FontWeight.Bold)
                    SpacerH(8)
                    AmountField(
                        value = amount,
                        onValueChange = { amount = it; if (it > 0) payError = null },
                        label = "Jumlah dibayar",
                        error = when {
                            overRemaining -> "Jumlahnya melebihi sisa ${formatRupiah(remaining)}."
                            insufficient -> "Saldo ${selectedWallet!!.nickname} hanya ${formatRupiah(selectedWallet.balance)}."
                            amount <= 0 && payError != null -> payError
                            else -> null
                        }
                    )
                    SpacerH(8)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        androidx.compose.material3.Checkbox(checked = useWallet, onCheckedChange = { useWallet = it })
                        Text("Ambil dari dompet (dicatat sebagai ${if (debt.kind == "utang") "Uang Keluar" else "Uang Masuk"})")
                    }
                    if (useWallet) {
                        val visibleWallets = wallets.filter { it.space == settings.activeSpace }
                        androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(visibleWallets) { w ->
                                FilterChip(
                                    selected = walletId == w.id, onClick = { walletId = w.id },
                                    label = { Text("${w.nickname} (${formatRupiah(w.balance)})") },
                                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = BiruMuda, selectedLabelColor = Navy)
                                )
                            }
                        }
                    }
                    if (payError != null && amount > 0 && !overRemaining && !insufficient) {
                        SpacerH(4)
                        Text(payError!!, color = Merah, fontSize = 13.sp)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (amount <= 0) { payError = "Isi dulu jumlah dibayarnya, harus lebih dari Rp 0."; return@Button }
                        if (overRemaining || insufficient) return@Button
                        scope.launch {
                            val r = vm.repo.payDebt(
                                debtId = debt.id, amount = amount,
                                walletId = if (useWallet) walletId else null,
                                enteredBy = me?.role ?: "suami", space = settings.activeSpace
                            )
                            when (r) {
                                is AppRepository.AddResult.Ok -> {
                                    vm.showMessage("Pembayaran sudah dicatat.")
                                    payDebt = null
                                }
                                is AppRepository.AddResult.Error -> payError = r.message
                            }
                        }
                    },
                    enabled = amount > 0 && !overRemaining && !insufficient,
                    colors = ButtonDefaults.buttonColors(containerColor = Navy)
                ) { Text("Simpan") }
            },
            dismissButton = { TextButton(onClick = { payDebt = null }) { Text("Batalkan") } },
            shape = DialogShape
        )
    }
}
