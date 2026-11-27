package com.example.util

import com.example.data.local.JsonCodec
import com.example.data.local.QuestionEntity
import com.example.data.local.QuestionType
import com.example.data.repository.ExamResultRow

object CsvHelper {

    fun generateQuestionTemplateCsv(): String {
        val header = "topic,type,prompt,optionA,optionB,optionC,optionD,optionE,correctAnswer,marks,difficulty"
        val sample1 = "\"Trigonometry\",\"MCQ\",\"What is sin(30°)?\",\"0.5\",\"1\",\"√3/2\",\"0\",\"\",\"0.5\",\"2\",\"Easy\""
        val sample2 = "\"Geometry\",\"TRUE_FALSE\",\"A triangle can have two obtuse angles.\",\"True\",\"False\",\"\",\"\",\"\",\"False\",\"1\",\"Easy\""
        val sample3 = "\"Algebra\",\"FILL_BLANK\",\"Solve 2x = 14; x = ____\",\"\",\"\",\"\",\"\",\"\",\"7\",\"2\",\"Medium\""
        return listOf(header, sample1, sample2, sample3).joinToString("\n")
    }

    data class CsvParseOutcome(
        val importedQuestions: List<QuestionEntity>,
        val skippedRows: Int,
        val errors: List<String>
    )

    fun parseQuestionsCsv(
        csvContent: String,
        subjectId: Long,
        classId: Long,
        createdByUserId: Long
    ): CsvParseOutcome {
        val lines = csvContent.lines().map { it.trim() }.filter { it.isNotEmpty() }
        if (lines.isEmpty()) {
            return CsvParseOutcome(emptyList(), 0, listOf("CSV file is empty."))
        }

        val startIndex = if (lines.first().lowercase().startsWith("topic,")) 1 else 0
        val parsed = mutableListOf<QuestionEntity>()
        val errors = mutableListOf<String>()
        var skipped = 0

        for (i in startIndex until lines.size) {
            val cols = parseCsvLine(lines[i])
            if (cols.size < 9) {
                skipped++
                errors.add("Row ${i + 1}: Expected at least 9 columns.")
                continue
            }
            val topic = cols[0].ifBlank { "General" }
            val typeStr = cols[1].uppercase()
            val type = runCatching { QuestionType.valueOf(typeStr) }.getOrNull() ?: QuestionType.MCQ
            val prompt = cols[2]
            val optA = cols[3]
            val optB = cols[4]
            val optC = cols[5]
            val optD = cols[6]
            val optE = cols[7]
            val correct = cols[8]
            val marks = cols.getOrNull(9)?.toIntOrNull()?.coerceAtLeast(1) ?: 1
            val difficulty = cols.getOrNull(10)?.ifBlank { "Medium" } ?: "Medium"

            if (prompt.isBlank() || correct.isBlank()) {
                skipped++
                errors.add("Row ${i + 1}: Prompt and correctAnswer are required.")
                continue
            }

            val options = when (type) {
                QuestionType.TRUE_FALSE -> listOf("True", "False")
                QuestionType.FILL_BLANK -> emptyList()
                QuestionType.MCQ -> listOf(optA, optB, optC, optD, optE).filter { it.isNotBlank() }
            }

            if (type == QuestionType.MCQ && options.size < 2) {
                skipped++
                errors.add("Row ${i + 1}: MCQ needs at least 2 options.")
                continue
            }

            parsed.add(
                QuestionEntity(
                    subjectId = subjectId,
                    classId = classId,
                    topic = topic,
                    type = type,
                    promptText = prompt,
                    optionsJson = JsonCodec.encodeStringList(options),
                    correctAnswer = correct,
                    marks = marks,
                    difficulty = difficulty,
                    createdByUserId = createdByUserId
                )
            )
        }
        return CsvParseOutcome(parsed, skipped, errors)
    }

    fun generateResultsCsv(examTitle: String, rows: List<ExamResultRow>): String {
        val sb = StringBuilder()
        sb.appendLine("Exam,${escapeCsv(examTitle)}")
        sb.appendLine("Student ID,Student Name,Score,Max Score,Percentage,Grade,Status,Tab Warnings,Sync Status")
        rows.forEach { row ->
            sb.appendLine(
                listOf(
                    escapeCsv(row.studentCode),
                    escapeCsv(row.studentName),
                    row.totalScore.toString(),
                    row.maxScore.toString(),
                    "%.1f%%".format(row.percentage),
                    escapeCsv(row.grade),
                    if (row.passed) "PASS" else "FAIL",
                    row.tabLeaveWarnings.toString(),
                    row.syncStatus.name
                ).joinToString(",")
            )
        }
        return sb.toString()
    }

    private fun escapeCsv(value: String): String {
        val escaped = value.replace("\"", "\"\"")
        return "\"$escaped\""
    }

    private fun parseCsvLine(line: String): List<String> {
        val result = mutableListOf<String>()
        val current = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < line.length) {
            val ch = line[i]
            if (ch == '"') {
                if (inQuotes && i + 1 < line.length && line[i + 1] == '"') {
                    current.append('"')
                    i++
                } else {
                    inQuotes = !inQuotes
                }
            } else if (ch == ',' && !inQuotes) {
                result.add(current.toString().trim())
                current.clear()
            } else {
                current.append(ch)
            }
            i++
        }
        result.add(current.toString().trim())
        return result
    }
}
