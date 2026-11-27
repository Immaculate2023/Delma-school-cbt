package com.example

import com.example.data.local.DatabaseSeeder
import com.example.data.local.QuestionType
import com.example.util.CsvHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CbtCoreLogicTest {

    @Test
    fun waecGradingScale_mapsPercentagesCorrectly() {
        assertEquals("A1", DatabaseSeeder.computeWaecGrade(82.0))
        assertEquals("B2", DatabaseSeeder.computeWaecGrade(72.0))
        assertEquals("C6", DatabaseSeeder.computeWaecGrade(50.0))
        assertEquals("F9", DatabaseSeeder.computeWaecGrade(35.0))
    }

    @Test
    fun csvTemplateAndImport_parsesMcqTrueFalseAndFillBlank() {
        val template = CsvHelper.generateQuestionTemplateCsv()
        val outcome = CsvHelper.parseQuestionsCsv(
            csvContent = template,
            subjectId = 1L,
            classId = 1L,
            createdByUserId = 2L
        )
        assertEquals(3, outcome.importedQuestions.size)
        assertEquals(0, outcome.skippedRows)
        assertEquals(QuestionType.MCQ, outcome.importedQuestions[0].type)
        assertEquals(QuestionType.TRUE_FALSE, outcome.importedQuestions[1].type)
        assertEquals(QuestionType.FILL_BLANK, outcome.importedQuestions[2].type)
        assertTrue(outcome.importedQuestions[0].promptText.contains("sin(30°)"))
    }
}
