package com.example.fuellog.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.fuellog.util.StatsCalculator

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatsScreen(viewModel: MainViewModel, modifier: Modifier = Modifier) {
    val records by viewModel.records.collectAsState()
    val decimalPlaces by viewModel.decimalPlaces.collectAsState()
    val filterYear by viewModel.filterYear.collectAsState()
    val filterMonth by viewModel.filterMonth.collectAsState()
    val availableYears by viewModel.availableYears.collectAsState()

    var showFilterDialog by remember { mutableStateOf(false) }

    val overall = StatsCalculator.overall(records)
    val byYear = StatsCalculator.byYear(records)
    val byMonth = StatsCalculator.byMonth(records).take(12) // 最近 12 个月
    val fuelTrend = StatsCalculator.fuelTrend(records)
    val priceTrend = StatsCalculator.priceTrend(records)

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text("统计汇总") },
                actions = {
                    IconButton(onClick = { showFilterDialog = true }) {
                        Icon(Icons.Filled.FilterList, contentDescription = "筛选")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (filterYear != null) {
                val label = if (filterMonth != null) "${filterYear}年${filterMonth}月" else "${filterYear}年（全年）"
                Text(
                    "当前统计范围：$label",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            // 全部历史汇总
            SectionTitle("全部历史汇总")
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatRow("总加油金额", "¥${FormatUtil.number(overall.totalCost, decimalPlaces)}")
                    StatRow("总加油升数", "${FormatUtil.number(overall.totalLiters, decimalPlaces)} L")
                    StatRow("总行驶里程", "${FormatUtil.number(overall.totalDistance, decimalPlaces)} km")
                    StatRow("平均百公里油耗", "${FormatUtil.number(overall.avgFuelPer100, decimalPlaces)} L/100km")
                    StatRow("平均每公里油费", "¥${FormatUtil.number(overall.avgCostPerKm, decimalPlaces)}/km")
                    StatRow("平均油价", "¥${FormatUtil.number(overall.avgUnitPrice, decimalPlaces)}/L")
                }
            }

            // 油耗趋势
            SectionTitle("油耗趋势（百公里油耗）")
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    LineChart(
                        points = fuelTrend.map { FormatUtil.dateOnly(it.first) to (it.second ?: 0.0) },
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            // 油价趋势
            SectionTitle("油价趋势（元/升）")
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    LineChart(
                        points = priceTrend.map { FormatUtil.dateOnly(it.first) to (it.second ?: 0.0) },
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }

            // 月度花费柱状图
            SectionTitle("月度加油花费")
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    BarChart(
                        data = byMonth.reversed().map {
                            FormatUtil.monthLabel(it.year, it.month) to it.totalCost
                        },
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            // 年度统计
            SectionTitle("按年度统计")
            if (byYear.isEmpty()) {
                Text("暂无数据", color = MaterialTheme.colorScheme.outline)
            } else {
                byYear.forEach { y ->
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("${y.year} 年", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            StatRow("加油花费", "¥${FormatUtil.number(y.totalCost, decimalPlaces)}")
                            StatRow("总升数", "${FormatUtil.number(y.totalLiters, decimalPlaces)} L")
                            StatRow("里程", "${FormatUtil.number(y.totalDistance, decimalPlaces)} km")
                            StatRow("年度平均油耗", "${FormatUtil.number(y.avgFuelPer100, decimalPlaces)} L/100km")
                        }
                    }
                }
            }

            // 月度统计
            SectionTitle("月度加油花费明细")
            if (byMonth.isEmpty()) {
                Text("暂无数据", color = MaterialTheme.colorScheme.outline)
            } else {
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        byMonth.forEach { m ->
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(FormatUtil.monthLabel(m.year, m.month))
                                Text("¥${FormatUtil.number(m.totalCost, decimalPlaces)}", fontWeight = FontWeight.Medium)
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(24.dp))
        }
    }

    if (showFilterDialog) {
        FilterDialog(
            years = availableYears,
            currentYear = filterYear,
            currentMonth = filterMonth,
            onApply = { y, m -> viewModel.setFilter(y, m) },
            onDismiss = { showFilterDialog = false }
        )
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(text, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
}

@Composable
private fun StatRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
    }
}
