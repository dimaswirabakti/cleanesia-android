package com.cleanesia.feature.report

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.cleanesia.R
import com.cleanesia.feature.main.MainActivity
import com.cleanesia.ui.components.PrimaryButton
import com.cleanesia.ui.theme.Background
import com.cleanesia.ui.theme.CleanesiaTheme
import com.cleanesia.ui.theme.Ink600
import com.cleanesia.ui.theme.Success

// langkah 3 alur lapor, konfirmasi laporan sudah tersimpan
class ReportDoneActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            CleanesiaTheme {
                ReportDoneScreen(onBackToHome = ::backToMain)
            }
        }
    }

    // CLEAR_TOP buang semua layar di atas MainActivity, SINGLE_TOP pakai MainActivity yang sudah ada
    // jadi isi tab lain nggak ke-reset, lalu extra-nya minta MainActivity pindah ke tab Beranda
    private fun backToMain() {
        startActivity(
            Intent(this, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                .putExtra(MainActivity.EXTRA_SHOW_BERANDA, true)
        )
        finish()
    }
}

@Composable
private fun ReportDoneScreen(onBackToHome: () -> Unit) {
    // tombol back sistem disamakan dengan tombol di layar, nggak ada gunanya balik ke layar Foto
    BackHandler(onBack = onBackToHome)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Background)
            .safeDrawingPadding()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(96.dp)
                .background(Success, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(painterResource(R.drawable.ic_check), contentDescription = null, tint = Color.White, modifier = Modifier.size(52.dp))
        }
        Spacer(Modifier.height(24.dp))
        Text("Laporan Tersimpan!", style = MaterialTheme.typography.displayLarge, textAlign = TextAlign.Center)
        Spacer(Modifier.height(8.dp))
        Text(
            text = "Laporan kamu sudah tersimpan di perangkat dan tampil di peta.",
            style = MaterialTheme.typography.bodyMedium,
            color = Ink600,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(32.dp))
        PrimaryButton(text = "Kembali ke Beranda", onClick = onBackToHome)
    }
}
