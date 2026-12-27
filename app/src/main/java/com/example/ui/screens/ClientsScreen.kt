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
import androidx.compose.material.icons.filled.AddTask
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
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
import com.example.model.Client
import com.example.model.DEFAULT_SURVEY_SERVICES
import com.example.model.ServiceType
import com.example.model.SurveyOrder
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.EmptyStateView
import com.example.ui.components.JalaliDateField
import com.example.ui.components.LabeledDropdown
import com.example.ui.components.OfficeCard
import com.example.ui.components.SearchField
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
fun ClientsScreen(
    clients: List<Client>,
    orders: List<SurveyOrder>,
    services: List<ServiceType>,
    onSaveClient: (Client) -> Unit,
    onDeleteClient: (Client) -> Unit,
    onCreateOrderForClient: (Client) -> Unit
) {
    var search by remember { mutableStateOf("") }
    var editingClient by remember { mutableStateOf<Client?>(null) }
    var showCreate by remember { mutableStateOf(false) }
    var deleteTarget by remember { mutableStateOf<Client?>(null) }
    var detailClient by remember { mutableStateOf<Client?>(null) }

    val serviceNames = remember(services) { if (services.isEmpty()) DEFAULT_SURVEY_SERVICES else services.map { it.name } }

    val filtered = remember(clients, search) {
        val q = search.trim().lowercase()
        clients.filter {
            q.isEmpty() || it.fullName.lowercase().contains(q) ||
                it.phone.contains(toEnglishDigits(q)) ||
                it.address.lowercase().contains(q)
        }.sortedByDescending { it.createdAt?.seconds ?: 0L }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                SearchField(search, { search = it }, "جستجوی مشتری: نام، شماره تماس، آدرس ملک...")
            }

            if (filtered.isEmpty()) {
                EmptyStateView(
                    icon = Icons.Filled.People,
                    title = "پرونده مشتری ثبت نشده است",
                    description = "با لمس دکمه پایین می‌توانید پرونده ارباب‌رجوع و موقعیت ملک را ثبت کنید."
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 92.dp, top = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filtered, key = { it.id }) { client ->
                        val clientOrdersCount = orders.count {
                            it.clientId == client.id || it.clientPhone == client.phone
                        }
                        OfficeCard(modifier = Modifier.fillMaxWidth(), onClick = { detailClient = client }) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    color = NavyLightContainer,
                                    shape = CircleShape,
                                    modifier = Modifier.size(44.dp)
                                ) {
                                    Icon(Icons.Filled.Person, contentDescription = null, tint = NavyPrimary, modifier = Modifier.padding(10.dp))
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(client.fullName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Filled.Phone, contentDescription = null, tint = EmeraldSecondary, modifier = Modifier.size(14.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(toPersianDigits(client.phone), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    if (client.address.isNotBlank()) {
                                        Text(client.address, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                                    }
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    StatusPill(
                                        text = "${toPersianDigits(clientOrdersCount.toString())} سفارش",
                                        bgColor = EmeraldContainer,
                                        textColor = EmeraldOnContainer
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    IconButton(onClick = { onCreateOrderForClient(client) }) {
                                        Icon(Icons.Filled.AddTask, contentDescription = "ثبت سفارش برای مشتری", tint = NavyPrimary)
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
                .testTag("add_client_fab")
        ) {
            Row(modifier = Modifier.padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Add, contentDescription = "مشتری جدید")
                Spacer(modifier = Modifier.width(6.dp))
                Text("مشتری جدید", fontWeight = FontWeight.Bold)
            }
        }
    }

    if (showCreate || editingClient != null) {
        ClientFormDialog(
            initial = editingClient,
            serviceNames = serviceNames,
            onDismiss = { showCreate = false; editingClient = null },
            onSave = {
                onSaveClient(it)
                showCreate = false
                editingClient = null
            }
        )
    }

    if (detailClient != null) {
        val c = detailClient!!
        val historyOrders = orders.filter { it.clientId == c.id || it.clientPhone == c.phone }
        AlertDialog(
            onDismissRequest = { detailClient = null },
            title = { Text("پرونده ${c.fullName}", fontWeight = FontWeight.Bold) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("شماره تماس: ${toPersianDigits(c.phone)}")
                    if (c.nationalId.isNotBlank()) Text("کد ملی: ${toPersianDigits(c.nationalId)}")
                    if (c.address.isNotBlank()) Text("موقعیت ملک: ${c.address}")
                    Text("تاریخ مراجعه: ${toPersianDigits(c.visitDateJalali)}")
                    if (c.requestType.isNotBlank()) Text("درخواست: ${c.requestType}")
                    if (c.notes.isNotBlank()) Text("توضیحات: ${c.notes}")
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("سوابق سفارش‌ها (${toPersianDigits(historyOrders.size.toString())}):", fontWeight = FontWeight.Bold, color = NavyPrimary)
                    if (historyOrders.isEmpty()) {
                        Text("سفارشی ثبت نشده است.", style = MaterialTheme.typography.bodySmall)
                    } else {
                        historyOrders.forEach { o ->
                            Text("• پرونده ${o.fileNumber}: ${o.serviceType} (${o.orderStatus.label})", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = { editingClient = c; detailClient = null }) {
                            Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("ویرایش")
                        }
                        TextButton(onClick = { deleteTarget = c; detailClient = null }) {
                            Icon(Icons.Filled.Delete, contentDescription = null, tint = CrimsonError, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("حذف", color = CrimsonError)
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = { onCreateOrderForClient(c); detailClient = null },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldSecondary)
                ) { Text("ثبت سفارش جدید") }
            },
            dismissButton = { TextButton(onClick = { detailClient = null }) { Text("بستن") } }
        )
    }

    if (deleteTarget != null) {
        ConfirmDeleteDialog(
            title = "حذف پرونده مشتری",
            message = "آیا از حذف ${deleteTarget!!.fullName} مطمئن هستید؟",
            onConfirm = { onDeleteClient(deleteTarget!!); deleteTarget = null },
            onDismiss = { deleteTarget = null }
        )
    }
}

@Composable
private fun ClientFormDialog(
    initial: Client?,
    serviceNames: List<String>,
    onDismiss: () -> Unit,
    onSave: (Client) -> Unit
) {
    var fullName by remember { mutableStateOf(initial?.fullName.orEmpty()) }
    var phone by remember { mutableStateOf(initial?.phone.orEmpty()) }
    var nationalId by remember { mutableStateOf(initial?.nationalId.orEmpty()) }
    var address by remember { mutableStateOf(initial?.address.orEmpty()) }
    var visitDate by remember { mutableStateOf(initial?.visitDateJalali?.ifBlank { JalaliDate.nowJalaliString() } ?: JalaliDate.nowJalaliString()) }
    var requestType by remember { mutableStateOf(initial?.requestType?.ifBlank { serviceNames.first() } ?: serviceNames.first()) }
    var notes by remember { mutableStateOf(initial?.notes.orEmpty()) }
    var err by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "ثبت مشتری جدید" else "ویرایش مشتری", fontWeight = FontWeight.Bold) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = fullName, onValueChange = { fullName = it }, label = { Text("نام و نام خانوادگی *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("شماره تماس *") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = nationalId, onValueChange = { nationalId = it }, label = { Text("کد ملی (اختیاری)") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("آدرس یا موقعیت ملک") }, modifier = Modifier.fillMaxWidth())
                JalaliDateField("تاریخ مراجعه", visitDate) { visitDate = it }
                LabeledDropdown("نوع درخواست", requestType, serviceNames, { _, t -> requestType = t })
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("توضیحات تکمیلی") }, modifier = Modifier.fillMaxWidth())
                if (err != null) Text(err!!, color = CrimsonError, style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (fullName.isBlank() || phone.trim().length < 4) {
                        err = "نام و شماره تماس الزامی است."
                        return@Button
                    }
                    onSave(
                        (initial ?: Client()).copy(
                            fullName = fullName.trim(),
                            phone = toEnglishDigits(phone).trim(),
                            nationalId = toEnglishDigits(nationalId).trim(),
                            address = address.trim(),
                            visitDateJalali = toEnglishDigits(visitDate).trim(),
                            requestType = requestType,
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
