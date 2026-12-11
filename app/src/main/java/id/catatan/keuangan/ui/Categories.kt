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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.catatan.keuangan.data.AppRepository
import id.catatan.keuangan.data.Category
import id.catatan.keuangan.data.CategoryCatalog
import id.catatan.keuangan.data.orderedCategoriesForPicker
import kotlinx.coroutines.launch

// ---------------------------------------------------------------------------
// Tambah Kategori Sendiri — sama seperti aplikasi web: nama (maks. 30 huruf),
// jenis Uang Masuk / Uang Keluar, pilih ikon yang sesuai, pilih warna,
// (code 6) pilih induk bila ini sub-kategori (boleh kosong).
// Kategori buatan disimpan dengan isCustom = true dan id mulai 29.
// ---------------------------------------------------------------------------

@Composable
fun AddCategoryDialog(
    vm: AppViewModel,
    initialKind: String = "keluar",
    onClose: () -> Unit,
    onSaved: (Long) -> Unit = {}
) {
    val scope = rememberCoroutineScope()
    val categories by vm.categories.collectAsStateWithLifecycle()
    var name by remember { mutableStateOf("") }
    var kind by remember { mutableStateOf(if (initialKind == "masuk") "masuk" else "keluar") }
    var iconKey by remember { mutableStateOf(CategoryCatalog.DEFAULT_ICON) }
    var colorHex by remember { mutableStateOf(CategoryCatalog.DEFAULT_COLOR) }
    var parentId by remember { mutableStateOf<Long?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var saving by remember { mutableStateOf(false) }

    val iconLabel = CategoryCatalog.iconOptions.firstOrNull { it.key == iconKey }?.label ?: ""
    val colorLabel = CategoryCatalog.colorOptions.firstOrNull { it.hex == colorHex }?.label ?: ""
    // Calon induk: kategori tingkat atas dari jenis yang sama (sub-kategori
    // hanya satu tingkat — induk tidak boleh sudah punya induk).
    val byId = categories.associateBy { it.id }
    val parentCandidates = categories.filter { it.kind == kind && it.parentId == null }.sortedBy { it.id }
    val canSave = name.isNotBlank() && !saving

    AlertDialog(
        onDismissRequest = onClose,
        title = { Text("Tambah Kategori") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(CategoryCatalog.MAX_NAME_LENGTH) },
                    label = { Text("Nama kategori (mis. Oli Motor)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    supportingText = { Text("${name.length}/${CategoryCatalog.MAX_NAME_LENGTH}") },
                    isError = error != null
                )
                SpacerH(8)
                Text("Jenis", fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for ((k, label) in listOf("keluar" to "Uang Keluar", "masuk" to "Uang Masuk")) {
                        FilterChip(
                            selected = kind == k,
                            onClick = { kind = k; parentId = null },
                            label = { Text(label) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = BiruMuda, selectedLabelColor = Navy)
                        )
                    }
                }
                SpacerH(8)
                Text("Masuk ke kategori induk (boleh kosong)", fontWeight = FontWeight.Bold)
                Text(
                    "Kalau kategori ini bagian dari kategori lain — mis. Oli Motor bagian dari Motor — pilih induknya. Kosong berarti kategori sendiri.",
                    fontSize = 12.sp, color = AbuTeks
                )
                SpacerH(4)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = parentId == null,
                            onClick = { parentId = null },
                            label = { Text("Tanpa induk") },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = BiruMuda, selectedLabelColor = Navy)
                        )
                    }
                    items(parentCandidates) { p ->
                        FilterChip(
                            selected = parentId == p.id,
                            onClick = { parentId = p.id },
                            label = { Text(p.name) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = BiruMuda, selectedLabelColor = Navy)
                        )
                    }
                }
                SpacerH(8)
                Text("Ikon — pilih yang paling cocok", fontWeight = FontWeight.Bold)
                SpacerH(4)
                // P2-9: dulu LazyVerticalGrid 208dp di dalam kolom scroll
                // (nested scroll) + jarak 4dp < 8dp (P1-8). Sekarang baris
                // biasa 4 kolom, jarak 8dp, tanpa scroll bersarang.
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (row in CategoryCatalog.iconOptions.chunked(4)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            for (opt in row) {
                                val selected = iconKey == opt.key
                                Box(
                                    modifier = Modifier
                                        .size(56.dp)
                                        .clip(CircleShape)
                                        .background(if (selected) BiruMuda else Color.Transparent)
                                        .border(
                                            if (selected) 2.dp else 0.dp,
                                            if (selected) Navy else Color.Transparent,
                                            CircleShape
                                        )
                                        .clickable { iconKey = opt.key },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = categoryIcon(opt.key),
                                        contentDescription = opt.label,
                                        tint = parseColor(colorHex),
                                        modifier = Modifier.size(28.dp)
                                    )
                                }
                            }
                        }
                    }
                }
                Text("Ikon terpilih: $iconLabel", fontSize = 12.sp, color = AbuTeks)
                SpacerH(8)
                Text("Warna", fontWeight = FontWeight.Bold)
                SpacerH(4)
                // P1-8: lingkaran warna 48dp (dulu 40dp).
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(CategoryCatalog.colorOptions) { c ->
                        val selected = colorHex == c.hex
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(parseColor(c.hex))
                                .border(
                                    if (selected) 3.dp else 0.dp,
                                    if (selected) Navy else Color.Transparent,
                                    CircleShape
                                )
                                .clickable { colorHex = c.hex },
                            contentAlignment = Alignment.Center
                        ) {
                            if (selected) {
                                Icon(Icons.Filled.Check, contentDescription = null, tint = initialTextColor(c.hex), modifier = Modifier.size(20.dp))
                            }
                        }
                    }
                }
                Text("Warna terpilih: $colorLabel", fontSize = 12.sp, color = AbuTeks)
                SpacerH(8)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Pratinjau: ", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    CategoryIconChip(iconKey, colorHex, 36)
                    Spacer(Modifier.width(8.dp))
                    Text(name.ifBlank { "Nama kategori" }, fontSize = 13.sp)
                }
                if (error != null) {
                    SpacerH(8)
                    Text(error!!, color = Merah, fontSize = 13.sp)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    saving = true
                    scope.launch {
                        when (val r = vm.repo.addCategory(name, kind, iconKey, colorHex, parentId)) {
                            is AppRepository.AddResult.Ok -> {
                                vm.showMessage("Kategori \"$name\" sudah ditambah.")
                                onSaved(r.id)
                                onClose()
                            }
                            is AppRepository.AddResult.Error -> { error = r.message; saving = false }
                        }
                    }
                },
                enabled = canSave,
                colors = ButtonDefaults.buttonColors(containerColor = Navy)
            ) { Text("Simpan") }
        },
        dismissButton = { TextButton(onClick = onClose) { Text("Batalkan") } },
        shape = DialogShape
    )
}

