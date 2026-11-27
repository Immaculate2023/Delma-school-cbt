package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface SchoolDao {
    @Query("SELECT * FROM schools WHERE id = 1 LIMIT 1")
    fun observeSchool(): Flow<SchoolEntity?>

    @Query("SELECT * FROM schools WHERE id = 1 LIMIT 1")
    suspend fun getSchoolOnce(): SchoolEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSchool(school: SchoolEntity)

    @Query("SELECT * FROM class_rooms ORDER BY name ASC")
    fun observeClasses(): Flow<List<ClassRoomEntity>>

    @Query("SELECT * FROM class_rooms ORDER BY name ASC")
    suspend fun getClassesOnce(): List<ClassRoomEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertClass(classRoom: ClassRoomEntity): Long

    @Query("SELECT * FROM subjects ORDER BY name ASC")
    fun observeSubjects(): Flow<List<SubjectEntity>>

    @Query("SELECT * FROM subjects ORDER BY name ASC")
    suspend fun getSubjectsOnce(): List<SubjectEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSubject(subject: SubjectEntity): Long
}

@Dao
interface UserDao {
    @Query("SELECT * FROM users ORDER BY role ASC, userCode ASC")
    fun observeAllUsers(): Flow<List<UserEntity>>

    @Query("SELECT * FROM users WHERE role = :role ORDER BY userCode ASC")
    fun observeUsersByRole(role: UserRole): Flow<List<UserEntity>>

    @Query("SELECT * FROM users WHERE UPPER(userCode) = UPPER(:userCode) LIMIT 1")
    suspend fun findByUserCode(userCode: String): UserEntity?

    @Query("SELECT * FROM users WHERE id = :id LIMIT 1")
    suspend fun findById(id: Long): UserEntity?

    @Query("SELECT * FROM users WHERE id = :id LIMIT 1")
    fun observeById(id: Long): Flow<UserEntity?>

    @Query("SELECT COUNT(*) FROM users")
    suspend fun countUsers(): Int

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertUser(user: UserEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertUsers(users: List<UserEntity>): List<Long>

    @Update
    suspend fun updateUser(user: UserEntity)

    @Query("UPDATE users SET activeSessionToken = :token WHERE id = :userId")
    suspend fun updateSessionToken(userId: Long, token: String?)

    @Query("UPDATE users SET isActive = :active WHERE id = :userId")
    suspend fun setUserActive(userId: Long, active: Boolean)
}

@Dao
interface QuestionDao {
    @Query("SELECT * FROM questions ORDER BY id DESC")
    fun observeAllQuestions(): Flow<List<QuestionEntity>>

    @Query("SELECT * FROM questions WHERE subjectId = :subjectId AND classId = :classId ORDER BY id ASC")
    suspend fun getQuestionsForSubjectAndClass(subjectId: Long, classId: Long): List<QuestionEntity>

    @Query("SELECT * FROM questions WHERE id IN (:ids)")
    suspend fun getQuestionsByIds(ids: List<Long>): List<QuestionEntity>

    @Query("SELECT * FROM questions WHERE id = :id LIMIT 1")
    suspend fun getQuestionById(id: Long): QuestionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertQuestion(question: QuestionEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertQuestions(questions: List<QuestionEntity>): List<Long>

    @Update
    suspend fun updateQuestion(question: QuestionEntity)

    @Query("DELETE FROM questions WHERE id = :id")
    suspend fun deleteQuestion(id: Long)
}

@Dao
interface ExamDao {
    @Query("SELECT * FROM exams ORDER BY createdAtMillis DESC")
    fun observeAllExams(): Flow<List<ExamEntity>>

    @Query("SELECT * FROM exams WHERE isPublished = 1 AND classId = :classId ORDER BY windowStartMillis ASC")
    fun observePublishedExamsForClass(classId: Long): Flow<List<ExamEntity>>

    @Query("SELECT * FROM exams WHERE id = :examId LIMIT 1")
    suspend fun getExamById(examId: Long): ExamEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExam(exam: ExamEntity): Long

