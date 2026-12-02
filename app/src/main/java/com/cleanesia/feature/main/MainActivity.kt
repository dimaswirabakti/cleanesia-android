package com.cleanesia.feature.main

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.lifecycleScope
import com.cleanesia.CleanesiaApp
import com.cleanesia.core.photo.cleanOrphanPhotos
import com.cleanesia.ui.theme.CleanesiaTheme
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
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
                MainScreen()
            }
        }
    }
}
