package com.example.fuellog.util

import com.example.fuellog.data.FuelRecord
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * CSV 导入导出工具
 *
 * 字段顺序（与需求表格一致）：
 * 序号, 加油时间, 总里程, 加油升数, 加油价格, 本轮每公里所需油费,
 * 百公里油耗, 油价, 本次加油行驶里程, 备注
 */
object CsvUtil {

    private val HEADER = listOf(
        "序号", "加油时间", "总里程", "加油升数", "加油价格",
        "本轮每公里所需油费", "百公里油耗", "油价", "本次加油行驶里程", "备注"
    )

    private val DATE_FORMAT = "yyyy-MM-dd HH:mm"

    /** 导出全部记录为 CSV 文本（含表头，UTF-8 带 BOM，Excel 可正确识别中文） */
    fun export(records: List<FuelRecord>): String {
        val sb = StringBuilder()
        // UTF-8 BOM，保证 Excel 打开不乱码
        sb.append('\uFEFF')
        sb.append(HEADER.joinToString(",")).append("\r\n")
        records.forEach { r ->
            sb.append(
                listOf(
                    r.id.toString(),
                    escape(formatTime(r.time)),
                    escape(num(r.totalMileage)),
                    escape(num(r.liters)),
                    escape(num(r.cost)),
                    escape(numOrEmpty(r.costPerKm)),
                    escape(numOrEmpty(r.fuelPer100)),
                    escape(numOrEmpty(r.unitPrice)),
                    escape(numOrEmpty(r.tripDistance)),
                    escape(r.note)
                ).joinToString(",")
            ).append("\r\n")
        }
        return sb.toString()
    }

    /**
     * 导入 CSV 文本，解析为 FuelRecord 列表。
     *
     * @return 解析结果：成功解析的记录列表 + 逐行错误信息
     */
    fun import(text: String): ImportResult {
        // 去掉 BOM
        val content = text.removePrefix("\uFEFF")
        val lines = content.split("\r\n", "\n").filter { it.isNotBlank() }
        if (lines.isEmpty()) {
            return ImportResult(emptyList(), listOf("文件为空"))
        }

        val records = mutableListOf<FuelRecord>()
        val errors = mutableListOf<String>()

        // 判断首行是否为表头
        val startIndex = if (isHeader(lines[0])) 1 else 0

        for (i in startIndex until lines.size) {
            val line = lines[i]
            if (line.isBlank()) continue
            val parts = parseLine(line)
            // 序号 + 时间 + 总里程 + 升数 + 金额 + 3个派生 + 油价 + 里程 + 备注 = 10 列
            if (parts.size < 4) {
                errors.add("第 ${i + 1} 行：列数不足（至少需要 序号、加油时间、总里程、加油升数、加油价格 5 列）")
                continue
            }
            try {
                val id = parts.getOrNull(0)?.trim()?.toLongOrNull() ?: 0L
                val time = parseTime(parts[1].trim())
                val totalMileage = parts[2].trim().toDouble()
                val liters = parts[3].trim().toDouble()
                val cost = parts[4].trim().toDouble()
                val note = parts.getOrNull(9)?.trim() ?: ""

                if (time == null) {
                    errors.add("第 ${i + 1} 行：时间格式错误，应为 yyyy-MM-dd HH:mm")
                    continue
                }
                if (liters <= 0) {
                    errors.add("第 ${i + 1} 行：加油升数必须大于 0")
                    continue
                }

                records.add(
                    FuelRecord(
                        id = id,
                        time = time,
                        totalMileage = totalMileage,
                        liters = liters,
                        cost = cost,
                        note = note
                    )
                )
            } catch (e: Exception) {
                errors.add("第 ${i + 1} 行：数值格式错误（${e.message}）")
            }
        }

        return ImportResult(records, errors)
    }

    private fun isHeader(line: String): Boolean {
        return line.trimStart().startsWith("序号") ||
            line.trimStart().startsWith("\"序号")
    }

    private fun parseLine(line: String): List<String> {
        // 简单 CSV 解析：支持双引号包裹、引号内逗号、"" 转义
        val result = mutableListOf<String>()
        val sb = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < line.length) {
            val c = line[i]
            when {
                c == '"' && inQuotes && i + 1 < line.length && line[i + 1] == '"' -> {
                    sb.append('"')
                    i++
                }
                c == '"' -> inQuotes = !inQuotes
                c == ',' && !inQuotes -> {
                    result.add(sb.toString())
                    sb.clear()
                }
                else -> sb.append(c)
            }
            i++
        }
        result.add(sb.toString())
        return result
    }

    private fun escape(s: String): String {
        return if (s.contains(",") || s.contains("\"") || s.contains("\n")) {
            "\"" + s.replace("\"", "\"\"") + "\""
        } else {
            s
        }
    }

    private fun num(v: Double?): String {
        return if (v == null) "" else String.format(Locale.US, "%.2f", v)
    }

    private fun numOrEmpty(v: Double?): String {
        return if (v == null) "" else String.format(Locale.US, "%.2f", v)
    }

    private fun formatTime(millis: Long): String {
        return SimpleDateFormat(DATE_FORMAT, Locale.getDefault()).format(Date(millis))
    }

    private fun parseTime(s: String): Long? {
        return try {
            SimpleDateFormat(DATE_FORMAT, Locale.getDefault()).parse(s)?.time
        } catch (e: Exception) {
            null
        }
    }
}

data class ImportResult(
    val records: List<FuelRecord>,
    val errors: List<String>
)
