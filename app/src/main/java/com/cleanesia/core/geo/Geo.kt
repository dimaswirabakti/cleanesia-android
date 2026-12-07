package com.cleanesia.core.geo

import kotlin.math.floor

// ukuran satu kotak peta dalam derajat, kira-kira 111 meter
const val CELL_SIZE_DEG = 0.001

// kotak yang laporan terakhirnya lebih tua dari ini dianggap belum terpantau
const val STALE_THRESHOLD_DAYS = 21

// ubah koordinat jadi id kotak, misalnya (-8.0251, 110.3320) jadi "-8026_110331"
// rumusnya harus sama persis dengan versi Flutter biar id kotaknya cocok
fun computeCellId(lat: Double, lng: Double): String {
    val latCell = floor(lat / CELL_SIZE_DEG).toLong()
    val lngCell = floor(lng / CELL_SIZE_DEG).toLong()
    return "${latCell}_$lngCell"
}

data class CellBounds(val latLo: Double, val latHi: Double, val lngLo: Double, val lngHi: Double)

// kebalikan computeCellId, dipakai buat gambar kotak di peta
fun cellBounds(cellId: String): CellBounds {
    val (latPart, lngPart) = cellId.split("_")
    val latCell = latPart.toLong()
    val lngCell = lngPart.toLong()
    return CellBounds(
        latLo = latCell * CELL_SIZE_DEG,
        latHi = (latCell + 1) * CELL_SIZE_DEG,
        lngLo = lngCell * CELL_SIZE_DEG,
        lngHi = (lngCell + 1) * CELL_SIZE_DEG,
    )
}

// laporan dengan waktu sama atau lebih lama nggak boleh menimpa isi kotak
fun shouldReplaceCell(currentLatestAt: Long?, incomingCreatedAt: Long): Boolean =
    currentLatestAt == null || incomingCreatedAt > currentLatestAt
