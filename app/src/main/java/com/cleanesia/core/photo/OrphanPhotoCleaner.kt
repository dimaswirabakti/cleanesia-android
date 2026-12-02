package com.cleanesia.core.photo

import com.cleanesia.data.repository.ReportRepository
import kotlinx.coroutines.flow.first
import java.io.File

/**
 * Foto yatim: file di filesDir/foto yang tidak dipakai laporan mana pun, misalnya karena proses
 * dimatikan sistem saat kamera atau layar Detail terbuka. Batas umur 24 jam supaya foto dari
 * layar Detail yang masih ada di recent apps tidak ikut terhapus.
 */
const val ORPHAN_MAX_AGE_MS = 24L * 60 * 60 * 1000

/** Fungsi murni. Dicocokkan lewat nama file karena prefiks path absolut bisa berbeda antar-profil. */
fun selectOrphans(files: List<File>, usedNames: Set<String>, nowMs: Long, maxAgeMs: Long): List<File> =
    files.filter { it.isFile && it.name !in usedNames && nowMs - it.lastModified() > maxAgeMs }

/** Hapus yatim di [photoDir]. Mengembalikan jumlah file yang terhapus. Folder tidak ada berarti 0. */
fun deleteOrphans(
    photoDir: File,
    usedNames: Set<String>,
    nowMs: Long = System.currentTimeMillis(),
): Int = selectOrphans(photoDir.listFiles()?.toList().orEmpty(), usedNames, nowMs, ORPHAN_MAX_AGE_MS)
    .count { it.delete() }

/**
 * Panggil di thread latar. Gagal membaca database berarti tidak ada yang dihapus (ragu, jangan hapus).
 * shortcut: memuat semua laporan sekali saat start, ganti dengan query photoPath saja bila laporan mencapai ribuan.
 */
suspend fun cleanOrphanPhotos(photoDir: File, repository: ReportRepository) {
    runCatching {
        val usedNames = repository.reports.first().mapNotNull { it.photoPath?.let(::File)?.name }.toSet()
        deleteOrphans(photoDir, usedNames)
    }
}
