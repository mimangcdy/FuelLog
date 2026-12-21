package com.example.fuellog.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface FuelRecordDao {

    @Query("SELECT * FROM fuel_record ORDER BY time DESC")
    fun getAllOrderByTimeDesc(): Flow<List<FuelRecord>>

    /** 按时间升序，用于计算相邻两条记录的里程差 */
    @Query("SELECT * FROM fuel_record ORDER BY time ASC")
    suspend fun getAllOrderByTimeAsc(): List<FuelRecord>

    /** 上一条记录：时间严格早于给定时间、且时间最大的那一条 */
    @Query(
        "SELECT * FROM fuel_record WHERE time < :time ORDER BY time DESC LIMIT 1"
    )
    suspend fun getPreviousRecord(time: Long): FuelRecord?

    /** 时间晚于当前记录的第一条（编辑时用于重新计算后续记录） */
    @Query(
        "SELECT * FROM fuel_record WHERE time > :time ORDER BY time ASC"
    )
    suspend fun getRecordsAfter(time: Long): List<FuelRecord>

    @Query("SELECT * FROM fuel_record WHERE id = :id")
    suspend fun getById(id: Long): FuelRecord?

    @Query("SELECT * FROM fuel_record ORDER BY time DESC")
    suspend fun getAllForExport(): List<FuelRecord>

    @Query("SELECT COUNT(*) FROM fuel_record")
    suspend fun count(): Int

    @Insert
    suspend fun insert(record: FuelRecord): Long

    @Update
    suspend fun update(record: FuelRecord)

    @Delete
    suspend fun delete(record: FuelRecord)

    @Query("DELETE FROM fuel_record")
    suspend fun deleteAll()

    @Insert
    suspend fun insertAll(records: List<FuelRecord>)
}