// ---------------------------------------------------------------------------
// Kelola Kategori — daftar semua kategori (bawaan + buatan sendiri),
// berkelompok induk → anak, dengan pencarian. Bawaan tidak bisa dihapus;
// buatan sendiri bisa dihapus selama belum dipakai (dan tidak punya anak).
// ---------------------------------------------------------------------------

@Composable
fun CategoryManageScreen(vm: AppViewModel) {
    val categories by vm.categories.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    var showAdd by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var deleteTarget by remember { mutableStateOf<Category?>(null) }
    var deleteError by remember { mutableStateOf<String?>(null) }

    val byId = categories.associateBy { it.id }
    val filtered = if (query.isBlank()) categories else categories.filter {
        it.name.contains(query.trim(), ignoreCase = true)
    }
    val keluar = orderedCategoriesForPicker(filtered, "keluar")
    val masuk = orderedCategoriesForPicker(filtered, "masuk")

    LazyColumn(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
        item {
            Text(
                text = "Kategori bawaan tidak bisa dihapus. Kategori buatanmu bisa dihapus selama belum dipakai di catatan, batas belanja, atau tagihan — dan tidak punya sub-kategori.",
                fontSize = 13.sp, color = AbuTeks
            )
            SpacerH(8)
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                label = { Text("Cari kategori") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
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
                Text("Tambah Kategori")
            }
            SpacerH(8)
        }
        if (keluar.isNotEmpty()) {
            item { SectionTitle("Uang Keluar (${keluar.size})") }
            items(keluar) { cat ->
                CategoryManageRow(cat = cat, parentName = cat.parentId?.let { byId[it]?.name }, onDelete = { deleteTarget = cat })
            }
        }
        if (masuk.isNotEmpty()) {
            item { SectionTitle("Uang Masuk (${masuk.size})") }
            items(masuk) { cat ->
                CategoryManageRow(cat = cat, parentName = cat.parentId?.let { byId[it]?.name }, onDelete = { deleteTarget = cat })
            }
        }
        if (keluar.isEmpty() && masuk.isEmpty()) {
            item { EmptyState("Tidak ada kategori yang cocok dengan \"$query\".", "Tambah Kategori") { showAdd = true } }
        }
        item { SpacerH(24) }
    }

    if (showAdd) {
        AddCategoryDialog(vm = vm, initialKind = "keluar", onClose = { showAdd = false })
    }

    if (deleteTarget != null) {
        val cat = deleteTarget!!
        AlertDialog(
            onDismissRequest = { deleteTarget = null; deleteError = null },
            title = { Text("Hapus kategori \"${cat.name}\"?") },
            text = {
                Column {
                    Text("Kategori ini akan dihapus dan tidak bisa dikembalikan. Hanya bisa dihapus bila belum dipakai di catatan, batas belanja, atau tagihan.")
                    if (deleteError != null) {
                        SpacerH(8)
                        Text(deleteError!!, color = Merah, fontSize = 13.sp)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        scope.launch {
                            when (val r = vm.repo.deleteCategory(cat.id)) {
                                is AppRepository.AddResult.Ok -> {
                                    vm.showMessage("Kategori \"${cat.name}\" sudah dihapus.")
                                    deleteTarget = null
                                    deleteError = null
                                }
                                is AppRepository.AddResult.Error -> {
                                    // P1-3: alasan tampil di dialog (bukan
                                    // snackbar yang hilang) — pengguna paham
                                    // kenapa tidak bisa dihapus.
                                    deleteError = r.message
                                }
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Merah)
                ) { Text("Hapus") }
            },
            dismissButton = { TextButton(onClick = { deleteTarget = null; deleteError = null }) { Text("Batalkan") } },
            shape = DialogShape
        )
    }
}

@Composable
private fun CategoryManageRow(
    cat: Category,
    parentName: String?,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier.padding(start = if (parentName != null) 28.dp else 12.dp, end = 12.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CategoryIconChip(cat.icon, cat.color, 36)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (parentName != null) "${parentName} › ${cat.name}" else cat.name,
                    fontWeight = FontWeight.Bold, fontFamily = appFontFamily()
                )
                Text(
                    text = if (cat.isCustom) "Buatan sendiri" else "Bawaan",
                    fontSize = 12.sp, color = AbuTeks
                )
            }
            if (cat.isCustom) {
                IconButton(onClick = onDelete) {
                    Icon(Icons.Filled.Delete, contentDescription = "Hapus kategori ${cat.name}")
                }
            }
        }
    }
}
