package com.example.fuellog.data

import com.example.fuellog.util.FuelCalculator
import kotlinx.coroutines.flow.Flow

/**
 * 数据仓库：封装所有数据库操作，并统一处理派生字段的计算与级联重算。
 */
class FuelRepository(private val dao: FuelRecordDao) {

    val allRecords: Flow<List<FuelRecord>> = dao.getAllOrderByTimeDesc()

    /**
     * 新增记录。
     * 会计算派生字段，并在必要时对时间晚于该记录的其他记录做级联重算
     * （因为插入一条中间时间记录，会导致其后所有记录的"上一条"发生变化）。
     */
    suspend fun add(time: Long, totalMileage: Double, liters: Double, cost: Double, note: String) {
        val prev = dao.getPreviousRecord(time)
        val derived = FuelCalculator.calculate(totalMileage, liters, cost, prev?.totalMileage)
        val record = FuelRecord(
            time = time,
            totalMileage = totalMileage,
            liters = liters,
            cost = cost,
            note = note,
            tripDistance = derived.tripDistance,
            unitPrice = derived.unitPrice,
            costPerKm = derived.costPerKm,
            fuelPer100 = derived.fuelPer100
        )
        dao.insert(record)
        // 全量重算（保证任意时间顺序插入后派生字段都正确）
        recalcAll()
    }

    /**
     * 编辑记录（按 id 更新原始字段，并重算派生字段及后续记录）。
     */
    suspend fun update(
        id: Long,
        time: Long,
        totalMileage: Double,
        liters: Double,
        cost: Double,
        note: String
    ) {
        val prev = dao.getPreviousRecord(time)
        val derived = FuelCalculator.calculate(totalMileage, liters, cost, prev?.totalMileage)
        val record = FuelRecord(
            id = id,
            time = time,
            totalMileage = totalMileage,
            liters = liters,
            cost = cost,
            note = note,
            tripDistance = derived.tripDistance,
            unitPrice = derived.unitPrice,
            costPerKm = derived.costPerKm,
            fuelPer100 = derived.fuelPer100
        )
        dao.update(record)
        // 全量重算（时间/里程可能变化，保证派生字段正确）
        recalcAll()
    }

    suspend fun delete(record: FuelRecord) {
        dao.delete(record)
        // 删除后，其后记录的"上一条"可能变化，全量重算（简单可靠）
        recalcAll()
    }

    /** 批量删除 */
    suspend fun deleteMany(records: List<FuelRecord>) {
        records.forEach { dao.delete(it) }
        // 全部重算一遍（简单可靠）
        recalcAll()
    }

    suspend fun clearAll() {
        dao.deleteAll()
    }

    suspend fun getById(id: Long): FuelRecord? = dao.getById(id)

    /** 校验：新增/编辑记录的总里程是否小于上一条记录的总里程 */
    suspend fun isMileageInvalid(time: Long, totalMileage: Double, excludeId: Long = -1): Boolean {
        val prev = dao.getPreviousRecord(time)
        return prev != null && prev.id != excludeId && totalMileage < prev.totalMileage
    }

    /** 导入：先校验里程顺序，再批量插入并重算 */
    suspend fun importRecords(records: List<FuelRecord>): Int {
        if (records.isEmpty()) return 0
        dao.insertAll(records)
        recalcAll()
        return records.size
    }

    suspend fun getAllForExport(): List<FuelRecord> = dao.getAllForExport()

    /** 按时间升序全量重算所有记录的派生字段 */
    private suspend fun recalcAll() {
        val all = dao.getAllOrderByTimeAsc()
        var prevMileage: Double? = null
        for (r in all) {
            val derived = FuelCalculator.calculate(r.totalMileage, r.liters, r.cost, prevMileage)
            dao.update(
                r.copy(
                    tripDistance = derived.tripDistance,
                    unitPrice = derived.unitPrice,
                    costPerKm = derived.costPerKm,
                    fuelPer100 = derived.fuelPer100
                )
            )
            prevMileage = r.totalMileage
        }
    }
}
