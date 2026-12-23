package com.example.util

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import com.example.data.Bill
import com.example.data.PaymentMethod
import com.example.data.RestaurantSettings
import com.example.data.formatDateKeyDisplay
import com.example.data.formatGstPercent
import com.example.data.formatRupeesPlain
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.util.UUID

data class PairedPrinter(
    val name: String,
    val address: String
)

/**
 * Direct Bluetooth ESC/POS thermal printer support for 58mm (32 chars) and 80mm (48 chars) printers.
 * Uses only already-paired devices (BLUETOOTH_CONNECT on Android 12+) — no location permission needed.
 */
object ThermalPrinterManager {

    private val SPP_UUID: UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")

    private val CMD_INIT = byteArrayOf(0x1B, 0x40)
    private val CMD_ALIGN_LEFT = byteArrayOf(0x1B, 0x61, 0x00)
    private val CMD_ALIGN_CENTER = byteArrayOf(0x1B, 0x61, 0x01)
    private val CMD_BOLD_ON = byteArrayOf(0x1B, 0x45, 0x01)
    private val CMD_BOLD_OFF = byteArrayOf(0x1B, 0x45, 0x00)
    private val CMD_DOUBLE_ON = byteArrayOf(0x1D, 0x21, 0x11)
    private val CMD_DOUBLE_OFF = byteArrayOf(0x1D, 0x21, 0x00)
    private val CMD_FEED_CUT = byteArrayOf(0x0A, 0x0A, 0x0A, 0x1D, 0x56, 0x42, 0x00)

    fun hasBluetoothPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.BLUETOOTH_CONNECT
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun isBluetoothEnabled(context: Context): Boolean {
        val adapter = getAdapter(context) ?: return false
        return try {
            adapter.isEnabled
        } catch (_: SecurityException) {
            false
        }
    }

