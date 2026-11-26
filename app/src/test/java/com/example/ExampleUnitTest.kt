package com.example

import com.example.data.SalaryRecordEntity
import com.example.ui.viewmodel.MachineEarningsSummary
import com.example.ui.viewmodel.MonthlyReportSummary
import com.example.util.FormatUtils
import com.example.util.ReportExporter
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.ZipInputStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun salaryFormula_matchesPerLakhExamples() {
        assertEquals(190.0, FormatUtils.calculateEarnings(100_000L, 190.0), 0.001)
        assertEquals(200.0, FormatUtils.calculateEarnings(100_000L, 200.0), 0.001)
        assertEquals(180.0, FormatUtils.calculateEarnings(100_000L, 180.0), 0.001)
        assertEquals(285.0, FormatUtils.calculateEarnings(150_000L, 190.0), 0.001)
        assertEquals(90.0, FormatUtils.calculateEarnings(50_000L, 180.0), 0.001)
    }

    @Test
    fun indianNumberAndRupeeFormatting_groupsLakhsCorrectly() {
        assertEquals("1,00,000", FormatUtils.formatIndianInteger(100_000L))
        assertEquals("12,50,000", FormatUtils.formatIndianInteger(1_250_000L))
        assertEquals("₹1,25,450", FormatUtils.formatRupees(125_450.0))
        assertEquals("₹190.50", FormatUtils.formatRupees(190.5))
    }

    @Test
    fun excelXlsxExporter_createsValidWorkbookZipWithBothSheets() {
        val report = MonthlyReportSummary(
            selectedYearMonth = "2026-11",
            todayEarnings = 390.0,
            selectedMonthEarnings = 390.0,
            selectedMonthStitches = 200_000L,
            selectedMonthEntryCount = 2,
            machineBreakdown = listOf(
                MachineEarningsSummary("मशीन 1", 1L, "मशीन 1", 0, 100_000L, 190.0, 1, 0.49f),
                MachineEarningsSummary("मशीन 2", 2L, "मशीन 2", 1, 100_000L, 200.0, 1, 0.51f)
            )
        )
        val records = listOf(
            SalaryRecordEntity(1L, 1L, "मशीन 1", 190.0, 100_000L, 190.0, "2026-11-26", "दिन की शिफ्ट"),
            SalaryRecordEntity(2L, 2L, "मशीन 2", 200.0, 100_000L, 200.0, "2026-11-26", "")
        )

        val out = ByteArrayOutputStream()
        ReportExporter.writeExcelXlsxReport(out, report, records)
        val entries = mutableSetOf<String>()
        ZipInputStream(ByteArrayInputStream(out.toByteArray())).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                entries.add(entry.name)
                entry = zis.nextEntry
            }
        }
        assertTrue(entries.contains("[Content_Types].xml"))
        assertTrue(entries.contains("xl/workbook.xml"))
        assertTrue(entries.contains("xl/worksheets/sheet1.xml"))
        assertTrue(entries.contains("xl/worksheets/sheet2.xml"))
    }
}
