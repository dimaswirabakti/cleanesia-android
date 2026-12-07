# Cleanesia

Cleanesia adalah aplikasi Android untuk memetakan sampah di pesisir. Warga memotret sampah, memilih jenis dan tingkat keparahannya, lalu laporan masuk ke sel peta seluas 0,001 derajat (sekitar 110 meter). Warna sel mengikuti laporan terbaru di sel itu. Peta dibuka di pesisir selatan Bantul, dari Pantai Parangtritis sampai Pantai Baru, kalau lokasi pengguna belum diketahui.

Repo ini berisi versi Kotlin native dengan Jetpack Compose, dibuat untuk praktikum PPPBD. Laporan, sel peta, dan ID kontributor tersimpan di perangkat. Layanan eksternal yang dipakai hanya pencarian lokasi Photon dan tile peta OpenStreetMap.

## Layar dan alur

Aplikasi punya enam Activity: Landing, Main, tiga layar alur lapor, dan Tentang.

Landing menampilkan logo dan tagline. Tombol "Mulai Sekarang" meminta izin lokasi lalu membuka layar utama, termasuk kalau izin ditolak. "Pelajari Lebih Lanjut" membuka Tentang.

Layar utama (MainActivity) punya navigasi bawah dengan lima tab:

- Beranda berisi kolom pencarian lokasi, peta kecil, jumlah laporan dan lokasi terpantau, tautan "Lihat Peta", dan tombol "Laporkan Sampah". Memilih hasil pencarian menggeser peta kecil ke lokasi itu.
- Peta menampilkan semua sel berwarna. Mengetuk peta membuka lembar bawah dengan keparahan, jenis sampah, dan waktu laporan terakhir di sel itu.
- Laporan membuka alur lapor di Activity terpisah, tanpa mengganti tab yang aktif.
- Aktivitas mendaftar laporan yang sudah tersimpan: foto, jenis, keparahan, dan waktunya.
- Profil menampilkan ID kontributor anonim, status daring atau luring, jumlah laporan, dan menu ke Tentang dan Bantuan.

Alur lapor terdiri dari tiga layar. Foto membuka aplikasi kamera perangkat, dan foto hanya bisa diambil dari kamera, tanpa galeri. Detail menampilkan foto, koordinat lokasi, pilihan jenis sampah (satu atau lebih dari lima: Plastik, Styrofoam, Logam, Kaca, Jaring), dan satu dari lima tingkat keparahan. Setelah "Kirim Laporan", layar Laporan Tersimpan muncul, dan tombol "Kembali ke Beranda" membuka tab Beranda.

Tentang (TentangActivity) menjelaskan tujuan aplikasi dan dibuka dari Landing atau Profil. Bantuan adalah lembar bawah di Profil dengan empat langkah cara melapor.

## Teknologi

| Komponen | Versi |
|---|---|
| Android Gradle Plugin | 9.5.3 |
| Gradle | 9.6.0 |
| Kotlin | 2.2.10 |
| KSP | 2.3.14 |
| Compose BOM (Material 3) | 2026.02.01 |
| Activity Compose | 1.13.0 |
| Lifecycle (runtime dan viewmodel Compose) | 2.11.1 |
| Room | 2.8.5 |
| Retrofit dan converter kotlinx-serialization | 3.0.0 |
| kotlinx-serialization-json | 1.9.0 |
| osmdroid | 6.1.20 |

Pencarian lokasi di Beranda memanggil Photon. `PhotonClient.kt` memakai alamat dasar `https://photon.komoot.io/`, dan interface `PhotonApi` di file yang sama memanggil path `api/` dengan parameter `q`, `limit`, `lat`, `lon`, `zoom`, dan `location_bias_scale`. Server publik itu berbatas fair use tanpa jaminan ketersediaan, jadi klien mengembalikan kegagalan sebagai hasil biasa tanpa melempar exception.

osmdroid memuat tile peta dari OpenStreetMap.

Atribusi:

