package com.infocuancepat.aiclipperstudio

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

private val Ink = Color(0xFF111827)
private val Muted = Color(0xFF667085)
private val Purple = Color(0xFF7457F5)
private val Canvas = Color(0xFFF6F7FB)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { ClipperStudioApp() }
    }
}

@Composable
fun ClipperStudioApp() {
    var selectedTab by remember { mutableIntStateOf(0) }
    MaterialTheme(colorScheme = lightColorScheme(primary = Purple, background = Canvas, surface = Color.White, onBackground = Ink, onSurface = Ink)) {
        Scaffold(
            containerColor = Canvas,
            bottomBar = {
                NavigationBar(containerColor = Color.White) {
                    listOf("Buat Klip", "Panduan", "Info").forEachIndexed { index, label ->
                        NavigationBarItem(selected = selectedTab == index, onClick = { selectedTab = index },
                            icon = { Text(listOf("✂", "☷", "✦")[index], fontSize = 18.sp) },
                            label = { Text(label, fontSize = 11.sp) })
                    }
                }
            }
        ) { padding ->
            when (selectedTab) {
                0 -> HomeScreen(Modifier.padding(padding))
                1 -> FeatureScreen("Panduan singkat", "1. Pilih video dari HP. 2. Tentukan durasi 30, 45, 60, atau 90 detik. 3. Atur titik mulai lalu ekspor.", "Video asli tetap utuh. Hasil klip disimpan sebagai file MP4 baru.", Modifier.padding(padding))
                else -> FeatureScreen("Tentang aplikasi", "AI Clipper Studio dibuat untuk memotong video dengan alur sederhana dan proses lokal yang ringan.", "AI pencari momen, subtitle otomatis, dan impor URL masih dalam pengembangan.", Modifier.padding(padding))
            }
        }
    }
}

