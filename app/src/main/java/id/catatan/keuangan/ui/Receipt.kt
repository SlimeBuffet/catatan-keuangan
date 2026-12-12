package id.catatan.keuangan.ui

import android.Manifest
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import androidx.exifinterface.media.ExifInterface
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.google.mlkit.common.MlKit
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import id.catatan.keuangan.data.AppRepository
import id.catatan.keuangan.data.CompleteCategoryTaxonomy
import id.catatan.keuangan.data.PriceEntry
import id.catatan.keuangan.data.Transaction
import id.catatan.keuangan.data.broadCategoriesForPicker
import id.catatan.keuangan.util.dateDisplay
import id.catatan.keuangan.util.formatRupiah
import id.catatan.keuangan.util.formatRupiahTyping
import id.catatan.keuangan.util.guessCategoryId
import id.catatan.keuangan.util.guessReceiptDate
import id.catatan.keuangan.util.guessReceiptTotal
import id.catatan.keuangan.util.mergeReceiptStripsAll
import id.catatan.keuangan.util.parseReceiptLine
import id.catatan.keuangan.util.parseRupiah
import id.catatan.keuangan.util.receiptTotalDiff
import id.catatan.keuangan.util.safeReceiptLineSum
import id.catatan.keuangan.util.todayIso
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import java.io.File
import kotlin.coroutines.resume

// ---------------------------------------------------------------------------
// Foto Struk — foto TIDAK PERNAH disimpan. Foto dibaca sekali (OCR on-device),
// hanya baris barang yang disimpan. Foto asli tetap di galeri HP.
// ---------------------------------------------------------------------------

data class ReviewItem(
    val name: String,
    val qty: Int,
    val unitPrice: Long,
    val categoryId: Long,
    val enabled: Boolean = true
)

