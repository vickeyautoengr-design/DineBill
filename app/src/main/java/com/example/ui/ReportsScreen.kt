package com.example.ui

import android.app.DatePickerDialog
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.PieChart
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.TableChart
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.Bill
import com.example.data.DaySalesRow
import com.example.data.RevenueSummary
import com.example.data.buildMonthlyReport
import com.example.data.currentMonthKey
import com.example.data.formatDateKeyDisplay
import com.example.data.formatMonthKeyDisplay
import com.example.data.formatRupees
import com.example.data.summarizeBills
import com.example.data.todayDateKey
import com.example.ui.components.Button3D
import com.example.ui.components.IconButton3D
import com.example.ui.components.SectionCard
import com.example.ui.components.TactilePalettes
import com.example.ui.theme.JetBrainsMono
import com.example.util.BackupAndExportManager
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@Composable
fun ReportsScreen(
    allBills: List<Bill>,
    onBillClick: (Bill) -> Unit,
    onBuildCsv: (List<Bill>) -> String = { "" },
    onShowToast: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val coroutineScope = rememberCoroutineScope()
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Daily, 1 = Monthly
    var selectedDateKey by remember { mutableStateOf(todayDateKey()) }
    var selectedMonthKey by remember { mutableStateOf(currentMonthKey()) }

    val dailyBills = remember(allBills, selectedDateKey) {
        allBills.filter { it.dateKey == selectedDateKey }
    }
    val monthlyBills = remember(allBills, selectedMonthKey) {
        allBills.filter { it.dateKey.startsWith(selectedMonthKey) }
    }
    val activeBillsForExport = if (selectedTab == 0) dailyBills else monthlyBills
    val dailySummary = remember(dailyBills) { summarizeBills(dailyBills) }
    val monthlyReport = remember(allBills, selectedMonthKey) {
        buildMonthlyReport(selectedMonthKey, allBills)
    }

    val csvExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            coroutineScope.launch {
                val csv = onBuildCsv(activeBillsForExport)
                val result = BackupAndExportManager.writeTextToUri(context, uri, csv)
                if (result.isSuccess) {
                    onShowToast(strings.csvExportedToast(activeBillsForExport.size))
                } else {
                    onShowToast(result.exceptionOrNull()?.message ?: "Export failed")
                }
            }
        }
    }

    fun openDatePicker() {
        val cal = Calendar.getInstance()
        try {
            val parsed = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(selectedDateKey)
            if (parsed != null) cal.time = parsed
        } catch (_: Exception) {
        }
        DatePickerDialog(
            context,
            { _, year, month, dayOfMonth ->
                selectedDateKey = String.format(Locale.US, "%04d-%02d-%02d", year, month + 1, dayOfMonth)
                selectedMonthKey = String.format(Locale.US, "%04d-%02d", year, month + 1)
            },
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH),
            cal.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    fun shiftMonth(delta: Int) {
        val cal = Calendar.getInstance()
        try {
            val parsed = SimpleDateFormat("yyyy-MM", Locale.US).parse(selectedMonthKey)
            if (parsed != null) cal.time = parsed
        } catch (_: Exception) {
        }
        cal.add(Calendar.MONTH, delta)
        selectedMonthKey = SimpleDateFormat("yyyy-MM", Locale.US).format(cal.time)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header + 3D Segmented Switch
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color.White)
                    .border(1.dp, Color(0xFFD5E0DA), RoundedCornerShape(18.dp))
                    .padding(14.dp)
            ) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .width(4.dp)
                                .height(26.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color(0xFF2B56D1))
                        )
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text(
                                text = strings.revenueReportsTitle,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = strings.revenueReportsSubtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button3D(
                            text = strings.dailyReport,
                            icon = Icons.Rounded.Today,
                            palette = if (selectedTab == 0) TactilePalettes.Emerald else TactilePalettes.Neutral,
                            height = 46.dp,
                            depth = 4.dp,
                            onClick = { selectedTab = 0 },
                            modifier = Modifier.weight(1f),
                            testTag = "tab_daily_report"
                        )
                        Button3D(
                            text = strings.monthlyReport,
                            icon = Icons.Rounded.CalendarMonth,
                            palette = if (selectedTab == 1) TactilePalettes.RoyalBlue else TactilePalettes.Neutral,
                            height = 46.dp,
                            depth = 4.dp,
                            onClick = { selectedTab = 1 },
                            modifier = Modifier.weight(1f),
                            testTag = "tab_monthly_report"
                        )
                    }

                    Spacer(Modifier.height(10.dp))

                    Button3D(
                        text = strings.exportExcelButton,
                        icon = Icons.Outlined.TableChart,
                        palette = TactilePalettes.Plum,
                        enabled = activeBillsForExport.isNotEmpty(),
                        height = 42.dp,
                        depth = 3.dp,
                        cornerRadius = 11.dp,
                        onClick = {
                            val namePart = if (selectedTab == 0) "daily_$selectedDateKey" else "monthly_$selectedMonthKey"
                            csvExportLauncher.launch("dinebill_report_$namePart.csv")
                        },
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "report_export_csv_button"
                    )
                }
            }
        }

        if (selectedTab == 0) {
            item {
                SectionCard(
                    title = if (selectedDateKey == todayDateKey()) strings.todaySummary else strings.selectedDateSummary,
                    accentColor = Color(0xFF0E7D54),
                    icon = Icons.Outlined.Assessment,
                    trailing = {
                        Button3D(
                            text = strings.pickDate,
                            icon = Icons.Outlined.CalendarToday,
                            palette = TactilePalettes.RoyalBlue,
                            height = 36.dp,
                            depth = 3.dp,
                            cornerRadius = 10.dp,
                            onClick = ::openDatePicker,
                            modifier = Modifier.width(if (strings.isTamil) 112.dp else 126.dp),
                            testTag = "report_pick_date_button"
                        )
                    }
                ) {
                    Text(
                        text = formatDateKeyDisplay(selectedDateKey),
                        style = MaterialTheme.typography.labelLarge,
                        color = Color(0xFF4F5E58)
                    )
                    Spacer(Modifier.height(6.dp))
                    SummaryBreakdownBody(summary = dailySummary)
                }
            }

            item {
                SectionCard(
                    title = strings.cashVsUpiSplit,
                    accentColor = Color(0xFF0D7C9D),
                    icon = Icons.Outlined.PieChart
                ) {
                    PaymentSplitBarBody(
                        cashPaise = dailySummary.cashCollectionPaise,
                        upiPaise = dailySummary.upiCollectionPaise
                    )
                }
            }

            item {
                SectionCard(
                    title = strings.billsOnDate(formatDateKeyDisplay(selectedDateKey), dailyBills.size),
                    accentColor = Color(0xFF723CC9),
                    icon = Icons.Outlined.ReceiptLong
                ) {
                    if (dailyBills.isEmpty()) {
                        EmptyReportBody(strings.noSalesOnDate)
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            dailyBills.forEach { bill ->
                                RecentBillRow(bill = bill, onClick = { onBillClick(bill) })
                            }
                        }
                    }
                }
            }
        } else {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.White)
                        .border(1.dp, Color(0xFFD5E0DA), RoundedCornerShape(16.dp))
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton3D(
                            icon = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                            contentDescription = strings.prevMonthCd,
                            palette = TactilePalettes.Neutral,
                            size = 44.dp,
                            depth = 3.dp,
                            onClick = { shiftMonth(-1) }
                        )
                        Text(
                            text = formatMonthKeyDisplay(selectedMonthKey),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFF1A3A9C)
                        )
                        IconButton3D(
                            icon = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = strings.nextMonthCd,
                            palette = TactilePalettes.Neutral,
                            size = 44.dp,
                            depth = 3.dp,
                            onClick = { shiftMonth(1) }
                        )
                    }
                }
            }

            item {
                SectionCard(
                    title = strings.monthlyTotalSummary,
                    accentColor = Color(0xFF2B56D1),
                    icon = Icons.Outlined.Assessment
                ) {
                    SummaryBreakdownBody(summary = monthlyReport.summary)
                }
            }

            item {
                SectionCard(
                    title = strings.monthlyPaymentSplit,
                    accentColor = Color(0xFF0D7C9D),
                    icon = Icons.Outlined.PieChart
                ) {
                    PaymentSplitBarBody(
                        cashPaise = monthlyReport.summary.cashCollectionPaise,
                        upiPaise = monthlyReport.summary.upiCollectionPaise
                    )
                }
            }

            item {
                SectionCard(
                    title = strings.dayWiseSalesReport,
                    accentColor = Color(0xFFD96414),
                    icon = Icons.Outlined.CalendarToday
                ) {
                    if (monthlyReport.dayWiseRows.isEmpty()) {
                        EmptyReportBody(strings.noSalesInMonth(formatMonthKeyDisplay(selectedMonthKey)))
                    } else {
                        val maxTotal = monthlyReport.dayWiseRows.maxOf { it.totalPaise }.coerceAtLeast(1L)
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            monthlyReport.dayWiseRows.forEach { row ->
                                DayWiseSalesCard(
                                    row = row,
                                    maxTotal = maxTotal,
                                    onClick = {
                                        selectedDateKey = row.dateKey
                                        selectedTab = 0
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(10.dp)) }
    }
}

@Composable
private fun SummaryBreakdownBody(summary: RevenueSummary) {
    val strings = LocalAppStrings.current
    Text(
        text = formatRupees(summary.totalSalesPaise),
        style = MaterialTheme.typography.displaySmall.copy(fontFamily = JetBrainsMono),
        fontWeight = FontWeight.ExtraBold,
        color = Color(0xFF0E7D54)
    )
    Spacer(Modifier.height(12.dp))
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        MiniStatBox(
            modifier = Modifier.weight(1f),
            label = strings.cashReceived,
            value = formatRupees(summary.cashCollectionPaise),
            accent = Color(0xFF0E7D54),
            bgTint = Color(0xFFECF9F2)
        )
        MiniStatBox(
            modifier = Modifier.weight(1f),
            label = strings.upi,
            value = formatRupees(summary.upiCollectionPaise),
            accent = Color(0xFF0D7C9D),
            bgTint = Color(0xFFEAF6FA)
        )
    }
    Spacer(Modifier.height(10.dp))
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        MiniStatBox(
            modifier = Modifier.weight(1f),
            label = strings.numberOfBills,
            value = summary.billCount.toString(),
            accent = Color(0xFFD96414),
            bgTint = Color(0xFFFFF2E8)
        )
        MiniStatBox(
            modifier = Modifier.weight(1f),
            label = strings.itemsOrdered,
            value = summary.totalItemsOrdered.toString(),
            accent = Color(0xFF723CC9),
            bgTint = Color(0xFFF3ECFC)
        )
    }
    if (summary.totalTaxPaise > 0L) {
        Spacer(Modifier.height(10.dp))
        MiniStatBox(
            modifier = Modifier.fillMaxWidth(),
            label = strings.gstCollectedLabel,
            value = formatRupees(summary.totalTaxPaise),
            accent = Color(0xFF1A3A9C),
            bgTint = Color(0xFFEEF3FF)
        )
    }
}

