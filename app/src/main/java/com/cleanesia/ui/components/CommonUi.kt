package com.cleanesia.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cleanesia.R
import com.cleanesia.ui.theme.Brand700

// bar judul yang sama di semua layar, tombol kembali cuma muncul kalau onBack diisi
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TopBar(title: String, onBack: (() -> Unit)? = null) {
    TopAppBar(
        title = { Text(title) },
        navigationIcon = {
            if (onBack != null) {
                IconButton(onClick = onBack) {
                    Icon(painterResource(R.drawable.ic_back), contentDescription = "Kembali")
                }
            }
        },
    )
}

// tombol hijau lebar yang dipakai di Beranda, Detail, dan Laporan Tersimpan
// pas loading teksnya diganti spinner biar pengguna tahu lagi diproses
@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
    loading: Boolean = false,
    @DrawableRes icon: Int? = null,
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier
            .fillMaxWidth()
            .height(54.dp),
        shape = RoundedCornerShape(6.dp),
        colors = ButtonDefaults.buttonColors(containerColor = Brand700, contentColor = Color.White),
    ) {
        if (loading) {
            CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
            return@Button
        }
        if (icon != null) {
            Icon(painterResource(icon), contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(10.dp))
        }
        Text(text, style = MaterialTheme.typography.titleMedium.copy(fontSize = 16.sp))
    }
}

// teks waktu relatif buat kartu Aktivitas dan lembar info Peta
// dihitung pas item ditampilkan aja, nggak diupdate tiap menit, sama seperti versi Flutter
fun timeAgo(createdAt: Long): String {
    val minutes = (System.currentTimeMillis() - createdAt) / 60_000L
    return when {
        minutes >= 24 * 60 -> "${minutes / (24 * 60)} hari lalu"
        minutes >= 60 -> "${minutes / 60} jam lalu"
        minutes > 0 -> "$minutes menit lalu"
        else -> "Baru saja"
    }
}
