package com.cleanesia.feature.activity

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
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.cleanesia.R
import com.cleanesia.core.photo.decodePhoto
import com.cleanesia.data.local.ReportEntity
import com.cleanesia.model.Severity
import com.cleanesia.ui.theme.Background
import com.cleanesia.ui.theme.Brand50
import com.cleanesia.ui.theme.Brand700
import com.cleanesia.ui.theme.Ink600
import com.cleanesia.ui.theme.Line
import com.cleanesia.ui.theme.SeverityColors
import com.cleanesia.ui.theme.Success
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val PhotoSize = 84.dp
private val CardShape = RoundedCornerShape(8.dp)
private val PhotoShape = RoundedCornerShape(6.dp)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AktivitasScreen(viewModel: AktivitasViewModel = viewModel(factory = AktivitasViewModel.Factory)) {
    val reports by viewModel.reports.collectAsStateWithLifecycle()

    Scaffold(
        contentWindowInsets = WindowInsets(0),
        topBar = {
            TopAppBar(
                title = { Text("Aktivitas") },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Background,
                    scrolledContainerColor = Background,
                ),
            )
        },
        containerColor = Background,
    ) { innerPadding ->
        val list = reports
        when {
            // Hasil pertama Room belum tiba: biarkan kosong, tanpa spinner.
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
    // Id item pertama dari komposisi sebelumnya. Null pada komposisi pertama (pemuatan awal
    // atau tab dibuka kembali), jadi saat itu tidak ada scroll paksa.
    val previousFirstId = remember { mutableStateOf<Long?>(null) }

    // LazyColumn mempertahankan item yang sedang terlihat berdasarkan key, sehingga laporan
    // baru di indeks 0 bisa berada di atas layar. Saat item pertama berganti, scroll ke atas.
    LaunchedEffect(firstId) {
        val previous = previousFirstId.value
        previousFirstId.value = firstId
        if (previous != null && previous != firstId) {
            listState.animateScrollToItem(0)
        }
    }

    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        items(reports, key = { it.id }) { report ->
            ReportCard(report)
        }
    }
}

@Composable
private fun ReportCard(report: ReportEntity) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, Line, CardShape)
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
                    report.types.forEach { type ->
                        Chip(text = type.label, container = Brand50, content = Brand700)
                    }
                }
                Spacer(Modifier.height(6.dp))
            }
            Chip(
                text = report.severity.label,
                container = severityColor(report.severity),
                content = Color.White,
                bold = true,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = timeAgo(report.createdAt),
                style = MaterialTheme.typography.bodySmall,
                color = Ink600,
            )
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

/** Foto didekode di thread latar, diperkecil sesuai ukuran tampil. Null atau gagal: kotak brand50. */
@Composable
private fun ReportPhoto(path: String?) {
    val maxSidePx = with(LocalDensity.current) { PhotoSize.roundToPx() }
    val bitmap by produceState<ImageBitmap?>(initialValue = null, path, maxSidePx) {
        value = path?.let {
            withContext(Dispatchers.IO) { decodePhoto(it, maxSidePx)?.asImageBitmap() }
        }
    }
    val modifier = Modifier
        .size(PhotoSize)
        .clip(PhotoShape)
    val image = bitmap
    if (image != null) {
        Image(
            bitmap = image,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = modifier,
        )
    } else {
        Box(modifier.background(Brand50))
    }
}

@Composable
private fun Chip(text: String, container: Color, content: Color, bold: Boolean = false) {
    Text(
        text = text,
        // bodySmall 12sp. Padding vertikal 3dp membuat tinggi chip sekitar 23dp, sesuai desain.
        style = MaterialTheme.typography.bodySmall,
        fontWeight = if (bold) FontWeight.SemiBold else FontWeight.Normal,
        color = content,
        modifier = Modifier
            .background(container, CircleShape)
            .padding(horizontal = 10.dp, vertical = 3.dp),
    )
}

private fun severityColor(severity: Severity): Color = SeverityColors[severity.level - 1]

/** Sama dengan versi Flutter: dihitung saat item disusun, tidak diperbarui berkala. */
private fun timeAgo(createdAt: Long): String {
    val diffMinutes = (System.currentTimeMillis() - createdAt) / 60_000L
    return when {
        diffMinutes >= 24 * 60 -> "${diffMinutes / (24 * 60)} hari lalu"
        diffMinutes >= 60 -> "${diffMinutes / 60} jam lalu"
        diffMinutes > 0 -> "$diffMinutes menit lalu"
        else -> "Baru saja"
    }
}