@Composable
private fun MiniStatBox(
    modifier: Modifier,
    label: String,
    value: String,
    accent: Color,
    bgTint: Color
) {
    Surface(
        color = bgTint,
        shape = RoundedCornerShape(14.dp),
        modifier = modifier.border(1.dp, accent.copy(alpha = 0.25f), RoundedCornerShape(14.dp))
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFF394943),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMono),
                fontWeight = FontWeight.ExtraBold,
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun PaymentSplitBarBody(
    cashPaise: Long,
    upiPaise: Long
) {
    val strings = LocalAppStrings.current
    val total = (cashPaise + upiPaise).toFloat()
    val cashRatio = if (total > 0f) cashPaise / total else 0.5f
    val cashPercent = if (total > 0f) ((cashPaise * 100) / (cashPaise + upiPaise)).toInt() else 0
    val upiPercent = if (total > 0f) 100 - cashPercent else 0
    val cashColor = Color(0xFF0E7D54)
    val upiColor = Color(0xFF0D7C9D)
    val trackColor = Color(0xFFE2E9E5)

    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(16.dp)
            .clip(RoundedCornerShape(999.dp))
    ) {
        if (total <= 0f) {
            drawRoundRect(color = trackColor, size = size, cornerRadius = CornerRadius(24f, 24f))
        } else {
            val cashWidth = size.width * cashRatio
            drawRect(color = cashColor, size = Size(cashWidth, size.height))
            drawRect(
                color = upiColor,
                topLeft = Offset(cashWidth, 0f),
                size = Size(size.width - cashWidth, size.height)
            )
        }
    }
    Spacer(Modifier.height(10.dp))
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        LegendDot(strings.cashPercent(cashPercent), cashColor)
        LegendDot(strings.upiPercent(upiPercent), upiColor)
    }
}

@Composable
private fun LegendDot(text: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(11.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = Color(0xFF283832)
        )
    }
}

@Composable
private fun DayWiseSalesCard(
    row: DaySalesRow,
    maxTotal: Long,
    onClick: () -> Unit
) {
    val strings = LocalAppStrings.current
    val barColor = Color(0xFFD96414)
    val trackColor = Color(0xFFF3E7DC)
    val ratio = (row.totalPaise.toFloat() / maxTotal.toFloat()).coerceIn(0.05f, 1f)

    Surface(
        color = Color(0xFFFFFAF5),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, Color(0xFFEED3B9), RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = row.displayDate,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = strings.dayWiseRowSub(row.billCount, formatRupees(row.cashPaise), formatRupees(row.upiPaise)),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = formatRupees(row.totalPaise),
                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMono),
                    fontWeight = FontWeight.ExtraBold,
                    color = Color(0xFFB34E0C)
                )
            }
            Spacer(Modifier.height(8.dp))
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(999.dp))
            ) {
                drawRect(color = trackColor, size = size)
                drawRect(color = barColor, size = Size(size.width * ratio, size.height))
            }
        }
    }
}

@Composable
private fun EmptyReportBody(message: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = Icons.Outlined.Assessment,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(34.dp)
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
