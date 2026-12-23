package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import com.example.data.Bill
import com.example.data.PaymentMethod
import com.example.data.RestaurantSettings
import com.example.data.formatDateKeyDisplay
import com.example.data.formatGstPercent
import com.example.data.formatRupees
import com.example.ui.AppStrings
import com.example.ui.EnglishStrings
import java.io.FileOutputStream

object ReceiptPrinter {

    fun printReceipt(
        context: Context,
        bill: Bill,
        settings: RestaurantSettings,
        strings: AppStrings = EnglishStrings
    ) {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
        val jobName = "${settings.restaurantName} - ${bill.billCode}"
        val adapter = ReceiptPrintAdapter(bill, settings, strings)
        val attributes = PrintAttributes.Builder()
            .setMediaSize(PrintAttributes.MediaSize.ISO_A5)
            .setMinMargins(PrintAttributes.Margins.NO_MARGINS)
            .build()
        printManager.print(jobName, adapter, attributes)
    }

    fun shareReceiptText(
        context: Context,
        bill: Bill,
        settings: RestaurantSettings,
        strings: AppStrings = EnglishStrings
    ) {
        val text = buildPlainTextReceipt(bill, settings, strings)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, strings.receiptSubject(bill.billCode))
            putExtra(Intent.EXTRA_TEXT, text)
        }
        val chooser = Intent.createChooser(intent, strings.shareReceiptChooser)
        chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(chooser)
    }

    fun buildPlainTextReceipt(
        bill: Bill,
        settings: RestaurantSettings,
        strings: AppStrings = EnglishStrings
    ): String {
        val sb = StringBuilder()
        sb.appendLine(settings.restaurantName.uppercase())
        if (settings.address.isNotBlank()) sb.appendLine(settings.address)
        if (settings.phone.isNotBlank()) sb.appendLine(strings.phoneShort(settings.phone))
        if (bill.gstEnabled && bill.gstNumber.isNotBlank()) {
            sb.appendLine("GSTIN: ${bill.gstNumber}")
        }
        sb.appendLine("--------------------------------")
        sb.appendLine("${strings.billNo} : ${bill.billCode}")
        sb.appendLine("${strings.dateLabel}    : ${formatDateKeyDisplay(bill.dateKey)}  ${bill.displayTime}")
        sb.appendLine("--------------------------------")
        for (item in bill.items) {
            val lineLabel = "${strings.foodName(item.name)} x${item.quantity}"
            val amt = formatRupees(item.lineTotalPaise)
            sb.appendLine("$lineLabel  @ ${formatRupees(item.unitPricePaise)}  = $amt")
        }
        sb.appendLine("--------------------------------")
        sb.appendLine("${strings.itemsWord}   : ${bill.itemCount}")
        if (bill.gstEnabled && bill.taxPaise > 0L) {
            val halfPct = formatGstPercent(bill.gstPercent / 2.0)
            sb.appendLine("${strings.subtotal} : ${formatRupees(bill.subtotalPaise)}")
            sb.appendLine("CGST ($halfPct%) : ${formatRupees(bill.cgstPaise)}")
            sb.appendLine("SGST ($halfPct%) : ${formatRupees(bill.sgstPaise)}")
        }
        sb.appendLine("${strings.grandTotalUpper} : ${formatRupees(bill.grandTotalPaise)}")
        sb.appendLine("${strings.paymentMode} : ${strings.paymentMethodLabel(bill.method)} (${strings.paid})")
        if (bill.method == PaymentMethod.CASH) {
            sb.appendLine("${strings.cashReceived} : ${formatRupees(bill.cashReceivedPaise)}")
            sb.appendLine("${strings.balanceReturned}: ${formatRupees(bill.balanceReturnedPaise)}")
        } else if (bill.upiReference.isNotBlank()) {
            sb.appendLine("${strings.upiReference} : ${bill.upiReference}")
        }
        sb.appendLine("--------------------------------")
        if (settings.receiptFooter.isNotBlank()) {
            sb.appendLine(strings.defaultFooterDisplay(settings.receiptFooter))
        }
        return sb.toString()
    }

    private class ReceiptPrintAdapter(
        private val bill: Bill,
        private val settings: RestaurantSettings,
        private val strings: AppStrings
    ) : PrintDocumentAdapter() {

        private var pageWidth = 420
        private var pageHeight = 595

        override fun onLayout(
            oldAttributes: PrintAttributes?,
            newAttributes: PrintAttributes,
            cancellationSignal: CancellationSignal?,
            callback: LayoutResultCallback,
            extras: Bundle?
        ) {
            if (cancellationSignal?.isCanceled == true) {
                callback.onLayoutCancelled()
                return
            }
            val size = newAttributes.mediaSize
            if (size != null) {
                pageWidth = ((size.widthMils / 1000f) * 72f).toInt().coerceAtLeast(300)
                pageHeight = ((size.heightMils / 1000f) * 72f).toInt().coerceAtLeast(420)
            }
            val info = PrintDocumentInfo.Builder("${bill.billCode}.pdf")
                .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                .setPageCount(1)
                .build()
            callback.onLayoutFinished(info, true)
        }

        override fun onWrite(
            pages: Array<out PageRange>?,
            destination: ParcelFileDescriptor,
            cancellationSignal: CancellationSignal?,
            callback: WriteResultCallback
        ) {
            val dynamicHeight = (360 + (bill.items.size * 26)).coerceAtLeast(pageHeight)
            val pdfDoc = PdfDocument()
            val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, dynamicHeight, 1).create()
            val page = pdfDoc.startPage(pageInfo)

            val canvas = page.canvas
            val margin = 28f
            val contentWidth = pageWidth - (margin * 2)
            val rightX = pageWidth - margin
            val centerX = pageWidth / 2f

            val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#111C18")
                textSize = 18f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#51605A")
                textSize = 10f
                textAlign = Paint.Align.CENTER
            }
            val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#111C18")
                textSize = 11f
                typeface = Typeface.MONOSPACE
            }
            val bodyRightPaint = Paint(bodyPaint).apply {
                textAlign = Paint.Align.RIGHT
            }
            val boldLeftPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#111C18")
                textSize = 12f
                typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            }
            val boldRightPaint = Paint(boldLeftPaint).apply {
                textAlign = Paint.Align.RIGHT
            }
            val totalPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#0F6B4B")
                textSize = 15f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val totalRightPaint = Paint(totalPaint).apply {
                textAlign = Paint.Align.RIGHT
            }
            val dashPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#B5C2BC")
                strokeWidth = 1f
                style = Paint.Style.STROKE
                pathEffect = DashPathEffect(floatArrayOf(5f, 4f), 0f)
            }

            var y = 42f
            canvas.drawText(settings.restaurantName.uppercase(), centerX, y, titlePaint)
            y += 16f
            if (settings.address.isNotBlank()) {
                canvas.drawText(settings.address, centerX, y, subPaint)
                y += 13f
            }
            if (settings.phone.isNotBlank()) {
                canvas.drawText(strings.phoneShort(settings.phone), centerX, y, subPaint)
                y += 13f
            }
            if (bill.gstEnabled && bill.gstNumber.isNotBlank()) {
                canvas.drawText("GSTIN: ${bill.gstNumber}", centerX, y, subPaint)
                y += 13f
            }
            y += 8f
            canvas.drawLine(margin, y, rightX, y, dashPaint)
            y += 18f

            canvas.drawText("${strings.billNo}: ${bill.billCode}", margin, y, boldLeftPaint)
            canvas.drawText(strings.paid, rightX, y, boldRightPaint)
            y += 16f
            canvas.drawText("${strings.dateLabel}: ${formatDateKeyDisplay(bill.dateKey)}", margin, y, bodyPaint)
            canvas.drawText(bill.displayTime, rightX, y, bodyRightPaint)
            y += 12f
            canvas.drawLine(margin, y, rightX, y, dashPaint)
            y += 18f

            // Table headers
            canvas.drawText(strings.itemCol, margin, y, boldLeftPaint)
            val qtyX = margin + contentWidth * 0.56f
            val rateX = margin + contentWidth * 0.76f
            val qtyHeader = Paint(boldRightPaint)
            canvas.drawText(strings.qtyCol, qtyX, y, qtyHeader)
            canvas.drawText(strings.rateCol, rateX, y, qtyHeader)
            canvas.drawText(strings.amtCol, rightX, y, boldRightPaint)
            y += 10f
            canvas.drawLine(margin, y, rightX, y, dashPaint)
            y += 18f

            for (item in bill.items) {
                val localizedName = strings.foodName(item.name)
                val displayName = if (localizedName.length > 18) localizedName.take(17) + "…" else localizedName
                canvas.drawText(displayName, margin, y, bodyPaint)
                canvas.drawText("x${item.quantity}", qtyX, y, bodyRightPaint)
                canvas.drawText(formatRupees(item.unitPricePaise), rateX, y, bodyRightPaint)
                canvas.drawText(formatRupees(item.lineTotalPaise), rightX, y, bodyRightPaint)
                y += 20f
            }

            y += 4f
            canvas.drawLine(margin, y, rightX, y, dashPaint)
            y += 20f
            canvas.drawText("${strings.itemsWord}: ${bill.itemCount}", margin, y, bodyPaint)
            y += 18f
            if (bill.gstEnabled && bill.taxPaise > 0L) {
                val halfPct = formatGstPercent(bill.gstPercent / 2.0)
                canvas.drawText(strings.subtotal, margin, y, bodyPaint)
                canvas.drawText(formatRupees(bill.subtotalPaise), rightX, y, bodyRightPaint)
                y += 16f
                canvas.drawText("CGST ($halfPct%)", margin, y, bodyPaint)
                canvas.drawText(formatRupees(bill.cgstPaise), rightX, y, bodyRightPaint)
                y += 16f
                canvas.drawText("SGST ($halfPct%)", margin, y, bodyPaint)
                canvas.drawText(formatRupees(bill.sgstPaise), rightX, y, bodyRightPaint)
                y += 18f
            }
            canvas.drawText(strings.grandTotalUpper, margin, y, totalPaint)
            canvas.drawText(formatRupees(bill.grandTotalPaise), rightX, y, totalRightPaint)
            y += 14f
            canvas.drawLine(margin, y, rightX, y, dashPaint)
            y += 20f

            canvas.drawText(strings.paymentMode, margin, y, bodyPaint)
            canvas.drawText(strings.paymentMethodLabel(bill.method), rightX, y, boldRightPaint)
            y += 18f
            if (bill.method == PaymentMethod.CASH) {
                canvas.drawText(strings.cashReceived, margin, y, bodyPaint)
                canvas.drawText(formatRupees(bill.cashReceivedPaise), rightX, y, bodyRightPaint)
                y += 18f
                canvas.drawText(strings.balanceReturned, margin, y, boldLeftPaint)
                canvas.drawText(formatRupees(bill.balanceReturnedPaise), rightX, y, boldRightPaint)
                y += 18f
            } else if (bill.upiReference.isNotBlank()) {
                canvas.drawText(strings.upiReference, margin, y, bodyPaint)
                canvas.drawText(bill.upiReference, rightX, y, bodyRightPaint)
                y += 18f
            }

            y += 10f
            canvas.drawLine(margin, y, rightX, y, dashPaint)
            y += 24f
            if (settings.receiptFooter.isNotBlank()) {
                canvas.drawText(strings.defaultFooterDisplay(settings.receiptFooter), centerX, y, subPaint)
            }

            pdfDoc.finishPage(page)

            if (cancellationSignal?.isCanceled == true) {
                pdfDoc.close()
                callback.onWriteCancelled()
                return
            }

            try {
                FileOutputStream(destination.fileDescriptor).use { out ->
                    pdfDoc.writeTo(out)
                }
                callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
            } catch (e: Exception) {
                callback.onWriteFailed(e.localizedMessage)
            } finally {
                pdfDoc.close()
            }
        }
    }
}
