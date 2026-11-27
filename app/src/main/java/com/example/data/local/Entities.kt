package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "schools")
data class SchoolEntity(
    @PrimaryKey val id: Long = 1L,
    val name: String,
    val motto: String,
    val address: String,
    val currentTerm: String,
    val academicSession: String
)

@Entity(tableName = "class_rooms")
data class ClassRoomEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val level: String
)

@Entity(tableName = "subjects")
data class SubjectEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val code: String
)

@Entity(
    tableName = "users",
    indices = [Index(value = ["userCode"], unique = true), Index(value = ["role"])]
)
data class UserEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userCode: String,
    val fullName: String,
    val role: UserRole,
    val passwordHash: String,
    val salt: String,
    val classId: Long? = null,
    val subjectIdsCsv: String = "",
    val activeSessionToken: String? = null,
    val isActive: Boolean = true,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "questions",
    indices = [Index(value = ["subjectId"]), Index(value = ["classId"])]
)
data class QuestionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val subjectId: Long,
    val classId: Long,
    val topic: String,
    val type: QuestionType,
    val promptText: String,
    val imageUri: String? = null,
    val optionsJson: String,
    val correctAnswer: String,
    val marks: Int = 1,
    val difficulty: String = "Medium",
    val createdByUserId: Long,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "exams",
    indices = [Index(value = ["subjectId"]), Index(value = ["classId"])]
)
data class ExamEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val subjectId: Long,
    val classId: Long,
    val examType: String,
    val windowStartMillis: Long,
    val windowEndMillis: Long,
    val durationMinutes: Int,
    val questionCount: Int,
    val marksPerQuestion: Int,
    val passMarkPercent: Int,
    val selectionMode: ExamSelectionMode,
    val manualQuestionIdsCsv: String = "",
    val shuffleQuestions: Boolean = true,
    val shuffleOptions: Boolean = true,
    val resultsReleased: Boolean = false,
    val isPublished: Boolean = true,
    val createdByUserId: Long,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "exam_attempts",
    indices = [
        Index(value = ["examId"]),
        Index(value = ["studentId"]),
        Index(value = ["examId", "studentId"])
    ]
)
data class ExamAttemptEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val examId: Long,
    val studentId: Long,
    val sessionToken: String,
    val startedAtMillis: Long,
    val expiresAtMillis: Long,
    val submittedAtMillis: Long? = null,
    val status: AttemptStatus = AttemptStatus.IN_PROGRESS,
    val questionOrderJson: String,
    val optionOrderJson: String,
    val tabLeaveWarnings: Int = 0,
    val totalScore: Int = 0,
    val maxScore: Int = 0,
    val percentage: Double = 0.0,
    val grade: String = "-",
    val passed: Boolean = false,
    val syncStatus: SyncStatus = SyncStatus.PENDING_SYNC
)

@Entity(
    tableName = "attempt_answers",
    primaryKeys = ["attemptId", "questionId"],
    indices = [Index(value = ["attemptId"])]
)
data class AttemptAnswerEntity(
    val attemptId: Long,
    val questionId: Long,
    val selectedAnswer: String? = null,
    val isFlagged: Boolean = false,
    val isCorrect: Boolean? = null,
    val marksAwarded: Int = 0,
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "audit_logs",
    indices = [Index(value = ["timestampMillis"])]
)
data class AuditLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val actorUserId: Long?,
    val actorCode: String,
    val actorRole: String,
    val action: String,
    val details: String,
    val timestampMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "sync_outbox",
    indices = [Index(value = ["status"])]
)
data class SyncOutboxEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val entityType: String,
    val entityId: Long,
    val payloadSummary: String,
    val status: SyncStatus = SyncStatus.PENDING_SYNC,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val syncedAtMillis: Long? = null
)
