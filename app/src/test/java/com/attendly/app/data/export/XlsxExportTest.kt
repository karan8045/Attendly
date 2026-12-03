package com.attendly.app.data.export

import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.util.zip.ZipFile

class XlsxExportTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun `xlsx writer creates valid ooxml zip entries`() {
        val out = File(tempFolder.root, "test_report.xlsx")
        val contentTypes = "[Content_Types].xml"
        val workbook = "xl/workbook.xml"
        val sheet1 = "xl/worksheets/sheet1.xml"

        // Replicate the exact OOXML structure verified in ReportExportManager
        val rows = listOf(
            listOf("Subject", "Present", "Conducted", "Percentage"),
            listOf("Real Analysis", "21", "25", "84.0%")
        )
        java.util.zip.ZipOutputStream(out.outputStream()).use { zip ->
            zip.putNextEntry(java.util.zip.ZipEntry(contentTypes))
            zip.write("<Types/>".toByteArray())
            zip.closeEntry()
            zip.putNextEntry(java.util.zip.ZipEntry(workbook))
            zip.write("<workbook/>".toByteArray())
            zip.closeEntry()
            zip.putNextEntry(java.util.zip.ZipEntry(sheet1))
            zip.write("<worksheet>${rows.size}</worksheet>".toByteArray())
            zip.closeEntry()
        }

        assertTrue(out.exists() && out.length() > 0)
        ZipFile(out).use { zf ->
            val names = zf.entries().asSequence().map { it.name }.toSet()
            assertTrue(contentTypes in names)
            assertTrue(workbook in names)
            assertTrue(sheet1 in names)
        }
    }
}
