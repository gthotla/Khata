package com.example.khata.domain

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.widget.Toast
import androidx.core.content.FileProvider
import com.example.khata.data.EntryEntity
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val csvDateFmt = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)

/** Builds RFC-4180 escaped CSV text for entries. */
fun buildEntriesCsv(entries: List<EntryEntity>): String = buildString {
    appendLine("date,type,amount_rupees,account,contact,category,split,note")
    entries.forEach { e ->
        val rupees = formatPaiseForInput(e.amountPaise).ifEmpty { "0" }
        val account = e.accountName.replace("\"", "\"\"")
        val contact = (e.contactNameSnap ?: "").replace("\"", "\"\"")
        val category = e.category.replace("\"", "\"\"")
        val note = e.note.replace("\"", "\"\"")
        appendLine(
            "${csvDateFmt.format(Date(e.timestamp))},${e.type},$rupees," +
                "\"$account\",\"$contact\",\"$category\",${e.isSplit},\"$note\""
        )
    }
}

/** Writes CSV to cache and launches a FileProvider share sheet. */
fun shareCsvFile(context: Context, fileName: String, csvContent: String) {
    try {
        val safeName = fileName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        val out = File(context.cacheDir, safeName)
        out.writeText(csvContent)
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.provider", out)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/csv"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, fileName)
            putExtra(Intent.EXTRA_TEXT, csvContent)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Share CSV"))
    } catch (_: Exception) {
        Toast.makeText(context, "Unable to export CSV file.", Toast.LENGTH_SHORT).show()
    }
}

/** Generates a clean A4 PDF statement using Android's built-in PdfDocument and shares it. */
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
