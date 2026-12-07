package com.cleanesia.core.photo

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import com.cleanesia.data.repository.ReportRepository
import kotlinx.coroutines.flow.first
import java.io.File

// semua foto laporan disimpan di sini, folder yang sama juga didaftarkan di res/xml/file_paths.xml
fun photoDir(context: Context): File = File(context.filesDir, "foto")

// baca foto dalam ukuran kecil biar hemat memori, lalu putar sesuai tag EXIF
// kamera sering cuma nandain arah putar di EXIF dan BitmapFactory nggak baca tag itu
// panggil di thread latar, hasilnya null kalau file nggak kebaca
fun decodePhoto(path: String, maxSidePx: Int): Bitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(path, bounds)
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

    var sampleSize = 1
    while (maxOf(bounds.outWidth, bounds.outHeight) / (sampleSize * 2) >= maxSidePx) sampleSize *= 2
    val bitmap = BitmapFactory.decodeFile(path, BitmapFactory.Options().apply { inSampleSize = sampleSize })
        ?: return null

    val orientation = runCatching {
        ExifInterface(path).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
    }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)

    val matrix = when (orientation) {
        ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> Matrix().apply { setScale(-1f, 1f) }
        ExifInterface.ORIENTATION_ROTATE_180 -> Matrix().apply { setRotate(180f) }
        ExifInterface.ORIENTATION_FLIP_VERTICAL -> Matrix().apply { setScale(1f, -1f) }
        ExifInterface.ORIENTATION_TRANSPOSE -> Matrix().apply { setRotate(90f); postScale(-1f, 1f) }
        ExifInterface.ORIENTATION_ROTATE_90 -> Matrix().apply { setRotate(90f) }
        ExifInterface.ORIENTATION_TRANSVERSE -> Matrix().apply { setRotate(-90f); postScale(-1f, 1f) }
        ExifInterface.ORIENTATION_ROTATE_270 -> Matrix().apply { setRotate(-90f) }
        else -> return bitmap
    }
    return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        .also { if (it !== bitmap) bitmap.recycle() }
}

// foto yatim itu file foto yang nggak dipakai laporan mana pun, misalnya karena aplikasi ditutup sistem pas kamera kebuka
// dikasih jeda 24 jam biar foto dari layar Detail yang masih ada di recent apps nggak ikut kehapus
const val ORPHAN_MAX_AGE_MS = 24L * 60 * 60 * 1000

// dicocokkan lewat nama file karena awalan path absolut bisa beda antar profil pengguna
fun deleteOrphans(photoDir: File, usedNames: Set<String>, nowMs: Long = System.currentTimeMillis()): Int =
    photoDir.listFiles().orEmpty()
        .filter { it.isFile && it.name !in usedNames && nowMs - it.lastModified() > ORPHAN_MAX_AGE_MS }
        .count { it.delete() }

// kalau database gagal dibaca, nggak ada yang dihapus karena lebih aman ragu daripada hilang
// shortcut: semua laporan dimuat sekali pas start, ganti query photoPath aja kalau laporan sudah ribuan
suspend fun cleanOrphanPhotos(photoDir: File, repository: ReportRepository) {
    runCatching {
        val usedNames = repository.reports.first().mapNotNull { it.photoPath?.let(::File)?.name }.toSet()
        deleteOrphans(photoDir, usedNames)
    }
}