    @Update
    suspend fun updateExam(exam: ExamEntity)

    @Query("UPDATE exams SET resultsReleased = :released WHERE id = :examId")
    suspend fun setResultsReleased(examId: Long, released: Boolean)

    @Query("UPDATE exams SET isPublished = :published WHERE id = :examId")
    suspend fun setPublished(examId: Long, published: Boolean)
}

@Dao
interface AttemptDao {
    @Query("SELECT * FROM exam_attempts ORDER BY startedAtMillis DESC")
    fun observeAllAttempts(): Flow<List<ExamAttemptEntity>>

    @Query("SELECT * FROM exam_attempts WHERE studentId = :studentId ORDER BY startedAtMillis DESC")
    fun observeStudentAttempts(studentId: Long): Flow<List<ExamAttemptEntity>>

    @Query("SELECT * FROM exam_attempts WHERE examId = :examId ORDER BY percentage DESC, submittedAtMillis ASC")
    fun observeAttemptsForExam(examId: Long): Flow<List<ExamAttemptEntity>>

    @Query("SELECT * FROM exam_attempts WHERE examId = :examId ORDER BY percentage DESC")
    suspend fun getAttemptsForExamOnce(examId: Long): List<ExamAttemptEntity>

    @Query("SELECT * FROM exam_attempts WHERE examId = :examId AND studentId = :studentId LIMIT 1")
    suspend fun getAttemptForExamAndStudent(examId: Long, studentId: Long): ExamAttemptEntity?

    @Query("SELECT * FROM exam_attempts WHERE studentId = :studentId AND status = 'IN_PROGRESS' LIMIT 1")
    suspend fun getInProgressAttemptForStudent(studentId: Long): ExamAttemptEntity?

    @Query("SELECT * FROM exam_attempts WHERE id = :attemptId LIMIT 1")
    suspend fun getAttemptById(attemptId: Long): ExamAttemptEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAttempt(attempt: ExamAttemptEntity): Long

    @Update
    suspend fun updateAttempt(attempt: ExamAttemptEntity)

    @Query("SELECT * FROM attempt_answers WHERE attemptId = :attemptId")
    fun observeAnswersForAttempt(attemptId: Long): Flow<List<AttemptAnswerEntity>>

    @Query("SELECT * FROM attempt_answers WHERE attemptId = :attemptId")
    suspend fun getAnswersForAttemptOnce(attemptId: Long): List<AttemptAnswerEntity>

    @Query("SELECT * FROM attempt_answers WHERE attemptId IN (:attemptIds)")
    suspend fun getAnswersForAttemptsOnce(attemptIds: List<Long>): List<AttemptAnswerEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAnswer(answer: AttemptAnswerEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAnswers(answers: List<AttemptAnswerEntity>)
}

@Dao
interface AuditSyncDao {
    @Query("SELECT * FROM audit_logs ORDER BY timestampMillis DESC LIMIT 200")
    fun observeAuditLogs(): Flow<List<AuditLogEntity>>

    @Insert
    suspend fun insertAuditLog(log: AuditLogEntity)

    @Query("SELECT * FROM sync_outbox ORDER BY createdAtMillis DESC")
    fun observeSyncOutbox(): Flow<List<SyncOutboxEntity>>

    @Query("SELECT * FROM sync_outbox WHERE status = 'PENDING_SYNC' ORDER BY createdAtMillis ASC")
    suspend fun getPendingOutboxItems(): List<SyncOutboxEntity>

    @Insert
    suspend fun insertOutboxItem(item: SyncOutboxEntity): Long

    @Query("UPDATE sync_outbox SET status = 'SYNCED', syncedAtMillis = :syncedAt WHERE id = :id")
    suspend fun markOutboxSynced(id: Long, syncedAt: Long)

    @Query("UPDATE exam_attempts SET syncStatus = 'SYNCED' WHERE id = :attemptId")
    suspend fun markAttemptSynced(attemptId: Long)
}
