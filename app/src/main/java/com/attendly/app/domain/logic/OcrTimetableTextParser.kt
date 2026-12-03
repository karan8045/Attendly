package com.attendly.app.domain.logic

import com.attendly.app.domain.model.OcrParsedSlot
import com.attendly.app.domain.model.SessionType
import java.time.DayOfWeek
import java.time.LocalTime
import java.util.UUID

/**
 * Pure-Kotlin offline parser that converts OCR-recognized text lines from timetable images
 * into structured [OcrParsedSlot] candidates for user review and import.
 */
object OcrTimetableTextParser {

    private val dayTokenRegex = Regex(
        """\b(mon(?:day)?|tue(?:sday)?|wed(?:nesday)?|thu(?:rsday)?|fri(?:day)?|sat(?:urday)?)\b""",
        RegexOption.IGNORE_CASE
    )

    private val timeRangeRegex = Regex(
        """(\d{1,2}[:.]\d{2}\s*(?:AM|PM)?)\s*[-–to]+\s*(\d{1,2}[:.]\d{2}\s*(?:AM|PM)?)""",
        RegexOption.IGNORE_CASE
    )

    private val roomRegex = Regex(
        """\b(?:Room|Rm|Lab|Hall|LH|CR)\s*[-:#]?\s*[A-Za-z0-9-]+\b""",
        RegexOption.IGNORE_CASE
    )

    fun parse(rawText: String): List<OcrParsedSlot> {
        if (rawText.isBlank()) return emptyList()
        val lines = rawText.lines().map { it.trim() }.filter { it.isNotEmpty() }
        val results = mutableListOf<OcrParsedSlot>()
        var currentDay = DayOfWeek.MONDAY

        for (index in lines.indices) {
            val line = lines[index]
            val dayMatch = dayTokenRegex.find(line)
            if (dayMatch != null) {
                parseDay(dayMatch.groupValues[1])?.let { currentDay = it }
            }

            val timeMatch = timeRangeRegex.find(line)
            if (timeMatch != null) {
                val startTime = parseTime(timeMatch.groupValues[1])
                val endTime = parseTime(timeMatch.groupValues[2])
                if (startTime != null && endTime != null && endTime.isAfter(startTime)) {
                    val roomMatch = roomRegex.find(line)
                    val cleaned = line
                        .replace(timeMatch.value, " ")
                        .let { s -> if (dayMatch != null) s.replace(dayMatch.value, " ") else s }
                        .let { s -> if (roomMatch != null) s.replace(roomMatch.value, " ") else s }
                        .replace(Regex("""[|•·]+"""), " ")
                        .trim()

                    val fallbackNextLine = if (cleaned.length < 3 && index + 1 < lines.size) {
                        val candidate = lines[index + 1]
                        if (timeRangeRegex.find(candidate) == null && dayTokenRegex.find(candidate) == null) {
                            candidate
                        } else ""
                    } else ""

                    val subjectName = (cleaned.ifBlank { fallbackNextLine })
                        .replace(Regex("""\s+"""), " ")
                        .trim()
                        .ifBlank { "Imported Class" }

                    val sessionType = when {
                        line.contains("lab", ignoreCase = true) -> SessionType.LAB
                        line.contains("tut", ignoreCase = true) -> SessionType.TUTORIAL
                        else -> SessionType.LECTURE
                    }

                    results += OcrParsedSlot(
                        tempId = UUID.randomUUID().toString(),
                        subjectName = subjectName,
                        subjectCode = deriveSubjectCode(subjectName),
                        dayOfWeek = currentDay,
                        startTime = startTime,
                        endTime = endTime,
                        room = roomMatch?.value?.trim().orEmpty(),
                        sessionType = sessionType
                    )
                }
            }
        }
        return results
    }

    internal fun parseDay(token: String): DayOfWeek? = when (token.lowercase().take(3)) {
        "mon" -> DayOfWeek.MONDAY
        "tue" -> DayOfWeek.TUESDAY
        "wed" -> DayOfWeek.WEDNESDAY
        "thu" -> DayOfWeek.THURSDAY
        "fri" -> DayOfWeek.FRIDAY
        "sat" -> DayOfWeek.SATURDAY
        else -> null
    }

    internal fun parseTime(raw: String): LocalTime? {
        val normalized = raw.trim().uppercase().replace('.', ':')
        val isPm = normalized.endsWith("PM")
        val isAm = normalized.endsWith("AM")
        val timePart = normalized.removeSuffix("AM").removeSuffix("PM").trim()
        val parts = timePart.split(':')
        if (parts.size != 2) return null
        val rawHour = parts[0].toIntOrNull() ?: return null
        val minute = parts[1].toIntOrNull() ?: return null
        if (minute !in 0..59) return null
        val hour24 = when {
            isPm && rawHour in 1..11 -> rawHour + 12
            isAm && rawHour == 12 -> 0
            rawHour in 0..23 -> rawHour
            else -> return null
        }
        return LocalTime.of(hour24, minute)
    }

    internal fun deriveSubjectCode(name: String): String {
        val words = name.split(Regex("""\s+""")).filter { it.isNotBlank() }
        if (words.isEmpty()) return "CLS"
        if (words.size == 1) return words[0].take(4).uppercase()
        return words.take(4).joinToString("") { it.first().uppercaseChar().toString() }
    }
}
