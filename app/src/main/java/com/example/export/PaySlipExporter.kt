package com.example.export

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.data.model.AttendanceStatus
import com.example.domain.PaySlipData
import com.example.util.AppLanguage
import com.example.util.AppStrings
import com.example.util.WorkDate
import com.example.util.formatNumberClean
import com.example.util.formatRupees
import java.io.File
import java.io.FileOutputStream

object PaySlipExporter {

    fun writePaySlipPdf(
        context: Context,
        uri: Uri,
        slip: PaySlipData,
        lang: AppLanguage,
    ): Boolean {
        return try {
            val doc = createPdfDocument(slip, lang)
            context.contentResolver.openOutputStream(uri)?.use { out ->
                doc.writeTo(out)
            }
            doc.close()
            true
        } catch (_: Exception) {
            false
        }
    }

    fun createCachedPaySlipPdfUri(
        context: Context,
        slip: PaySlipData,
        lang: AppLanguage,
    ): Uri? {
        return try {
            val file = File(context.cacheDir, "KaamHisab_PaySlip_${slip.startDate.toIso()}_${slip.endDate.toIso()}.pdf")
            val doc = createPdfDocument(slip, lang)
            FileOutputStream(file).use { out -> doc.writeTo(out) }
            doc.close()
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        } catch (_: Exception) {
            null
        }
    }

    fun createCachedPaySlipImageUri(
        context: Context,
        slip: PaySlipData,
        lang: AppLanguage,
    ): Uri? {
        return try {
            val s = AppStrings.of(lang)
            val width = 1080
            val rowCount = slip.records.size.coerceAtMost(24)
            val height = 760 + rowCount * 46
            val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            canvas.drawColor(Color.parseColor("#FAF8F5"))

            val headerPaint = Paint().apply { color = Color.parseColor("#0C6C60") }
            canvas.drawRect(0f, 0f, width.toFloat(), 170f, headerPaint)

            val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 46f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#D0F0EA")
                textSize = 28f
            }
            canvas.drawText("${s.appTitle} • ${s.paySlipTitle}", 48f, 78f, titlePaint)
            canvas.drawText("${slip.startDate.formatMedium(lang)}  →  ${slip.endDate.formatMedium(lang)}", 48f, 130f, subPaint)

            val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#1A1E24")
                textSize = 28f
            }
            val boldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#1A1E24")
                textSize = 30f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val rightBoldPaint = Paint(boldPaint).apply { textAlign = Paint.Align.RIGHT }
            val linePaint = Paint().apply {
                color = Color.parseColor("#DCD5C9")
                strokeWidth = 2f
            }

            var y = 235f
            fun drawRow(label: String, value: String, highlightColor: Int? = null) {
                canvas.drawText(label, 48f, y, labelPaint)
                rightBoldPaint.color = highlightColor ?: Color.parseColor("#1A1E24")
                canvas.drawText(value, width - 48f, y, rightBoldPaint)
                y += 46f
            }

            drawRow(s.daysWorked, "${formatNumberClean(slip.daysWorked)}  (${s.overtimeHours}: ${formatNumberClean(slip.overtimeHours)}h)")
            drawRow(s.totalDailyEarnings, formatRupees(slip.totalDailyEarnings))
            drawRow(s.totalOvertimePay, formatRupees(slip.totalOvertimePay))
            drawRow(s.totalBonus, formatRupees(slip.totalBonus), Color.parseColor("#15803D"))
            drawRow(s.totalDeductions, "-${formatRupees(slip.totalDeductions)}", Color.parseColor("#DC2626"))
            canvas.drawLine(48f, y - 16f, width - 48f, y - 16f, linePaint)
            y += 12f
            drawRow(s.totalEarnedUniversal, formatRupees(slip.totalEarned))
            drawRow(s.totalAdvances, "-${formatRupees(slip.totalAdvances)}", Color.parseColor("#D97706"))
            drawRow(s.totalPaymentsInRange, "-${formatRupees(slip.totalPaymentsReceived)}")

