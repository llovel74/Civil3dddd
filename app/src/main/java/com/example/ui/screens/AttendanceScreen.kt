package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.AttendanceRecord
import com.example.model.AttendanceStatus
import com.example.model.Engineer
import com.example.ui.components.EmptyStateView
import com.example.ui.components.JalaliDateField
import com.example.ui.components.KpiCard
import com.example.ui.components.LabeledDropdown
import com.example.ui.components.OfficeCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CrimsonContainer
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldOnContainer
import com.example.ui.theme.EmeraldSecondary
import com.example.ui.theme.InfoBlue
import com.example.ui.theme.InfoBlueContainer
import com.example.ui.theme.NavyLightContainer
import com.example.ui.theme.NavyPrimary
import com.example.util.JalaliDate
import com.example.util.toEnglishDigits
import com.example.util.toPersianDigits

@Composable
fun AttendanceScreen(
    records: List<AttendanceRecord>,
    engineers: List<Engineer>,
    onSaveAttendance: (AttendanceRecord) -> Unit,
    onDeleteAttendance: (String) -> Unit
) {
    var period by remember { mutableStateOf("TODAY") }
    var showAdd by remember { mutableStateOf(false) }

    val today = JalaliDate.todayEpochDay()
    val (weekStart, weekEnd) = JalaliDate.currentWeekRange()
    val (monthStart, monthEnd) = JalaliDate.currentMonthRange()

    val filtered = remember(records, period, today) {
        records.filter {
            when (period) {
                "TODAY" -> it.epochDay == today
                "WEEK" -> it.epochDay in weekStart..weekEnd
                "MONTH" -> it.epochDay in monthStart..monthEnd
                else -> true
            }
        }.sortedByDescending { it.epochDay * 10000 + (it.createdAt?.seconds ?: 0L) % 10000 }
    }

    val presentCount = filtered.count { it.status == AttendanceStatus.PRESENT.name || it.status == AttendanceStatus.LATE.name }
    val absentCount = filtered.count { it.status == AttendanceStatus.ABSENT.name }
    val totalMinutes = filtered.sumOf { it.workedMinutes }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf("TODAY" to "امروز", "WEEK" to "هفتگی", "MONTH" to "ماهانه", "ALL" to "همه").forEach { (k, label) ->
                    FilterChip(selected = period == k, onClick = { period = k }, label = { Text(label) })
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                KpiCard("حاضر / تأخیر", toPersianDigits(presentCount.toString()), Icons.Filled.AccessTime, EmeraldSecondary, EmeraldContainer, modifier = Modifier.weight(1f))
                KpiCard("مجموع ساعات", "${toPersianDigits((totalMinutes / 60).toString())} س", Icons.Filled.AccessTime, NavyPrimary, NavyLightContainer, subtitle = "${toPersianDigits(absentCount.toString())} غیبت", modifier = Modifier.weight(1f))
            }

            if (filtered.isEmpty()) {
                EmptyStateView(
                    icon = Icons.Filled.AccessTime,
                    title = "رکورد حضور و غیاب ثبت نشده",
                    description = "ورود و خروج، مأموریت و مرخصی مهندسین را از دکمه پایین ثبت کنید."
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 92.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(filtered, key = { it.id }) { rec ->
                        val st = AttendanceStatus.safeValueOf(rec.status)
                        val (bg, fg) = when (st) {
                            AttendanceStatus.PRESENT -> EmeraldContainer to EmeraldOnContainer
                            AttendanceStatus.LATE -> AmberContainer to AmberWarning
                            AttendanceStatus.MISSION -> InfoBlueContainer to InfoBlue
                            AttendanceStatus.LEAVE -> NavyLightContainer to NavyPrimary
                            AttendanceStatus.ABSENT -> CrimsonContainer to CrimsonError
                        }
                        OfficeCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(rec.engineerName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text(
                                        "${toPersianDigits(rec.dateJalali)}  •  ورود: ${toPersianDigits(rec.checkInTime.ifBlank { "-" })}  خروج: ${toPersianDigits(rec.checkOutTime.ifBlank { "-" })}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (rec.workedMinutes > 0) {
                                        Text(JalaliDate.formatDurationMinutes(rec.workedMinutes), style = MaterialTheme.typography.labelSmall, color = EmeraldSecondary)
                                    }
                                    if (rec.notes.isNotBlank()) {
                                        Text(rec.notes, style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                                StatusPill(st.label, bg, fg)
                                IconButton(onClick = { onDeleteAttendance(rec.id) }) {
                                    Icon(Icons.Filled.Delete, contentDescription = "حذف", tint = CrimsonError)
                                }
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
                Icon(Icons.Filled.Add, contentDescription = "ثبت حضور")
                Spacer(modifier = Modifier.width(6.dp))
                Text("ثبت حضور", fontWeight = FontWeight.Bold)
            }
        }
    }

    if (showAdd) {
        var engId by remember { mutableStateOf(engineers.firstOrNull()?.id.orEmpty()) }
        var engName by remember { mutableStateOf(engineers.firstOrNull()?.fullName.orEmpty()) }
        var dateJalali by remember { mutableStateOf(JalaliDate.nowJalaliString()) }
        var checkIn by remember { mutableStateOf("08:30") }
        var checkOut by remember { mutableStateOf("16:30") }
        var status by remember { mutableStateOf(AttendanceStatus.PRESENT) }
        var notes by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text("ثبت حضور و غیاب روزانه", fontWeight = FontWeight.Bold) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (engineers.isNotEmpty()) {
                        LabeledDropdown(
                            label = "مهندس / پرسنل",
                            selectedText = engName.ifBlank { "انتخاب مهندس" },
                            options = engineers.map { it.fullName },
                            onSelected = { idx, t -> engId = engineers[idx].id; engName = t }
                        )
                    } else {
                        OutlinedTextField(value = engName, onValueChange = { engName = it }, label = { Text("نام مهندس *") }, modifier = Modifier.fillMaxWidth())
                    }
                    JalaliDateField("تاریخ (شمسی)", dateJalali) { dateJalali = it }
                    LabeledDropdown("وضعیت", status.label, AttendanceStatus.entries.map { it.label }, { i, _ -> status = AttendanceStatus.entries[i] })
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = checkIn, onValueChange = { checkIn = it }, label = { Text("ساعت ورود") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = checkOut, onValueChange = { checkOut = it }, label = { Text("ساعت خروج") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("توضیحات") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (engName.isNotBlank()) {
                            val cleanDate = toEnglishDigits(dateJalali)
                            onSaveAttendance(
                                AttendanceRecord(
                                    engineerId = engId.ifBlank { "manual" },
                                    engineerName = engName.trim(),
                                    dateJalali = cleanDate,
                                    epochDay = JalaliDate.parseJalaliToEpochDay(cleanDate) ?: JalaliDate.todayEpochDay(),
                                    checkInTime = toEnglishDigits(checkIn),
                                    checkOutTime = toEnglishDigits(checkOut),
                                    status = status.name,
                                    notes = notes.trim()
                                )
                            )
                            showAdd = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary)
                ) { Text("ثبت") }
            },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text("انصراف") } }
        )
    }
}
