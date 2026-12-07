package com.cleanesia.feature.map

import android.app.Application
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.cleanesia.CleanesiaApp
import com.cleanesia.core.geo.computeCellId
import com.cleanesia.core.location.currentLocationOrNull
import com.cleanesia.data.local.CellEntity
import com.cleanesia.ui.components.CellMap
import com.cleanesia.ui.components.MapCamera
import com.cleanesia.ui.components.TopBar
import com.cleanesia.ui.components.mapCamera
import com.cleanesia.ui.components.timeAgo
import com.cleanesia.ui.theme.Ink600
import com.cleanesia.ui.theme.Surface
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import org.osmdroid.util.GeoPoint

// ViewModel hidup selama MainActivity hidup, jadi posisi kamera tetap ada pas pindah tab atau rotasi
class PetaViewModel(app: Application, private val savedState: SavedStateHandle) : AndroidViewModel(app) {
    val cells: StateFlow<List<CellEntity>> = getApplication<CleanesiaApp>().reportRepository.cells
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    var camera: MapCamera?
        get() = savedState.mapCamera
        set(value) {
            savedState.mapCamera = value
        }
}

// tab Peta, ketuk kotak mana pun buat lihat info laporan terakhirnya
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PetaScreen(viewModel: PetaViewModel = viewModel()) {
    val cells by viewModel.cells.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var userLocation by remember { mutableStateOf<GeoPoint?>(null) }
    // id kotak yang diketuk, null berarti lembar info lagi ditutup
    var tappedCellId by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        currentLocationOrNull(context)?.let { userLocation = GeoPoint(it.latitude, it.longitude) }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0),
        topBar = { TopBar("Peta Sebaran") },
    ) { innerPadding ->
        CellMap(
            cells = cells,
            userLocation = userLocation,
            initialCamera = viewModel.camera,
            onCameraSave = { viewModel.camera = it },
            onTap = { point -> tappedCellId = computeCellId(point.latitude, point.longitude) },
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize(),
        )
    }

    tappedCellId?.let { cellId ->
        ModalBottomSheet(
            onDismissRequest = { tappedCellId = null },
            containerColor = Surface,
            dragHandle = null,
        ) {
            CellDetail(cell = cells.firstOrNull { it.cellId == cellId })
        }
    }
}

// isi lembar info, kotak yang belum punya laporan cukup dikasih tahu belum terpantau
@Composable
private fun CellDetail(cell: CellEntity?) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(24.dp),
    ) {
        if (cell == null) {
            Text("Belum terpantau di sel ini.", style = MaterialTheme.typography.bodyMedium)
            return@Column
        }
        Text("Keparahan: ${cell.latestSeverity.label}", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(8.dp))
        Text("Jenis: ${cell.types.joinToString(", ") { it.label }}", style = MaterialTheme.typography.bodyMedium)
        Spacer(Modifier.height(4.dp))
        Text(
            text = "Terakhir dilaporkan: ${timeAgo(cell.latestReportAt)}",
            style = MaterialTheme.typography.bodySmall,
            color = Ink600,
        )
    }
}
