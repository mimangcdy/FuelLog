package com.example.fuellog.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * 加油记录实体
 *
 * 字段说明：
 * - id           序号（自增）
 * - time         加油时间（毫秒时间戳）
 * - totalMileage 总里程（公里，表显里程）
 * - liters       加油升数
 * - cost         加油价格（本次加油总金额）
 * - note         备注（加油站、油品、路况等）
 *
 * 派生字段（保存时计算后一并存储，便于列表直接展示与筛选统计）：
 * - tripDistance 本次加油行驶里程 = 当前总里程 - 上一条总里程（第一条为 null）
 * - unitPrice    油价 = 加油价格 ÷ 加油升数
 * - costPerKm    本轮每公里所需油费 = 加油价格 ÷ 本次加油行驶里程
 * - fuelPer100   百公里油耗 = (加油升数 ÷ 本次加油行驶里程) × 100
 */
@Entity(tableName = "fuel_record")
data class FuelRecord(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val time: Long,
    val totalMileage: Double,
    val liters: Double,
    val cost: Double,
    val note: String = "",
    val tripDistance: Double? = null,
    val unitPrice: Double? = null,
    val costPerKm: Double? = null,
    val fuelPer100: Double? = null
)
