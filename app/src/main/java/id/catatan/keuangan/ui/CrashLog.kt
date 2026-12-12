package id.catatan.keuangan.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Penangkap kerusakan (crash) aplikasi.
 *
 * Dipasang di MainActivity.onCreate SEBELUM setContent, jadi kerusakan apa pun
 * yang terjadi setelah itu — termasuk di ViewModel, Room/DataStore, dan saat
 * layar pertama digambar — akan tercatat di sini, bukan hilang begitu saja.
 * Isinya disimpan ke file di penyimpanan internal aplikasi (bukan kartu SD,
 * bukan internet), lalu ditampilkan saat aplikasi dibuka lagi supaya pengguna
 * bisa menyalin/membagikannya ke pembuat aplikasi.
 *
 * Batasan jujur: kerusakan yang terjadi SEBELUM onCreate — mis. di penyedia
 * konten (ContentProvider) pustaka pihak ketiga saat proses baru dibuat —
 * tidak bisa ditangkap handler ini. Karena itu penyedia yang tidak dibutuhkan
 * saat aplikasi dibuka (ML Kit, EmojiCompat) dimatikan di AndroidManifest.
 */
object CrashLog {
    private const val FILE_NAME = "crash-log.txt"
    private const val ENTRY_SEPARATOR = "\n\n===== CATATAN BERIKUTNYA =====\n\n"
    private const val MAX_ENTRIES = 3
    private const val MAX_BYTES = 64 * 1024

    /** Pasang sebagai penangkap bawaan. Wajib dipanggil sebelum setContent. */
    fun install(context: Context) {
        val appContext = context.applicationContext
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            try {
                record(appContext, throwable)
            } catch (_: Exception) {
                // Penangkap tidak boleh ikut rusak.
            }
            if (previous != null) {
                previous.uncaughtException(thread, throwable)
            } else {
                android.os.Process.killProcess(android.os.Process.myPid())
            }
        }
    }

    /** Tulis satu catatan kerusakan ke file (maks. 3 catatan terakhir). */
    fun record(context: Context, throwable: Throwable) {
        val stamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale("id")).format(Date())
        val version = try {
            val info = context.packageManager.getPackageInfo(context.packageName, 0)
            val code = if (Build.VERSION.SDK_INT >= 28) info.longVersionCode else info.versionCode.toLong()
            "${info.versionName} (kode $code)"
        } catch (_: Exception) {
            "tidak diketahui"
        }
        val sw = StringWriter()
        throwable.printStackTrace(PrintWriter(sw))
        val entry = buildString {
            append("Waktu: ").append(stamp).append('\n')
            append("Aplikasi: Catatan Keuangan ").append(version).append('\n')
            append("HP: ").append(Build.MANUFACTURER).append(' ').append(Build.MODEL)
                .append(", Android ").append(Build.VERSION.RELEASE)
                .append(" (API ").append(Build.VERSION.SDK_INT).append(")\n")
            append("Jenis kerusakan: ").append(throwable.javaClass.name).append('\n')
            append("Pesan: ").append(throwable.message ?: "-").append('\n')
            append(sw.toString())
        }
        val file = File(context.filesDir, FILE_NAME)
        val old = try {
            if (file.exists()) file.readText(Charsets.UTF_8) else ""
        } catch (_: Exception) {
            ""
        }
        val entries = (listOf(entry) + old.split(ENTRY_SEPARATOR).filter { it.isNotBlank() })
            .take(MAX_ENTRIES)
        var text = entries.joinToString(ENTRY_SEPARATOR)
        if (text.toByteArray(Charsets.UTF_8).size > MAX_BYTES) {
            text = text.take(MAX_BYTES)
        }
        file.writeText(text, Charsets.UTF_8)
    }

    /** Baca isi catatan, atau null bila tidak ada catatan kerusakan. */
    fun read(context: Context): String? {
        return try {
            val file = File(context.filesDir, FILE_NAME)
            if (!file.exists()) return null
            val text = file.readText(Charsets.UTF_8)
            if (text.isBlank()) null else text
        } catch (_: Exception) {
            null
        }
    }

    /** Hapus catatan kerusakan. */
    fun clear(context: Context) {
        try {
            File(context.filesDir, FILE_NAME).delete()
        } catch (_: Exception) {
        }
    }

    fun copyToClipboard(context: Context, text: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("Catatan Kerusakan", text))
    }

    fun share(context: Context, text: String) {
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, "Catatan kerusakan aplikasi Catatan Keuangan:\n\n$text")
        }
        context.startActivity(Intent.createChooser(send, "Bagikan catatan kerusakan"))
    }
}