            // Net due banner
            val dueColor = if (slip.netDue >= 0) Color.parseColor("#DCFCE7") else Color.parseColor("#FEE2E2")
            val dueTextColor = if (slip.netDue >= 0) Color.parseColor("#15803D") else Color.parseColor("#DC2626")
            val bannerPaint = Paint().apply { color = dueColor }
            canvas.drawRoundRect(44f, y - 10f, width - 44f, y + 72f, 20f, 20f, bannerPaint)
            boldPaint.color = dueTextColor
            boldPaint.textSize = 36f
            rightBoldPaint.color = dueTextColor
            rightBoldPaint.textSize = 36f
            canvas.drawText(s.netDueLabel, 72f, y + 42f, boldPaint)
            canvas.drawText(formatRupees(slip.netDue), width - 72f, y + 42f, rightBoldPaint)
            y += 116f

            if (slip.records.isNotEmpty()) {
                boldPaint.color = Color.parseColor("#0C6C60")
                boldPaint.textSize = 28f
                canvas.drawText(s.dailyBreakdown, 48f, y, boldPaint)
                y += 40f

                val smallPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.parseColor("#333F4D")
                    textSize = 24f
                }
                val rightSmall = Paint(smallPaint).apply { textAlign = Paint.Align.RIGHT }
                slip.records.take(24).forEach { rec ->
                    val d = WorkDate.parse(rec.dateIso)?.formatShort(lang) ?: rec.dateIso
                    val st = statusCode(AttendanceStatus.fromString(rec.status))
                    val otText = if (rec.overtimeHours > 0) " +${formatNumberClean(rec.overtimeHours)}h OT" else ""
                    canvas.drawText("$d  [$st]$otText", 48f, y, smallPaint)
                    canvas.drawText(formatRupees(rec.dailyEarning + rec.overtimeAmount), width - 48f, y, rightSmall)
                    y += 42f
                }
            }

            val file = File(context.cacheDir, "KaamHisab_PaySlip_${slip.startDate.toIso()}_${slip.endDate.toIso()}.png")
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 95, out)
            }
            bitmap.recycle()
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        } catch (_: Exception) {
            null
        }
    }

    fun shareToWhatsApp(
        context: Context,
        slip: PaySlipData,
        lang: AppLanguage,
        attachmentUri: Uri?,
        mimeType: String,
    ) {
        val s = AppStrings.of(lang)
        val summaryText = buildString {
            appendLine("*${s.appTitle} - ${s.paySlipTitle}*")
            appendLine("${slip.startDate.formatMedium(lang)} → ${slip.endDate.formatMedium(lang)}")
            appendLine("${s.daysWorked}: ${formatNumberClean(slip.daysWorked)} | ${s.overtimeHours}: ${formatNumberClean(slip.overtimeHours)}h")
            appendLine("${s.totalEarnedUniversal}: ${formatRupees(slip.totalEarned)}")
            appendLine("${s.totalAdvances}: ${formatRupees(slip.totalAdvances)}")
            appendLine("${s.totalPaymentsInRange}: ${formatRupees(slip.totalPaymentsReceived)}")
            appendLine("*${s.netDueLabel}: ${formatRupees(slip.netDue)}*")
        }

        val baseIntent = Intent(Intent.ACTION_SEND).apply {
            type = if (attachmentUri != null) mimeType else "text/plain"
            putExtra(Intent.EXTRA_TEXT, summaryText)
            if (attachmentUri != null) {
                putExtra(Intent.EXTRA_STREAM, attachmentUri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        }

        // Try WhatsApp directly first; fall back to chooser if WhatsApp is not installed
        val waPackage = listOf("com.whatsapp", "com.whatsapp.w4b").firstOrNull { pkg ->
            context.packageManager.getLaunchIntentForPackage(pkg) != null
        }
        if (waPackage != null) {
            val waIntent = Intent(baseIntent).apply { setPackage(waPackage) }
            try {
                context.startActivity(waIntent)
                return
            } catch (_: Exception) {
                // Fall back to system chooser
            }
        }
        context.startActivity(Intent.createChooser(baseIntent, s.shareWhatsApp))
    }

    private fun createPdfDocument(slip: PaySlipData, lang: AppLanguage): PdfDocument {
        val s = AppStrings.of(lang)
        val doc = PdfDocument()
        val pageWidth = 595
        val pageHeight = 842
        var pageNumber = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
        var canvas = page.canvas

        val headerBg = Paint().apply { color = Color.parseColor("#0C6C60") }
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 22f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#D0F0EA")
            textSize = 13f
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1A1E24")
            textSize = 12f
        }
        val boldPaint = Paint(bodyPaint).apply {
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val rightPaint = Paint(boldPaint).apply { textAlign = Paint.Align.RIGHT }
        val linePaint = Paint().apply {
            color = Color.parseColor("#DCD5C9")
            strokeWidth = 1f
        }

        // Header
        canvas.drawRect(0f, 0f, pageWidth.toFloat(), 82f, headerBg)
        canvas.drawText("${s.appTitle} — ${s.paySlipTitle}", 32f, 38f, titlePaint)
        canvas.drawText("${slip.startDate.formatMedium(lang)}  →  ${slip.endDate.formatMedium(lang)}", 32f, 62f, subPaint)

        var y = 114f
        fun drawLineItem(label: String, value: String) {
            canvas.drawText(label, 32f, y, bodyPaint)
            canvas.drawText(value, pageWidth - 32f, y, rightPaint)
            y += 22f
        }

        drawLineItem(s.daysWorked, "${formatNumberClean(slip.daysWorked)}  (${s.overtimeHours}: ${formatNumberClean(slip.overtimeHours)}h)")
        drawLineItem(s.totalDailyEarnings, formatRupees(slip.totalDailyEarnings))
        drawLineItem(s.totalOvertimePay, formatRupees(slip.totalOvertimePay))
        drawLineItem(s.totalBonus, formatRupees(slip.totalBonus))
        drawLineItem(s.totalDeductions, "-${formatRupees(slip.totalDeductions)}")
        canvas.drawLine(32f, y - 8f, pageWidth - 32f, y - 8f, linePaint)
        y += 10f
        drawLineItem(s.totalEarnedUniversal, formatRupees(slip.totalEarned))
        drawLineItem(s.totalAdvances, "-${formatRupees(slip.totalAdvances)}")
        drawLineItem(s.totalPaymentsInRange, "-${formatRupees(slip.totalPaymentsReceived)}")
        canvas.drawLine(32f, y - 8f, pageWidth - 32f, y - 8f, linePaint)
        y += 14f

        boldPaint.textSize = 15f
        rightPaint.textSize = 15f
        canvas.drawText(s.netDueLabel, 32f, y, boldPaint)
        canvas.drawText(formatRupees(slip.netDue), pageWidth - 32f, y, rightPaint)
        y += 32f

        boldPaint.textSize = 13f
        rightPaint.textSize = 12f
        canvas.drawText(s.dailyBreakdown, 32f, y, boldPaint)
        y += 20f

        slip.records.forEach { rec ->
            if (y > pageHeight - 40) {
                doc.finishPage(page)
                pageNumber++
                page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
                canvas = page.canvas
                y = 48f
            }
            val dateLabel = WorkDate.parse(rec.dateIso)?.formatMedium(lang) ?: rec.dateIso
            val status = statusCode(AttendanceStatus.fromString(rec.status))
            val ot = if (rec.overtimeHours > 0) " +${formatNumberClean(rec.overtimeHours)}h OT" else ""
            val note = if (rec.note.isNotBlank()) " (${rec.note.take(24)})" else ""
            canvas.drawText("$dateLabel • $status$ot$note", 32f, y, bodyPaint)
            canvas.drawText(formatRupees(rec.dailyEarning + rec.overtimeAmount), pageWidth - 32f, y, rightPaint)
            y += 19f
        }

        doc.finishPage(page)
        return doc
    }

    private fun statusCode(status: AttendanceStatus): String = when (status) {
        AttendanceStatus.PRESENT -> "P"
        AttendanceStatus.ABSENT -> "A"
        AttendanceStatus.HALF_DAY -> "H/D"
        AttendanceStatus.PAID_LEAVE -> "PL"
        AttendanceStatus.WEEKLY_OFF -> "WO"
    }
}
