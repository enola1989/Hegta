package com.example.core.database

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.net.Uri
import com.example.core.common.AppResult
import com.example.core.common.DispatcherProvider
import com.example.core.model.GeneratedReportData
import kotlinx.coroutines.withContext
import java.io.OutputStreamWriter
import java.nio.charset.StandardCharsets

class ReportExportHelper(
  private val context: Context,
  private val dispatchers: DispatcherProvider,
) {
  suspend fun exportReportToCsvUri(
    report: GeneratedReportData,
    targetUri: Uri,
  ): AppResult<Unit> = withContext(dispatchers.io) {
    try {
      val csvBytes = buildCsvBytes(report)
      context.contentResolver.openOutputStream(targetUri)?.use { out ->
        out.write(csvBytes)
        out.flush()
      } ?: return@withContext AppResult.Error("امکان باز کردن مسیر خروجی وجود ندارد")
      AppResult.Success(Unit)
    } catch (e: Exception) {
      AppResult.Error(e.message ?: "خطا در ذخیره فایل CSV", e)
    }
  }

  suspend fun exportReportToPdfUri(
    report: GeneratedReportData,
    targetUri: Uri,
  ): AppResult<Unit> = withContext(dispatchers.io) {
    try {
      val pdfBytes = buildPdfBytes(report)
      context.contentResolver.openOutputStream(targetUri)?.use { out ->
        out.write(pdfBytes)
        out.flush()
      } ?: return@withContext AppResult.Error("امکان باز کردن مسیر خروجی PDF وجود ندارد")
      AppResult.Success(Unit)
    } catch (e: Exception) {
      AppResult.Error(e.message ?: "خطا در تولید فایل PDF", e)
    }
  }

  fun buildCsvBytes(report: GeneratedReportData): ByteArray {
    val sb = StringBuilder()
    sb.append('\uFEFF') // UTF-8 BOM for Excel Persian/Unicode compatibility
    sb.appendLine(csvRow(listOf(report.title, report.subtitle)))
    if (report.summaryMetrics.isNotEmpty()) {
      sb.appendLine(csvRow(report.summaryMetrics.map { "${it.first}: ${it.second}" }))
    }
    sb.appendLine()
    sb.appendLine(csvRow(report.headers))
    report.rows.forEach { row ->
      sb.appendLine(csvRow(row))
    }
    return sb.toString().toByteArray(StandardCharsets.UTF_8)
  }

  fun buildPdfBytes(report: GeneratedReportData): ByteArray {
    var document: PdfDocument? = null
    return try {
      document = PdfDocument()
      writeReportPages(document, report)
      val stream = java.io.ByteArrayOutputStream()
      document.writeTo(stream)
      stream.toByteArray()
    } catch (_: Throwable) {
      buildFallbackPdfBytes(report)
    } finally {
      runCatching { document?.close() }
    }
  }

  private fun buildFallbackPdfBytes(report: GeneratedReportData): ByteArray {
    val lines = buildList {
      add("Hegta - ${report.title}")
      add(report.subtitle)
      if (report.summaryMetrics.isNotEmpty()) {
        add(report.summaryMetrics.joinToString(" | ") { "${it.first}: ${it.second}" })
      }
      add(report.headers.joinToString(" | "))
      if (report.rows.isEmpty()) {
        add("-")
      } else {
        report.rows.take(40).forEach { row ->
          add(row.joinToString(" | "))
        }
      }
    }

    val streamBuilder = StringBuilder()
    streamBuilder.appendLine("BT")
    streamBuilder.appendLine("/F1 11 Tf")
    var y = 560
    lines.forEach { line ->
      if (y >= 40) {
        val escaped = escapePdfText(line)
        streamBuilder.appendLine("1 0 0 1 36 $y Tm ($escaped) Tj")
        y -= 16
      }
    }
    streamBuilder.appendLine("ET")
    val contentBytes = streamBuilder.toString().toByteArray(StandardCharsets.UTF_8)

    val out = java.io.ByteArrayOutputStream()
    val offsets = mutableListOf<Int>()

    fun writeAscii(text: String) {
      out.write(text.toByteArray(StandardCharsets.US_ASCII))
    }

    writeAscii("%PDF-1.4\n")

    offsets.add(out.size())
    writeAscii("1 0 obj\n<< /Type /Catalog /Pages 2 0 R >>\nendobj\n")

    offsets.add(out.size())
    writeAscii("2 0 obj\n<< /Type /Pages /Kids [3 0 R] /Count 1 >>\nendobj\n")

    offsets.add(out.size())
    writeAscii(
      "3 0 obj\n<< /Type /Page /Parent 2 0 R /MediaBox [0 0 842 595] " +
        "/Resources << /Font << /F1 4 0 R >> >> /Contents 5 0 R >>\nendobj\n",
    )

    offsets.add(out.size())
    writeAscii("4 0 obj\n<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica >>\nendobj\n")

    offsets.add(out.size())
    writeAscii("5 0 obj\n<< /Length ${contentBytes.size} >>\nstream\n")
    out.write(contentBytes)
    writeAscii("\nendstream\nendobj\n")

    val xrefStart = out.size()
    writeAscii("xref\n")
    writeAscii("0 ${offsets.size + 1}\n")
    writeAscii("0000000000 65535 f \n")
    offsets.forEach { offset ->
      writeAscii(String.format(java.util.Locale.US, "%010d 00000 n \n", offset))
    }
    writeAscii("trailer\n<< /Size ${offsets.size + 1} /Root 1 0 R >>\n")
    writeAscii("startxref\n$xrefStart\n%%EOF\n")
    return out.toByteArray()
  }

  private fun escapePdfText(input: String): String {
    val sb = StringBuilder(input.length)
    input.replace("\n", " ").forEach { ch ->
      when (ch) {
        '\\' -> sb.append("\\\\")
        '(' -> sb.append("\\(")
        ')' -> sb.append("\\)")
        else -> if (ch.code in 32..126) sb.append(ch) else sb.append('?')
      }
    }
    return sb.toString()
  }

  private fun writeReportPages(document: PdfDocument, report: GeneratedReportData) {
    val pageWidth = 842 // A4 landscape in points (72 dpi)
    val pageHeight = 595
    val margin = 36f
    val contentWidth = pageWidth - (margin * 2f)

    val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.rgb(19, 78, 74)
      textSize = 16f
      isFakeBoldText = true
    }
    val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.DKGRAY
      textSize = 10f
    }
    val metricPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.BLACK
      textSize = 10f
      isFakeBoldText = true
    }
    val headerBgPaint = Paint().apply {
      color = Color.rgb(230, 244, 241)
    }
    val headerTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.rgb(15, 23, 42)
      textSize = 9.5f
      isFakeBoldText = true
    }
    val rowTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.rgb(30, 41, 59)
      textSize = 9f
    }
    val dividerPaint = Paint().apply {
      color = Color.LTGRAY
      strokeWidth = 0.7f
    }

    var pageNumber = 1
    var page = document.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
    var canvas: Canvas = page.canvas
    var y = margin + 12f

    fun drawPageHeader(isFirstPage: Boolean) {
      canvas.drawText("Hegta — ${report.title}", margin, y, titlePaint)
      y += 16f
      canvas.drawText(report.subtitle, margin, y, subtitlePaint)
      y += 14f
      if (isFirstPage && report.summaryMetrics.isNotEmpty()) {
        val summaryLine = report.summaryMetrics.joinToString("   |   ") { "${it.first}: ${it.second}" }
        canvas.drawText(truncateForWidth(summaryLine, metricPaint, contentWidth), margin, y, metricPaint)
        y += 16f
      }
      val colCount = report.headers.size.coerceAtLeast(1)
      val colWidth = contentWidth / colCount
      canvas.drawRect(margin, y - 10f, margin + contentWidth, y + 8f, headerBgPaint)
      report.headers.forEachIndexed { idx, header ->
        val x = margin + idx * colWidth + 4f
        canvas.drawText(truncateForWidth(header, headerTextPaint, colWidth - 8f), x, y + 3f, headerTextPaint)
      }
      y += 16f
    }

    drawPageHeader(isFirstPage = true)

    val colCount = report.headers.size.coerceAtLeast(1)
    val colWidth = contentWidth / colCount
    val rowHeight = 16f

    if (report.rows.isEmpty()) {
      canvas.drawText("—", margin + 4f, y, rowTextPaint)
    } else {
      report.rows.forEach { row ->
        if (y + rowHeight > pageHeight - margin) {
          document.finishPage(page)
          pageNumber += 1
          page = document.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
          canvas = page.canvas
          y = margin + 12f
          drawPageHeader(isFirstPage = false)
        }
        row.forEachIndexed { idx, cell ->
          if (idx < colCount) {
            val x = margin + idx * colWidth + 4f
            canvas.drawText(truncateForWidth(cell, rowTextPaint, colWidth - 8f), x, y, rowTextPaint)
          }
        }
        canvas.drawLine(margin, y + 4f, margin + contentWidth, y + 4f, dividerPaint)
        y += rowHeight
      }
    }

    document.finishPage(page)
  }

  private fun truncateForWidth(text: String, paint: Paint, maxWidth: Float): String {
    val clean = text.replace("\n", " ").trim()
    if (paint.measureText(clean) <= maxWidth) return clean
    var end = clean.length
    while (end > 3 && paint.measureText(clean.substring(0, end) + "…") > maxWidth) {
      end -= 1
    }
    return if (end <= 3) clean.take(3) else clean.substring(0, end) + "…"
  }

  private fun csvRow(cells: List<String>): String =
    cells.joinToString(",") { cell ->
      val escaped = cell.replace("\"", "\"\"")
      "\"$escaped\""
    }
}
