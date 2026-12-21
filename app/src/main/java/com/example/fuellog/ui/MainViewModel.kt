package com.example.fuellog.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.fuellog.data.AppDatabase
import com.example.fuellog.data.FuelRecord
import com.example.fuellog.data.FuelRepository
import com.example.fuellog.util.CsvUtil
import com.example.fuellog.util.SettingsStore
import com.example.fuellog.util.StatsCalculator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.OutputStream
import java.util.Calendar

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = FuelRepository(
        AppDatabase.getInstance(application).fuelRecordDao()
    )
    val settings = SettingsStore(application)

    /** 筛选：年份（null 表示全部）、月份（null 表示全年） */
    private val _filterYear = MutableStateFlow<Int?>(null)
    private val _filterMonth = MutableStateFlow<Int?>(null)

    val filterYear: StateFlow<Int?> = _filterYear
    val filterMonth: StateFlow<Int?> = _filterMonth

    /** 主题状态 */
    val isDarkTheme = MutableStateFlow(settings.isDarkTheme)

    /** 小数位数 */
    val decimalPlaces = MutableStateFlow(settings.decimalPlaces)

    /** 筛选后的记录列表（时间倒序） */
    val records: StateFlow<List<FuelRecord>> =
        combine(repository.allRecords, _filterYear, _filterMonth) { list, year, month ->
            list.filter { r ->
                val c = Calendar.getInstance().apply { timeInMillis = r.time }
                val y = c.get(Calendar.YEAR)
                val m = c.get(Calendar.MONTH) + 1
                (year == null || y == year) && (month == null || m == month)
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    /** 可筛选的年份列表 */
    val availableYears: StateFlow<List<Int>> =
        repository.allRecords.map { list ->
            list.map {
                Calendar.getInstance().apply { timeInMillis = it.time }
                    .get(Calendar.YEAR)
            }.distinct().sortedDescending()
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    /** 当前筛选条件下的统计 */
    val stats: StateFlow<StatsCalculator.OverallStats> =
        records.map { list -> StatsCalculator.overall(list) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000),
                StatsCalculator.OverallStats(0.0, 0.0, 0.0, null, null, null))

    // ---------------- 筛选 ----------------

    fun setFilter(year: Int?, month: Int?) {
        _filterYear.value = year
        _filterMonth.value = month
    }

    fun clearFilter() {
        _filterYear.value = null
        _filterMonth.value = null
    }

    // ---------------- 增删改 ----------------

    fun addRecord(
        time: Long,
        totalMileage: Double,
        liters: Double,
        cost: Double,
        note: String,
        onMileageInvalid: () -> Unit,
        onDone: () -> Unit
    ) {
        viewModelScope.launch {
            if (repository.isMileageInvalid(time, totalMileage)) {
                onMileageInvalid()
            } else {
                repository.add(time, totalMileage, liters, cost, note)
                onDone()
            }
        }
    }

    fun updateRecord(
        id: Long,
        time: Long,
        totalMileage: Double,
        liters: Double,
        cost: Double,
        note: String,
        onMileageInvalid: () -> Unit,
        onDone: () -> Unit
    ) {
        viewModelScope.launch {
            if (repository.isMileageInvalid(time, totalMileage, excludeId = id)) {
                onMileageInvalid()
            } else {
                repository.update(id, time, totalMileage, liters, cost, note)
                onDone()
            }
        }
    }

    fun deleteRecord(record: FuelRecord) {
        viewModelScope.launch { repository.delete(record) }
    }

    fun deleteRecords(records: List<FuelRecord>) {
        viewModelScope.launch { repository.deleteMany(records) }
    }

    /** 绕过里程校验，强制新增 */
    fun forceAdd(
        time: Long,
        totalMileage: Double,
        liters: Double,
        cost: Double,
        note: String,
        onDone: () -> Unit
    ) {
        viewModelScope.launch {
            repository.add(time, totalMileage, liters, cost, note)
            onDone()
        }
    }

    /** 绕过里程校验，强制更新 */
    fun forceUpdate(
        id: Long,
        time: Long,
        totalMileage: Double,
        liters: Double,
        cost: Double,
        note: String,
        onDone: () -> Unit
    ) {
        viewModelScope.launch {
            repository.update(id, time, totalMileage, liters, cost, note)
            onDone()
        }
    }

    fun clearAll() {
        viewModelScope.launch { repository.clearAll() }
    }

    // ---------------- 导入导出 ----------------

    /** 导出 CSV 到指定 Uri */
    fun exportCsv(uri: Uri, onResult: (Boolean, String?) -> Unit) {
        viewModelScope.launch {
            try {
                val records = repository.getAllForExport()
                val csv = CsvUtil.export(records)
                withContext(Dispatchers.IO) {
                    val resolver = getApplication<Application>().contentResolver
                    resolver.openOutputStream(uri)?.use { out: OutputStream ->
                        out.write(csv.toByteArray(Charsets.UTF_8))
                    } ?: throw IllegalStateException("无法打开输出流")
                }
                onResult(true, null)
            } catch (e: Exception) {
                onResult(false, e.message)
            }
        }
    }

    /** 从 Uri 读取并导入 CSV */
    fun importCsv(uri: Uri, onResult: (Boolean, Int, List<String>) -> Unit) {
        viewModelScope.launch {
            try {
                val text = withContext(Dispatchers.IO) {
                    val resolver = getApplication<Application>().contentResolver
                    resolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                        ?: throw IllegalStateException("无法读取文件")
                }
                val result = CsvUtil.import(text)
                if (result.records.isEmpty() && result.errors.isNotEmpty()) {
                    onResult(false, 0, result.errors)
                    return@launch
                }
                val count = repository.importRecords(result.records)
                onResult(true, count, result.errors)
            } catch (e: Exception) {
                onResult(false, 0, listOf(e.message ?: "导入失败"))
            }
        }
    }

    // ---------------- 设置 ----------------

    fun toggleTheme() {
        isDarkTheme.value = !isDarkTheme.value
        settings.isDarkTheme = isDarkTheme.value
    }

    fun setDecimalPlaces(places: Int) {
        decimalPlaces.value = places
        settings.decimalPlaces = places
    }
}
