package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.TrendingDown
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.model.ExpenseCategory
import com.example.model.ExpenseRecord
import com.example.model.PaymentMethod
import com.example.model.PaymentRecord
import com.example.model.SurveyOrder
import com.example.ui.DashboardMetrics
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.EmptyStateView
import com.example.ui.components.FinancialComparisonChart
import com.example.ui.components.HorizontalBarChart
import com.example.ui.components.JalaliDateField
import com.example.ui.components.KpiCard
import com.example.ui.components.LabeledDropdown
import com.example.ui.components.OfficeCard
import com.example.ui.components.StatusPill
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
import com.example.util.ReportExporter
import com.example.util.formatCompactToman
import com.example.util.formatToman
import com.example.util.toEnglishDigits
import com.example.util.toPersianDigits

@Composable
fun AccountingScreen(
    officeName: String,
    metrics: DashboardMetrics,
    orders: List<SurveyOrder>,
    payments: List<PaymentRecord>,
    expenses: List<ExpenseRecord>,
    onRecordPayment: (SurveyOrder, Long, PaymentMethod, String, String, String) -> Unit,
    onDeletePayment: (PaymentRecord) -> Unit,
    onSaveExpense: (ExpenseRecord) -> Unit,
    onDeleteExpense: (ExpenseRecord) -> Unit,
    onNotify: (String) -> Unit
) {
    val context = LocalContext.current
    var tabIndex by remember { mutableIntStateOf(0) }
    var showAddPayment by remember { mutableStateOf(false) }
    var showAddExpense by remember { mutableStateOf(false) }
    var deletePayTarget by remember { mutableStateOf<PaymentRecord?>(null) }
    var deleteExpTarget by remember { mutableStateOf<ExpenseRecord?>(null) }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            PrimaryTabRow(selectedTabIndex = tabIndex, containerColor = Color.White) {
                Tab(selected = tabIndex == 0, onClick = { tabIndex = 0 }, text = { Text("درآمدها") })
                Tab(selected = tabIndex == 1, onClick = { tabIndex = 1 }, text = { Text("هزینه‌ها") })
                Tab(selected = tabIndex == 2, onClick = { tabIndex = 2 }, text = { Text("سود و زیان") })
            }

            when (tabIndex) {
                0 -> {
                    if (payments.isEmpty()) {
                        EmptyStateView(
                            icon = Icons.Filled.AccountBalanceWallet,
                            title = "هنوز دریافتی ثبت نشده است",
                            description = "برای ثبت پرداخت‌های مشتریان، دکمه «ثبت دریافتی» را لمس کنید."
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 92.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            item {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    KpiCard("دریافتی امروز", formatCompactToman(metrics.revenueToday), Icons.Filled.TrendingUp, EmeraldSecondary, EmeraldContainer, modifier = Modifier.weight(1f))
                                    KpiCard("دریافتی ماه", formatCompactToman(metrics.revenueMonth), Icons.Filled.AccountBalanceWallet, InfoBlue, InfoBlueContainer, modifier = Modifier.weight(1f))
                                }
                            }
                            items(payments.sortedByDescending { it.createdAt?.seconds ?: 0L }, key = { it.id }) { p ->
                                OfficeCard(modifier = Modifier.fillMaxWidth()) {
                                    Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                "${p.clientName}  •  پرونده ${toPersianDigits(p.fileNumber)}",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                "${p.serviceType}  |  ${PaymentMethod.safeValueOf(p.method).label}  |  ${toPersianDigits(p.paymentDateJalali)}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            if (p.referenceCode.isNotBlank()) {
                                                Text("کد پیگیری: ${toPersianDigits(p.referenceCode)}", style = MaterialTheme.typography.labelSmall)
                                            }
                                        }
                                        Column(horizontalAlignment = Alignment.End) {
                                            Text(formatToman(p.amount), style = MaterialTheme.typography.titleSmall, color = EmeraldSecondary, fontWeight = FontWeight.Bold)
                                            IconButton(onClick = { deletePayTarget = p }) {
                                                Icon(Icons.Filled.Delete, contentDescription = "حذف دریافتی", tint = CrimsonError, modifier = Modifier.size(18.dp))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                1 -> {
                    if (expenses.isEmpty()) {
                        EmptyStateView(
                            icon = Icons.Filled.TrendingDown,
                            title = "هنوز هزینه‌ای ثبت نشده است",
                            description = "هزینه‌های جاری دفتر (اجاره، قبوض، حقوق، تعمیرات...) را اینجا ثبت کنید."
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 92.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            item {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    KpiCard("هزینه هفتگی", formatCompactToman(metrics.expensesWeek), Icons.Filled.TrendingDown, CrimsonError, CrimsonContainer, modifier = Modifier.weight(1f))
                                    KpiCard("هزینه ماه جاری", formatCompactToman(metrics.expensesMonth), Icons.Filled.TrendingDown, CrimsonError, CrimsonContainer, modifier = Modifier.weight(1f))
                                }
                            }
                            items(expenses.sortedByDescending { it.createdAt?.seconds ?: 0L }, key = { it.id }) { ex ->
                                OfficeCard(modifier = Modifier.fillMaxWidth()) {
                                    Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(ExpenseCategory.safeValueOf(ex.category).label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                            Text(toPersianDigits(ex.expenseDateJalali), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            if (ex.description.isNotBlank()) {
                                                Text(ex.description, style = MaterialTheme.typography.labelSmall)
                                            }
                                            if (ex.receiptUri.isNotBlank()) {
                                                StatusPill("تصویر فاکتور پیوست شده", NavyLightContainer, NavyPrimary, modifier = Modifier.padding(top = 4.dp))
                                            }
                                        }
                                        Column(horizontalAlignment = Alignment.End) {
                                            Text(formatToman(ex.amount), style = MaterialTheme.typography.titleSmall, color = CrimsonError, fontWeight = FontWeight.Bold)
                                            IconButton(onClick = { deleteExpTarget = ex }) {
                                                Icon(Icons.Filled.Delete, contentDescription = "حذف هزینه", tint = CrimsonError, modifier = Modifier.size(18.dp))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                2 -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item {
                            OfficeCard(containerColor = NavyPrimary, modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("گزارش سود و زیان واقعی دفتر", style = MaterialTheme.typography.titleMedium, color = Color.White, fontWeight = FontWeight.Bold)
                                    Text("مبالغ دریافتی واقعی از مبالغ کل قرارداد تفکیک شده‌اند.", style = MaterialTheme.typography.labelSmall, color = Color(0xFFA7F3D0))
                                    HorizontalDivider(color = Color.White.copy(alpha = 0.2f))
                                    ProfitRow("مجموع کل قراردادها", formatToman(metrics.totalContractAllTime), Color.White)
                                    ProfitRow("مجموع دریافتی واقعی (درآمد)", formatToman(metrics.totalReceivedAllTime), Color(0xFF6EE7B7))
                                    ProfitRow("مانده مطالبات از مشتریان", formatToman(metrics.totalReceivables), Color(0xFFFDE68A))
                                    ProfitRow("مجموع هزینه‌های دفتر", formatToman(metrics.totalExpensesAllTime), Color(0xFFFCA5A5))
                                    HorizontalDivider(color = Color.White.copy(alpha = 0.2f))
                                    ProfitRow(
                                        "سود خالص واقعی",
                                        formatToman(metrics.netProfitAllTime),
                                        if (metrics.netProfitAllTime >= 0) Color(0xFF34D399) else Color(0xFFF87171),
                                        bold = true
                                    )
                                }
                            }
                        }
                        item {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Button(
                                    onClick = {
                                        runCatching {
                                            val f = ReportExporter.exportFinancialPdf(
                                                context, officeName, metrics.totalContractAllTime,
                                                metrics.totalReceivedAllTime, metrics.totalExpensesAllTime,
                                                metrics.netProfitAllTime, metrics.totalReceivables,
                                                orders, payments, expenses
                                            )
                                            ReportExporter.shareFile(context, f, "application/pdf", "اشتراک‌گذاری گزارش PDF")
                                        }.onFailure { onNotify("خطا در تولید فایل PDF") }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary),
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("خروجی PDF")
                                }
                                OutlinedButton(
                                    onClick = {
                                        runCatching {
                                            val f = ReportExporter.exportFinancialCsv(context, officeName, payments, expenses, orders)
                                            ReportExporter.shareFile(context, f, "text/csv", "اشتراک‌گذاری گزارش Excel")
                                        }.onFailure { onNotify("خطا در تولید فایل اکسل") }
                                    },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(Icons.Filled.Download, contentDescription = null, tint = EmeraldSecondary, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("خروجی Excel", color = EmeraldSecondary)
                                }
                            }
                        }
                        item {
                            OfficeCard(modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Text("مقایسه ماه جاری با ماه گذشته", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = NavyPrimary)
                                    Spacer(modifier = Modifier.height(10.dp))
                                    FinancialComparisonChart(metrics.revenuePrevMonth, metrics.revenueMonth, metrics.expensesMonth)
                                }
                            }
                        }
                        item {
                            OfficeCard(modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Text("درآمد به تفکیک نوع خدمات", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = NavyPrimary)
                                    Spacer(modifier = Modifier.height(10.dp))
                                    HorizontalBarChart(metrics.revenueByService, EmeraldSecondary)
                                }
                            }
                        }
                        item {
                            OfficeCard(modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Text("درآمد به تفکیک مهندس", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = NavyPrimary)
                                    Spacer(modifier = Modifier.height(10.dp))
                                    HorizontalBarChart(metrics.revenueByEngineer, NavyPrimary)
                                }
                            }
                        }
                        item {
                            OfficeCard(modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text("درآمد و هزینه سال جاری", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = NavyPrimary)
                                    Text("درآمد سالانه: ${formatToman(metrics.revenueYear)}", style = MaterialTheme.typography.bodyMedium, color = EmeraldSecondary)
                                    Text("هزینه سالانه: ${formatToman(metrics.expensesYear)}", style = MaterialTheme.typography.bodyMedium, color = CrimsonError)
                                    Text("سود خالص سال جاری: ${formatToman(metrics.revenueYear - metrics.expensesYear)}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                        item { Spacer(modifier = Modifier.height(72.dp)) }
                    }
                }
            }
        }

        if (tabIndex == 0 || tabIndex == 1) {
            FloatingActionButton(
                onClick = { if (tabIndex == 0) showAddPayment = true else showAddExpense = true },
                containerColor = if (tabIndex == 0) EmeraldSecondary else CrimsonError,
                contentColor = Color.White,
                modifier = Modifier.align(Alignment.BottomStart).padding(18.dp)
            ) {
                Row(modifier = Modifier.padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Add, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (tabIndex == 0) "ثبت دریافتی" else "ثبت هزینه", fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    if (showAddPayment) {
        if (orders.isEmpty()) {
            AlertDialog(
                onDismissRequest = { showAddPayment = false },
                title = { Text("سفارشی موجود نیست") },
                text = { Text("برای ثبت دریافتی، ابتدا حداقل یک سفارش در بخش سفارش‌ها ثبت کنید.") },
                confirmButton = { TextButton(onClick = { showAddPayment = false }) { Text("باشه") } }
            )
        } else {
            var selectedIdx by remember { mutableIntStateOf(0) }
            var amountText by remember { mutableStateOf("") }
            var method by remember { mutableStateOf(PaymentMethod.POS) }
            var dateJalali by remember { mutableStateOf(JalaliDate.nowJalaliString()) }
            var refCode by remember { mutableStateOf("") }
            var notes by remember { mutableStateOf("") }

            val selOrder = orders[selectedIdx.coerceIn(0, orders.lastIndex)]
            AlertDialog(
                onDismissRequest = { showAddPayment = false },
                title = { Text("ثبت دریافتی جدید", fontWeight = FontWeight.Bold) },
                text = {
                    Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        LabeledDropdown(
                            label = "پرونده / سفارش",
                            selectedText = "${selOrder.fileNumber} - ${selOrder.clientName}",
                            options = orders.map { "${it.fileNumber} - ${it.clientName} (مانده: ${formatCompactToman(it.remainingAmount)})" },
                            onSelected = { idx, _ -> selectedIdx = idx }
                        )
                        OutlinedTextField(value = amountText, onValueChange = { amountText = it }, label = { Text("مبلغ دریافتی (تومان) *") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.fillMaxWidth())
                        LabeledDropdown("روش پرداخت", method.label, PaymentMethod.entries.map { it.label }, { i, _ -> method = PaymentMethod.entries[i] })
                        JalaliDateField("تاریخ دریافت", dateJalali) { dateJalali = it }
                        OutlinedTextField(value = refCode, onValueChange = { refCode = it }, label = { Text("کد پیگیری (جلوگیری از ثبت تکراری)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("توضیحات") }, modifier = Modifier.fillMaxWidth())
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            val amt = toEnglishDigits(amountText).filter { it.isDigit() }.toLongOrNull() ?: 0L
                            if (amt > 0L) {
                                onRecordPayment(selOrder, amt, method, toEnglishDigits(dateJalali), refCode.trim(), notes.trim())
                                showAddPayment = false
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldSecondary)
                    ) { Text("ثبت") }
                },
                dismissButton = { TextButton(onClick = { showAddPayment = false }) { Text("انصراف") } }
            )
        }
    }

    if (showAddExpense) {
        var category by remember { mutableStateOf(ExpenseCategory.RENT) }
        var amountText by remember { mutableStateOf("") }
        var dateJalali by remember { mutableStateOf(JalaliDate.nowJalaliString()) }
        var desc by remember { mutableStateOf("") }
        var receiptUri by remember { mutableStateOf<Uri?>(null) }
        val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
            if (uri != null) receiptUri = uri
        }
        AlertDialog(
            onDismissRequest = { showAddExpense = false },
            title = { Text("ثبت هزینه جدید دفتر", fontWeight = FontWeight.Bold) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    LabeledDropdown("دسته‌بندی هزینه", category.label, ExpenseCategory.entries.map { it.label }, { i, _ -> category = ExpenseCategory.entries[i] })
                    OutlinedTextField(value = amountText, onValueChange = { amountText = it }, label = { Text("مبلغ هزینه (تومان) *") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.fillMaxWidth())
                    JalaliDateField("تاریخ هزینه", dateJalali) { dateJalali = it }
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("توضیحات") }, modifier = Modifier.fillMaxWidth())
                    OutlinedButton(
                        onClick = {
                            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.AttachFile, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (receiptUri == null) "پیوست تصویر فاکتور (اختیاری)" else "تصویر فاکتور انتخاب شد ✓")
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val amt = toEnglishDigits(amountText).filter { it.isDigit() }.toLongOrNull() ?: 0L
                        if (amt > 0L) {
                            onSaveExpense(
                                ExpenseRecord(
                                    category = category.name,
                                    amount = amt,
                                    expenseDateJalali = toEnglishDigits(dateJalali),
                                    description = desc.trim(),
                                    receiptUri = receiptUri?.toString().orEmpty()
                                )
                            )
                            showAddExpense = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonError)
                ) { Text("ثبت هزینه") }
            },
            dismissButton = { TextButton(onClick = { showAddExpense = false }) { Text("انصراف") } }
        )
    }

    if (deletePayTarget != null) {
        ConfirmDeleteDialog("حذف دریافتی", "این دریافتی حذف و مانده حساب پرونده اصلاح می‌شود.", {
            onDeletePayment(deletePayTarget!!); deletePayTarget = null
        }, { deletePayTarget = null })
    }
    if (deleteExpTarget != null) {
        ConfirmDeleteDialog("حذف هزینه", "آیا از حذف این هزینه مطمئن هستید؟", {
            onDeleteExpense(deleteExpTarget!!); deleteExpTarget = null
        }, { deleteExpTarget = null })
    }
}

@Composable
private fun ProfitRow(label: String, value: String, color: Color, bold: Boolean = false) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = if (bold) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.85f), fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal)
        Text(value, style = if (bold) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodyMedium, color = color, fontWeight = FontWeight.Bold)
    }
}
