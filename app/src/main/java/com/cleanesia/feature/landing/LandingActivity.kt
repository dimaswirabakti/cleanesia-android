package com.cleanesia.feature.landing

import android.Manifest
import android.content.Intent
import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cleanesia.R
import com.cleanesia.feature.about.TentangActivity
import com.cleanesia.feature.main.MainActivity
import com.cleanesia.ui.theme.Brand500
import com.cleanesia.ui.theme.CleanesiaTheme

// layar pembuka, sekaligus tempat minta izin lokasi pertama kali
class LandingActivity : ComponentActivity() {

    // apa pun jawaban izinnya, pengguna tetap masuk ke aplikasi
    private val requestLocation = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        startActivity(Intent(this, MainActivity::class.java))
        finish()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // latar fotonya gelap, jadi ikon status bar dan navigasi dibikin terang
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
        )
        setContent {
            CleanesiaTheme {
                LandingScreen(
                    onStart = {
                        requestLocation.launch(
                            arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
                        )
                    },
                    onLearnMore = { startActivity(Intent(this, TentangActivity::class.java)) },
                )
            }
        }
    }
}

@Composable
private fun LandingScreen(onStart: () -> Unit, onLearnMore: () -> Unit) {
    Box(modifier = Modifier.fillMaxSize()) {
        Image(
            painter = painterResource(R.drawable.landing_bg),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        // gradasi gelap di bawah biar teks dan tombol tetap kebaca di atas foto
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.3f to Color.Transparent,
                        0.65f to Color.Black.copy(alpha = 0.54f),
                        1f to Color.Black.copy(alpha = 0.87f),
                    )
                ),
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // pakai weight biar jarak antar bagian ikut proporsional di layar tinggi maupun pendek
            Spacer(Modifier.weight(5f))
            Image(
                painter = painterResource(R.drawable.logo_cleanesia_vertikal),
                contentDescription = "Cleanesia",
                modifier = Modifier.width(190.dp),
            )
            Spacer(Modifier.height(16.dp))
            Text(
                text = "Aplikasi Pemetaan Sebaran Sampah Laut\nBerbasis Laporan Warga",
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.85f),
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.weight(4f))
            HorizontalDivider(thickness = 1.dp, color = Color.White.copy(alpha = 0.24f))
            Spacer(Modifier.height(24.dp))
            Button(
                onClick = onStart,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(containerColor = Brand500, contentColor = Color.White),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
            ) {
                Text("Mulai Sekarang", style = MaterialTheme.typography.titleMedium.copy(fontSize = 16.sp))
            }
            Spacer(Modifier.height(8.dp))
            OutlinedButton(
                onClick = onLearnMore,
                shape = CircleShape,
                border = BorderStroke(1.5.dp, Brand500),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = Brand500),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
            ) {
                Text("Pelajari Lebih Lanjut", style = MaterialTheme.typography.titleMedium.copy(fontSize = 16.sp))
            }
            Spacer(Modifier.weight(1f))
        }
    }
}
