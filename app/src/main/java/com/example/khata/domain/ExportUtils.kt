package com.example.khata.domain

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.widget.Toast
import androidx.core.content.FileProvider
import com.example.khata.data.AccountFlow
import com.example.khata.data.CategoryDetail
import com.example.khata.data.EntryEntity
import com.example.khata.data.EntryType
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val reportDateFmt = SimpleDateFormat("MMM d", Locale.US)
private val reportGenFmt = SimpleDateFormat("d MMM yyyy, h:mm a", Locale.US)

private val REPORT_PALETTE = listOf(
    Color.parseColor("#4F46E5"),
    Color.parseColor("#10B981"),
    Color.parseColor("#818CF8"),
    Color.parseColor("#E11D48"),
    Color.parseColor("#F59E0B"),
    Color.parseColor("#0EA5E9"),
    Color.parseColor("#8B5CF6"),
    Color.parseColor("#64748B"),
)

/** Clean structured snapshot passed to both monthly PDF and photo exports. */
data class MonthlyReportExport(
    val title: String,
    val personalSpend: Long,
    val peerLent: Long,
    val recovered: Long,
    val categories: List<CategoryDetail>,
    val budgets: Map<String, Long?>,
    val accounts: List<AccountFlow>,
    val topPeers: List<PeerSummary>,
    val entries: List<EntryEntity>,
) {
    val totalOutflow: Long get() = personalSpend + peerLent
}

data class PeerSummary(
    val name: String,
    val gave: Long,
    val got: Long,
) {
    val volume: Long get() = gave + got
}

/**
 * Generates a structured A4 monthly analysis PDF with summary cards, personal vs peer split bar,
 * category breakdown with progress bars, accounts summary, top counterparties, and transaction log.
 */
