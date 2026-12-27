package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Payment
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.Client
import com.example.model.DEFAULT_SURVEY_SERVICES
import com.example.model.Engineer
import com.example.model.OfficeRole
import com.example.model.OrderHistoryEntry
import com.example.model.OrderStatus
import com.example.model.PaymentMethod
import com.example.model.ServiceType
import com.example.model.SmsTriggerType
import com.example.model.SurveyOrder
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.EmptyStateView
import com.example.ui.components.JalaliDateField
import com.example.ui.components.LabeledDropdown
import com.example.ui.components.OfficeCard
import com.example.ui.components.SearchField
import com.example.ui.components.StatusPill
import com.example.ui.components.orderStatusColors
import com.example.ui.theme.CrimsonContainer
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldOnContainer
import com.example.ui.theme.EmeraldSecondary
import com.example.ui.theme.NavyLightContainer
import com.example.ui.theme.NavyPrimary
import com.example.util.JalaliDate
import com.example.util.formatToman
import com.example.util.toEnglishDigits
import com.example.util.toPersianDigits
import kotlinx.coroutines.flow.Flow

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OrdersScreen(
    orders: List<SurveyOrder>,
    clients: List<Client>,
    engineers: List<Engineer>,
    services: List<ServiceType>,
    role: OfficeRole,
    initialFilter: String?,
    prefillClient: Client?,
    onClearPrefillClient: () -> Unit,
    observeHistory: (String) -> Flow<List<OrderHistoryEntry>>,
    onCreateOrder: (SurveyOrder) -> Unit,
    onUpdateOrder: (SurveyOrder) -> Unit,
    onChangeStatus: (SurveyOrder, OrderStatus, String) -> Unit,
    onDeleteOrder: (SurveyOrder) -> Unit,
    onRecordPayment: (SurveyOrder, Long, PaymentMethod, String, String, String) -> Unit,
    onSendManualSms: (String, String, String, String, SmsTriggerType, String) -> Unit,
    onAddService: (String, Long) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var activeFilter by remember(initialFilter) { mutableStateOf(initialFilter ?: "ALL") }
    var showCreateDialog by remember(prefillClient) { mutableStateOf(prefillClient != null) }
    var editingOrder by remember { mutableStateOf<SurveyOrder?>(null) }
    var selectedOrderId by remember { mutableStateOf<String?>(null) }
    var paymentOrder by remember { mutableStateOf<SurveyOrder?>(null) }
    var deleteTarget by remember { mutableStateOf<SurveyOrder?>(null) }
    var showAddServiceDialog by remember { mutableStateOf(false) }

    val selectedOrder = remember(selectedOrderId, orders) { orders.find { it.id == selectedOrderId } }
    val today = JalaliDate.todayEpochDay()

    val serviceNames = remember(services) {
        if (services.isEmpty()) DEFAULT_SURVEY_SERVICES else services.map { it.name }
    }

    val filteredOrders = remember(orders, searchQuery, activeFilter, today) {
        orders.filter { o ->
            val matchFilter = when (activeFilter) {
                "ACTIVE" -> o.status !in setOf(OrderStatus.READY_FOR_DELIVERY.name, OrderStatus.DELIVERED.name, OrderStatus.SETTLED.name)
                "READY" -> o.status == OrderStatus.READY_FOR_DELIVERY.name
                "DELIVERED" -> o.status == OrderStatus.DELIVERED.name || o.status == OrderStatus.SETTLED.name
                "OVERDUE" -> o.status !in setOf(OrderStatus.DELIVERED.name, OrderStatus.SETTLED.name) && o.estimatedDeliveryEpochDay in 1 until today
                "DUE_SOON" -> o.status !in setOf(OrderStatus.DELIVERED.name, OrderStatus.SETTLED.name) && o.estimatedDeliveryEpochDay in today..(today + 3)
                "UNPAID" -> o.remainingAmount > 0L
                else -> true
            }
            val q = searchQuery.trim().lowercase()
            val matchSearch = q.isEmpty() ||
                o.fileNumber.lowercase().contains(q) ||
                o.clientName.lowercase().contains(q) ||
                o.clientPhone.contains(toEnglishDigits(q)) ||
                o.clientPhone.contains(q) ||
                o.serviceType.lowercase().contains(q) ||
                o.engineerName.lowercase().contains(q) ||
                o.orderDateJalali.contains(toEnglishDigits(q)) ||
                o.orderStatus.label.contains(q)
            matchFilter && matchSearch
        }.sortedByDescending { it.createdAt?.seconds ?: 0L }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.background)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SearchField(
                    query = searchQuery,
                    onQueryChange = { searchQuery = it },
                    placeholder = "جستجو: شماره پرونده، مشتری، تماس، مهندس، خدمت..."
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val chips = listOf(
                        "ALL" to "همه (${toPersianDigits(orders.size.toString())})",
                        "ACTIVE" to "در جریان",
                        "READY" to "آماده تحویل",
                        "DELIVERED" to "تحویل‌شده",
                        "OVERDUE" to "عقب‌افتاده",
                        "DUE_SOON" to "نزدیک موعد",
                        "UNPAID" to "مانده حساب"
                    )
                    chips.forEach { (key, label) ->
                        FilterChip(
                            selected = activeFilter == key,
                            onClick = { activeFilter = key },
                            label = { Text(label, style = MaterialTheme.typography.labelMedium) }
                        )
                    }
                    if (role == OfficeRole.ADMIN) {
                        FilterChip(
                            selected = false,
                            onClick = { showAddServiceDialog = true },
                            label = { Text("+ خدمت جدید", color = EmeraldSecondary, style = MaterialTheme.typography.labelMedium) }
                        )
                    }
                }
            }

            if (filteredOrders.isEmpty()) {
                EmptyStateView(
                    icon = Icons.Filled.Assignment,
                    title = "سفارشی یافت نشد",
                    description = "برای ثبت سفارش جدید نقشه‌برداری، دکمه «ثبت سفارش» پایین صفحه را لمس کنید."
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 92.dp, top = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filteredOrders, key = { it.id }) { order ->
                        val isOverdue = order.status !in setOf(OrderStatus.DELIVERED.name, OrderStatus.SETTLED.name) &&
                            order.estimatedDeliveryEpochDay in 1 until today
                        val (bg, fg) = orderStatusColors(order.orderStatus)
                        OfficeCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("order_card_${order.fileNumber}"),
                            borderColor = if (isOverdue) CrimsonError.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outline,
                            onClick = { selectedOrderId = order.id }
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        StatusPill(
                                            text = "پرونده ${toPersianDigits(order.fileNumber)}",
                                            bgColor = NavyLightContainer,
                                            textColor = NavyPrimary
                                        )
                                        if (isOverdue) {
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Icon(Icons.Filled.Warning, contentDescription = "عقب‌افتاده", tint = CrimsonError, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                    StatusPill(text = order.orderStatus.label, bgColor = bg, textColor = fg)
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "${order.clientName}  •  ${order.serviceType}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "مهندس: ${order.engineerName.ifBlank { "تعیین نشده" }}  |  تحویل: ${toPersianDigits(order.estimatedDeliveryJalali)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (role != OfficeRole.ENGINEER) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "قرارداد: ${formatToman(order.totalAmount)}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = if (order.remainingAmount > 0) "مانده: ${formatToman(order.remainingAmount)}" else "تسویه کامل",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = if (order.remainingAmount > 0) CrimsonError else EmeraldSecondary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (role != OfficeRole.ENGINEER) {
            FloatingActionButton(
                onClick = { showCreateDialog = true },
                containerColor = NavyPrimary,
                contentColor = Color.White,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(18.dp)
                    .testTag("add_order_fab")
            ) {
                Row(modifier = Modifier.padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Add, contentDescription = "سفارش جدید")
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("ثبت سفارش", fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    if (showCreateDialog || editingOrder != null) {
        OrderFormDialog(
            initial = editingOrder,
            prefillClient = prefillClient,
            clients = clients,
            engineers = engineers,
            serviceNames = serviceNames,
            onDismiss = {
                showCreateDialog = false
                editingOrder = null
                onClearPrefillClient()
            },
            onSave = { ord ->
                if (editingOrder == null) onCreateOrder(ord) else onUpdateOrder(ord)
                showCreateDialog = false
                editingOrder = null
                onClearPrefillClient()
            }
        )
    }

    if (selectedOrder != null) {
        val history by observeHistory(selectedOrder.id).collectAsStateWithLifecycle(initialValue = emptyList())
        OrderDetailSheet(
            order = selectedOrder,
            history = history,
            role = role,
            onDismiss = { selectedOrderId = null },
            onChangeStatus = { stage, note -> onChangeStatus(selectedOrder, stage, note) },
            onEdit = {
                editingOrder = selectedOrder
                selectedOrderId = null
            },
            onDelete = { deleteTarget = selectedOrder },
            onOpenPayment = { paymentOrder = selectedOrder },
            onSendReadySms = {
                val msg = "مشتری گرامی، کار مربوط به پرونده شماره ${selectedOrder.fileNumber} آماده تحویل می‌باشد. جهت دریافت مدارک و هماهنگی با دفتر مهندسی تماس حاصل فرمایید."
                onSendManualSms(selectedOrder.clientName, selectedOrder.clientPhone, selectedOrder.id, selectedOrder.fileNumber, SmsTriggerType.READY, msg)
            }
        )
    }

    if (paymentOrder != null) {
        QuickPaymentDialog(
            order = paymentOrder!!,
            onDismiss = { paymentOrder = null },
            onSave = { amount, method, date, ref, notes ->
                onRecordPayment(paymentOrder!!, amount, method, date, ref, notes)
                paymentOrder = null
            }
        )
    }

    if (deleteTarget != null) {
        ConfirmDeleteDialog(
            title = "حذف پرونده",
            message = "آیا از حذف پرونده ${deleteTarget!!.fileNumber} مربوط به ${deleteTarget!!.clientName} مطمئن هستید؟",
            onConfirm = {
                onDeleteOrder(deleteTarget!!)
                if (selectedOrderId == deleteTarget!!.id) selectedOrderId = null
                deleteTarget = null
            },
            onDismiss = { deleteTarget = null }
        )
    }

    if (showAddServiceDialog) {
        AddServiceDialog(
            onDismiss = { showAddServiceDialog = false },
            onSave = { name, fee ->
                onAddService(name, fee)
                showAddServiceDialog = false
            }
        )
    }
}

@Composable
private fun OrderFormDialog(
    initial: SurveyOrder?,
    prefillClient: Client?,
    clients: List<Client>,
    engineers: List<Engineer>,
    serviceNames: List<String>,
    onDismiss: () -> Unit,
    onSave: (SurveyOrder) -> Unit
) {
    var clientId by remember { mutableStateOf(initial?.clientId ?: prefillClient?.id.orEmpty()) }
    var clientName by remember { mutableStateOf(initial?.clientName ?: prefillClient?.fullName.orEmpty()) }
    var clientPhone by remember { mutableStateOf(initial?.clientPhone ?: prefillClient?.phone.orEmpty()) }
    var serviceType by remember { mutableStateOf(initial?.serviceType ?: prefillClient?.requestType?.takeIf { it.isNotBlank() } ?: serviceNames.first()) }
    var engineerId by remember { mutableStateOf(initial?.engineerId.orEmpty()) }
    var engineerName by remember { mutableStateOf(initial?.engineerName.orEmpty()) }
    var description by remember { mutableStateOf(initial?.description ?: prefillClient?.notes.orEmpty()) }
    var totalAmountText by remember { mutableStateOf(initial?.totalAmount?.takeIf { it > 0 }?.toString().orEmpty()) }
    var estDate by remember {
        mutableStateOf(
            initial?.estimatedDeliveryJalali?.ifBlank { JalaliDate.epochDayToJalali(JalaliDate.todayEpochDay() + 7).format() }
                ?: JalaliDate.epochDayToJalali(JalaliDate.todayEpochDay() + 7).format()
        )
    }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val engOptions = remember(engineers) { listOf("تعیین نشده") + engineers.map { it.fullName } }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "ثبت سفارش جدید نقشه‌برداری" else "ویرایش پرونده ${initial.fileNumber}", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (initial == null && clients.isNotEmpty()) {
                    val cOptions = clients.map { "${it.fullName} (${it.phone})" }
                    LabeledDropdown(
                        label = "انتخاب سریع از مشتریان قبلی",
                        selectedText = if (clientId.isNotBlank()) clientName else "انتخاب مشتری...",
                        options = cOptions,
                        onSelected = { idx, _ ->
                            val c = clients[idx]
                            clientId = c.id
                            clientName = c.fullName
                            clientPhone = c.phone
                            if (c.requestType.isNotBlank()) serviceType = c.requestType
                        }
                    )
                }
                OutlinedTextField(
                    value = clientName,
                    onValueChange = { clientName = it },
                    label = { Text("نام و نام خانوادگی مشتری *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("order_client_name")
                )
                OutlinedTextField(
                    value = clientPhone,
                    onValueChange = { raw ->
                        clientPhone = raw
                        // Auto-lookup existing client by phone
                        val clean = toEnglishDigits(raw).trim()
                        if (clean.length >= 10) {
                            clients.find { toEnglishDigits(it.phone).trim() == clean }?.let { matched ->
                                if (clientName.isBlank()) clientName = matched.fullName
                                clientId = matched.id
                            }
                        }
                    },
                    label = { Text("شماره تماس مشتری *") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier.fillMaxWidth().testTag("order_client_phone")
                )
                LabeledDropdown(
                    label = "نوع خدمات درخواستی",
                    selectedText = serviceType,
                    options = serviceNames,
                    onSelected = { _, text -> serviceType = text }
                )
                LabeledDropdown(
                    label = "مهندس مسئول انجام کار",
                    selectedText = engineerName.ifBlank { "تعیین نشده" },
                    options = engOptions,
                    onSelected = { idx, text ->
                        if (idx == 0) {
                            engineerId = ""; engineerName = ""
                        } else {
                            engineerId = engineers[idx - 1].id
                            engineerName = text
                        }
                    }
                )
                OutlinedTextField(
                    value = totalAmountText,
                    onValueChange = { totalAmountText = it },
                    label = { Text("مبلغ کل قرارداد (تومان)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
                JalaliDateField(
                    label = "تاریخ تقریبی تحویل (شمسی)",
                    value = estDate,
                    onValueChange = { estDate = it }
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("شرح کامل درخواست و موقعیت ملک") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
                if (errorMsg != null) {
                    Text(errorMsg!!, color = CrimsonError, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (clientName.isBlank() || clientPhone.trim().length < 4) {
                        errorMsg = "لطفاً نام و شماره تماس مشتری را وارد کنید."
                        return@Button
                    }
                    val total = toEnglishDigits(totalAmountText).filter { it.isDigit() }.toLongOrNull() ?: 0L
                    val ord = (initial ?: SurveyOrder()).copy(
                        clientId = clientId,
                        clientName = clientName.trim(),
                        clientPhone = toEnglishDigits(clientPhone).trim(),
                        serviceType = serviceType,
                        engineerId = engineerId,
                        engineerName = engineerName,
                        description = description.trim(),
                        totalAmount = total,
                        estimatedDeliveryJalali = toEnglishDigits(estDate).trim()
                    )
                    onSave(ord)
                },
                colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary),
                modifier = Modifier.testTag("save_order_button")
            ) {
                Text("ذخیره سفارش")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("انصراف") }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun OrderDetailSheet(
    order: SurveyOrder,
    history: List<OrderHistoryEntry>,
    role: OfficeRole,
    onDismiss: () -> Unit,
    onChangeStatus: (OrderStatus, String) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onOpenPayment: () -> Unit,
    onSendReadySms: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var transitionNote by remember { mutableStateOf("") }
    var targetStage by remember { mutableStateOf<OrderStatus?>(null) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "پرونده ${toPersianDigits(order.fileNumber)}",
                        style = MaterialTheme.typography.headlineSmall,
                        color = NavyPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${order.clientName}  •  ${order.clientPhone}",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
                if (role != OfficeRole.ENGINEER) {
                    Row {
                        IconButton(onClick = onEdit) {
                            Icon(Icons.Filled.Edit, contentDescription = "ویرایش سفارش", tint = NavyPrimary)
                        }
                        if (role == OfficeRole.ADMIN) {
                            IconButton(onClick = onDelete) {
                                Icon(Icons.Filled.Delete, contentDescription = "حذف سفارش", tint = CrimsonError)
                            }
                        }
                    }
                }
            }

            OfficeCard(containerColor = NavyLightContainer.copy(alpha = 0.5f), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("نوع خدمت: ${order.serviceType}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                    Text("مهندس مسئول: ${order.engineerName.ifBlank { "تعیین نشده" }}", style = MaterialTheme.typography.bodySmall)
                    Text("تاریخ ثبت: ${toPersianDigits(order.orderDateJalali)}  |  تحویل تقریبی: ${toPersianDigits(order.estimatedDeliveryJalali)}", style = MaterialTheme.typography.bodySmall)
                    if (order.actualDeliveryJalali.isNotBlank()) {
                        Text("تحویل واقعی: ${toPersianDigits(order.actualDeliveryJalali)}", style = MaterialTheme.typography.bodySmall, color = EmeraldSecondary)
                    }
                    if (order.description.isNotBlank()) {
                        Text("شرح: ${order.description}", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }

            if (role != OfficeRole.ENGINEER) {
                OfficeCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.padding(12.dp).fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("کل قرارداد: ${formatToman(order.totalAmount)}", style = MaterialTheme.typography.bodySmall)
                            Text("پرداخت‌شده: ${formatToman(order.paidAmount)}", style = MaterialTheme.typography.bodySmall, color = EmeraldSecondary)
                            Text(
                                "مانده حساب: ${formatToman(order.remainingAmount)}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (order.remainingAmount > 0) CrimsonError else EmeraldSecondary
                            )
                        }
                        Button(
                            onClick = onOpenPayment,
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldSecondary),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(Icons.Filled.Payment, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("ثبت پرداخت")
                        }
                    }
                }

                OutlinedButton(
                    onClick = onSendReadySms,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Filled.Sms, contentDescription = null, tint = NavyPrimary, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("ارسال پیامک آماده تحویل به مشتری", color = NavyPrimary)
                }
            }

            // 9-Stage Workflow Stepper
            Text(
                "گردش کار ۹ مرحله‌ای پرونده",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = NavyPrimary
            )
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                val curStep = order.orderStatus.stepNumber
                OrderStatus.entries.forEach { stage ->
                    val done = stage.stepNumber <= curStep
                    val isCurrent = stage == order.orderStatus
                    Surface(
                        color = when {
                            isCurrent -> EmeraldContainer
                            done -> NavyLightContainer.copy(alpha = 0.65f)
                            else -> MaterialTheme.colorScheme.surface
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { targetStage = stage }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                color = if (done) EmeraldSecondary else NavyLightContainer,
                                shape = CircleShape,
                                modifier = Modifier.size(26.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    if (done && !isCurrent) {
                                        Icon(Icons.Filled.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                    } else {
                                        Text(
                                            text = toPersianDigits(stage.stepNumber.toString()),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (done) Color.White else NavyPrimary,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = stage.label,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
                                color = if (isCurrent) EmeraldOnContainer else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                            if (isCurrent) {
                                StatusPill("مرحله فعلی", Color.White, EmeraldOnContainer)
                            }
                        }
                    }
                }
            }

            // Stage History
            if (history.isNotEmpty()) {
                Spacer(modifier = Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Timeline, contentDescription = null, tint = NavyPrimary, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("سوابق تغییر وضعیت", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                }
                history.sortedByDescending { it.createdAt?.seconds ?: 0L }.forEach { entry ->
                    OfficeCard(containerColor = CrimsonContainer.copy(alpha = 0f), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(entry.stageLabel, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = NavyPrimary)
                            Text(
                                "${entry.actorName}  •  ${toPersianDigits(entry.dateJalali)} ساعت ${toPersianDigits(entry.timeText)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (entry.note.isNotBlank()) {
                                Text(entry.note, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        }
    }

    if (targetStage != null) {
        AlertDialog(
            onDismissRequest = { targetStage = null; transitionNote = "" },
            title = { Text("تغییر وضعیت پرونده", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("وضعیت جدید: «${targetStage!!.label}»")
                    OutlinedTextField(
                        value = transitionNote,
                        onValueChange = { transitionNote = it },
                        label = { Text("توضیحات یا یادداشت مرحله (اختیاری)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onChangeStatus(targetStage!!, transitionNote)
                        targetStage = null
                        transitionNote = ""
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldSecondary)
                ) {
                    Text("ثبت تغییر وضعیت")
                }
            },
            dismissButton = {
                TextButton(onClick = { targetStage = null; transitionNote = "" }) { Text("انصراف") }
            }
        )
    }
}

@Composable
private fun QuickPaymentDialog(
    order: SurveyOrder,
    onDismiss: () -> Unit,
    onSave: (Long, PaymentMethod, String, String, String) -> Unit
) {
    var amountText by remember { mutableStateOf(order.remainingAmount.takeIf { it > 0 }?.toString().orEmpty()) }
    var method by remember { mutableStateOf(PaymentMethod.POS) }
    var dateJalali by remember { mutableStateOf(JalaliDate.nowJalaliString()) }
    var refCode by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var err by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("ثبت دریافتی - پرونده ${order.fileNumber}", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
                Text("مانده فعلی: ${formatToman(order.remainingAmount)}", color = CrimsonError, fontWeight = FontWeight.Bold)
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it },
                    label = { Text("مبلغ دریافتی (تومان) *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                LabeledDropdown(
                    label = "روش پرداخت",
                    selectedText = method.label,
                    options = PaymentMethod.entries.map { it.label },
                    onSelected = { idx, _ -> method = PaymentMethod.entries[idx] }
                )
                JalaliDateField(label = "تاریخ دریافت", value = dateJalali, onValueChange = { dateJalali = it })
                OutlinedTextField(
                    value = refCode,
                    onValueChange = { refCode = it },
                    label = { Text("شماره پیگیری (جلوگیری از ثبت تکراری)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("توضیحات") },
                    modifier = Modifier.fillMaxWidth()
                )
                if (err != null) Text(err!!, color = CrimsonError, style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amt = toEnglishDigits(amountText).filter { it.isDigit() }.toLongOrNull() ?: 0L
                    if (amt <= 0L) {
                        err = "مبلغ معتبر وارد کنید."
                        return@Button
                    }
                    onSave(amt, method, toEnglishDigits(dateJalali), refCode.trim(), notes.trim())
                },
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldSecondary)
            ) { Text("ثبت دریافتی") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف") } }
    )
}

@Composable
private fun AddServiceDialog(
    onDismiss: () -> Unit,
    onSave: (String, Long) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var feeText by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("افزودن خدمت جدید نقشه‌برداری", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("نام خدمت *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(
                    value = feeText,
                    onValueChange = { feeText = it },
                    label = { Text("تعرفه پایه (اختیاری - تومان)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isNotBlank()) {
                        onSave(name.trim(), toEnglishDigits(feeText).filter { it.isDigit() }.toLongOrNull() ?: 0L)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary)
            ) { Text("افزودن") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف") } }
    )
}
