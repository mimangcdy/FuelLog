package com.example.fuellog.ui

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 数值与时间格式化工具
 */
object FormatUtil {

    private val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
    private val dateOnlyFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())

    fun time(millis: Long): String = dateFormat.format(Date(millis))

    fun dateOnly(millis: Long): String = dateOnlyFormat.format(Date(millis))

    fun monthLabel(year: Int, month: Int): String = "${year}年${month}月"

    /** 数值按指定小数位格式化，null 显示"无" */
    fun number(value: Double?, decimalPlaces: Int = 2): String {
        if (value == null) return "无"
        return String.format(Locale.US, "%.${decimalPlaces}f", value)
    }
}
