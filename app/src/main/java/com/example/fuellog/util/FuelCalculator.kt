package com.example.fuellog.util

import java.math.RoundingMode

/**
 * 加油数据计算引擎
 *
 * 严格遵循以下自动计算规则：
 * 1. 本次加油行驶里程 = 当前总里程 - 上一条记录的总里程
 * 2. 油价 = 加油价格 ÷ 加油升数
 * 3. 本轮每公里所需油费 = 加油价格 ÷ 本次加油行驶里程
 * 4. 百公里油耗 = (加油升数 ÷ 本次加油行驶里程) × 100
 * 5. 第一条记录：没有上一条里程，派生字段为 null（界面显示"无"），不计算
 * 6. 校验：新增记录总里程不能小于上一条总里程
 * 7. 数值统一保留 2 位小数
 */
object FuelCalculator {

    /**
     * 由输入的原始字段计算派生字段。
     *
     * @param totalMileage 当前记录总里程
     * @param liters       加油升数
     * @param cost         加油总金额
     * @param prevMileage  上一条记录的总里程；为 null 表示这是第一条记录
     * @return 计算结果
     */
    fun calculate(
        totalMileage: Double,
        liters: Double,
        cost: Double,
        prevMileage: Double?
    ): DerivedResult {
        // 油价 = 金额 ÷ 升数（只要升数有效即可算）
        val unitPrice = if (liters > 0) round2(cost / liters) else null

        // 第一条记录（无上一条里程）：行驶里程、每公里油费、百公里油耗不计算
        if (prevMileage == null) {
            return DerivedResult(
                tripDistance = null,
                unitPrice = unitPrice,
                costPerKm = null,
                fuelPer100 = null
            )
        }

        val trip = totalMileage - prevMileage
        if (trip <= 0) {
            // 行驶里程异常（倒挂或为 0），派生字段不计算
            return DerivedResult(
                tripDistance = null,
                unitPrice = unitPrice,
                costPerKm = null,
                fuelPer100 = null
            )
        }

        val tripDistance = round2(trip)
        val costPerKm = round2(cost / trip)
        val fuelPer100 = round2(liters / trip * 100.0)

        return DerivedResult(
            tripDistance = tripDistance,
            unitPrice = unitPrice,
            costPerKm = costPerKm,
            fuelPer100 = fuelPer100
        )
    }

    /** 保留 2 位小数（四舍五入） */
    fun round2(value: Double): Double {
        return value.toBigDecimal().setScale(2, RoundingMode.HALF_UP).toDouble()
    }
}

data class DerivedResult(
    val tripDistance: Double?,
    val unitPrice: Double?,
    val costPerKm: Double?,
    val fuelPer100: Double?
)
