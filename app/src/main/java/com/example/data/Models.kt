package com.example.data

import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToLong

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class PaymentMethod(val label: String) {
    CASH("Cash"),
    UPI("GPay / UPI");

    companion object {
        fun safeFrom(raw: String?): PaymentMethod =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: CASH
    }
}

val DEFAULT_CATEGORIES = listOf(
    "Tiffin",
    "Meals",
    "Bread",
    "Beverages",
    "Snacks",
    "Desserts"
)

data class StarterMenuItem(
    val name: String,
    val pricePaise: Long,
    val category: String
)

val STARTER_MENU_ITEMS = listOf(
    StarterMenuItem("Idli", 1500L, "Tiffin"),
    StarterMenuItem("Dosa", 5000L, "Tiffin"),
    StarterMenuItem("Pongal", 4500L, "Tiffin"),
    StarterMenuItem("Poori", 4000L, "Tiffin"),
    StarterMenuItem("Meals", 12000L, "Meals"),
    StarterMenuItem("Parotta", 2500L, "Bread"),
    StarterMenuItem("Tea", 1200L, "Beverages"),
    StarterMenuItem("Coffee", 1500L, "Beverages")
)

data class RestaurantSettings(
    val id: String = "profile",
    val restaurantName: String = "DineBill Kitchen",
    val address: String = "",
    val phone: String = "",
    val receiptFooter: String = "Thank you! Visit again.",
    val nextBillNumber: Long = 1L,
    val menuSeeded: Boolean = false,
    val gstEnabled: Boolean = false,
    val gstPercent: Double = 5.0,
    val gstNumber: String = "",
    val thermalPaperWidthMm: Int = 58,
    val thermalPrinterAddress: String = "",
    val thermalPrinterName: String = "",
    val shopPlanLabel: String = "Free",
    val supportPhone: String = ""
)

data class GstBreakdown(
    val subtotalPaise: Long,
    val gstEnabled: Boolean,
    val gstPercent: Double,
    val cgstPaise: Long,
    val sgstPaise: Long,
    val totalTaxPaise: Long,
    val grandTotalPaise: Long
)

fun computeGstBreakdown(
    subtotalPaise: Long,
    gstEnabled: Boolean,
    gstPercent: Double
): GstBreakdown {
    if (!gstEnabled || subtotalPaise <= 0L || gstPercent <= 0.0) {
        return GstBreakdown(
            subtotalPaise = subtotalPaise,
            gstEnabled = false,
            gstPercent = 0.0,
            cgstPaise = 0L,
            sgstPaise = 0L,
            totalTaxPaise = 0L,
            grandTotalPaise = subtotalPaise
        )
    }
    val safePercent = gstPercent.coerceIn(0.0, 50.0)
    val totalTax = (subtotalPaise * (safePercent / 100.0)).roundToLong()
    val cgst = totalTax / 2L
    val sgst = totalTax - cgst
    return GstBreakdown(
        subtotalPaise = subtotalPaise,
        gstEnabled = true,
        gstPercent = safePercent,
        cgstPaise = cgst,
        sgstPaise = sgst,
        totalTaxPaise = totalTax,
        grandTotalPaise = subtotalPaise + totalTax
    )
}

fun formatGstPercent(percent: Double): String {
    return if (percent % 1.0 == 0.0) {
        percent.toInt().toString()
    } else {
        String.format(Locale.US, "%.1f", percent)
    }
}

data class MenuItem(
    val id: String = "",
    val name: String = "",
    val pricePaise: Long = 0L,
    val category: String = "Tiffin",
    val available: Boolean = true
)

data class BillLineItem(
    val itemId: String = "",
    val name: String = "",
    val unitPricePaise: Long = 0L,
    val quantity: Long = 0L,
    val lineTotalPaise: Long = 0L
)

data class Bill(
    val id: String = "",
    val billNumber: Long = 0L,
    val billCode: String = "",
    val dateKey: String = "",
    val monthKey: String = "",
    val displayTime: String = "",
    val items: List<BillLineItem> = emptyList(),
    val itemCount: Long = 0L,
    val subtotalPaise: Long = 0L,
    val grandTotalPaise: Long = 0L,
    val gstEnabled: Boolean = false,
    val gstPercent: Double = 0.0,
    val cgstPaise: Long = 0L,
    val sgstPaise: Long = 0L,
    val taxPaise: Long = 0L,
    val gstNumber: String = "",
    val paymentMethod: String = PaymentMethod.CASH.name,
    val paymentStatus: String = "PAID",
    val cashReceivedPaise: Long = 0L,
    val balanceReturnedPaise: Long = 0L,
    val upiReference: String = "",
    val createdAtMillis: Long = 0L
) {
    val method: PaymentMethod get() = PaymentMethod.safeFrom(paymentMethod)
}

