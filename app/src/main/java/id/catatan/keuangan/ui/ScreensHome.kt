package id.catatan.keuangan.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.catatan.keuangan.data.Holidays
import id.catatan.keuangan.data.Transaction
import id.catatan.keuangan.util.dateDisplay
import id.catatan.keuangan.util.formatRupiah
import id.catatan.keuangan.util.formatRupiahCompact
import id.catatan.keuangan.util.monthIso
import id.catatan.keuangan.util.monthName
import id.catatan.keuangan.util.todayIso
import java.time.LocalDate
import java.time.YearMonth

// ---------------------------------------------------------------------------
// Beranda
// ---------------------------------------------------------------------------

@Composable
fun BerandaScreen(vm: AppViewModel, onNavigate: (String) -> Unit) {
    val settings by vm.settings.collectAsStateWithLifecycle()
    val txs by vm.visibleTransactions.collectAsStateWithLifecycle()
    val wallets by vm.visibleWallets.collectAsStateWithLifecycle()
    val allWallets by vm.wallets.collectAsStateWithLifecycle()
    val categories by vm.categories.collectAsStateWithLifecycle()
    val me by vm.me.collectAsStateWithLifecycle()

    val month = monthIso()
    val monthTxs = txs.filter { it.date.startsWith(month) }
    val masuk = monthTxs.filter { it.kind == "masuk" }.sumOf { it.amount }
    val keluar = monthTxs.filter { it.kind == "keluar" }.sumOf { it.amount }
    val arusKasBersih = masuk - keluar
    val elapsedDays = LocalDate.now().dayOfMonth.coerceAtLeast(1)
    val rataRataBersihHarian = arusKasBersih / elapsedDays
    val totalDompet = wallets.sumOf { it.balance }

    LazyColumn(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
        item {
            SpaceSwitcher(
                activeSpace = settings.activeSpace, mode = settings.mode,
                bersamaActive = settings.bersamaActive, myRole = me?.role ?: "suami",
                onSelect = { vm.setActiveSpace(it) }
            )
            Text(
                text = "Arus kas bersih ${monthName(month)}",
                style = androidx.compose.material3.MaterialTheme.typography.titleMedium
            )
            // P1-10: ukuran huruf adaptif — angka besar tidak terpotong.
            val arusKasText = formatRupiah(arusKasBersih)
            Text(
                text = arusKasText,
                style = androidx.compose.material3.MaterialTheme.typography.displayLarge,
                fontSize = adaptiveMoneyFontSize(arusKasText).sp,
                color = if (arusKasBersih < 0) Merah else Navy,
                maxLines = 1
            )
            SpacerH(4)
            Text(
                text = "Masuk ${formatRupiah(masuk)}  •  Keluar ${formatRupiah(keluar)}",
                fontSize = 14.sp
            )
            Text(
                text = "Rata-rata bersih ${formatRupiah(rataRataBersihHarian)} per hari sejak awal bulan",
                fontSize = 14.sp, color = AbuTeks
            )
            // P2-20: sisa minus dijelaskan — bukan sekadar angka merah.
            if (arusKasBersih < 0) {
                Text(
                    text = "Pengeluaran bulan ini lebih besar daripada pemasukan. Periksa transaksi dan anggaran jika kondisi ini tidak direncanakan.",
                    fontSize = 13.sp, color = Merah
                )
            }
            // Total dompet bisa diketuk → layar Dompet.
            Text(
                text = "Total di semua dompet: ${formatRupiah(totalDompet)} ›",
                fontSize = 12.sp, color = Navy,
                modifier = Modifier.clickable { onNavigate("dompet") }
            )
            SpacerH(12)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(
                    onClick = { vm.openAdd("masuk"); onNavigate("catat") },
                    modifier = Modifier.weight(1f).height(56.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Navy)
                ) { Text("+ Masuk", fontSize = 16.sp) }
                Button(
                    onClick = { vm.openAdd("keluar"); onNavigate("catat") },
                    modifier = Modifier.weight(1f).height(56.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Merah)
                ) { Text("− Keluar", fontSize = 16.sp) }
            }
            SpacerH(8)
            // Pengingat tagihan mendesak (maks 2 baris) — diketuk ke Tagihan.
            BillReminders(vm = vm, maxLines = 2, onNavigate = onNavigate)
            SpacerH(8)
        }
        item { SectionTitle("Terakhir dicatat") }
        if (txs.isEmpty()) {
            item { EmptyState("Belum ada catatan uang. Ketuk + Masuk atau − Keluar untuk mulai mencatat.") }
        } else {
            items(txs.take(5)) { tx ->
                TransactionRow(
                    tx = tx,
                    category = categories.firstOrNull { it.id == tx.categoryId },
                    wallet = allWallets.firstOrNull { it.id == tx.walletId },
                    onClick = { vm.openEdit(tx.id); onNavigate("catat") }
                )
            }
            item {
                OutlinedButton(
                    onClick = { onNavigate("riwayat") },
                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
                ) { Text("Lihat semua riwayat") }
            }
        }
    }
}

