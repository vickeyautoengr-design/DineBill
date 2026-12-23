package com.example.ui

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
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.RestaurantMenu
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.PointOfSale
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.Bill
import com.example.data.PaymentMethod
import com.example.data.RestaurantSettings
import com.example.data.formatDateKeyDisplay
import com.example.data.formatMonthKeyDisplay
import com.example.data.formatRupees
import com.example.data.todayDateKey
import com.example.ui.components.Button3D
import com.example.ui.components.IconButton3D
import com.example.ui.components.SectionCard
import com.example.ui.components.TactilePalettes
import com.example.ui.components.TileButton3D
import com.example.ui.theme.JetBrainsMono

import androidx.compose.material.icons.rounded.Translate

@Composable
fun DashboardScreen(
    settings: RestaurantSettings,
    metrics: DashboardMetrics,
    isLoading: Boolean,
    errorMessage: String?,
    onStartNewBill: () -> Unit,
    onOpenMenu: () -> Unit,
    onOpenReports: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenSettings: () -> Unit,
    onToggleLanguage: () -> Unit,
    onBillClick: (Bill) -> Unit
) {
    val strings = LocalAppStrings.current
    val language = LocalAppLanguage.current

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Section 1: Restaurant Header Bar
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color.White)
                    .border(1.dp, Color(0xFFD5E0DA), RoundedCornerShape(18.dp))
                    .padding(horizontal = 14.dp, vertical = 12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = settings.restaurantName,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${strings.todayLabel} • ${formatDateKeyDisplay(todayDateKey())}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button3D(
                            text = language.switchButtonLabel,
                            icon = Icons.Rounded.Translate,
                            palette = TactilePalettes.RoyalBlue,
                            height = 42.dp,
                            depth = 3.dp,
                            cornerRadius = 12.dp,
                            onClick = onToggleLanguage,
                            modifier = Modifier.width(if (language == AppLanguage.ENGLISH) 128.dp else 96.dp),
                            testTag = "toggle_language_button"
                        )
                        IconButton3D(
                            icon = Icons.Rounded.Settings,
                            contentDescription = strings.restaurantSettingsCd,
                            palette = TactilePalettes.Neutral,
                            size = 44.dp,
                            depth = 3.dp,
                            onClick = onOpenSettings,
                            testTag = "open_settings_button"
                        )
                    }
                }
            }
        }

        if (errorMessage != null) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = errorMessage,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
        }

        // Section 2: Hero Today's Sales Card with 3D Action Button
        item {
            Box(
                modifier = Modifier.fillMaxWidth()
            ) {
                // Deep 3D card bottom shadow
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .padding(top = 6.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(Color(0xFF063D2A))
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 6.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(
                            Brush.linearGradient(
                                colors = listOf(Color(0xFF148A60), Color(0xFF0A573C))
                            )
                        )
                        .border(1.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(24.dp))
                        .padding(18.dp)
                ) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = strings.todayTotalSales,
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.White.copy(alpha = 0.9f)
                            )
                            Surface(
                                color = Color.White.copy(alpha = 0.2f),
                                shape = RoundedCornerShape(999.dp)
                            ) {
                                Text(
                                    text = strings.billsCount(metrics.today.billCount),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Spacer(Modifier.height(6.dp))

                        Text(
                            text = if (isLoading) "…" else formatRupees(metrics.today.totalSalesPaise),
                            style = MaterialTheme.typography.displayLarge.copy(fontFamily = JetBrainsMono),
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )

                        Spacer(Modifier.height(16.dp))

                        Button3D(
                            text = strings.newOrderBill,
                            icon = Icons.Rounded.Add,
                            palette = TactilePalettes.WhiteOnDark,
                            onClick = onStartNewBill,
                            height = 52.dp,
                            depth = 5.dp,
                            modifier = Modifier.fillMaxWidth(),
                            testTag = "dashboard_new_bill_button"
                        )
                    }
                }
            }
        }

        // Section 3: Quick Action 3D Buttons (Distinct colors per module)
        item {
            SectionCard(
                title = strings.quickActions,
                accentColor = Color(0xFF0E7D54),
                icon = Icons.Rounded.Dashboard
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    TileButton3D(
                        label = strings.billingTile,
                        icon = Icons.Rounded.PointOfSale,
                        palette = TactilePalettes.Emerald,
                        onClick = onStartNewBill,
                        modifier = Modifier.weight(1f),
                        testTag = "quick_billing_button"
                    )
                    TileButton3D(
                        label = strings.menuTile,
                        icon = Icons.Outlined.RestaurantMenu,
                        palette = TactilePalettes.Saffron,
                        onClick = onOpenMenu,
                        modifier = Modifier.weight(1f),
                        testTag = "quick_menu_button"
                    )
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    TileButton3D(
                        label = strings.reportsTile,
                        icon = Icons.Outlined.Assessment,
                        palette = TactilePalettes.RoyalBlue,
                        onClick = onOpenReports,
                        modifier = Modifier.weight(1f),
                        testTag = "quick_reports_button"
                    )
                    TileButton3D(
                        label = strings.historyTile,
                        icon = Icons.Rounded.History,
                        palette = TactilePalettes.Plum,
                        onClick = onOpenHistory,
                        modifier = Modifier.weight(1f),
                        testTag = "quick_history_button"
                    )
                }
            }
        }

        // Section 4: Payment Collections (Cash vs GPay/UPI + Bills/Orders)
        item {
            SectionCard(
                title = strings.todayCollections,
                accentColor = Color(0xFF0D7C9D),
                icon = Icons.Outlined.AccountBalanceWallet
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MetricBox(
                        modifier = Modifier.weight(1f),
                        title = strings.cashCollection,
                        value = formatRupees(metrics.today.cashCollectionPaise),
                        subtitle = strings.cashDrawer,
                        icon = Icons.Outlined.AccountBalanceWallet,
                        accent = Color(0xFF0E7D54),
                        bgTint = Color(0xFFECF9F2)
                    )
                    MetricBox(
                        modifier = Modifier.weight(1f),
                        title = strings.upi,
                        value = formatRupees(metrics.today.upiCollectionPaise),
                        subtitle = strings.digitalPaid,
                        icon = Icons.Outlined.QrCode2,
                        accent = Color(0xFF0D7C9D),
                        bgTint = Color(0xFFEAF6FA)
                    )
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MetricBox(
                        modifier = Modifier.weight(1f),
                        title = strings.todayBills,
                        value = metrics.today.billCount.toString(),
                        subtitle = strings.completed,
                        icon = Icons.Outlined.ReceiptLong,
                        accent = Color(0xFFD96414),
                        bgTint = Color(0xFFFFF2E8)
                    )
                    MetricBox(
                        modifier = Modifier.weight(1f),
                        title = strings.totalOrders,
                        value = metrics.today.totalItemsOrdered.toString(),
                        subtitle = strings.itemsServed,
                        icon = Icons.Outlined.ShoppingBag,
                        accent = Color(0xFF723CC9),
                        bgTint = Color(0xFFF3ECFC)
                    )
                }
            }
        }

        // Section 5: Monthly Revenue Card
        item {
            SectionCard(
                title = strings.monthlyRevenueTitle(formatMonthKeyDisplay(metrics.monthlyReport.monthKey)),
                accentColor = Color(0xFF2B56D1),
                icon = Icons.Rounded.TrendingUp,
                modifier = Modifier
                    .clickable(onClick = onOpenReports)
                    .testTag("dashboard_monthly_revenue_card")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(50.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xFFE8EEFF)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CalendarMonth,
                            contentDescription = null,
                            tint = Color(0xFF2B56D1),
                            modifier = Modifier.size(26.dp)
                        )
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = formatRupees(metrics.monthly.totalSalesPaise),
                            style = MaterialTheme.typography.headlineSmall.copy(fontFamily = JetBrainsMono),
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFF1A3A9C)
                        )
                        Text(
                            text = strings.billsAndOrdersSummary(metrics.monthly.billCount, metrics.monthly.totalItemsOrdered),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = strings.openMonthlyReportCd,
                        tint = Color(0xFF2B56D1)
                    )
                }
            }
        }

        // Section 6: Recent Bills List
        item {
            SectionCard(
                title = strings.recentBills,
                accentColor = Color(0xFF723CC9),
                icon = Icons.Outlined.ReceiptLong,
                trailing = {
                    Text(
                        text = strings.viewAll,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF723CC9),
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onOpenHistory)
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            ) {
                if (metrics.recentBills.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ReceiptLong,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(36.dp)
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = strings.noBillsToday,
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            text = strings.tapNewBillHint,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        metrics.recentBills.forEach { bill ->
                            RecentBillRow(bill = bill, onClick = { onBillClick(bill) })
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(10.dp)) }
    }
}

