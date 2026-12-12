package id.catatan.keuangan.ui

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.catatan.keuangan.data.BackupCodec
import id.catatan.keuangan.data.BackupEncryption
import id.catatan.keuangan.data.BackupSummary
import id.catatan.keuangan.data.exportBackup
import id.catatan.keuangan.data.importBackup
import id.catatan.keuangan.util.formatRupiah
import kotlinx.coroutines.launch
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// ---------------------------------------------------------------------------
// Pengaturan
// ---------------------------------------------------------------------------

@Composable
fun PengaturanScreen(vm: AppViewModel) {
    val context = LocalContext.current
    val settings by vm.settings.collectAsStateWithLifecycle()
    val me by vm.me.collectAsStateWithLifecycle()
    val profiles by vm.profiles.collectAsStateWithLifecycle()
    val scope = androidx.compose.runtime.rememberCoroutineScope()

    var inviteLink by remember { mutableStateOf<String?>(null) }
    var showChangePassword by remember { mutableStateOf(false) }
    var showChangePin by remember { mutableStateOf(false) }
    var showModePicker by remember { mutableStateOf(false) }
    var importSummary by remember { mutableStateOf<BackupSummary?>(null) }
    var importText by remember { mutableStateOf<String?>(null) }
    var importError by remember { mutableStateOf<String?>(null) }
    var encryptedImportBytes by remember { mutableStateOf<ByteArray?>(null) }
    var showImportPassword by remember { mutableStateOf(false) }
    var importPassword by remember { mutableStateOf("") }
    var showExportPassword by remember { mutableStateOf(false) }
    var exportPassword by remember { mutableStateOf("") }
    var exportPasswordConfirm by remember { mutableStateOf("") }
    var exportPasswordError by remember { mutableStateOf<String?>(null) }
    var pendingExportPassword by remember { mutableStateOf<String?>(null) }
    var showUnpairConfirm by remember { mutableStateOf(false) }
    var exportBusy by remember { mutableStateOf(false) }
    var importBusy by remember { mutableStateOf(false) }

    fun acceptImportedBackupText(text: String) {
        BackupCodec.validateRaw(text).fold(
            onSuccess = { summary ->
                importSummary = summary
                importText = text
                importError = null
            },
            onFailure = { error ->
                importError = error.message ?: "File cadangan tidak bisa dibaca."
            }
        )
    }

    // Versi aplikasi dari PackageInfo — bukan hardcode "v1.0.0".
    val appVersion = remember {
        try {
            val info = context.packageManager.getPackageInfo(context.packageName, 0)
            val code = if (android.os.Build.VERSION.SDK_INT >= 28) info.longVersionCode else info.versionCode.toLong()
            "${info.versionName} (kode $code)"
        } catch (_: Exception) {
            "tidak diketahui"
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri ->
        val password = pendingExportPassword
        pendingExportPassword = null
        if (uri != null && password != null) {
            exportBusy = true
            scope.launch {
                try {
                    val dto = exportBackup(vm.repo)
                    val plainBytes = BackupCodec.encode(dto).toByteArray(Charsets.UTF_8)
                    val passwordChars = password.toCharArray()
                    val encrypted = try {
                        BackupEncryption.encrypt(plainBytes, passwordChars)
                    } finally {
                        passwordChars.fill(Char.MIN_VALUE)
                    }
                    val output = context.contentResolver.openOutputStream(uri)
                        ?: throw IOException("Lokasi file tidak bisa ditulis.")
                    output.use {
                        it.write(encrypted)
                        it.flush()
                    }
                    vm.showMessage("Cadangan terenkripsi sudah disimpan. Kata sandinya tidak disimpan aplikasi.")
                } catch (e: Exception) {
                    vm.showMessage("Gagal menyimpan cadangan: ${e.message}")
                } finally {
                    exportBusy = false
                }
            }
        }
    }
    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            importBusy = true
            scope.launch {
                try {
                    val input = context.contentResolver.openInputStream(uri)
                        ?: throw IOException("File tidak bisa dibuka.")
                    val bytes = input.use { BackupEncryption.readBounded(it) }
                    if (BackupEncryption.isEncrypted(bytes)) {
                        encryptedImportBytes = bytes
                        importPassword = ""
                        showImportPassword = true
                    } else {
                        // File JSON v1–v4 lama tetap dapat dipulihkan.
                        acceptImportedBackupText(String(bytes, Charsets.UTF_8))
                    }
                } catch (e: Exception) {
                    importError = e.message ?: "File tidak bisa dibaca."
                } finally {
                    importBusy = false
                }
            }
        }
    }

    val partner = profiles.firstOrNull { it.id != me?.id }
    val inviteActive = settings.inviteStatus == "pending" &&
        (settings.inviteExpiresAt ?: 0L) > System.currentTimeMillis()

    LazyColumn(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
        item {
            SectionTitle("Mode & Undang Pasangan")
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = androidx.compose.material3.MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        text = if (settings.mode == "bersama") "Mode: Bersama Suami Istri" else "Mode: Pribadi Saja",
                        fontWeight = FontWeight.Bold, fontFamily = appFontFamily()
                    )
                    if (settings.bersamaActive && partner != null) {
                        Text(
                            text = "Sudah berdua dengan ${partner.name} (${if (partner.role == "suami") "Suami" else "Istri"}).",
                            fontSize = 13.sp, color = Navy
                        )
                    } else {
                        Text(
                            text = "Belum berdua. Undang pasangan lewat tautan di bawah.",
                            fontSize = 13.sp, color = AbuTeks
                        )
                    }
                    SpacerH(8)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { showModePicker = true }, modifier = Modifier.weight(1f).height(48.dp)) {
                            Text("Ganti Mode")
                        }
                        if (settings.bersamaActive) {
                            OutlinedButton(
                                onClick = { showUnpairConfirm = true },
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) { Text("Lepas Pasangan") }
                        }
                    }
                    SpacerH(12)
                    Text("Undang Pasangan", fontWeight = FontWeight.Bold)
                    Text(
                        text = "Tautan ini hanya berlaku 7 hari dan sekali pakai. Siapa pun yang memegang tautan bisa gabung — bagikan hanya ke pasanganmu. Karena aplikasi ini masih offline, tautan dibuka di HP yang sama.",
                        fontSize = 13.sp, color = AbuTeks
                    )
                    SpacerH(8)
                    if (inviteActive) {
                        Text("Undangan sedang menunggu (berlaku sampai ${formatDate(settings.inviteExpiresAt ?: 0L)}).", fontSize = 13.sp, color = Navy)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = {
                                scope.launch { vm.repo.revokeInvite() }
                            }) { Text("Batalkan Undangan") }
                        }
                    } else {
                        Button(
                            onClick = {
                                scope.launch {
                                    val token = vm.repo.createInviteToken()
                                    inviteLink = "catatankeuangan://undang?token=$token"
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Navy)
                        ) { Text("Buat Tautan Undangan") }
                    }
                    inviteLink?.let { link ->
                        SpacerH(8)
                        Text(link, fontSize = 12.sp, color = AbuTeks)
                        SpacerH(8)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    val send = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_TEXT, "Gabung ke keuangan keluarga kita di Catatan Keuangan: $link")
                                    }
                                    context.startActivity(Intent.createChooser(send, "Bagikan tautan undangan"))
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = Navy)
                            ) { Text("Bagikan") }
                            OutlinedButton(onClick = {
                                val clipboard = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                                clipboard.setPrimaryClip(android.content.ClipData.newPlainText("Tautan Undangan", link))
                                vm.showMessage("Tautan sudah disalin.")
                            }) { Text("Salin Tautan") }
                        }
                    }
                }
            }
            SpacerH(16)
            SectionTitle("Profil & Keamanan")
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = androidx.compose.material3.MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    if (me != null) {
                        Text(me!!.name, fontWeight = FontWeight.Bold, fontFamily = appFontFamily())
                        Text(me!!.email ?: "Belum ada email", fontSize = 13.sp, color = AbuTeks)
                        Text("Peran: ${if (me!!.role == "suami") "Suami" else "Istri"}", fontSize = 13.sp, color = AbuTeks)
                        // Ruang aktif saat ini — dulu tidak ditampilkan.
                        Text("Ruang aktif: ${vm.repo.spaceLabel(settings.activeSpace)}", fontSize = 13.sp, color = AbuTeks)
                    } else {
                        Text("Belum login.", fontSize = 13.sp)
                    }
                    Text(
                        text = "Kata sandi dan PIN pasangan hanya bisa diubah dari loginnya sendiri.",
                        fontSize = 12.sp, color = AbuTeks
                    )
                    SpacerH(8)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { showChangePassword = true }, modifier = Modifier.weight(1f)) {
                            Text("Ganti Kata Sandi")
                        }
                        OutlinedButton(onClick = { showChangePin = true }, modifier = Modifier.weight(1f)) {
                            Text(if (me?.pinHash == null) "Buat PIN" else "Ganti PIN")
                        }
                    }
                }
            }
            SpacerH(16)
            SectionTitle("Salin Data / Pulihkan Data")
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = androidx.compose.material3.MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        "Salin Data membuat file cadangan terenkripsi dengan kata sandi pilihanmu. Pulihkan Data mengganti data di HP ini; file JSON cadangan lama juga masih bisa dibuka.",
                        fontSize = 13.sp, color = AbuTeks
                    )
                    SpacerH(8)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                val stamp = SimpleDateFormat("yyyyMMdd-HHmm", Locale("id")).format(Date())
                                showExportPassword = true
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Navy),
                            modifier = Modifier.weight(1f).height(48.dp),
                            enabled = !exportBusy && !importBusy,
                            shape = ButtonShape
                        ) {
                            if (exportBusy) {
                                CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White)
                                Spacer(Modifier.width(8.dp))
                            }
                            Text("Salin Data")
                        }
                        OutlinedButton(
                            onClick = { importLauncher.launch(arrayOf("*/*")) },
                            modifier = Modifier.weight(1f).height(48.dp),
                            enabled = !exportBusy && !importBusy,
                            shape = ButtonShape
                        ) {
                            if (importBusy) {
                                CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Navy)
                                Spacer(Modifier.width(8.dp))
                            }
                            Text("Pulihkan Data")
                        }
                    }
                }
            }
            SpacerH(16)
            SectionTitle("Tentang")
            Text("Catatan Keuangan $appVersion — aplikasi offline, data hanya di HP ini.", fontSize = 13.sp, color = AbuTeks)
            Text("Libur nasional: SKB 3 Menteri 2025–2027 (lihat layar Kalender).", fontSize = 13.sp, color = AbuTeks)
            Text("Font: Outfit + Work Sans (SIL Open Font License 1.1) — teks lisensi ada di dalam aplikasi.", fontSize = 13.sp, color = AbuTeks)
            SpacerH(16)
            SectionTitle("Catatan Kerusakan")
            CrashLogSection()
            SpacerH(24)
        }
    }

    if (showModePicker) {
        AlertDialog(
            onDismissRequest = { showModePicker = false },
            title = { Text("Pilih Mode") },
            text = {
                Column {
                    Text("Bersama Suami Istri: satu keuangan bersama, bisa undang pasangan lewat tautan.")
                    SpacerH(8)
                    Text("Pribadi Saja: hanya uangmu sendiri. Data bersama disembunyikan, tidak dihapus.")
                }
            },
            confirmButton = {
                Button(onClick = {
                    scope.launch {
                        vm.repo.settings.setMode("bersama")
                        vm.repo.settings.setActiveSpace("bersama")
                    }
                    showModePicker = false
                }) { Text("Bersama Suami Istri") }
            },
            dismissButton = {
                TextButton(onClick = {
                    scope.launch {
                        vm.repo.settings.setMode("pribadi")
                        val mine = if (me?.role == "suami") "pribadi_suami" else "pribadi_istri"
                        vm.repo.settings.setActiveSpace(mine)
                    }
                    showModePicker = false
                }) { Text("Pribadi Saja") }
            }
        )
    }

    if (showChangePassword && me != null) {
        var oldPass by remember { mutableStateOf("") }
        var newPass by remember { mutableStateOf("") }
        var newPass2 by remember { mutableStateOf("") }
        var showOld by remember { mutableStateOf(false) }
        var showNew by remember { mutableStateOf(false) }
        var showNew2 by remember { mutableStateOf(false) }
        var passError by remember { mutableStateOf<String?>(null) }
        var savingPass by remember { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { showChangePassword = false },
            title = { Text("Ganti Kata Sandi") },
            text = {
                Column {
                    OutlinedTextField(
                        value = oldPass, onValueChange = { oldPass = it },
                        label = { Text("Kata sandi lama") },
                        visualTransformation = if (showOld) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { showOld = !showOld }) {
                                Icon(
                                    if (showOld) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                    contentDescription = if (showOld) "Sembunyikan kata sandi lama" else "Lihat kata sandi lama"
                                )
                            }
                        },
                        singleLine = true, modifier = Modifier.fillMaxWidth(),
                        enabled = !savingPass, isError = passError != null
                    )
                    SpacerH(8)
                    OutlinedTextField(
                        value = newPass, onValueChange = { newPass = it },
                        label = { Text("Kata sandi baru (min. 6 huruf/angka)") },
                        visualTransformation = if (showNew) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { showNew = !showNew }) {
                                Icon(
                                    if (showNew) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                    contentDescription = if (showNew) "Sembunyikan kata sandi baru" else "Lihat kata sandi baru"
                                )
                            }
                        },
                        singleLine = true, modifier = Modifier.fillMaxWidth(),
                        enabled = !savingPass, isError = passError != null
                    )
                    SpacerH(8)
                    OutlinedTextField(
                        value = newPass2, onValueChange = { newPass2 = it },
                        label = { Text("Ulangi kata sandi baru") },
                        visualTransformation = if (showNew2) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { showNew2 = !showNew2 }) {
                                Icon(
                                    if (showNew2) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                    contentDescription = if (showNew2) "Sembunyikan ulangan kata sandi" else "Lihat ulangan kata sandi"
                                )
                            }
                        },
                        singleLine = true, modifier = Modifier.fillMaxWidth(),
                        enabled = !savingPass, isError = passError != null
                    )
                    if (passError != null) {
                        SpacerH(8)
                        Text(passError!!, color = Merah, fontSize = 13.sp)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (newPass.length < 6) {
                            passError = "Kata sandi baru minimal 6 huruf/angka."
                            return@Button
                        }
                        if (newPass != newPass2) {
                            passError = "Kata sandi baru tidak sama dengan ulangannya."
                            return@Button
                        }
                        savingPass = true
                        scope.launch {
                            val ok = vm.repo.changePassword(me!!.id, oldPass, newPass)
                            savingPass = false
                            if (ok) {
                                vm.showMessage("Kata sandi sudah diganti.")
                                showChangePassword = false
                            } else {
                                passError = "Kata sandi lama salah."
                            }
                        }
                    },
                    enabled = !savingPass && oldPass.isNotBlank() && newPass.isNotBlank() && newPass2.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = Navy)
                ) {
                    if (savingPass) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White)
                        Spacer(Modifier.width(8.dp))
                    }
                    Text("Simpan")
                }
            },
            dismissButton = { TextButton(onClick = { showChangePassword = false }) { Text("Batalkan") } },
            shape = DialogShape
        )
    }

    if (showChangePin && me != null) {
        // Profil yang daftar tanpa PIN (alur daftar baru): tidak ada PIN lama.
        val hasPin = me!!.pinHash != null
        var oldPin by remember { mutableStateOf("") }
        var newPin by remember { mutableStateOf("") }
        var pinError by remember { mutableStateOf<String?>(null) }
        var savingPin by remember { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { showChangePin = false },
            title = { Text(if (hasPin) "Ganti PIN" else "Buat PIN") },
            text = {
                Column {
                    if (!hasPin) {
                        Text(
                            "PIN dipakai saat aplikasi terkunci otomatis setelah 5 menit tidak dipakai.",
                            fontSize = 13.sp, color = AbuTeks
                        )
                        SpacerH(8)
                    }
                    if (hasPin) {
                        OutlinedTextField(
                            value = oldPin, onValueChange = { oldPin = it.filter { c -> c.isDigit() }.take(6) },
                            label = { Text("PIN lama") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                            visualTransformation = PasswordVisualTransformation(),
                            singleLine = true, modifier = Modifier.fillMaxWidth(),
                            enabled = !savingPin, isError = pinError != null
                        )
                        SpacerH(8)
                    }
                    OutlinedTextField(
                        value = newPin, onValueChange = { newPin = it.filter { c -> c.isDigit() }.take(6) },
                        label = { Text(if (hasPin) "PIN baru (4–6 angka)" else "PIN (4–6 angka)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true, modifier = Modifier.fillMaxWidth(),
                        enabled = !savingPin, isError = pinError != null
                    )
                    if (pinError != null) {
                        SpacerH(8)
                        Text(pinError!!, color = Merah, fontSize = 13.sp)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (newPin.length !in 4..6) {
                            pinError = "PIN baru harus 4–6 angka."
                            return@Button
                        }
                        savingPin = true
                        scope.launch {
                            if (!hasPin) {
                                vm.repo.setPin(me!!.id, newPin)
                                vm.showMessage("PIN sudah dibuat.")
                                showChangePin = false
                            } else {
                                val ok = vm.repo.changePin(me!!.id, oldPin, newPin)
                                savingPin = false
                                if (ok) {
                                    vm.showMessage("PIN sudah diganti.")
                                    showChangePin = false
                                } else {
                                    pinError = "PIN lama salah."
                                }
                            }
                        }
                    },
                    enabled = !savingPin && newPin.length in 4..6,
                    colors = ButtonDefaults.buttonColors(containerColor = Navy)
                ) {
                    if (savingPin) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White)
                        Spacer(Modifier.width(8.dp))
                    }
                    Text("Simpan")
                }
            },
            dismissButton = { TextButton(onClick = { showChangePin = false }) { Text("Batalkan") } },
            shape = DialogShape
        )
    }

    if (showExportPassword) {
        AlertDialog(
            onDismissRequest = {
                showExportPassword = false
                exportPassword = ""
                exportPasswordConfirm = ""
                exportPasswordError = null
            },
            title = { Text("Lindungi cadangan") },
            text = {
                Column {
                    Text("Buat kata sandi minimal 8 karakter. Kata sandi ini tidak disimpan aplikasi dan tidak bisa dipulihkan bila terlupa.")
                    SpacerH(8)
                    OutlinedTextField(
                        value = exportPassword,
                        onValueChange = { exportPassword = it.take(128); exportPasswordError = null },
                        label = { Text("Kata sandi cadangan") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        modifier = Modifier.fillMaxWidth(),
                        isError = exportPasswordError != null
                    )
                    SpacerH(8)
                    OutlinedTextField(
                        value = exportPasswordConfirm,
                        onValueChange = { exportPasswordConfirm = it.take(128); exportPasswordError = null },
                        label = { Text("Ulangi kata sandi") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        modifier = Modifier.fillMaxWidth(),
                        isError = exportPasswordError != null
                    )
                    if (exportPasswordError != null) {
                        SpacerH(8)
                        Text(exportPasswordError!!, color = Merah, fontSize = 13.sp)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        when {
                            exportPassword.length < BackupEncryption.MIN_PASSWORD_LENGTH ->
                                exportPasswordError = "Kata sandi minimal 8 karakter."
                            exportPassword != exportPasswordConfirm ->
                                exportPasswordError = "Ulangan kata sandi belum sama."
                            else -> {
                                pendingExportPassword = exportPassword
                                exportPassword = ""
                                exportPasswordConfirm = ""
                                exportPasswordError = null
                                showExportPassword = false
                                val stamp = SimpleDateFormat("yyyyMMdd-HHmm", Locale("id")).format(Date())
                                exportLauncher.launch("catatan-keuangan-$stamp.ckbackup")
                            }
                        }
                    },
                    enabled = exportPassword.length >= BackupEncryption.MIN_PASSWORD_LENGTH &&
                        exportPassword == exportPasswordConfirm,
                    colors = ButtonDefaults.buttonColors(containerColor = Navy)
                ) { Text("Lanjutkan") }
            },
            dismissButton = {
                TextButton(onClick = {
                    showExportPassword = false
                    exportPassword = ""
                    exportPasswordConfirm = ""
                    exportPasswordError = null
                }) { Text("Batalkan") }
            },
            shape = DialogShape
        )
    }

    if (showImportPassword && encryptedImportBytes != null) {
        AlertDialog(
            onDismissRequest = {
                showImportPassword = false
                encryptedImportBytes = null
                importPassword = ""
            },
            title = { Text("Buka cadangan") },
            text = {
                Column {
                    Text("Masukkan kata sandi yang dibuat saat cadangan ini disimpan.")
                    SpacerH(8)
                    OutlinedTextField(
                        value = importPassword,
                        onValueChange = { importPassword = it.take(128) },
                        label = { Text("Kata sandi cadangan") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val encryptedBytes = encryptedImportBytes ?: return@Button
                        val passwordChars = importPassword.toCharArray()
                        importPassword = ""
                        showImportPassword = false
                        importBusy = true
                        scope.launch {
                            try {
                                val plainBytes = BackupEncryption.decrypt(encryptedBytes, passwordChars)
                                acceptImportedBackupText(String(plainBytes, Charsets.UTF_8))
                            } catch (e: Exception) {
                                importError = e.message ?: "Kata sandi salah atau file cadangan rusak."
                            } finally {
                                encryptedImportBytes = null
                                importBusy = false
                            }
                        }
                    },
                    enabled = importPassword.length >= BackupEncryption.MIN_PASSWORD_LENGTH,
                    colors = ButtonDefaults.buttonColors(containerColor = Navy)
                ) { Text("Buka Cadangan") }
            },
            dismissButton = {
                TextButton(onClick = {
                    showImportPassword = false
                    encryptedImportBytes = null
                    importPassword = ""
                }) { Text("Batalkan") }
            },
            shape = DialogShape
        )
    }

    if (importSummary != null && importText != null) {
        val s = importSummary!!
        AlertDialog(
            onDismissRequest = { importSummary = null; importText = null },
            title = { Text("Pulihkan Data?") },
            text = {
                Column {
                    Text("File ini berisi:")
                    Text("• ${s.transactionCount} catatan uang")
                    Text("• ${s.walletCount} dompet")
                    Text("• ${s.categoryCount} kategori")
                    Text("• ${s.profileCount} profil")
                    Text("• Mode: ${if (s.mode == "bersama") "Bersama Suami Istri" else "Pribadi Saja"} (versi ${s.version})")
                    SpacerH(8)
                    Text(
                        "Semua data di HP ini akan DIGANTI dengan isi file. Lanjutkan?",
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val text = importText!!
                    scope.launch {
                        try {
                            val dto = BackupCodec.parse(text)
                            vm.beginRestore()
                            importBackup(vm.repo, dto)
                            vm.completeRestore()
                            vm.showMessage("Data sudah dipulihkan dari file.")
                        } catch (e: Exception) {
                            vm.showMessage("Gagal memulihkan: ${e.message}")
                            // A Room commit may have completed before a DataStore
                            // failure. Re-run the durable recovery protocol now.
                            vm.retryInitialization()
                        }
                        importSummary = null
                        importText = null
                    }
                }) { Text("Ya, Ganti Semua Data") }
            },
            dismissButton = { TextButton(onClick = { importSummary = null; importText = null }) { Text("Batalkan") } }
        )
    }

    if (importError != null) {
        AlertDialog(
            onDismissRequest = { importError = null },
            title = { Text("File Ditolak") },
            text = {
                Column {
                    Text(importError!!)
                    SpacerH(8)
                    Text(
                        "Pilih file .ckbackup dari Salin Data atau file JSON cadangan lama v1–v4. File lain — mis. foto, PDF, atau cadangan aplikasi lain — tidak bisa dipulihkan.",
                        fontSize = 13.sp, color = AbuTeks
                    )
                }
            },
            confirmButton = { TextButton(onClick = { importError = null }) { Text("Mengerti") } },
            shape = DialogShape
        )
    }

    // Lepas Pasangan harus dikonfirmasi — dulu langsung jalan sekali ketuk.
    if (showUnpairConfirm && partner != null) {
        AlertDialog(
            onDismissRequest = { showUnpairConfirm = false },
            title = { Text("Lepas pasangan?") },
            text = {
                Text(
                    "Kamu akan beralih ke mode Pribadi Saja. ${partner.name} tidak bisa lagi melihat atau mencatat di keuangan bersama. " +
                        "Data bersama disembunyikan, tidak dihapus — pasangan bisa diundang lagi nanti lewat tautan."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showUnpairConfirm = false
                        scope.launch {
                            vm.repo.settings.setBersamaActive(false)
                            vm.repo.settings.setMode("pribadi")
                            vm.showMessage("Sekarang mode Pribadi Saja. Data bersama disembunyikan, tidak dihapus.")
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Merah)
                ) { Text("Ya, Lepas Pasangan") }
            },
            dismissButton = { TextButton(onClick = { showUnpairConfirm = false }) { Text("Batalkan") } },
            shape = DialogShape
        )
    }
}

private fun formatDate(epochMs: Long): String {
    return SimpleDateFormat("d MMMM yyyy", Locale("id")).format(Date(epochMs))
}

// ---------------------------------------------------------------------------
// Setup awal, Login, Kunci PIN, Terima Undangan
// ---------------------------------------------------------------------------

@Composable
// ---------------------------------------------------------------------------
// Alur pertama (first open) — standar onboarding aplikasi keuangan:
// sambutan → daftar minimal → mode → undang pasangan. Tanpa dinding izin,
// tanpa tur panjang. PIN TIDAK ditanyakan di sini (hanya untuk buka kunci;
// dibuat nanti di Pengaturan → Profil & Keamanan → "Buat PIN").
// Daftar vs Masuk selalu terlihat jelas di tiap langkah.
// ---------------------------------------------------------------------------

fun SetupScreen(vm: AppViewModel, onFinished: () -> Unit, onLogin: () -> Unit = {}) {
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    var step by remember { mutableIntStateOf(0) } // 0 sambutan, 1 daftar, 2 mode, 3 undang
    var mode by remember { mutableStateOf("bersama") }
    var name by remember { mutableStateOf("") }
    var role by remember { mutableStateOf("suami") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var registeredId by remember { mutableStateOf<Long?>(null) }
    var inviteLink by remember { mutableStateOf<String?>(null) }
    var registering by remember { mutableStateOf(false) }
    var linkCopied by remember { mutableStateOf(false) }
    val context = LocalContext.current

    // Selesai: baru di sini setupDone=true, supaya langkah undang (3) sempat
    // tampil. Dulu setupDone di-set SEBELUM tautan dibuat, sehingga
    // SetupScreen langsung tertutup dan kartu undangannya tidak pernah terlihat.
    fun finishSetup() {
        scope.launch {
            vm.repo.settings.setSetupDone(true)
            onFinished()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        when (step) {
            0 -> {
                SpacerH(32)
                // P2-3: Jolly (ikon aplikasi) di layar sambutan.
                // Logo dekoratif: nama aplikasi sudah tertulis persis di
                // bawahnya, jadi disembunyikan dari TalkBack (pro-rules:
                // ikon dekoratif di samping teks yang terlihat).
                androidx.compose.foundation.Image(
                    painter = androidx.compose.ui.res.painterResource(id.catatan.keuangan.R.drawable.jolly_logo),
                    contentDescription = null,
                    modifier = Modifier.size(72.dp).testTag("LogoJolly")
                )
                SpacerH(16)
                Text("Catatan Keuangan", style = androidx.compose.material3.MaterialTheme.typography.headlineMedium)
                SpacerH(8)
                Text(
                    "Catat uang masuk dan keluar rumah tangga — berapa sisa bulan ini, langsung kelihatan.",
                    fontSize = 16.sp, color = Tinta
                )
                SpacerH(8)
                Text(
                    "Semua tersimpan di HP ini saja, tanpa internet dan tanpa server. Kamu dan pasangan memakai satu keuangan bersama, dan tiap catatan diberi nama siapa yang mencatat.",
                    fontSize = 14.sp, color = AbuTeks
                )
                SpacerH(24)
                Button(
                    onClick = { step = 1 },
                    modifier = Modifier.fillMaxWidth().height(56.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Navy)
                ) { Text("Daftar", fontSize = 16.sp) }
                SpacerH(8)
                // Target sentuh >= 48dp (pro-rules, Android): TextButton
                // M3 default-nya 40dp — dipaksa 48dp di sini.
                TextButton(onClick = onLogin, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                    Text("Sudah punya akun? Masuk", fontSize = 15.sp, color = BiruAksen)
                }
                SpacerH(16)
                Text(
                    "Sudah pernah memakai dan punya file cadangan? Daftar dulu, lalu pulihkan dari Pengaturan → Salin Data / Pulihkan Data.",
                    fontSize = 12.sp, color = AbuTeks
                )
                SpacerH(24)
            }
            1 -> {
                SpacerH(16)
                Text("Buat akunmu", style = androidx.compose.material3.MaterialTheme.typography.headlineSmall)
                SpacerH(4)
                Text(
                    "Cuma ini yang dibutuhkan. PIN untuk buka kunci bisa dibuat nanti di Pengaturan.",
                    fontSize = 13.sp, color = AbuTeks
                )
                SpacerH(16)
                OutlinedTextField(
                    value = name, onValueChange = { name = it.take(50) },
                    label = { Text("Nama") }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                    supportingText = { Text("${name.length}/50") }
                )
                SpacerH(8)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for ((k, label) in listOf("suami" to "Suami", "istri" to "Istri")) {
                        FilterChip(
                            selected = role == k, onClick = { role = k }, label = { Text(label) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = BiruMuda, selectedLabelColor = Navy)
                        )
                    }
                }
                SpacerH(8)
                OutlinedTextField(
                    value = email, onValueChange = { email = it },
                    label = { Text("Email") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    singleLine = true, modifier = Modifier.fillMaxWidth()
                )
                SpacerH(8)
                OutlinedTextField(
                    value = password, onValueChange = { password = it },
                    label = { Text("Kata sandi (min. 6 huruf/angka)") },
                    visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { showPassword = !showPassword }) {
                            Icon(
                                if (showPassword) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                contentDescription = if (showPassword) "Sembunyikan kata sandi" else "Lihat kata sandi"
                            )
                        }
                    },
                    singleLine = true, modifier = Modifier.fillMaxWidth()
                )
                if (error != null) {
                    SpacerH(8)
                    Text(error!!, color = Merah, fontSize = 13.sp)
                }
                SpacerH(16)
                Button(
                    onClick = {
                        // Profil sudah dibuat (pengguna menekan Kembali dari
                        // langkah mode): jangan buat duplikat, lanjut saja.
                        if (registeredId != null) { step = 2; return@Button }
                        registering = true
                        scope.launch {
                            error = null
                            val cleanEmail = email.trim().lowercase()
                            if (name.isBlank()) { error = "Isi dulu namamu."; registering = false; return@launch }
                            // P2-20: validasi email lebih ketat dari contains("@").
                            if (!isValidEmail(cleanEmail)) { error = "Emailnya belum benar. Contoh: nama@email.com"; registering = false; return@launch }
                            if (password.length < 6) { error = "Kata sandi minimal 6 huruf/angka."; registering = false; return@launch }
                            if (vm.repo.profileByEmail(cleanEmail) != null) {
                                error = "Email ini sudah dipakai. Ketuk \"Masuk\" di bawah kalau ini akunmu."
                                registering = false
                                return@launch
                            }
                            val id = vm.repo.createProfile(name.trim(), role, cleanEmail, password, null)
                            registeredId = id
                            vm.repo.settings.setLoggedInProfile(id)
                            vm.repo.settings.touchActive()
                            registering = false
                            step = 2
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(56.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Navy),
                    enabled = !registering,
                    shape = ButtonShape
                ) {
                    if (registering) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White)
                        Spacer(Modifier.width(8.dp))
                    }
                    Text(if (registeredId != null) "Lanjut" else "Daftar", fontSize = 16.sp)
                }
                SpacerH(8)
                // Target sentuh >= 48dp (pro-rules, Android) — sama
                // seperti langkah sambutan.
                TextButton(onClick = onLogin, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                    Text("Sudah punya akun? Masuk", fontSize = 15.sp, color = BiruAksen)
                }
                SpacerH(8)
                OutlinedButton(onClick = { step = 0 }, modifier = Modifier.fillMaxWidth().height(48.dp)) { Text("Kembali") }
                SpacerH(24)
            }
            2 -> {
                SpacerH(16)
                Text("Mau dipakai berdua atau sendiri dulu?", style = androidx.compose.material3.MaterialTheme.typography.headlineSmall)
                SpacerH(4)
                Text("Bisa diubah nanti di Pengaturan.", fontSize = 13.sp, color = AbuTeks)
                SpacerH(16)
                ModeOptionCard(
                    selected = mode == "bersama",
                    title = "Bersama Suami Istri",
                    desc = "Satu keuangan bersama. Nanti kamu bisa undang pasangan lewat tautan.",
                    onClick = { mode = "bersama" }
                )
                SpacerH(8)
                ModeOptionCard(
                    selected = mode == "pribadi",
                    title = "Pribadi Saja",
                    desc = "Hanya uangmu sendiri.",
                    onClick = { mode = "pribadi" }
                )
                SpacerH(16)
                Button(
                    onClick = {
                        scope.launch {
                            vm.repo.settings.setMode(mode)
                            vm.repo.settings.setActiveSpace(
                                if (mode == "bersama") "bersama"
                                else if (role == "suami") "pribadi_suami" else "pribadi_istri"
                            )
                            if (mode == "bersama") {
                                val token = vm.repo.createInviteToken()
                                inviteLink = "catatankeuangan://undang?token=$token"
                                step = 3
                            } else {
                                finishSetup()
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(56.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Navy)
                ) { Text("Lanjut", fontSize = 16.sp) }
                SpacerH(8)
                OutlinedButton(onClick = { step = 1 }, modifier = Modifier.fillMaxWidth()) { Text("Kembali") }
                SpacerH(24)
            }
            3 -> {
                SpacerH(16)
                Text("Profilmu sudah jadi", style = androidx.compose.material3.MaterialTheme.typography.headlineSmall)
                SpacerH(8)
                Text(
                    "Bagikan tautan ini ke pasanganmu. Dia membuka tautan ini, membuat profil, lalu ketuk Setuju. Tautan berlaku 7 hari, sekali pakai.",
                    fontSize = 14.sp, color = AbuTeks
                )
                SpacerH(16)
                if (inviteLink != null) {
                    Card(colors = CardDefaults.cardColors(containerColor = BiruMuda)) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(inviteLink!!, fontSize = 13.sp, color = Tinta)
                            SpacerH(8)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = {
                                        val send = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_TEXT, "Gabung ke keuangan keluarga kita di Catatan Keuangan: $inviteLink")
                                        }
                                        context.startActivity(Intent.createChooser(send, "Bagikan tautan undangan"))
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = Navy)
                                ) { Text("Bagikan") }
                                OutlinedButton(onClick = {
                                    val cm = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                                    cm.setPrimaryClip(android.content.ClipData.newPlainText("Tautan undangan", inviteLink))
                                    linkCopied = true
                                }) { Text(if (linkCopied) "Tersalin ✓" else "Salin Tautan") }
                                OutlinedButton(onClick = { finishSetup() }) { Text("Nanti Saja") }
                            }
                        }
                    }
                }
                SpacerH(16)
                TextButton(onClick = { finishSetup() }, modifier = Modifier.fillMaxWidth()) {
                    Text("Masuk ke aplikasi", fontSize = 15.sp, color = BiruAksen)
                }
                SpacerH(24)
            }
        }
    }
}

