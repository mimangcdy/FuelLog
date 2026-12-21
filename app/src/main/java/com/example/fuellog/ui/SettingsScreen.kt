package com.example.fuellog.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.font.FontWeight
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(viewModel: MainViewModel, modifier: Modifier = Modifier) {
    val isDark by viewModel.isDarkTheme.collectAsState()
    val decimalPlaces by viewModel.decimalPlaces.collectAsState()

    var showResetConfirm by remember { mutableStateOf(false) }
    var showResetSecondConfirm by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }

    // 导出：创建文件
    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            viewModel.exportCsv(uri) { success, err ->
                message = if (success) "导出成功" else "导出失败：$err"
            }
        }
    }

    // 导入：打开文件
    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.importCsv(uri) { success, count, errors ->
                message = if (success) {
                    val errText = if (errors.isNotEmpty()) "\n（${errors.size} 行有异常，已跳过）" else ""
                    "成功导入 $count 条记录$errText"
                } else {
                    "导入失败：${errors.firstOrNull() ?: "未知错误"}"
                }
            }
        }
    }

    Scaffold(
        modifier = modifier,
        topBar = { TopAppBar(title = { Text("设置") }) }
    ) { padding ->
        Column(
            Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 主题
            Card(Modifier.fillMaxWidth()) {
                Row(
                    Modifier.fillMaxWidth().padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("深色主题", style = MaterialTheme.typography.bodyLarge)
                        Text(
                            if (isDark) "当前：深色" else "当前：浅色",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.outline
                        )
                    }
                    Switch(checked = isDark, onCheckedChange = { viewModel.toggleTheme() })
                }
            }

            // 小数位数
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Text("小数位数", style = MaterialTheme.typography.bodyLarge)
                    Spacer(Modifier.height(8.dp))
                    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                        listOf(0, 1, 2, 3).forEachIndexed { index, p ->
                            SegmentedButton(
                                selected = decimalPlaces == p,
                                onClick = { viewModel.setDecimalPlaces(p) },
                                shape = SegmentedButtonDefaults.itemShape(index = index, count = 4)
                            ) {
                                Text("$p 位")
                            }
                        }
                    }
                }
            }

            // 数据导入导出
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("数据导入导出", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                    Text(
                        "导出为 CSV 文件，或从 CSV 文件导入。数据仅保存在本机。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.outline
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                val name = "加油记录_${SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())}.csv"
                                exportLauncher.launch(name)
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text("导出 CSV") }
                        OutlinedButton(
                            onClick = { importLauncher.launch(arrayOf("*/*")) },
                            modifier = Modifier.weight(1f)
                        ) { Text("导入 CSV") }
                    }
                }
            }

            // 重置
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Text("重置全部数据", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.error)
                    Spacer(Modifier.height(8.dp))
                    Button(
                        onClick = { showResetConfirm = true },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("重置全部数据", color = MaterialTheme.colorScheme.onError) }
                }
            }

            Text(
                "加油记账 v1.0.0 · 纯本地存储，无网络权限",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.outline,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
        }
    }

    // 消息提示
    message?.let {
        AlertDialog(
            onDismissRequest = { message = null },
            title = { Text("提示") },
            text = { Text(it) },
            confirmButton = {
                TextButton(onClick = { message = null }) { Text("确定") }
            }
        )
    }

    // 重置第一次确认
    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text("重置全部数据") },
            text = { Text("确定要删除所有加油记录吗？此操作不可恢复。") },
            confirmButton = {
                TextButton(onClick = {
                    showResetConfirm = false
                    showResetSecondConfirm = true
                }) { Text("继续") }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) { Text("取消") }
            }
        )
    }

    // 重置二次确认
    if (showResetSecondConfirm) {
        AlertDialog(
            onDismissRequest = { showResetSecondConfirm = false },
            title = { Text("再次确认") },
            text = { Text("这是最后一次确认：所有数据将被永久删除，无法找回。确认继续吗？") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.clearAll()
                    showResetSecondConfirm = false
                    message = "数据已全部清除"
                }) { Text("确认删除", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { showResetSecondConfirm = false }) { Text("取消") }
            }
        )
    }
}
