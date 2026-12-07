package com.cleanesia.feature.report

import android.app.Application
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.cleanesia.CleanesiaApp
import com.cleanesia.core.location.currentLocationOrNull
import com.cleanesia.core.location.hasLocationPermission
import com.cleanesia.core.photo.decodePhoto
import com.cleanesia.model.Severity
import com.cleanesia.model.WasteType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.updateAndGet
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

// kemungkinan isi kartu Lokasi, tiap kasus gagal punya pesan dan tombol yang beda
sealed interface LocationUi {
    data object Searching : LocationUi
    data class Found(val lat: Double, val lng: Double) : LocationUi
    data object NoPermission : LocationUi // tombol minta izin lagi
    data object Blocked : LocationUi // ditolak permanen, cuma bisa dibuka lewat pengaturan
    data object Unavailable : LocationUi // izin ada tapi lokasi perangkat mati atau sinyal belum dapat
}

data class ReportDetailUiState(
    val photo: ImageBitmap? = null,
    val types: Set<WasteType> = emptySet(),
    val severity: Severity? = null,
    val location: LocationUi = LocationUi.Searching,
    val sending: Boolean = false,
    val sent: Boolean = false,
) {
    // tombol kirim baru aktif kalau lokasi, jenis, dan keparahan sudah lengkap
    val canSend: Boolean
        get() = location is LocationUi.Found && severity != null && types.isNotEmpty() && !sending && !sent
}

private const val KEY_TYPES = "types"
private const val KEY_SEVERITY = "severity"
private const val KEY_LOCATION = "location"
private const val KEY_SENT = "sent"
private const val PHOTO_MAX_SIDE_PX = 1600

class ReportDetailViewModel(
    private val app: Application,
    private val savedState: SavedStateHandle,
) : AndroidViewModel(app) {
    private val repository = getApplication<CleanesiaApp>().reportRepository

    // extra dari Intent otomatis masuk ke SavedStateHandle
    private val photoPath: String = checkNotNull(savedState[ReportDetailActivity.EXTRA_PHOTO_PATH]) {
        "ReportDetailActivity butuh extra PHOTO_PATH"
    }

    // isi awal diambil dari SavedStateHandle biar pilihan pengguna balik lagi kalau proses sempat dimatikan
    private val _uiState = MutableStateFlow(
        ReportDetailUiState(
            types = savedState.get<IntArray>(KEY_TYPES)?.map { WasteType.fromIndex(it) }?.toSet().orEmpty(),
            severity = savedState.get<Int>(KEY_SEVERITY)?.let { Severity.fromLevel(it) },
            location = savedState.get<DoubleArray>(KEY_LOCATION)?.let { LocationUi.Found(it[0], it[1]) }
                ?: LocationUi.Searching,
            sent = savedState[KEY_SENT] ?: false,
        )
    )
    val uiState: StateFlow<ReportDetailUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val photo = withContext(Dispatchers.IO) { decodePhoto(photoPath, PHOTO_MAX_SIDE_PX) }?.asImageBitmap()
            _uiState.update { it.copy(photo = photo) }
        }
        fetchLocation()
    }

    // ubah state lalu tulis pilihan pengguna ke SavedStateHandle
    // foto dan status loading nggak ikut disimpan karena bisa dibuat ulang
    private fun updateAndSave(change: (ReportDetailUiState) -> ReportDetailUiState) {
        val state = _uiState.updateAndGet(change)
        savedState[KEY_TYPES] = state.types.map { it.index }.toIntArray()
        savedState[KEY_SEVERITY] = state.severity?.level
        savedState[KEY_LOCATION] = (state.location as? LocationUi.Found)?.let { doubleArrayOf(it.lat, it.lng) }
        savedState[KEY_SENT] = state.sent
    }

    fun toggleType(type: WasteType) = updateAndSave {
        it.copy(types = if (type in it.types) it.types - type else it.types + type)
    }

    fun selectSeverity(severity: Severity) = updateAndSave { it.copy(severity = severity) }

    // ambil posisi sekali, dipanggil pas layar dibuka dan dari tombol "Coba lagi"
    fun fetchLocation() {
        if (_uiState.value.location is LocationUi.Found) return
        _uiState.update { it.copy(location = LocationUi.Searching) }
        viewModelScope.launch {
            val location = currentLocationOrNull(app)
            val result = when {
                location != null -> LocationUi.Found(location.latitude, location.longitude)
                hasLocationPermission(app) -> LocationUi.Unavailable
                else -> LocationUi.NoPermission
            }
            updateAndSave { it.copy(location = result) }
        }
    }

    fun onPermissionResult(granted: Boolean, permanentlyDenied: Boolean) {
        if (granted) {
            fetchLocation()
        } else {
            _uiState.update { it.copy(location = if (permanentlyDenied) LocationUi.Blocked else LocationUi.NoPermission) }
        }
    }

    // dipanggil pas layar aktif lagi, misalnya setelah pengguna ngasih izin lewat pengaturan
    fun onResume() {
        val location = _uiState.value.location
        val failed = location !is LocationUi.Found && location != LocationUi.Searching
        if (failed && hasLocationPermission(app)) fetchLocation()
    }

    fun send() {
        val state = _uiState.value
        val location = state.location as? LocationUi.Found ?: return
        val severity = state.severity ?: return
        if (!state.canSend) return
        _uiState.update { it.copy(sending = true) }
        viewModelScope.launch {
            try {
                repository.addReport(
                    types = state.types.sortedBy { it.index },
                    severity = severity,
                    lat = location.lat,
                    lng = location.lng,
                    createdAt = System.currentTimeMillis(),
                    photoPath = photoPath,
                )
                updateAndSave { it.copy(sent = true) }
            } finally {
                _uiState.update { it.copy(sending = false) }
            }
        }
    }

    // onCleared cuma jalan pas Activity beneran selesai, bukan pas rotasi
    // kalau laporan batal dikirim, fotonya nggak kepakai lagi jadi langsung dihapus
    override fun onCleared() {
        if (!_uiState.value.sent) File(photoPath).delete()
    }
}
