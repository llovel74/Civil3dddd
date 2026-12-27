package com.example.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.AssignmentTurnedIn
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Engineering
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.MoneyOff
import androidx.compose.material.icons.filled.PersonOff
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.TrendingDown
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.model.AuditLog
import com.example.model.OfficeProfile
import com.example.model.OfficeRole
import com.example.ui.DashboardMetrics
import com.example.ui.components.AlertBanner
import com.example.ui.components.FinancialComparisonChart
import com.example.ui.components.KpiCard
import com.example.ui.components.OfficeCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CrimsonContainer
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldSecondary
import com.example.ui.theme.InfoBlue
import com.example.ui.theme.InfoBlueContainer
import com.example.ui.theme.NavyLightContainer
import com.example.ui.theme.NavyPrimary
import com.example.util.JalaliDate
import com.example.util.formatCompactToman
import com.example.util.formatToman
import com.example.util.toPersianDigits

@Composable
fun DashboardScreen(
    profile: OfficeProfile?,
    role: OfficeRole,
    metrics: DashboardMetrics,
    auditLogs: List<AuditLog>,
    onNavigateOrders: (filterMode: String?) -> Unit,
    onNavigateAccounting: () -> Unit,
    onNavigateEngineers: () -> Unit,
    onNavigateAttendance: () -> Unit
) {
    val canSeeFinance = role != OfficeRole.ENGINEER
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_survey_hero_1798379673968)
    } else null

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Executive Hero Banner
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = NavyPrimary),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    AsyncImage(
                        model = R.drawable.img_survey_hero_1798379673968,
                        contentDescription = null,
                        placeholder = previewPainter,
                        error = previewPainter,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(if (canSeeFinance) 176.dp else 132.dp)
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(if (canSeeFinance) 176.dp else 132.dp)
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        NavyPrimary.copy(alpha = 0.72f),
                                        NavyPrimary.copy(alpha = 0.92f)
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = profile?.officeName ?: "دفتر مهندسی نقشه‌برداری",
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = JalaliDate.nowJalali().formatLong(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFFA7F3D0)
                                )
                            }
                            StatusPill(
                                text = role.label,
                                bgColor = EmeraldBright.copy(alpha = 0.2f),
                                textColor = Color(0xFFA7F3D0)
                            )
                        }
                        if (canSeeFinance) {
                            Spacer(modifier = Modifier.height(18.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                HeroMetricBox(
                                    label = "سود خالص دفتر",
                                    value = formatToman(metrics.netProfitAllTime),
                                    valueColor = if (metrics.netProfitAllTime >= 0) EmeraldBright else Color(0xFFFCA5A5),
                                    modifier = Modifier.weight(1f)
                                )
                                HeroMetricBox(
                                    label = "درآمد واقعی ماه جاری",
                                    value = formatToman(metrics.revenueMonth),
                                    valueColor = Color.White,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Smart Alerts
        if (metrics.overdueOrders.isNotEmpty() || metrics.dueSoonOrders.isNotEmpty() || (canSeeFinance && metrics.unpaidOrders.isNotEmpty())) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (metrics.overdueOrders.isNotEmpty()) {
                        AlertBanner(
                            icon = Icons.Filled.Warning,
                            title = "هشدار کارهای عقب‌افتاده از موعد تحویل",
                            count = metrics.overdueOrders.size,
                            bgColor = CrimsonContainer,
                            tintColor = CrimsonError,
                            onClick = { onNavigateOrders("OVERDUE") }
                        )
                    }
                    if (metrics.dueSoonOrders.isNotEmpty()) {
                        AlertBanner(
                            icon = Icons.Filled.Schedule,
                            title = "یادآوری سفارش‌های نزدیک به موعد تحویل (۳ روز آینده)",
                            count = metrics.dueSoonOrders.size,
                            bgColor = AmberContainer,
                            tintColor = AmberWarning,
                            onClick = { onNavigateOrders("DUE_SOON") }
                        )
                    }
                    if (canSeeFinance && metrics.unpaidOrders.isNotEmpty()) {
                        AlertBanner(
                            icon = Icons.Filled.MoneyOff,
                            title = "پرونده‌های دارای مانده حساب (${formatCompactToman(metrics.totalReceivables)} تومان)",
                            count = metrics.unpaidOrders.size,
                            bgColor = InfoBlueContainer,
                            tintColor = InfoBlue,
                            onClick = { onNavigateOrders("UNPAID") }
                        )
                    }
                }
            }
        }

        // Orders & Staff KPI Section
        item {
            SectionHeader(
                title = "وضعیت پرسنل و پروژه‌ها",
                actionLabel = "مشاهده سفارش‌ها",
                onAction = { onNavigateOrders(null) }
            )
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                KpiCard(
                    title = "کل مهندسین دفتر",
                    value = toPersianDigits(metrics.totalEngineers.toString()),
                    icon = Icons.Filled.Engineering,
                    accentColor = NavyPrimary,
                    accentContainer = NavyLightContainer,
                    subtitle = "${toPersianDigits(metrics.presentToday.toString())} حاضر",
                    modifier = Modifier.weight(1f),
                    onClick = onNavigateEngineers
                )
                KpiCard(
                    title = "حضور / غیاب امروز",
                    value = "${toPersianDigits(metrics.presentToday.toString())} / ${toPersianDigits(metrics.absentToday.toString())}",
                    icon = Icons.Filled.PersonOff,
                    accentColor = EmeraldSecondary,
                    accentContainer = EmeraldContainer,
                    subtitle = if (metrics.onMissionOrLeaveToday > 0) "${toPersianDigits(metrics.onMissionOrLeaveToday.toString())} مأموریت/مرخصی" else "ثبت روزانه",
                    modifier = Modifier.weight(1f),
                    onClick = onNavigateAttendance
                )
            }
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                KpiCard(
                    title = "ثبت‌شده امروز",
                    value = toPersianDigits(metrics.ordersToday.toString()),
                    icon = Icons.Filled.Assignment,
                    accentColor = InfoBlue,
                    accentContainer = InfoBlueContainer,
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigateOrders(null) }
                )
                KpiCard(
                    title = "در حال انجام",
                    value = toPersianDigits(metrics.ordersInProgress.toString()),
                    icon = Icons.Filled.HourglassTop,
                    accentColor = AmberWarning,
                    accentContainer = AmberContainer,
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigateOrders("ACTIVE") }
                )
            }
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                KpiCard(
                    title = "آماده تحویل",
                    value = toPersianDigits(metrics.ordersReady.toString()),
                    icon = Icons.Filled.Inventory2,
                    accentColor = EmeraldSecondary,
                    accentContainer = EmeraldContainer,
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigateOrders("READY") }
                )
                KpiCard(
                    title = "تحویل / تسویه‌شده",
                    value = toPersianDigits(metrics.ordersDelivered.toString()),
                    icon = Icons.Filled.AssignmentTurnedIn,
                    accentColor = Color(0xFF065F46),
                    accentContainer = Color(0xFFD1FAE5),
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigateOrders("DELIVERED") }
                )
            }
        }

        // Financial KPIs
        if (canSeeFinance) {
            item {
                SectionHeader(
                    title = "خلاصه مالی و نقدینگی",
                    actionLabel = "گزارش حسابداری",
                    onAction = onNavigateAccounting
                )
            }
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    KpiCard(
                        title = "درآمد امروز",
                        value = formatCompactToman(metrics.revenueToday),
                        icon = Icons.Filled.TrendingUp,
                        accentColor = EmeraldSecondary,
                        accentContainer = EmeraldContainer,
                        subtitle = "تومان",
                        modifier = Modifier.weight(1f),
                        onClick = onNavigateAccounting
                    )
                    KpiCard(
                        title = "درآمد هفتگی",
                        value = formatCompactToman(metrics.revenueWeek),
                        icon = Icons.Filled.AccountBalanceWallet,
                        accentColor = InfoBlue,
                        accentContainer = InfoBlueContainer,
                        subtitle = "تومان",
                        modifier = Modifier.weight(1f),
                        onClick = onNavigateAccounting
                    )
                }
            }
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    KpiCard(
                        title = "هزینه‌های جاری دفتر",
                        value = formatCompactToman(metrics.totalExpensesAllTime),
                        icon = Icons.Filled.TrendingDown,
                        accentColor = CrimsonError,
                        accentContainer = CrimsonContainer,
                        subtitle = "کل ثبت‌شده",
                        modifier = Modifier.weight(1f),
                        onClick = onNavigateAccounting
                    )
                    KpiCard(
                        title = "سود خالص ماه جاری",
                        value = formatCompactToman(metrics.netProfitMonth),
                        icon = Icons.Filled.CheckCircle,
                        accentColor = if (metrics.netProfitMonth >= 0) EmeraldSecondary else CrimsonError,
                        accentContainer = if (metrics.netProfitMonth >= 0) EmeraldContainer else CrimsonContainer,
                        subtitle = "دریافتی واقعی",
                        modifier = Modifier.weight(1f),
                        onClick = onNavigateAccounting
                    )
                }
            }
            item {
                OfficeCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "مقایسه درآمد و هزینه ماه جاری با ماه گذشته",
                            style = MaterialTheme.typography.titleSmall,
                            color = NavyPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        FinancialComparisonChart(
                            revenuePrevMonth = metrics.revenuePrevMonth,
                            revenueThisMonth = metrics.revenueMonth,
                            expenseThisMonth = metrics.expensesMonth
                        )
                    }
                }
            }
        }

        // Recent Activity Feed
        item {
            SectionHeader(title = "آخرین فعالیت‌های ثبت‌شده")
        }

        if (auditLogs.isEmpty()) {
            item {
                OfficeCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "هنوز فعالیتی ثبت نشده است. با افزودن مشتری، مهندس یا سفارش، تاریخچه عملیات اینجا نمایش داده می‌شود.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            val recent = auditLogs.sortedByDescending { it.createdAt?.seconds ?: 0L }.take(8)
            items(recent, key = { it.id }) { log ->
                OfficeCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            color = NavyLightContainer,
                            shape = CircleShape,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.History,
                                contentDescription = null,
                                tint = NavyPrimary,
                                modifier = Modifier.padding(8.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = log.summary,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = "${log.actorName} (${log.actorRole})  •  ${toPersianDigits(log.dateJalali)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        StatusPill(
                            text = log.action,
                            bgColor = EmeraldContainer,
                            textColor = Color(0xFF065F46)
                        )
                    }
                }
            }
        }
        item { Spacer(modifier = Modifier.height(72.dp)) }
    }
}

@Composable
private fun HeroMetricBox(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .background(Color.White.copy(alpha = 0.1f), RoundedCornerShape(14.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.78f)
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            color = valueColor,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
    }
}
