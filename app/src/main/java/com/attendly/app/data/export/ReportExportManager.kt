package com.attendly.app.data.export

import android.content.Context
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.attendly.app.domain.logic.AttendanceCalculator
import com.attendly.app.domain.model.AttendanceMetrics
import com.attendly.app.domain.model.ClassSession
import com.attendly.app.domain.model.Subject
import com.attendly.app.domain.model.SubjectAttendanceSummary
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 100% offline PDF (via Android PdfDocument) and XLSX (via pure-Kotlin OOXML ZIP) exporter.
 */
@Singleton
class ReportExportManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val exportsDir: File
        get() = File(context.cacheDir, "exports").apply { mkdirs() }

    suspend fun exportAttendancePdf(
        studentName: String,
        semesterLabel: String,
        overall: AttendanceMetrics,
        subjectSummaries: List<SubjectAttendanceSummary>,
        sessions: List<ClassSession>,
        subjects: List<Subject>
    ): File = withContext(Dispatchers.IO) {
        val timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmm"))
        val outFile = File(exportsDir, "Attendly_Report_$timestamp.pdf")

        val pdf = PdfDocument()
        val pageWidth = 595 // A4 width in pt
        val pageHeight = 842 // A4 height in pt
        var pageNumber = 1
        var page = pdf.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
        var canvas = page.canvas
        var y = 48f

        val titlePaint = Paint().apply {
            color = Color.parseColor("#1C1C1E")
            textSize = 22f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            isAntiAlias = true
        }
        val subtitlePaint = Paint().apply {
            color = Color.parseColor("#636366")
            textSize = 12f
            isAntiAlias = true
        }
        val sectionPaint = Paint().apply {
            color = Color.parseColor("#0058BC")
            textSize = 14f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            isAntiAlias = true
        }
        val bodyPaint = Paint().apply {
            color = Color.parseColor("#1C1C1E")
            textSize = 11f
            isAntiAlias = true
        }
        val dividerPaint = Paint().apply {
            color = Color.parseColor("#E5E5EA")
            strokeWidth = 1f
        }

        fun ensureSpace(needed: Float) {
            if (y + needed > pageHeight - 48f) {
                pdf.finishPage(page)
                pageNumber++
                page = pdf.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
                canvas = page.canvas
                y = 48f
            }
        }

        canvas.drawText("Attendly — Attendance Report", 40f, y, titlePaint)
        y += 20f
        canvas.drawText(
            "$studentName · $semesterLabel · Generated ${LocalDateTime.now().format(DateTimeFormatter.ofPattern("MMM d, yyyy h:mm a"))}",
            40f,
            y,
            subtitlePaint
        )
        y += 18f
        canvas.drawLine(40f, y, pageWidth - 40f, y, dividerPaint)
        y += 24f

        canvas.drawText("Overall Summary (75% Requirement)", 40f, y, sectionPaint)
        y += 18f
        val overallPct = AttendanceCalculator.formatPercentage(overall)
        canvas.drawText(
            "Attendance: $overallPct   |   Present: ${overall.present}   |   Absent: ${overall.absent}   |   Unmarked: ${overall.unmarked}   |   Cancelled: ${overall.cancelled}",
            40f,
            y,
            bodyPaint
        )
        y += 16f
        canvas.drawText(AttendanceCalculator.smartGuidance(overall), 40f, y, subtitlePaint)
        y += 28f

        canvas.drawText("Subject Breakdown", 40f, y, sectionPaint)
        y += 18f
        for (summary in subjectSummaries) {
            ensureSpace(36f)
            val pct = AttendanceCalculator.formatPercentage(summary.metrics)
            val guidance = AttendanceCalculator.subjectShortGuidance(summary.metrics)
            canvas.drawText(
                "${summary.subject.name} (${summary.subject.code}) — $pct (${summary.metrics.present}/${summary.metrics.conducted})",
                40f,
                y,
                bodyPaint
            )
            y += 15f
            canvas.drawText("   $guidance", 40f, y, subtitlePaint)
            y += 18f
        }

        y += 10f
        ensureSpace(40f)
        canvas.drawText("Recent Class Logs", 40f, y, sectionPaint)
        y += 18f
        val subjectMap = subjects.associateBy { it.id }
        val dateFmt = DateTimeFormatter.ofPattern("yyyy-MM-dd")
        val timeFmt = DateTimeFormatter.ofPattern("HH:mm")
        for (session in sessions.take(60)) {
            ensureSpace(20f)
            val subj = subjectMap[session.subjectId]?.name ?: "Subject #${session.subjectId}"
            canvas.drawText(
                "${session.date.format(dateFmt)}  ${session.startTime.format(timeFmt)}-${session.endTime.format(timeFmt)}  $subj  [${session.status.name}]",
                40f,
                y,
                bodyPaint
            )
            y += 16f
        }

        pdf.finishPage(page)
        FileOutputStream(outFile).use { fos ->
            pdf.writeTo(fos)
        }
        pdf.close()
        outFile
    }

    suspend fun exportAttendanceXlsx(
        studentName: String,
        semesterLabel: String,
        overall: AttendanceMetrics,
        subjectSummaries: List<SubjectAttendanceSummary>,
        sessions: List<ClassSession>,
        subjects: List<Subject>
    ): File = withContext(Dispatchers.IO) {
        val timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmm"))
        val outFile = File(exportsDir, "Attendly_Report_$timestamp.xlsx")

        val summaryRows = buildList<List<String>> {
            add(listOf("Attendly Attendance Report", studentName, semesterLabel))
            add(listOf("Generated", LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME)))
            add(emptyList())
            add(listOf("Overall %", "Present", "Absent", "Conducted", "Unmarked", "Cancelled", "Guidance"))
            add(
                listOf(
                    AttendanceCalculator.formatPercentage(overall),
                    overall.present.toString(),
                    overall.absent.toString(),
                    overall.conducted.toString(),
                    overall.unmarked.toString(),
                    overall.cancelled.toString(),
                    AttendanceCalculator.smartGuidance(overall)
                )
            )
            add(emptyList())
            add(listOf("Code", "Subject", "Present", "Absent", "Conducted", "Attendance %", "Status", "Guidance"))
            for (summary in subjectSummaries) {
                add(
                    listOf(
                        summary.subject.code,
                        summary.subject.name,
                        summary.metrics.present.toString(),
                        summary.metrics.absent.toString(),
                        summary.metrics.conducted.toString(),
                        AttendanceCalculator.formatPercentage(summary.metrics),
                        if (summary.metrics.meetsRequirement) "Meets 75%" else "Below 75%",
                        AttendanceCalculator.subjectShortGuidance(summary.metrics)
                    )
                )
            }
        }

        val subjectMap = subjects.associateBy { it.id }
        val logRows = buildList<List<String>> {
            add(listOf("Date", "Start", "End", "Subject", "Code", "Room", "Type", "Status"))
            for (session in sessions) {
                val subj = subjectMap[session.subjectId]
                add(
                    listOf(
                        session.date.toString(),
                        session.startTime.toString(),
                        session.endTime.toString(),
                        subj?.name ?: "Unknown",
                        subj?.code ?: "",
                        session.room,
                        session.sessionType.label,
                        session.status.name
                    )
                )
            }
        }

        writeXlsxWorkbook(
            outFile = outFile,
            sheets = listOf(
                "Summary" to summaryRows,
                "Class Logs" to logRows
            )
        )
        outFile
    }

    internal fun writeXlsxWorkbook(outFile: File, sheets: List<Pair<String, List<List<String>>>>) {
        ZipOutputStream(FileOutputStream(outFile)).use { zip ->
            fun putEntry(name: String, content: String) {
                zip.putNextEntry(ZipEntry(name))
                zip.write(content.toByteArray(Charsets.UTF_8))
                zip.closeEntry()
            }

            val contentTypes = buildString {
                append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
                append("""<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">""")
                append("""<Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>""")
                append("""<Default Extension="xml" ContentType="application/xml"/>""")
                append("""<Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>""")
                sheets.indices.forEach { i ->
                    append("""<Override PartName="/xl/worksheets/sheet${i + 1}.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>""")
                }
                append("""</Types>""")
            }
            putEntry("[Content_Types].xml", contentTypes)

            putEntry(
                "_rels/.rels",
                """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""" +
                    """<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">""" +
                    """<Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>""" +
                    """</Relationships>"""
            )

            val workbookXml = buildString {
                append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
                append("""<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">""")
                append("""<sheets>""")
                sheets.forEachIndexed { idx, (title, _) ->
                    append("""<sheet name="${xmlEscape(title)}" sheetId="${idx + 1}" r:id="rId${idx + 1}"/>""")
                }
                append("""</sheets></workbook>""")
            }
            putEntry("xl/workbook.xml", workbookXml)

            val workbookRels = buildString {
                append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
                append("""<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">""")
                sheets.indices.forEach { idx ->
                    append("""<Relationship Id="rId${idx + 1}" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet${idx + 1}.xml"/>""")
                }
                append("""</Relationships>""")
            }
            putEntry("xl/_rels/workbook.xml.rels", workbookRels)

            sheets.forEachIndexed { idx, (_, rows) ->
                val sheetXml = buildString {
                    append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
                    append("""<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"><sheetData>""")
                    rows.forEachIndexed { rIdx, row ->
                        val rowNum = rIdx + 1
                        append("""<row r="$rowNum">""")
                        row.forEachIndexed { cIdx, value ->
                            val colRef = columnLetter(cIdx) + rowNum
                            val numVal = value.toDoubleOrNull()
                            if (numVal != null && !value.startsWith("0") || value == "0") {
                                append("""<c r="$colRef"><v>$value</v></c>""")
                            } else {
                                append("""<c r="$colRef" t="inlineStr"><is><t>${xmlEscape(value)}</t></is></c>""")
                            }
                        }
                        append("""</row>""")
                    }
                    append("""</sheetData></worksheet>""")
                }
                putEntry("xl/worksheets/sheet${idx + 1}.xml", sheetXml)
            }
        }
    }

    private fun columnLetter(index: Int): String {
        var n = index
        val sb = StringBuilder()
        while (n >= 0) {
            sb.append(('A' + (n % 26)))
            n = (n / 26) - 1
        }
        return sb.reverse().toString()
    }

    private fun xmlEscape(text: String): String = text
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
        .replace("'", "&apos;")
}
