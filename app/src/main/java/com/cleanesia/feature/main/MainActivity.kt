package com.cleanesia.feature.main

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.lifecycleScope
import com.cleanesia.CleanesiaApp
import com.cleanesia.core.photo.cleanOrphanPhotos
import com.cleanesia.ui.theme.CleanesiaTheme
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    /**
     * Sengaja di field Activity, bukan di saved state: nilainya hilang saat Activity dibuat ulang
     * (rotasi), sehingga permintaan lama tidak diproses dua kali.
     */
    private var berandaRequest by mutableIntStateOf(0)

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.getBooleanExtra(EXTRA_SHOW_BERANDA, false)) berandaRequest++
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // Hanya saat dibuat dari nol, bukan saat rotasi atau pemulihan proses.
        if (savedInstanceState == null) {
            lifecycleScope.launch(Dispatchers.IO) {
                cleanOrphanPhotos(File(filesDir, "foto"), (application as CleanesiaApp).reportRepository)
            }
        }
        setContent {
            CleanesiaTheme {
                MainScreen(berandaRequest = berandaRequest)
            }
        }
    }

    companion object {
        /** Extra Boolean: buka tab Beranda saat MainActivity dipakai ulang lewat onNewIntent. */
        const val EXTRA_SHOW_BERANDA = "com.cleanesia.extra.SHOW_BERANDA"
    }
}