/** Validasi email yang masuk akal (P2-20) — bukan sekadar contains("@"). */
fun isValidEmail(email: String): Boolean {
    val regex = Regex("^[A-Za-z0-9._%+\\-]+@[A-Za-z0-9.\\-]+\\.[A-Za-z]{2,}$")
    return regex.matches(email.trim())
}

/** Kartu pilihan mode di alur daftar: yang dipilih hijau muda + garis hijau tua. */
@Composable
private fun ModeOptionCard(selected: Boolean, title: String, desc: String, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            // P1-14: peran radio — TalkBack mengumumkan "dipilih/belum dipilih".
            .semantics(mergeDescendants = true) {
                role = androidx.compose.ui.semantics.Role.RadioButton
                this.selected = selected
            }
            .clickable { onClick() },
        colors = CardDefaults.cardColors(containerColor = if (selected) BiruMuda else androidx.compose.material3.MaterialTheme.colorScheme.surface),
        border = BorderStroke(2.dp, if (selected) Navy else Garis)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(title, fontWeight = FontWeight.Bold, fontFamily = appFontFamily(), fontSize = 16.sp)
            SpacerH(4)
            Text(desc, fontSize = 13.sp, color = AbuTeks)
        }
    }
}

@Composable
fun LoginScreen(vm: AppViewModel, onRegister: (() -> Unit)? = null) {
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var loggingIn by remember { mutableStateOf(false) }
    var showForgot by remember { mutableStateOf(false) }

    LazyColumn(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp).imePadding()) {
        item {
            SpacerH(32)
            // P1-18: Jolly di layar masuk.
            // Logo dekoratif: nama aplikasi sudah tertulis persis di
            // bawahnya, jadi disembunyikan dari TalkBack (pro-rules).
            androidx.compose.foundation.Image(
                painter = androidx.compose.ui.res.painterResource(id.catatan.keuangan.R.drawable.jolly_logo),
                contentDescription = null,
                modifier = Modifier.size(72.dp).testTag("LogoJolly")
            )
            SpacerH(16)
            Text("Catatan Keuangan", style = androidx.compose.material3.MaterialTheme.typography.headlineMedium)
            Text("Masuk dengan email dan kata sandimu.", fontSize = 14.sp, color = AbuTeks)
            SpacerH(24)
            OutlinedTextField(
                value = email, onValueChange = { email = it },
                label = { Text("Email") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                singleLine = true, modifier = Modifier.fillMaxWidth(),
                enabled = !loggingIn, isError = error != null
            )
            SpacerH(8)
            OutlinedTextField(
                value = password, onValueChange = { password = it },
                label = { Text("Kata sandi") },
                visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                trailingIcon = {
                    IconButton(onClick = { showPassword = !showPassword }) {
                        Icon(
                            if (showPassword) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                            contentDescription = if (showPassword) "Sembunyikan kata sandi" else "Lihat kata sandi"
                        )
                    }
                },
                singleLine = true, modifier = Modifier.fillMaxWidth(),
                enabled = !loggingIn, isError = error != null
            )
            if (error != null) {
                SpacerH(8)
                Text(error!!, color = Merah, fontSize = 13.sp)
            }
            SpacerH(16)
            Button(
                onClick = {
                    loggingIn = true
                    scope.launch {
                        // P1-18: email dirapikan (spasi + huruf besar tidak
                        // boleh membuat login gagal padahal akunnya sama).
                        val p = vm.repo.login(email.trim().lowercase(), password)
                        loggingIn = false
                        if (p == null) {
                            error = "Email atau kata sandi salah. Coba lagi."
                        } else {
                            vm.repo.settings.setLoggedInProfile(p.id)
                            vm.repo.settings.touchActive()
                            error = null
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth().height(56.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Navy),
                enabled = !loggingIn && email.isNotBlank() && password.isNotBlank(),
                shape = ButtonShape
            ) {
                if (loggingIn) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White)
                    Spacer(Modifier.width(8.dp))
                }
                Text("Masuk", fontSize = 16.sp)
            }
            if (onRegister != null) {
                SpacerH(8)
                // Target sentuh >= 48dp (pro-rules, Android): TextButton
                // M3 default-nya 40dp — dipaksa 48dp di sini.
                TextButton(onClick = onRegister, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                    Text("Belum punya akun? Daftar", fontSize = 15.sp, color = Navy)
                }
            }
            SpacerH(8)
            // P1-5 (keputusan audit §4 no. 4 — jalur jujur offline): tidak
            // ada server, jadi tidak ada "reset lewat email". Jalan keluarnya
            // = pulihkan data dari file cadangan.
            // Target sentuh >= 48dp (pro-rules, Android): TextButton
            // M3 default-nya 40dp — dipaksa 48dp di sini.
            TextButton(onClick = { showForgot = true }, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                Text("Lupa kata sandi?", fontSize = 15.sp, color = Navy)
            }
            SpacerH(24)
        }
    }

    if (showForgot) {
        AlertDialog(
            onDismissRequest = { showForgot = false },
            title = { Text("Lupa kata sandi?") },
            text = {
                Text(
                    "Aplikasi ini tidak punya server, jadi kata sandi tidak bisa direset lewat email.\n\n" +
                    "Kalau kamu punya file .ckbackup atau JSON cadangan lama: masuk ke aplikasi, lalu buka Pengaturan → Pulihkan Data. Catatan dan data keuangan akan kembali. Kata sandi dan PIN lama tidak disimpan dalam cadangan; profil yang sedang dipakai akan mempertahankan kredensial akun di HP ini, sedangkan profil pasangan perlu membuat kredensial baru.\n\n" +
                    "Untuk file .ckbackup, kamu harus ingat kata sandi cadangannya. Kalau kata sandi itu terlupa, isi file tidak bisa dibuka. Tanpa file cadangan, data lama tidak bisa dikembalikan."
                )
            },
            confirmButton = { TextButton(onClick = { showForgot = false }) { Text("Mengerti") } },
            shape = DialogShape
        )
    }
}

@Composable
fun LockScreen(vm: AppViewModel) {
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val me by vm.me.collectAsStateWithLifecycle()
    var pin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var wrongCount by remember { mutableIntStateOf(0) }
    var lockSecondsLeft by remember { mutableIntStateOf(0) }
    var unlocking by remember { mutableStateOf(false) }

    // Hitung mundur 30 detik setelah 3x PIN salah (P1-5).
    LaunchedEffect(lockSecondsLeft) {
        if (lockSecondsLeft > 0) {
            kotlinx.coroutines.delay(1000)
            lockSecondsLeft -= 1
            if (lockSecondsLeft == 0) wrongCount = 0
        }
    }

    LazyColumn(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp).imePadding()) {
        item {
            SpacerH(48)
            Text("Terkunci", style = androidx.compose.material3.MaterialTheme.typography.headlineMedium)
            Text(
                "Aplikasi terkunci karena 5 menit tidak dipakai. Masukkan PIN ${me?.name ?: ""} untuk membuka.",
                fontSize = 14.sp, color = AbuTeks
            )
            SpacerH(24)
            OutlinedTextField(
                value = pin, onValueChange = { pin = it.filter { c -> c.isDigit() }.take(6) },
                label = { Text("PIN") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                visualTransformation = PasswordVisualTransformation(),
                singleLine = true, modifier = Modifier.fillMaxWidth(),
                enabled = lockSecondsLeft == 0 && !unlocking,
                isError = error != null
            )
            if (error != null) {
                SpacerH(8)
                Text(error!!, color = Merah, fontSize = 13.sp)
            }
            if (lockSecondsLeft > 0) {
                SpacerH(8)
                Text(
                    "Terlalu banyak salah. Coba lagi dalam $lockSecondsLeft detik.",
                    color = Merah, fontSize = 13.sp
                )
            }
            SpacerH(16)
            Button(
                onClick = {
                    val id = settings.loggedInProfileId ?: return@Button
                    unlocking = true
                    scope.launch {
                        val ok = vm.repo.checkPin(id, pin)
                        unlocking = false
                        if (ok) {
                            wrongCount = 0
                            vm.unlock()
                        } else {
                            wrongCount += 1
                            pin = ""
                            if (wrongCount >= 3) {
                                lockSecondsLeft = 30
                                error = "PIN salah 3 kali. Tunggu 30 detik sebelum coba lagi."
                            } else {
                                error = "PIN salah. Coba lagi. (${3 - wrongCount} kali lagi sebelum jeda.)"
                            }
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth().height(56.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Navy),
                enabled = lockSecondsLeft == 0 && !unlocking && pin.length == 6,
                shape = ButtonShape
            ) {
                if (unlocking) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White)
                    Spacer(Modifier.width(8.dp))
                }
                Text("Buka", fontSize = 16.sp)
            }
            SpacerH(16)
            OutlinedButton(
                onClick = { vm.logout() },
                modifier = Modifier.fillMaxWidth().height(48.dp),
                shape = ButtonShape
            ) { Text("Keluar dan masuk dengan akun lain") }
            SpacerH(8)
            // P1-5: jalan keluar bila PIN lupa — lewat kata sandi, lalu buat
            // PIN baru di Pengaturan.
            Text(
                "Lupa PIN? Keluar dan masuk dengan kata sandi, lalu buat PIN baru di Pengaturan.",
                fontSize = 13.sp, color = AbuTeks
            )
            SpacerH(24)
        }
    }
}

@Composable
fun InviteScreen(vm: AppViewModel, token: String, onDone: () -> Unit) {
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val profiles by vm.profiles.collectAsStateWithLifecycle()
    val me by vm.me.collectAsStateWithLifecycle()
    var status by remember { mutableStateOf("checking") } // checking | valid | invalid
    var name by remember { mutableStateOf("") }
    var role by remember { mutableStateOf("istri") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var joining by remember { mutableStateOf(false) }
    var showRejectConfirm by remember { mutableStateOf(false) }
    // Pengundang = profil yang sudah ada di HP ini sebelum undangan diterima.
    val inviter = profiles.firstOrNull { it.id != me?.id }

    androidx.compose.runtime.LaunchedEffect(token) {
        status = if (vm.repo.verifyInviteToken(token)) "valid" else "invalid"
    }

    LazyColumn(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
        item {
            SpacerH(24)
            when (status) {
                // P2-17: "checking" bukan teks polos — spinner + teks.
                "checking" -> {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(modifier = Modifier.size(24.dp), color = Navy)
                        Spacer(Modifier.width(12.dp))
                        Text("Memeriksa tautan undangan…", color = AbuTeks, fontSize = 13.sp)
                    }
                }
                "invalid" -> {
                    Text("Tautan tidak berlaku", style = androidx.compose.material3.MaterialTheme.typography.headlineSmall)
                    Text(
                        "Tautan ini sudah dipakai, dibatalkan, atau sudah lewat 7 hari. Minta tautan baru dari pasanganmu.",
                        fontSize = 14.sp, color = AbuTeks
                    )
                    SpacerH(16)
                    Button(onClick = onDone, colors = ButtonDefaults.buttonColors(containerColor = Navy)) {
                        Text("Kembali")
                    }
                }
                "valid" -> {
                    Text("Undangan Keuangan Bersama", style = androidx.compose.material3.MaterialTheme.typography.headlineSmall)
                    if (inviter != null) {
                        SpacerH(4)
                        Text("Diundang oleh ${inviter.name}.", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    }
                    Text(
                        "Pasanganmu mengundangmu untuk memakai satu keuangan bersama: dompet, catatan, dan laporan yang sama, tiap catatan diberi nama siapa yang mencatat. Tautan ini dibuka di HP yang sama karena aplikasi masih offline.",
                        fontSize = 14.sp, color = AbuTeks
                    )
                    SpacerH(16)
                    if (me == null) {
                        Text("Buat profilmu dulu, lalu ketuk Setuju.", fontWeight = FontWeight.Bold)
                        SpacerH(8)
                        OutlinedTextField(
                            value = name, onValueChange = { name = it },
                            label = { Text("Nama") }, singleLine = true, modifier = Modifier.fillMaxWidth()
                        )
                        SpacerH(8)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            for ((k, label) in listOf("suami" to "Suami", "istri" to "Istri")) {
                                FilterChip(
                                    selected = role == k, onClick = { role = k }, label = { Text(label) },
                                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = BiruMuda, selectedLabelColor = Navy)
                                )
                            }
                        }
                        SpacerH(8)
                        OutlinedTextField(
                            value = email, onValueChange = { email = it },
                            label = { Text("Email") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                            singleLine = true, modifier = Modifier.fillMaxWidth()
                        )
                        SpacerH(8)
                        OutlinedTextField(
                            value = password, onValueChange = { password = it },
                            label = { Text("Kata sandi (min. 6)") },
                            visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                            trailingIcon = {
                                IconButton(onClick = { showPassword = !showPassword }) {
                                    Icon(
                                        if (showPassword) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                        contentDescription = if (showPassword) "Sembunyikan kata sandi" else "Lihat kata sandi"
                                    )
                                }
                            },
                            singleLine = true, modifier = Modifier.fillMaxWidth()
                        )
                        SpacerH(16)
                    } else {
                        Text("Kamu masuk sebagai ${me!!.name}.", fontSize = 14.sp)
                        SpacerH(16)
                    }
                    // Pesan salah tampil di layar (bukan snackbar — layar ini di
                    // luar Scaffold sehingga snackbar tidak terlihat).
                    if (error != null) {
                        Text(error!!, color = Merah, fontSize = 13.sp)
                        SpacerH(8)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                joining = true
                                scope.launch {
                                    if (me == null) {
                                        if (name.isBlank() || !isValidEmail(email.trim()) || password.length < 6) {
                                            error = "Lengkapi dulu nama, email yang benar, dan kata sandi (min. 6)."
                                            joining = false
                                            return@launch
                                        }
                                        val id = vm.repo.createProfile(name.trim(), role, email.trim().lowercase(), password, null)
                                        vm.repo.settings.setLoggedInProfile(id)
                                    }
                                    vm.repo.acceptInvite()
                                    vm.repo.settings.setSetupDone(true)
                                    vm.showMessage("Kalian sudah berdua. Selamat mencatat bersama.")
                                    onDone()
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Navy),
                            modifier = Modifier.weight(1f).height(48.dp),
                            enabled = !joining,
                            shape = ButtonShape
                        ) {
                            if (joining) {
                                CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White)
                                Spacer(Modifier.width(8.dp))
                            }
                            Text("Setuju, Gabung")
                        }
                        OutlinedButton(
                            onClick = { showRejectConfirm = true },
                            modifier = Modifier.weight(1f).height(48.dp),
                            shape = ButtonShape
                        ) { Text("Tolak") }
                    }
                }
            }
            SpacerH(24)
        }
    }

    if (showRejectConfirm) {
        AlertDialog(
            onDismissRequest = { showRejectConfirm = false },
            title = { Text("Tolak undangan?") },
            text = { Text("Tautan undangan ini tidak bisa dipakai lagi. Pasanganmu perlu membuat tautan baru kalau kamu berubah pikiran.") },
            confirmButton = {
                Button(
                    onClick = {
                        showRejectConfirm = false
                        scope.launch {
                            vm.repo.rejectInvite()
                            vm.showMessage("Undangan ditolak.")
                            onDone()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Merah)
                ) { Text("Tolak") }
            },
            dismissButton = { TextButton(onClick = { showRejectConfirm = false }) { Text("Batalkan") } },
            shape = DialogShape
        )
    }
}
