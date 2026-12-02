package com.cleanesia.feature.activity

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.cleanesia.CleanesiaApp
import com.cleanesia.data.local.ReportEntity
import com.cleanesia.data.repository.ReportRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

class AktivitasViewModel(repository: ReportRepository) : ViewModel() {

    /** Laporan terbaru di atas. Null sampai Room mengirim hasil pertama. */
    val reports: StateFlow<List<ReportEntity>?> = repository.reports
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    companion object {
        val Factory = viewModelFactory {
            initializer {
                AktivitasViewModel((this[APPLICATION_KEY] as CleanesiaApp).reportRepository)
            }
        }
    }
}
