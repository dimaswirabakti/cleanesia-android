package com.cleanesia.model

// urutan indeks dikunci karena dipakai buat nyimpen jenis sampah di database
enum class WasteType(val index: Int, val label: String) {
    PLASTIK(0, "Plastik"),
    STYROFOAM(1, "Styrofoam"),
    LOGAM(2, "Logam"),
    KACA(3, "Kaca"),
    JARING(4, "Jaring");

    companion object {
        fun fromIndex(index: Int): WasteType = entries.first { it.index == index }
    }
}

// level 1 sampai 5 sekaligus jadi posisi warna di SeverityColors
enum class Severity(val level: Int, val label: String) {
    SANGAT_RENDAH(1, "Sangat Rendah"),
    RENDAH(2, "Rendah"),
    SEDANG(3, "Sedang"),
    TINGGI(4, "Tinggi"),
    SANGAT_TINGGI(5, "Sangat Tinggi");

    companion object {
        fun fromLevel(level: Int): Severity = entries.first { it.level == level }
    }
}