- Data peta dari kontributor OpenStreetMap, lisensi ODbL (https://www.openstreetmap.org/copyright).
- Pencarian lokasi oleh Photon (https://photon.komoot.io), layanan Komoot berbasis data OpenStreetMap.

## Cara menjalankan

Kamu butuh Android Studio 2026.2 atau lebih baru (versi yang dipakai tim) dan SDK Platform 37. Gradle berjalan di JDK 25, sesuai `gradle/gradle-daemon-jvm.properties`. Pilih JetBrains Runtime 25 bawaan Android Studio sebagai Gradle JDK. Kalau JDK 25 tidak ada, plugin foojay di `settings.gradle.kts` bisa mengunduhnya. Kode dikompilasi ke bytecode Java 11, dengan minSdk 24 dan targetSdk 37.

```
git clone https://github.com/dimaswirabakti/cleanesia-android.git
cd cleanesia-android
./gradlew test assembleDebug
```

APK debug ada di `app/build/outputs/apk/debug/app-debug.apk`. Pasang ke perangkat atau emulator dengan `adb install -r`, atau jalankan dari Android Studio. Di emulator, layar Foto memakai kamera virtual bawaan.

Manifest meminta empat izin. INTERNET dan ACCESS_NETWORK_STATE dipakai untuk tile peta, Photon, dan status daring di Profil. ACCESS_COARSE_LOCATION dan ACCESS_FINE_LOCATION dipakai untuk posisi di peta dan lokasi laporan. Aplikasi tidak meminta izin CAMERA karena foto diambil lewat aplikasi kamera dan FileProvider. Izin lokasi diminta saat "Mulai Sekarang" ditekan. Kalau ditolak, aplikasi tetap terbuka dan layar Detail menawarkan jalan ke pengaturan aplikasi.

## Struktur kode

```
app/src/main/java/com/cleanesia
  CleanesiaApp.kt     objek bersama (database, repository, Photon) dan pengaturan osmdroid
  core/geo            computeCellId, cellBounds, aturan penggantian sel
  core/location       lokasi pengguna sekali ambil
  core/network        status daring atau luring
  core/photo          folder foto, pembaca foto dengan orientasi EXIF, pembersih foto yatim
  data/local          Room: entity, DAO, converter, dan database dalam satu file
  data/remote/photon  klien Retrofit untuk Photon
  data/repository     ReportRepository, tempat laporan disimpan dan sel diperbarui
  feature/about       TentangActivity
  feature/activity    tab Aktivitas
  feature/home        tab Beranda
  feature/landing     LandingActivity
  feature/main        MainActivity dan navigasi bawah
  feature/map         tab Peta
  feature/profile     tab Profil, Bantuan, ID kontributor
  feature/report      alur lapor: ReportPhotoActivity, ReportDetailActivity, ReportDoneActivity
  model               Severity dan WasteType
  ui/components       CellMap (osmdroid), TopBar, PrimaryButton
  ui/theme            warna, tipografi Poppins, tema
```

Build debug punya satu tambahan di `app/src/debug`, yaitu pengisi data uji. Unit test ada di `app/src/test`: perhitungan sel dengan fixture, klien Photon, dan pembersih foto yatim.

## Data uji untuk build debug

`DebugSeedReceiver` hanya ada di build debug dan bisa dipicu lewat adb tanpa root. Action `com.cleanesia.debug.SEED` menghapus semua tabel lalu mengisi 12 laporan di sekitar Pantai Parangtritis. Datanya mencakup lima level keparahan, laporan terbaru yang menimpa yang lama, laporan berumur 10 hari (warna lebih pudar), dan laporan berumur 25 hari (abu-abu karena lewat 21 hari).

```
adb shell am broadcast -a com.cleanesia.debug.SEED -n com.cleanesia/.debug.DebugSeedReceiver
```

Action `com.cleanesia.debug.CLEAR` menghapus semua tabel tanpa mengisi ulang. File foto di `files/foto` tidak ikut terhapus.

```
adb shell am broadcast -a com.cleanesia.debug.CLEAR -n com.cleanesia/.debug.DebugSeedReceiver
```

Hasilnya tercatat di logcat dengan tag `DebugSeed`.

## Tim

- Nyoman Dimas Wira Bakti: alur lapor, peta, integrasi.
- Khayr Nouredine Yunus: klien Photon, Beranda.
- Rafa Irhamniyansyah Achmad: Landing, Tentang, Aktivitas, Profil, Bantuan.
