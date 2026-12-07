package com.cleanesia.data.repository

import androidx.room.withTransaction
import com.cleanesia.core.geo.computeCellId
import com.cleanesia.core.geo.shouldReplaceCell
import com.cleanesia.data.local.AppDatabase
import com.cleanesia.data.local.CellEntity
import com.cleanesia.data.local.ReportEntity
import com.cleanesia.model.Severity
import com.cleanesia.model.WasteType
import kotlinx.coroutines.flow.Flow

// satu pintu buat baca dan tulis laporan, jadi ViewModel nggak perlu tahu soal DAO
class ReportRepository(private val db: AppDatabase) {
    private val reportDao = db.reportDao()
    private val cellDao = db.cellDao()

    val reports: Flow<List<ReportEntity>> = reportDao.observeAll()
    val cells: Flow<List<CellEntity>> = cellDao.observeAll()
    val reportCount: Flow<Int> = reportDao.observeCount()
    val cellCount: Flow<Int> = cellDao.observeCount()

    // simpan laporan dan update kotak petanya dalam satu transaksi biar datanya nggak setengah jadi
    suspend fun addReport(
        types: List<WasteType>,
        severity: Severity,
        lat: Double,
        lng: Double,
        createdAt: Long,
        photoPath: String?,
    ): Long = db.withTransaction {
        val cellId = computeCellId(lat, lng)
        val id = reportDao.insert(
            ReportEntity(
                types = types,
                severity = severity,
                lat = lat,
                lng = lng,
                cellId = cellId,
                createdAt = createdAt,
                photoPath = photoPath,
            )
        )
        // kotak cuma diganti kalau laporan ini lebih baru dari yang sudah tersimpan
        val current = cellDao.get(cellId)
        if (shouldReplaceCell(current?.latestReportAt, createdAt)) {
            cellDao.upsert(
                CellEntity(
                    cellId = cellId,
                    latestSeverity = severity,
                    latestReportAt = createdAt,
                    types = types,
                )
            )
        }
        id
    }
}