@Composable
private fun MetricBox(
    modifier: Modifier = Modifier,
    title: String,
    value: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    bgTint: Color
) {
    Surface(
        color = bgTint,
        shape = RoundedCornerShape(16.dp),
        modifier = modifier.border(1.dp, accent.copy(alpha = 0.25f), RoundedCornerShape(16.dp))
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(accent),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF23322C),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(fontFamily = JetBrainsMono),
                fontWeight = FontWeight.ExtraBold,
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFF53635C)
            )
        }
    }
}

@Composable
fun RecentBillRow(
    bill: Bill,
    onClick: () -> Unit
) {
    val strings = LocalAppStrings.current
    val isCash = bill.method == PaymentMethod.CASH
    val accent = if (isCash) Color(0xFF0E7D54) else Color(0xFF0D7C9D)
    val bgTint = if (isCash) Color(0xFFECF9F2) else Color(0xFFEAF6FA)
    Surface(
        color = Color(0xFFFAFBFB),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, Color(0xFFD9E3DE), RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag("bill_row_${bill.billCode}")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(bgTint)
                    .border(1.dp, accent.copy(alpha = 0.25f), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isCash) Icons.Outlined.AccountBalanceWallet else Icons.Outlined.QrCode2,
                    contentDescription = strings.paymentMethodLabel(bill.method),
                    tint = accent,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = bill.billCode,
                    style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMono),
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = strings.billMetaLine(formatDateKeyDisplay(bill.dateKey), bill.displayTime, bill.itemCount),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(8.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = formatRupees(bill.grandTotalPaise),
                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMono),
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Surface(
                    color = accent,
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Text(
                        text = strings.paymentBadgeLabel(bill.method),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }
        }
    }
}
