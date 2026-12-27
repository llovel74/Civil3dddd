package com.example.data

import com.example.model.AttendanceRecord
import com.example.model.AttendanceStatus
import com.example.model.AuditLog
import com.example.model.Client
import com.example.model.DEFAULT_SURVEY_SERVICES
import com.example.model.DailyReport
import com.example.model.DocumentType
import com.example.model.Engineer
import com.example.model.EngineerStatus
import com.example.model.ExpenseCategory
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
import com.example.util.OperationType
import com.example.util.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject

class OfficeRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private val est = DocumentSnapshot.ServerTimestampBehavior.ESTIMATE

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("ابتدا باید با حساب گوگل وارد شوید.")

    private fun userDoc(uid: String) = db.collection("users").document(uid)

    private inline fun <reified T : Any> observeSubcollection(
        uid: String,
        subcollection: String
    ): Flow<List<T>> = flow {
        val path = "users/$uid/$subcollection"
        emitAll(
            userDoc(uid).collection(subcollection)
                .snapshots()
                .map { it.toObjects(T::class.java, est) }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    val toLog = fsErr ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeProfile(uid: String): Flow<OfficeProfile?> = flow {
        val path = "users/$uid"
        emitAll(
            userDoc(uid).snapshots()
                .map { snap -> if (snap.exists()) snap.toObject(OfficeProfile::class.java, est) else null }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    val toLog = fsErr ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeEngineers(uid: String): Flow<List<Engineer>> = observeSubcollection(uid, "engineers")
    fun observeAttendance(uid: String): Flow<List<AttendanceRecord>> = observeSubcollection(uid, "attendance")
    fun observeClients(uid: String): Flow<List<Client>> = observeSubcollection(uid, "clients")
    fun observeServices(uid: String): Flow<List<ServiceType>> = observeSubcollection(uid, "services")
    fun observeOrders(uid: String): Flow<List<SurveyOrder>> = observeSubcollection(uid, "orders")
    fun observePayments(uid: String): Flow<List<PaymentRecord>> = observeSubcollection(uid, "payments")
    fun observeExpenses(uid: String): Flow<List<ExpenseRecord>> = observeSubcollection(uid, "expenses")
    fun observeDailyReports(uid: String): Flow<List<DailyReport>> = observeSubcollection(uid, "daily_reports")
    fun observeDocuments(uid: String): Flow<List<OrderDocument>> = observeSubcollection(uid, "documents")
    fun observeSmsLogs(uid: String): Flow<List<SmsLog>> = observeSubcollection(uid, "sms_logs")
    fun observeAuditLogs(uid: String): Flow<List<AuditLog>> = observeSubcollection(uid, "audit_logs")
    fun observeOfficeUsers(uid: String): Flow<List<OfficeUser>> = observeSubcollection(uid, "office_users")

    fun observeOrderHistory(uid: String, orderId: String): Flow<List<OrderHistoryEntry>> = flow {
        val path = "users/$uid/orders/$orderId/history"
        emitAll(
            userDoc(uid).collection("orders").document(orderId).collection("history")
                .snapshots()
                .map { it.toObjects(OrderHistoryEntry::class.java, est) }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    val toLog = fsErr ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun ensureInitialized(displayName: String?): Result<Unit> = runSafe(OperationType.WRITE, "users") {
        val uid = requireUserId()
        val ref = userDoc(uid)
        val snap = ref.get().await()
        if (!snap.exists()) {
            val profile = mapOf(
                "userId" to uid,
                "officeName" to "دفتر مهندسی نقشه‌برداری",
                "managerName" to (displayName?.takeIf { it.isNotBlank() } ?: "مدیر اصلی"),
                "officePhone" to "",
                "officeAddress" to "",
                "activeRole" to OfficeRole.ADMIN.name,
                "smsAutoOnCreate" to true,
                "smsAutoOnStatusChange" to false,
                "smsAutoOnReady" to true,
                "smsAutoOnDelivered" to true,
                "smsTemplateCreated" to "مشتری گرامی، سفارش شما با شماره پرونده [شماره پرونده] در دفتر مهندسی ثبت شد.",
                "smsTemplateStatus" to "مشتری گرامی، وضعیت پرونده شماره [شماره پرونده] به «[وضعیت]» تغییر یافت.",
                "smsTemplateReady" to "مشتری گرامی، کار مربوط به پرونده شماره [شماره پرونده] آماده تحویل می‌باشد. جهت دریافت مدارک و هماهنگی با دفتر مهندسی تماس حاصل فرمایید.",
                "smsTemplateDelivered" to "مشتری گرامی، پرونده شماره [شماره پرونده] تحویل و تسویه گردید. سپاس از اعتماد شما.",
                "lastBackupDateJalali" to "",
                "orderSequence" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            ref.set(profile).await()
        }

        val servicesCol = ref.collection("services")
        val existingServices = servicesCol.limit(1).get().await()
        if (existingServices.isEmpty) {
            val batch = db.batch()
            DEFAULT_SURVEY_SERVICES.forEachIndexed { idx, name ->
                val docRef = servicesCol.document("svc_$idx")
                batch.set(
                    docRef,
                    mapOf(
                        "name" to name.take(120),
                        "defaultFee" to 0L,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
        }
    }

    suspend fun updateProfile(
        officeName: String,
        managerName: String,
        officePhone: String,
        officeAddress: String,
        activeRole: OfficeRole? = null,
        smsAutoOnCreate: Boolean? = null,
        smsAutoOnStatusChange: Boolean? = null,
        smsAutoOnReady: Boolean? = null,
        smsAutoOnDelivered: Boolean? = null,
        smsTemplateCreated: String? = null,
        smsTemplateStatus: String? = null,
        smsTemplateReady: String? = null,
        smsTemplateDelivered: String? = null,
        lastBackupDateJalali: String? = null
    ): Result<Unit> = runSafe(OperationType.UPDATE, "users") {
        val uid = requireUserId()
        val updates = mutableMapOf<String, Any>(
            "officeName" to officeName.trim().take(150).ifEmpty { "دفتر مهندسی نقشه‌برداری" },
            "managerName" to managerName.trim().take(120),
            "officePhone" to officePhone.trim().take(30),
            "officeAddress" to officeAddress.trim().take(400),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        activeRole?.let { updates["activeRole"] = it.name }
        smsAutoOnCreate?.let { updates["smsAutoOnCreate"] = it }
        smsAutoOnStatusChange?.let { updates["smsAutoOnStatusChange"] = it }
        smsAutoOnReady?.let { updates["smsAutoOnReady"] = it }
        smsAutoOnDelivered?.let { updates["smsAutoOnDelivered"] = it }
        smsTemplateCreated?.let { updates["smsTemplateCreated"] = it.take(600) }
        smsTemplateStatus?.let { updates["smsTemplateStatus"] = it.take(600) }
        smsTemplateReady?.let { updates["smsTemplateReady"] = it.take(600) }
        smsTemplateDelivered?.let { updates["smsTemplateDelivered"] = it.take(600) }
        lastBackupDateJalali?.let { updates["lastBackupDateJalali"] = it.take(40) }
        userDoc(uid).update(updates).await()
    }

    suspend fun switchActiveRole(role: OfficeRole): Result<Unit> = runSafe(OperationType.UPDATE, "users") {
        val uid = requireUserId()
        userDoc(uid).update(
            mapOf("activeRole" to role.name, "updatedAt" to FieldValue.serverTimestamp())
        ).await()
    }

    // ---- Audit ----
    suspend fun logAudit(actorName: String, actorRole: String, action: String, entityType: String, summary: String) {
        runCatching {
            val uid = auth.currentUser?.uid ?: return
            userDoc(uid).collection("audit_logs").document().set(
                mapOf(
                    "actorName" to actorName.ifBlank { "کاربر" }.take(120),
                    "actorRole" to actorRole.ifBlank { "ADMIN" }.take(60),
                    "action" to action.take(60),
                    "entityType" to entityType.take(60),
                    "summary" to summary.take(500),
                    "dateJalali" to JalaliDate.nowJalaliDateTime().take(40),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
    }

    // ---- Engineers ----
    suspend fun saveEngineer(engineer: Engineer, actorName: String, actorRole: String): Result<Unit> =
        runSafe(if (engineer.id.isBlank()) OperationType.CREATE else OperationType.UPDATE, "engineers") {
            val uid = requireUserId()
            require(engineer.fullName.isNotBlank()) { "نام مهندس الزامی است" }
            require(engineer.phone.trim().length >= 4) { "شماره تماس معتبر نیست" }
            val col = userDoc(uid).collection("engineers")
            val isNew = engineer.id.isBlank()
            val ref = if (isNew) col.document() else col.document(engineer.id)
            val common = mapOf(
                "fullName" to engineer.fullName.trim().take(120),
                "phone" to engineer.phone.trim().take(30),
                "nationalId" to engineer.nationalId.trim().take(20),
                "specialty" to engineer.specialty.trim().take(150),
                "roleTitle" to engineer.roleTitle.trim().take(120),
                "hireDateJalali" to engineer.hireDateJalali.trim().take(30),
                "status" to EngineerStatus.safeValueOf(engineer.status).name,
                "salary" to engineer.salary.coerceAtLeast(0L),
                "notes" to engineer.notes.trim().take(1000),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (isNew) {
                ref.set(common + ("createdAt" to FieldValue.serverTimestamp())).await()
                logAudit(actorName, actorRole, "ثبت", "مهندس", "افزودن مهندس ${engineer.fullName}")
            } else {
                ref.update(common).await()
                logAudit(actorName, actorRole, "ویرایش", "مهندس", "ویرایش اطلاعات ${engineer.fullName}")
            }
        }

    suspend fun deleteEngineer(engineer: Engineer, actorName: String, actorRole: String): Result<Unit> =
        runSafe(OperationType.DELETE, "engineers/${engineer.id}") {
            val uid = requireUserId()
            userDoc(uid).collection("engineers").document(engineer.id).delete().await()
            logAudit(actorName, actorRole, "حذف", "مهندس", "حذف مهندس ${engineer.fullName}")
        }

    // ---- Attendance ----
    suspend fun saveAttendance(record: AttendanceRecord, actorName: String, actorRole: String): Result<Unit> =
        runSafe(if (record.id.isBlank()) OperationType.CREATE else OperationType.UPDATE, "attendance") {
            val uid = requireUserId()
            val worked = JalaliDate.calculateWorkedMinutes(record.checkInTime, record.checkOutTime)
            val col = userDoc(uid).collection("attendance")
            val isNew = record.id.isBlank()
            val ref = if (isNew) col.document() else col.document(record.id)
            val common = mapOf(
                "engineerId" to record.engineerId.take(128),
                "engineerName" to record.engineerName.trim().take(120),
                "dateJalali" to record.dateJalali.trim().take(30),
                "epochDay" to record.epochDay,
                "checkInTime" to record.checkInTime.trim().take(16),
                "checkOutTime" to record.checkOutTime.trim().take(16),
                "workedMinutes" to worked,
                "status" to AttendanceStatus.safeValueOf(record.status).name,
                "notes" to record.notes.trim().take(500),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (isNew) {
                ref.set(common + ("createdAt" to FieldValue.serverTimestamp())).await()
            } else {
                ref.update(common).await()
            }
            logAudit(actorName, actorRole, "ثبت حضور", "حضور و غیاب", "${record.engineerName} - ${AttendanceStatus.safeValueOf(record.status).label}")
        }

    suspend fun deleteAttendance(id: String): Result<Unit> =
        runSafe(OperationType.DELETE, "attendance/$id") {
            val uid = requireUserId()
            userDoc(uid).collection("attendance").document(id).delete().await()
        }

    // ---- Clients ----
    suspend fun saveClient(client: Client, actorName: String, actorRole: String): Result<String> =
        runSafeWithValue(if (client.id.isBlank()) OperationType.CREATE else OperationType.UPDATE, "clients") {
            val uid = requireUserId()
            require(client.fullName.isNotBlank()) { "نام مشتری الزامی است" }
            require(client.phone.trim().length >= 4) { "شماره تماس مشتری معتبر نیست" }
            val col = userDoc(uid).collection("clients")
            val isNew = client.id.isBlank()
            val ref = if (isNew) col.document() else col.document(client.id)
            val common = mapOf(
                "fullName" to client.fullName.trim().take(120),
                "phone" to client.phone.trim().take(30),
                "nationalId" to client.nationalId.trim().take(20),
                "address" to client.address.trim().take(400),
                "visitDateJalali" to client.visitDateJalali.trim().take(30).ifEmpty { JalaliDate.nowJalaliString() },
                "requestType" to client.requestType.trim().take(150),
                "notes" to client.notes.trim().take(1000),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (isNew) {
                ref.set(common + ("createdAt" to FieldValue.serverTimestamp())).await()
                logAudit(actorName, actorRole, "ثبت", "مشتری", "افزودن مشتری ${client.fullName}")
            } else {
                ref.update(common).await()
                logAudit(actorName, actorRole, "ویرایش", "مشتری", "ویرایش مشتری ${client.fullName}")
            }
            ref.id
        }

    suspend fun deleteClient(client: Client, actorName: String, actorRole: String): Result<Unit> =
        runSafe(OperationType.DELETE, "clients/${client.id}") {
            val uid = requireUserId()
            userDoc(uid).collection("clients").document(client.id).delete().await()
            logAudit(actorName, actorRole, "حذف", "مشتری", "حذف مشتری ${client.fullName}")
        }

    // ---- Services ----
    suspend fun addServiceType(name: String, defaultFee: Long): Result<Unit> =
        runSafe(OperationType.CREATE, "services") {
            val uid = requireUserId()
            require(name.isNotBlank()) { "نام خدمت الزامی است" }
            userDoc(uid).collection("services").document().set(
                mapOf(
                    "name" to name.trim().take(120),
                    "defaultFee" to defaultFee.coerceAtLeast(0L),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    suspend fun deleteServiceType(serviceId: String): Result<Unit> =
        runSafe(OperationType.DELETE, "services/$serviceId") {
            val uid = requireUserId()
            userDoc(uid).collection("services").document(serviceId).delete().await()
        }

    // ---- Orders & 9-Stage Workflow ----
    suspend fun createOrder(order: SurveyOrder, actorName: String, actorRole: String): Result<Pair<String, String>> =
        runSafeWithValue(OperationType.CREATE, "orders") {
            val uid = requireUserId()
            require(order.clientName.isNotBlank()) { "نام مشتری الزامی است" }
            require(order.clientPhone.trim().length >= 4) { "شماره تماس مشتری الزامی است" }
            require(order.serviceType.isNotBlank()) { "نوع خدمات الزامی است" }

            // Atomically increment sequence number for automatic unique file number
            val nextSeq = db.runTransaction { tx ->
                val pRef = userDoc(uid)
                val snap = tx.get(pRef)
                val current = (snap.getLong("orderSequence") ?: 0L) + 1L
                tx.update(pRef, mapOf("orderSequence" to current, "updatedAt" to FieldValue.serverTimestamp()))
                current
            }.await()

            val fileNumber = "${JalaliDate.currentYear()}-${"%03d".format(nextSeq)}"
            val orderDateJalali = order.orderDateJalali.ifBlank { JalaliDate.nowJalaliString() }
            val orderEpochDay = JalaliDate.parseJalaliToEpochDay(orderDateJalali) ?: JalaliDate.todayEpochDay()
            val estEpochDay = if (order.estimatedDeliveryJalali.isNotBlank()) {
                JalaliDate.parseJalaliToEpochDay(order.estimatedDeliveryJalali) ?: (orderEpochDay + 7)
            } else {
                orderEpochDay + 7
            }

            val ref = userDoc(uid).collection("orders").document()
            val payload = mapOf(
                "fileNumber" to fileNumber,
                "clientId" to order.clientId.take(128),
                "clientName" to order.clientName.trim().take(120),
                "clientPhone" to order.clientPhone.trim().take(30),
                "orderDateJalali" to orderDateJalali,
                "orderEpochDay" to orderEpochDay,
                "serviceType" to order.serviceType.trim().take(120),
                "engineerId" to order.engineerId.take(128),
                "engineerName" to order.engineerName.trim().take(120),
                "description" to order.description.trim().take(2000),
                "totalAmount" to order.totalAmount.coerceAtLeast(0L),
                "paidAmount" to 0L,
                "estimatedDeliveryJalali" to order.estimatedDeliveryJalali.ifBlank {
                    JalaliDate.epochDayToJalali(estEpochDay).format()
                },
                "estimatedDeliveryEpochDay" to estEpochDay,
                "actualDeliveryJalali" to "",
                "status" to OrderStatus.REQUESTED.name,
                "lastActorName" to actorName.ifBlank { "مدیر اصلی" }.take(120),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val batch = db.batch()
            batch.set(ref, payload)
            val histRef = ref.collection("history").document()
            batch.set(
                histRef,
                mapOf(
                    "stage" to OrderStatus.REQUESTED.name,
                    "stageLabel" to OrderStatus.REQUESTED.label,
                    "actorName" to actorName.ifBlank { "مدیر اصلی" }.take(120),
                    "dateJalali" to JalaliDate.nowJalaliString(),
                    "timeText" to JalaliDate.nowTimeString(),
                    "note" to "ثبت اولیه سفارش با شماره پرونده $fileNumber",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            logAudit(actorName, actorRole, "ثبت سفارش", "سفارش", "پرونده $fileNumber برای ${order.clientName}")
            ref.id to fileNumber
        }

    suspend fun updateOrderDetails(order: SurveyOrder, actorName: String, actorRole: String): Result<Unit> =
        runSafe(OperationType.UPDATE, "orders/${order.id}") {
            val uid = requireUserId()
            val estEpoch = if (order.estimatedDeliveryJalali.isNotBlank()) {
                JalaliDate.parseJalaliToEpochDay(order.estimatedDeliveryJalali) ?: order.estimatedDeliveryEpochDay
            } else order.estimatedDeliveryEpochDay
            userDoc(uid).collection("orders").document(order.id).update(
                mapOf(
                    "clientName" to order.clientName.trim().take(120),
                    "clientPhone" to order.clientPhone.trim().take(30),
                    "serviceType" to order.serviceType.trim().take(120),
                    "engineerId" to order.engineerId.take(128),
                    "engineerName" to order.engineerName.trim().take(120),
                    "description" to order.description.trim().take(2000),
                    "totalAmount" to order.totalAmount.coerceAtLeast(0L),
                    "estimatedDeliveryJalali" to order.estimatedDeliveryJalali.take(30),
                    "estimatedDeliveryEpochDay" to estEpoch,
                    "lastActorName" to actorName.ifBlank { "مدیر" }.take(120),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            logAudit(actorName, actorRole, "ویرایش سفارش", "سفارش", "ویرایش پرونده ${order.fileNumber}")
        }

    suspend fun changeOrderStatus(
        order: SurveyOrder,
        newStatus: OrderStatus,
        note: String,
        actorName: String,
        actorRole: String
    ): Result<Unit> = runSafe(OperationType.UPDATE, "orders/${order.id}") {
        val uid = requireUserId()
        val ref = userDoc(uid).collection("orders").document(order.id)
        val updates = mutableMapOf<String, Any>(
            "status" to newStatus.name,
            "lastActorName" to actorName.ifBlank { "مدیر" }.take(120),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (newStatus == OrderStatus.DELIVERED || newStatus == OrderStatus.SETTLED) {
            if (order.actualDeliveryJalali.isBlank()) {
                updates["actualDeliveryJalali"] = JalaliDate.nowJalaliString()
            }
        }
        val histRef = ref.collection("history").document()
        val batch = db.batch()
        batch.update(ref, updates)
        batch.set(
            histRef,
            mapOf(
                "stage" to newStatus.name,
                "stageLabel" to newStatus.label,
                "actorName" to actorName.ifBlank { "مدیر" }.take(120),
                "dateJalali" to JalaliDate.nowJalaliString(),
                "timeText" to JalaliDate.nowTimeString(),
                "note" to note.trim().take(500),
                "createdAt" to FieldValue.serverTimestamp()
            )
        )
        batch.commit().await()
        logAudit(actorName, actorRole, "تغییر وضعیت", "سفارش", "پرونده ${order.fileNumber} -> ${newStatus.label}")
    }

    suspend fun deleteOrder(order: SurveyOrder, actorName: String, actorRole: String): Result<Unit> =
        runSafe(OperationType.DELETE, "orders/${order.id}") {
            val uid = requireUserId()
            userDoc(uid).collection("orders").document(order.id).delete().await()
            logAudit(actorName, actorRole, "حذف سفارش", "سفارش", "حذف پرونده ${order.fileNumber}")
        }

    // ---- Payments (with duplicate-payment protection & atomic order balance update) ----
    suspend fun recordPayment(
        order: SurveyOrder,
        amount: Long,
        method: PaymentMethod,
        dateJalali: String,
        referenceCode: String,
        notes: String,
        existingPayments: List<PaymentRecord>,
        actorName: String,
        actorRole: String
    ): Result<Unit> = runSafe(OperationType.CREATE, "payments") {
        val uid = requireUserId()
        require(amount > 0L) { "مبلغ پرداخت باید بزرگتر از صفر باشد" }
        val cleanDate = dateJalali.ifBlank { JalaliDate.nowJalaliString() }
        val epochDay = JalaliDate.parseJalaliToEpochDay(cleanDate) ?: JalaliDate.todayEpochDay()
        val cleanRef = referenceCode.trim()

        // Duplicate payment guard
        if (cleanRef.isNotEmpty() && existingPayments.any {
                it.orderId == order.id && it.referenceCode.equals(cleanRef, ignoreCase = true)
            }
        ) {
            throw IllegalStateException("پرداختی با این کد پیگیری قبلاً برای این پرونده ثبت شده است.")
        }
        val duplicateSame = existingPayments.any {
            it.orderId == order.id && it.amount == amount && it.paymentEpochDay == epochDay && it.method == method.name && cleanRef.isEmpty()
        }
        if (duplicateSame) {
            throw IllegalStateException("پرداخت مشابه با همین مبلغ و تاریخ امروز قبلاً ثبت شده است. در صورت پرداخت مجزا، کد پیگیری وارد کنید.")
        }

        val payRef = userDoc(uid).collection("payments").document()
        val orderRef = userDoc(uid).collection("orders").document(order.id)
        val batch = db.batch()
        batch.set(
            payRef,
            mapOf(
                "orderId" to order.id,
                "fileNumber" to order.fileNumber,
                "clientName" to order.clientName,
                "serviceType" to order.serviceType,
                "engineerId" to order.engineerId,
                "engineerName" to order.engineerName,
                "totalOrderAmount" to order.totalAmount,
                "amount" to amount,
                "method" to method.name,
                "paymentDateJalali" to cleanDate,
                "paymentEpochDay" to epochDay,
                "referenceCode" to cleanRef.take(100),
                "notes" to notes.trim().take(500),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        batch.update(
            orderRef,
            mapOf(
                "paidAmount" to FieldValue.increment(amount),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        batch.commit().await()
        logAudit(actorName, actorRole, "ثبت پرداخت", "مالی", "دریافت $amount تومان برای پرونده ${order.fileNumber}")
    }

    suspend fun deletePayment(payment: PaymentRecord, actorName: String, actorRole: String): Result<Unit> =
        runSafe(OperationType.DELETE, "payments/${payment.id}") {
            val uid = requireUserId()
            val payRef = userDoc(uid).collection("payments").document(payment.id)
            val orderRef = userDoc(uid).collection("orders").document(payment.orderId)
            val orderSnap = orderRef.get().await()
            val batch = db.batch()
            batch.delete(payRef)
            if (orderSnap.exists()) {
                val curPaid = orderSnap.getLong("paidAmount") ?: 0L
                val newPaid = (curPaid - payment.amount).coerceAtLeast(0L)
                batch.update(orderRef, mapOf("paidAmount" to newPaid, "updatedAt" to FieldValue.serverTimestamp()))
            }
            batch.commit().await()
            logAudit(actorName, actorRole, "حذف پرداخت", "مالی", "حذف دریافتی ${payment.amount} تومان - پرونده ${payment.fileNumber}")
        }

    // ---- Expenses ----
    suspend fun saveExpense(expense: ExpenseRecord, actorName: String, actorRole: String): Result<Unit> =
        runSafe(if (expense.id.isBlank()) OperationType.CREATE else OperationType.UPDATE, "expenses") {
            val uid = requireUserId()
            require(expense.amount > 0L) { "مبلغ هزینه باید بزرگتر از صفر باشد" }
            val dateStr = expense.expenseDateJalali.ifBlank { JalaliDate.nowJalaliString() }
            val epochDay = JalaliDate.parseJalaliToEpochDay(dateStr) ?: JalaliDate.todayEpochDay()
            val col = userDoc(uid).collection("expenses")
            val isNew = expense.id.isBlank()
            val ref = if (isNew) col.document() else col.document(expense.id)
            val common = mapOf(
                "category" to ExpenseCategory.safeValueOf(expense.category).name,
                "amount" to expense.amount,
                "expenseDateJalali" to dateStr,
                "expenseEpochDay" to epochDay,
                "description" to expense.description.trim().take(1000),
                "receiptUri" to expense.receiptUri.take(1000),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (isNew) {
                ref.set(common + ("createdAt" to FieldValue.serverTimestamp())).await()
            } else {
                ref.update(common).await()
            }
            logAudit(actorName, actorRole, "ثبت هزینه", "مالی", "${ExpenseCategory.safeValueOf(expense.category).label} - ${expense.amount} تومان")
        }

    suspend fun deleteExpense(expense: ExpenseRecord, actorName: String, actorRole: String): Result<Unit> =
        runSafe(OperationType.DELETE, "expenses/${expense.id}") {
            val uid = requireUserId()
            userDoc(uid).collection("expenses").document(expense.id).delete().await()
            logAudit(actorName, actorRole, "حذف هزینه", "مالی", "${ExpenseCategory.safeValueOf(expense.category).label} - ${expense.amount} تومان")
        }

    // ---- Daily Reports ----
    suspend fun saveDailyReport(report: DailyReport, actorName: String, actorRole: String): Result<Unit> =
        runSafe(OperationType.CREATE, "daily_reports") {
            val uid = requireUserId()
            require(report.engineerName.isNotBlank()) { "نام مهندس الزامی است" }
            require(report.activity.isNotBlank()) { "شرح فعالیت الزامی است" }
            val dateStr = report.reportDateJalali.ifBlank { JalaliDate.nowJalaliString() }
            val epoch = JalaliDate.parseJalaliToEpochDay(dateStr) ?: JalaliDate.todayEpochDay()
            userDoc(uid).collection("daily_reports").document().set(
                mapOf(
                    "reportDateJalali" to dateStr,
                    "reportEpochDay" to epoch,
                    "engineerId" to report.engineerId.take(128),
                    "engineerName" to report.engineerName.trim().take(120),
                    "orderId" to report.orderId.take(128),
                    "fileNumber" to report.fileNumber.take(50),
                    "activity" to report.activity.trim().take(2000),
                    "progressPercent" to report.progressPercent.coerceIn(0L, 100L),
                    "obstacles" to report.obstacles.trim().take(1000),
                    "hoursSpent" to report.hoursSpent.coerceIn(0.0, 24.0),
                    "nextDayActions" to report.nextDayActions.trim().take(1000),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            logAudit(actorName, actorRole, "گزارش روزانه", "گزارش", "${report.engineerName} - ${report.fileNumber}")
        }

    suspend fun deleteDailyReport(id: String): Result<Unit> =
        runSafe(OperationType.DELETE, "daily_reports/$id") {
            val uid = requireUserId()
            userDoc(uid).collection("daily_reports").document(id).delete().await()
        }

    // ---- Documents ----
    suspend fun saveDocument(doc: OrderDocument, actorName: String, actorRole: String): Result<Unit> =
        runSafe(OperationType.CREATE, "documents") {
            val uid = requireUserId()
            require(doc.title.isNotBlank()) { "عنوان سند الزامی است" }
            userDoc(uid).collection("documents").document().set(
                mapOf(
                    "orderId" to doc.orderId.take(128),
                    "fileNumber" to doc.fileNumber.trim().take(50).ifEmpty { "عمومی" },
                    "clientName" to doc.clientName.trim().take(120).ifEmpty { "عمومی" },
                    "title" to doc.title.trim().take(160),
                    "docType" to DocumentType.safeValueOf(doc.docType).name,
                    "fileName" to doc.fileName.trim().take(260).ifEmpty { "document" },
                    "localUri" to doc.localUri.take(1000),
                    "fileSizeBytes" to doc.fileSizeBytes.coerceAtLeast(0L),
                    "notes" to doc.notes.trim().take(500),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            logAudit(actorName, actorRole, "ثبت سند", "اسناد", "${doc.title} (${doc.fileNumber})")
        }

    suspend fun deleteDocument(doc: OrderDocument): Result<Unit> =
        runSafe(OperationType.DELETE, "documents/${doc.id}") {
            val uid = requireUserId()
            userDoc(uid).collection("documents").document(doc.id).delete().await()
        }

    // ---- SMS Logs ----
    suspend fun saveSmsLog(
        recipientName: String,
        recipientPhone: String,
        orderId: String,
        fileNumber: String,
        triggerType: SmsTriggerType,
        message: String,
        status: SmsDeliveryStatus,
        gatewayResponse: String
    ): Result<Unit> = runSafe(OperationType.CREATE, "sms_logs") {
        val uid = requireUserId()
        userDoc(uid).collection("sms_logs").document().set(
            mapOf(
                "recipientName" to recipientName.trim().take(120).ifEmpty { "مشتری" },
                "recipientPhone" to recipientPhone.trim().take(30),
                "orderId" to orderId.take(128),
                "fileNumber" to fileNumber.take(50),
                "triggerType" to triggerType.name,
                "message" to message.trim().take(1000),
                "status" to status.name,
                "gatewayResponse" to gatewayResponse.take(500),
                "dateJalali" to JalaliDate.nowJalaliDateTime().take(40),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    // ---- Office Team Users ----
    suspend fun saveOfficeUser(user: OfficeUser, actorName: String, actorRole: String): Result<Unit> =
        runSafe(if (user.id.isBlank()) OperationType.CREATE else OperationType.UPDATE, "office_users") {
            val uid = requireUserId()
            require(user.fullName.isNotBlank()) { "نام کاربر الزامی است" }
            val col = userDoc(uid).collection("office_users")
            val isNew = user.id.isBlank()
            val ref = if (isNew) col.document() else col.document(user.id)
            val common = mapOf(
                "fullName" to user.fullName.trim().take(120),
                "phone" to user.phone.trim().take(30),
                "role" to OfficeRole.safeValueOf(user.role).name,
                "engineerId" to user.engineerId.take(128),
                "active" to user.active,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (isNew) {
                ref.set(common + ("createdAt" to FieldValue.serverTimestamp())).await()
            } else {
                ref.update(common).await()
            }
            logAudit(actorName, actorRole, "کاربران", "دسترسی", "بروزرسانی کاربر ${user.fullName}")
        }

    suspend fun deleteOfficeUser(id: String): Result<Unit> =
        runSafe(OperationType.DELETE, "office_users/$id") {
            val uid = requireUserId()
            userDoc(uid).collection("office_users").document(id).delete().await()
        }

    // ---- JSON Backup & Restore ----
    suspend fun exportBackupJson(
        engineers: List<Engineer>,
        clients: List<Client>,
        orders: List<SurveyOrder>,
        payments: List<PaymentRecord>,
        expenses: List<ExpenseRecord>,
        attendance: List<AttendanceRecord>,
        reports: List<DailyReport>,
        services: List<ServiceType>
    ): String {
        val root = JSONObject()
        root.put("version", 1)
        root.put("exportedAtJalali", JalaliDate.nowJalaliDateTime())

        root.put("engineers", JSONArray().apply {
            engineers.forEach { e ->
                put(JSONObject().apply {
                    put("fullName", e.fullName); put("phone", e.phone); put("nationalId", e.nationalId)
                    put("specialty", e.specialty); put("roleTitle", e.roleTitle); put("hireDateJalali", e.hireDateJalali)
                    put("status", e.status); put("salary", e.salary); put("notes", e.notes)
                })
            }
        })
        root.put("clients", JSONArray().apply {
            clients.forEach { c ->
                put(JSONObject().apply {
                    put("fullName", c.fullName); put("phone", c.phone); put("nationalId", c.nationalId)
                    put("address", c.address); put("visitDateJalali", c.visitDateJalali)
                    put("requestType", c.requestType); put("notes", c.notes)
                })
            }
        })
        root.put("services", JSONArray().apply {
            services.forEach { s ->
                put(JSONObject().apply { put("name", s.name); put("defaultFee", s.defaultFee) })
            }
        })
        root.put("orders", JSONArray().apply {
            orders.forEach { o ->
                put(JSONObject().apply {
                    put("fileNumber", o.fileNumber); put("clientName", o.clientName); put("clientPhone", o.clientPhone)
                    put("orderDateJalali", o.orderDateJalali); put("orderEpochDay", o.orderEpochDay)
                    put("serviceType", o.serviceType); put("engineerName", o.engineerName)
                    put("description", o.description); put("totalAmount", o.totalAmount); put("paidAmount", o.paidAmount)
                    put("estimatedDeliveryJalali", o.estimatedDeliveryJalali); put("estimatedDeliveryEpochDay", o.estimatedDeliveryEpochDay)
                    put("actualDeliveryJalali", o.actualDeliveryJalali); put("status", o.status)
                })
            }
        })
        root.put("payments", JSONArray().apply {
            payments.forEach { p ->
                put(JSONObject().apply {
                    put("fileNumber", p.fileNumber); put("clientName", p.clientName); put("serviceType", p.serviceType)
                    put("amount", p.amount); put("method", p.method); put("paymentDateJalali", p.paymentDateJalali)
                    put("paymentEpochDay", p.paymentEpochDay); put("referenceCode", p.referenceCode); put("notes", p.notes)
                })
            }
        })
        root.put("expenses", JSONArray().apply {
            expenses.forEach { ex ->
                put(JSONObject().apply {
                    put("category", ex.category); put("amount", ex.amount); put("expenseDateJalali", ex.expenseDateJalali)
                    put("expenseEpochDay", ex.expenseEpochDay); put("description", ex.description)
                })
            }
        })
        root.put("attendance", JSONArray().apply {
            attendance.forEach { a ->
                put(JSONObject().apply {
                    put("engineerId", a.engineerId); put("engineerName", a.engineerName); put("dateJalali", a.dateJalali)
                    put("epochDay", a.epochDay); put("checkInTime", a.checkInTime); put("checkOutTime", a.checkOutTime)
                    put("workedMinutes", a.workedMinutes); put("status", a.status); put("notes", a.notes)
                })
            }
        })
        root.put("daily_reports", JSONArray().apply {
            reports.forEach { r ->
                put(JSONObject().apply {
                    put("reportDateJalali", r.reportDateJalali); put("reportEpochDay", r.reportEpochDay)
                    put("engineerName", r.engineerName); put("fileNumber", r.fileNumber); put("activity", r.activity)
                    put("progressPercent", r.progressPercent); put("obstacles", r.obstacles)
                    put("hoursSpent", r.hoursSpent); put("nextDayActions", r.nextDayActions)
                })
            }
        })

        // Update backup timestamp
        runCatching {
            val uid = requireUserId()
            userDoc(uid).update(
                mapOf("lastBackupDateJalali" to JalaliDate.nowJalaliDateTime(), "updatedAt" to FieldValue.serverTimestamp())
            ).await()
        }
        return root.toString(2)
    }

    suspend fun restoreFromBackupJson(jsonText: String): Result<Int> = runSafeWithValue(OperationType.WRITE, "backup") {
        val uid = requireUserId()
        val root = JSONObject(jsonText)
        var restored = 0
        val uRef = userDoc(uid)

        root.optJSONArray("engineers")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                uRef.collection("engineers").document().set(
                    mapOf(
                        "fullName" to o.optString("fullName").take(120),
                        "phone" to o.optString("phone").take(30),
                        "nationalId" to o.optString("nationalId").take(20),
                        "specialty" to o.optString("specialty").take(150),
                        "roleTitle" to o.optString("roleTitle").take(120),
                        "hireDateJalali" to o.optString("hireDateJalali").take(30),
                        "status" to EngineerStatus.safeValueOf(o.optString("status")).name,
                        "salary" to o.optLong("salary", 0L).coerceAtLeast(0L),
                        "notes" to o.optString("notes").take(1000),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                restored++
            }
        }
        root.optJSONArray("clients")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                uRef.collection("clients").document().set(
                    mapOf(
                        "fullName" to o.optString("fullName").take(120),
                        "phone" to o.optString("phone").take(30),
                        "nationalId" to o.optString("nationalId").take(20),
                        "address" to o.optString("address").take(400),
                        "visitDateJalali" to o.optString("visitDateJalali").take(30),
                        "requestType" to o.optString("requestType").take(150),
                        "notes" to o.optString("notes").take(1000),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                restored++
            }
        }
        root.optJSONArray("expenses")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val amt = o.optLong("amount", 0L)
                if (amt > 0L) {
                    uRef.collection("expenses").document().set(
                        mapOf(
                            "category" to ExpenseCategory.safeValueOf(o.optString("category")).name,
                            "amount" to amt,
                            "expenseDateJalali" to o.optString("expenseDateJalali", JalaliDate.nowJalaliString()),
                            "expenseEpochDay" to o.optLong("expenseEpochDay", JalaliDate.todayEpochDay()),
                            "description" to o.optString("description").take(1000),
                            "receiptUri" to "",
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                    restored++
                }
            }
        }
        logAudit("مدیر اصلی", "ADMIN", "بازیابی", "پشتیبان", "بازیابی $restored رکورد از فایل پشتیبان")
        restored
    }

    private suspend fun runSafe(
        op: OperationType,
        path: String,
        block: suspend () -> Unit
    ): Result<Unit> = runSafeWithValue(op, path, block)

    private suspend fun <T> runSafeWithValue(
        op: OperationType,
        path: String,
        block: suspend () -> T
    ): Result<T> = try {
        Result.success(block())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, op, path)
        Result.failure(e)
    }
}
