package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.OfficeRepository
import com.example.model.AttendanceRecord
import com.example.model.AttendanceStatus
import com.example.model.AuditLog
import com.example.model.Client
import com.example.model.DailyReport
import com.example.model.Engineer
import com.example.model.ExpenseRecord
import com.example.model.OfficeProfile
import com.example.model.OfficeRole
import com.example.model.OfficeUser
import com.example.model.OrderDocument
import com.example.model.OrderHistoryEntry
import com.example.model.OrderStatus
import com.example.model.PaymentMethod
import com.example.model.PaymentRecord
import com.example.model.ServiceType
import com.example.model.SmsDeliveryStatus
import com.example.model.SmsLog
import com.example.model.SmsTriggerType
import com.example.model.SurveyOrder
import com.example.util.JalaliDate
import com.example.util.LocalSettingsStore
import com.example.util.SmsGatewayClient
import com.example.util.SmsGatewayConfig
import com.example.util.friendlyErrorMessage
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class DashboardMetrics(
    val totalEngineers: Int = 0,
    val presentToday: Int = 0,
    val absentToday: Int = 0,
    val onMissionOrLeaveToday: Int = 0,
    val ordersToday: Int = 0,
    val ordersInProgress: Int = 0,
    val ordersReady: Int = 0,
    val ordersDelivered: Int = 0,
    val overdueOrders: List<SurveyOrder> = emptyList(),
    val dueSoonOrders: List<SurveyOrder> = emptyList(),
    val unpaidOrders: List<SurveyOrder> = emptyList(),
    val revenueToday: Long = 0L,
    val revenueWeek: Long = 0L,
    val revenueMonth: Long = 0L,
    val revenuePrevMonth: Long = 0L,
    val revenueYear: Long = 0L,
    val totalReceivedAllTime: Long = 0L,
    val totalContractAllTime: Long = 0L,
    val totalReceivables: Long = 0L,
    val expensesToday: Long = 0L,
    val expensesWeek: Long = 0L,
    val expensesMonth: Long = 0L,
    val expensesYear: Long = 0L,
    val totalExpensesAllTime: Long = 0L,
    val netProfitAllTime: Long = 0L,
    val netProfitMonth: Long = 0L,
    val revenueByService: List<Pair<String, Long>> = emptyList(),
    val revenueByEngineer: List<Pair<String, Long>> = emptyList()
)