fun shareMonthlyReportPdf(context: Context, report: MonthlyReportExport) {
    try {
        val doc = PdfDocument()
        val pageWidth = 595
        val pageHeight = 842
        val margin = 36f
        val contentWidth = pageWidth - margin * 2

        val primary = Color.parseColor("#4F46E5")
        val credit = Color.parseColor("#059669")
        val debit = Color.parseColor("#E11D48")
        val ink = Color.parseColor("#0F172A")
        val muted = Color.parseColor("#64748B")
        val border = Color.parseColor("#E4E7EF")
        val cardBg = Color.parseColor("#F8FAFC")

        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = border
            strokeWidth = 1f
        }
        val boldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ink
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ink
            typeface = Typeface.DEFAULT
        }
        val mutedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = muted
            typeface = Typeface.DEFAULT
        }

        var pageNum = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
        var canvas = page.canvas

        fun nextPage() {
            doc.finishPage(page)
            pageNum++
            page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
            canvas = page.canvas
        }

        // Top accent header banner
        fillPaint.color = primary
        canvas.drawRoundRect(RectF(margin, 32f, pageWidth - margin, 94f), 14f, 14f, fillPaint)
        boldPaint.color = Color.WHITE
        boldPaint.textSize = 18f
        canvas.drawText("Khata Monthly Report — ${report.title}", margin + 18f, 60f, boldPaint)
        mutedPaint.color = Color.parseColor("#E0E7FF")
        mutedPaint.textSize = 10f
        canvas.drawText(
            "${report.entries.size} entries  •  Generated ${reportGenFmt.format(Date())}",
            margin + 18f,
            79f,
            mutedPaint
        )

        var y = 114f

        // 4 Summary Metric Cards
        val gap = 10f
        val boxW = (contentWidth - gap * 3) / 4f
        val metrics = listOf(
            Triple("Total Outflow", formatPaise(report.totalOutflow), ink),
            Triple("Personal Spend", formatPaise(report.personalSpend), primary),
            Triple("Peer Lent", formatPaise(report.peerLent), debit),
            Triple("Recovered", formatPaise(report.recovered), credit),
        )
        metrics.forEachIndexed { idx, (label, value, color) ->
            val left = margin + idx * (boxW + gap)
            val rect = RectF(left, y, left + boxW, y + 54f)
            fillPaint.color = cardBg
            canvas.drawRoundRect(rect, 10f, 10f, fillPaint)
            canvas.drawRoundRect(rect, 10f, 10f, strokePaint)
            mutedPaint.color = muted
            mutedPaint.textSize = 9f
            canvas.drawText(label, left + 10f, y + 19f, mutedPaint)
            boldPaint.color = color
            boldPaint.textSize = 13.5f
            canvas.drawText(clipText(value, boldPaint, boxW - 20f), left + 10f, y + 40f, boldPaint)
        }
        y += 70f

        // Outflow Split Bar
        val outflow = report.totalOutflow
        val personalPct = if (outflow <= 0) 0 else ((report.personalSpend * 100) / outflow).toInt()
        val peerPct = if (outflow <= 0) 0 else 100 - personalPct
        boldPaint.color = primary
        boldPaint.textSize = 10.5f
        canvas.drawText("OUTFLOW SPLIT", margin, y, boldPaint)
        y += 10f
        fillPaint.color = Color.parseColor("#EEF1F6")
        canvas.drawRoundRect(RectF(margin, y, pageWidth - margin, y + 10f), 5f, 5f, fillPaint)
        if (outflow > 0) {
            fillPaint.color = credit
            canvas.drawRoundRect(RectF(margin, y, pageWidth - margin, y + 10f), 5f, 5f, fillPaint)
            val personalW = contentWidth * (report.personalSpend.toFloat() / outflow).coerceIn(0f, 1f)
            if (personalW > 0f) {
                fillPaint.color = primary
                canvas.drawRoundRect(RectF(margin, y, margin + personalW, y + 10f), 5f, 5f, fillPaint)
            }
        }
        y += 24f
        mutedPaint.color = muted
        mutedPaint.textSize = 9.5f
        canvas.drawText(
            "Personal: $personalPct% (${formatPaise(report.personalSpend)})    •    Peer lent: $peerPct% (${formatPaise(report.peerLent)})",
            margin,
            y,
            mutedPaint
        )
        y += 24f

        // Spending by Category
        boldPaint.color = primary
        boldPaint.textSize = 10.5f
        canvas.drawText("SPENDING BY CATEGORY", margin, y, boldPaint)
        y += 14f
        if (report.categories.isEmpty()) {
            mutedPaint.color = muted
            mutedPaint.textSize = 10f
            canvas.drawText("No personal expenses recorded in ${report.title}.", margin, y + 4f, mutedPaint)
            y += 20f
        } else {
            val maxCat = (report.categories.maxOfOrNull { it.total } ?: 1L).coerceAtLeast(1L)
            report.categories.forEachIndexed { idx, cat ->
                if (y > pageHeight - 70f) {
                    nextPage()
                    y = 44f
                }
                val color = REPORT_PALETTE[idx % REPORT_PALETTE.size]
                fillPaint.color = color
                canvas.drawCircle(margin + 4f, y - 3f, 4f, fillPaint)
                textPaint.color = ink
                textPaint.textSize = 10f
                canvas.drawText(cat.name, margin + 14f, y, textPaint)
                val pct = (cat.total * 100 / report.personalSpend.coerceAtLeast(1L))
                val budget = report.budgets[cat.name]
                val rightLabel = "${formatPaise(cat.total)}  ($pct%" +
                    (if (budget != null) " of ${formatPaise(budget)})" else ")")
                boldPaint.color = ink
                boldPaint.textSize = 9.5f
                val rw = boldPaint.measureText(rightLabel)
                canvas.drawText(rightLabel, pageWidth - margin - rw, y, boldPaint)
                y += 6f
                fillPaint.color = Color.parseColor("#EEF1F6")
                canvas.drawRoundRect(RectF(margin + 14f, y, pageWidth - margin, y + 5f), 2.5f, 2.5f, fillPaint)
                val ratio = if (budget != null && budget > 0) (cat.total.toFloat() / budget).coerceIn(0f, 1f)
                else cat.total.toFloat() / maxCat
                fillPaint.color = if (budget != null && cat.total > budget) debit else color
                val barW = (contentWidth - 14f) * ratio
                if (barW > 0f) {
                    canvas.drawRoundRect(RectF(margin + 14f, y, margin + 14f + barW, y + 5f), 2.5f, 2.5f, fillPaint)
                }
                y += 18f
            }
        }
        y += 8f

        // Accounts Summary
        if (report.accounts.isNotEmpty()) {
            if (y > pageHeight - 100f) {
                nextPage()
                y = 44f
            }
            boldPaint.color = primary
            boldPaint.textSize = 10.5f
            canvas.drawText("ACCOUNTS BREAKDOWN", margin, y, boldPaint)
            y += 15f
            report.accounts.forEach { acc ->
                if (y > pageHeight - 54f) {
                    nextPage()
                    y = 44f
                }
                val spent = acc.expensePaise + acc.gavePaise
                textPaint.color = ink
                textPaint.textSize = 10f
                canvas.drawText(acc.accountName, margin, y, textPaint)
                mutedPaint.color = muted
                mutedPaint.textSize = 9.5f
                canvas.drawText("Out ${formatPaise(spent)}  •  In ${formatPaise(acc.gotPaise)}", margin + 170f, y, mutedPaint)
                val netStr = (if (acc.netFlowPaise >= 0) "+" else "") + formatPaise(acc.netFlowPaise)
                boldPaint.color = if (acc.netFlowPaise >= 0) credit else debit
                boldPaint.textSize = 10f
                canvas.drawText(netStr, pageWidth - margin - boldPaint.measureText(netStr), y, boldPaint)
                y += 6f
                canvas.drawLine(margin, y, pageWidth - margin, y, strokePaint)
                y += 14f
            }
            y += 8f
        }

        // Top Counterparties
        if (report.topPeers.isNotEmpty()) {
            if (y > pageHeight - 90f) {
                nextPage()
                y = 44f
            }
            boldPaint.color = primary
            boldPaint.textSize = 10.5f
            canvas.drawText("TOP COUNTERPARTIES", margin, y, boldPaint)
            y += 15f
            report.topPeers.forEachIndexed { idx, p ->
                if (y > pageHeight - 54f) {
                    nextPage()
                    y = 44f
                }
                textPaint.color = ink
                textPaint.textSize = 10f
                canvas.drawText("${idx + 1}. ${p.name}", margin, y, textPaint)
                mutedPaint.color = muted
                mutedPaint.textSize = 9.5f
                canvas.drawText("Gave ${formatPaise(p.gave)}  •  Got ${formatPaise(p.got)}", margin + 170f, y, mutedPaint)
                val vol = formatPaise(p.volume)
                boldPaint.color = ink
                boldPaint.textSize = 10f
                canvas.drawText(vol, pageWidth - margin - boldPaint.measureText(vol), y, boldPaint)
                y += 6f
                canvas.drawLine(margin, y, pageWidth - margin, y, strokePaint)
                y += 14f
            }
            y += 10f
        }

        // Transactions Log
        if (y > pageHeight - 90f) {
            nextPage()
            y = 44f
        }
        boldPaint.color = primary
        boldPaint.textSize = 10.5f
        canvas.drawText("TRANSACTIONS (${report.entries.size})", margin, y, boldPaint)
        y += 16f
        if (report.entries.isEmpty()) {
            mutedPaint.color = muted
            mutedPaint.textSize = 10f
            canvas.drawText("No entries recorded in ${report.title}.", margin, y, mutedPaint)
        } else {
            report.entries.forEach { e ->
                if (y > pageHeight - 44f) {
                    nextPage()
                    y = 44f
                }
                val date = reportDateFmt.format(Date(e.timestamp))
                val desc = e.note.ifBlank { e.contactNameSnap ?: e.category }
                val meta = "$date  •  ${e.accountName}  •  ${e.category}"
                textPaint.color = ink
                textPaint.textSize = 9.5f
                canvas.drawText(clipText(desc, textPaint, 240f), margin, y, textPaint)
                mutedPaint.color = muted
                mutedPaint.textSize = 8.5f
                canvas.drawText(clipText(meta, mutedPaint, 195f), margin + 246f, y, mutedPaint)
                val amtStr = (if (e.type == EntryType.GOT) "+" else "−") + formatPaise(e.amountPaise)
                boldPaint.color = when (e.type) {
                    EntryType.GOT -> credit
                    EntryType.GAVE -> debit
                    EntryType.EXPENSE -> ink
                }
                boldPaint.textSize = 9.5f
                canvas.drawText(amtStr, pageWidth - margin - boldPaint.measureText(amtStr), y, boldPaint)
                y += 15f
            }
        }

        doc.finishPage(page)

        val safeName = "khata-report-${report.title}.pdf".replace(Regex("[^a-zA-Z0-9._-]"), "_")
        val out = File(context.cacheDir, safeName)
        out.outputStream().use { doc.writeTo(it) }
        doc.close()

        val uri = FileProvider.getUriForFile(context, "${context.packageName}.provider", out)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "Khata Report — ${report.title}")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Share Monthly PDF"))
    } catch (_: Exception) {
        Toast.makeText(context, "Unable to generate PDF.", Toast.LENGTH_SHORT).show()
    }
}

