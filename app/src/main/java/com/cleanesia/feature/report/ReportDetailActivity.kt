package com.cleanesia.feature.report

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cleanesia.R
import com.cleanesia.model.Severity
import com.cleanesia.model.WasteType
import com.cleanesia.ui.components.PrimaryButton
import com.cleanesia.ui.components.TopBar
import com.cleanesia.ui.theme.Brand100
import com.cleanesia.ui.theme.Brand50
import com.cleanesia.ui.theme.Brand500
import com.cleanesia.ui.theme.Brand700
import com.cleanesia.ui.theme.CleanesiaTheme
import com.cleanesia.ui.theme.Ink600
import com.cleanesia.ui.theme.Ink900
import com.cleanesia.ui.theme.Line
import java.util.Locale

private val CardShape = RoundedCornerShape(6.dp)

// langkah 2 alur lapor, pilih jenis dan keparahan lalu simpan laporan
class ReportDetailActivity : ComponentActivity() {

    // factory bawaan sudah bisa bikin AndroidViewModel yang butuh SavedStateHandle, jadi nggak perlu factory sendiri
    private val viewModel: ReportDetailViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            CleanesiaTheme {
                ReportDetailScreen(
                    viewModel = viewModel,
                    onBack = { finish() },
                    onSent = {
                        startActivity(Intent(this, ReportDoneActivity::class.java))
                        finish()
                    },
                )
            }
        }
    }

    companion object {
        // path absolut file foto di filesDir/foto
        const val EXTRA_PHOTO_PATH = "com.cleanesia.extra.PHOTO_PATH"
    }
}

@Composable
private fun ReportDetailScreen(viewModel: ReportDetailViewModel, onBack: () -> Unit, onSent: () -> Unit) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val activity = LocalActivity.current

    LaunchedEffect(state.sent) { if (state.sent) onSent() }
    LifecycleResumeEffect(Unit) {
        viewModel.onResume()
        onPauseOrDispose { }
    }

    val requestLocation = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        val granted = result.values.any { it }
        // kalau sudah ditolak dan rationale false, sistem nggak bakal nampilin dialog izin lagi
        val permanentlyDenied = !granted && activity != null &&
            !ActivityCompat.shouldShowRequestPermissionRationale(activity, Manifest.permission.ACCESS_FINE_LOCATION)
        viewModel.onPermissionResult(granted, permanentlyDenied)
    }

    // tiap kondisi gagal punya jalan keluar sendiri
    fun retryLocation(location: LocationUi) {
        when (location) {
            LocationUi.NoPermission -> requestLocation.launch(
                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
            )
            LocationUi.Blocked -> activity?.startActivity(
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", activity.packageName, null))
            )
            else -> viewModel.fetchLocation()
        }
    }

    Scaffold(topBar = { TopBar("Laporkan Sampah", onBack = onBack) }) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
                .navigationBarsPadding(),
        ) {
            StepIndicator()
            Spacer(Modifier.height(24.dp))
            PhotoPreview(state.photo)
            Spacer(Modifier.height(24.dp))
            LocationCard(location = state.location, onRetry = ::retryLocation)
            Spacer(Modifier.height(16.dp))
            WasteTypeCard(selected = state.types, onToggle = viewModel::toggleType)
            Spacer(Modifier.height(16.dp))
            SeverityCard(selected = state.severity, onSelect = viewModel::selectSeverity)
            Spacer(Modifier.height(24.dp))
            PrimaryButton(
                text = "Kirim Laporan",
                onClick = viewModel::send,
                enabled = state.canSend,
                loading = state.sending,
            )
        }
    }
}

// penanda langkah 1 Foto, 2 Detail, 3 Selesai, yang aktif di layar ini langkah 2
@Composable
private fun StepIndicator() {
    Row(verticalAlignment = Alignment.Top) {
        StepDot(number = 1, label = "Foto", active = false)
        StepLine()
        StepDot(number = 2, label = "Detail", active = true)
        StepLine()
        StepDot(number = 3, label = "Selesai", active = false)
    }
}