@Composable
fun FotoStrukScreen(vm: AppViewModel, onDone: () -> Unit) {
    val context = LocalContext.current
    val wallets by vm.wallets.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val categories by vm.categories.collectAsStateWithLifecycle()
    val me by vm.me.collectAsStateWithLifecycle()
    val scope = androidx.compose.runtime.rememberCoroutineScope()

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                android.content.pm.PackageManager.PERMISSION_GRANTED
        )
    }
    var permissionDenied by remember { mutableStateOf(false) }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
        permissionDenied = !granted
    }

    var cameraMode by remember { mutableStateOf(false) }
    var imageCapture by remember { mutableStateOf<ImageCapture?>(null) }
    var strips by remember { mutableStateOf<List<List<String>>>(emptyList()) }
    var items by remember { mutableStateOf<List<ReviewItem>>(emptyList()) }
    var receiptTotal by remember { mutableLongStateOf(0L) }
    var storeName by remember { mutableStateOf("") }
    var receiptDate by remember { mutableStateOf(todayIso()) }
    var receiptDateManuallySelected by remember { mutableStateOf(false) }
    var walletId by remember { mutableStateOf<Long?>(null) }
    var status by remember { mutableStateOf("Ambil foto struk dengan kamera, atau pilih dari galeri. Foto tidak disimpan — hanya baris barang yang dibaca.") }
    var busy by remember { mutableStateOf(false) }
    var ocrFailed by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showResetConfirm by remember { mutableStateOf(false) }
    var categoryPickerIndex by remember { mutableStateOf<Int?>(null) }
    var categorySearch by remember { mutableStateOf("") }
    val categoryOptions = remember(categories) {
        broadCategoriesForPicker(categories, "keluar")
    }
    val enabledItems = remember(items) { items.filter { it.enabled } }
    val lineSum = remember(enabledItems) {
        safeReceiptLineSum(enabledItems.map { it.qty to it.unitPrice })
    }

    fun rebuildItems(allStrips: List<List<String>>) {
        val merged = mergeReceiptStripsAll(allStrips)
        val parsed = merged.mapNotNull { parseReceiptLine(it) }
        items = parsed.map {
            ReviewItem(
                name = it.name, qty = it.quantity, unitPrice = it.unitPrice,
                categoryId = guessCategoryId(it.name).toLong()
            )
        }
        // Gunakan parser total yang sama dengan jalur per foto; jangan
        // tertukar antara SUBTOTAL, diskon/pajak dan grand total.
        guessReceiptTotal(merged)?.let { receiptTotal = it }
        if (!receiptDateManuallySelected) {
            guessReceiptDate(merged)?.let { receiptDate = it }
        }
        // Tebak nama toko: baris pertama yang panjang
        if (storeName.isBlank()) {
            storeName = merged.firstOrNull { it.trim().length >= 3 }?.trim() ?: ""
        }
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetMultipleContents()
    ) { uris ->
        if (uris.isNotEmpty()) {
            scope.launch {
                busy = true
                val selectedUris = uris.take(8)
                val newStrips = mutableListOf<List<String>>()
                var unreadable = 0
                selectedUris.forEachIndexed { index, uri ->
                    status = "Membaca foto ${index + 1} dari ${selectedUris.size}..."
                    val bitmap = loadBitmap(context, uri)
                    if (bitmap == null) {
                        unreadable++
                    } else {
                        var recognizedLines: List<String> = emptyList()
                        processBitmap(
                            context,
                            bitmap,
                            onLines = { lines -> recognizedLines = lines },
                            onTotal = { total -> if (total > 0) receiptTotal = total }
                        )
                        if (recognizedLines.isNotEmpty()) newStrips += recognizedLines
                        else unreadable++
                    }
                }

                if (newStrips.isNotEmpty()) {
                    strips = strips + newStrips
                    rebuildItems(strips)
                }
                ocrFailed = newStrips.isEmpty()
                status = when {
                    newStrips.isEmpty() -> "Tidak ada teks yang terbaca. Coba foto yang lebih terang, fokus, dan lurus."
                    unreadable == 0 -> "Berhasil membaca ${newStrips.size} foto. Periksa semua barang sebelum disimpan."
                    else -> "Berhasil membaca ${newStrips.size} foto; $unreadable foto tidak terbaca. Periksa barang sebelum disimpan."
                }
                if (uris.size > selectedUris.size) {
                    status += " Maksimal 8 foto diproses dalam satu pilihan."
                }
                busy = false
            }
        }
    }

    val visibleWallets = wallets.filter { it.space == settings.activeSpace }
    // P2-9: dulu walletId diisi saat komposisi (side-effect di badan komposisi).
    androidx.compose.runtime.LaunchedEffect(visibleWallets) {
        if (walletId == null) walletId = visibleWallets.firstOrNull()?.id
    }

    LazyColumn(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
        item {
            Text(
                text = "Foto Struk",
                style = androidx.compose.material3.MaterialTheme.typography.headlineSmall
            )
            Text(
                text = "Foto hanya dibaca sekali di HP ini — tidak disimpan dan tidak dikirim ke mana pun. Periksa tiap barang sebelum disimpan.",
                fontSize = 13.sp, color = AbuTeks
            )
            SpacerH(8)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        if (hasCameraPermission) cameraMode = true
                        else permissionLauncher.launch(Manifest.permission.CAMERA)
                    },
                    modifier = Modifier.weight(1f).height(48.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Navy),
                    enabled = !busy && lineSum != null,
                    shape = ButtonShape
                ) {
                    if (busy) {
                        androidx.compose.material3.CircularProgressIndicator(modifier = Modifier.size(20.dp), color = androidx.compose.ui.graphics.Color.White)
                        Spacer(Modifier.width(8.dp))
                    }
                    Text("Kamera")
                }
                OutlinedButton(
                    onClick = { galleryLauncher.launch("image/*") },
                    modifier = Modifier.weight(1f).height(48.dp),
                    enabled = !busy,
                    shape = ButtonShape
                ) { Text("Galeri") }
            }
            // P1-15: izin kamera ditolak — jelaskan + tombol ke Pengaturan HP.
            if (permissionDenied && !hasCameraPermission) {
                SpacerH(8)
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MerahMuda)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            "Izin kamera ditolak. Foto Struk butuh kamera untuk memotret struk — atau pilih foto dari Galeri.",
                            fontSize = 13.sp, color = MerahTeks
                        )
                        SpacerH(8)
                        OutlinedButton(
                            onClick = {
                                val intent = android.content.Intent(
                                    android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                    android.net.Uri.fromParts("package", context.packageName, null)
                                )
                                context.startActivity(intent)
                            },
                            modifier = Modifier.height(48.dp)
                        ) { Text("Buka Pengaturan HP") }
                    }
                }
            }
            SpacerH(8)
            if (busy) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    androidx.compose.material3.CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Navy)
                    Spacer(Modifier.width(8.dp))
                    Text(status, fontSize = 13.sp, color = AbuTeks)
                }
            } else {
                Text(status, fontSize = 13.sp, color = AbuTeks)
            }
            if (strips.isNotEmpty()) {
                Text("Struk panjang? Foto bagian bawahnya lagi — potongan yang tumpang-tindih digabung otomatis.", fontSize = 12.sp, color = AbuTeks)
            }
            SpacerH(8)
        }
        if (cameraMode && hasCameraPermission) {
            item {
                CameraPreview(
                    onCaptureReady = { imageCapture = it },
                    modifier = Modifier.fillMaxWidth().height(320.dp)
                )
                SpacerH(8)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            val capture = imageCapture ?: return@Button
                            val file = File(context.cacheDir, "struk-${System.currentTimeMillis()}.jpg")
                            val options = ImageCapture.OutputFileOptions.Builder(file).build()
                            busy = true
                            status = "Memotret..."
                            capture.takePicture(
                                options,
                                ContextCompat.getMainExecutor(context),
                                object : ImageCapture.OnImageSavedCallback {
                                    override fun onImageSaved(output: ImageCapture.OutputFileResults) {
                                        scope.launch {
                                            val bitmap = loadBitmap(context, Uri.fromFile(file))
                                            file.delete() // foto tidak disimpan
                                            if (bitmap != null) {
                                                processBitmap(context, bitmap, onLines = { lines ->
                                                    strips = strips + listOf(lines)
                                                    rebuildItems(strips)
                                                    status = "Selesai dibaca. Periksa tiap barang sebelum disimpan."
                                                }, onTotal = {})
                                            } else {
                                                status = "Foto tidak bisa dibaca. Coba lagi."
                                            }
                                            busy = false
                                            cameraMode = false
                                        }
                                    }
                                    override fun onError(exception: ImageCaptureException) {
                                        file.delete()
                                        status = "Gagal memotret: ${exception.message}"
                                        busy = false
                                    }
                                }
                            )
                        },
                        modifier = Modifier.weight(1f).height(48.dp),
                        enabled = !busy,
                        colors = ButtonDefaults.buttonColors(containerColor = Navy)
                    ) { Text(if (busy) "Memproses..." else "Ambil Foto") }
                    OutlinedButton(onClick = { cameraMode = false }, modifier = Modifier.weight(1f).height(48.dp), enabled = !busy) {
                        Text("Tutup Kamera")
                    }
                }
                SpacerH(8)
            }
        }
        if (items.isNotEmpty()) {
            item {
                Text("Dompet untuk semua barang ini", fontWeight = FontWeight.Bold)
                androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(visibleWallets) { w ->
                        androidx.compose.material3.FilterChip(
                            selected = walletId == w.id, onClick = { walletId = w.id },
                            label = { Text("${w.nickname} (${formatRupiah(w.balance)})") },
                            colors = androidx.compose.material3.FilterChipDefaults.filterChipColors(
                                selectedContainerColor = BiruMuda, selectedLabelColor = Navy
                            )
                        )
                    }
                }
                SpacerH(8)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = storeName, onValueChange = { storeName = it },
                        label = { Text("Nama toko") }, singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    // P1-13: tanggal struk dipilih dari kalender.
                    OutlinedButton(
                        onClick = { showDatePicker = true },
                        modifier = Modifier.weight(1f).height(56.dp),
                        shape = ButtonShape
                    ) {
                        androidx.compose.material3.Icon(Icons.Filled.CalendarMonth, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(dateDisplay(receiptDate))
                    }
                }
                SpacerH(8)
                if (lineSum == null) {
                    Text(
                        "Total barang terlalu besar atau ada kuantitas/harga yang tidak valid. Periksa nilai setiap item.",
                        fontSize = 13.sp,
                        color = MerahTeks
                    )
                } else {
                    Text("Jumlah barang: ${formatRupiah(lineSum)}", fontWeight = FontWeight.Bold, fontFamily = appFontFamily())
                    if (receiptTotal > 0) {
                        val diff = receiptTotalDiff(receiptTotal, lineSum)
                        Text(
                            text = "Total di struk: ${formatRupiah(receiptTotal)}" +
                                if (diff != 0L) " — selisih ${formatRupiah(kotlin.math.abs(diff))} dengan jumlah barang. Periksa lagi barang yang mungkin terlewat." else " — cocok dengan jumlah barang.",
                            fontSize = 13.sp,
                            color = if (diff != 0L) Merah else Navy
                        )
                    }
                }
                SpacerH(8)
            }
            items(items.indices.toList()) { idx ->
                val item = items[idx]
                val cat = categories.firstOrNull { it.id == item.categoryId }
                Card(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    colors = CardDefaults.cardColors(containerColor = androidx.compose.material3.MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            androidx.compose.material3.Checkbox(
                                checked = item.enabled,
                                onCheckedChange = { checked ->
                                    items = items.toMutableList().also { it[idx] = item.copy(enabled = checked) }
                                }
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                OutlinedTextField(
                                    value = item.name,
                                    onValueChange = { v ->
                                        items = items.toMutableList().also { it[idx] = item.copy(name = v) }
                                    },
                                    label = { Text("Nama barang") }, singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = item.qty.toString(),
                                onValueChange = { v ->
                                    items = items.toMutableList().also {
                                        it[idx] = item.copy(qty = v.filter { c -> c.isDigit() }.toIntOrNull()?.coerceAtLeast(1) ?: 1)
                                    }
                                },
                                label = { Text("Jumlah") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true, modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = if (item.unitPrice > 0) formatRupiahTyping(item.unitPrice.toString()) else "",
                                onValueChange = { v ->
                                    items = items.toMutableList().also {
                                        it[idx] = item.copy(unitPrice = parseRupiah(v))
                                    }
                                },
                                label = { Text("Harga satuan") },
                                prefix = { Text("Rp") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true, modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = formatRupiah(item.qty.toLong() * item.unitPrice),
                                fontWeight = FontWeight.Bold, fontFamily = appFontFamily(), fontSize = 13.sp
                            )
                        }
                        SpacerH(4)
                        val parentName = cat?.parentId?.let { parentId ->
                            categories.firstOrNull { it.id == parentId }?.name
                        }
                        Text("Kategori barang", fontSize = 12.sp, color = AbuTeks)
                        OutlinedButton(
                            onClick = {
                                categoryPickerIndex = idx
                                categorySearch = ""
                            },
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                            shape = ButtonShape
                        ) {
                            Text(
                                text = if (parentName != null && cat != null) "${parentName} › ${cat.name}"
                                    else cat?.name ?: "Pilih kategori",
                                modifier = Modifier.weight(1f)
                            )
                            Text("Ubah")
                        }
                    }
                }
            }
            item {
                SpacerH(8)
                Button(
                    onClick = {
                        val wid = walletId
                        if (wid == null) {
                            vm.showMessage("Pilih dompet dulu.")
                            return@Button
                        }
                        val enabled = items.filter { it.enabled }
                        if (enabled.isEmpty()) {
                            vm.showMessage("Tidak ada barang yang dicentang.")
                            return@Button
                        }
                        val unreviewedCount = enabled.count {
                            it.categoryId == CompleteCategoryTaxonomy.UNCLASSIFIED_ID
                        }
                        if (unreviewedCount > 0) {
                            vm.showMessage("$unreviewedCount barang belum dikenali. Pilih kategori yang benar sebelum menyimpan.")
                            return@Button
                        }
                        val expenseCategoryIds = categories.filter { it.kind == "keluar" }.map { it.id }.toSet()
                        val invalid = enabled.firstOrNull {
                            it.name.isBlank() || it.qty <= 0 || it.unitPrice <= 0 ||
                                it.categoryId !in expenseCategoryIds
                        }
                        if (invalid != null) {
                            vm.showMessage("Periksa nama, jumlah, harga, dan kategori setiap barang yang dicentang.")
                            return@Button
                        }
                        busy = true
                        scope.launch {
                            val entries = try {
                                enabled.map { item ->
                                    val total = Math.multiplyExact(item.qty.toLong(), item.unitPrice)
                                    val transaction = Transaction(
                                        kind = "keluar", amount = total, date = receiptDate,
                                        categoryId = item.categoryId, walletId = wid,
                                        note = if (storeName.isNotBlank()) storeName else "Struk",
                                        priceItemName = item.name.trim(), priceItemQuantity = item.qty,
                                        priceItemUnitPrice = item.unitPrice, priceItemVariant = null,
                                        priceItemSource = "struk",
                                        enteredBy = me?.role ?: "suami", space = settings.activeSpace
                                    )
                                    val price = PriceEntry(
                                        itemKey = item.name.trim().lowercase() + "|",
                                        itemName = item.name.trim(), quantity = item.qty,
                                        unitPrice = item.unitPrice, date = receiptDate,
                                        source = "struk", space = settings.activeSpace,
                                        enteredBy = me?.role ?: "suami"
                                    )
                                    transaction to price
                                }
                            } catch (_: ArithmeticException) {
                                vm.showMessage("Jumlah dan harga salah satu barang terlalu besar.")
                                busy = false
                                return@launch
                            }

                            when (val result = vm.repo.addReceiptTransactionsAtomically(entries)) {
                                is AppRepository.AddResult.Ok -> {
                                    busy = false
                                    vm.showMessage("${enabled.size} barang berhasil disimpan sebagai Uang Keluar.")
                                    onDone()
                                }
                                is AppRepository.AddResult.Error -> {
                                    busy = false
                                    vm.showMessage(result.message)
                                }
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(56.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Navy),
                    enabled = !busy,
                    shape = ButtonShape
                ) {
                    if (busy) {
                        androidx.compose.material3.CircularProgressIndicator(modifier = Modifier.size(20.dp), color = androidx.compose.ui.graphics.Color.White)
                        Spacer(Modifier.width(8.dp))
                    }
                    Text("OK, Simpan Semua", fontSize = 16.sp)
                }
                SpacerH(8)
                OutlinedButton(
                    onClick = { showResetConfirm = true },
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    enabled = !busy,
                    shape = ButtonShape
                ) { Text("Ulangi dari awal") }
                SpacerH(8)
                OutlinedButton(
                    onClick = onDone,
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    enabled = !busy,
                    shape = ButtonShape
                ) { Text("Batalkan") }
                SpacerH(24)
            }
        } else if (strips.isNotEmpty()) {
            // P1-15: OCR gagal — ada tombol "Coba lagi".
            item {
                EmptyState(
                    "Tidak ada baris barang yang terbaca dari foto ini. Coba foto yang lebih terang dan lurus.",
                    "Coba lagi"
                ) { items = emptyList(); strips = emptyList(); receiptTotal = 0L; ocrFailed = false; status = "Ambil foto struk dengan kamera, atau pilih dari galeri." }
            }
        }
    }

    if (categoryPickerIndex != null) {
        val normalizedQuery = categorySearch.trim().lowercase()
        val filteredCategories = categoryOptions.filter { option ->
            val parentName = option.parentId?.let { parentId ->
                categories.firstOrNull { it.id == parentId }?.name.orEmpty()
            }.orEmpty()
            normalizedQuery.isBlank() ||
                option.name.lowercase().contains(normalizedQuery) ||
                parentName.lowercase().contains(normalizedQuery)
        }
        AlertDialog(
            onDismissRequest = { categoryPickerIndex = null },
            title = { Text("Pilih kategori pengeluaran") },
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
                        Text("Tidak ada kategori yang cocok. Coba kata kunci lain.", color = AbuTeks)
                    } else {
                        LazyColumn(modifier = Modifier.height(340.dp)) {
                            items(filteredCategories, key = { it.id }) { option ->
                                val parentName = option.parentId?.let { parentId ->
                                    categories.firstOrNull { it.id == parentId }?.name
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            val targetIndex = categoryPickerIndex
                                            if (targetIndex != null && targetIndex in items.indices) {
                                                items = items.toMutableList().also { current ->
                                                    current[targetIndex] = current[targetIndex].copy(categoryId = option.id)
                                                }
                                            }
                                            categoryPickerIndex = null
                                        }
                                        .padding(vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    CategoryIconChip(option.icon, option.color, 32)
                                    Spacer(Modifier.width(10.dp))
                                    Column {
                                        Text(option.name, fontWeight = FontWeight.Medium)
                                        if (parentName != null) {
                                            Text(parentName, fontSize = 12.sp, color = AbuTeks)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { categoryPickerIndex = null }) { Text("Tutup") }
            },
            shape = DialogShape
        )
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text("Ulangi dari awal?") },
            text = { Text("Semua barang hasil baca struk ini akan dihapus dan kamu mulai memotret lagi dari awal.") },
            confirmButton = {
                Button(
                    onClick = {
                        items = emptyList(); strips = emptyList(); receiptTotal = 0L; ocrFailed = false
                        receiptDate = todayIso(); receiptDateManuallySelected = false
                        storeName = ""
                        status = "Ambil foto struk dengan kamera, atau pilih dari galeri."
                        showResetConfirm = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Merah)
                ) { Text("Ya, Ulangi") }
            },
            dismissButton = { TextButton(onClick = { showResetConfirm = false }) { Text("Batalkan") } },
            shape = DialogShape
        )
    }

    if (showDatePicker) {
        val state = androidx.compose.material3.rememberDatePickerState(
            initialSelectedDateMillis = try {
                java.time.LocalDate.parse(receiptDate).atStartOfDay(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()
            } catch (e: Exception) {
                System.currentTimeMillis()
            }
        )
        androidx.compose.material3.DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let {
                        receiptDate = java.time.Instant.ofEpochMilli(it).atZone(java.time.ZoneId.systemDefault()).toLocalDate().toString()
                        receiptDateManuallySelected = true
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

@Composable
private fun CameraPreview(
    onCaptureReady: (ImageCapture) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    Box(modifier = modifier) {
        AndroidView(
            factory = { ctx ->
                val previewView = PreviewView(ctx).apply {
                    scaleType = PreviewView.ScaleType.FIT_CENTER
                }
                val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
                cameraProviderFuture.addListener({
                    val provider = cameraProviderFuture.get()
                    val preview = Preview.Builder().build().also {
                        it.setSurfaceProvider(previewView.surfaceProvider)
                    }
                    // Prioritaskan detail teks struk. Decoder akan membatasi
                    // ukuran bitmap setelah file selesai ditulis.
                    val capture = ImageCapture.Builder()
                        .setCaptureMode(ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY)
                        .setJpegQuality(95)
                        .setTargetRotation(previewView.display?.rotation ?: android.view.Surface.ROTATION_0)
                        .build()
                    onCaptureReady(capture)
                    try {
                        provider.unbindAll()
                        provider.bindToLifecycle(
                            lifecycleOwner, CameraSelector.DEFAULT_BACK_CAMERA, preview, capture
                        )
                    } catch (_: Exception) {
                        // Kamera tidak tersedia di HP ini.
                    }
                }, ContextCompat.getMainExecutor(ctx))
                previewView
            },
            modifier = Modifier.fillMaxSize()
        )
        // Panduan visual agar seluruh sisi kertas masuk bingkai. Overlay
        // tidak menyimpan atau memotong foto; koreksi manual tetap menjadi
        // fitur lanjutan.
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.72f)
                .padding(horizontal = 24.dp)
                .border(2.dp, Color.White.copy(alpha = 0.92f), RoundedCornerShape(12.dp))
                .align(Alignment.Center)
        )
        Text(
            "Masukkan seluruh tepi struk ke dalam bingkai",
            color = Color.White,
            fontSize = 12.sp,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 12.dp)
        )
    }
}

private const val MAX_OCR_IMAGE_DIMENSION = 2600

/**
 * Baca gambar dua tahap agar foto kamera 12–50 MP tidak langsung dimuat
 * penuh ke heap. Batas 2600 px mempertahankan detail teks struk sekaligus
 * menjaga konsumsi memori tetap terkendali pada perangkat RAM rendah.
 */
private fun loadBitmap(context: Context, uri: Uri): Bitmap? {
    return try {
        // Baca dimensi tanpa mengalokasikan pixel buffer.
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { input ->
            BitmapFactory.decodeStream(input, null, bounds)
        }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        // Batasi alokasi gambar besar sebelum decode sebenarnya.
        var sampleSize = 1
        val longestSide = maxOf(bounds.outWidth, bounds.outHeight)
        while (longestSide / sampleSize > MAX_OCR_IMAGE_DIMENSION) {
            sampleSize *= 2
        }
        val options = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val decoded = context.contentResolver.openInputStream(uri)?.use { input ->
            BitmapFactory.decodeStream(input, null, options)
        } ?: return null

        // BitmapFactory mengabaikan tag orientasi JPEG. Baca EXIF secara
        // terpisah agar foto portrait/landscape dan kamera depan yang mirror
        // tidak dikirim ke ML Kit dalam posisi menyamping/terbalik.
        val orientation = context.contentResolver.openInputStream(uri)?.use { input ->
            ExifInterface(input).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL
            )
        } ?: ExifInterface.ORIENTATION_NORMAL

        val transform = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> transform.setScale(-1f, 1f)
            ExifInterface.ORIENTATION_ROTATE_180 -> transform.setRotate(180f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> {
                transform.setRotate(180f)
                transform.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_TRANSPOSE -> {
                transform.setRotate(90f)
                transform.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_ROTATE_90 -> transform.setRotate(90f)
            ExifInterface.ORIENTATION_TRANSVERSE -> {
                transform.setRotate(-90f)
                transform.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_ROTATE_270 -> transform.setRotate(-90f)
        }

        if (orientation == ExifInterface.ORIENTATION_NORMAL ||
            orientation == ExifInterface.ORIENTATION_UNDEFINED
        ) {
            decoded
        } else {
            val oriented = Bitmap.createBitmap(
                decoded, 0, 0, decoded.width, decoded.height, transform, true
            )
            if (oriented !== decoded && !decoded.isRecycled) decoded.recycle()
            oriented
        }
    } catch (_: Exception) {
        null
    }
}

/** OCR on-device dengan ML Kit, lalu kembalikan baris-baris teks struk. */
private suspend fun processBitmap(
    context: Context,
    bitmap: Bitmap,
    onLines: (List<String>) -> Unit,
    onTotal: (Long) -> Unit
) {
    try {
        // ML Kit diinisialisasi hanya saat fitur struk pertama kali dipakai.
        MlKit.initialize(context)
        val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        try {
            val image = InputImage.fromBitmap(bitmap, 0)
            val result = kotlinx.coroutines.suspendCancellableCoroutine<com.google.mlkit.vision.text.Text> { cont ->
                recognizer.process(image)
                    .addOnSuccessListener { if (cont.isActive) cont.resume(it) {} }
                    .addOnFailureListener { if (cont.isActive) cont.resumeWith(Result.failure(it)) }
            }
            val lines = result.textBlocks.flatMap { it.lines }.map { it.text }
            onLines(lines)

            guessReceiptTotal(lines)?.let(onTotal)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            onLines(emptyList())
        } finally {
            recognizer.close()
        }
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (_: Exception) {
        // ML Kit tidak tersedia / gagal diinisialisasi: jangan jatuhkan aplikasi.
        onLines(emptyList())
    } finally {
        // Bitmap bersifat sementara: lepaskan setelah OCR agar multi-foto
        // tidak menumpuk beberapa gambar besar di memori.
        if (!bitmap.isRecycled) bitmap.recycle()
    }
}
