package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.model.DailyReport
import com.example.model.Engineer
import com.example.model.SurveyOrder
import com.example.ui.components.EmptyStateView
import com.example.ui.components.JalaliDateField
import com.example.ui.components.LabeledDropdown
import com.example.ui.components.OfficeCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldOnContainer
import com.example.ui.theme.EmeraldSecondary
import com.example.ui.theme.NavyLightContainer
import com.example.ui.theme.NavyPrimary
import com.example.util.JalaliDate
import com.example.util.toEnglishDigits
import com.example.util.toPersianDigits

@Composable
fun DailyReportsScreen(
    reports: List<DailyReport>,
    engineers: List<Engineer>,
    orders: List<SurveyOrder>,
    onSaveReport: (DailyReport) -> Unit,
    onDeleteReport: (String) -> Unit
) {
    var showAdd by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize()) {
        if (reports.isEmpty()) {
            EmptyStateView(
                icon = Icons.Filled.Description,
                title = "گزارش روزانه‌ای ثبت نشده است",
                description = "مهندسین می‌توانند فعالیت‌ها، درصد پیشرفت، موانع و اقدامات روز بعد را ثبت کنند."
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 92.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(reports.sortedByDescending { it.reportEpochDay * 10000 + (it.createdAt?.seconds ?: 0L) % 10000 }, key = { it.id }) { rep ->
                    OfficeCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(rep.engineerName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text(
                                        "${toPersianDigits(rep.reportDateJalali)}  •  پرونده: ${rep.fileNumber.ifBlank { "عمومی" }}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                StatusPill("${toPersianDigits(rep.hoursSpent.toString())} ساعت", NavyLightContainer, NavyPrimary)
                                IconButton(onClick = { onDeleteReport(rep.id) }) {
                                    Icon(Icons.Filled.Delete, contentDescription = "حذف گزارش", tint = CrimsonError)
                                }
                            }
                            Text(rep.activity, style = MaterialTheme.typography.bodyMedium)
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                LinearProgressIndicator(
                                    progress = { (rep.progressPercent / 100f).coerceIn(0f, 1f) },
                                    color = EmeraldSecondary,
                                    trackColor = EmeraldContainer,
                                    modifier = Modifier.weight(1f).height(8.dp)
                                )
                                Text("${toPersianDigits(rep.progressPercent.toString())}٪", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = EmeraldOnContainer)
                            }
                            if (rep.obstacles.isNotBlank()) {
                                Text("موانع: ${rep.obstacles}", style = MaterialTheme.typography.bodySmall, color = CrimsonError)
                            }
                            if (rep.nextDayActions.isNotBlank()) {
                                Text("اقدامات روز بعد: ${rep.nextDayActions}", style = MaterialTheme.typography.bodySmall, color = NavyPrimary)
                            }
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = { showAdd = true },
            containerColor = NavyPrimary,
            contentColor = Color.White,
            modifier = Modifier.align(Alignment.BottomStart).padding(18.dp)
        ) {
            Row(modifier = Modifier.padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Add, contentDescription = "گزارش جدید")
                Spacer(modifier = Modifier.width(6.dp))
                Text("ثبت گزارش", fontWeight = FontWeight.Bold)
            }
        }
    }

    if (showAdd) {
        var engId by remember { mutableStateOf(engineers.firstOrNull()?.id.orEmpty()) }
        var engName by remember { mutableStateOf(engineers.firstOrNull()?.fullName.orEmpty()) }
        var ordId by remember { mutableStateOf("") }
        var fileNum by remember { mutableStateOf("") }
        var dateJalali by remember { mutableStateOf(JalaliDate.nowJalaliString()) }
        var activity by remember { mutableStateOf("") }
        var progress by remember { mutableFloatStateOf(50f) }
        var obstacles by remember { mutableStateOf("") }
        var hoursText by remember { mutableStateOf("4") }
        var nextActions by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text("ثبت گزارش روزانه مهندس", fontWeight = FontWeight.Bold) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (engineers.isNotEmpty()) {
                        LabeledDropdown("نام مهندس", engName.ifBlank { "انتخاب" }, engineers.map { it.fullName }, { i, t -> engId = engineers[i].id; engName = t })
                    } else {
                        OutlinedTextField(value = engName, onValueChange = { engName = it }, label = { Text("نام مهندس *") }, modifier = Modifier.fillMaxWidth())
                    }
                    if (orders.isNotEmpty()) {
                        val ordOptions = listOf("بدون پرونده خاص") + orders.map { "${it.fileNumber} - ${it.clientName}" }
                        LabeledDropdown(
                            label = "پرونده / سفارش مربوطه",
                            selectedText = fileNum.ifBlank { "بدون پرونده خاص" },
                            options = ordOptions,
                            onSelected = { idx, _ ->
                                if (idx == 0) { ordId = ""; fileNum = "" }
                                else { ordId = orders[idx - 1].id; fileNum = orders[idx - 1].fileNumber }
                            }
                        )
                    }
                    JalaliDateField("تاریخ گزارش", dateJalali) { dateJalali = it }
                    OutlinedTextField(value = activity, onValueChange = { activity = it }, label = { Text("فعالیت انجام‌شده *") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                    Column {
                        Text("میزان پیشرفت: ${toPersianDigits(progress.toInt().toString())}٪", style = MaterialTheme.typography.bodySmall)
                        Slider(value = progress, onValueChange = { progress = it }, valueRange = 0f..100f)
                    }
                    OutlinedTextField(value = hoursText, onValueChange = { hoursText = it }, label = { Text("ساعات صرف‌شده") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = obstacles, onValueChange = { obstacles = it }, label = { Text("مشکلات و موانع") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = nextActions, onValueChange = { nextActions = it }, label = { Text("اقدامات موردنیاز روز بعد") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (engName.isNotBlank() && activity.isNotBlank()) {
                            onSaveReport(
                                DailyReport(
                                    reportDateJalali = toEnglishDigits(dateJalali),
                                    engineerId = engId,
                                    engineerName = engName.trim(),
                                    orderId = ordId,
                                    fileNumber = fileNum,
                                    activity = activity.trim(),
                                    progressPercent = progress.toLong(),
                                    obstacles = obstacles.trim(),
                                    hoursSpent = toEnglishDigits(hoursText).toDoubleOrNull() ?: 0.0,
                                    nextDayActions = nextActions.trim()
                                )
                            )
                            showAdd = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary)
                ) { Text("ثبت گزارش") }
            },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text("انصراف") } }
        )
    }
}
