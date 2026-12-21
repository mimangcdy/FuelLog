package com.example.fuellog.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.example.fuellog.data.FuelRecord

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecordListScreen(viewModel: MainViewModel, modifier: Modifier = Modifier) {
    val records by viewModel.records.collectAsState()
    val decimalPlaces by viewModel.decimalPlaces.collectAsState()
    val filterYear by viewModel.filterYear.collectAsState()
    val filterMonth by viewModel.filterMonth.collectAsState()
    val availableYears by viewModel.availableYears.collectAsState()

    var showEditDialog by remember { mutableStateOf(false) }
    var editingRecord by remember { mutableStateOf<FuelRecord?>(null) }
    var showFilterDialog by remember { mutableStateOf(false) }
    var batchMode by remember { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf(setOf<Long>()) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text("加油记录") },
                actions = {
                    // 筛选按钮
                    IconButton(onClick = { showFilterDialog = true }) {
                        Icon(Icons.Filled.FilterList, contentDescription = "筛选")
                    }
                    if (batchMode) {
                        IconButton(onClick = {
                            selectedIds = setOf()
                            batchMode = false
                        }) {
                            Icon(Icons.Filled.Close, contentDescription = "退出批量")
                        }
                        IconButton(onClick = { showDeleteConfirm = true }, enabled = selectedIds.isNotEmpty()) {
                            Icon(Icons.Filled.Delete, contentDescription = "删除选中")
                        }
                    }
                }
            )},
            floatingActionButton = {
                FloatingActionButton(onClick = {
                    editingRecord = null
                    showEditDialog = true
                }) {
                    Icon(Icons.Filled.Add, contentDescription = "新增")
                }
            }
        )
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            // 筛选提示条
            if (filterYear != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.primaryContainer)
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val label = if (filterMonth != null) {
                        "${filterYear}年${filterMonth}月"
                    } else {
                        "${filterYear}年（全年）"
                    }
                    Text(
                        "已筛选：$label",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = { viewModel.clearFilter() }) {
                        Text("清除")
                    }
                }
            }

            if (records.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("暂无记录，点击右下角 + 新增", color = MaterialTheme.colorScheme.outline)
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(records, key = { it.id }) { record ->
                        RecordCard(
                            record = record,
                            decimalPlaces = decimalPlaces,
                            batchMode = batchMode,
                            selected = record.id in selectedIds,
                            onSelect = {
                                selectedIds = if (record.id in selectedIds) {
                                    selectedIds - record.id
                                } else {
                                    selectedIds + record.id
                                }
                            },
                            onClick = {
                                if (batchMode) {
                                    selectedIds = if (record.id in selectedIds) {
                                        selectedIds - record.id
                                    } else {
                                        selectedIds + record.id
                                    }
                                }
                            },
                            onLongClick = {
                                if (!batchMode) {
                                    batchMode = true
                                    selectedIds = setOf(record.id)
                                }
                            },
                            onEdit = {
                                editingRecord = record
                                showEditDialog = true
                            }
                        )
                    }
                }
            }
        }
    }

    if (showEditDialog) {
        RecordEditDialog(
            viewModel = viewModel,
            record = editingRecord,
            onDismiss = { showEditDialog = false }
        )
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

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("确认删除") },
            text = { Text("确定删除选中的 ${selectedIds.size} 条记录吗？此操作不可撤销。") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deleteRecords(records.filter { it.id in selectedIds })
                    selectedIds = setOf()
                    batchMode = false
                    showDeleteConfirm = false
                }) { Text("删除", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("取消") }
            }
        )
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun RecordCard(
    record: FuelRecord,
    decimalPlaces: Int,
    batchMode: Boolean,
    selected: Boolean,
    onSelect: () -> Unit,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onEdit: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(onClick = onClick, onLongClick = onLongClick),
        colors = CardDefaults.cardColors(
            containerColor = if (selected) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.surface
            }
        ),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(Modifier.fillMaxWidth().padding(16.dp)) {
            if (batchMode) {
                Icon(
                    if (selected) Icons.Filled.Check else Icons.Filled.Check,
                    contentDescription = "选择",
                    tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                    modifier = Modifier.padding(end = 12.dp)
                )
            }
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        FormatUtil.time(record.time),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Medium
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "总里程 ${FormatUtil.number(record.totalMileage, decimalPlaces)} km",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.outline
                    )
                }
                Spacer(Modifier.padding(4.dp))
                Row {
                    Text("升数 ", style = MaterialTheme.typography.bodyMedium)
                    Text("${FormatUtil.number(record.liters, decimalPlaces)} L",
                        style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                    Spacer(Modifier.width(16.dp))
                    Text("金额 ", style = MaterialTheme.typography.bodyMedium)
                    Text("¥${FormatUtil.number(record.cost, decimalPlaces)}",
                        style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                }
                Spacer(Modifier.padding(2.dp))
                Row {
                    Text("百公里油耗 ", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)
                    Text(FormatUtil.number(record.fuelPer100, decimalPlaces),
                        style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                    Spacer(Modifier.width(16.dp))
                    Text("油价 ", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)
                    Text("¥${FormatUtil.number(record.unitPrice, decimalPlaces)}",
                        style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                }
                if (record.note.isNotBlank()) {
                    Spacer(Modifier.padding(2.dp))
                    Text(record.note, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)
                }
            }
            if (!batchMode) {
                IconButton(onClick = onEdit) {
                    Icon(Icons.Filled.Edit, contentDescription = "编辑", tint = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }
}