@Composable
private fun BillReminders(vm: AppViewModel, maxLines: Int, onNavigate: (String) -> Unit) {
    val bills by vm.repo.billsFlow.collectAsStateWithLifecycle(initialValue = emptyList())
    val settings by vm.settings.collectAsStateWithLifecycle()
    val month = monthIso()
    val today = LocalDate.now()
    // Status dibaca sinkron dari DataStore-free: butuh pembayaran bulan ini
    val paid = remember { mutableStateOf<Set<Long>>(emptySet()) }
    androidx.compose.runtime.LaunchedEffect(month) {
        paid.value = vm.repo.billPaymentsForMonth(month).map { it.billId }.toSet()
    }
    // H-3 / H-1 / hari ini / terlewat — dulu hanya hari ini + terlewat.
    val urgent = bills.filter { it.space == settings.activeSpace || it.space == "bersama" }
        .map { bill ->
            val status = vm.repo.billStatus(bill, paid.value.contains(bill.id), today)
            val daysUntil = bill.dueDay - today.dayOfMonth
            Triple(bill, status, daysUntil)
        }
        .filter { (_, status, daysUntil) ->
            status == id.catatan.keuangan.data.AppRepository.BillStatus.TERLEWAT ||
                status == id.catatan.keuangan.data.AppRepository.BillStatus.JATUH_TEMPO ||
                (status == id.catatan.keuangan.data.AppRepository.BillStatus.AKAN_DATANG && daysUntil in 1..3)
        }
        .sortedBy { it.first.dueDay }
        .take(maxLines)
    if (urgent.isEmpty()) return
    Column {
        for ((bill, status, daysUntil) in urgent) {
            val label = when (status) {
                id.catatan.keuangan.data.AppRepository.BillStatus.TERLEWAT ->
                    "Tagihan ${bill.name} sudah lewat jatuh tempo (${formatRupiah(bill.amount)})"
                id.catatan.keuangan.data.AppRepository.BillStatus.JATUH_TEMPO ->
                    "Tagihan ${bill.name} jatuh tempo hari ini (${formatRupiah(bill.amount)})"
                else -> {
                    val whenText = when (daysUntil) {
                        1 -> "besok"
                        else -> "$daysUntil hari lagi (tanggal ${bill.dueDay})"
                    }
                    "Tagihan ${bill.name} jatuh tempo $whenText (${formatRupiah(bill.amount)})"
                }
            }
            Card(
                modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp).clickable { onNavigate("tagihan") },
                colors = CardDefaults.cardColors(containerColor = MerahMuda)
            ) {
                Text(
                    text = "Perhatian: $label",
                    color = MerahTeks,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(10.dp)
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Riwayat Uang
// ---------------------------------------------------------------------------

@Composable
fun RiwayatScreen(vm: AppViewModel, onNavigate: (String) -> Unit) {
    val txs by vm.visibleTransactions.collectAsStateWithLifecycle()
    val categories by vm.categories.collectAsStateWithLifecycle()
    val wallets by vm.wallets.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    var query by remember { mutableStateOf("") }
    var kindFilter by remember { mutableStateOf("semua") } // semua | masuk | keluar
    var whoFilter by remember { mutableStateOf("semua") } // semua | suami | istri

    val filtersActive = query.isNotBlank() || kindFilter != "semua" || whoFilter != "semua"
    val filtered = txs.filter { tx ->
        (kindFilter == "semua" || tx.kind == kindFilter) &&
            (whoFilter == "semua" || tx.enteredBy == whoFilter) &&
            (query.isBlank() || tx.note.contains(query, ignoreCase = true) ||
                (tx.priceItemName ?: "").contains(query, ignoreCase = true) ||
                (categories.firstOrNull { it.id == tx.categoryId }?.name ?: "").contains(query, ignoreCase = true))
    }
    val grouped = filtered.groupBy { it.date.substring(0, 7) }.toSortedMap(compareByDescending { it })

    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            label = { Text("Cari catatan...") },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
            // P1-12: tombol hapus pencarian.
            trailingIcon = if (query.isNotBlank()) {
                {
                    androidx.compose.material3.IconButton(onClick = { query = "" }) {
                        Icon(Icons.Filled.Close, contentDescription = "Hapus pencarian")
                    }
                }
            } else null,
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        SpacerH(8)
        androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for ((key, label) in listOf("semua" to "Semua", "masuk" to "Masuk", "keluar" to "Keluar")) {
                        FilterChip(
                            selected = kindFilter == key, onClick = { kindFilter = key }, label = { Text(label) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = BiruMuda, selectedLabelColor = Navy)
                        )
                    }
                }
            }
        }
        // P1-12: filter "siapa" hanya masuk akal di mode Bersama.
        if (settings.mode == "bersama") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for ((key, label) in listOf("semua" to "Siapa saja", "suami" to "Suami", "istri" to "Istri")) {
                    FilterChip(
                        selected = whoFilter == key, onClick = { whoFilter = key }, label = { Text(label) },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = BiruMuda, selectedLabelColor = Navy)
                    )
                }
            }
        }
        SpacerH(4)
        // P1-12: jumlah hasil + tombol hapus semua filter.
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${filtered.size} catatan",
                fontSize = 13.sp, color = AbuTeks
            )
            if (filtersActive) {
                TextButton(onClick = { query = ""; kindFilter = "semua"; whoFilter = "semua" }) {
                    Text("Hapus pencarian & filter", fontSize = 13.sp)
                }
            }
        }
        SpacerH(4)
        if (txs.isEmpty()) {
            EmptyState(
                "Belum ada catatan uang di ruang ini.",
                "Catat Uang"
            ) { vm.openAdd("keluar"); onNavigate("catat") }
        } else if (filtered.isEmpty()) {
            EmptyState(
                "Tidak ada catatan yang cocok dengan pencarian/filter ini.",
                "Hapus pencarian & filter"
            ) { query = ""; kindFilter = "semua"; whoFilter = "semua" }
        } else {
            LazyColumn {
                for ((month, monthTxs) in grouped) {
                    val mMasuk = monthTxs.filter { it.kind == "masuk" }.sumOf { it.amount }
                    val mKeluar = monthTxs.filter { it.kind == "keluar" }.sumOf { it.amount }
                    item {
                        Column(modifier = Modifier.padding(vertical = 8.dp)) {
                            Text(
                                text = monthName(month),
                                fontWeight = FontWeight.Bold,
                                fontFamily = appFontFamily()
                            )
                            Text(
                                text = "Masuk ${formatRupiah(mMasuk)} • Keluar ${formatRupiah(mKeluar)} • Sisa ${formatRupiah(mMasuk - mKeluar)}",
                                fontSize = 13.sp, color = AbuTeks
                            )
                        }
                    }
                    items(monthTxs) { tx ->
                        TransactionRow(
                            tx = tx,
                            category = categories.firstOrNull { it.id == tx.categoryId },
                            wallet = wallets.firstOrNull { it.id == tx.walletId },
                            onClick = { vm.openEdit(tx.id); onNavigate("catat") }
                        )
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Kalender
// ---------------------------------------------------------------------------

@Composable
fun KalenderScreen(vm: AppViewModel, onNavigate: (String) -> Unit) {
    val settings by vm.settings.collectAsStateWithLifecycle()
    val txs by vm.visibleTransactions.collectAsStateWithLifecycle()
    val categories by vm.categories.collectAsStateWithLifecycle()
    val wallets by vm.wallets.collectAsStateWithLifecycle()

    var month by remember { mutableStateOf(monthIso()) }
    var selectedDate by remember { mutableStateOf(todayIso()) }

    val ym = YearMonth.parse(month)
    val firstDay = LocalDate.of(ym.year, ym.monthValue, 1)
    // Senin = 1 ... Minggu = 7; grid mulai Senin
    val leadingBlanks = firstDay.dayOfWeek.value - 1
    val daysInMonth = ym.lengthOfMonth()
    val cells: List<LocalDate?> = List(leadingBlanks) { null } +
        (1..daysInMonth).map { LocalDate.of(ym.year, ym.monthValue, it) }

    val monthTxs = txs.filter { it.date.startsWith(month) }
    val netByDay: Map<String, Long> = monthTxs.groupBy { it.date }.mapValues { (_, list) ->
        list.filter { it.kind == "masuk" }.sumOf { it.amount } -
            list.filter { it.kind == "keluar" }.sumOf { it.amount }
    }
    val selectedTxs = txs.filter { it.date == selectedDate }
    val selMasuk = selectedTxs.filter { it.kind == "masuk" }.sumOf { it.amount }
    val selKeluar = selectedTxs.filter { it.kind == "keluar" }.sumOf { it.amount }
    val holiday = Holidays.forDate(selectedDate)
    val monthHolidays = Holidays.forMonth(month)

    LazyColumn(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
        item {
            SpaceSwitcher(
                activeSpace = settings.activeSpace, mode = settings.mode,
                bersamaActive = settings.bersamaActive, myRole = vm.me.collectAsStateWithLifecycle().value?.role ?: "suami",
                onSelect = { vm.setActiveSpace(it) }
            )
            // P1-21: ganti bulan MEMPERTAHANKAN tanggal yang sama (dibatasi
            // akhir bulan baru) — dulu selalu kembali ke tanggal 1.
            MonthStepper(month = month, onMonthChange = { newMonth ->
                month = newMonth
                val day = try {
                    LocalDate.parse(selectedDate).dayOfMonth
                } catch (e: Exception) {
                    1
                }
                val ym2 = YearMonth.parse(newMonth)
                selectedDate = LocalDate.of(ym2.year, ym2.monthValue, minOf(day, ym2.lengthOfMonth())).toString()
            })
            SpacerH(8)
            // Header Sen–Min
            Row(modifier = Modifier.fillMaxWidth()) {
                for ((i, h) in listOf("Sen", "Sel", "Rab", "Kam", "Jum", "Sab", "Min").withIndex()) {
                    Text(
                        text = h,
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Center,
                        fontWeight = FontWeight.Bold,
                        color = if (i == 6) Merah else Tinta,
                        fontSize = 13.sp
                    )
                }
            }
            SpacerH(4)
        }
        item {
            LazyVerticalGrid(
                columns = GridCells.Fixed(7),
                modifier = Modifier.height(((cells.size + 6) / 7 * 64).dp),
                userScrollEnabled = false
            ) {
                items(cells) { date ->
                    if (date == null) {
                        Box(Modifier.size(48.dp))
                    } else {
                        val iso = date.toString()
                        val isSunday = date.dayOfWeek.value == 7
                        val hol = Holidays.forDate(iso)
                        val isRed = isSunday || hol?.kind == Holidays.Kind.LIBUR
                        val isCuti = hol?.kind == Holidays.Kind.CUTI_BERSAMA
                        val net = netByDay[iso]
                        val selected = iso == selectedDate
                        val isToday = iso == todayIso()
                        // Label TalkBack per sel: tanggal + sisa hari itu.
                        val cellDesc = buildString {
                            append(dateDisplay(iso))
                            if (hol != null) append(", ${hol.name}")
                            if (net != null) append(", sisa ${formatRupiah(net)}")
                        }
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .padding(2.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(
                                    when {
                                        selected -> Navy
                                        isToday -> BiruMuda
                                        else -> Color.Transparent
                                    }
                                )
                                .border(
                                    width = if (selected) 0.dp else 0.dp,
                                    color = Color.Transparent,
                                    shape = RoundedCornerShape(8.dp)
                                )
                                .clickable { selectedDate = iso }
                                .semantics { contentDescription = cellDesc },
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = date.dayOfMonth.toString(),
                                    color = when {
                                        selected -> Color.White
                                        isRed -> Merah
                                        else -> Tinta
                                    },
                                    fontWeight = if (isToday || isRed) FontWeight.Bold else FontWeight.Normal,
                                    fontSize = 14.sp,
                                    maxLines = 1
                                )
                                // Titik cuti TETAP tampil saat tanggal dipilih
                                // (dulu hilang) — kuning di hijau tua tetap terbaca.
                                if (isCuti) {
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(KuningCuti)
                                    )
                                } else if (net != null) {
                                    // Angka ringkas ("1,25 jt") supaya muat di sel
                                    // 48dp tanpa terpotong — "1.250.000" penuh
                                    // (9 karakter) tidak muat di 8sp.
                                    Text(
                                        text = if (net >= 0) "+${formatRupiahCompact(net)}" else "−${formatRupiahCompact(-net)}",
                                        color = when {
                                            selected -> Color.White
                                            net >= 0 -> Navy
                                            else -> Merah
                                        },
                                        fontSize = 9.sp,
                                        maxLines = 1
                                    )
                                } else {
                                    Spacer(Modifier.height(10.dp))
                                }
                            }
                        }
                    }
                }
            }
            SpacerH(8)
            Text(
                text = "Ketuk tanggal untuk melihat catatan hari itu. Angka hijau = sisa hari itu, merah = kurang. Tanggal merah = Minggu / libur nasional, titik kuning = cuti bersama.",
                fontSize = 12.sp, color = AbuTeks
            )
            SpacerH(12)
        }
        // Ringkasan hari yang dipilih
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = androidx.compose.material3.MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    // P1-21: nama hari ditampilkan ("Sabtu, 5 Desember 2026").
                    val selDate = try { LocalDate.parse(selectedDate) } catch (e: Exception) { null }
                    val dayNames = listOf("Senin", "Selasa", "Rabu", "Kamis", "Jumat", "Sabtu", "Minggu")
                    val dayName = selDate?.let { dayNames[it.dayOfWeek.value - 1] } ?: ""
                    Text(
                        text = if (dayName.isNotBlank()) "$dayName, ${dateDisplay(selectedDate)}" else dateDisplay(selectedDate),
                        style = androidx.compose.material3.MaterialTheme.typography.titleMedium
                    )
                    if (holiday != null) {
                        Text(
                            text = holiday.name + if (holiday.kind == Holidays.Kind.CUTI_BERSAMA) " (cuti bersama)" else " (libur nasional)",
                            // P0-8: nama libur cuti memakai KuningTeks
                            // (≈5,9:1), bukan KuningCuti sebagai teks (2,94:1).
                            color = if (holiday.kind == Holidays.Kind.LIBUR) Merah else KuningTeks,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                    }
                    SpacerH(8)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Masuk", color = AbuTeks)
                        Text(formatRupiah(selMasuk), color = BiruAksen, fontWeight = FontWeight.Bold, fontFamily = appFontFamily())
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Keluar", color = AbuTeks)
                        Text(formatRupiah(selKeluar), color = Merah, fontWeight = FontWeight.Bold, fontFamily = appFontFamily())
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Sisa", fontWeight = FontWeight.Bold)
                        Text(formatRupiah(selMasuk - selKeluar), fontWeight = FontWeight.Bold, fontFamily = appFontFamily())
                    }
                    SpacerH(12)
                    // P1-21: dua tombol — + Masuk dan − Keluar di tanggal ini.
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Button(
                            onClick = { vm.openAdd("masuk", selectedDate); onNavigate("catat") },
                            modifier = Modifier.weight(1f).height(48.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Navy),
                            shape = ButtonShape
                        ) { Text("+ Masuk", fontSize = 15.sp) }
                        Button(
                            onClick = { vm.openAdd("keluar", selectedDate); onNavigate("catat") },
                            modifier = Modifier.weight(1f).height(48.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Merah),
                            shape = ButtonShape
                        ) { Text("− Keluar", fontSize = 15.sp) }
                    }
                    SpacerH(8)
                    if (selectedTxs.isEmpty()) {
                        Text("Belum ada catatan di tanggal ini.", color = AbuTeks, fontSize = 13.sp)
                    } else {
                        for (tx in selectedTxs) {
                            TransactionRow(
                                tx = tx,
                                category = categories.firstOrNull { it.id == tx.categoryId },
                                wallet = wallets.firstOrNull { it.id == tx.walletId },
                                onClick = { vm.openEdit(tx.id); onNavigate("catat") }
                            )
                        }
                    }
                }
            }
            SpacerH(16)
        }
        item { SectionTitle("Libur di ${monthName(month)}") }
        if (monthHolidays.isEmpty()) {
            item { Text("Tidak ada libur nasional atau cuti bersama di bulan ini.", color = AbuTeks, fontSize = 13.sp) }
        } else {
            items(monthHolidays) { h ->
                Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(if (h.kind == Holidays.Kind.LIBUR) Merah else KuningCuti)
                            .align(Alignment.CenterVertically)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "${dateDisplay(h.date)} — ${h.name}" +
                            if (h.kind == Holidays.Kind.CUTI_BERSAMA) " (cuti bersama)" else "",
                        fontSize = 13.sp
                    )
                }
            }
        }
        item { SpacerH(24) }
    }
}
