package com.example.fuellog.ui

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.fuellog.data.FuelRecord
import java.util.Calendar

/**
 * 新增 / 编辑记录对话框
 */
@Composable
fun RecordEditDialog(
    viewModel: MainViewModel,
    record: FuelRecord?,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val isEdit = record != null

    var time by remember { mutableLongStateOf(record?.time ?: System.currentTimeMillis()) }
    var totalMileage by remember { mutableStateOf(record?.totalMileage?.let { formatNum(it) } ?: "") }
    var liters by remember { mutableStateOf(record?.liters?.let { formatNum(it) } ?: "") }
    var cost by remember { mutableStateOf(record?.cost?.let { formatNum(it) } ?: "") }
    var note by remember { mutableStateOf(record?.note ?: "") }

    var fieldError by remember { mutableStateOf<String?>(null) }
    var showMileageWarning by remember { mutableStateOf(false) }

    fun showDatePicker() {
        val c = Calendar.getInstance().apply { timeInMillis = time }
        DatePickerDialog(
            context,
            { _, year, month, day ->
                val nc = Calendar.getInstance().apply {
                    timeInMillis = time
                    set(Calendar.YEAR, year)
                    set(Calendar.MONTH, month)
                    set(Calendar.DAY_OF_MONTH, day)
                }
                time = nc.timeInMillis
            },
            c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    fun showTimePicker() {
        val c = Calendar.getInstance().apply { timeInMillis = time }
        TimePickerDialog(
            context,
            { _, hour, minute ->
                val nc = Calendar.getInstance().apply {
                    timeInMillis = time
                    set(Calendar.HOUR_OF_DAY, hour)
                    set(Calendar.MINUTE, minute)
                }
                time = nc.timeInMillis
            },
            c.get(Calendar.HOUR_OF_DAY), c.get(Calendar.MINUTE), true
        ).show()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isEdit) "编辑记录" else "新增记录") },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // 时间选择
                Text("加油时间", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { showDatePicker() }, modifier = Modifier.weight(1f)) {
                        Text(FormatUtil.dateOnly(time))
                    }
                    OutlinedButton(onClick = { showTimePicker() }, modifier = Modifier.weight(1f)) {
                        Text(remember(time) { formatTimeOnly(time) })
                    }
                }

                OutlinedTextField(
                    value = totalMileage,
                    onValueChange = { totalMileage = it },
                    label = { Text("总里程 (km)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = liters,
                    onValueChange = { liters = it },
                    label = { Text("加油升数 (L)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = cost,
                    onValueChange = { cost = it },
                    label = { Text("加油总金额 (元)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("备注（加油站、油品、路况等）") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2
                )

                fieldError?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                val mileage = totalMileage.toDoubleOrNull()
                val l = liters.toDoubleOrNull()
                val c = cost.toDoubleOrNull()

                if (mileage == null || mileage < 0) {
                    fieldError = "请输入有效的总里程"
                    return@Button
                }
                if (l == null || l <= 0) {
                    fieldError = "请输入有效的加油升数（大于 0）"
                    return@Button
                }
                if (c == null || c < 0) {
                    fieldError = "请输入有效的加油金额"
                    return@Button
                }

                val onMileageInvalid = {
                    showMileageWarning = true
                }
                val onDone = { onDismiss() }

                if (isEdit) {
                    viewModel.updateRecord(record!!.id, time, mileage, l, c, note, onMileageInvalid, onDone)
                } else {
                    viewModel.addRecord(time, mileage, l, c, note, onMileageInvalid, onDone)
                }
            }) { Text("保存") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消") }
        }
    )

    // 里程倒挂警告
    if (showMileageWarning) {
        AlertDialog(
            onDismissRequest = { showMileageWarning = false },
            title = { Text("总里程异常") },
            text = { Text("当前记录的总里程小于上一条记录的总里程，可能存在输入错误。是否仍要继续保存？") },
            confirmButton = {
                TextButton(onClick = {
                    showMileageWarning = false
                    // 强制保存
                    val mileage = totalMileage.toDouble()
                    val l = liters.toDouble()
                    val c = cost.toDouble()
                    if (isEdit) {
                        viewModel.forceUpdate(record!!.id, time, mileage, l, c, note) { onDismiss() }
                    } else {
                        viewModel.forceAdd(time, mileage, l, c, note) { onDismiss() }
                    }
                }) { Text("继续保存") }
            },
            dismissButton = {
                TextButton(onClick = { showMileageWarning = false }) { Text("取消") }
            }
        )
    }
}

private fun formatNum(v: Double): String {
    return if (v == v.toLong().toDouble()) v.toLong().toString() else v.toString()
}

private fun formatTimeOnly(millis: Long): String {
    val c = Calendar.getInstance().apply { timeInMillis = millis }
    return String.format("%02d:%02d", c.get(Calendar.HOUR_OF_DAY), c.get(Calendar.MINUTE))
}
