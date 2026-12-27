package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.model.ExpenseCategory
import com.example.model.ExpenseRecord
import com.example.model.PaymentMethod
import com.example.model.PaymentRecord
import com.example.model.SurveyOrder
import java.io.File
import java.io.FileOutputStream

object ReportExporter {

    private fun exportDir(context: Context): File =
        File(context.cacheDir, "exports").apply { mkdirs() }

    fun shareFile(context: Context, file: File, mimeType: String, title: String) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, title))
    }

    fun exportFinancialCsv(
        context: Context,
        officeName: String,
        payments: List<PaymentRecord>,
        expenses: List<ExpenseRecord>,
        orders: List<SurveyOrder>
    ): File {
        val file = File(exportDir(context), "financial_report_${JalaliDate.todayEpochDay()}.csv")
        val sb = StringBuilder()
        // UTF-8 BOM so Microsoft Excel renders Persian RTL text properly
        sb.append('\uFEFF')
        sb.appendLine("گزارش مالی دفتر,$officeName,تاریخ,${JalaliDate.nowJalaliString()}")
        sb.appendLine()
        sb.appendLine("=== دریافتی‌های واقعی (درآمد) ===")
        sb.appendLine("شماره پرونده,نام مشتری,نوع خدمات,مهندس,روش پرداخت,مبلغ دریافتی (تومان),تاریخ,کد پیگیری")
        for (p in payments) {
            sb.appendLine(
                "${p.fileNumber},\"${p.clientName}\",\"${p.serviceType}\",\"${p.engineerName}\"," +
                    "${PaymentMethod.safeValueOf(p.method).label},${p.amount},${p.paymentDateJalali},\"${p.referenceCode}\""
            )
        }
        sb.appendLine()
        sb.appendLine("=== هزینه‌های دفتر ===")
        sb.appendLine("دسته‌بندی,مبلغ (تومان),تاریخ,توضیحات")
        for (e in expenses) {
            sb.appendLine(
                "\"${ExpenseCategory.safeValueOf(e.category).label}\",${e.amount},${e.expenseDateJalali},\"${e.description}\""
            )
        }
        sb.appendLine()
        sb.appendLine("=== مطالبات مشتریان ===")
        sb.appendLine("شماره پرونده,نام مشتری,نوع خدمات,مبلغ کل قرارداد,پرداخت‌شده,مانده حساب")
        for (o in orders.filter { it.remainingAmount > 0L }) {
            sb.appendLine(
                "${o.fileNumber},\"${o.clientName}\",\"${o.serviceType}\",${o.totalAmount},${o.paidAmount},${o.remainingAmount}"
            )
        }
        file.writeText(sb.toString(), Charsets.UTF_8)
        return file
    }

    fun exportFinancialPdf(
        context: Context,
        officeName: String,
        totalContract: Long,
        totalReceived: Long,
        totalExpenses: Long,
        netProfit: Long,
        totalReceivables: Long,
        orders: List<SurveyOrder>,
        payments: List<PaymentRecord>,
        expenses: List<ExpenseRecord>
    ): File {
        val file = File(exportDir(context), "management_report_${JalaliDate.todayEpochDay()}.pdf")
        val pdf = PdfDocument()
        val typeface = ResourcesCompat.getFont(context, R.font.vazirmatn) ?: Typeface.DEFAULT

        val pageWidth = 595
        val pageHeight = 842
        val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
        val page = pdf.startPage(pageInfo)
        val canvas = page.canvas

        val headerPaint = Paint().apply { color = Color.parseColor("#0B1F3A") }
        canvas.drawRect(0f, 0f, pageWidth.toFloat(), 90f, headerPaint)

        val titlePaint = Paint().apply {
            color = Color.WHITE
            textSize = 18f
            this.typeface = Typeface.create(typeface, Typeface.BOLD)
            isAntiAlias = true
            textAlign = Paint.Align.RIGHT
        }
        canvas.drawText(officeName, pageWidth - 28f, 40f, titlePaint)

        val subPaint = Paint().apply {
            color = Color.parseColor("#A7F3D0")
            textSize = 12f
            this.typeface = typeface
            isAntiAlias = true
            textAlign = Paint.Align.RIGHT
        }
        canvas.drawText("گزارش جامع مدیریتی و سود و زیان  |  تاریخ: ${JalaliDate.nowJalali().formatPersian()}", pageWidth - 28f, 68f, subPaint)

        val bodyBold = Paint().apply {
            color = Color.parseColor("#0B1F3A")
            textSize = 13f
            this.typeface = Typeface.create(typeface, Typeface.BOLD)
            isAntiAlias = true
            textAlign = Paint.Align.RIGHT
        }
        val bodyPaint = Paint().apply {
            color = Color.parseColor("#1E293B")
            textSize = 11f
            this.typeface = typeface
            isAntiAlias = true
            textAlign = Paint.Align.RIGHT
        }
        val linePaint = Paint().apply {
            color = Color.parseColor("#CBD5E1")
            strokeWidth = 1f
        }
        val boxPaint = Paint().apply {
            color = Color.parseColor("#F1F5F9")
        }

        var y = 120f
        canvas.drawRoundRect(28f, y - 16f, pageWidth - 28f, y + 104f, 10f, 10f, boxPaint)
        canvas.drawText("خلاصه وضعیت مالی (تفکیک‌شده)", pageWidth - 40f, y + 6f, bodyBold)
        y += 28f
        canvas.drawText("مجموع مبالغ قراردادها: ${formatToman(totalContract)}", pageWidth - 40f, y, bodyPaint)
        canvas.drawText("دریافتی واقعی: ${formatToman(totalReceived)}", 260f, y, bodyPaint)
        y += 22f
        canvas.drawText("مجموع هزینه‌ها: ${formatToman(totalExpenses)}", pageWidth - 40f, y, bodyPaint)
        canvas.drawText("مانده مطالبات: ${formatToman(totalReceivables)}", 260f, y, bodyPaint)
        y += 26f
        val profitPaint = Paint(bodyBold).apply {
            color = if (netProfit >= 0) Color.parseColor("#065F46") else Color.parseColor("#DC2626")
        }
        canvas.drawText("سود خالص واقعی دفتر: ${formatToman(netProfit)}", pageWidth - 40f, y, profitPaint)

        y += 46f
        canvas.drawText("آخرین دریافتی‌های ثبت‌شده (${toPersianDigits(payments.size.toString())} مورد)", pageWidth - 28f, y, bodyBold)
        y += 10f
        canvas.drawLine(28f, y, pageWidth - 28f, y, linePaint)
        y += 18f
        payments.take(10).forEach { p ->
            canvas.drawText(
                "${p.fileNumber}  |  ${p.clientName}  |  ${formatToman(p.amount)}  |  ${p.paymentDateJalali}",
                pageWidth - 28f, y, bodyPaint
            )
            y += 18f
        }

        y += 18f
        canvas.drawText("آخرین هزینه‌های دفتر (${toPersianDigits(expenses.size.toString())} مورد)", pageWidth - 28f, y, bodyBold)
        y += 10f
        canvas.drawLine(28f, y, pageWidth - 28f, y, linePaint)
        y += 18f
        expenses.take(10).forEach { e ->
            canvas.drawText(
                "${ExpenseCategory.safeValueOf(e.category).label}  |  ${formatToman(e.amount)}  |  ${e.expenseDateJalali}",
                pageWidth - 28f, y, bodyPaint
            )
            y += 18f
        }

        y += 18f
        val openOrders = orders.filter { it.remainingAmount > 0L }
        canvas.drawText("سفارش‌های دارای مانده حساب (${toPersianDigits(openOrders.size.toString())} پرونده)", pageWidth - 28f, y, bodyBold)
        y += 10f
        canvas.drawLine(28f, y, pageWidth - 28f, y, linePaint)
        y += 18f
        openOrders.take(10).forEach { o ->
            if (y < pageHeight - 40f) {
                canvas.drawText(
                    "${o.fileNumber}  |  ${o.clientName}  |  مانده: ${formatToman(o.remainingAmount)}",
                    pageWidth - 28f, y, bodyPaint
                )
                y += 18f
            }
        }

        pdf.finishPage(page)
        FileOutputStream(file).use { pdf.writeTo(it) }
        pdf.close()
        return file
    }
}
