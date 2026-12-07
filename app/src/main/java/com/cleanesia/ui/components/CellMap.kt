package com.cleanesia.ui.components

import android.graphics.Paint
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.cleanesia.R
import com.cleanesia.core.geo.STALE_THRESHOLD_DAYS
import com.cleanesia.core.geo.cellBounds
import com.cleanesia.data.local.CellEntity
import com.cleanesia.ui.theme.SeverityColors
import com.cleanesia.ui.theme.Unmonitored
import org.osmdroid.events.MapEventsReceiver
import org.osmdroid.events.MapListener
import org.osmdroid.events.ScrollEvent
import org.osmdroid.events.ZoomEvent
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.BoundingBox
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.CopyrightOverlay
import org.osmdroid.views.overlay.FolderOverlay
import org.osmdroid.views.overlay.MapEventsOverlay
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polygon

// area awal kalau lokasi pengguna belum ada, pesisir Bantul dari Pantai Baru sampai Parangtritis
// angkanya diambil dari OpenStreetMap lewat Photon
private val FALLBACK_AREA = BoundingBox(
    -7.9899, // utara, Pantai Baru
    110.3370, // timur, Pantai Parangtritis
    -8.0273, // selatan, Pantai Parangtritis
    110.2229, // barat, Pantai Baru
)
private const val USER_ZOOM = 16.0
private const val DAY_MS = 24L * 60 * 60 * 1000

// posisi kamera yang diingat biar pas balik ke tab, peta nggak loncat ke awal lagi
data class MapCamera(val lat: Double, val lng: Double, val zoom: Double)

// SavedStateHandle cuma bisa nyimpan tipe sederhana, jadi kamera disimpan sebagai DoubleArray
// dipakai BerandaViewModel dan PetaViewModel biar posisi peta selamat walau aplikasi sempat dimatikan sistem
var SavedStateHandle.mapCamera: MapCamera?
    get() = get<DoubleArray>("camera")?.let { MapCamera(it[0], it[1], it[2]) }
    set(value) = set("camera", value?.let { doubleArrayOf(it.lat, it.lng, it.zoom) })

// permintaan geser kamera dari luar peta
// requestId beda tiap permintaan biar milih lokasi yang sama dua kali tetap menggeser peta
data class MapFocus(val lat: Double, val lng: Double, val zoom: Double, val requestId: Long)