@Composable
private fun StepDot(number: Int, label: String, active: Boolean) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .background(if (active) Brand500 else Line, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Text("$number", style = MaterialTheme.typography.titleMedium, color = if (active) Color.White else Ink600)
        }
        Spacer(Modifier.height(4.dp))
        Text(label, style = MaterialTheme.typography.bodySmall, color = if (active) Brand700 else Ink600)
    }
}

// garis penghubung antar langkah, weight bikin garisnya ngisi sisa lebar
@Composable
private fun RowScope.StepLine() {
    Box(
        modifier = Modifier
            .weight(1f)
            .padding(top = 16.dp)
            .height(1.dp)
            .background(Line),
    )
}

// selama foto belum selesai dibaca, kotak tetap tampil polos biar layout nggak lompat
@Composable
private fun PhotoPreview(photo: ImageBitmap?) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(200.dp)
            .clip(CardShape)
            .background(Brand50),
    ) {
        if (photo != null) {
            Image(photo, contentDescription = "Foto laporan", contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        }
    }
}

// bingkai yang sama buat kartu Lokasi, Jenis Sampah, dan Tingkat Keparahan
@Composable
private fun Card(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .border(BorderStroke(1.dp, Line), CardShape)
            .padding(16.dp),
    ) {
        Text(title, style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(8.dp))
        content()
    }
}

@Composable
private fun LocationCard(location: LocationUi, onRetry: (LocationUi) -> Unit) {
    Card("Lokasi") {
        when (location) {
            LocationUi.Searching -> Row(verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(modifier = Modifier.size(16.dp), color = Brand500, strokeWidth = 2.dp)
                Spacer(Modifier.width(8.dp))
                Text("Mencari lokasi…", style = MaterialTheme.typography.bodyMedium, color = Ink600)
            }
            is LocationUi.Found -> Text(
                text = String.format(Locale.US, "%.5f, %.5f", location.lat, location.lng),
                style = MaterialTheme.typography.bodyMedium,
            )
            // sisanya kondisi gagal, tampilkan pesan plus tombol buat coba lagi
            else -> {
                val message = when (location) {
                    LocationUi.Blocked -> "Izin lokasi ditolak. Izinkan lewat pengaturan aplikasi."
                    LocationUi.Unavailable -> "Lokasi belum didapat. Pastikan lokasi perangkat aktif."
                    else -> "Izin lokasi belum diberikan."
                }
                Text(message, style = MaterialTheme.typography.bodyMedium, color = Ink600)
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = { onRetry(location) },
                    shape = CardShape,
                    border = BorderStroke(1.dp, Brand700),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Brand700),
                ) {
                    Text(if (location == LocationUi.Blocked) "Buka Pengaturan" else "Coba lagi")
                }
            }
        }
    }
}

// jenis sampah boleh dipilih lebih dari satu, makanya bentuknya toggle
@Composable
private fun WasteTypeCard(selected: Set<WasteType>, onToggle: (WasteType) -> Unit) {
    Card("Jenis Sampah") {
        WasteType.entries.sortedBy { it.index }.forEach { type ->
            val active = type in selected
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(CardShape)
                    .clickable { onToggle(type) }
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .background(if (active) Brand500 else Brand50, CircleShape)
                        .border(1.dp, if (active) Brand500 else Brand100, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painterResource(if (active) R.drawable.ic_check else R.drawable.ic_add),
                        contentDescription = null,
                        tint = if (active) Color.White else Brand700,
                        modifier = Modifier.size(18.dp),
                    )
                }
                Spacer(Modifier.width(12.dp))
                Text(type.label, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

// keparahan dipilih manual karena versi ini nggak pakai AI, cuma boleh satu pilihan
@Composable
private fun SeverityCard(selected: Severity?, onSelect: (Severity) -> Unit) {
    Card("Tingkat Keparahan") {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Severity.entries.forEach { severity ->
                val isSelected = severity == selected
                Text(
                    text = severity.label,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (isSelected) Color.White else Ink900,
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(if (isSelected) Brand500 else Brand50)
                        .clickable { onSelect(severity) }
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                )
            }
        }
    }
}
