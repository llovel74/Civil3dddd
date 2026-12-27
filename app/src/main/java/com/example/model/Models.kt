package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class OfficeRole(val label: String, val description: String) {
    ADMIN("مدیر اصلی", "دسترسی کامل به تمام بخش‌ها، مالی، کاربران و تنظیمات"),
    ENGINEER("مهندس", "مشاهده سفارش‌های ارجاع‌شده، گزارش روزانه و تغییر وضعیت مجاز"),
    RECEPTION("مسئول پذیرش و حسابداری", "ثبت مشتری، سفارش، پرداخت، هزینه‌ها و تحویل");

    companion object {
        fun safeValueOf(raw: String?): OfficeRole =
            entries.firstOrNull { it.name == raw } ?: ADMIN
    }
}

enum class EngineerStatus(val label: String) {
    ACTIVE("فعال"),
    ON_LEAVE("مرخصی"),
    INACTIVE("غیرفعال");

    companion object {
        fun safeValueOf(raw: String?): EngineerStatus =
            entries.firstOrNull { it.name == raw } ?: ACTIVE
    }
}

enum class AttendanceStatus(val label: String) {
    PRESENT("حاضر"),
    LATE("تأخیر"),
    MISSION("مأموریت"),
    LEAVE("مرخصی"),
    ABSENT("غایب");

    companion object {
        fun safeValueOf(raw: String?): AttendanceStatus =
            entries.firstOrNull { it.name == raw } ?: PRESENT
    }
}

enum class OrderStatus(val stepNumber: Int, val label: String, val isTerminal: Boolean = false) {
    REQUESTED(1, "ثبت درخواست مشتری"),
    ACCEPTED(2, "بررسی و پذیرش سفارش"),
    ASSIGNED(3, "ارجاع به مهندس"),
    STARTED(4, "شروع عملیات"),
    IN_PROGRESS(5, "در حال انجام"),
    FINAL_REVIEW(6, "بررسی و تأیید نهایی"),
    READY_FOR_DELIVERY(7, "آماده تحویل"),
    DELIVERED(8, "تحویل به مشتری"),
    SETTLED(9, "تسویه حساب و بستن پرونده", true);

    fun next(): OrderStatus? {
        val idx = entries.indexOf(this)
        return if (idx in 0 until entries.lastIndex) entries[idx + 1] else null
    }

    companion object {
        fun safeValueOf(raw: String?): OrderStatus =
            entries.firstOrNull { it.name == raw } ?: REQUESTED
    }
}

enum class PaymentMethod(val label: String) {
    CASH("نقدی"),
    POS("کارت‌خوان"),
    BANK_TRANSFER("انتقال بانکی");

    companion object {
        fun safeValueOf(raw: String?): PaymentMethod =
            entries.firstOrNull { it.name == raw } ?: POS
    }
}

enum class ExpenseCategory(val label: String) {
    RENT("اجاره دفتر"),
    ELECTRICITY("قبض برق"),
    WATER("قبض آب"),
    GAS("قبض گاز"),
    INTERNET_PHONE("اینترنت و تلفن"),
    SALARY("حقوق پرسنل"),
    SUPPLIES("خرید لوازم اداری"),
    MAINTENANCE("تعمیرات و نگهداری تجهیزات"),
    TRANSPORT("هزینه ایاب‌وذهاب"),
    OTHER("سایر هزینه‌ها");

    companion object {
        fun safeValueOf(raw: String?): ExpenseCategory =
            entries.firstOrNull { it.name == raw } ?: OTHER
    }
}

enum class DocumentType(val label: String, val extensionHint: String) {
    PDF("فایل PDF", "pdf"),
    MAP_IMAGE("تصویر نقشه", "jpg/png"),
    DWG("فایل DWG", "dwg"),
    UTM_COORD("مختصات و UTM", "txt/csv"),
    KMZ_KML("فایل KMZ / KML", "kmz/kml"),
    CLIENT_DOC("اسناد مشتری", "pdf/img"),
    PAYMENT_RECEIPT("رسید پرداخت", "jpg/pdf");

    companion object {
        fun safeValueOf(raw: String?): DocumentType =
            entries.firstOrNull { it.name == raw } ?: PDF
    }
}

enum class SmsTriggerType(val label: String) {
    ORDER_CREATED("ثبت سفارش"),
    STATUS_CHANGED("تغییر وضعیت"),
    READY("آماده تحویل"),
    DELIVERED("تحویل / تسویه"),
    MANUAL("ارسال دستی");

    companion object {
        fun safeValueOf(raw: String?): SmsTriggerType =
            entries.firstOrNull { it.name == raw } ?: MANUAL
    }
}

enum class SmsDeliveryStatus(val label: String) {
    SENT("موفق"),
    FAILED("ناموفق"),
    NOT_CONFIGURED("درگاه تنظیم نشده");

    companion object {
        fun safeValueOf(raw: String?): SmsDeliveryStatus =
            entries.firstOrNull { it.name == raw } ?: NOT_CONFIGURED
    }
}