/**
 * Layar yang tampil PALING AWAL bila ada catatan kerusakan dari pembukaan
 * sebelumnya — sebelum layar setup/login. Sengaja dibuat sederhana supaya
 * tetap tampil walau layar lain bermasalah.
 */
@Composable
fun CrashLogScreen(log: String, onContinue: () -> Unit, onCleared: () -> Unit) {
    val context = LocalContext.current
    var copied by remember { mutableStateOf(false) }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Text(
            "Aplikasi sempat menutup sendiri",
            style = androidx.compose.material3.MaterialTheme.typography.headlineSmall
        )
        Spacer(Modifier.height(8.dp))
        Text(
            "Waktu terakhir dibuka, aplikasi menutup sebelum sempat tampil. " +
                "Ini isi catatan kerusakannya — salin atau bagikan ke pembuat aplikasi supaya bisa diperbaiki.",
            fontSize = 14.sp, color = AbuTeks
        )
        Spacer(Modifier.height(16.dp))
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            colors = CardDefaults.cardColors(containerColor = androidx.compose.material3.MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()).padding(12.dp)) {
                Text(log, fontSize = 12.sp, fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace)
            }
        }
        Spacer(Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = {
                    CrashLog.copyToClipboard(context, log)
                    copied = true
                },
                colors = ButtonDefaults.buttonColors(containerColor = Navy),
                modifier = Modifier.weight(1f)
            ) { Text(if (copied) "Sudah Disalin" else "Salin Log") }
            OutlinedButton(
                onClick = { CrashLog.share(context, log) },
                modifier = Modifier.weight(1f)
            ) { Text("Bagikan Log") }
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = {
                    CrashLog.clear(context)
                    onCleared()
                },
                modifier = Modifier.weight(1f)
            ) { Text("Hapus Log") }
            Button(
                onClick = onContinue,
                colors = ButtonDefaults.buttonColors(containerColor = Navy),
                modifier = Modifier.weight(1f)
            ) { Text("Lanjutkan") }
        }
        Spacer(Modifier.height(24.dp))
    }
}

/** Bagian "Catatan Kerusakan" di layar Pengaturan (tampil hanya bila ada log). */
@Composable
fun CrashLogSection() {
    val context = LocalContext.current
    var log by remember { mutableStateOf(CrashLog.read(context)) }
    var showLog by remember { mutableStateOf(false) }
    var copied by remember { mutableStateOf(false) }
    val current = log
    if (current == null) {
        Text("Tidak ada catatan kerusakan.", fontSize = 13.sp, color = AbuTeks)
        return
    }
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = androidx.compose.material3.MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                "Aplikasi sempat menutup sendiri waktu terakhir dibuka. " +
                    "Salin atau bagikan isi catatan ini ke pembuat aplikasi supaya bisa diperbaiki.",
                fontSize = 13.sp, color = AbuTeks
            )
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { showLog = true },
                    colors = ButtonDefaults.buttonColors(containerColor = Navy),
                    modifier = Modifier.weight(1f)
                ) { Text("Lihat Log") }
                OutlinedButton(
                    onClick = {
                        CrashLog.copyToClipboard(context, current)
                        copied = true
                    },
                    modifier = Modifier.weight(1f)
                ) { Text(if (copied) "Sudah Disalin" else "Salin Log") }
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { CrashLog.share(context, current) },
                    modifier = Modifier.weight(1f)
                ) { Text("Bagikan Log") }
                OutlinedButton(
                    onClick = {
                        CrashLog.clear(context)
                        log = null
                    },
                    modifier = Modifier.weight(1f)
                ) { Text("Hapus Log") }
            }
        }
    }
    if (showLog) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showLog = false },
            title = { Text("Catatan Kerusakan") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Text(current, fontSize = 12.sp, fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace)
                }
            },
            confirmButton = {
                androidx.compose.material3.TextButton(onClick = { showLog = false }) { Text("Tutup") }
            }
        )
    }
}
