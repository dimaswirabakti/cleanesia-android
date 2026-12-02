package com.cleanesia.feature.landing

import android.Manifest
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import com.cleanesia.feature.about.TentangActivity
import com.cleanesia.feature.main.MainActivity
import com.cleanesia.ui.theme.CleanesiaTheme

class LandingActivity : ComponentActivity() {

    // Hasil izin tidak menentukan alur: ditolak pun pengguna tetap masuk ke aplikasi.
    private val requestLocation = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        openMain()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Latar foto gelap, jadi ikon status bar dan navigasi dibuat terang.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        setContent {
            CleanesiaTheme {
                LandingScreen(
                    onMulai = {
                        requestLocation.launch(
                            arrayOf(
                                Manifest.permission.ACCESS_FINE_LOCATION,
                                Manifest.permission.ACCESS_COARSE_LOCATION,
                            )
                        )
                    },
                    onPelajari = {
                        startActivity(Intent(this, TentangActivity::class.java))
                    },
                )
            }
        }
    }

    private fun openMain() {
        startActivity(Intent(this, MainActivity::class.java))
        finish()
    }
}
