package com.cleanesia

import android.app.Application
import com.cleanesia.data.local.AppDatabase
import com.cleanesia.data.remote.geoapify.GeoapifyClient
import com.cleanesia.data.repository.ReportRepository
import org.osmdroid.config.Configuration
import java.io.File

// tempat nyimpen objek yang dipakai bareng semua layar, dibuat sekali pas pertama dibutuhkan
// ViewModel ngambilnya lewat getApplication<CleanesiaApp>()
class CleanesiaApp : Application() {
    val database: AppDatabase by lazy { AppDatabase.build(this) }
    val reportRepository: ReportRepository by lazy { ReportRepository(database) }
    val geoapifyClient: GeoapifyClient by lazy { GeoapifyClient.create(this) }

    override fun onCreate() {
        super.onCreate()
        // harus diatur sebelum peta pertama dibuat
        // OSM menolak User-Agent bawaan "osmdroid", dan cache tile ditaruh di cache aplikasi biar nggak butuh izin penyimpanan
        val osmdroidDir = File(cacheDir, "osmdroid")
        Configuration.getInstance().apply {
            userAgentValue = GeoapifyClient.USER_AGENT
            osmdroidBasePath = osmdroidDir
            osmdroidTileCache = File(osmdroidDir, "tiles")
        }
    }
}
