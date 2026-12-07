package com.cleanesia.feature.main

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.lifecycle.lifecycleScope
import com.cleanesia.CleanesiaApp
import com.cleanesia.R
import com.cleanesia.core.photo.cleanOrphanPhotos
import com.cleanesia.core.photo.photoDir
import com.cleanesia.feature.activity.AktivitasScreen
import com.cleanesia.feature.home.BerandaScreen
import com.cleanesia.feature.map.PetaScreen
import com.cleanesia.feature.profile.ProfilScreen
import com.cleanesia.feature.report.ReportPhotoActivity
import com.cleanesia.ui.theme.Brand100
import com.cleanesia.ui.theme.CleanesiaTheme
import com.cleanesia.ui.theme.Ink900
import com.cleanesia.ui.theme.Surface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

// layar utama dengan navigasi bawah lima tab
class MainActivity : ComponentActivity() {

    // naik tiap ada permintaan buka tab Beranda dari layar Laporan Tersimpan
    // sengaja disimpan di field biasa biar hilang pas rotasi, jadi permintaan lama nggak diproses dua kali
    private var berandaRequest by mutableIntStateOf(0)

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.getBooleanExtra(EXTRA_SHOW_BERANDA, false)) berandaRequest++
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // bersihin foto yatim cuma pas aplikasi baru dibuka, bukan pas rotasi
        if (savedInstanceState == null) {
            lifecycleScope.launch(Dispatchers.IO) {
                cleanOrphanPhotos(photoDir(this@MainActivity), (application as CleanesiaApp).reportRepository)
            }
        }
        setContent {
            CleanesiaTheme {
                MainScreen(berandaRequest = berandaRequest)
            }
        }
    }

    companion object {
        const val EXTRA_SHOW_BERANDA = "com.cleanesia.extra.SHOW_BERANDA"
    }
}

private enum class Tab(val label: String, @param:DrawableRes val icon: Int) {
    BERANDA("Beranda", R.drawable.ic_nav_home),
    PETA("Peta", R.drawable.ic_nav_map),
    LAPORAN("Laporan", R.drawable.ic_nav_camera),
    AKTIVITAS("Aktivitas", R.drawable.ic_nav_activity),
    PROFIL("Profil", R.drawable.ic_nav_profile),
}

@Composable
private fun MainScreen(berandaRequest: Int) {
    var selected by rememberSaveable { mutableStateOf(Tab.BERANDA) }
    val context = LocalContext.current

    // cuma perubahan nilai yang mindahin tab, jadi rotasi dan pindah tab biasa nggak kena
    LaunchedEffect(berandaRequest) {
        if (berandaRequest > 0) selected = Tab.BERANDA
    }

    Scaffold(
        // inset atas diurus tiap tab lewat TopBar, Scaffold ini cuma kasih ruang buat navigasi bawah
        contentWindowInsets = WindowInsets(0),
        bottomBar = {
            NavigationBar(containerColor = Surface) {
                Tab.entries.forEach { tab ->
                    val isSelected = tab == selected
                    NavigationBarItem(
                        selected = isSelected,
                        onClick = {
                            // tab Laporan buka alur lapor di Activity sendiri, tab yang aktif nggak berubah
                            if (tab == Tab.LAPORAN) {
                                context.startActivity(Intent(context, ReportPhotoActivity::class.java))
                            } else {
                                selected = tab
                            }
                        },
                        icon = { Icon(painterResource(tab.icon), contentDescription = null) },
                        label = {
                            Text(tab.label, fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal)
                        },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = Ink900,
                            selectedTextColor = Ink900,
                            indicatorColor = Brand100,
                            unselectedIconColor = Ink900,
                            unselectedTextColor = Ink900,
                        ),
                    )
                }
            }
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding),
        ) {
            when (selected) {
                Tab.BERANDA -> BerandaScreen(onOpenMap = { selected = Tab.PETA })
                Tab.PETA -> PetaScreen()
                Tab.AKTIVITAS -> AktivitasScreen()
                Tab.PROFIL -> ProfilScreen()
                Tab.LAPORAN -> Unit // nggak pernah kepilih karena tab ini buka Activity lain
            }
        }
    }
}
