package id.catatan.keuangan.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.catatan.keuangan.data.PriceEntry
import id.catatan.keuangan.util.dateDisplay
import id.catatan.keuangan.util.formatRupiah
import id.catatan.keuangan.util.formatRupiahCompact
import id.catatan.keuangan.util.monthName
import kotlinx.coroutines.launch
import java.time.YearMonth
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

// ---------------------------------------------------------------------------
// Laporan Uang — grafik digambar sendiri dengan Compose Canvas (tanpa library)
// ---------------------------------------------------------------------------

@Composable
fun LaporanScreen(vm: AppViewModel, onNavigate: (String) -> Unit) {
    val configuration = LocalConfiguration.current
    val locale = configuration.locales[0] ?: java.util.Locale.getDefault()
    val txs by vm.visibleTransactions.collectAsStateWithLifecycle()
    val categories by vm.categories.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val wallets by vm.wallets.collectAsStateWithLifecycle()

    var selectedCategoryId by remember { mutableStateOf<Long?>(null) }

    // 6 bulan terakhir, terlama dulu. P2-15: dihitung langsung tiap komposisi
    // (murah) — dulu remember tanpa key, bulan bisa basi bila layar lama dibuka.
    val months = (5 downTo 0).map { YearMonth.now().minusMonths(it.toLong()).toString() }
    val monthly = months.map { m ->
        val list = txs.filter { it.date.startsWith(m) }
        Triple(m, list.filter { it.kind == "masuk" }.sumOf { it.amount }, list.filter { it.kind == "keluar" }.sumOf { it.amount })
    }
    val maxBar = (monthly.maxOfOrNull { maxOf(it.second, it.third) } ?: 1L).coerceAtLeast(1L)
    val hasEmptyMonth = monthly.any { it.second == 0L && it.third == 0L }

    // Donut: pengeluaran bulan ini per kategori, maks 7 + Lainnya.
    // Anak sub-kategori digabung ke induk (Motor › Oli/Bensin masuk Motor)
    // — tanpa dobel-hitung (tiap transaksi hanya satu kategori).
    val thisMonth = YearMonth.now().toString()
    val keluarBulanIni = txs.filter { it.kind == "keluar" && it.date.startsWith(thisMonth) }
    val catsById = categories.associateBy { it.id }
    val byCat = keluarBulanIni.groupBy { catsById[it.categoryId]?.parentId ?: it.categoryId }
        .mapValues { (_, list) -> list.sumOf { it.amount } }
        .toList().sortedByDescending { it.second }
    val totalKeluar = byCat.sumOf { it.second }
    val top7 = byCat.take(7)
    val otherSum = byCat.drop(7).sumOf { it.second }
    val donutParts = top7.map { (catId, amount) ->
        val cat = categories.firstOrNull { it.id == catId }
        DonutPart(cat?.name ?: "Lainnya", amount, parseColor(cat?.color ?: "#475569"), catId)
    } + if (otherSum > 0) listOf(DonutPart("Lainnya", otherSum, AbuTeks, null)) else emptyList()

    LazyColumn(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
        item {
            SpaceSwitcher(
                activeSpace = settings.activeSpace, mode = settings.mode,
                bersamaActive = settings.bersamaActive, myRole = vm.me.collectAsStateWithLifecycle().value?.role ?: "suami",
                onSelect = { vm.setActiveSpace(it) }
            )
            SectionTitle("Masuk vs Keluar — 6 bulan terakhir")
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = androidx.compose.material3.MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    BarChart(monthly = monthly, maxValue = maxBar)
                    if (hasEmptyMonth) {
                        SpacerH(4)
                        Text(
                            "Bulan tanpa batang berarti belum ada catatan di bulan itu.",
                            fontSize = 12.sp, color = AbuTeks
                        )
                    }
                    SpacerH(8)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                        LegendDot(BiruAksen, "Masuk")
                        Spacer(Modifier.width(16.dp))
                        LegendDot(Merah, "Keluar")
                    }
                }
            }
            SpacerH(8)
            // Saldo awal -> akhir bulan ini (P1-19): saldo awal dihitung dari
            // total dompet sekarang dikurangi masuk + keluar bulan ini.
            val (mMasuk, mKeluar) = run {
                val list = txs.filter { it.date.startsWith(thisMonth) }
                list.filter { it.kind == "masuk" }.sumOf { it.amount } to
                    list.filter { it.kind == "keluar" }.sumOf { it.amount }
            }
            val totalDompet = wallets.filter { it.space == settings.activeSpace }.sumOf { it.balance }
            val saldoAwal = totalDompet - mMasuk + mKeluar
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = androidx.compose.material3.MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text("Saldo bulan ini", fontWeight = FontWeight.Bold, fontFamily = appFontFamily())
                    Text("Saldo awal bulan: ${formatRupiah(saldoAwal)}", fontSize = 13.sp)
                    Text("Uang masuk bulan ini: + ${formatRupiah(mMasuk)}", fontSize = 13.sp)
                    Text("Uang keluar bulan ini: − ${formatRupiah(mKeluar)}", fontSize = 13.sp)
                    Text(
                        "Saldo akhir (sekarang): ${formatRupiah(totalDompet)}",
                        fontSize = 13.sp, fontWeight = FontWeight.Bold
                    )
                }
            }
            SpacerH(8)
            SectionTitle("Ke Mana Uang Keluar — ${monthName(thisMonth)}")
        }
        item {
            if (donutParts.isEmpty()) {
                EmptyState("Belum ada Uang Keluar di bulan ini.")
            } else {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = androidx.compose.material3.MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        DonutChart(
                            parts = donutParts,
                            total = totalKeluar,
                            onSelectCategory = { selectedCategoryId = it }
                        )
                        SpacerH(8)
                        for (part in donutParts) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .clickable { selectedCategoryId = part.categoryId }
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier.size(12.dp).clip(CircleShape).background(part.color)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(part.label, modifier = Modifier.weight(1f), fontSize = 13.sp)
                                Text(formatRupiah(part.amount), fontWeight = FontWeight.Bold, fontFamily = appFontFamily(), fontSize = 13.sp)
                            }
                        }
                        Text("Ketuk warna atau baris untuk melihat transaksi kategori itu.", fontSize = 12.sp, color = AbuTeks)
                    }
                }
            }
            SpacerH(8)
        }
        // Transaksi kategori yang dipilih — bila induk (mis. Motor), ikut
        // tampil transaksi anak-anaknya (Bensin/Oli/Servis/...).
        selectedCategoryId?.let { catId ->
            val catIds = listOf(catId) + categories.filter { it.parentId == catId }.map { it.id }
            val catTxs = txs.filter { it.categoryId in catIds && it.kind == "keluar" && it.date.startsWith(thisMonth) }
            val cat = categories.firstOrNull { it.id == catId }
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "Transaksi: ${cat?.name ?: ""} — ${monthName(thisMonth)}",
                        fontWeight = FontWeight.Bold, fontFamily = appFontFamily(),
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = { selectedCategoryId = null }) { Text("Tutup") }
                }
            }
            if (catTxs.isEmpty()) {
                item { Text("Tidak ada transaksi.", color = AbuTeks, fontSize = 13.sp) }
            } else {
                items(catTxs) { tx ->
                    TransactionRow(
                        tx = tx,
                        category = cat,
                        wallet = wallets.firstOrNull { it.id == tx.walletId },
                        onClick = { vm.openEdit(tx.id); onNavigate("catat") }
                    )
                }
            }
        }
        item {
            SpacerH(16)
            SectionTitle("Harga Naik / Turun")
            PriceTracker(vm = vm)
            SpacerH(24)
        }
    }
}

