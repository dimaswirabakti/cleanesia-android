package com.cleanesia.feature.about

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cleanesia.R
import com.cleanesia.ui.theme.Background
import com.cleanesia.ui.theme.Brand50
import com.cleanesia.ui.theme.Brand500
import com.cleanesia.ui.theme.Brand700
import com.cleanesia.ui.theme.Ink600
import com.cleanesia.ui.theme.Ink900
import com.cleanesia.ui.theme.Line

private const val APP_VERSION = "v1.0.0"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TentangScreen(onBack: () -> Unit) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Tentang Aplikasi") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(painterResource(R.drawable.ic_back), contentDescription = "Kembali")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Background,
                    scrolledContainerColor = Background,
                ),
            )
        },
        containerColor = Background,
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
                .navigationBarsPadding(),
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Spacer(Modifier.height(24.dp))
                Text(
                    text = "Cleanesia",
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontWeight = FontWeight.Medium,
                        fontSize = 36.sp,
                        lineHeight = 44.sp,
                    ),
                    color = Brand500,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = APP_VERSION,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Brand700,
                    modifier = Modifier
                        .background(Brand50, CircleShape)
                        .padding(horizontal = 14.dp, vertical = 2.dp),
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    text = "Aplikasi Pemetaan Sebaran Sampah Laut\nBerbasis Laporan Warga",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Ink600,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(24.dp))
                InfoCard(
                    title = "Apa itu Cleanesia?",
                    body = "Cleanesia membantu memetakan sebaran sampah laut melalui laporan warga. " +
                        "Warga memotret sampah, memilih jenis dan tingkat keparahannya, " +
                        "lalu laporan ditampilkan pada peta sesuai lokasinya.",
                )
                Spacer(Modifier.height(16.dp))
                InfoCard(
                    title = "Misi Kami",
                    iconRes = R.drawable.ic_leaf,
                    body = "Mendorong kepedulian dan partisipasi warga untuk menjaga laut Indonesia. " +
                        "Setiap laporan menjadi langkah kecil untuk mengenali pencemaran dan " +
                        "mendukung lingkungan laut yang lebih bersih.",
                )
                Spacer(Modifier.height(24.dp))
            }
            Text(
                text = "Cleanesia $APP_VERSION | Dibuat untuk lingkungan laut Indonesia.",
                style = MaterialTheme.typography.bodySmall,
                color = Ink600,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 16.dp),
            )
        }
    }
}

@Composable
private fun InfoCard(title: String, body: String, iconRes: Int? = null) {
    val shape = RoundedCornerShape(8.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, Line, shape)
            .padding(16.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Start,
        ) {
            if (iconRes != null) {
                Icon(
                    painter = painterResource(iconRes),
                    contentDescription = null,
                    tint = Brand700,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.width(8.dp))
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontSize = 16.sp),
                color = Ink900,
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = body,
            style = MaterialTheme.typography.bodyMedium,
            color = Ink600,
        )
    }
}
