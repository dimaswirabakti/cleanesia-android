package com.cleanesia.feature.home

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.cleanesia.CleanesiaApp
import com.cleanesia.data.local.CellEntity
import com.cleanesia.data.remote.photon.PhotonClient
import com.cleanesia.data.remote.photon.Place
import com.cleanesia.data.remote.photon.PlaceSearchResult
import com.cleanesia.data.repository.ReportRepository
import com.cleanesia.ui.components.MapCamera
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn

/** Angka Ringkasan. Null selama Room belum mengirim nilai pertama. */
data class BerandaStats(val reportCount: Int?, val cellCount: Int?)

sealed interface SearchState {
    data object Idle : SearchState
    data object Loading : SearchState
    data class Results(val places: List<Place>) : SearchState
    data class Message(val text: String) : SearchState
}

@OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
class BerandaViewModel(
    repository: ReportRepository,
    private val photon: PhotonClient,
    private val savedState: SavedStateHandle,
) : ViewModel() {

    val cells: StateFlow<List<CellEntity>> = repository.cells
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val stats: StateFlow<BerandaStats> = combine(repository.reportCount, repository.cellCount) { r, c ->
        BerandaStats(reportCount = r, cellCount = c)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), BerandaStats(null, null))

    /** Teks yang tampil di kolom pencarian. */
    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()

    /** Teks yang benar-benar dicari. Dikosongkan saat hasil dipilih supaya tidak mencari ulang. */
    private val searchInput = MutableStateFlow("")

    /**
     * Pencarian baru dikirim setelah pengguna berhenti mengetik [DEBOUNCE_MS]. flatMapLatest
     * membatalkan request yang masih berjalan saat input berubah, jadi hanya hasil untuk
     * teks terakhir yang tampil.
     */
    val search: StateFlow<SearchState> = searchInput
        .debounce { if (it.isBlank()) 0L else DEBOUNCE_MS }
        .flatMapLatest { input ->
            val q = input.trim()
            if (q.length < MIN_QUERY_LENGTH) {
                flowOf<SearchState>(SearchState.Idle)
            } else {
                flow<SearchState> {
                    emit(SearchState.Loading)
                    emit(photon.search(q).toState())
                }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SearchState.Idle)

    fun onQueryChange(text: String) {
        _query.value = text
        searchInput.value = text
    }

    fun onPlaceSelected(place: Place) {
        _query.value = place.name
        searchInput.value = ""
    }

    /** Posisi kamera peta Beranda, terpisah dari kamera tab Peta. */
    var camera: MapCamera?
        get() = savedState.get<DoubleArray>(KEY_CAMERA)?.let { MapCamera(it[0], it[1], it[2]) }
        set(value) {
            savedState[KEY_CAMERA] = value?.let { doubleArrayOf(it.lat, it.lng, it.zoom) }
        }

    companion object {
        private const val KEY_CAMERA = "camera"
        private const val DEBOUNCE_MS = 400L
        private const val MIN_QUERY_LENGTH = 3

        val Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as CleanesiaApp
                BerandaViewModel(
                    repository = app.reportRepository,
                    photon = app.photonClient,
                    savedState = createSavedStateHandle(),
                )
            }
        }
    }
}

private fun PlaceSearchResult.toState(): SearchState = when (this) {
    is PlaceSearchResult.Success ->
        if (places.isEmpty()) SearchState.Message("Lokasi tidak ditemukan.") else SearchState.Results(places)
    PlaceSearchResult.Offline ->
        SearchState.Message("Kamu sedang luring. Pencarian lokasi butuh koneksi internet.")
    PlaceSearchResult.NetworkError ->
        SearchState.Message("Gagal terhubung ke layanan lokasi. Coba lagi.")
    is PlaceSearchResult.HttpError ->
        if (code == 429) {
            SearchState.Message("Terlalu banyak pencarian. Tunggu sebentar lalu coba lagi.")
        } else {
            SearchState.Message("Layanan lokasi sedang bermasalah. Coba lagi nanti.")
        }
    PlaceSearchResult.BadResponse ->
        SearchState.Message("Layanan lokasi sedang bermasalah. Coba lagi nanti.")
}