private data class DonutPart(val label: String, val amount: Long, val color: Color, val categoryId: Long?)

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(modifier = Modifier.size(12.dp).clip(CircleShape).background(color))
        Spacer(Modifier.width(4.dp))
        Text(label, fontSize = 12.sp)
    }
}

@Composable
private fun BarChart(monthly: List<Triple<String, Long, Long>>, maxValue: Long) {
    val barH = 150.dp
    // P1-9: nilai batang selalu terlihat (bukan warna saja) — digambar di
    // atas tiap batang dengan TextMeasurer.
    val textMeasurer = androidx.compose.ui.text.rememberTextMeasurer()
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(barH + 24.dp)
            // P1-9: deskripsi grafik untuk TalkBack.
            .semantics {
                contentDescription = "Grafik Masuk vs Keluar 6 bulan: " + monthly.joinToString(", ") {
                    "${monthName(it.first)} masuk ${formatRupiah(it.second)}, keluar ${formatRupiah(it.third)}"
                }
            }
    ) {
        val w = size.width
        val h = size.height - 24.dp.toPx()
        val groupW = w / monthly.size
        val barW = (groupW * 0.28f).coerceAtLeast(8.dp.toPx())
        val labelStyle = androidx.compose.ui.text.TextStyle(
            fontSize = 11.sp, color = Tinta, fontFamily = appFontFamily()
        )
        monthly.forEachIndexed { i, (_, masuk, keluar) ->
            val cx = groupW * i + groupW / 2
            val masukH = (masuk.toFloat() / maxValue.toFloat()) * h
            val keluarH = (keluar.toFloat() / maxValue.toFloat()) * h
            drawRect(
                color = Navy,
                topLeft = Offset(cx - barW - 2.dp.toPx(), h - masukH),
                size = Size(barW, masukH)
            )
            drawRect(
                color = Merah,
                topLeft = Offset(cx + 2.dp.toPx(), h - keluarH),
                size = Size(barW, keluarH)
            )
            // Nilai ringkas di atas batang (nol = tidak digambar).
            if (masuk > 0) {
                val label = textMeasurer.measure(formatRupiahCompact(masuk), labelStyle)
                drawText(
                    textLayoutResult = label,
                    topLeft = Offset(cx - barW - 2.dp.toPx() + barW / 2 - label.size.width / 2, (h - masukH - label.size.height).coerceAtLeast(0f))
                )
            }
            if (keluar > 0) {
                val label = textMeasurer.measure(formatRupiahCompact(keluar), labelStyle)
                drawText(
                    textLayoutResult = label,
                    topLeft = Offset(cx + 2.dp.toPx() + barW / 2 - label.size.width / 2, (h - keluarH - label.size.height).coerceAtLeast(0f))
                )
            }
        }
    }
    Row(modifier = Modifier.fillMaxWidth()) {
        for ((m, _, _) in monthly) {
            Text(
                text = monthName(m).split(" ").first().take(3),
                modifier = Modifier.weight(1f),
                fontSize = 11.sp,
                color = AbuTeks,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
        }
    }
}

