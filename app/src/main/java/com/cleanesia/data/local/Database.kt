package com.cleanesia.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import androidx.room.Upsert
import com.cleanesia.model.Severity
import com.cleanesia.model.WasteType
import kotlinx.coroutines.flow.Flow

// satu baris = satu laporan warga, createdAt dalam epoch milidetik
@Entity(tableName = "reports", indices = [Index("cellId")])
data class ReportEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val types: List<WasteType>,
    val severity: Severity,
    val lat: Double,
    val lng: Double,
    val cellId: String,
    val createdAt: Long,
    // path absolut foto di filesDir/foto, null kalau laporan dari data uji
    val photoPath: String?,
)

// ringkasan per kotak peta, isinya selalu ikut laporan terbaru di kotak itu
@Entity(tableName = "cells")
data class CellEntity(
    @PrimaryKey val cellId: String,
    val latestSeverity: Severity,
    val latestReportAt: Long,
    val types: List<WasteType>,
)

// Room cuma ngerti tipe dasar, jadi enum diubah ke angka dan list ke teks "0,3"
class Converters {
    @TypeConverter
    fun wasteTypesToString(types: List<WasteType>): String =
        types.sortedBy { it.index }.joinToString(",") { it.index.toString() }

    @TypeConverter
    fun stringToWasteTypes(value: String): List<WasteType> =
        if (value.isEmpty()) emptyList() else value.split(",").map { WasteType.fromIndex(it.toInt()) }

    @TypeConverter
    fun severityToLevel(severity: Severity): Int = severity.level

    @TypeConverter
    fun levelToSeverity(level: Int): Severity = Severity.fromLevel(level)
}

@Dao
interface ReportDao {
    @Insert
    suspend fun insert(report: ReportEntity): Long

    // pakai Flow biar layar otomatis update tiap ada laporan baru
    @Query("SELECT * FROM reports ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<ReportEntity>>

    @Query("SELECT COUNT(*) FROM reports")
    fun observeCount(): Flow<Int>
}

@Dao
interface CellDao {
    @Query("SELECT * FROM cells WHERE cellId = :cellId")
    suspend fun get(cellId: String): CellEntity?

    // insert kalau belum ada, update kalau sudah ada
    @Upsert
    suspend fun upsert(cell: CellEntity)

    @Query("SELECT * FROM cells")
    fun observeAll(): Flow<List<CellEntity>>

    @Query("SELECT COUNT(*) FROM cells")
    fun observeCount(): Flow<Int>
}

@Database(entities = [ReportEntity::class, CellEntity::class], version = 1, exportSchema = true)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun reportDao(): ReportDao
    abstract fun cellDao(): CellDao

    companion object {
        fun build(context: Context): AppDatabase =
            Room.databaseBuilder(context, AppDatabase::class.java, "cleanesia.db")
                // belum rilis, jadi kalau skema berubah data lama dihapus aja dulu
                // nanti sebelum rilis pertama perlu diganti migrasi beneran
                .fallbackToDestructiveMigration(dropAllTables = true)
                .build()
    }
}