/**
 * Renders the structured monthly report into a crisp 1080px-wide PNG Bitmap
 * (usable directly for sharing as a photo AND for automated visual inspection).
 */
fun renderMonthlyReportBitmap(report: MonthlyReportExport): Bitmap {
    val width = 1080
    val pad = 48f
    val contentW = width - pad * 2

    val catRows = report.categories.size.coerceAtLeast(1)
    val accRows = report.accounts.size
    val peerRows = report.topPeers.size
    var height = (pad + 200f + 128f * 2 + 20f + 28f).toInt()
    height += (92f + catRows * 80f + 28f).toInt()
    if (accRows > 0) height += (88f + accRows * 68f + 28f).toInt()
    if (peerRows > 0) height += (88f + peerRows * 68f + 28f).toInt()
    height += 92

    val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)

    val primary = Color.parseColor("#4F46E5")
    val credit = Color.parseColor("#059669")
    val debit = Color.parseColor("#E11D48")
    val ink = Color.parseColor("#0F172A")
    val muted = Color.parseColor("#64748B")
    val bg = Color.parseColor("#F5F6FA")
    val border = Color.parseColor("#E4E7EF")

    canvas.drawColor(bg)

    val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        color = border
        strokeWidth = 2f
    }
    val bold = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    val text = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = Typeface.DEFAULT }

    // Header Card
    fill.color = primary
    canvas.drawRoundRect(RectF(pad, pad, width - pad, pad + 168f), 32f, 32f, fill)
    bold.color = Color.WHITE
    bold.textSize = 44f
    canvas.drawText("Khata Monthly Report", pad + 36f, pad + 72f, bold)
    text.color = Color.parseColor("#E0E7FF")
    text.textSize = 28f
    canvas.drawText("${report.title}  •  ${report.entries.size} entries", pad + 36f, pad + 122f, text)

    var y = pad + 200f

    // 2x2 Summary Cards
    val gap = 20f
    val cardW = (contentW - gap) / 2f
    val cardH = 128f
    val cells = listOf(
        Triple("Total Outflow", formatPaise(report.totalOutflow), ink),
        Triple("Recovered", formatPaise(report.recovered), credit),
        Triple("Personal Spend", formatPaise(report.personalSpend), primary),
        Triple("Peer Lent", formatPaise(report.peerLent), debit),
    )
    cells.forEachIndexed { i, (label, value, color) ->
        val col = i % 2
        val row = i / 2
        val l = pad + col * (cardW + gap)
        val t = y + row * (cardH + gap)
        fill.color = Color.WHITE
        canvas.drawRoundRect(RectF(l, t, l + cardW, t + cardH), 24f, 24f, fill)
        canvas.drawRoundRect(RectF(l, t, l + cardW, t + cardH), 24f, 24f, stroke)
        text.color = muted
        text.textSize = 24f
        canvas.drawText(label, l + 28f, t + 46f, text)
        bold.color = color
        bold.textSize = 40f
        canvas.drawText(clipText(value, bold, cardW - 56f), l + 28f, t + 98f, bold)
    }
    y += cardH * 2 + gap + 28f

    // Category Card
    val catCardH = 92f + catRows * 80f
    fill.color = Color.WHITE
    canvas.drawRoundRect(RectF(pad, y, width - pad, y + catCardH), 28f, 28f, fill)
    canvas.drawRoundRect(RectF(pad, y, width - pad, y + catCardH), 28f, 28f, stroke)
    bold.color = ink
    bold.textSize = 30f
    canvas.drawText("Spending by Category", pad + 32f, y + 54f, bold)
    var cy = y + 106f
    if (report.categories.isEmpty()) {
        text.color = muted
        text.textSize = 24f
        canvas.drawText("No personal expenses recorded.", pad + 32f, cy + 16f, text)
    } else {
        val maxCat = (report.categories.maxOfOrNull { it.total } ?: 1L).coerceAtLeast(1L)
        report.categories.forEachIndexed { idx, cat ->
            val col = REPORT_PALETTE[idx % REPORT_PALETTE.size]
            fill.color = col
            canvas.drawCircle(pad + 42f, cy - 8f, 10f, fill)
            text.color = ink
            text.textSize = 26f
            canvas.drawText(clipText(cat.name, text, 520f), pad + 68f, cy, text)
            val pct = (cat.total * 100 / report.personalSpend.coerceAtLeast(1L))
            val rText = "${formatPaise(cat.total)} ($pct%)"
            bold.color = ink
            bold.textSize = 26f
            canvas.drawText(rText, width - pad - 32f - bold.measureText(rText), cy, bold)
            val barLeft = pad + 68f
            val barRight = width - pad - 32f
            val barTop = cy + 16f
            fill.color = Color.parseColor("#EEF1F6")
            canvas.drawRoundRect(RectF(barLeft, barTop, barRight, barTop + 12f), 6f, 6f, fill)
            val ratio = (cat.total.toFloat() / maxCat).coerceIn(0f, 1f)
            fill.color = col
            canvas.drawRoundRect(RectF(barLeft, barTop, barLeft + (barRight - barLeft) * ratio, barTop + 12f), 6f, 6f, fill)
            cy += 80f
        }
    }
    y += catCardH + 28f

    // Accounts Card
    if (report.accounts.isNotEmpty()) {
        val accH = 88f + accRows * 68f
        fill.color = Color.WHITE
        canvas.drawRoundRect(RectF(pad, y, width - pad, y + accH), 28f, 28f, fill)
        canvas.drawRoundRect(RectF(pad, y, width - pad, y + accH), 28f, 28f, stroke)
        bold.color = ink
        bold.textSize = 30f
        canvas.drawText("Accounts Summary", pad + 32f, y + 54f, bold)
        var ay = y + 106f
        report.accounts.forEach { acc ->
            text.color = ink
            text.textSize = 26f
            canvas.drawText(clipText(acc.accountName, text, 340f), pad + 32f, ay, text)
            val spent = acc.expensePaise + acc.gavePaise
            text.color = muted
            text.textSize = 22f
            canvas.drawText("Out ${formatPaise(spent)}  •  In ${formatPaise(acc.gotPaise)}", pad + 380f, ay, text)
            val netStr = (if (acc.netFlowPaise >= 0) "+" else "") + formatPaise(acc.netFlowPaise)
            bold.color = if (acc.netFlowPaise >= 0) credit else debit
            bold.textSize = 26f
            canvas.drawText(netStr, width - pad - 32f - bold.measureText(netStr), ay, bold)
            ay += 68f
        }
        y += accH + 28f
    }

    // Top Counterparties Card
    if (report.topPeers.isNotEmpty()) {
        val pH = 88f + peerRows * 68f
        fill.color = Color.WHITE
        canvas.drawRoundRect(RectF(pad, y, width - pad, y + pH), 28f, 28f, fill)
        canvas.drawRoundRect(RectF(pad, y, width - pad, y + pH), 28f, 28f, stroke)
        bold.color = ink
        bold.textSize = 30f
        canvas.drawText("Top Counterparties", pad + 32f, y + 54f, bold)
        var py = y + 106f
        report.topPeers.forEachIndexed { i, p ->
            text.color = ink
            text.textSize = 26f
            canvas.drawText(clipText("${i + 1}. ${p.name}", text, 420f), pad + 32f, py, text)
            val v = formatPaise(p.volume)
            bold.color = ink
            bold.textSize = 26f
            canvas.drawText(v, width - pad - 32f - bold.measureText(v), py, bold)
            py += 68f
        }
    }

    // Footer
    text.color = muted
    text.textSize = 22f
    val footer = "Generated offline with Khata  •  ${reportGenFmt.format(Date())}"
    canvas.drawText(footer, (width - text.measureText(footer)) / 2f, height - 38f, text)

    return bmp
}

