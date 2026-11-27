package com.example.data.repository

import com.example.data.local.AttemptStatus
import com.example.data.local.QuestionType
import com.example.data.local.SyncStatus

/**
 * Security-by-design DTO sent to the Student Exam Arena UI.
 * Intentionally omits `correctAnswer` so answers are never exposed in client UI state prior to submission.
 */
data class StudentExamQuestion(
    val questionId: Long,
    val index: Int,
    val topic: String,
    val type: QuestionType,
    val promptText: String,
    val imageUri: String?,
    val displayOptions: List<String>,
    val marks: Int,
    val selectedAnswer: String?,
    val isFlagged: Boolean
)

data class ActiveExamSession(
    val attemptId: Long,
    val examId: Long,
    val examTitle: String,
    val subjectName: String,
    val className: String,
    val durationMinutes: Int,
    val expiresAtMillis: Long,
    val tabLeaveWarnings: Int,
    val questions: List<StudentExamQuestion>
)

data class StudentExamCard(
    val examId: Long,
    val title: String,
    val subjectName: String,
    val className: String,
    val examType: String,
    val durationMinutes: Int,
    val questionCount: Int,
    val passMarkPercent: Int,
    val windowStartMillis: Long,
    val windowEndMillis: Long,
    val attemptStatus: AttemptStatus?,
    val attemptId: Long?,
    val resultsReleased: Boolean,
    val totalScore: Int?,
    val maxScore: Int?,
    val percentage: Double?,
    val grade: String?,
    val passed: Boolean?,
    val syncStatus: SyncStatus?
)

data class ExamResultRow(
    val attemptId: Long,
    val studentId: Long,
    val studentCode: String,
    val studentName: String,
    val totalScore: Int,
    val maxScore: Int,
    val percentage: Double,
    val grade: String,
    val passed: Boolean,
    val tabLeaveWarnings: Int,
    val submittedAtMillis: Long?,
    val syncStatus: SyncStatus
)

data class QuestionAnalysisRow(
    val questionId: Long,
    val topic: String,
    val promptText: String,
    val totalAttempts: Int,
    val missedCount: Int,
    val missRatePercent: Double
)

data class SyncStateSummary(
    val isDeviceOnline: Boolean,
    val simulatedOffline: Boolean,
    val pendingCount: Int,
    val lastSyncedAtMillis: Long?
) {
    val isEffectiveOnline: Boolean get() = isDeviceOnline && !simulatedOffline
}

sealed interface AuthResult {
    data class Success(val userId: Long, val sessionToken: String) : AuthResult
    data class Error(val message: String) : AuthResult
}
