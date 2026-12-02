package com.cleanesia.feature.landing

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
import com.cleanesia.ui.theme.Brand500

@Composable
fun LandingScreen(
    onMulai: () -> Unit,
    onPelajari: () -> Unit,
) {
    Box(modifier = Modifier.fillMaxSize()) {
        Image(
            painter = painterResource(R.drawable.landing_bg),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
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
                onClick = onMulai,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Brand500,
                    contentColor = Color.White,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
            ) {
                Text(
                    text = "Mulai Sekarang",
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 16.sp),
                )
            }
            Spacer(Modifier.height(8.dp))
            OutlinedButton(
                onClick = onPelajari,
                shape = CircleShape,
                border = BorderStroke(1.5.dp, Brand500),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = Brand500),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
            ) {
                Text(
                    text = "Pelajari Lebih Lanjut",
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 16.sp),
                )
            }
            Spacer(Modifier.weight(1f))
        }
    }
}