/** Shares the rendered monthly report PNG image via the Android share sheet. */
fun shareMonthlyReportImage(context: Context, report: MonthlyReportExport) {
    try {
        val bmp = renderMonthlyReportBitmap(report)
        val safeName = "khata-report-${report.title}.png".replace(Regex("[^a-zA-Z0-9._-]"), "_")
        val out = File(context.cacheDir, safeName)
        out.outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        bmp.recycle()

        val uri = FileProvider.getUriForFile(context, "${context.packageName}.provider", out)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "Khata Report — ${report.title}")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Share Report Photo"))
    } catch (_: Exception) {
        Toast.makeText(context, "Unable to export report image.", Toast.LENGTH_SHORT).show()
    }
}

/** Generates a clean A4 PDF statement for an individual contact ledger and shares it. */
fun sharePdfStatement(
    context: Context,
    fileName: String,
    title: String,
    subtitle: String,
    summaryLines: List<String>,
    rows: List<String>,
) {
    try {
        val doc = PdfDocument()
        val pageWidth = 595
        val pageHeight = 842
        val margin = 40f

        val titlePaint = Paint().apply {
            color = Color.parseColor("#0F172A")
            textSize = 20f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subtitlePaint = Paint().apply {
            color = Color.parseColor("#475569")
            textSize = 11f
        }
        val sectionPaint = Paint().apply {
            color = Color.parseColor("#4F46E5")
            textSize = 12f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val bodyPaint = Paint().apply {
            color = Color.parseColor("#1E293B")
            textSize = 10.5f
        }
        val dividerPaint = Paint().apply {
            color = Color.parseColor("#E2E8F0")
            strokeWidth = 1f
        }

        var pageNum = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
        var canvas = page.canvas
        var y = 52f

        canvas.drawText(title, margin, y, titlePaint)
        y += 18f
        canvas.drawText(subtitle, margin, y, subtitlePaint)
        y += 14f
        canvas.drawLine(margin, y, pageWidth - margin, y, dividerPaint)
        y += 20f

        if (summaryLines.isNotEmpty()) {
            canvas.drawText("SUMMARY", margin, y, sectionPaint)
            y += 16f
            summaryLines.forEach { line ->
                canvas.drawText(line, margin, y, bodyPaint)
                y += 15f
            }
            y += 10f
            canvas.drawLine(margin, y, pageWidth - margin, y, dividerPaint)
            y += 20f
        }

        canvas.drawText("TRANSACTIONS", margin, y, sectionPaint)
        y += 18f

        val maxWidth = pageWidth - margin * 2
        rows.forEach { line ->
            if (y > pageHeight - 48f) {
                doc.finishPage(page)
                pageNum++
                page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
                canvas = page.canvas
                y = 48f
            }
            val clipped = clipText(line, bodyPaint, maxWidth)
            canvas.drawText(clipped, margin, y, bodyPaint)
            y += 16f
        }
        doc.finishPage(page)

        val safeName = fileName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        val out = File(context.cacheDir, safeName)
        out.outputStream().use { doc.writeTo(it) }
        doc.close()

        val uri = FileProvider.getUriForFile(context, "${context.packageName}.provider", out)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, title)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Share PDF statement"))
    } catch (_: Exception) {
        Toast.makeText(context, "Unable to generate PDF.", Toast.LENGTH_SHORT).show()
    }
}

private fun clipText(text: String, paint: Paint, maxWidth: Float): String {
    if (paint.measureText(text) <= maxWidth) return text
    val count = paint.breakText(text, true, maxWidth - paint.measureText("…"), null)
    return if (count > 0) text.substring(0, count) + "…" else text
}

/** Sends an SMS reminder if an SMS app is available, falling back to generic share sheet. */
fun sendPaymentReminder(context: Context, phone: String, message: String) {
    val sms = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:$phone")).putExtra("sms_body", message)
    try {
        context.startActivity(sms)
    } catch (_: ActivityNotFoundException) {
        try {
            val share = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, message)
            context.startActivity(Intent.createChooser(share, "Send reminder"))
        } catch (_: Exception) {
            Toast.makeText(context, "No messaging app found.", Toast.LENGTH_SHORT).show()
        }
    }
}

/** Opens the phone dialer safely. */
fun dialPhoneSafe(context: Context, phone: String) {
    try {
        context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone")))
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(context, "No phone dialer available.", Toast.LENGTH_SHORT).show()
    }
}
