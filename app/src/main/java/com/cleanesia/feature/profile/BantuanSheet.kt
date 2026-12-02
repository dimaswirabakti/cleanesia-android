package com.cleanesia.feature.profile

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.cleanesia.ui.theme.Background
import com.cleanesia.ui.theme.Ink900

// Label "Laporan" dan "Kirim Laporan" harus sama dengan tab di MainScreen dan tombol di alur lapor.
private const val BANTUAN_TEXT =
    "Cara melapor:\n\n" +
        "1. Tekan menu Laporan di navigasi bawah.\n" +
        "2. Potret sampah di lokasi dengan kamera ponsel.\n" +
        "3. Pilih jenis sampah yang terlihat di foto.\n" +
        "4. Pilih tingkat keparahan, lalu tekan Kirim Laporan.\n\n" +
        "Laporan disimpan di perangkat, jadi tetap bisa dibuat tanpa internet. " +
        "Semua laporan dapat dilihat di menu Aktivitas."

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun BantuanSheet(onDismiss: () -> Unit) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = Background,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 24.dp)
                .navigationBarsPadding(),
        ) {
            Text("Bantuan", style = MaterialTheme.typography.titleLarge, color = Ink900)
            Spacer(Modifier.height(16.dp))
            Text(BANTUAN_TEXT, style = MaterialTheme.typography.bodyMedium, color = Ink900)
        }
    }
}
