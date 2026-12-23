package com.example.util

import android.content.Context
import android.net.Uri
import com.example.data.BackupSnapshot
import com.example.data.Bill
import com.example.data.MenuItemEntity
import com.example.data.SettingsEntity
import com.example.data.formatDateKeyDisplay
import com.example.data.formatGstPercent
import com.example.data.formatRupeesPlain
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/**
 * Zero-permission Backup/Restore (JSON) and Excel-ready CSV Export using Android SAF URIs.
 * Completely free and offline-safe — supports English & Tamil via UTF-8 BOM for Excel.
 */
object BackupAndExportManager {

    private const val BACKUP_SCHEMA_VERSION = 1

    fun encodeSnapshotToJson(snapshot: BackupSnapshot): String {
        val root = JSONObject()
        root.put("app", "DineBill")
        root.put("schemaVersion", BACKUP_SCHEMA_VERSION)
        root.put("exportedAtMillis", System.currentTimeMillis())

        val s = snapshot.settings
        root.put(
            "settings",
            JSONObject().apply {
                put("restaurantName", s.restaurantName)
                put("address", s.address)
                put("phone", s.phone)
                put("receiptFooter", s.receiptFooter)
                put("nextBillNumber", s.nextBillNumber)
                put("menuSeeded", s.menuSeeded)
                put("gstEnabled", s.gstEnabled)
                put("gstPercent", s.gstPercent)
                put("gstNumber", s.gstNumber)
                put("thermalPaperWidthMm", s.thermalPaperWidthMm)
                put("thermalPrinterAddress", s.thermalPrinterAddress)
                put("thermalPrinterName", s.thermalPrinterName)
                put("shopPlanLabel", s.shopPlanLabel)
                put("supportPhone", s.supportPhone)
            }
        )

        val menuArr = JSONArray()
        for (item in snapshot.menuItems) {
            menuArr.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("name", item.name)
                    put("pricePaise", item.pricePaise)
                    put("category", item.category)
                    put("available", item.available)
                    put("createdAtMillis", item.createdAtMillis)
                }
            )
        }
        root.put("menuItems", menuArr)

        val billsArr = JSONArray()
        for (bill in snapshot.bills) {
            billsArr.put(
                JSONObject().apply {
                    put("id", bill.id)
                    put("billNumber", bill.billNumber)
                    put("billCode", bill.billCode)
                    put("dateKey", bill.dateKey)
                    put("monthKey", bill.monthKey)
                    put("displayTime", bill.displayTime)
                    put("itemsJson", bill.itemsJson)
                    put("itemCount", bill.itemCount)
                    put("subtotalPaise", bill.subtotalPaise)
                    put("grandTotalPaise", bill.grandTotalPaise)
                    put("paymentMethod", bill.paymentMethod)
                    put("paymentStatus", bill.paymentStatus)
                    put("cashReceivedPaise", bill.cashReceivedPaise)
                    put("balanceReturnedPaise", bill.balanceReturnedPaise)
                    put("upiReference", bill.upiReference)
                    put("createdAtMillis", bill.createdAtMillis)
                    put("gstEnabled", bill.gstEnabled)
                    put("gstPercent", bill.gstPercent)
                    put("cgstPaise", bill.cgstPaise)
                    put("sgstPaise", bill.sgstPaise)
                    put("taxPaise", bill.taxPaise)
                    put("gstNumber", bill.gstNumber)
                }
            )
        }
        root.put("bills", billsArr)

        return root.toString(2)
    }

    fun decodeSnapshotFromJson(rawJson: String): Result<BackupSnapshot> = try {
        val root = JSONObject(rawJson)
        val appName = root.optString("app", "")
        require(appName == "DineBill") { "Invalid backup file. Please choose a DineBill backup (.json)." }

        val sObj = root.optJSONObject("settings") ?: JSONObject()
        val settings = SettingsEntity(
            id = 1,
            restaurantName = sObj.optString("restaurantName", "DineBill Kitchen").ifBlank { "DineBill Kitchen" },
            address = sObj.optString("address", ""),
            phone = sObj.optString("phone", ""),
            receiptFooter = sObj.optString("receiptFooter", "Thank you! Visit again."),
            nextBillNumber = sObj.optLong("nextBillNumber", 1L).coerceAtLeast(1L),
            menuSeeded = sObj.optBoolean("menuSeeded", true),
            gstEnabled = sObj.optBoolean("gstEnabled", false),
            gstPercent = sObj.optDouble("gstPercent", 5.0).coerceIn(0.0, 50.0),
            gstNumber = sObj.optString("gstNumber", ""),
            thermalPaperWidthMm = if (sObj.optInt("thermalPaperWidthMm", 58) == 80) 80 else 58,
            thermalPrinterAddress = sObj.optString("thermalPrinterAddress", ""),
            thermalPrinterName = sObj.optString("thermalPrinterName", ""),
            shopPlanLabel = sObj.optString("shopPlanLabel", "Free").ifBlank { "Free" },
            supportPhone = sObj.optString("supportPhone", "")
        )

        val menuArr = root.optJSONArray("menuItems") ?: JSONArray()
        val menuItems = buildList(menuArr.length()) {
            for (i in 0 until menuArr.length()) {
                val obj = menuArr.getJSONObject(i)
                add(
                    MenuItemEntity(
                        id = obj.getString("id"),
                        name = obj.optString("name", "Item"),
                        pricePaise = obj.optLong("pricePaise", 0L).coerceAtLeast(0L),
                        category = obj.optString("category", "Tiffin"),
                        available = obj.optBoolean("available", true),
                        createdAtMillis = obj.optLong("createdAtMillis", System.currentTimeMillis())
                    )
                )
            }
        }

        val billsArr = root.optJSONArray("bills") ?: JSONArray()
        val bills = buildList(billsArr.length()) {
            for (i in 0 until billsArr.length()) {
                val obj = billsArr.getJSONObject(i)
                add(
                    com.example.data.BillEntity(
                        id = obj.getString("id"),
                        billNumber = obj.optLong("billNumber", 0L),
                        billCode = obj.optString("billCode", ""),
                        dateKey = obj.optString("dateKey", ""),
                        monthKey = obj.optString("monthKey", ""),
                        displayTime = obj.optString("displayTime", ""),
                        itemsJson = obj.optString("itemsJson", "[]"),
                        itemCount = obj.optLong("itemCount", 0L),
                        subtotalPaise = obj.optLong("subtotalPaise", 0L),
                        grandTotalPaise = obj.optLong("grandTotalPaise", 0L),
                        paymentMethod = obj.optString("paymentMethod", "CASH"),
                        paymentStatus = obj.optString("paymentStatus", "PAID"),
                        cashReceivedPaise = obj.optLong("cashReceivedPaise", 0L),
                        balanceReturnedPaise = obj.optLong("balanceReturnedPaise", 0L),
                        upiReference = obj.optString("upiReference", ""),
                        createdAtMillis = obj.optLong("createdAtMillis", 0L),
                        gstEnabled = obj.optBoolean("gstEnabled", false),
                        gstPercent = obj.optDouble("gstPercent", 0.0),
                        cgstPaise = obj.optLong("cgstPaise", 0L),
                        sgstPaise = obj.optLong("sgstPaise", 0L),
                        taxPaise = obj.optLong("taxPaise", 0L),
                        gstNumber = obj.optString("gstNumber", "")
                    )
                )
            }
        }

        Result.success(BackupSnapshot(settings = settings, menuItems = menuItems, bills = bills))
    } catch (e: Exception) {
        Result.failure(e)
    }

    /**
     * Builds an Excel-compatible UTF-8 CSV (with BOM so Tamil text renders properly in Excel).
     */
    fun buildBillsCsv(bills: List<Bill>, shopName: String): String {
        val sb = StringBuilder()
        // UTF-8 BOM for proper Tamil & ₹ rendering in Microsoft Excel
        sb.append('\uFEFF')
        sb.appendLine(
            listOf(
                "Shop",
                "Bill No",
                "Date",
                "Time",
                "Item Count",
                "Items Detail",
                "Subtotal (INR)",
                "GST %",
                "CGST (INR)",
                "SGST (INR)",
                "Total Tax (INR)",
                "Grand Total (INR)",
                "Payment Mode",
                "Cash Received (INR)",
                "Balance Returned (INR)",
                "UPI Reference"
            ).joinToString(",") { csvEscape(it) }
        )
        for (bill in bills) {
            val detail = bill.items.joinToString(" | ") { "${it.name} x${it.quantity}" }
            sb.appendLine(
                listOf(
                    shopName,
                    bill.billCode,
                    formatDateKeyDisplay(bill.dateKey),
                    bill.displayTime,
                    bill.itemCount.toString(),
                    detail,
                    formatRupeesPlain(bill.subtotalPaise),
                    if (bill.gstEnabled) formatGstPercent(bill.gstPercent) else "0",
                    formatRupeesPlain(bill.cgstPaise),
                    formatRupeesPlain(bill.sgstPaise),
                    formatRupeesPlain(bill.taxPaise),
                    formatRupeesPlain(bill.grandTotalPaise),
                    bill.method.label,
                    formatRupeesPlain(bill.cashReceivedPaise),
                    formatRupeesPlain(bill.balanceReturnedPaise),
                    bill.upiReference
                ).joinToString(",") { csvEscape(it) }
            )
        }
        return sb.toString()
    }

    suspend fun writeTextToUri(context: Context, uri: Uri, content: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            try {
                context.contentResolver.openOutputStream(uri)?.use { stream ->
                    stream.write(content.toByteArray(Charsets.UTF_8))
                    stream.flush()
                } ?: return@withContext Result.failure(IllegalStateException("Unable to open selected file."))
                Result.success(Unit)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    suspend fun readTextFromUri(context: Context, uri: Uri): Result<String> =
        withContext(Dispatchers.IO) {
            try {
                val text = context.contentResolver.openInputStream(uri)?.use { stream ->
                    stream.bufferedReader(Charsets.UTF_8).readText()
                } ?: return@withContext Result.failure(IllegalStateException("Unable to read selected file."))
                Result.success(text)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    private fun csvEscape(value: String): String {
        val clean = value.replace("\r", " ").replace("\n", " ")
        return if (clean.contains(',') || clean.contains('"')) {
            "\"" + clean.replace("\"", "\"\"") + "\""
        } else {
            clean
        }
    }
}