// peta OpenStreetMap yang dipakai Beranda dan Peta, tiap kotak diwarnai sesuai keparahan laporan terbaru
// osmdroid itu View lama, jadi dibungkus AndroidView supaya bisa dipakai di Compose
@Composable
fun CellMap(
    cells: List<CellEntity>,
    userLocation: GeoPoint?,
    initialCamera: MapCamera?,
    onCameraSave: (MapCamera) -> Unit,
    onTap: (GeoPoint) -> Unit,
    modifier: Modifier = Modifier,
    focus: MapFocus? = null,
) {
    val context = LocalContext.current
    // listener peta dibuat sekali, jadi pakai rememberUpdatedState biar selalu manggil lambda yang terbaru
    val currentOnTap by rememberUpdatedState(onTap)
    val currentOnCameraSave by rememberUpdatedState(onCameraSave)
    val density = LocalDensity.current
    val outlineWidthPx = with(density) { 0.5.dp.toPx() }
    val fallbackPaddingPx = with(density) { 32.dp.roundToPx() }

    // kamera cuma otomatis pindah ke lokasi pengguna kalau belum ada posisi tersimpan
    var autoCenter by remember { mutableStateOf(initialCamera == null) }
    val cellLayer = remember { FolderOverlay() }
    val mapView = remember {
        MapView(context).apply {
            setTileSource(TileSourceFactory.MAPNIK)
            setMultiTouchControls(true)
            isTilesScaledToDpi = true
            zoomController.setVisibility(CustomZoomButtonsController.Visibility.NEVER)
            if (initialCamera != null) {
                controller.setZoom(initialCamera.zoom)
                controller.setCenter(GeoPoint(initialCamera.lat, initialCamera.lng))
            } else {
                // zoomToBoundingBox butuh ukuran view, jadi ditunda sampai layout pertama selesai
                addOnFirstLayoutListener { _, _, _, _, _ ->
                    if (autoCenter) zoomToBoundingBox(FALLBACK_AREA, false, fallbackPaddingPx)
                }
            }
            overlays.add(
                MapEventsOverlay(object : MapEventsReceiver {
                    override fun singleTapConfirmedHelper(point: GeoPoint): Boolean {
                        currentOnTap(point)
                        return true
                    }

                    override fun longPressHelper(point: GeoPoint): Boolean = false
                })
            )
            overlays.add(cellLayer)
            // atribusi wajib tampil menurut kebijakan tile OSM
            overlays.add(CopyrightOverlay(context).apply { setAlignRight(true) })
        }
    }
    val userMarker = remember {
        Marker(mapView).apply {
            icon = ContextCompat.getDrawable(context, R.drawable.ic_my_location)
            setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
            infoWindow = null
            setOnMarkerClickListener { _, _ -> false }
        }
    }

    // MapView perlu ikut siklus hidup layar biar unduhan tile berhenti pas aplikasi di latar
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        // posisi dicatat tiap peta digeser atau di-zoom, karena pas view dilepas posisinya sudah nggak bisa dipercaya
        var lastCamera: MapCamera? = initialCamera
        val cameraListener = object : MapListener {
            override fun onScroll(event: ScrollEvent?): Boolean = recordCamera()
            override fun onZoom(event: ZoomEvent?): Boolean = recordCamera()
            private fun recordCamera(): Boolean {
                if (mapView.width > 0 && mapView.height > 0) {
                    val center = mapView.mapCenter
                    lastCamera = MapCamera(center.latitude, center.longitude, mapView.zoomLevelDouble)
                }
                return false
            }
        }
        mapView.addMapListener(cameraListener)
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> {
                    // disimpan juga pas jeda biar ikut ke saved state kalau proses dimatikan
                    lastCamera?.let(currentOnCameraSave)
                    mapView.onPause()
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lastCamera?.let(currentOnCameraSave)
            mapView.removeMapListener(cameraListener)
            lifecycleOwner.lifecycle.removeObserver(observer)
            mapView.onDetach()
        }
    }

    LaunchedEffect(userLocation) {
        if (userLocation != null && autoCenter) {
            autoCenter = false
            mapView.controller.setZoom(USER_ZOOM)
            mapView.controller.setCenter(userLocation)
        }
    }

    LaunchedEffect(focus) {
        if (focus != null) {
            // lokasi pengguna yang datangnya telat nggak boleh menimpa lokasi yang baru dipilih
            autoCenter = false
            mapView.controller.animateTo(GeoPoint(focus.lat, focus.lng), focus.zoom, 800L)
        }
    }

    // update jalan tiap cells atau userLocation berubah, jadi kotak dan penanda digambar ulang di sini
    AndroidView(
        factory = { mapView },
        modifier = modifier,
        update = { map ->
            val now = System.currentTimeMillis()
            cellLayer.items.clear()
            cells.forEach { cell -> cellLayer.add(cellPolygon(map, cell, now, outlineWidthPx)) }
            map.overlays.remove(userMarker)
            if (userLocation != null) {
                userMarker.position = userLocation
                map.overlays.add(userMarker)
            }
            map.invalidate()
        },
    )
}

// gambar satu kotak sel sebagai polygon empat titik
private fun cellPolygon(map: MapView, cell: CellEntity, now: Long, outlineWidthPx: Float): Polygon {
    val bounds = cellBounds(cell.cellId)
    return Polygon(map).apply {
        setPoints(
            listOf(
                GeoPoint(bounds.latLo, bounds.lngLo),
                GeoPoint(bounds.latHi, bounds.lngLo),
                GeoPoint(bounds.latHi, bounds.lngHi),
                GeoPoint(bounds.latLo, bounds.lngHi),
            )
        )
        fillPaint.color = cellFillColor(cell, now).toArgb()
        outlinePaint.apply {
            color = Color.Black.copy(alpha = 0.26f).toArgb()
            strokeWidth = outlineWidthPx
            style = Paint.Style.STROKE
        }
        infoWindow = null
        // balikin false biar ketukan diteruskan ke MapEventsOverlay
        setOnClickListener { _, _, _ -> false }
    }
}

// makin tua laporannya, warnanya makin pudar, lewat 21 hari jadi abu-abu
// umur cuma ngaruh ke kesegaran warna, nilai keparahannya tetap sama
private fun cellFillColor(cell: CellEntity, now: Long): Color {
    val ageDays = ((now - cell.latestReportAt) / DAY_MS).toInt()
    if (ageDays > STALE_THRESHOLD_DAYS) return Unmonitored.copy(alpha = 0.35f)
    val fade = (ageDays.toFloat() / STALE_THRESHOLD_DAYS).coerceIn(0f, 1f)
    return SeverityColors[cell.latestSeverity.level - 1].copy(alpha = 0.70f - 0.45f * fade)
}
