package com.cleanesia.feature.profile

import android.content.Intent
import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.cleanesia.R
import com.cleanesia.feature.about.APP_VERSION
import com.cleanesia.feature.about.TentangActivity
import com.cleanesia.ui.components.TopBar
import com.cleanesia.ui.theme.Background
import com.cleanesia.ui.theme.Brand50
import com.cleanesia.ui.theme.Brand700
import com.cleanesia.ui.theme.Ink600
import com.cleanesia.ui.theme.Ink900
import com.cleanesia.ui.theme.Line
import com.cleanesia.ui.theme.Success

private val CardShape = RoundedCornerShape(8.dp)

// label "Laporan" dan "Kirim Laporan" harus sama dengan nama tab dan tombol di alur lapor
private const val BANTUAN_TEXT =
    "Cara melapor:\n\n" +
        "1. Tekan menu Laporan di navigasi bawah.\n" +
        "2. Potret sampah di lokasi dengan kamera ponsel.\n" +
        "3. Pilih jenis sampah yang terlihat di foto.\n" +
        "4. Pilih tingkat keparahan, lalu tekan Kirim Laporan.\n\n" +
        "Laporan disimpan di perangkat, jadi tetap bisa dibuat tanpa internet. " +
        "Semua laporan dapat dilihat di menu Aktivitas."

// tab Profil berisi ID anonim, status koneksi, statistik, dan menu Tentang serta Bantuan
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfilScreen(viewModel: ProfilViewModel = viewModel()) {
    val reportCount by viewModel.reportCount.collectAsStateWithLifecycle()
    val cellCount by viewModel.cellCount.collectAsStateWithLifecycle()
    val contributorId by viewModel.contributorId.collectAsStateWithLifecycle()
    val online by viewModel.online.collectAsStateWithLifecycle()
    val context = LocalContext.current
    // rememberSaveable biar lembar Bantuan tetap kebuka setelah rotasi
    var showBantuan by rememberSaveable { mutableStateOf(false) }

    Scaffold(
        contentWindowInsets = WindowInsets(0),
        topBar = { TopBar("Profil") },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(32.dp))
            Box(
                modifier = Modifier
                    .size(96.dp)
                    .background(Brand50, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_nav_profile),
                    contentDescription = null,
                    tint = Brand700,
                    modifier = Modifier.size(32.dp),
                )
            }
            Spacer(Modifier.height(16.dp))
            Text("Kontributor Anonim", style = MaterialTheme.typography.titleLarge, color = Ink900)
            Spacer(Modifier.height(4.dp))
            Text(
                text = contributorId?.let { "ID: $it" } ?: "",
                style = MaterialTheme.typography.bodySmall,
                color = Ink600,
            )
            Spacer(Modifier.height(24.dp))
            ConnectionStatus(online)
            Spacer(Modifier.height(24.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min)
                    .border(1.dp, Line, CardShape)
                    .padding(vertical = 16.dp),
            ) {
                StatBox(reportCount.toString(), "Jumlah Laporan", Modifier.weight(1f))
                VerticalDivider(thickness = 1.dp, color = Line)
                StatBox(cellCount.toString(), "Lokasi Terpantau", Modifier.weight(1f))
            }
            Spacer(Modifier.height(24.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, Line, CardShape)
                    .padding(horizontal = 16.dp),
            ) {
                MenuRow(R.drawable.ic_info, "Tentang Aplikasi") {
                    context.startActivity(Intent(context, TentangActivity::class.java))
                }
                HorizontalDivider(thickness = 1.dp, color = Line)
                MenuRow(R.drawable.ic_help, "Bantuan") { showBantuan = true }
            }
            Spacer(Modifier.height(24.dp))
            Text(
                text = "Cleanesia $APP_VERSION | Dibuat untuk lingkungan laut Indonesia.",
                style = MaterialTheme.typography.bodySmall,
                color = Ink600,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(24.dp))
        }
    }

    if (showBantuan) {
        ModalBottomSheet(onDismissRequest = { showBantuan = false }, containerColor = Background) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .padding(bottom = 24.dp)
                    .navigationBarsPadding(),
            ) {
                Text("Bantuan", style = MaterialTheme.typography.titleLarge, color = Ink900)
                Spacer(Modifier.height(16.dp))
                Text(BANTUAN_TEXT, style = MaterialTheme.typography.bodyMedium, color = Ink900)
            }
        }
    }
}

@Composable
private fun ConnectionStatus(online: Boolean) {
    val color = if (online) Success else Ink600
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            painter = painterResource(if (online) R.drawable.ic_cloud_done else R.drawable.ic_cloud_off),
            contentDescription = null,
            tint = color,
            modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(6.dp))
        Text(if (online) "Daring" else "Mode luring", style = MaterialTheme.typography.bodySmall, color = color)
    }
}

@Composable
private fun StatBox(value: String, label: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(value, style = MaterialTheme.typography.displayLarge, color = Ink900)
        Spacer(Modifier.height(4.dp))
        Text(label, style = MaterialTheme.typography.bodySmall, color = Ink600)
    }
}

@Composable
private fun MenuRow(@DrawableRes icon: Int, title: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            // tinggi baris jadi 52dp dari teks 21dp ditambah padding atas bawah, sesuai desain
            .padding(horizontal = 4.dp, vertical = 15.5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(painterResource(icon), contentDescription = null, tint = Ink900, modifier = Modifier.size(19.dp))
        Spacer(Modifier.width(16.dp))
        Text(title, style = MaterialTheme.typography.bodyMedium, color = Ink900, modifier = Modifier.weight(1f))
        Icon(
            painter = painterResource(R.drawable.ic_chevron_right),
            contentDescription = null,
            tint = Ink600,
            modifier = Modifier.size(14.dp),
        )
    }
}