    @SuppressLint("MissingPermission")
    fun listPairedPrinters(context: Context): Result<List<PairedPrinter>> {
        if (!hasBluetoothPermission(context)) {
            return Result.failure(IllegalStateException("Bluetooth permission is required."))
        }
        val adapter = getAdapter(context)
            ?: return Result.failure(IllegalStateException("Bluetooth is not available on this device."))
        if (!isBluetoothEnabled(context)) {
            return Result.failure(IllegalStateException("Please turn on Bluetooth first."))
        }
        return try {
            val devices = adapter.bondedDevices
                ?.map { dev ->
                    PairedPrinter(
                        name = dev.name?.takeIf { it.isNotBlank() } ?: "Bluetooth Printer",
                        address = dev.address
                    )
                }
                ?.sortedBy { it.name.lowercase() }
                ?: emptyList()
            Result.success(devices)
        } catch (e: SecurityException) {
            Result.failure(IllegalStateException("Bluetooth permission denied: ${e.message}"))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    @SuppressLint("MissingPermission")
    suspend fun printBill(
        context: Context,
        bill: Bill,
        settings: RestaurantSettings
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val bytes = buildBillEscPosBytes(bill, settings)
        sendRawBytes(context, settings.thermalPrinterAddress, bytes)
    }

    @SuppressLint("MissingPermission")
    suspend fun printTestReceipt(
        context: Context,
        settings: RestaurantSettings
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val bytes = buildTestEscPosBytes(settings)
        sendRawBytes(context, settings.thermalPrinterAddress, bytes)
    }

    @SuppressLint("MissingPermission")
    private fun sendRawBytes(
        context: Context,
        address: String,
        bytes: ByteArray
    ): Result<Unit> {
        if (address.isBlank()) {
            return Result.failure(IllegalStateException("No thermal printer selected in Settings."))
        }
        if (!hasBluetoothPermission(context)) {
            return Result.failure(IllegalStateException("Bluetooth permission is required."))
        }
        val adapter = getAdapter(context)
            ?: return Result.failure(IllegalStateException("Bluetooth is not available on this device."))
        if (!isBluetoothEnabled(context)) {
            return Result.failure(IllegalStateException("Please turn on Bluetooth first."))
        }

        var socket: android.bluetooth.BluetoothSocket? = null
        return try {
            val device = adapter.getRemoteDevice(address)
            socket = device.createRfcommSocketToServiceRecord(SPP_UUID)
            socket.connect()
            socket.outputStream.use { out ->
                out.write(bytes)
                out.flush()
            }
            Result.success(Unit)
        } catch (e: SecurityException) {
            Result.failure(IllegalStateException("Bluetooth permission denied."))
        } catch (e: Exception) {
            Result.failure(
                IllegalStateException(
                    "Could not connect to printer. Make sure it is powered on and paired."
                )
            )
        } finally {
            try {
                socket?.close()
            } catch (_: Exception) {
            }
        }
    }

    private fun getAdapter(context: Context): BluetoothAdapter? {
        val manager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
        return manager?.adapter
    }

    fun buildBillEscPosBytes(
        bill: Bill,
        settings: RestaurantSettings
    ): ByteArray {
        val lineWidth = if (settings.thermalPaperWidthMm == 80) 48 else 32
        val dash = "-".repeat(lineWidth)
        val out = ByteArrayOutputStream()

        fun writeRaw(bytes: ByteArray) = out.write(bytes)
        fun writeLine(text: String) {
            out.write((text + "\n").toByteArray(Charsets.ISO_8859_1))
        }

        // Standard ESC/POS thermal printers support ASCII cleanly ("Rs." instead of Unicode ₹)
        fun fmtRs(paise: Long): String = "Rs." + formatRupeesPlain(paise)

        writeRaw(CMD_INIT)
        writeRaw(CMD_ALIGN_CENTER)
        writeRaw(CMD_BOLD_ON)
        writeRaw(CMD_DOUBLE_ON)
        writeLine(sanitizeAscii(settings.restaurantName.uppercase(), lineWidth / 2))
        writeRaw(CMD_DOUBLE_OFF)
        writeRaw(CMD_BOLD_OFF)

        if (settings.address.isNotBlank()) {
            writeLine(sanitizeAscii(settings.address, lineWidth))
        }
        if (settings.phone.isNotBlank()) {
            writeLine("Ph: ${sanitizeAscii(settings.phone, lineWidth - 4)}")
        }
        if (bill.gstEnabled && bill.gstNumber.isNotBlank()) {
            writeLine("GSTIN: ${sanitizeAscii(bill.gstNumber, lineWidth - 7)}")
        }

        writeRaw(CMD_ALIGN_LEFT)
        writeLine(dash)
        writeLine(twoColumns("Bill: ${bill.billCode}", "PAID", lineWidth))
        writeLine(twoColumns(formatDateKeyDisplay(bill.dateKey), bill.displayTime, lineWidth))
        writeLine(dash)

        val amtCol = 10
        val qtyCol = 5
        val nameCol = (lineWidth - amtCol - qtyCol).coerceAtLeast(10)
        writeRaw(CMD_BOLD_ON)
        writeLine(
            "ITEM".padEnd(nameCol) +
                "QTY".padStart(qtyCol) +
                "AMT".padStart(amtCol)
        )
        writeRaw(CMD_BOLD_OFF)
        writeLine(dash)

        for (item in bill.items) {
            val safeName = sanitizeAscii(item.name, nameCol - 1)
            val qtyStr = "x${item.quantity}"
            val amtStr = formatRupeesPlain(item.lineTotalPaise)
            writeLine(
                safeName.padEnd(nameCol) +
                    qtyStr.padStart(qtyCol) +
                    amtStr.padStart(amtCol)
            )
        }

        writeLine(dash)
        writeLine(twoColumns("Items", bill.itemCount.toString(), lineWidth))
        if (bill.gstEnabled && bill.taxPaise > 0L) {
            writeLine(twoColumns("Subtotal", fmtRs(bill.subtotalPaise), lineWidth))
            val halfPct = formatGstPercent(bill.gstPercent / 2.0)
            writeLine(twoColumns("CGST ($halfPct%)", fmtRs(bill.cgstPaise), lineWidth))
            writeLine(twoColumns("SGST ($halfPct%)", fmtRs(bill.sgstPaise), lineWidth))
        }

        writeRaw(CMD_BOLD_ON)
        writeLine(twoColumns("GRAND TOTAL", fmtRs(bill.grandTotalPaise), lineWidth))
        writeRaw(CMD_BOLD_OFF)
        writeLine(dash)

        writeLine(twoColumns("Payment", bill.method.label, lineWidth))
        if (bill.method == PaymentMethod.CASH) {
            writeLine(twoColumns("Cash Received", fmtRs(bill.cashReceivedPaise), lineWidth))
            writeRaw(CMD_BOLD_ON)
            writeLine(twoColumns("Balance Return", fmtRs(bill.balanceReturnedPaise), lineWidth))
            writeRaw(CMD_BOLD_OFF)
        } else if (bill.upiReference.isNotBlank()) {
            writeLine(twoColumns("UPI Ref", sanitizeAscii(bill.upiReference, lineWidth - 10), lineWidth))
        }

        writeLine(dash)
        writeRaw(CMD_ALIGN_CENTER)
        if (settings.receiptFooter.isNotBlank()) {
            writeLine(sanitizeAscii(settings.receiptFooter, lineWidth))
        }
        writeRaw(CMD_FEED_CUT)
        return out.toByteArray()
    }

    fun buildTestEscPosBytes(settings: RestaurantSettings): ByteArray {
        val lineWidth = if (settings.thermalPaperWidthMm == 80) 48 else 32
        val dash = "-".repeat(lineWidth)
        val out = ByteArrayOutputStream()
        fun writeLine(text: String) {
            out.write((text + "\n").toByteArray(Charsets.ISO_8859_1))
        }

        out.write(CMD_INIT)
        out.write(CMD_ALIGN_CENTER)
        out.write(CMD_BOLD_ON)
        writeLine(sanitizeAscii(settings.restaurantName.uppercase(), lineWidth))
        out.write(CMD_BOLD_OFF)
        writeLine(dash)
        writeLine("THERMAL PRINTER TEST OK")
        writeLine("Paper Width: ${settings.thermalPaperWidthMm}mm")
        if (settings.gstEnabled) {
            writeLine("GST: ON (${formatGstPercent(settings.gstPercent)}%)")
        }
        writeLine(dash)
        writeLine("Ready to print bills!")
        out.write(CMD_FEED_CUT)
        return out.toByteArray()
    }

    private fun twoColumns(left: String, right: String, width: Int): String {
        val spaces = (width - left.length - right.length).coerceAtLeast(1)
        return left + " ".repeat(spaces) + right
    }

    private fun sanitizeAscii(input: String, maxLen: Int): String {
        val ascii = buildString(input.length) {
            for (ch in input) {
                when {
                    ch in ' '..'~' -> append(ch)
                    ch == '₹' -> append("Rs.")
                    ch == '—' || ch == '–' -> append('-')
                    ch == '…' -> append("...")
                }
            }
        }.trim().ifEmpty { "Item" }
        return if (ascii.length > maxLen) ascii.take(maxLen) else ascii
    }
}
