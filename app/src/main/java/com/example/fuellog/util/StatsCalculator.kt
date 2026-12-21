package com.example.fuellog.util

import com.example.fuellog.data.FuelRecord

/**
 * 统计汇总计算
 */
object StatsCalculator {

    data class OverallStats(
        val totalCost: Double,
        val totalLiters: Double,
        val totalDistance: Double,
        val avgFuelPer100: Double?,
        val avgCostPerKm: Double?,
        val avgUnitPrice: Double?
    )

    data class YearStats(
        val year: Int,
        val totalCost: Double,
        val totalLiters: Double,
        val totalDistance: Double,
        val avgFuelPer100: Double?
    )

    data class MonthStats(
        val year: Int,
        val month: Int,
        val totalCost: Double
    )

    private val calendarFactory = { java.util.Calendar.getInstance() }

    /** 全部历史汇总 */
    fun overall(records: List<FuelRecord>): OverallStats {
        val totalCost = round(records.sumOf { it.cost })
        val totalLiters = round(records.sumOf { it.liters })
        // 总行驶里程：按时间升序后，末条里程 - 首条里程
        val sorted = records.sortedBy { it.time }
        val totalDistance = if (sorted.size >= 2) {
            round((sorted.last().totalMileage - sorted.first().totalMileage))
        } else 0.0

        // 平均百公里油耗：总升数 ÷ 总行驶里程 × 100
        val avgFuelPer100 = if (totalDistance > 0 && totalLiters > 0) {
            round(totalLiters / totalDistance * 100.0)
        } else null

        // 平均每公里油费：总金额 ÷ 总行驶里程
        val avgCostPerKm = if (totalDistance > 0) {
            round(totalCost / totalDistance)
        } else null

        // 平均油价：总金额 ÷ 总升数
        val avgUnitPrice = if (totalLiters > 0) {
            round(totalCost / totalLiters)
        } else null

        return OverallStats(
            totalCost, totalLiters, totalDistance,
            avgFuelPer100, avgCostPerKm, avgUnitPrice
        )
    }

    /** 按年度统计 */
    fun byYear(records: List<FuelRecord>): List<YearStats> {
        return records.groupBy { yearOf(it.time) }
            .map { (year, list) ->
                val cost = round(list.sumOf { it.cost })
                val liters = round(list.sumOf { it.liters })
                val sorted = list.sortedBy { it.time }
                val distance = if (sorted.size >= 2) {
                    round(sorted.last().totalMileage - sorted.first().totalMileage)
                } else 0.0
                val avgFuel = if (distance > 0 && liters > 0) {
                    round(liters / distance * 100.0)
                } else null
                YearStats(year, cost, liters, distance, avgFuel)
            }
            .sortedByDescending { it.year }
    }

    /** 月度统计（每月加油花费） */
    fun byMonth(records: List<FuelRecord>): List<MonthStats> {
        return records.groupBy { yearOf(it.time) to monthOf(it.time) }
            .map { (key, list) ->
                MonthStats(key.first, key.second, round(list.sumOf { it.cost }))
            }
            .sortedByDescending { it.year * 100 + it.month }
    }

    /** 油耗趋势（按时间升序，取每条记录的百公里油耗） */
    fun fuelTrend(records: List<FuelRecord>): List<Pair<Long, Double?>> {
        return records.sortedBy { it.time }
            .filter { it.fuelPer100 != null }
            .map { it.time to it.fuelPer100 }
    }

    /** 油价趋势（按时间升序） */
    fun priceTrend(records: List<FuelRecord>): List<Pair<Long, Double?>> {
        return records.sortedBy { it.time }
            .filter { it.unitPrice != null }
            .map { it.time to it.unitPrice }
    }

    private fun yearOf(millis: Long): Int {
        val c = calendarFactory().apply { timeInMillis = millis }
        return c.get(java.util.Calendar.YEAR)
    }

    private fun monthOf(millis: Long): Int {
        val c = calendarFactory().apply { timeInMillis = millis }
        return c.get(java.util.Calendar.MONTH) + 1
    }

    private fun round(v: Double): Double = FuelCalculator.round2(v)
}
