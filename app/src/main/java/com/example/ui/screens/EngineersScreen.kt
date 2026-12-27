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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Engineering
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.model.Engineer
import com.example.model.EngineerStatus
import com.example.model.SurveyOrder
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.EmptyStateView
import com.example.ui.components.JalaliDateField
import com.example.ui.components.LabeledDropdown
import com.example.ui.components.OfficeCard
import com.example.ui.components.SearchField
import com.example.ui.components.StatusPill
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CrimsonContainer
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldOnContainer
import com.example.ui.theme.NavyLightContainer
import com.example.ui.theme.NavyPrimary
import com.example.util.JalaliDate
import com.example.util.formatToman
import com.example.util.toEnglishDigits
import com.example.util.toPersianDigits

@Composable
fun EngineersScreen(
    engineers: List<Engineer>,
    orders: List<SurveyOrder>,
    onSaveEngineer: (Engineer) -> Unit,
    onDeleteEngineer: (Engineer) -> Unit
) {
    var search by remember { mutableStateOf("") }
    var showCreate by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Engineer?>(null) }
    var deleteTarget by remember { mutableStateOf<Engineer?>(null) }

    val filtered = remember(engineers, search) {
        val q = search.trim().lowercase()
        engineers.filter {
            q.isEmpty() || it.fullName.lowercase().contains(q) ||
                it.phone.contains(toEnglishDigits(q)) ||
                it.specialty.lowercase().contains(q) ||
                it.roleTitle.lowercase().contains(q)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                SearchField(search, { search = it }, "جستجوی مهندس: نام، تخصص، سمت، شماره تماس...")
            }

            if (filtered.isEmpty()) {
                EmptyStateView(
                    icon = Icons.Filled.Engineering,
                    title = "مهندسی ثبت نشده است",
                    description = "برای افزودن مهندسین و پرسنل دفتر، دکمه پایین را لمس کنید."
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 92.dp, top = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filtered, key = { it.id }) { eng ->
                        val st = EngineerStatus.safeValueOf(eng.status)
                        val (bg, fg) = when (st) {
                            EngineerStatus.ACTIVE -> EmeraldContainer to EmeraldOnContainer
                            EngineerStatus.ON_LEAVE -> AmberContainer to AmberWarning
                            EngineerStatus.INACTIVE -> CrimsonContainer to CrimsonError
                        }
                        val assignedCount = orders.count { it.engineerId == eng.id || it.engineerName == eng.fullName }
                        OfficeCard(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Surface(color = NavyLightContainer, shape = CircleShape, modifier = Modifier.size(44.dp)) {
                                        Icon(Icons.Filled.Engineering, contentDescription = null, tint = NavyPrimary, modifier = Modifier.padding(10.dp))
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(eng.fullName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Text("${eng.roleTitle.ifBlank { "مهندس نقشه‌بردار" }}  •  ${eng.specialty}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    StatusPill(st.label, bg, fg)
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text("تماس: ${toPersianDigits(eng.phone)}  |  پرونده‌ها: ${toPersianDigits(assignedCount.toString())}", style = MaterialTheme.typography.labelMedium)
                                        if (eng.salary > 0) {
                                            Text("حقوق / دستمزد: ${formatToman(eng.salary)}", style = MaterialTheme.typography.labelSmall, color = NavyPrimary)
                                        }
                                    }
                                    Row {
                                        IconButton(onClick = { editing = eng }) {
                                            Icon(Icons.Filled.Edit, contentDescription = "ویرایش مهندس", tint = NavyPrimary)
                                        }
                                        IconButton(onClick = { deleteTarget = eng }) {
                                            Icon(Icons.Filled.Delete, contentDescription = "حذف مهندس", tint = CrimsonError)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = { showCreate = true },
            containerColor = NavyPrimary,
            contentColor = Color.White,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(18.dp)
                .testTag("add_engineer_fab")
        ) {
            Row(modifier = Modifier.padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Add, contentDescription = "مهندس جدید")
                Spacer(modifier = Modifier.width(6.dp))
                Text("مهندس جدید", fontWeight = FontWeight.Bold)
            }
        }
    }

    if (showCreate || editing != null) {
        EngineerFormDialog(
            initial = editing,
            onDismiss = { showCreate = false; editing = null },
            onSave = { onSaveEngineer(it); showCreate = false; editing = null }
        )
    }

    if (deleteTarget != null) {
        ConfirmDeleteDialog(
            title = "حذف مهندس",
            message = "آیا از حذف ${deleteTarget!!.fullName} مطمئن هستید؟",
            onConfirm = { onDeleteEngineer(deleteTarget!!); deleteTarget = null },
            onDismiss = { deleteTarget = null }
        )
    }
}

@Composable
private fun EngineerFormDialog(
    initial: Engineer?,
    onDismiss: () -> Unit,
    onSave: (Engineer) -> Unit
) {
    var fullName by remember { mutableStateOf(initial?.fullName.orEmpty()) }
    var phone by remember { mutableStateOf(initial?.phone.orEmpty()) }
    var nationalId by remember { mutableStateOf(initial?.nationalId.orEmpty()) }
    var specialty by remember { mutableStateOf(initial?.specialty.orEmpty()) }
    var roleTitle by remember { mutableStateOf(initial?.roleTitle.orEmpty()) }
    var hireDate by remember { mutableStateOf(initial?.hireDateJalali?.ifBlank { JalaliDate.nowJalaliString() } ?: JalaliDate.nowJalaliString()) }
    var status by remember { mutableStateOf(EngineerStatus.safeValueOf(initial?.status)) }
    var salaryText by remember { mutableStateOf(initial?.salary?.takeIf { it > 0 }?.toString().orEmpty()) }
    var notes by remember { mutableStateOf(initial?.notes.orEmpty()) }
    var err by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "ثبت مهندس جدید" else "ویرایش پرونده مهندس", fontWeight = FontWeight.Bold) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = fullName, onValueChange = { fullName = it }, label = { Text("نام و نام خانوادگی *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("شماره تماس *") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = nationalId, onValueChange = { nationalId = it }, label = { Text("کد ملی (اختیاری)") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = specialty, onValueChange = { specialty = it }, label = { Text("تخصص و حوزه فعالیت") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = roleTitle, onValueChange = { roleTitle = it }, label = { Text("سمت در دفتر") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                JalaliDateField("تاریخ شروع همکاری", hireDate) { hireDate = it }
                LabeledDropdown("وضعیت فعالیت", status.label, EngineerStatus.entries.map { it.label }, { i, _ -> status = EngineerStatus.entries[i] })
                OutlinedTextField(value = salaryText, onValueChange = { salaryText = it }, label = { Text("حقوق / دستمزد (تومان)") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("توضیحات و سوابق کاری") }, modifier = Modifier.fillMaxWidth())
                if (err != null) Text(err!!, color = CrimsonError, style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (fullName.isBlank() || phone.trim().length < 4) {
                        err = "نام و شماره تماس معتبر الزامی است."
                        return@Button
                    }
                    onSave(
                        (initial ?: Engineer()).copy(
                            fullName = fullName.trim(),
                            phone = toEnglishDigits(phone).trim(),
                            nationalId = toEnglishDigits(nationalId).trim(),
                            specialty = specialty.trim(),
                            roleTitle = roleTitle.trim(),
                            hireDateJalali = toEnglishDigits(hireDate).trim(),
                            status = status.name,
                            salary = toEnglishDigits(salaryText).filter { it.isDigit() }.toLongOrNull() ?: 0L,
                            notes = notes.trim()
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary)
            ) { Text("ذخیره") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف") } }
    )
}
