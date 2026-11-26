package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.data.SalaryRecordEntity
import com.example.ui.viewmodel.MachineEarningsSummary
import com.example.ui.viewmodel.MonthlyReportSummary
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

object ReportExporter {

    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val MARGIN_X = 32f

    fun buildPdfFileName(yearMonth: String): String =
        "Embroidery_Salary_Report_$yearMonth.pdf"

    fun buildExcelFileName(yearMonth: String): String =
        "Embroidery_Salary_Report_$yearMonth.xlsx"

    /**
     * Generates a clean, multi-page printable Hindi PDF salary report using Android PdfDocument
     * and the bundled Noto Sans Devanagari typeface.
     */
    fun writePdfReport(
        context: Context,
        outputStream: OutputStream,
        report: MonthlyReportSummary,
        monthRecords: List<SalaryRecordEntity>
    ) {
        val baseTypeface = ResourcesCompat.getFont(context, R.font.noto_sans_devanagari)
            ?: Typeface.SANS_SERIF
        val boldTypeface = Typeface.create(baseTypeface, Typeface.BOLD)

        val document = PdfDocument()
        var pageNumber = 1
        var pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
        var page = document.startPage(pageInfo)
        var canvas = page.canvas
        var y = 0f

        val headerBgPaint = Paint().apply {
            color = Color.parseColor("#1B3B6F")
            style = Paint.Style.FILL
        }
        val accentGoldPaint = Paint().apply {
            color = Color.parseColor("#E5A238")
            style = Paint.Style.FILL
        }
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 18f
            typeface = boldTypeface
        }
        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#DCE6F7")
            textSize = 10.5f
            typeface = baseTypeface
        }
        val sectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1B3B6F")
            textSize = 13f
            typeface = boldTypeface
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1A1E26")
            textSize = 9.5f
            typeface = baseTypeface
        }
        val bodyBoldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1A1E26")
            textSize = 9.5f
            typeface = boldTypeface
        }
        val emeraldBoldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#136F4A")
            textSize = 12f
            typeface = boldTypeface
        }
        val mutedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#5A6270")
            textSize = 8.5f
            typeface = baseTypeface
        }
        val cardFillPaint = Paint().apply {
            color = Color.parseColor("#FAF7F2")
            style = Paint.Style.FILL
        }
        val cardStrokePaint = Paint().apply {
            color = Color.parseColor("#DDD3C5")
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }
        val tableHeaderBgPaint = Paint().apply {
            color = Color.parseColor("#DCE6F7")
            style = Paint.Style.FILL
        }
        val rowStripePaint = Paint().apply {
            color = Color.parseColor("#F7F4EE")
            style = Paint.Style.FILL
        }
        val linePaint = Paint().apply {
            color = Color.parseColor("#E2DACD")
            strokeWidth = 0.8f
        }

        fun drawFooter(c: Canvas, num: Int) {
            c.drawLine(MARGIN_X, PAGE_HEIGHT - 32f, PAGE_WIDTH - MARGIN_X, PAGE_HEIGHT - 32f, linePaint)
            c.drawText(
                "Embroidery Salary Calculator • पृष्ठ $num",
                MARGIN_X,
                PAGE_HEIGHT - 16f,
                mutedPaint
            )
            c.drawText(
                "तारीख: ${DateUtils.formatShortHindiDate(DateUtils.todayIso())}",
                PAGE_WIDTH - MARGIN_X - 125f,
                PAGE_HEIGHT - 16f,
                mutedPaint
            )
        }

        fun ensureSpace(neededHeight: Float) {
            if (y + neededHeight > PAGE_HEIGHT - 48f) {
                drawFooter(canvas, pageNumber)
                document.finishPage(page)
                pageNumber++
                pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
                page = document.startPage(pageInfo)
                canvas = page.canvas
                y = 40f
            }
        }

        // Top Royal Indigo Header Banner
        canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 84f, headerBgPaint)
        canvas.drawRect(0f, 80f, PAGE_WIDTH.toFloat(), 84f, accentGoldPaint)
        canvas.drawText("Embroidery Salary Calculator", MARGIN_X, 34f, titlePaint)
        canvas.drawText(
            "मासिक सैलरी और स्टिच रिपोर्ट • ${DateUtils.formatHindiMonthYear(report.selectedYearMonth)}",
            MARGIN_X,
            56f,
            subtitlePaint
        )
        canvas.drawText(
            "रिपोर्ट दिनांक: ${DateUtils.formatShortHindiDate(DateUtils.todayIso())}",
            MARGIN_X,
            71f,
            subtitlePaint
        )

        y = 104f

        // 4-box Summary KPI Strip
        val boxGap = 10f
        val boxWidth = (PAGE_WIDTH - MARGIN_X * 2 - boxGap * 3) / 4f
        val boxHeight = 56f
        val kpis = listOf(
            "आज की कमाई" to FormatUtils.formatRupees(report.todayEarnings),
            "कल की कमाई" to FormatUtils.formatRupees(report.yesterdayEarnings),
            "इस हफ्ते" to FormatUtils.formatRupees(report.thisWeekEarnings),
            DateUtils.formatHindiMonthYear(report.selectedYearMonth) to FormatUtils.formatRupees(report.selectedMonthEarnings)
        )
        kpis.forEachIndexed { index, (label, value) ->
            val left = MARGIN_X + index * (boxWidth + boxGap)
            val rect = RectF(left, y, left + boxWidth, y + boxHeight)
            canvas.drawRoundRect(rect, 8f, 8f, cardFillPaint)
            canvas.drawRoundRect(rect, 8f, 8f, cardStrokePaint)
            canvas.drawText(label.take(18), left + 8f, y + 20f, mutedPaint)
            canvas.drawText(value, left + 8f, y + 42f, emeraldBoldPaint)
        }
        y += boxHeight + 22f

        // Section 1: Machine-wise Breakdown
        canvas.drawText("1. हर मशीन की अलग कमाई (${DateUtils.formatHindiMonthYear(report.selectedYearMonth)})", MARGIN_X, y, sectionPaint)
        y += 14f

        val contentWidth = PAGE_WIDTH - MARGIN_X * 2
        canvas.drawRect(MARGIN_X, y, MARGIN_X + contentWidth, y + 22f, tableHeaderBgPaint)
        canvas.drawText("मशीन का नाम", MARGIN_X + 8f, y + 15f, bodyBoldPaint)
        canvas.drawText("कुल Stitch", MARGIN_X + 205f, y + 15f, bodyBoldPaint)
        canvas.drawText("एंट्री", MARGIN_X + 335f, y + 15f, bodyBoldPaint)
        canvas.drawText("कुल कमाई", MARGIN_X + 415f, y + 15f, bodyBoldPaint)
        y += 22f

        if (report.machineBreakdown.isEmpty()) {
            canvas.drawText("इस महीने में कोई रिकॉर्ड नहीं मिला।", MARGIN_X + 8f, y + 16f, mutedPaint)
            y += 26f
        } else {
            report.machineBreakdown.forEachIndexed { idx, item ->
                ensureSpace(22f)
                if (idx % 2 == 1) {
                    canvas.drawRect(MARGIN_X, y, MARGIN_X + contentWidth, y + 20f, rowStripePaint)
                }
                canvas.drawText(item.machineName.take(24), MARGIN_X + 8f, y + 14f, bodyPaint)
                canvas.drawText(FormatUtils.formatIndianInteger(item.totalStitches), MARGIN_X + 205f, y + 14f, bodyPaint)
                canvas.drawText("${item.entryCount}", MARGIN_X + 335f, y + 14f, bodyPaint)
                canvas.drawText(FormatUtils.formatRupees(item.totalEarnings), MARGIN_X + 415f, y + 14f, bodyBoldPaint)
                y += 20f
                canvas.drawLine(MARGIN_X, y, MARGIN_X + contentWidth, y, linePaint)
            }
            // Grand total row
            ensureSpace(24f)
            canvas.drawRect(MARGIN_X, y, MARGIN_X + contentWidth, y + 22f, tableHeaderBgPaint)
            canvas.drawText("सभी मशीनों का कुल योग", MARGIN_X + 8f, y + 15f, bodyBoldPaint)
            canvas.drawText(FormatUtils.formatIndianInteger(report.selectedMonthStitches), MARGIN_X + 205f, y + 15f, bodyBoldPaint)
            canvas.drawText("${monthRecords.size}", MARGIN_X + 335f, y + 15f, bodyBoldPaint)
            canvas.drawText(FormatUtils.formatRupees(report.selectedMonthEarnings), MARGIN_X + 415f, y + 15f, emeraldBoldPaint)
            y += 32f
        }

        // Section 2: Daily Records Table
        ensureSpace(48f)
        canvas.drawText("2. दैनिक सैलरी रिकॉर्ड (${monthRecords.size} एंट्री)", MARGIN_X, y, sectionPaint)
        y += 14f

        fun drawRecordsHeader() {
            canvas.drawRect(MARGIN_X, y, MARGIN_X + contentWidth, y + 22f, tableHeaderBgPaint)
            canvas.drawText("तारीख", MARGIN_X + 6f, y + 15f, bodyBoldPaint)
            canvas.drawText("मशीन", MARGIN_X + 98f, y + 15f, bodyBoldPaint)
            canvas.drawText("Stitch", MARGIN_X + 208f, y + 15f, bodyBoldPaint)
            canvas.drawText("रेट/लाख", MARGIN_X + 292f, y + 15f, bodyBoldPaint)
            canvas.drawText("कमाई", MARGIN_X + 365f, y + 15f, bodyBoldPaint)
            canvas.drawText("नोट", MARGIN_X + 445f, y + 15f, bodyBoldPaint)
            y += 22f
        }

        drawRecordsHeader()

        if (monthRecords.isEmpty()) {
            canvas.drawText("इस महीने का कोई दैनिक रिकॉर्ड उपलब्ध नहीं है।", MARGIN_X + 8f, y + 16f, mutedPaint)
            y += 24f
        } else {
            monthRecords.forEachIndexed { idx, record ->
                if (y + 22f > PAGE_HEIGHT - 48f) {
                    drawFooter(canvas, pageNumber)
                    document.finishPage(page)
                    pageNumber++
                    pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
                    page = document.startPage(pageInfo)
                    canvas = page.canvas
                    y = 40f
                    drawRecordsHeader()
                }
                if (idx % 2 == 1) {
                    canvas.drawRect(MARGIN_X, y, MARGIN_X + contentWidth, y + 20f, rowStripePaint)
                }
                canvas.drawText(DateUtils.formatShortHindiDate(record.dateIso).take(14), MARGIN_X + 6f, y + 14f, bodyPaint)
                canvas.drawText(record.machineName.take(15), MARGIN_X + 98f, y + 14f, bodyPaint)
                canvas.drawText(FormatUtils.formatIndianInteger(record.stitches), MARGIN_X + 208f, y + 14f, bodyPaint)
                canvas.drawText(FormatUtils.formatRate(record.ratePerLakh), MARGIN_X + 292f, y + 14f, bodyPaint)
                canvas.drawText(FormatUtils.formatRupees(record.earnings), MARGIN_X + 365f, y + 14f, bodyBoldPaint)
                canvas.drawText(record.note.ifBlank { "-" }.take(14), MARGIN_X + 445f, y + 14f, mutedPaint)
                y += 20f
                canvas.drawLine(MARGIN_X, y, MARGIN_X + contentWidth, y, linePaint)
            }
        }

        drawFooter(canvas, pageNumber)
        document.finishPage(page)
        document.writeTo(outputStream)
        document.close()
    }

    /**
     * Generates a genuine OOXML (.xlsx) Excel workbook with 2 worksheets:
     * Sheet 1: सारांश रिपोर्ट (Summary & Machine-wise Breakdown)
     * Sheet 2: दैनिक रिकॉर्ड (Detailed Daily Salary Entries)
     */
    fun writeExcelXlsxReport(
        outputStream: OutputStream,
        report: MonthlyReportSummary,
        monthRecords: List<SalaryRecordEntity>
    ) {
        val summarySheetXml = buildSummarySheetXml(report)
        val recordsSheetXml = buildRecordsSheetXml(monthRecords, report)

        ZipOutputStream(outputStream).use { zip ->
            fun addEntry(path: String, content: String) {
                zip.putNextEntry(ZipEntry(path))
                zip.write(content.toByteArray(Charsets.UTF_8))
                zip.closeEntry()
            }

            addEntry("[Content_Types].xml", CONTENT_TYPES_XML)
            addEntry("_rels/.rels", ROOT_RELS_XML)
            addEntry("xl/workbook.xml", WORKBOOK_XML)
            addEntry("xl/_rels/workbook.xml.rels", WORKBOOK_RELS_XML)
            addEntry("xl/styles.xml", STYLES_XML)
            addEntry("xl/worksheets/sheet1.xml", summarySheetXml)
            addEntry("xl/worksheets/sheet2.xml", recordsSheetXml)
        }
    }

    fun createShareablePdfIntent(
        context: Context,
        report: MonthlyReportSummary,
        monthRecords: List<SalaryRecordEntity>
    ): Intent {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(dir, buildPdfFileName(report.selectedYearMonth))
        FileOutputStream(file).use { out ->
            writePdfReport(context, out, report, monthRecords)
        }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        return Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(
                Intent.EXTRA_SUBJECT,
                "Embroidery Salary Report - ${DateUtils.formatHindiMonthYear(report.selectedYearMonth)}"
            )
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    fun createShareableExcelIntent(
        context: Context,
        report: MonthlyReportSummary,
        monthRecords: List<SalaryRecordEntity>
    ): Intent {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(dir, buildExcelFileName(report.selectedYearMonth))
        FileOutputStream(file).use { out ->
            writeExcelXlsxReport(out, report, monthRecords)
        }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        return Intent(Intent.ACTION_SEND).apply {
            type = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(
                Intent.EXTRA_SUBJECT,
                "Embroidery Salary Excel - ${DateUtils.formatHindiMonthYear(report.selectedYearMonth)}"
            )
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    private fun buildSummarySheetXml(report: MonthlyReportSummary): String {
        val sb = StringBuilder()
        sb.append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        sb.append("""<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">""")
        sb.append("""<cols><col min="1" max="1" width="28" customWidth="1"/><col min="2" max="2" width="18" customWidth="1"/><col min="3" max="3" width="14" customWidth="1"/><col min="4" max="4" width="18" customWidth="1"/></cols>""")
        sb.append("<sheetData>")

        var row = 1
        sb.append(textRow(row++, listOf("Embroidery Salary Calculator — मासिक सैलरी रिपोर्ट"), style = 1))
        sb.append(textRow(row++, listOf("महीना", DateUtils.formatHindiMonthYear(report.selectedYearMonth))))
        row++

        sb.append(textRow(row++, listOf("सारांश विवरण", "कमाई (₹)"), style = 1))
        sb.append(mixedRow(row++, listOf(CellValue.Text("आज की कुल कमाई"), CellValue.Num(report.todayEarnings))))
        sb.append(mixedRow(row++, listOf(CellValue.Text("कल की कुल कमाई"), CellValue.Num(report.yesterdayEarnings))))
        sb.append(mixedRow(row++, listOf(CellValue.Text("इस हफ्ते की कमाई"), CellValue.Num(report.thisWeekEarnings))))
        sb.append(mixedRow(row++, listOf(CellValue.Text("इस महीने की कुल कमाई"), CellValue.Num(report.selectedMonthEarnings))))
        sb.append(mixedRow(row++, listOf(CellValue.Text("अब तक की कुल कमाई (सभी महीने)"), CellValue.Num(report.allTimeEarnings))))
        row++

        sb.append(textRow(row++, listOf("मशीन का नाम", "कुल Stitch", "एंट्री", "कुल कमाई (₹)"), style = 1))
        report.machineBreakdown.forEach { item: MachineEarningsSummary ->
            sb.append(
                mixedRow(
                    row++,
                    listOf(
                        CellValue.Text(item.machineName),
                        CellValue.Num(item.totalStitches.toDouble()),
                        CellValue.Num(item.entryCount.toDouble()),
                        CellValue.Num(item.totalEarnings)
                    )
                )
            )
        }
        sb.append(
            mixedRow(
                row,
                listOf(
                    CellValue.Text("सभी मशीनों की कुल कमाई"),
                    CellValue.Num(report.selectedMonthStitches.toDouble()),
                    CellValue.Num(report.selectedMonthEntryCount.toDouble()),
                    CellValue.Num(report.selectedMonthEarnings)
                ),
                style = 1
            )
        )

        sb.append("</sheetData></worksheet>")
        return sb.toString()
    }

    private fun buildRecordsSheetXml(
        records: List<SalaryRecordEntity>,
        report: MonthlyReportSummary
    ): String {
        val sb = StringBuilder()
        sb.append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        sb.append("""<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">""")
        sb.append("""<cols><col min="1" max="1" width="16" customWidth="1"/><col min="2" max="2" width="22" customWidth="1"/><col min="3" max="3" width="16" customWidth="1"/><col min="4" max="4" width="14" customWidth="1"/><col min="5" max="5" width="16" customWidth="1"/><col min="6" max="6" width="24" customWidth="1"/></cols>""")
        sb.append("<sheetData>")

        var row = 1
        sb.append(
            textRow(
                row++,
                listOf("तारीख", "मशीन का नाम", "कुल Stitch", "रेट (₹/लाख)", "कमाई (₹)", "नोट"),
                style = 1
            )
        )
        records.forEach { r ->
            sb.append(
                mixedRow(
                    row++,
                    listOf(
                        CellValue.Text(r.dateIso),
                        CellValue.Text(r.machineName),
                        CellValue.Num(r.stitches.toDouble()),
                        CellValue.Num(r.ratePerLakh),
                        CellValue.Num(r.earnings),
                        CellValue.Text(r.note)
                    )
                )
            )
        }
        sb.append(
            mixedRow(
                row,
                listOf(
                    CellValue.Text("कुल योग"),
                    CellValue.Text("${records.size} एंट्री"),
                    CellValue.Num(report.selectedMonthStitches.toDouble()),
                    CellValue.Text(""),
                    CellValue.Num(report.selectedMonthEarnings),
                    CellValue.Text("")
                ),
                style = 1
            )
        )

        sb.append("</sheetData></worksheet>")
        return sb.toString()
    }

    private sealed class CellValue {
        data class Text(val value: String) : CellValue()
        data class Num(val value: Double) : CellValue()
    }

    private fun textRow(rowIndex: Int, values: List<String>, style: Int = 0): String {
        return mixedRow(rowIndex, values.map { CellValue.Text(it) }, style)
    }

    private fun mixedRow(rowIndex: Int, values: List<CellValue>, style: Int = 0): String {
        val sb = StringBuilder()
        sb.append("""<row r="$rowIndex">""")
        values.forEachIndexed { colIdx, cell ->
            val colRef = ('A'.code + colIdx).toChar()
            val ref = "$colRef$rowIndex"
            val styleAttr = if (style > 0) """ s="$style"""" else ""
            when (cell) {
                is CellValue.Text -> {
                    sb.append("""<c r="$ref" t="inlineStr"$styleAttr><is><t>${xmlEscape(cell.value)}</t></is></c>""")
                }
                is CellValue.Num -> {
                    val formatted = if (cell.value % 1.0 == 0.0) {
                        String.format(Locale.US, "%.0f", cell.value)
                    } else {
                        String.format(Locale.US, "%.2f", cell.value)
                    }
                    sb.append("""<c r="$ref"$styleAttr><v>$formatted</v></c>""")
                }
            }
        }
        sb.append("</row>")
        return sb.toString()
    }

    private fun xmlEscape(input: String): String {
        return input
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&apos;")
    }

    private const val CONTENT_TYPES_XML = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
  <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
  <Default Extension="xml" ContentType="application/xml"/>
  <Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>
  <Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/>
  <Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
  <Override PartName="/xl/worksheets/sheet2.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
</Types>"""

    private const val ROOT_RELS_XML = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>
</Relationships>"""

    private const val WORKBOOK_XML = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
  <sheets>
    <sheet name="सारांश रिपोर्ट" sheetId="1" r:id="rId1"/>
    <sheet name="दैनिक रिकॉर्ड" sheetId="2" r:id="rId2"/>
  </sheets>
</workbook>"""

    private const val WORKBOOK_RELS_XML = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/>
  <Relationship Id="rId2" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet2.xml"/>
  <Relationship Id="rId3" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>
</Relationships>"""

    private const val STYLES_XML = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
  <fonts count="2">
    <font><sz val="11"/><name val="Calibri"/></font>
    <font><b/><sz val="11"/><color rgb="FF1B3B6F"/><name val="Calibri"/></font>
  </fonts>
  <fills count="3">
    <fill><patternFill patternType="none"/></fill>
    <fill><patternFill patternType="gray125"/></fill>
    <fill><patternFill patternType="solid"><fgColor rgb="FFDCE6F7"/></patternFill></fill>
  </fills>
  <borders count="1">
    <border><left/><right/><top/><bottom/><diagonal/></border>
  </borders>
  <cellStyleXfs count="1">
    <xf numFmtId="0" fontId="0" fillId="0" borderId="0"/>
  </cellStyleXfs>
  <cellXfs count="2">
    <xf numFmtId="0" fontId="0" fillId="0" borderId="0" xfId="0"/>
    <xf numFmtId="0" fontId="1" fillId="2" borderId="0" xfId="0" applyFont="1" applyFill="1"/>
  </cellXfs>
</styleSheet>"""
}