@Composable
private fun DonutChart(parts: List<DonutPart>, total: Long, onSelectCategory: (Long?) -> Unit) {
    var selectedIdx by remember { mutableStateOf<Int?>(null) }
    val angles = remember(parts) {
        var start = -90f
        parts.map { p ->
            val sweep = if (total > 0) (p.amount.toFloat() / total.toFloat()) * 360f else 0f
            val a = start to sweep
            start += sweep
            a
        }
    }
    Box(
        modifier = Modifier
            .size(200.dp)
            // P1-9: donut bisa dibaca TalkBack — total + kategori terbesar.
            .semantics {
                val top = parts.maxByOrNull { it.amount }
                contentDescription = "Donat pengeluaran bulan ini, total ${formatRupiah(total)}" +
                    (top?.let { ", terbesar ${it.label} ${formatRupiah(it.amount)}" } ?: "")
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier
                .size(200.dp)
                .pointerInput(parts) {
                    detectTapGestures { offset ->
                        val center = Offset(size.width / 2f, size.height / 2f)
                        val dx = offset.x - center.x
                        val dy = offset.y - center.y
                        val angle = ((Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())) + 360 + 90) % 360).toFloat()
                        var acc = 0f
                        for ((idx, part) in parts.withIndex()) {
                            val sweep = if (total > 0) (part.amount.toFloat() / total.toFloat()) * 360f else 0f
                            if (angle in acc..(acc + sweep)) {
                                selectedIdx = idx
                                onSelectCategory(part.categoryId)
                                return@detectTapGestures
                            }
                            acc += sweep
                        }
                    }
                }
        ) {
            val stroke = 28.dp.toPx()
            angles.forEachIndexed { idx, (start, sweep) ->
                drawArc(
                    color = parts[idx].color,
                    startAngle = start,
                    sweepAngle = sweep,
                    useCenter = false,
                    style = Stroke(width = stroke),
                    size = Size(size.width - stroke, size.height - stroke),
                    topLeft = Offset(stroke / 2, stroke / 2)
                )
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("Total Keluar", fontSize = 12.sp, color = AbuTeks)
            // P1-10: total donut adaptif — tidak terpotong.
            val totalText = formatRupiah(total)
            Text(
                text = totalText,
                fontWeight = FontWeight.Bold,
                fontFamily = appFontFamily(),
                fontSize = if (totalText.length > 12) 13.sp else 15.sp,
                maxLines = 1
            )
            selectedIdx?.let { idx ->
                Text(parts[idx].label, fontSize = 11.sp, color = AbuTeks)
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Harga Naik / Turun per barang
// ---------------------------------------------------------------------------

@Composable
private fun PriceTracker(vm: AppViewModel) {
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val entriesState = remember { mutableStateOf<List<PriceEntry>>(emptyList()) }
    var detailKey by remember { mutableStateOf<String?>(null) }
    var renameKey by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        entriesState.value = vm.repo.allPriceEntries()
    }

    val grouped = entriesState.value.groupBy { it.itemKey }
    val summaries = grouped.mapNotNull { (key, list) ->
        val sorted = list.sortedBy { it.date }
        if (sorted.size < 1) return@mapNotNull null
        val latest = sorted.last()
        val prev = sorted.dropLast(1).lastOrNull()
        val change = if (prev != null) latest.unitPrice - prev.unitPrice else 0L
        val pct = if (prev != null && prev.unitPrice > 0) (change.toDouble() / prev.unitPrice.toDouble() * 100) else 0.0
        Triple(key, latest, change to pct)
    }.sortedByDescending { kotlin.math.abs(it.third.first) }

    if (summaries.isEmpty()) {
        Text(
            "Belum ada riwayat harga barang. Harga tercatat otomatis dari Foto Struk dan dari transaksi yang memakai nama barang.",
            fontSize = 13.sp, color = AbuTeks
        )
        return
    }
    Column {
        for ((key, latest, changePair) in summaries) {
            val (change, pct) = changePair
            Card(
                // P2-12: dulu kartu bisa diketuk + ada IconButton di dalamnya
                // (nested clickable). Sekarang kartu tidak diketuk — aksi
                // lewat tombol "Riwayat" dan ikon edit.
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                colors = CardDefaults.cardColors(containerColor = androidx.compose.material3.MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(latest.itemName + (latest.variant?.let { " ($it)" } ?: ""), fontWeight = FontWeight.Bold, maxLines = 1)
                            Text("Terakhir ${dateDisplay(latest.date)}: ${formatRupiah(latest.unitPrice)}", fontSize = 12.sp, color = AbuTeks)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            val sign = if (change > 0) "+" else if (change < 0) "−" else ""
                            Text(
                                text = if (change == 0L) "Tetap" else "$sign${formatRupiah(kotlin.math.abs(change))}",
                                color = when {
                                    change > 0 -> Merah
                                    change < 0 -> Navy
                                    else -> AbuTeks
                                },
                                fontWeight = FontWeight.Bold, fontSize = 13.sp, fontFamily = appFontFamily()
                            )
                            if (change != 0L) {
                                Text(
                                    text = String.format(locale, "%+.1f%%", pct),
                                    fontSize = 12.sp,
                                    color = if (change > 0) Merah else Navy
                                )
                            }
                        }
                        IconButton(onClick = { renameKey = key }) {
                            Icon(Icons.Filled.Edit, contentDescription = "Ganti nama / gabung barang")
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = { detailKey = key }) { Text("Riwayat harga", fontSize = 13.sp) }
                    }
                }
            }
        }
    }

    if (detailKey != null) {
        val key = detailKey!!
        val history = entriesState.value.filter { it.itemKey == key }.sortedBy { it.date }
        val monthlyAvg = history.groupBy { it.date.substring(0, 7) }
            .mapValues { (_, l) -> l.sumOf { it.unitPrice } / l.size }
            .toList().sortedBy { it.first }.takeLast(6)
        val maxV = (monthlyAvg.maxOfOrNull { it.second } ?: 1L).coerceAtLeast(1L)
        val minV = monthlyAvg.minOfOrNull { it.second } ?: 0L
        AlertDialog(
            onDismissRequest = { detailKey = null },
            title = { Text(history.firstOrNull()?.itemName ?: "Riwayat harga") },
            text = {
                Column {
                    if (monthlyAvg.size < 2) {
                        Text(
                            "Baru ${monthlyAvg.size} data bulan — grafik butuh minimal 2 bulan untuk menggambar garis.",
                            fontSize = 13.sp, color = AbuTeks
                        )
                    } else {
                        Text(
                            "Tertinggi ${formatRupiah(maxV)} • Terendah ${formatRupiah(minV)}",
                            fontSize = 13.sp, color = AbuTeks
                        )
                        SpacerH(4)
                    }
                    Canvas(modifier = Modifier.fillMaxWidth().height(100.dp)) {
                        if (monthlyAvg.size >= 2) {
                            val w = size.width
                            val h = size.height
                            val stepX = w / (monthlyAvg.size - 1)
                            val points = monthlyAvg.mapIndexed { i, (_, v) ->
                                Offset(stepX * i, h - (v.toFloat() / maxV.toFloat()) * (h - 16.dp.toPx()) - 8.dp.toPx())
                            }
                            for (i in 0 until points.size - 1) {
                                drawLine(Navy, points[i], points[i + 1], strokeWidth = 3.dp.toPx())
                            }
                            for (p in points) drawCircle(Navy, radius = 4.dp.toPx(), center = p)
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth()) {
                        for ((m, _) in monthlyAvg) {
                            Text(
                                text = m.substring(5, 7),
                                modifier = Modifier.weight(1f),
                                fontSize = 11.sp, color = AbuTeks,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                            )
                        }
                    }
                    SpacerH(8)
                    for (e in history) {
                        Row(modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
                            Text(dateDisplay(e.date), modifier = Modifier.weight(1f), fontSize = 13.sp)
                            Text("${e.quantity} × ${formatRupiah(e.unitPrice)}", fontSize = 13.sp, fontFamily = appFontFamily())
                        }
                    }
                    Text("Ukuran berbeda dicatat terpisah (mis. 400 ml dan 100 ml).", fontSize = 12.sp, color = AbuTeks)
                }
            },
            confirmButton = { TextButton(onClick = { detailKey = null }) { Text("Tutup") } }
        )
    }

    if (renameKey != null) {
        val key = renameKey!!
        val current = entriesState.value.firstOrNull { it.itemKey == key }
        var newName by remember { mutableStateOf(current?.itemName ?: "") }
        var mergeInto by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { renameKey = null },
            title = { Text("Ganti nama / gabung barang") },
            text = {
                Column {
                    OutlinedTextField(
                        value = newName, onValueChange = { newName = it },
                        label = { Text("Nama barang") }, singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    SpacerH(8)
                    OutlinedTextField(
                        value = mergeInto, onValueChange = { mergeInto = it },
                        label = { Text("Gabung ke barang (ketik nama persis, boleh kosong)") },
                        singleLine = true, modifier = Modifier.fillMaxWidth()
                    )
                    Text("Bila diisi, semua riwayat barang ini pindah ke barang tersebut.", fontSize = 12.sp, color = AbuTeks)
                }
            },
            confirmButton = {
                Button(onClick = {
                    scope.launch {
                        if (mergeInto.isNotBlank()) {
                            val targetKey = mergeInto.trim().lowercase() + "|" + (current?.variant ?: "")
                            vm.repo.db.prices().renameItem(key, targetKey, mergeInto.trim())
                        } else if (newName.isNotBlank() && current != null) {
                            val newKey = newName.trim().lowercase() + "|" + (current.variant ?: "")
                            vm.repo.db.prices().renameItem(key, newKey, newName.trim())
                        }
                        entriesState.value = vm.repo.allPriceEntries()
                    }
                    renameKey = null
                }) { Text("Simpan") }
            },
            dismissButton = { TextButton(onClick = { renameKey = null }) { Text("Batalkan") } }
        )
    }
}