class OfficeViewModel(
    private val repository: OfficeRepository,
    val currentUserId: String,
    private val displayName: String?,
    private val localSettingsStore: LocalSettingsStore,
    private val smsClient: SmsGatewayClient = SmsGatewayClient()
) : ViewModel() {

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages = _messages.asSharedFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private fun <T> Flow<T>.safeState(initial: T): StateFlow<T> =
        this.catch { error ->
            val fsErr = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsErr == null && error is CancellationException) throw error
            _messages.tryEmit(friendlyErrorMessage(fsErr ?: error))
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = initial
        )

    val profile: StateFlow<OfficeProfile?> = repository.observeProfile(currentUserId).safeState(null)
    val engineers: StateFlow<List<Engineer>> = repository.observeEngineers(currentUserId).safeState(emptyList())
    val attendance: StateFlow<List<AttendanceRecord>> = repository.observeAttendance(currentUserId).safeState(emptyList())
    val clients: StateFlow<List<Client>> = repository.observeClients(currentUserId).safeState(emptyList())
    val services: StateFlow<List<ServiceType>> = repository.observeServices(currentUserId).safeState(emptyList())
    val orders: StateFlow<List<SurveyOrder>> = repository.observeOrders(currentUserId).safeState(emptyList())
    val payments: StateFlow<List<PaymentRecord>> = repository.observePayments(currentUserId).safeState(emptyList())
    val expenses: StateFlow<List<ExpenseRecord>> = repository.observeExpenses(currentUserId).safeState(emptyList())
    val dailyReports: StateFlow<List<DailyReport>> = repository.observeDailyReports(currentUserId).safeState(emptyList())
    val documents: StateFlow<List<OrderDocument>> = repository.observeDocuments(currentUserId).safeState(emptyList())
    val smsLogs: StateFlow<List<SmsLog>> = repository.observeSmsLogs(currentUserId).safeState(emptyList())
    val auditLogs: StateFlow<List<AuditLog>> = repository.observeAuditLogs(currentUserId).safeState(emptyList())
    val officeUsers: StateFlow<List<OfficeUser>> = repository.observeOfficeUsers(currentUserId).safeState(emptyList())

    val smsConfig: StateFlow<SmsGatewayConfig> = localSettingsStore.smsConfigFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), SmsGatewayConfig())

    val activeRole: OfficeRole
        get() = OfficeRole.safeValueOf(profile.value?.activeRole)

    val actorName: String
        get() = profile.value?.managerName?.ifBlank { displayName ?: "مدیر اصلی" } ?: (displayName ?: "مدیر اصلی")

    init {
        viewModelScope.launch {
            repository.ensureInitialized(displayName)
                .onFailure { _messages.tryEmit(friendlyErrorMessage(it)) }
        }
    }

    fun observeOrderHistory(orderId: String): Flow<List<OrderHistoryEntry>> =
        repository.observeOrderHistory(currentUserId, orderId)
            .catch { error ->
                val fsErr = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsErr == null && error is CancellationException) throw error
                emit(emptyList())
            }

    fun computeMetrics(
        engineers: List<Engineer>,
        attendance: List<AttendanceRecord>,
        orders: List<SurveyOrder>,
        payments: List<PaymentRecord>,
        expenses: List<ExpenseRecord>
    ): DashboardMetrics {
        val today = JalaliDate.todayEpochDay()
        val (weekStart, weekEnd) = JalaliDate.currentWeekRange()
        val (monthStart, monthEnd) = JalaliDate.currentMonthRange()
        val (prevMonthStart, prevMonthEnd) = JalaliDate.previousMonthRange()
        val (yearStart, yearEnd) = JalaliDate.currentYearRange()

        val todayAttendance = attendance.filter { it.epochDay == today }
        val presentToday = todayAttendance.count {
            it.status == AttendanceStatus.PRESENT.name || it.status == AttendanceStatus.LATE.name
        }
        val absentToday = todayAttendance.count { it.status == AttendanceStatus.ABSENT.name }
        val onMissionOrLeave = todayAttendance.count {
            it.status == AttendanceStatus.MISSION.name || it.status == AttendanceStatus.LEAVE.name
        }

        val activeStatuses = setOf(
            OrderStatus.REQUESTED.name,
            OrderStatus.ACCEPTED.name,
            OrderStatus.ASSIGNED.name,
            OrderStatus.STARTED.name,
            OrderStatus.IN_PROGRESS.name,
            OrderStatus.FINAL_REVIEW.name
        )

        val overdue = orders.filter {
            it.status !in setOf(OrderStatus.DELIVERED.name, OrderStatus.SETTLED.name) &&
                it.estimatedDeliveryEpochDay in 1 until today
        }
        val dueSoon = orders.filter {
            it.status !in setOf(OrderStatus.DELIVERED.name, OrderStatus.SETTLED.name) &&
                it.estimatedDeliveryEpochDay in today..(today + 3)
        }
        val unpaid = orders.filter { it.remainingAmount > 0L }

        val revToday = payments.filter { it.paymentEpochDay == today }.sumOf { it.amount }
        val revWeek = payments.filter { it.paymentEpochDay in weekStart..weekEnd }.sumOf { it.amount }
        val revMonth = payments.filter { it.paymentEpochDay in monthStart..monthEnd }.sumOf { it.amount }
        val revPrevMonth = payments.filter { it.paymentEpochDay in prevMonthStart..prevMonthEnd }.sumOf { it.amount }
        val revYear = payments.filter { it.paymentEpochDay in yearStart..yearEnd }.sumOf { it.amount }
        val totalReceived = payments.sumOf { it.amount }
        val totalContract = orders.sumOf { it.totalAmount }
        val totalReceivables = orders.sumOf { it.remainingAmount }

        val expToday = expenses.filter { it.expenseEpochDay == today }.sumOf { it.amount }
        val expWeek = expenses.filter { it.expenseEpochDay in weekStart..weekEnd }.sumOf { it.amount }
        val expMonth = expenses.filter { it.expenseEpochDay in monthStart..monthEnd }.sumOf { it.amount }
        val expYear = expenses.filter { it.expenseEpochDay in yearStart..yearEnd }.sumOf { it.amount }
        val totalExpenses = expenses.sumOf { it.amount }

        val revByService = payments.groupBy { it.serviceType.ifBlank { "سایر" } }
            .mapValues { (_, list) -> list.sumOf { it.amount } }
            .entries.sortedByDescending { it.value }.map { it.key to it.value }

        val revByEngineer = payments.groupBy { it.engineerName.ifBlank { "نامشخص" } }
            .mapValues { (_, list) -> list.sumOf { it.amount } }
            .entries.sortedByDescending { it.value }.map { it.key to it.value }

        return DashboardMetrics(
            totalEngineers = engineers.size,
            presentToday = presentToday,
            absentToday = absentToday,
            onMissionOrLeaveToday = onMissionOrLeave,
            ordersToday = orders.count { it.orderEpochDay == today },
            ordersInProgress = orders.count { it.status in activeStatuses },
            ordersReady = orders.count { it.status == OrderStatus.READY_FOR_DELIVERY.name },
            ordersDelivered = orders.count {
                it.status == OrderStatus.DELIVERED.name || it.status == OrderStatus.SETTLED.name
            },
            overdueOrders = overdue,
            dueSoonOrders = dueSoon,
            unpaidOrders = unpaid,
            revenueToday = revToday,
            revenueWeek = revWeek,
            revenueMonth = revMonth,
            revenuePrevMonth = revPrevMonth,
            revenueYear = revYear,
            totalReceivedAllTime = totalReceived,
            totalContractAllTime = totalContract,
            totalReceivables = totalReceivables,
            expensesToday = expToday,
            expensesWeek = expWeek,
            expensesMonth = expMonth,
            expensesYear = expYear,
            totalExpensesAllTime = totalExpenses,
            netProfitAllTime = totalReceived - totalExpenses,
            netProfitMonth = revMonth - expMonth,
            revenueByService = revByService,
            revenueByEngineer = revByEngineer
        )
    }

    // ---- Actions ----
    fun switchRole(role: OfficeRole) = launchOp("نقش کاربری تغییر کرد: ${role.label}") {
        repository.switchActiveRole(role)
    }

    fun saveProfile(
        officeName: String,
        managerName: String,
        officePhone: String,
        officeAddress: String
    ) = launchOp("مشخصات دفتر ذخیره شد") {
        repository.updateProfile(officeName, managerName, officePhone, officeAddress)
    }

    fun saveSmsSettings(
        config: SmsGatewayConfig,
        autoOnCreate: Boolean,
        autoOnStatus: Boolean,
        autoOnReady: Boolean,
        autoOnDelivered: Boolean,
        tplCreated: String,
        tplStatus: String,
        tplReady: String,
        tplDelivered: String
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            localSettingsStore.saveSmsConfig(config)
            repository.updateProfile(
                officeName = profile.value?.officeName ?: "دفتر مهندسی نقشه‌برداری",
                managerName = profile.value?.managerName ?: actorName,
                officePhone = profile.value?.officePhone.orEmpty(),
                officeAddress = profile.value?.officeAddress.orEmpty(),
                smsAutoOnCreate = autoOnCreate,
                smsAutoOnStatusChange = autoOnStatus,
                smsAutoOnReady = autoOnReady,
                smsAutoOnDelivered = autoOnDelivered,
                smsTemplateCreated = tplCreated,
                smsTemplateStatus = tplStatus,
                smsTemplateReady = tplReady,
                smsTemplateDelivered = tplDelivered
            ).onSuccess {
                _messages.tryEmit("تنظیمات و متن‌های پیامک ذخیره شد")
            }.onFailure {
                _messages.tryEmit(friendlyErrorMessage(it))
            }
            _isBusy.value = false
        }
    }

    fun sendSms(
        recipientName: String,
        recipientPhone: String,
        orderId: String = "",
        fileNumber: String = "",
        triggerType: SmsTriggerType,
        message: String
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val cfg = localSettingsStore.getSmsConfig()
            val result = smsClient.sendSms(cfg, recipientPhone, message)
            repository.saveSmsLog(
                recipientName = recipientName,
                recipientPhone = recipientPhone,
                orderId = orderId,
                fileNumber = fileNumber,
                triggerType = triggerType,
                message = message,
                status = result.status,
                gatewayResponse = result.gatewayResponse
            )
            when (result.status) {
                SmsDeliveryStatus.SENT -> _messages.tryEmit("پیامک با موفقیت ارسال شد")
                SmsDeliveryStatus.NOT_CONFIGURED -> _messages.tryEmit("پیامک در تاریخچه ثبت شد (درگاه پیامک تنظیم نشده)")
                SmsDeliveryStatus.FAILED -> _messages.tryEmit("خطا در ارسال پیامک: ${result.gatewayResponse}")
            }
            _isBusy.value = false
        }
    }

    private fun formatTemplate(template: String, fileNumber: String, statusLabel: String): String =
        template
            .replace("[شماره پرونده]", fileNumber)
            .replace("[وضعیت]", statusLabel)

    fun saveEngineer(engineer: Engineer) = launchOp("اطلاعات مهندس ذخیره شد") {
        repository.saveEngineer(engineer, actorName, activeRole.label)
    }

    fun deleteEngineer(engineer: Engineer) = launchOp("مهندس حذف شد") {
        repository.deleteEngineer(engineer, actorName, activeRole.label)
    }

    fun saveAttendance(record: AttendanceRecord) = launchOp("حضور و غیاب ثبت شد") {
        repository.saveAttendance(record, actorName, activeRole.label)
    }

    fun deleteAttendance(id: String) = launchOp("رکورد حضور حذف شد") {
        repository.deleteAttendance(id)
    }

    fun saveClient(client: Client) = launchOp("اطلاعات مشتری ذخیره شد") {
        repository.saveClient(client, actorName, activeRole.label).map { Unit }
    }

    fun deleteClient(client: Client) = launchOp("مشتری حذف شد") {
        repository.deleteClient(client, actorName, activeRole.label)
    }

    fun addServiceType(name: String, defaultFee: Long) = launchOp("خدمت جدید اضافه شد") {
        repository.addServiceType(name, defaultFee)
    }

    fun deleteServiceType(serviceId: String) = launchOp("خدمت حذف شد") {
        repository.deleteServiceType(serviceId)
    }

    fun createOrder(order: SurveyOrder, onCreated: (String) -> Unit = {}) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.createOrder(order, actorName, activeRole.label)
                .onSuccess { (orderId, fileNumber) ->
                    _messages.tryEmit("سفارش با شماره پرونده $fileNumber ثبت شد")
                    onCreated(orderId)
                    val p = profile.value
                    if (p?.smsAutoOnCreate == true) {
                        val msg = formatTemplate(p.smsTemplateCreated, fileNumber, OrderStatus.REQUESTED.label)
                        sendSms(order.clientName, order.clientPhone, orderId, fileNumber, SmsTriggerType.ORDER_CREATED, msg)
                    }
                }
                .onFailure { _messages.tryEmit(friendlyErrorMessage(it)) }
            _isBusy.value = false
        }
    }

    fun updateOrderDetails(order: SurveyOrder) = launchOp("اطلاعات سفارش بروزرسانی شد") {
        repository.updateOrderDetails(order, actorName, activeRole.label)
    }

    fun changeOrderStatus(order: SurveyOrder, newStatus: OrderStatus, note: String) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.changeOrderStatus(order, newStatus, note, actorName, activeRole.label)
                .onSuccess {
                    _messages.tryEmit("وضعیت پرونده ${order.fileNumber} به «${newStatus.label}» تغییر یافت")
                    val p = profile.value
                    when {
                        newStatus == OrderStatus.READY_FOR_DELIVERY && p?.smsAutoOnReady == true -> {
                            sendSms(
                                order.clientName, order.clientPhone, order.id, order.fileNumber,
                                SmsTriggerType.READY,
                                formatTemplate(p.smsTemplateReady, order.fileNumber, newStatus.label)
                            )
                        }
                        (newStatus == OrderStatus.DELIVERED || newStatus == OrderStatus.SETTLED) && p?.smsAutoOnDelivered == true -> {
                            sendSms(
                                order.clientName, order.clientPhone, order.id, order.fileNumber,
                                SmsTriggerType.DELIVERED,
                                formatTemplate(p.smsTemplateDelivered, order.fileNumber, newStatus.label)
                            )
                        }
                        p?.smsAutoOnStatusChange == true -> {
                            sendSms(
                                order.clientName, order.clientPhone, order.id, order.fileNumber,
                                SmsTriggerType.STATUS_CHANGED,
                                formatTemplate(p.smsTemplateStatus, order.fileNumber, newStatus.label)
                            )
                        }
                    }
                }
                .onFailure { _messages.tryEmit(friendlyErrorMessage(it)) }
            _isBusy.value = false
        }
    }

    fun deleteOrder(order: SurveyOrder) = launchOp("پرونده حذف شد") {
        repository.deleteOrder(order, actorName, activeRole.label)
    }

    fun recordPayment(
        order: SurveyOrder,
        amount: Long,
        method: PaymentMethod,
        dateJalali: String,
        referenceCode: String,
        notes: String
    ) = launchOp("دریافتی با موفقیت ثبت شد") {
        repository.recordPayment(
            order, amount, method, dateJalali, referenceCode, notes,
            payments.value, actorName, activeRole.label
        )
    }

    fun deletePayment(payment: PaymentRecord) = launchOp("دریافتی حذف و مانده اصلاح شد") {
        repository.deletePayment(payment, actorName, activeRole.label)
    }

    fun saveExpense(expense: ExpenseRecord) = launchOp("هزینه دفتر ثبت شد") {
        repository.saveExpense(expense, actorName, activeRole.label)
    }

    fun deleteExpense(expense: ExpenseRecord) = launchOp("هزینه حذف شد") {
        repository.deleteExpense(expense, actorName, activeRole.label)
    }

    fun saveDailyReport(report: DailyReport) = launchOp("گزارش روزانه ثبت شد") {
        repository.saveDailyReport(report, actorName, activeRole.label)
    }

    fun deleteDailyReport(id: String) = launchOp("گزارش روزانه حذف شد") {
        repository.deleteDailyReport(id)
    }

    fun saveDocument(doc: OrderDocument) = launchOp("سند پرونده ثبت شد") {
        repository.saveDocument(doc, actorName, activeRole.label)
    }

    fun deleteDocument(doc: OrderDocument) = launchOp("سند حذف شد") {
        repository.deleteDocument(doc)
    }

    fun saveOfficeUser(user: OfficeUser) = launchOp("کاربر دفتر ذخیره شد") {
        repository.saveOfficeUser(user, actorName, activeRole.label)
    }

    fun deleteOfficeUser(id: String) = launchOp("کاربر حذف شد") {
        repository.deleteOfficeUser(id)
    }

    suspend fun buildBackupJson(): String = repository.exportBackupJson(
        engineers = engineers.value,
        clients = clients.value,
        orders = orders.value,
        payments = payments.value,
        expenses = expenses.value,
        attendance = attendance.value,
        reports = dailyReports.value,
        services = services.value
    )

    fun restoreBackup(jsonText: String) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.restoreFromBackupJson(jsonText)
                .onSuccess { count -> _messages.tryEmit("$count رکورد با موفقیت بازیابی شد") }
                .onFailure { _messages.tryEmit("خطا در بازیابی پشتیبان: ${it.localizedMessage ?: "فرمت نامعتبر"}") }
            _isBusy.value = false
        }
    }

    private fun launchOp(successMessage: String, block: suspend () -> Result<Unit>) {
        viewModelScope.launch {
            _isBusy.value = true
            block()
                .onSuccess { _messages.tryEmit(successMessage) }
                .onFailure { _messages.tryEmit(friendlyErrorMessage(it)) }
            _isBusy.value = false
        }
    }
}
