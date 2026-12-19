package com.nottin.app.ui

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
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
import androidx.core.content.FileProvider
import com.nottin.app.data.Client
import com.nottin.app.data.Expense
import com.nottin.app.data.Repo
import com.nottin.app.data.Work
import java.io.File
import java.io.FileOutputStream
import java.text.NumberFormat
import java.util.Locale

object PdfUtils {

    private const val PAGE_W = 595
    private const val PAGE_H = 842
    private const val MARGIN = 36f

    private val inr = NumberFormat.getCurrencyInstance(Locale("en", "IN")).apply {
        minimumFractionDigits = 0
        maximumFractionDigits = 2
    }

    private fun fmtMoney(v: Double): String = inr.format(v)

    private fun paint(size: Float, color: Int = Color.BLACK, bold: Boolean = false, align: Paint.Align = Paint.Align.LEFT) =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = size
            this.color = color
            typeface = if (bold) Typeface.create(Typeface.DEFAULT, Typeface.BOLD) else Typeface.DEFAULT
            textAlign = align
        }

    private fun trimToWidth(text: String, p: Paint, maxWidth: Float): String {
        if (p.measureText(text) <= maxWidth) return text
        var end = text.length
        while (end > 1 && p.measureText(text.substring(0, end) + "…") > maxWidth) end--
        return text.substring(0, end) + "…"
    }

    // ---------------------------------------------------------------- CLIENT INVOICE PDF

    fun buildClientInvoice(
        client: Client,
        works: List<Work>,
        issuerName: String,
        issuerEmail: String,
    ): PdfDocument {
        val completedWorks = works.filter { it.finished }
        val doc = PdfDocument()
        val now = System.currentTimeMillis()
        val invNo = "INV-${fmtPattern(now, "yyyyMMdd")}-${client.id.take(4).uppercase()}"

        val purple = Color.rgb(109, 40, 217)
        val dark = Color.rgb(24, 24, 27)
        val muted = Color.rgb(100, 100, 115)
        val green = Color.rgb(22, 163, 74)
        val amber = Color.rgb(217, 119, 6)
        val linePaint = Paint().apply { color = Color.rgb(225, 225, 232); strokeWidth = 1f }
        val headerBg = Paint().apply { color = Color.rgb(244, 240, 255) }
        val accentPaint = Paint().apply { color = purple }

        var pageNum = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, pageNum).create())
        var c: Canvas = page.canvas
        var y = 0f

        fun drawHeader() {
            c.drawRect(0f, 0f, PAGE_W.toFloat(), 14f, accentPaint)
            y = 48f
            c.drawText("NOTTIN", MARGIN, y, paint(22f, purple, bold = true))
            c.drawText("INVOICE", PAGE_W - MARGIN, y, paint(22f, dark, bold = true, align = Paint.Align.RIGHT))
            y += 18f
            c.drawText(issuerName.ifBlank { "Nottin Freelance" }, MARGIN, y, paint(11f, dark, bold = true))
            c.drawText("Invoice #: $invNo", PAGE_W - MARGIN, y, paint(10f, muted, align = Paint.Align.RIGHT))
            y += 15f
            c.drawText(issuerEmail.ifBlank { Repo.SUPPORT_EMAIL }, MARGIN, y, paint(10f, muted))
            c.drawText("Date: ${fmtDate(now)}", PAGE_W - MARGIN, y, paint(10f, muted, align = Paint.Align.RIGHT))
            val wa = Repo.SUPPORT_WHATSAPP
            if (wa.filter { it.isDigit() }.length >= 10 && !wa.contains("X")) {
                y += 14f
                c.drawText("Phone / WhatsApp: $wa", MARGIN, y, paint(10f, muted))
            }
            y += 18f
            c.drawLine(MARGIN, y, PAGE_W - MARGIN, y, linePaint)
            y += 20f

            c.drawText("BILL TO", MARGIN, y, paint(9f, muted, bold = true))
            y += 16f
            c.drawText(client.name, MARGIN, y, paint(14f, dark, bold = true))
            if (client.phone.isNotBlank()) {
                y += 15f
                c.drawText("Phone: ${client.phone}", MARGIN, y, paint(10f, muted))
            }
            y += 22f
        }

        fun drawTableHeader() {
            c.drawRect(MARGIN, y, PAGE_W - MARGIN, y + 24f, headerBg)
            val ty = y + 16f
            c.drawText("#", MARGIN + 6f, ty, paint(9.5f, purple, bold = true))
            c.drawText("Work / Category", MARGIN + 28f, ty, paint(9.5f, purple, bold = true))
            c.drawText("Status", MARGIN + 235f, ty, paint(9.5f, purple, bold = true))
            c.drawText("Amount", MARGIN + 365f, ty, paint(9.5f, purple, bold = true, align = Paint.Align.RIGHT))
            c.drawText("Received", MARGIN + 445f, ty, paint(9.5f, purple, bold = true, align = Paint.Align.RIGHT))
            c.drawText("Pending", PAGE_W - MARGIN - 6f, ty, paint(9.5f, purple, bold = true, align = Paint.Align.RIGHT))
            y += 30f
        }

        drawHeader()
        drawTableHeader()

        if (completedWorks.isEmpty()) {
            y += 14f
            c.drawText("No completed works for this client yet.", MARGIN + 6f, y, paint(11f, muted))
            y += 24f
        } else {
            completedWorks.forEachIndexed { idx, w ->
                if (y > PAGE_H - 130f) {
                    doc.finishPage(page)
                    pageNum++
                    page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, pageNum).create())
                    c = page.canvas
                    c.drawRect(0f, 0f, PAGE_W.toFloat(), 8f, accentPaint)
                    y = 40f
                    c.drawText("$invNo (continued - page $pageNum)", MARGIN, y, paint(10f, muted))
                    y += 16f
                    drawTableHeader()
                }
                val rowPaint = paint(10f, dark)
                val subPaint = paint(8.5f, muted)
                val statusStr = when {
                    !w.finished && w.pending > 0 -> "Work & Cash Due"
                    !w.finished -> "Work Pending"
                    w.amount <= 0 -> "Amount TBD"
                    w.pending > 0 -> "Cash Due"
                    else -> "Done & Paid"
                }
                val addStr = if (w.createdAt > 0L) "Added: ${fmtPattern(w.createdAt, "dd MMM yy")}" else ""
                val doneStr = if (w.completedAt != null) "Completed: ${fmtPattern(w.completedAt, "dd MMM yy")}" else "Completed"
                val dateLine = if (addStr.isNotEmpty()) "$addStr • $doneStr" else doneStr
                c.drawText("${idx + 1}", MARGIN + 6f, y + 12f, rowPaint)
                c.drawText(trimToWidth("${w.title} (${w.category})", rowPaint, 198f), MARGIN + 28f, y + 12f, rowPaint)
                c.drawText(trimToWidth(dateLine, subPaint, 198f), MARGIN + 28f, y + 24f, subPaint)
                c.drawText(statusStr, MARGIN + 235f, y + 12f, paint(9f, if (w.pending > 0 || !w.finished || w.amount <= 0) amber else green, bold = true))
                c.drawText(if (w.amount > 0) fmtMoney(w.amount) else "TBD", MARGIN + 365f, y + 12f, paint(10f, if (w.amount > 0) dark else muted, align = Paint.Align.RIGHT))
                c.drawText(fmtMoney(w.received), MARGIN + 445f, y + 12f, paint(10f, green, align = Paint.Align.RIGHT))
                c.drawText(if (w.amount > 0) fmtMoney(w.pending) else "TBD", PAGE_W - MARGIN - 6f, y + 12f, paint(10f, if (w.pending > 0) amber else muted, bold = w.pending > 0, align = Paint.Align.RIGHT))
                y += 32f
                c.drawLine(MARGIN, y, PAGE_W - MARGIN, y, linePaint)
                y += 6f
            }
        }

        y += 14f
        if (y > PAGE_H - 120f) {
            doc.finishPage(page)
            pageNum++
            page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, pageNum).create())
            c = page.canvas
            y = 48f
        }

        val totalAmt = completedWorks.sumOf { it.amount }
        val totalRec = completedWorks.sumOf { it.received }
        val totalPen = completedWorks.sumOf { it.pending }

        val boxLeft = PAGE_W - MARGIN - 230f
        c.drawRect(boxLeft, y, PAGE_W - MARGIN, y + 82f, headerBg)
        c.drawText("Total Amount", boxLeft + 12f, y + 22f, paint(10.5f, muted))
        c.drawText(fmtMoney(totalAmt), PAGE_W - MARGIN - 12f, y + 22f, paint(11f, dark, bold = true, align = Paint.Align.RIGHT))
        c.drawText("Total Received", boxLeft + 12f, y + 44f, paint(10.5f, muted))
        c.drawText(fmtMoney(totalRec), PAGE_W - MARGIN - 12f, y + 44f, paint(11f, green, bold = true, align = Paint.Align.RIGHT))
        c.drawText("Balance Pending", boxLeft + 12f, y + 68f, paint(12f, purple, bold = true))
        c.drawText(fmtMoney(totalPen), PAGE_W - MARGIN - 12f, y + 68f, paint(13f, if (totalPen > 0) amber else green, bold = true, align = Paint.Align.RIGHT))

        c.drawText("Generated via Nottin • Thank you for your business!", MARGIN, PAGE_H - 28f, paint(9.5f, muted))
        doc.finishPage(page)
        return doc
    }

    // ---------------------------------------------------------------- MONTHLY WORKS REPORT PDF

    fun buildMonthlyWorksReport(
        monthLabel: String,
        worksInMonth: List<Work>,
        earnedInMonth: Double,
        spentInMonth: Double,
        expensesInMonth: List<Expense> = emptyList(),
        clientNameLookup: (Work) -> String,
        userName: String,
        userEmail: String,
    ): PdfDocument {
        val doc = PdfDocument()
        val now = System.currentTimeMillis()
        val purple = Color.rgb(109, 40, 217)
        val dark = Color.rgb(24, 24, 27)
        val muted = Color.rgb(100, 100, 115)
        val green = Color.rgb(22, 163, 74)
        val amber = Color.rgb(217, 119, 6)
        val red = Color.rgb(220, 38, 38)
        val linePaint = Paint().apply { color = Color.rgb(225, 225, 232); strokeWidth = 1f }
        val boxBg = Paint().apply { color = Color.rgb(244, 240, 255) }
        val accentPaint = Paint().apply { color = purple }

        val totalMonthWorkAmt = worksInMonth.sumOf { it.amount }
        val totalMonthPending = worksInMonth.sumOf { it.pending }
        val totalMonthReceivedOnWorks = worksInMonth.sumOf { it.received }
        val netProfit = earnedInMonth - spentInMonth

        var pageNum = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, pageNum).create())
        var c: Canvas = page.canvas
        var y = 0f

        fun newPage() {
            doc.finishPage(page)
            pageNum++
            page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, pageNum).create())
            c = page.canvas
            c.drawRect(0f, 0f, PAGE_W.toFloat(), 8f, accentPaint)
            y = 40f
            c.drawText("Monthly Report • $monthLabel (page $pageNum)", MARGIN, y, paint(10f, muted))
            y += 16f
        }

        fun drawHeader() {
            c.drawRect(0f, 0f, PAGE_W.toFloat(), 14f, accentPaint)
            y = 48f
            c.drawText("NOTTIN • MONTHLY REPORT", MARGIN, y, paint(18f, purple, bold = true))
            c.drawText(monthLabel, PAGE_W - MARGIN, y, paint(16f, dark, bold = true, align = Paint.Align.RIGHT))
            y += 18f
            c.drawText(userName.ifBlank { userEmail }, MARGIN, y, paint(10.5f, dark, bold = true))
            c.drawText("Printed: ${fmtDate(now)}", PAGE_W - MARGIN, y, paint(10f, muted, align = Paint.Align.RIGHT))
            if (userEmail.isNotBlank()) {
                y += 14f
                c.drawText(userEmail, MARGIN, y, paint(10f, muted))
            }
            y += 16f

            // Summary strip (5 metrics across 2 clean rows)
            c.drawRect(MARGIN, y, PAGE_W - MARGIN, y + 114f, boxBg)
            val colW3 = (PAGE_W - MARGIN * 2) / 3f
            val row1Labels = listOf("Total Works Amount", "Received (Month)", "Work Pending")
            val row1Values = listOf(fmtMoney(totalMonthWorkAmt), fmtMoney(earnedInMonth), fmtMoney(totalMonthPending))
            val row1Colors = listOf(purple, green, amber)
            for (i in 0..2) {
                val x = MARGIN + colW3 * i + 12f
                c.drawText(row1Labels[i], x, y + 20f, paint(8.5f, muted, bold = true))
                c.drawText(row1Values[i], x, y + 42f, paint(13f, row1Colors[i], bold = true))
            }

            c.drawLine(MARGIN + 12f, y + 56f, PAGE_W - MARGIN - 12f, y + 56f, linePaint)

            val colW2 = (PAGE_W - MARGIN * 2) / 2f
            c.drawText("Total Expenses ($monthLabel)", MARGIN + 12f, y + 76f, paint(8.5f, muted, bold = true))
            c.drawText(fmtMoney(spentInMonth), MARGIN + 12f, y + 99f, paint(14f, red, bold = true))
            c.drawText("Net Profit (Received − Expenses)", MARGIN + colW2 + 12f, y + 76f, paint(8.5f, muted, bold = true))
            c.drawText(fmtMoney(netProfit), MARGIN + colW2 + 12f, y + 99f, paint(14f, if (netProfit >= 0) green else red, bold = true))

            y += 130f
        }

        fun drawTableHeader() {
            c.drawRect(MARGIN, y, PAGE_W - MARGIN, y + 24f, boxBg)
            val ty = y + 16f
            c.drawText("#", MARGIN + 6f, ty, paint(9.5f, purple, bold = true))
            c.drawText("Work & Client", MARGIN + 26f, ty, paint(9.5f, purple, bold = true))
            c.drawText("Status", MARGIN + 235f, ty, paint(9.5f, purple, bold = true))
            c.drawText("Amount", MARGIN + 365f, ty, paint(9.5f, purple, bold = true, align = Paint.Align.RIGHT))
            c.drawText("Received", MARGIN + 445f, ty, paint(9.5f, purple, bold = true, align = Paint.Align.RIGHT))
            c.drawText("Pending", PAGE_W - MARGIN - 6f, ty, paint(9.5f, purple, bold = true, align = Paint.Align.RIGHT))
            y += 30f
        }

        drawHeader()
        drawTableHeader()

        if (worksInMonth.isEmpty()) {
            y += 14f
            c.drawText("No works created in $monthLabel.", MARGIN + 6f, y, paint(11f, muted))
            y += 24f
        } else {
            worksInMonth.forEachIndexed { idx, w ->
                if (y > PAGE_H - 110f) {
                    newPage()
                    drawTableHeader()
                }
                val rowPaint = paint(10f, dark)
                val subPaint = paint(8.5f, muted)
                val statusStr = when {
                    !w.finished && w.pending > 0 -> "Work & Cash"
                    !w.finished -> "Work Pending"
                    w.amount <= 0 -> "Amount TBD"
                    w.pending > 0 -> "Cash Pending"
                    else -> "Completed"
                }
                val dateMeta = buildString {
                    if (w.createdAt > 0L) append("Added ${fmtPattern(w.createdAt, "dd MMM yy")}")
                    if (w.finished && w.completedAt != null) {
                        if (isNotEmpty()) append(" • ")
                        append("Done ${fmtPattern(w.completedAt, "dd MMM yy")}")
                    }
                }
                c.drawText("${idx + 1}", MARGIN + 6f, y + 12f, rowPaint)
                c.drawText(trimToWidth("${w.title} • ${clientNameLookup(w)}", rowPaint, 198f), MARGIN + 26f, y + 12f, rowPaint)
                c.drawText(trimToWidth(dateMeta, subPaint, 198f), MARGIN + 26f, y + 24f, subPaint)
                c.drawText(statusStr, MARGIN + 235f, y + 12f, paint(9f, if (!w.finished || w.pending > 0 || w.amount <= 0) amber else green, bold = true))
                c.drawText(if (w.amount > 0) fmtMoney(w.amount) else "TBD", MARGIN + 365f, y + 12f, paint(10f, if (w.amount > 0) dark else muted, align = Paint.Align.RIGHT))
                c.drawText(fmtMoney(w.received), MARGIN + 445f, y + 12f, paint(10f, green, align = Paint.Align.RIGHT))
                c.drawText(if (w.amount > 0) fmtMoney(w.pending) else "TBD", PAGE_W - MARGIN - 6f, y + 12f, paint(10f, if (w.pending > 0) amber else muted, bold = w.pending > 0, align = Paint.Align.RIGHT))
                y += 32f
                c.drawLine(MARGIN, y, PAGE_W - MARGIN, y, linePaint)
                y += 6f
            }
        }

        // Grand Total Row
        if (y > PAGE_H - 130f) newPage()
        y += 8f
        c.drawRect(MARGIN, y, PAGE_W - MARGIN, y + 30f, boxBg)
        c.drawText("WORKS TOTAL (${worksInMonth.size})", MARGIN + 10f, y + 20f, paint(10.5f, purple, bold = true))
        c.drawText(fmtMoney(totalMonthWorkAmt), MARGIN + 365f, y + 20f, paint(10.5f, dark, bold = true, align = Paint.Align.RIGHT))
        c.drawText(fmtMoney(totalMonthReceivedOnWorks), MARGIN + 445f, y + 20f, paint(10.5f, green, bold = true, align = Paint.Align.RIGHT))
        c.drawText(fmtMoney(totalMonthPending), PAGE_W - MARGIN - 6f, y + 20f, paint(10.5f, amber, bold = true, align = Paint.Align.RIGHT))
        y += 46f

        // Expenses Section
        if (expensesInMonth.isNotEmpty()) {
            if (y > PAGE_H - 120f) newPage()
            c.drawText("EXPENSES (${expensesInMonth.size})", MARGIN, y, paint(11f, purple, bold = true))
            y += 10f
            c.drawRect(MARGIN, y, PAGE_W - MARGIN, y + 24f, boxBg)
            val ty = y + 16f
            c.drawText("#", MARGIN + 6f, ty, paint(9.5f, purple, bold = true))
            c.drawText("Category / Description", MARGIN + 26f, ty, paint(9.5f, purple, bold = true))
            c.drawText("Date", MARGIN + 360f, ty, paint(9.5f, purple, bold = true))
            c.drawText("Amount", PAGE_W - MARGIN - 6f, ty, paint(9.5f, purple, bold = true, align = Paint.Align.RIGHT))
            y += 30f

            expensesInMonth.forEachIndexed { idx, e ->
                if (y > PAGE_H - 90f) newPage()
                val label = if (e.description.isNotBlank()) "${e.category} • ${e.description}" else e.category
                c.drawText("${idx + 1}", MARGIN + 6f, y + 12f, paint(10f, dark))
                c.drawText(trimToWidth(label, paint(10f, dark), 320f), MARGIN + 26f, y + 12f, paint(10f, dark))
                c.drawText(fmtDate(e.date), MARGIN + 360f, y + 12f, paint(9.5f, muted))
                c.drawText(fmtMoney(e.amount), PAGE_W - MARGIN - 6f, y + 12f, paint(10f, red, bold = true, align = Paint.Align.RIGHT))
                y += 22f
                c.drawLine(MARGIN, y, PAGE_W - MARGIN, y, linePaint)
                y += 6f
            }
            y += 6f
        }

        // Expenses & Net Profit Footer Summary Box
        if (y > PAGE_H - 96f) newPage()
        c.drawRect(MARGIN, y, PAGE_W - MARGIN, y + 54f, boxBg)
        c.drawText("Total Expenses: ${fmtMoney(spentInMonth)}", MARGIN + 12f, y + 22f, paint(10.5f, red, bold = true))
        c.drawText("Received in $monthLabel: ${fmtMoney(earnedInMonth)}", MARGIN + 12f, y + 42f, paint(10f, green, bold = true))
        c.drawText("NET PROFIT", PAGE_W - MARGIN - 12f, y + 20f, paint(9.5f, muted, bold = true, align = Paint.Align.RIGHT))
        c.drawText(fmtMoney(netProfit), PAGE_W - MARGIN - 12f, y + 42f, paint(14f, if (netProfit >= 0) green else red, bold = true, align = Paint.Align.RIGHT))

        c.drawText("Generated via Nottin • $monthLabel Report", MARGIN, PAGE_H - 24f, paint(9.5f, muted))
        doc.finishPage(page)
        return doc
    }

    // ---------------------------------------------------------------- PRINT & SHARE HELPERS

    fun printPdf(ctx: Context, jobName: String, buildDoc: () -> PdfDocument) {
        val pm = ctx.getSystemService(Context.PRINT_SERVICE) as PrintManager
        val adapter = object : PrintDocumentAdapter() {
            private var doc: PdfDocument? = null

            override fun onLayout(
                oldAttributes: PrintAttributes?,
                newAttributes: PrintAttributes,
                cancellationSignal: CancellationSignal?,
                callback: LayoutResultCallback,
                extras: Bundle?,
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback.onLayoutCancelled()
                    return
                }
                doc?.close()
                doc = buildDoc()
                val info = PrintDocumentInfo.Builder("$jobName.pdf")
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .setPageCount(doc?.pages?.size ?: 1)
                    .build()
                callback.onLayoutFinished(info, true)
            }

            override fun onWrite(
                pages: Array<out PageRange>,
                destination: ParcelFileDescriptor,
                cancellationSignal: CancellationSignal?,
                callback: WriteResultCallback,
            ) {
                try {
                    FileOutputStream(destination.fileDescriptor).use { out ->
                        doc?.writeTo(out)
                    }
                    callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                } catch (e: Exception) {
                    callback.onWriteFailed(e.message)
                } finally {
                    doc?.close()
                    doc = null
                }
            }

            override fun onFinish() {
                doc?.close()
                doc = null
            }
        }
        pm.print(jobName, adapter, PrintAttributes.Builder().setMediaSize(PrintAttributes.MediaSize.ISO_A4).build())
    }

    fun sharePdf(ctx: Context, fileName: String, chooserTitle: String, buildDoc: () -> PdfDocument) {
        val safeName = fileName.replace(Regex("[^A-Za-z0-9._-]"), "_")
        val file = File(ctx.cacheDir, "$safeName.pdf")
        val doc = buildDoc()
        try {
            FileOutputStream(file).use { doc.writeTo(it) }
        } finally {
            doc.close()
        }
        val uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        ctx.startActivity(Intent.createChooser(intent, chooserTitle))
    }
}