@Composable
private fun HomeScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var selectedDuration by remember { mutableIntStateOf(30) }
    var startOffsetSeconds by remember { mutableIntStateOf(0) }
    var sourceDurationSeconds by remember { mutableStateOf<Int?>(null) }
    var selectedFile by remember { mutableStateOf<Uri?>(null) }
    var exportedFile by remember { mutableStateOf<File?>(null) }
    var exportedGalleryUri by remember { mutableStateOf<Uri?>(null) }
    var isProcessing by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf("Pilih video dari HP untuk mulai memotong.") }

    val maxStartOffset = ((sourceDurationSeconds ?: 0) - selectedDuration).coerceAtLeast(0)

    val videoPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        selectedFile = uri
        exportedFile = null
        exportedGalleryUri = null
        startOffsetSeconds = 0
        val detectedDuration = uri?.let { getVideoDurationSeconds(context, it) }
        sourceDurationSeconds = detectedDuration
        statusMessage = when {
            uri == null -> "Belum ada video dipilih."
            detectedDuration == null -> "Video dipilih, tetapi durasi tidak dapat dibaca. Coba file MP4 lain."
            else -> "Video siap. Atur titik mulai dan durasi klip."
        }
        if (uri != null) runCatching {
            context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("AI CLIPPER STUDIO", color = Purple, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
                Text("Halo, Kreator! 👋", color = Ink, fontSize = 25.sp, fontWeight = FontWeight.ExtraBold)
                Text("Potong video langsung dari HP.", color = Muted, fontSize = 13.sp)
            }
            Box(Modifier.size(42.dp).background(Color.White, RoundedCornerShape(15.dp)), contentAlignment = Alignment.Center) {
                Text("✦", color = Purple, fontSize = 23.sp)
            }
        }
        Box(Modifier.fillMaxWidth().background(Brush.linearGradient(listOf(Color(0xFF21164F), Color(0xFF6948D9), Color(0xFF9A70F7))), RoundedCornerShape(24.dp)).padding(20.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                Text("VIDEO WORKSPACE", color = Color(0xFFDCD3FF), fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                Text("Buat klip\nlebih cepat.", color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.ExtraBold, lineHeight = 30.sp)
                Text("Pemotongan MP4 berjalan lokal di perangkat tanpa mengirim video ke server.", color = Color.White.copy(alpha = .88f), fontSize = 12.sp)
                Surface(color = Color.White.copy(alpha = .16f), shape = RoundedCornerShape(50)) {
                    Text("OFFLINE VIDEO CUTTER  →", Modifier.padding(horizontal = 13.dp, vertical = 8.dp), color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
        Column(Modifier.fillMaxWidth().background(Color.White, RoundedCornerShape(22.dp)).padding(17.dp), verticalArrangement = Arrangement.spacedBy(13.dp)) {
            StepHeading("1", "Pilih video", "Ambil file dari Galeri atau penyimpanan HP.")
            OutlinedButton(onClick = { videoPicker.launch(arrayOf("video/*")) }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                Text(if (selectedFile == null) "＋  Pilih video dari perangkat" else "✓  Ganti video")
            }
            if (selectedFile != null) {
                Text("Video siap diproses", color = Color(0xFF16865B), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                sourceDurationSeconds?.let { duration ->
                    Text("Durasi sumber: ${formatTime(duration)}", color = Muted, fontSize = 12.sp)
                }
            }
            Divider(color = Color(0xFFF0EFF5))
            StepHeading("2", "Atur durasi klip", "Pilih panjang video yang ingin dibuat.")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(30, 45, 60, 90).forEach { seconds ->
                    val active = selectedDuration == seconds
                    Surface(modifier = Modifier.weight(1f).clickable { selectedDuration = seconds }, color = if (active) Purple else Color(0xFFF1F0F8), shape = RoundedCornerShape(12.dp)) {
                        Text(seconds.toString() + "s", Modifier.padding(vertical = 12.dp), color = if (active) Color.White else Ink, fontWeight = FontWeight.Bold, fontSize = 13.sp, textAlign = TextAlign.Center)
                    }
                }
            }
            if (sourceDurationSeconds != null) {
                Divider(color = Color(0xFFF0EFF5))
                StepHeading("3", "Pilih titik mulai", "Geser untuk menentukan bagian video.")
                Text("Mulai dari ${formatTime(startOffsetSeconds)}", color = Purple, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                if (maxStartOffset > 0) {
                    Slider(
                        value = startOffsetSeconds.coerceAtMost(maxStartOffset).toFloat(),
                        onValueChange = { startOffsetSeconds = it.toInt().coerceIn(0, maxStartOffset) },
                        valueRange = 0f..maxStartOffset.toFloat()
                    )
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("00:00", color = Muted, fontSize = 10.sp)
                        Text(formatTime(maxStartOffset), color = Muted, fontSize = 10.sp)
                    }
                } else {
                    Text("Video lebih pendek dari durasi pilihan; klip akan dibuat sampai akhir video.", color = Muted, fontSize = 11.sp)
                }
            }
            Button(
                enabled = !isProcessing && selectedFile != null && sourceDurationSeconds != null,
                onClick = {
                    val input = selectedFile
                    val sourceDuration = sourceDurationSeconds
                    if (input == null || sourceDuration == null) {
                        statusMessage = "Pilih video yang durasinya dapat dibaca terlebih dahulu."
                    } else {
                        scope.launch {
                            isProcessing = true
                            exportedFile = null
                            exportedGalleryUri = null
                            statusMessage = "Sedang memotong video… jangan tutup aplikasi."
                            try {
                                val result = withContext(Dispatchers.IO) {
                                    val safeStart = startOffsetSeconds.coerceAtMost((sourceDuration - 1).coerceAtLeast(0))
                                    val safeDuration = minOf(selectedDuration, sourceDuration - safeStart)
                                    val temporaryFile = trimVideoSegment(context, input, safeStart, safeDuration)
                                    val galleryUri = publishVideoToGallery(context, temporaryFile)
                                    if (galleryUri != null) temporaryFile.delete()
                                    temporaryFile to galleryUri
                                }
                                exportedFile = result.first.takeIf { result.second == null }
                                exportedGalleryUri = result.second
                                statusMessage = if (result.second != null) {
                                    "Selesai! Klip MP4 tersimpan di Galeri > Movies > AIClipperStudio. Titik potong mengikuti keyframe video sumber."
                                } else {
                                    "Selesai! Klip MP4 tersimpan di penyimpanan aplikasi dan siap dibagikan."
                                }
                            } catch (error: Exception) {
                                statusMessage = "Gagal memproses video: ${error.message ?: "format tidak didukung"}"
                            } finally {
                                isProcessing = false
                            }
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth().height(50.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                if (isProcessing) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
                    Spacer(Modifier.width(9.dp))
                }
                Text(if (isProcessing) "Memproses video…" else "✂  Potong & Ekspor Klip", fontWeight = FontWeight.Bold)
            }
            if (exportedFile != null || exportedGalleryUri != null) {
                OutlinedButton(
                    onClick = {
                        runCatching {
                            val uri = exportedGalleryUri ?: FileProvider.getUriForFile(
                                context, "${context.packageName}.fileprovider", exportedFile!!
                            )
                            val share = Intent(Intent.ACTION_SEND).apply {
                                type = "video/mp4"
                                putExtra(Intent.EXTRA_STREAM, uri)
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                            context.startActivity(Intent.createChooser(share, "Bagikan klip video"))
                        }.onFailure { statusMessage = "Tidak bisa membuka menu berbagi: ${it.message}" }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                ) { Text("Bagikan hasil video") }
            }
            Surface(color = Color(0xFFF6F4FF), shape = RoundedCornerShape(12.dp)) {
                Text(statusMessage, Modifier.fillMaxWidth().padding(12.dp), color = Ink, fontSize = 11.sp, lineHeight = 16.sp)
            }
            Text("Catatan: ini pemotong lokal berbasis keyframe, bukan AI highlight detector. Analisis viral, subtitle otomatis, URL YouTube, dan Story Recap AI belum aktif.", color = Muted, fontSize = 10.sp, lineHeight = 15.sp)
        }
        Surface(color = Color.White, shape = RoundedCornerShape(16.dp)) {
            Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text("Berikutnya dalam pengembangan", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Text("AI pencari momen, subtitle otomatis, dan analisis video dari URL. Fitur akan ditampilkan setelah benar-benar siap digunakan.", color = Muted, fontSize = 10.sp, lineHeight = 15.sp)
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun StepHeading(number: String, title: String, subtitle: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
        Box(Modifier.size(27.dp).background(Color(0xFFF0EDFF), RoundedCornerShape(9.dp)), contentAlignment = Alignment.Center) {
            Text(number, color = Purple, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
        }
        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(title, color = Ink, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            Text(subtitle, color = Muted, fontSize = 10.sp)
        }
    }
}
private fun formatTime(seconds: Int): String {
    val safe = seconds.coerceAtLeast(0)
    return "%02d:%02d".format(safe / 60, safe % 60)
}

@Composable
private fun ToolCard(icon: String, title: String, subtitle: String, modifier: Modifier = Modifier) {
    Column(modifier.background(Color.White, RoundedCornerShape(18.dp)).padding(14.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
        Text(icon, color = Purple, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        Text(title, fontWeight = FontWeight.Bold, fontSize = 13.sp)
        Text(subtitle, color = Muted, fontSize = 10.sp)
    }
}

@Composable
private fun FeatureScreen(title: String, description: String, status: String, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxSize().padding(22.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Spacer(Modifier.height(20.dp))
        Text("AI CLIPPER STUDIO", color = Purple, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
        Text(title, fontSize = 27.sp, fontWeight = FontWeight.ExtraBold)
        Text(description, color = Muted, fontSize = 14.sp)
        Surface(color = Color.White, shape = RoundedCornerShape(18.dp)) {
            Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("STATUS", color = Purple, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                Text(status, color = Ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
