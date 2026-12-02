package com.cleanesia.feature.home

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.cleanesia.R
import com.cleanesia.core.location.currentLocationOrNull
import com.cleanesia.data.remote.photon.Place
import com.cleanesia.feature.report.photo.ReportPhotoActivity
import com.cleanesia.ui.components.CellMap
import com.cleanesia.ui.components.MapFocus
import com.cleanesia.ui.theme.Background
import com.cleanesia.ui.theme.Brand700
import com.cleanesia.ui.theme.Ink600
import com.cleanesia.ui.theme.Ink900
import com.cleanesia.ui.theme.Line
import org.osmdroid.util.GeoPoint

private val Radius = RoundedCornerShape(6.dp)
private const val PLACE_ZOOM = 15.0

@Composable
fun BerandaScreen(
    onOpenMap: () -> Unit,
    viewModel: BerandaViewModel = viewModel(factory = BerandaViewModel.Factory),
) {
    val cells by viewModel.cells.collectAsStateWithLifecycle()
    val stats by viewModel.stats.collectAsStateWithLifecycle()
    val query by viewModel.query.collectAsStateWithLifecycle()
    val search by viewModel.search.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    var userLocation by remember { mutableStateOf<GeoPoint?>(null) }
    // Hanya berlaku selama tab ini tampil. Saat kembali ke tab, kamera dipulihkan dari ViewModel.
    var focus by remember { mutableStateOf<MapFocus?>(null) }

    LaunchedEffect(Unit) {
        currentLocationOrNull(context)?.let { userLocation = GeoPoint(it.latitude, it.longitude) }
    }

    fun select(place: Place) {
        viewModel.onPlaceSelected(place)
        focusManager.clearFocus()
        focus = MapFocus(place.lat, place.lon, PLACE_ZOOM, requestId = (focus?.requestId ?: 0) + 1)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Background)
            .windowInsetsPadding(WindowInsets.statusBars)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 16.dp),
    ) {
        Box(modifier = Modifier.height(48.dp), contentAlignment = Alignment.CenterStart) {
            Image(
                painter = painterResource(R.drawable.logo_cleanesia),
                contentDescription = "Cleanesia",
                modifier = Modifier.height(30.dp),
            )
        }
        Spacer(Modifier.height(16.dp))
        SearchField(
            value = query,
            onValueChange = viewModel::onQueryChange,
        )
        SearchResults(state = search, onSelect = ::select)
        Spacer(Modifier.height(16.dp))
        CellMap(
            cells = cells,
            userLocation = userLocation,
            initialCamera = viewModel.camera,
            onCameraSave = { viewModel.camera = it },
            onTap = {},
            focus = focus,
            modifier = Modifier
                .fillMaxWidth()
                .height(240.dp)
                .clip(Radius),
        )
        Spacer(Modifier.height(24.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Ringkasan", style = MaterialTheme.typography.titleLarge)
            Text(
                text = "Lihat Peta",
                style = MaterialTheme.typography.titleMedium,
                color = Brand700,
                modifier = Modifier
                    .clip(Radius)
                    .clickable(onClick = onOpenMap)
                    .padding(vertical = 4.dp),
            )
        }
        Spacer(Modifier.height(16.dp))
        Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
            Stat(label = "Laporan", value = stats.reportCount, modifier = Modifier.weight(1f))
            VerticalDivider(color = Line, modifier = Modifier.fillMaxHeight())
            Stat(label = "Lokasi Terpantau", value = stats.cellCount, modifier = Modifier.weight(1f))
        }
        Spacer(Modifier.height(24.dp))
        Button(
            onClick = { context.startActivity(Intent(context, ReportPhotoActivity::class.java)) },
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp),
            shape = Radius,
            colors = ButtonDefaults.buttonColors(containerColor = Brand700, contentColor = Color.White),
        ) {
            Icon(painterResource(R.drawable.ic_nav_camera), contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(10.dp))
            Text("Laporkan Sampah", style = MaterialTheme.typography.titleMedium.copy(fontSize = 16.sp))
        }
    }
}

@Composable
private fun SearchField(value: String, onValueChange: (String) -> Unit) {
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = true,
        textStyle = MaterialTheme.typography.bodyMedium.copy(color = Ink900),
        cursorBrush = SolidColor(Brand700),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        modifier = Modifier.fillMaxWidth(),
        decorationBox = { inner ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .border(BorderStroke(1.dp, Line), Radius)
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    painterResource(R.drawable.ic_search),
                    contentDescription = null,
                    tint = Ink600,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.width(8.dp))
                Box(modifier = Modifier.weight(1f)) {
                    if (value.isEmpty()) {
                        Text("Cari lokasi...", style = MaterialTheme.typography.bodyMedium, color = Ink600)
                    }
                    inner()
                }
            }
        },
    )
}

@Composable
private fun SearchResults(state: SearchState, onSelect: (Place) -> Unit) {
    when (state) {
        SearchState.Idle -> Unit
        SearchState.Loading -> Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp),
            contentAlignment = Alignment.Center,
        ) {
            CircularProgressIndicator(color = Brand700, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
        }
        is SearchState.Message -> Text(
            text = state.text,
            style = MaterialTheme.typography.bodySmall,
            color = Ink600,
            modifier = Modifier.padding(top = 8.dp),
        )
        is SearchState.Results -> Surface(
            shape = Radius,
            border = BorderStroke(1.dp, Line),
            color = Background,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp),
        ) {
            Column {
                state.places.forEachIndexed { i, place ->
                    if (i > 0) HorizontalDivider(color = Line)
                    PlaceRow(place = place, onClick = { onSelect(place) })
                }
            }
        }
    }
}

@Composable
private fun PlaceRow(place: Place, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
    ) {
        Text(place.name, style = MaterialTheme.typography.bodyMedium, color = Ink900)
        if (place.label.isNotEmpty()) {
            Text(place.label, style = MaterialTheme.typography.bodySmall, color = Ink600)
        }
    }
}

@Composable
private fun Stat(label: String, value: Int?, modifier: Modifier = Modifier) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = Ink600)
        Spacer(Modifier.height(4.dp))
        Text(value?.toString() ?: "–", style = MaterialTheme.typography.displayLarge, color = Ink900)
    }
}
