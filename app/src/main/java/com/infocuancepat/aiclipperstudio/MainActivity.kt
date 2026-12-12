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
                    listOf("Beranda", "Story", "Editor", "Akun").forEachIndexed { index, label ->
                        NavigationBarItem(selected = selectedTab == index, onClick = { selectedTab = index },
                            icon = { Text(listOf("✦", "▤", "✂", "◉")[index], fontSize = 18.sp) },
                            label = { Text(label, fontSize = 11.sp) })
                    }
                }
            }
        ) { padding ->
            when (selectedTab) {
                0 -> HomeScreen(Modifier.padding(padding))
                1 -> FeatureScreen("Story Recap", "Ubah video panjang menjadi rangkuman cerita dengan narasi AI.", "Tahap integrasi berikutnya", Modifier.padding(padding))
                2 -> FeatureScreen("Studio Editor", "Siapkan kanvas vertikal, subtitle, judul, dan hasil akhir video.", "Editor lanjutan sedang disiapkan", Modifier.padding(padding))
                else -> FeatureScreen("Akun Kreator", "Pengaturan AI, preferensi ekspor, dan koneksi akun.", "Belum ada akun yang terhubung", Modifier.padding(padding))
            }
        }
    }
}

@Composable
private fun HomeScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    var videoUrl by remember { mutableStateOf("") }
    var selectedDuration by remember { mutableIntStateOf(30) }
    var selectedFile by remember { mutableStateOf<Uri?>(null) }
    var showInfo by remember { mutableStateOf(false) }
    val videoPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        selectedFile = uri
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
                Text("Ubah video panjang jadi konten menarik.", color = Muted, fontSize = 13.sp)
            }
            Box(Modifier.size(42.dp).background(Color.White, RoundedCornerShape(15.dp)), contentAlignment = Alignment.Center) {
                Text("✦", color = Purple, fontSize = 23.sp)
            }
        }
        Box(Modifier.fillMaxWidth().background(Brush.linearGradient(listOf(Color(0xFF21164F), Color(0xFF6948D9), Color(0xFF9A70F7))), RoundedCornerShape(24.dp)).padding(20.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                Text("SATU VIDEO, BANYAK CERITA", color = Color(0xFFDCD3FF), fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                Text("Temukan momen\nterbaik videomu.", color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.ExtraBold, lineHeight = 30.sp)
                Text("Siapkan klip vertikal untuk Shorts, Reels, dan TikTok.", color = Color.White.copy(alpha = .82f), fontSize = 12.sp)
                Surface(color = Color.White.copy(alpha = .16f), shape = RoundedCornerShape(50)) {
                    Text("AI VIDEO WORKSPACE  →", Modifier.padding(horizontal = 13.dp, vertical = 8.dp), color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
        Column(Modifier.fillMaxWidth().background(Color.White, RoundedCornerShape(22.dp)).padding(17.dp), verticalArrangement = Arrangement.spacedBy(13.dp)) {
            Text("Buat klip baru", fontSize = 19.sp, fontWeight = FontWeight.Bold)
            Text("Masukkan link video atau pilih file dari HP.", color = Muted, fontSize = 12.sp)
            OutlinedTextField(value = videoUrl, onValueChange = { videoUrl = it }, modifier = Modifier.fillMaxWidth(), placeholder = { Text("Tempel link YouTube atau video…", fontSize = 12.sp) }, singleLine = true, shape = RoundedCornerShape(14.dp))
            OutlinedButton(onClick = { videoPicker.launch(arrayOf("video/*")) }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) { Text("＋  Pilih video dari perangkat") }
            if (selectedFile != null) Text("Video dipilih ✓", color = Color(0xFF16865B), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            Text("Durasi klip", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(30, 45, 60, 90).forEach { seconds ->
                    val active = selectedDuration == seconds
                    Surface(modifier = Modifier.weight(1f).clickable { selectedDuration = seconds }, color = if (active) Purple else Color(0xFFF1F0F8), shape = RoundedCornerShape(12.dp)) {
                        Text(seconds.toString() + "s", Modifier.padding(vertical = 12.dp), color = if (active) Color.White else Ink, fontWeight = FontWeight.Bold, fontSize = 13.sp, textAlign = TextAlign.Center)
                    }
                }
            }
            Button(onClick = { showInfo = true }, modifier = Modifier.fillMaxWidth().height(50.dp), shape = RoundedCornerShape(14.dp)) { Text("✦  Analisis video", fontWeight = FontWeight.Bold) }
            Text("Tahap awal: antarmuka dan pemilihan video. Mesin analisis AI akan dihubungkan setelah fondasi aplikasi lolos build dan uji perangkat.", color = Muted, fontSize = 10.sp, lineHeight = 15.sp)
        }
        Text("Tools kreator", fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            ToolCard("✂", "AI Clipper", "Cari momen terbaik", Modifier.weight(1f))
            ToolCard("▤", "Story Recap", "Rangkum cerita", Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            ToolCard("CC", "Subtitle", "Teks otomatis", Modifier.weight(1f))
            ToolCard("▣", "Thumbnail", "Visual konten", Modifier.weight(1f))
        }
        Spacer(Modifier.height(8.dp))
    }
    if (showInfo) {
        AlertDialog(onDismissRequest = { showInfo = false }, title = { Text("Fondasi aplikasi") },
            text = { Text(if (videoUrl.isBlank() && selectedFile == null) "Masukkan link atau pilih video terlebih dahulu. Mesin pemrosesan AI belum diaktifkan pada build fondasi ini." else "Input video dipilih dan durasi disetel " + selectedDuration + " detik. Analisis belum dijalankan karena backend AI belum terhubung.") },
            confirmButton = { TextButton(onClick = { showInfo = false }) { Text("Mengerti") } })
    }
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
