package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Engineering
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.ManageAccounts
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.AuditLog
import com.example.model.OfficeProfile
import com.example.model.OfficeRole
import com.example.model.OfficeUser
import com.example.model.ServiceType
import com.example.ui.components.LabeledDropdown
import com.example.ui.components.OfficeCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldOnContainer
import com.example.ui.theme.EmeraldSecondary
import com.example.ui.theme.NavyLightContainer
import com.example.ui.theme.NavyPrimary
import com.example.util.toPersianDigits
import kotlinx.coroutines.launch

@Composable
fun MoreHubScreen(
    role: OfficeRole,
    onOpenRoute: (String) -> Unit,
    onSignOut: () -> Unit
) {
    val modules = buildList {
        add(Triple("engineers", "مهندسین و پرسنل", Icons.Filled.Engineering))
        add(Triple("attendance", "حضور و غیاب", Icons.Filled.AccessTime))
        add(Triple("daily_reports", "گزارش‌های روزانه", Icons.Filled.Description))
        add(Triple("documents", "اسناد و فایل‌ها", Icons.Filled.FolderOpen))
        if (role != OfficeRole.ENGINEER) add(Triple("sms", "پنل پیامک خودکار", Icons.Filled.Sms))
        add(Triple("settings", "تنظیمات و پشتیبان‌گیری", Icons.Filled.ManageAccounts))
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item { SectionHeader("سایر بخش‌های دفتر") }
        items(modules) { (route, title, icon) ->
            OfficeCard(modifier = Modifier.fillMaxWidth(), onClick = { onOpenRoute(route) }) {
                Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Surface(color = NavyLightContainer, shape = RoundedCornerShape(12.dp), modifier = Modifier.size(44.dp)) {
                        Icon(icon, contentDescription = null, tint = NavyPrimary, modifier = Modifier.padding(10.dp))
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                }
            }
        }
        item { Spacer(modifier = Modifier.height(12.dp)) }
        item {
            OutlinedButton(
                onClick = onSignOut,
                modifier = Modifier.fillMaxWidth().height(48.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, tint = CrimsonError, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("خروج از حساب کاربری", color = CrimsonError, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun SettingsScreen(
    profile: OfficeProfile?,
    role: OfficeRole,
    services: List<ServiceType>,
    officeUsers: List<OfficeUser>,
    auditLogs: List<AuditLog>,
    onSwitchRole: (OfficeRole) -> Unit,
    onSaveProfile: (String, String, String, String) -> Unit,
    onAddService: (String, Long) -> Unit,
    onDeleteService: (String) -> Unit,
    onSaveOfficeUser: (OfficeUser) -> Unit,
    onDeleteOfficeUser: (String) -> Unit,
    onExportBackupJson: suspend () -> String,
    onRestoreBackupJson: (String) -> Unit,
    onNotify: (String) -> Unit,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var officeName by remember(profile) { mutableStateOf(profile?.officeName ?: "دفتر مهندسی نقشه‌برداری") }
    var managerName by remember(profile) { mutableStateOf(profile?.managerName ?: "مدیر اصلی") }
    var officePhone by remember(profile) { mutableStateOf(profile?.officePhone.orEmpty()) }
    var officeAddress by remember(profile) { mutableStateOf(profile?.officeAddress.orEmpty()) }
    var newServiceName by remember { mutableStateOf("") }
    var showAddUser by remember { mutableStateOf(false) }

    val backupSaver = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    val json = onExportBackupJson()
                    context.contentResolver.openOutputStream(uri)?.use { it.write(json.toByteArray(Charsets.UTF_8)) }
                    onNotify("فایل پشتیبان با موفقیت ذخیره شد")
                }.onFailure { onNotify("خطا در ذخیره فایل پشتیبان") }
            }
        }
    }

    val backupLoader = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                val text = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }.orEmpty()
                if (text.isNotBlank()) onRestoreBackupJson(text)
            }.onFailure { onNotify("خطا در خواندن فایل پشتیبان") }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            OfficeCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("سطح دسترسی فعال (RBAC)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = NavyPrimary)
                    Text(role.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OfficeRole.entries.forEach { r ->
                            FilterChip(selected = role == r, onClick = { onSwitchRole(r) }, label = { Text(r.label, style = MaterialTheme.typography.labelSmall) })
                        }
                    }
                }
            }
        }

        item {
            OfficeCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("مشخصات دفتر مهندسی", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = NavyPrimary)
                    OutlinedTextField(value = officeName, onValueChange = { officeName = it }, label = { Text("نام دفتر") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = managerName, onValueChange = { managerName = it }, label = { Text("نام مدیر مسئول") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = officePhone, onValueChange = { officePhone = it }, label = { Text("تلفن دفتر") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = officeAddress, onValueChange = { officeAddress = it }, label = { Text("آدرس دفتر") }, modifier = Modifier.fillMaxWidth())
                    Button(
                        onClick = { onSaveProfile(officeName, managerName, officePhone, officeAddress) },
                        colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary),
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("ذخیره مشخصات") }
                }
            }
        }

        item {
            OfficeCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("پشتیبان‌گیری و بازیابی اطلاعات (JSON)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = NavyPrimary)
                    if (!profile?.lastBackupDateJalali.isNullOrBlank()) {
                        Text("آخرین پشتیبان: ${toPersianDigits(profile?.lastBackupDateJalali.orEmpty())}", style = MaterialTheme.typography.labelSmall, color = EmeraldSecondary)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { backupSaver.launch("surveying_office_backup.json") },
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldSecondary),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.Backup, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("پشتیبان‌گیری")
                        }
                        OutlinedButton(
                            onClick = { backupLoader.launch(arrayOf("application/json", "*/*")) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.Restore, contentDescription = null, tint = NavyPrimary, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("بازیابی", color = NavyPrimary)
                        }
                    }
                }
            }
        }

        if (role == OfficeRole.ADMIN) {
            item {
                OfficeCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("مدیریت کاربران دفتر", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = NavyPrimary)
                            TextButton(onClick = { showAddUser = true }) { Text("+ افزودن کاربر") }
                        }
                        if (officeUsers.isEmpty()) {
                            Text("کاربر دیگری ثبت نشده است.", style = MaterialTheme.typography.bodySmall)
                        } else {
                            officeUsers.forEach { u ->
                                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(u.fullName, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                        Text(toPersianDigits(u.phone), style = MaterialTheme.typography.labelSmall)
                                    }
                                    StatusPill(OfficeRole.safeValueOf(u.role).label, EmeraldContainer, EmeraldOnContainer)
                                    IconButton(onClick = { onDeleteOfficeUser(u.id) }) {
                                        Icon(Icons.Filled.Delete, contentDescription = "حذف کاربر", tint = CrimsonError, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item {
                OfficeCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("کاتالوگ خدمات نقشه‌برداری", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = NavyPrimary)
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(value = newServiceName, onValueChange = { newServiceName = it }, label = { Text("نام خدمت جدید") }, singleLine = true, modifier = Modifier.weight(1f))
                            Button(
                                onClick = {
                                    if (newServiceName.isNotBlank()) {
                                        onAddService(newServiceName.trim(), 0L)
                                        newServiceName = ""
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary)
                            ) { Text("افزودن") }
                        }
                        services.forEach { svc ->
                            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(svc.name, style = MaterialTheme.typography.bodySmall)
                                IconButton(onClick = { onDeleteService(svc.id) }) {
                                    Icon(Icons.Filled.Delete, contentDescription = "حذف خدمت", tint = CrimsonError, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            OfficeCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.History, contentDescription = null, tint = NavyPrimary, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("گزارش رویدادها و تغییرات سیستم (Audit Log)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = NavyPrimary)
                    }
                    auditLogs.sortedByDescending { it.createdAt?.seconds ?: 0L }.take(15).forEach { log ->
                        Text(
                            "• [${toPersianDigits(log.dateJalali)}] ${log.actorName}: ${log.summary}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        item {
            OutlinedButton(onClick = onSignOut, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, tint = CrimsonError)
                Spacer(modifier = Modifier.width(8.dp))
                Text("خروج از حساب گوگل", color = CrimsonError, fontWeight = FontWeight.Bold)
            }
        }
        item { Spacer(modifier = Modifier.height(24.dp)) }
    }

    if (showAddUser) {
        var name by remember { mutableStateOf("") }
        var phone by remember { mutableStateOf("") }
        var userRole by remember { mutableStateOf(OfficeRole.ENGINEER) }
        AlertDialog(
            onDismissRequest = { showAddUser = false },
            title = { Text("افزودن کاربر جدید", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("نام و نام خانوادگی *") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("شماره تماس *") }, modifier = Modifier.fillMaxWidth())
                    LabeledDropdown("نقش / سطح دسترسی", userRole.label, OfficeRole.entries.map { it.label }, { i, _ -> userRole = OfficeRole.entries[i] })
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (name.isNotBlank() && phone.length >= 4) {
                        onSaveOfficeUser(OfficeUser(fullName = name.trim(), phone = phone.trim(), role = userRole.name, active = true))
                        showAddUser = false
                    }
                }) { Text("ذخیره") }
            },
            dismissButton = { TextButton(onClick = { showAddUser = false }) { Text("انصراف") } }
        )
    }
}