data class CartItem(
    val menuItem: MenuItem,
    val quantity: Int
) {
    val lineTotalPaise: Long get() = menuItem.pricePaise * quantity.toLong()
}

data class RevenueSummary(
    val totalSalesPaise: Long = 0L,
    val billCount: Int = 0,
    val cashCollectionPaise: Long = 0L,
    val upiCollectionPaise: Long = 0L,
    val totalItemsOrdered: Long = 0L,
    val totalTaxPaise: Long = 0L
)

data class DaySalesRow(
    val dateKey: String,
    val displayDate: String,
    val billCount: Int,
    val cashPaise: Long,
    val upiPaise: Long,
    val totalPaise: Long
)

data class MonthlyReport(
    val monthKey: String,
    val summary: RevenueSummary,
    val dayWiseRows: List<DaySalesRow>
)

// --- Formatting & Conversion Helpers ---

fun formatRupees(paise: Long): String {
    val negative = paise < 0
    val absPaise = if (negative) -paise else paise
    val rupees = absPaise / 100
    val remPaise = absPaise % 100
    val indiaLocale = Locale.forLanguageTag("en-IN")
    val formattedWhole = NumberFormat.getIntegerInstance(indiaLocale).format(rupees)
    val prefix = if (negative) "-₹" else "₹"
    return if (remPaise == 0L) {
        "$prefix$formattedWhole"
    } else {
        "$prefix$formattedWhole.${remPaise.toString().padStart(2, '0')}"
    }
}

fun formatRupeesPlain(paise: Long): String {
    val rupees = paise / 100
    val remPaise = paise % 100
    return if (remPaise == 0L) {
        rupees.toString()
    } else {
        "$rupees.${remPaise.toString().padStart(2, '0')}"
    }
}

fun parseRupeesToPaise(input: String): Long? {
    val trimmed = input.trim().replace(",", "")
    if (trimmed.isEmpty()) return null
    val value = trimmed.toDoubleOrNull() ?: return null
    if (value < 0.0) return null
    return (value * 100.0).roundToLong()
}

fun formatBillCode(billNumber: Long): String =
    "BILL-${billNumber.toString().padStart(4, '0')}"

fun todayDateKey(): String =
    SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

fun currentMonthKey(): String =
    SimpleDateFormat("yyyy-MM", Locale.US).format(Date())

fun currentTimeDisplay(): String =
    SimpleDateFormat("hh:mm a", Locale.US).format(Date())

fun formatDateKeyDisplay(dateKey: String): String {
    return try {
        val parsed = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(dateKey) ?: return dateKey
        SimpleDateFormat("dd MMM yyyy", Locale.US).format(parsed)
    } catch (_: Exception) {
        dateKey
    }
}

fun formatMonthKeyDisplay(monthKey: String): String {
    return try {
        val parsed = SimpleDateFormat("yyyy-MM", Locale.US).parse(monthKey) ?: return monthKey
        SimpleDateFormat("MMMM yyyy", Locale.US).format(parsed)
    } catch (_: Exception) {
        monthKey
    }
}

fun summarizeBills(bills: List<Bill>): RevenueSummary {
    var total = 0L
    var cash = 0L
    var upi = 0L
    var items = 0L
    var tax = 0L
    for (bill in bills) {
        total += bill.grandTotalPaise
        tax += bill.taxPaise
        if (bill.method == PaymentMethod.CASH) {
            cash += bill.grandTotalPaise
        } else {
            upi += bill.grandTotalPaise
        }
        items += bill.itemCount
    }
    return RevenueSummary(
        totalSalesPaise = total,
        billCount = bills.size,
        cashCollectionPaise = cash,
        upiCollectionPaise = upi,
        totalItemsOrdered = items,
        totalTaxPaise = tax
    )
}

fun buildMonthlyReport(monthKey: String, bills: List<Bill>): MonthlyReport {
    val monthBills = bills.filter { it.monthKey == monthKey }
    val summary = summarizeBills(monthBills)
    val dayRows = monthBills
        .groupBy { it.dateKey }
        .entries
        .sortedByDescending { it.key }
        .map { (dateKey, dayBills) ->
            val daySummary = summarizeBills(dayBills)
            DaySalesRow(
                dateKey = dateKey,
                displayDate = formatDateKeyDisplay(dateKey),
                billCount = daySummary.billCount,
                cashPaise = daySummary.cashCollectionPaise,
                upiPaise = daySummary.upiCollectionPaise,
                totalPaise = daySummary.totalSalesPaise
            )
        }
    return MonthlyReport(
        monthKey = monthKey,
        summary = summary,
        dayWiseRows = dayRows
    )
}
