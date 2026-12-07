package com.cleanesia.feature.activity

import android.app.Application
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.cleanesia.CleanesiaApp
import com.cleanesia.R
import com.cleanesia.core.photo.decodePhoto
import com.cleanesia.data.local.ReportEntity
import com.cleanesia.ui.components.TopBar
import com.cleanesia.ui.components.timeAgo
import com.cleanesia.ui.theme.Brand50
import com.cleanesia.ui.theme.Brand700
import com.cleanesia.ui.theme.Ink600
import com.cleanesia.ui.theme.Line
import com.cleanesia.ui.theme.SeverityColors
import com.cleanesia.ui.theme.Success
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.withContext

private val PhotoSize = 84.dp

class AktivitasViewModel(app: Application) : AndroidViewModel(app) {
    // laporan terbaru di atas, null sampai Room kirim hasil pertama
    val reports: StateFlow<List<ReportEntity>?> = getApplication<CleanesiaApp>().reportRepository.reports
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
}

// tab Aktivitas, daftar semua laporan yang sudah tersimpan di perangkat
@Composable
fun AktivitasScreen(viewModel: AktivitasViewModel = viewModel()) {
    val reports by viewModel.reports.collectAsStateWithLifecycle()

    Scaffold(
        contentWindowInsets = WindowInsets(0),
        topBar = { TopBar("Aktivitas") },
    ) { innerPadding ->
        val list = reports
        when {
            // data pertama dari Room belum datang, biarin kosong tanpa spinner karena biasanya cuma sekejap
            list == null -> Unit
            list.isEmpty() -> Box(
                modifier = Modifier
                    .padding(innerPadding)
                    .fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                Text("Belum ada laporan.", style = MaterialTheme.typography.bodyMedium)
            }
            else -> ReportList(list, Modifier.padding(innerPadding))
        }
    }
}

@Composable
private fun ReportList(reports: List<ReportEntity>, modifier: Modifier = Modifier) {
    val listState = rememberLazyListState()
    val firstId = reports.first().id
    // id item paling atas dari tampilan sebelumnya, null pas tab baru dibuka jadi nggak ada scroll paksa
    val previousFirstId = remember { mutableStateOf<Long?>(null) }

    // LazyColumn mempertahankan posisi item yang lagi kelihatan, jadi laporan baru bisa ketutup di atas layar
    // makanya kalau item pertama berganti, list di-scroll balik ke atas
    LaunchedEffect(firstId) {
        val previous = previousFirstId.value
        previousFirstId.value = firstId
        if (previous != null && previous != firstId) listState.animateScrollToItem(0)
    }

    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // key pakai id biar Compose tahu item mana yang sama walau urutannya bergeser
        items(reports, key = { it.id }) { report -> ReportCard(report) }
    }
}

@Composable
private fun ReportCard(report: ReportEntity) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, Line, RoundedCornerShape(8.dp))
            .padding(8.dp),
    ) {
        ReportPhoto(report.photoPath)
        Spacer(Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            if (report.types.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    report.types.forEach { type -> Chip(text = type.label, container = Brand50, content = Brand700) }
                }
                Spacer(Modifier.height(6.dp))
            }
            Chip(
                text = report.severity.label,
                container = SeverityColors[report.severity.level - 1],
                content = Color.White,
                bold = true,
            )
            Spacer(Modifier.height(8.dp))
            Text(timeAgo(report.createdAt), style = MaterialTheme.typography.bodySmall, color = Ink600)
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    painter = painterResource(R.drawable.ic_check_circle),
                    contentDescription = null,
                    tint = Success,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text("Tersimpan", style = MaterialTheme.typography.bodySmall, color = Success)
            }
        }
    }
}

// foto dibaca di thread latar dan diperkecil seukuran kotak biar scroll tetap mulus
// kalau nggak ada foto atau gagal dibaca, tampil kotak polos warna brand50
@Composable
private fun ReportPhoto(path: String?) {
    val maxSidePx = with(LocalDensity.current) { PhotoSize.roundToPx() }
    val bitmap by produceState<ImageBitmap?>(initialValue = null, path, maxSidePx) {
        value = path?.let { withContext(Dispatchers.IO) { decodePhoto(it, maxSidePx)?.asImageBitmap() } }
    }
    val modifier = Modifier
        .size(PhotoSize)
        .clip(RoundedCornerShape(6.dp))
    val image = bitmap
    if (image != null) {
        Image(bitmap = image, contentDescription = null, contentScale = ContentScale.Crop, modifier = modifier)
    } else {
        Box(modifier.background(Brand50))
    }
}

// padding vertikal 3dp bikin tinggi chip sekitar 23dp, sesuai desain
@Composable
private fun Chip(text: String, container: Color, content: Color, bold: Boolean = false) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        fontWeight = if (bold) FontWeight.SemiBold else FontWeight.Normal,
        color = content,
        modifier = Modifier
            .background(container, CircleShape)
            .padding(horizontal = 10.dp, vertical = 3.dp),
    )
}
