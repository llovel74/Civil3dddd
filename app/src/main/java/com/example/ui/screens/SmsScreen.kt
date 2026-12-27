package com.example.ui.screens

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.model.OfficeProfile
import com.example.model.SmsDeliveryStatus
import com.example.model.SmsLog
import com.example.model.SmsTriggerType
import com.example.model.SurveyOrder
import com.example.ui.components.EmptyStateView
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
import com.example.ui.theme.NavyPrimary
import com.example.util.SmsGatewayConfig
import com.example.util.toEnglishDigits
import com.example.util.toPersianDigits

@Composable
fun SmsScreen(
    profile: OfficeProfile?,
    smsConfig: SmsGatewayConfig,
    smsLogs: List<SmsLog>,
    orders: List<SurveyOrder>,
    onSendSms: (String, String, String, String, SmsTriggerType, String) -> Unit,
    onSaveSettings: (
        SmsGatewayConfig, Boolean, Boolean, Boolean, Boolean,
        String, String, String, String
    ) -> Unit
) {
    var tab by remember { mutableIntStateOf(0) }

    Column(modifier = Modifier.fillMaxSize()) {
        PrimaryTabRow(selectedTabIndex = tab, containerColor = Color.White) {
            Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("ارسال دستی") })
            Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("تاریخچه") })
            Tab(selected = tab == 2, onClick = { tab = 2 }, text = { Text("تنظیمات درگاه") })
        }

        when (tab) {
            0 -> {
                var selectedOrderIdx by remember { mutableIntStateOf(0) }
                var recipientName by remember { mutableStateOf("") }
                var phone by remember { mutableStateOf("") }
                var message by remember {
                    mutableStateOf(
                        profile?.smsTemplateReady ?: "مشتری گرامی، کار مربوط به پرونده شماره [شماره پرونده] آماده تحویل می‌باشد. جهت دریافت مدارک و هماهنگی با دفتر مهندسی تماس حاصل فرمایید."
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OfficeCard(
                        containerColor = if (smsConfig.isConfigured) EmeraldContainer else AmberContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = if (smsConfig.isConfigured)
                                "درگاه پیامک متصل است (${if (smsConfig.gatewayType == "KAVENEGAR") "کاوه‌نگار" else "سرویس REST"})."
                            else
                                "درگاه پیامک هنوز تنظیم نشده است. از تب «تنظیمات درگاه» کلید API خود را وارد کنید تا پیامک‌ها به‌صورت واقعی ارسال شوند.",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (smsConfig.isConfigured) EmeraldOnContainer else AmberWarning,
                            modifier = Modifier.padding(12.dp)
                        )
                    }

                    if (orders.isNotEmpty()) {
                        val opts = listOf("انتخاب دستی شماره") + orders.map { "${it.fileNumber} - ${it.clientName}" }
                        LabeledDropdown(
                            label = "انتخاب گیرنده از سفارش‌ها",
                            selectedText = opts.getOrElse(selectedOrderIdx) { opts.first() },
                            options = opts,
                            onSelected = { idx, _ ->
                                selectedOrderIdx = idx
                                if (idx > 0) {
                                    val ord = orders[idx - 1]
                                    recipientName = ord.clientName
                                    phone = ord.clientPhone
                                    message = (profile?.smsTemplateReady ?: message).replace("[شماره پرونده]", ord.fileNumber)
                                }
                            }
                        )
                    }

                    OutlinedTextField(value = recipientName, onValueChange = { recipientName = it }, label = { Text("نام گیرنده") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("شماره موبایل گیرنده *") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = message, onValueChange = { message = it }, label = { Text("متن پیامک *") }, minLines = 4, modifier = Modifier.fillMaxWidth())

                    Button(
                        onClick = {
                            if (phone.isNotBlank() && message.isNotBlank()) {
                                val ord = if (selectedOrderIdx > 0) orders.getOrNull(selectedOrderIdx - 1) else null
                                onSendSms(
                                    recipientName.ifBlank { "مشتری" },
                                    toEnglishDigits(phone).trim(),
                                    ord?.id.orEmpty(),
                                    ord?.fileNumber.orEmpty(),
                                    SmsTriggerType.MANUAL,
                                    message.trim()
                                )
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().height(50.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("ارسال پیامک", fontWeight = FontWeight.Bold)
                    }
                }
            }
            1 -> {
                if (smsLogs.isEmpty()) {
                    EmptyStateView(Icons.Filled.Sms, "تاریخچه پیامک خالی است", "تمام پیامک‌های خودکار و دستی ارسال‌شده اینجا ثبت می‌شوند.")
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(smsLogs.sortedByDescending { it.createdAt?.seconds ?: 0L }, key = { it.id }) { log ->
                            val st = SmsDeliveryStatus.safeValueOf(log.status)
                            val (bg, fg) = when (st) {
                                SmsDeliveryStatus.SENT -> EmeraldContainer to EmeraldOnContainer
                                SmsDeliveryStatus.FAILED -> CrimsonContainer to CrimsonError
                                SmsDeliveryStatus.NOT_CONFIGURED -> AmberContainer to AmberWarning
                            }
                            OfficeCard(modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Text("${log.recipientName} (${toPersianDigits(log.recipientPhone)})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        StatusPill(st.label, bg, fg)
                                    }
                                    Text(log.message, style = MaterialTheme.typography.bodySmall)
                                    Text(
                                        "${SmsTriggerType.safeValueOf(log.triggerType).label}  •  ${toPersianDigits(log.dateJalali)}  •  ${log.gatewayResponse}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
            2 -> {
                var gatewayType by remember(smsConfig) { mutableStateOf(smsConfig.gatewayType) }
                var endpointUrl by remember(smsConfig) { mutableStateOf(smsConfig.endpointUrl) }
                var apiKey by remember(smsConfig) { mutableStateOf(smsConfig.apiKey) }
                var lineNumber by remember(smsConfig) { mutableStateOf(smsConfig.lineNumber) }
                var autoCreate by remember(profile) { mutableStateOf(profile?.smsAutoOnCreate ?: true) }
                var autoStatus by remember(profile) { mutableStateOf(profile?.smsAutoOnStatusChange ?: false) }
                var autoReady by remember(profile) { mutableStateOf(profile?.smsAutoOnReady ?: true) }
                var autoDelivered by remember(profile) { mutableStateOf(profile?.smsAutoOnDelivered ?: true) }
                var tplCreate by remember(profile) { mutableStateOf(profile?.smsTemplateCreated.orEmpty()) }
                var tplStatus by remember(profile) { mutableStateOf(profile?.smsTemplateStatus.orEmpty()) }
                var tplReady by remember(profile) { mutableStateOf(profile?.smsTemplateReady.orEmpty()) }
                var tplDelivered by remember(profile) { mutableStateOf(profile?.smsTemplateDelivered.orEmpty()) }

                Column(
                    modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("اتصال واقعی به پنل پیامک", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = NavyPrimary)
                    LabeledDropdown(
                        label = "نوع سامانه پیامکی",
                        selectedText = if (gatewayType == "KAVENEGAR") "کاوه‌نگار (Kavenegar)" else "سرویس REST JSON سفارشی",
                        options = listOf("کاوه‌نگار (Kavenegar)", "سرویس REST JSON سفارشی"),
                        onSelected = { idx, _ -> gatewayType = if (idx == 0) "KAVENEGAR" else "CUSTOM_JSON" }
                    )
                    if (gatewayType != "KAVENEGAR") {
                        OutlinedTextField(value = endpointUrl, onValueChange = { endpointUrl = it }, label = { Text("آدرس Endpoint سامانه") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    }
                    OutlinedTextField(
                        value = apiKey,
                        onValueChange = { apiKey = it },
                        label = { Text("کلید API (ذخیره محلی و امن روی دستگاه)") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(value = lineNumber, onValueChange = { lineNumber = it }, label = { Text("شماره خط ارسال‌کننده (اختیاری)") }, singleLine = true, modifier = Modifier.fillMaxWidth())

                    Text("تنظیمات ارسال خودکار و قالب پیام‌ها", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = NavyPrimary)
                    ToggleRow("ارسال خودکار هنگام ثبت سفارش", autoCreate) { autoCreate = it }
                    ToggleRow("ارسال خودکار هنگام تغییر وضعیت", autoStatus) { autoStatus = it }
                    ToggleRow("ارسال خودکار هنگام آماده تحویل", autoReady) { autoReady = it }
                    ToggleRow("ارسال خودکار هنگام تحویل / تسویه", autoDelivered) { autoDelivered = it }

                    OutlinedTextField(value = tplCreate, onValueChange = { tplCreate = it }, label = { Text("متن پیامک ثبت سفارش") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = tplStatus, onValueChange = { tplStatus = it }, label = { Text("متن پیامک تغییر وضعیت") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = tplReady, onValueChange = { tplReady = it }, label = { Text("متن پیامک آماده تحویل") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = tplDelivered, onValueChange = { tplDelivered = it }, label = { Text("متن پیامک تحویل و تسویه") }, modifier = Modifier.fillMaxWidth())

                    Button(
                        onClick = {
                            onSaveSettings(
                                SmsGatewayConfig(endpointUrl, apiKey, lineNumber, gatewayType),
                                autoCreate, autoStatus, autoReady, autoDelivered,
                                tplCreate, tplStatus, tplReady, tplDelivered
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldSecondary),
                        modifier = Modifier.fillMaxWidth().height(50.dp)
                    ) { Text("ذخیره تنظیمات پیامک", fontWeight = FontWeight.Bold) }
                }
            }
        }
    }
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