@Keep
@IgnoreExtraProperties
data class OfficeProfile(
    val userId: String = "",
    val officeName: String = "دفتر مهندسی نقشه‌برداری",
    val managerName: String = "مدیر اصلی",
    val officePhone: String = "",
    val officeAddress: String = "",
    val activeRole: String = OfficeRole.ADMIN.name,
    val smsAutoOnCreate: Boolean = true,
    val smsAutoOnStatusChange: Boolean = false,
    val smsAutoOnReady: Boolean = true,
    val smsAutoOnDelivered: Boolean = true,
    val smsTemplateCreated: String = "مشتری گرامی، سفارش شما با شماره پرونده [شماره پرونده] در دفتر مهندسی ثبت شد.",
    val smsTemplateStatus: String = "مشتری گرامی، وضعیت پرونده شماره [شماره پرونده] به «[وضعیت]» تغییر یافت.",
    val smsTemplateReady: String = "مشتری گرامی، کار مربوط به پرونده شماره [شماره پرونده] آماده تحویل می‌باشد. جهت دریافت مدارک و هماهنگی با دفتر مهندسی تماس حاصل فرمایید.",
    val smsTemplateDelivered: String = "مشتری گرامی، پرونده شماره [شماره پرونده] تحویل و تسویه گردید. سپاس از اعتماد شما.",
    val lastBackupDateJalali: String = "",
    val orderSequence: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Engineer(
    @DocumentId val id: String = "",
    val fullName: String = "",
    val phone: String = "",
    val nationalId: String = "",
    val specialty: String = "",
    val roleTitle: String = "",
    val hireDateJalali: String = "",
    val status: String = EngineerStatus.ACTIVE.name,
    val salary: Long = 0L,
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AttendanceRecord(
    @DocumentId val id: String = "",
    val engineerId: String = "",
    val engineerName: String = "",
    val dateJalali: String = "",
    val epochDay: Long = 0L,
    val checkInTime: String = "",
    val checkOutTime: String = "",
    val workedMinutes: Long = 0L,
    val status: String = AttendanceStatus.PRESENT.name,
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Client(
    @DocumentId val id: String = "",
    val fullName: String = "",
    val phone: String = "",
    val nationalId: String = "",
    val address: String = "",
    val visitDateJalali: String = "",
    val requestType: String = "",
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ServiceType(
    @DocumentId val id: String = "",
    val name: String = "",
    val defaultFee: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SurveyOrder(
    @DocumentId val id: String = "",
    val fileNumber: String = "",
    val clientId: String = "",
    val clientName: String = "",
    val clientPhone: String = "",
    val orderDateJalali: String = "",
    val orderEpochDay: Long = 0L,
    val serviceType: String = "",
    val engineerId: String = "",
    val engineerName: String = "",
    val description: String = "",
    val totalAmount: Long = 0L,
    val paidAmount: Long = 0L,
    val estimatedDeliveryJalali: String = "",
    val estimatedDeliveryEpochDay: Long = 0L,
    val actualDeliveryJalali: String = "",
    val status: String = OrderStatus.REQUESTED.name,
    val lastActorName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val remainingAmount: Long get() = (totalAmount - paidAmount).coerceAtLeast(0L)
    val orderStatus: OrderStatus get() = OrderStatus.safeValueOf(status)
}

@Keep
@IgnoreExtraProperties
data class OrderHistoryEntry(
    @DocumentId val id: String = "",
    val stage: String = "",
    val stageLabel: String = "",
    val actorName: String = "",
    val dateJalali: String = "",
    val timeText: String = "",
    val note: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PaymentRecord(
    @DocumentId val id: String = "",
    val orderId: String = "",
    val fileNumber: String = "",
    val clientName: String = "",
    val serviceType: String = "",
    val engineerId: String = "",
    val engineerName: String = "",
    val totalOrderAmount: Long = 0L,
    val amount: Long = 0L,
    val method: String = PaymentMethod.POS.name,
    val paymentDateJalali: String = "",
    val paymentEpochDay: Long = 0L,
    val referenceCode: String = "",
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ExpenseRecord(
    @DocumentId val id: String = "",
    val category: String = ExpenseCategory.OTHER.name,
    val amount: Long = 0L,
    val expenseDateJalali: String = "",
    val expenseEpochDay: Long = 0L,
    val description: String = "",
    val receiptUri: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DailyReport(
    @DocumentId val id: String = "",
    val reportDateJalali: String = "",
    val reportEpochDay: Long = 0L,
    val engineerId: String = "",
    val engineerName: String = "",
    val orderId: String = "",
    val fileNumber: String = "",
    val activity: String = "",
    val progressPercent: Long = 0L,
    val obstacles: String = "",
    val hoursSpent: Double = 0.0,
    val nextDayActions: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class OrderDocument(
    @DocumentId val id: String = "",
    val orderId: String = "",
    val fileNumber: String = "",
    val clientName: String = "",
    val title: String = "",
    val docType: String = DocumentType.PDF.name,
    val fileName: String = "",
    val localUri: String = "",
    val fileSizeBytes: Long = 0L,
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SmsLog(
    @DocumentId val id: String = "",
    val recipientName: String = "",
    val recipientPhone: String = "",
    val orderId: String = "",
    val fileNumber: String = "",
    val triggerType: String = SmsTriggerType.MANUAL.name,
    val message: String = "",
    val status: String = SmsDeliveryStatus.NOT_CONFIGURED.name,
    val gatewayResponse: String = "",
    val dateJalali: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AuditLog(
    @DocumentId val id: String = "",
    val actorName: String = "",
    val actorRole: String = "",
    val action: String = "",
    val entityType: String = "",
    val summary: String = "",
    val dateJalali: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class OfficeUser(
    @DocumentId val id: String = "",
    val fullName: String = "",
    val phone: String = "",
    val role: String = OfficeRole.ENGINEER.name,
    val engineerId: String = "",
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

val DEFAULT_SURVEY_SERVICES = listOf(
    "تهیه نقشه UTM",
    "امور ثبتی و اسناد",
    "ثبت ادعا",
    "سامانه سیامک",
    "امور نظام مهندسی",
    "تفکیک و افراز",
    "جانمایی پلاک ثبتی",
    "برداشت زمینی و توپوگرافی",
    "پیاده‌سازی و میخ‌کوبی",
    "نقشه‌برداری ساختمانی",
    "تهیه نقشه‌های اجرایی",
    "سایر خدمات نقشه‌برداری"
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
