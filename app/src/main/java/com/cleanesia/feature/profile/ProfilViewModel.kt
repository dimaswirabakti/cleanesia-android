package com.cleanesia.feature.profile

import android.app.Application
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.cleanesia.CleanesiaApp
import com.cleanesia.data.repository.ReportRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn

class ProfilViewModel(app: Application, repository: ReportRepository) : ViewModel() {

    val reportCount: StateFlow<Int> = repository.reportCount
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    /** Jumlah sel peta. Semua laporan milik pengguna, jadi sama dengan jumlah lokasi unik. */
    val cellCount: StateFlow<Int> = repository.cellCount
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    /** Null sampai SharedPreferences selesai dibaca. */
    val contributorId: StateFlow<String?> = flow { emit(ContributorId.get(app)) }
        .flowOn(Dispatchers.IO)
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    // Nilai awal dari jaringan aktif supaya status tidak berkedip saat layar dibuka.
    val online: StateFlow<Boolean> = observeOnline(app)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), isOnlineNow(app))

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as CleanesiaApp
                ProfilViewModel(app, app.reportRepository)
            }
        }
    }
}
