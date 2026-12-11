package id.catatan.keuangan.ui

import androidx.compose.foundation.clickable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.catatan.keuangan.data.Category
import id.catatan.keuangan.data.Transaction
import id.catatan.keuangan.data.Wallet
import id.catatan.keuangan.util.dateDisplay
import id.catatan.keuangan.util.dayNameShort
import id.catatan.keuangan.util.formatRupiah
import id.catatan.keuangan.util.formatRupiahTyping
import id.catatan.keuangan.util.parseRupiah

@Composable
fun SectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        modifier = Modifier.padding(vertical = 8.dp)
    )
}

/**
 * Kolom jumlah uang: mengetik "1250000" langsung tampil "1.250.000".
 * Code 6 (P1-11): error inline di bawah field (bukan snackbar) + tombol
 * Simpan di pemanggil yang disabled bila jumlah 0.
 */
@Composable
fun AmountField(
    value: Long,
    onValueChange: (Long) -> Unit,
    label: String = "Jumlah",
    modifier: Modifier = Modifier,
    error: String? = null,
    enabled: Boolean = true
) {
    var text by remember(value) { mutableStateOf(if (value > 0) formatRupiahTyping(value.toString()) else "") }
    OutlinedTextField(
        value = text,
        onValueChange = { raw ->
            val digits = raw.filter { it.isDigit() }
            text = formatRupiahTyping(digits)
            onValueChange(parseRupiah(digits))
        },
        label = { Text(label) },
        prefix = { Text("Rp") },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        singleLine = true,
        modifier = modifier.fillMaxWidth(),
        isError = error != null,
        supportingText = error?.let { { Text(it) } },
        enabled = enabled
    )
}

@Composable
fun TransactionRow(
    tx: Transaction,
    category: Category?,
    wallet: Wallet?,
    onClick: () -> Unit = {}
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .clickable { onClick() },
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CategoryIconChip(category?.icon ?: "receipt", category?.color ?: "#475569")
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = tx.priceItemName ?: tx.note.ifBlank { category?.name ?: "Transaksi" },
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
                Text(
                    text = "${category?.name ?: ""} • ${wallet?.nickname ?: ""} • ${dayNameShort(tx.date)}, ${dateDisplay(tx.date)}",
                    fontSize = 12.sp,
                    color = AbuTeks,
                    maxLines = 1
                )
                if (tx.note.isNotBlank() && tx.priceItemName != null) {
                    Text(text = tx.note, fontSize = 12.sp, color = AbuTeks, maxLines = 1)
                }
            }
            Spacer(Modifier.width(8.dp))
            Text(
                text = (if (tx.kind == "masuk") "+ " else "− ") + formatRupiah(tx.amount),
                color = if (tx.kind == "masuk") BiruAksen else Merah,
                fontWeight = FontWeight.Bold,
                fontFamily = appFontFamily(),
                fontSize = 14.sp,
                maxLines = 1
            )
        }
    }
}

/** Keadaan kosong (P2-8): teks + tombol aksi, bukan teks saja. */
@Composable
fun EmptyState(text: String, actionLabel: String? = null, onAction: (() -> Unit)? = null) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(text = text, color = AbuTeks)
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.height(12.dp))
            OutlinedButton(onClick = onAction, modifier = Modifier.height(48.dp)) {
                Text(actionLabel)
            }
        }
    }
}

/** Skeleton muat awal (P0-9): kartu redup berdenyut — bukan EmptyState palsu. */
@Composable
fun LoadingSkeleton(lines: Int = 2) {
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        repeat(lines) {
            Card(
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(24.dp), color = Navy)
                    Spacer(Modifier.width(12.dp))
                    Text("Memuat…", color = AbuTeks, fontSize = 13.sp)
                }
            }
        }
    }
}

@Composable
fun SpaceSwitcher(
    activeSpace: String,
    mode: String,
    bersamaActive: Boolean,
    myRole: String,
    onSelect: (String) -> Unit
) {
    if (mode != "bersama") return
    val spaces = mutableListOf("bersama" to "Uang Bersama")
    if (bersamaActive) {
        spaces += ("pribadi_suami" to "Uang Pribadi Suami")
        spaces += ("pribadi_istri" to "Uang Pribadi Istri")
    } else {
        val mine = if (myRole == "suami") "pribadi_suami" else "pribadi_istri"
        spaces += (mine to "Uang Pribadi Saya")
    }
    // P0-3: Row tanpa scroll meluber di 360dp (≈465dp konten vs 328dp tersedia).
    LazyRow(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(spaces) { (key, label) ->
            val selected = activeSpace == key
            androidx.compose.material3.FilterChip(
                selected = selected,
                onClick = { onSelect(key) },
                label = { Text(label) },
                colors = androidx.compose.material3.FilterChipDefaults.filterChipColors(
                    selectedContainerColor = BiruMuda,
                    selectedLabelColor = Navy
                )
            )
        }
    }
}

@Composable
fun MonthStepper(
    month: String,
    onMonthChange: (String) -> Unit,
    label: (String) -> String = { id.catatan.keuangan.util.monthName(it) }
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        androidx.compose.material3.IconButton(onClick = {
            val ym = java.time.YearMonth.parse(month).minusMonths(1)
            onMonthChange(ym.toString())
        }) {
            androidx.compose.material3.Icon(
                imageVector = Icons.Filled.ChevronLeft,
                contentDescription = "Bulan sebelumnya"
            )
        }
        Text(label(month), fontWeight = FontWeight.Bold, fontFamily = appFontFamily(), fontSize = 16.sp)
        androidx.compose.material3.IconButton(onClick = {
            val ym = java.time.YearMonth.parse(month).plusMonths(1)
            onMonthChange(ym.toString())
        }) {
            androidx.compose.material3.Icon(
                imageVector = Icons.Filled.ChevronRight,
                contentDescription = "Bulan berikutnya"
            )
        }
    }
}

@Composable
fun SpacerH(dp: Int) = Spacer(Modifier.height(dp.dp))
