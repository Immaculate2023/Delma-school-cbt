package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import androidx.core.content.FileProvider
import com.example.data.local.SchoolEntity
import com.example.data.repository.ExamResultRow
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object PdfReportGenerator {

    private val dateFormatter = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault())

    fun createStudentReportSlipPdf(
        context: Context,
        school: SchoolEntity,
        examTitle: String,
        subjectName: String,
        className: String,
        result: ExamResultRow
    ): File {
        val pdf = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
        val page = pdf.startPage(pageInfo)
        val canvas: Canvas = page.canvas

        val titlePaint = Paint().apply {
            color = Color.rgb(11, 79, 58)
            textSize = 20f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subtitlePaint = Paint().apply {
            color = Color.DKGRAY
            textSize = 12f
        }
        val sectionPaint = Paint().apply {
            color = Color.BLACK
            textSize = 14f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val bodyPaint = Paint().apply {
            color = Color.BLACK
            textSize = 12f
        }
        val linePaint = Paint().apply {
            color = Color.LTGRAY
            strokeWidth = 1.5f
        }
        val badgePaint = Paint().apply {
            color = if (result.passed) Color.rgb(21, 128, 61) else Color.rgb(220, 38, 38)
            textSize = 18f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

        var y = 54f
        canvas.drawText(school.name.uppercase(Locale.getDefault()), 44f, y, titlePaint)
        y += 18f
        canvas.drawText("${school.address}  •  Motto: ${school.motto}", 44f, y, subtitlePaint)
        y += 16f
        canvas.drawText("${school.currentTerm}  |  Session: ${school.academicSession}", 44f, y, subtitlePaint)
        y += 18f
        canvas.drawLine(44f, y, 551f, y, linePaint)
        y += 30f

        canvas.drawText("CANDIDATE CBT RESULT SLIP", 44f, y, sectionPaint)
        y += 28f
        canvas.drawText("Student Name: ${result.studentName}", 44f, y, bodyPaint)
        y += 20f
        canvas.drawText("Student ID: ${result.studentCode}", 44f, y, bodyPaint)
        y += 20f
        canvas.drawText("Class: $className", 44f, y, bodyPaint)
        y += 20f
        canvas.drawText("Examination: $examTitle ($subjectName)", 44f, y, bodyPaint)
        y += 20f
        canvas.drawText(
            "Submitted At: ${result.submittedAtMillis?.let { dateFormatter.format(Date(it)) } ?: "N/A"}",
            44f,
            y,
            bodyPaint
        )
        y += 26f
        canvas.drawLine(44f, y, 551f, y, linePaint)
        y += 32f

        canvas.drawText("PERFORMANCE SUMMARY", 44f, y, sectionPaint)
        y += 28f
        canvas.drawText("Raw Score: ${result.totalScore} / ${result.maxScore}", 44f, y, bodyPaint)
        y += 22f
        canvas.drawText("Percentage: ${"%.1f".format(result.percentage)}%", 44f, y, bodyPaint)
        y += 22f
        canvas.drawText("WAEC Grade Equivalent: ${result.grade}", 44f, y, bodyPaint)
        y += 22f
        canvas.drawText("Tab/Focus Warnings: ${result.tabLeaveWarnings}", 44f, y, bodyPaint)
        y += 32f
        canvas.drawText(if (result.passed) "REMARK: PASSED" else "REMARK: FAILED", 44f, y, badgePaint)
        y += 40f
        canvas.drawLine(44f, y, 551f, y, linePaint)
        y += 22f
        canvas.drawText("Generated offline by ScholaCBT • Verified Local Integrity Record", 44f, y, subtitlePaint)

        pdf.finishPage(page)
        val outDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(outDir, "ResultSlip_${result.studentCode}_${System.currentTimeMillis()}.pdf")
        FileOutputStream(file).use { pdf.writeTo(it) }
        pdf.close()
        return file
    }

    fun createClassReportPdf(
        context: Context,
        school: SchoolEntity,
        examTitle: String,
        subjectName: String,
        className: String,
        rows: List<ExamResultRow>
    ): File {
        val pdf = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
        var page = pdf.startPage(pageInfo)
        var canvas = page.canvas

        val titlePaint = Paint().apply {
            color = Color.rgb(11, 79, 58)
            textSize = 18f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val headerPaint = Paint().apply {
            color = Color.BLACK
            textSize = 11f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val rowPaint = Paint().apply {
            color = Color.DKGRAY
            textSize = 11f
        }
        val linePaint = Paint().apply {
            color = Color.LTGRAY
            strokeWidth = 1f
        }

        var y = 48f
        canvas.drawText("${school.name} — Class CBT Marksheet", 36f, y, titlePaint)
        y += 18f
        canvas.drawText("$examTitle | $subjectName | $className | ${school.currentTerm}", 36f, y, rowPaint)
        y += 16f
        canvas.drawLine(36f, y, 559f, y, linePaint)
        y += 22f

        canvas.drawText("ID", 36f, y, headerPaint)
        canvas.drawText("Student Name", 110f, y, headerPaint)
        canvas.drawText("Score", 320f, y, headerPaint)
        canvas.drawText("%", 390f, y, headerPaint)
        canvas.drawText("Grade", 445f, y, headerPaint)
        canvas.drawText("Remark", 500f, y, headerPaint)
        y += 10f
        canvas.drawLine(36f, y, 559f, y, linePaint)
        y += 18f

        rows.forEach { r ->
            if (y > 780f) {
                pdf.finishPage(page)
                page = pdf.startPage(pageInfo)
                canvas = page.canvas
                y = 48f
            }
            canvas.drawText(r.studentCode, 36f, y, rowPaint)
            canvas.drawText(r.studentName.take(26), 110f, y, rowPaint)
            canvas.drawText("${r.totalScore}/${r.maxScore}", 320f, y, rowPaint)
            canvas.drawText("${"%.1f".format(r.percentage)}%", 390f, y, rowPaint)
            canvas.drawText(r.grade, 445f, y, rowPaint)
            canvas.drawText(if (r.passed) "PASS" else "FAIL", 500f, y, rowPaint)
            y += 18f
        }

        pdf.finishPage(page)
        val outDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(outDir, "ClassMarksheet_${System.currentTimeMillis()}.pdf")
        FileOutputStream(file).use { pdf.writeTo(it) }
        pdf.close()
        return file
    }

    fun shareFile(context: Context, file: File, mimeType: String, chooserTitle: String) {
        val uri: Uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, chooserTitle))
    }

    fun printPdfFile(context: Context, file: File, jobName: String) {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as PrintManager
        val adapter = object : PrintDocumentAdapter() {
            override fun onLayout(
                oldAttributes: PrintAttributes?,
                newAttributes: PrintAttributes?,
                cancellationSignal: CancellationSignal?,
                callback: LayoutResultCallback?,
                extras: Bundle?
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback?.onLayoutCancelled()
                    return
                }
                val info = PrintDocumentInfo.Builder(file.name)
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .build()
                callback?.onLayoutFinished(info, true)
            }

            override fun onWrite(
                pages: Array<out PageRange>?,
                destination: ParcelFileDescriptor?,
                cancellationSignal: CancellationSignal?,
                callback: WriteResultCallback?
            ) {
                runCatching {
                    FileInputStream(file).use { input ->
                        FileOutputStream(destination?.fileDescriptor).use { output ->
                            input.copyTo(output)
                        }
                    }
                    callback?.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                }.onFailure {
                    callback?.onWriteFailed(it.message)
                }
            }
        }
        printManager.print(jobName, adapter, PrintAttributes.Builder().build())
    }
}
