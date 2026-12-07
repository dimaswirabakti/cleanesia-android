package com.cleanesia.feature.profile

import android.app.Application
import android.content.Context
import androidx.core.content.edit
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.cleanesia.CleanesiaApp
import com.cleanesia.core.network.isOnlineNow
import com.cleanesia.core.network.observeOnline
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlin.random.Random

class ProfilViewModel(app: Application) : AndroidViewModel(app) {
    private val repository = getApplication<CleanesiaApp>().reportRepository

    val reportCount: StateFlow<Int> = repository.reportCount
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    // semua laporan milik pengguna ini, jadi jumlah kotak peta sama dengan jumlah lokasi unik
    val cellCount: StateFlow<Int> = repository.cellCount
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    // dibaca di thread IO karena SharedPreferences baca disk, null sampai selesai
    val contributorId: StateFlow<String?> = flow { emit(loadContributorId(app)) }
        .flowOn(Dispatchers.IO)
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    // nilai awal diambil langsung dari jaringan aktif biar label nggak kedip pas layar dibuka
    val online: StateFlow<Boolean> = observeOnline(app)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), isOnlineNow(app))
}

// huruf yang gampang ketuker kayak O, 0, I, dan 1 sengaja dibuang
private const val ID_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"

// ID anonim misalnya "WRG-GV3SNQ", dibuat sekali lalu disimpan biar tetap sama sampai data aplikasi dihapus
private fun loadContributorId(context: Context): String {
    val prefs = context.getSharedPreferences("profil", Context.MODE_PRIVATE)
    prefs.getString("contributor_id", null)?.let { return it }
    val id = "WRG-" + (1..6).map { ID_ALPHABET[Random.nextInt(ID_ALPHABET.length)] }.joinToString("")
    prefs.edit { putString("contributor_id", id) }
    return id
}
