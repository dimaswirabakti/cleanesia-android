package com.cleanesia.feature.home

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.cleanesia.CleanesiaApp
import com.cleanesia.data.local.CellEntity
import com.cleanesia.data.remote.geoapify.Place
import com.cleanesia.data.remote.geoapify.PlaceSearchResult
import com.cleanesia.ui.components.MapCamera
import com.cleanesia.ui.components.mapCamera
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

// angka Ringkasan, null selama Room belum kirim nilai pertama biar layar nampilin tanda strip dulu
data class BerandaStats(val reportCount: Int?, val cellCount: Int?)

sealed interface SearchState {
    data object Idle : SearchState
    data object Loading : SearchState
    data class Results(val places: List<Place>) : SearchState
    data class Message(val text: String) : SearchState
}

private const val DEBOUNCE_MS = 400L
private const val MIN_QUERY_LENGTH = 3

@OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
class BerandaViewModel(app: Application, private val savedState: SavedStateHandle) : AndroidViewModel(app) {
    private val repository = getApplication<CleanesiaApp>().reportRepository
    private val geoapify = getApplication<CleanesiaApp>().geoapifyClient

    // WhileSubscribed(5000) biar query Room tetap hidup sebentar pas rotasi, nggak langsung dimatiin
    val cells: StateFlow<List<CellEntity>> = repository.cells
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val stats: StateFlow<BerandaStats> = combine(repository.reportCount, repository.cellCount) { reports, cells ->
        BerandaStats(reportCount = reports, cellCount = cells)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), BerandaStats(null, null))

    // teks yang kelihatan di kolom cari
    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()

    // teks yang beneran dicari, dikosongkan pas hasil dipilih biar nggak nyari ulang
    private val searchInput = MutableStateFlow("")

    // tunggu pengguna berhenti ngetik dulu baru kirim request
    // flatMapLatest membatalkan request lama kalau teksnya berubah, jadi yang tampil cuma hasil teks terakhir
    val search: StateFlow<SearchState> = searchInput
        .debounce { if (it.isBlank()) 0L else DEBOUNCE_MS }
        .flatMapLatest { input ->
            val trimmed = input.trim()
            if (trimmed.length < MIN_QUERY_LENGTH) {
                flowOf<SearchState>(SearchState.Idle)
            } else {
                flow<SearchState> {
                    emit(SearchState.Loading)
                    emit(geoapify.search(trimmed).toSearchState())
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

    // kamera peta kecil Beranda, terpisah dari kamera tab Peta
    var camera: MapCamera?
        get() = savedState.mapCamera
        set(value) {
            savedState.mapCamera = value
        }
}

// ubah hasil Geoapify jadi pesan yang ramah buat pengguna
private fun PlaceSearchResult.toSearchState(): SearchState = when (this) {
    is PlaceSearchResult.Success ->
        if (places.isEmpty()) SearchState.Message("Lokasi tidak ditemukan.") else SearchState.Results(places)
    PlaceSearchResult.NoApiKey ->
        SearchState.Message("Pencarian lokasi belum aktif. API key Geoapify belum diisi.")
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
