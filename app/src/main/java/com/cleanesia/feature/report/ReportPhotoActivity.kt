package com.cleanesia.feature.report

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ElevatedButton
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.core.content.FileProvider
import com.cleanesia.R
import com.cleanesia.core.location.hasLocationPermission
import com.cleanesia.core.photo.photoDir
import com.cleanesia.ui.components.TopBar
import com.cleanesia.ui.theme.Brand700
import com.cleanesia.ui.theme.CleanesiaTheme
import kotlinx.coroutines.launch
import java.io.File

// langkah 1 alur lapor, buka aplikasi kamera lalu oper path fotonya ke layar Detail
// foto cuma bisa dari kamera, sengaja nggak ada pilihan galeri
class ReportPhotoActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            CleanesiaTheme {
                ReportPhotoScreen(
                    onBack = { finish() },
                    onPhotoTaken = { path ->
                        // yang dikirim cuma path file, bitmap terlalu besar buat dititip lewat Intent
                        startActivity(
                            Intent(this, ReportDetailActivity::class.java)
                                .putExtra(ReportDetailActivity.EXTRA_PHOTO_PATH, path)
                        )
                    },
                )
            }
        }
    }
}

@Composable
private fun ReportPhotoScreen(onBack: () -> Unit, onPhotoTaken: (photoPath: String) -> Unit) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    // path disimpan pakai rememberSaveable biar hasil kamera tetap bisa diproses
    // walaupun aplikasi sempat dimatikan sistem selama kamera kebuka
    var pendingPath by rememberSaveable { mutableStateOf<String?>(null) }

    // kalau batal atau filenya kosong, file dihapus biar nggak numpuk
    fun handlePhotoResult(success: Boolean) {
        val path = pendingPath ?: return
        pendingPath = null
        val file = File(path)
        if (success && file.length() > 0) onPhotoTaken(path) else file.delete()
    }

    val takePicture = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { success ->
        handlePhotoResult(success)
    }

    // siapkan file kosong dulu, lalu aplikasi kamera nulis foto ke situ lewat FileProvider
    fun launchCamera() {
        val dir = photoDir(context).apply { mkdirs() }
        val file = File(dir, "${System.currentTimeMillis()}.jpg").apply { createNewFile() }
        pendingPath = file.absolutePath
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        try {
            takePicture.launch(uri)
        } catch (_: ActivityNotFoundException) {
            handlePhotoResult(success = false)
            scope.launch { snackbarHostState.showSnackbar("Aplikasi kamera tidak ditemukan.") }
        }
    }

    // lokasi diambil pas foto diambil, jadi izinnya diminta di sini kalau belum ada
    // apa pun jawabannya kamera tetap dibuka, laporan nanti tertahan di Detail sampai lokasi dapat
    val requestLocation = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { launchCamera() }

    Scaffold(
        topBar = { TopBar("Foto Laporan Sampah", onBack = onBack) },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.Center,
        ) {
            ElevatedButton(
                onClick = {
                    if (hasLocationPermission(context)) {
                        launchCamera()
                    } else {
                        requestLocation.launch(
                            arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
                        )
                    }
                },
                // warna isi tombol diambil dari desain layar Foto
                colors = ButtonDefaults.elevatedButtonColors(containerColor = Color(0xFFF0F5F4), contentColor = Brand700),
                contentPadding = ButtonDefaults.ButtonWithIconContentPadding,
            ) {
                Icon(painterResource(R.drawable.ic_nav_camera), contentDescription = null, modifier = Modifier.size(ButtonDefaults.IconSize))
                Spacer(Modifier.width(ButtonDefaults.IconSpacing))
                Text("Ambil Foto")
            }
        }
    }
}
