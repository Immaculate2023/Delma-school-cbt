package com.example.data.repository

import androidx.room.withTransaction
import com.example.data.local.AppDatabase
import com.example.data.local.AttemptAnswerEntity
import com.example.data.local.AttemptStatus
import com.example.data.local.AuditLogEntity
import com.example.data.local.ClassRoomEntity
import com.example.data.local.DatabaseSeeder
import com.example.data.local.ExamAttemptEntity
import com.example.data.local.ExamEntity
import com.example.data.local.ExamSelectionMode
import com.example.data.local.JsonCodec
import com.example.data.local.QuestionEntity
import com.example.data.local.QuestionType
import com.example.data.local.SchoolEntity
import com.example.data.local.SubjectEntity
import com.example.data.local.SyncOutboxEntity
import com.example.data.local.SyncStatus
import com.example.data.local.UserEntity
import com.example.data.local.UserRole
import com.example.security.PasswordHasher
import kotlinx.coroutines.flow.Flow
import java.util.UUID

class CbtRepository(private val db: AppDatabase) {

    private val schoolDao = db.schoolDao()
    private val userDao = db.userDao()
    private val questionDao = db.questionDao()
    private val examDao = db.examDao()
    private val attemptDao = db.attemptDao()
    private val auditSyncDao = db.auditSyncDao()

    val schoolFlow: Flow<SchoolEntity?> = schoolDao.observeSchool()
    val classesFlow: Flow<List<ClassRoomEntity>> = schoolDao.observeClasses()
    val subjectsFlow: Flow<List<SubjectEntity>> = schoolDao.observeSubjects()
    val usersFlow: Flow<List<UserEntity>> = userDao.observeAllUsers()
    val questionsFlow: Flow<List<QuestionEntity>> = questionDao.observeAllQuestions()
    val examsFlow: Flow<List<ExamEntity>> = examDao.observeAllExams()
    val attemptsFlow: Flow<List<ExamAttemptEntity>> = attemptDao.observeAllAttempts()
    val auditLogsFlow: Flow<List<AuditLogEntity>> = auditSyncDao.observeAuditLogs()
    val syncOutboxFlow: Flow<List<SyncOutboxEntity>> = auditSyncDao.observeSyncOutbox()

    suspend fun ensureSeeded() {
        DatabaseSeeder.seedIfEmpty(db)
    }

    suspend fun login(userCode: String, secret: String, forceReplaceSession: Boolean): AuthResult {
        val cleanCode = userCode.trim().uppercase()
        if (cleanCode.isBlank() || secret.isBlank()) {
            return AuthResult.Error("Enter both User ID and Password/PIN.")
        }
        val user = userDao.findByUserCode(cleanCode)
            ?: return AuthResult.Error("No account found for ID '$cleanCode'.")

        if (!user.isActive) {
            return AuthResult.Error("This account is deactivated. Contact the School Admin.")
        }

        if (!PasswordHasher.verify(secret, user.salt, user.passwordHash)) {
            logAudit(user.id, cleanCode, user.role.name, "LOGIN_FAILED", "Invalid PIN/Password attempt.")
            return AuthResult.Error("Incorrect Password or PIN.")
        }

        // Single active session enforcement for Students
        if (user.role == UserRole.STUDENT && !user.activeSessionToken.isNullOrBlank() && !forceReplaceSession) {
            logAudit(user.id, cleanCode, user.role.name, "SESSION_CONFLICT", "Blocked duplicate active student session.")
            return AuthResult.Error(
                "An active session already exists for $cleanCode. Tap 'Take Over Session' or ask an Admin to reset."
            )
        }

        val token = UUID.randomUUID().toString()
        userDao.updateSessionToken(user.id, token)
        logAudit(user.id, user.userCode, user.role.name, "LOGIN_SUCCESS", "${user.fullName} signed in.")
        return AuthResult.Success(user.id, token)
    }

    suspend fun logout(user: UserEntity) {
        userDao.updateSessionToken(user.id, null)
        logAudit(user.id, user.userCode, user.role.name, "LOGOUT", "${user.fullName} signed out.")
    }

    suspend fun getUserById(userId: Long): UserEntity? = userDao.findById(userId)

    suspend fun resetStudentSession(adminOrTeacher: UserEntity, targetUser: UserEntity) {
        userDao.updateSessionToken(targetUser.id, null)
        logAudit(
            adminOrTeacher.id,
            adminOrTeacher.userCode,
            adminOrTeacher.role.name,
            "SESSION_RESET",
            "Cleared active session lock for ${targetUser.userCode} (${targetUser.fullName})."
        )
    }

    suspend fun toggleUserActive(admin: UserEntity, targetUser: UserEntity) {
        val newState = !targetUser.isActive
        userDao.setUserActive(targetUser.id, newState)
        if (!newState) {
            userDao.updateSessionToken(targetUser.id, null)
        }
        logAudit(
            admin.id,
            admin.userCode,
            admin.role.name,
            if (newState) "USER_ACTIVATED" else "USER_DEACTIVATED",
            "Changed active status of ${targetUser.userCode} to $newState."
        )
    }

    suspend fun createUser(
        actor: UserEntity,
        userCode: String,
        fullName: String,
        role: UserRole,
        secret: String,
        classId: Long?,
        subjectIdsCsv: String
    ): Result<Long> = runCatching {
        val code = userCode.trim().uppercase()
        require(code.isNotBlank()) { "User ID is required." }
        require(fullName.isNotBlank()) { "Full name is required." }
        require(secret.length >= 4) { "Password/PIN must be at least 4 characters." }
        val existing = userDao.findByUserCode(code)
        require(existing == null) { "User ID '$code' already exists." }

        val salt = PasswordHasher.generateSalt()
        val hash = PasswordHasher.hashPassword(secret, salt)
        val id = userDao.insertUser(
            UserEntity(
                userCode = code,
                fullName = fullName.trim(),
                role = role,
                passwordHash = hash,
                salt = salt,
                classId = classId,
                subjectIdsCsv = subjectIdsCsv
            )
        )
        logAudit(actor.id, actor.userCode, actor.role.name, "USER_CREATED", "Created $role account $code ($fullName).")
        id
    }

    suspend fun updateSchool(actor: UserEntity, school: SchoolEntity) {
        schoolDao.upsertSchool(school)
        logAudit(actor.id, actor.userCode, actor.role.name, "SCHOOL_UPDATED", "Updated school profile: ${school.name} (${school.currentTerm}).")
    }

    suspend fun createClassRoom(actor: UserEntity, name: String, level: String) {
        if (name.isBlank()) return
        schoolDao.insertClass(ClassRoomEntity(name = name.trim(), level = level.trim().ifBlank { "Secondary" }))
        logAudit(actor.id, actor.userCode, actor.role.name, "CLASS_CREATED", "Added class $name.")
    }

    suspend fun createSubject(actor: UserEntity, name: String, code: String) {
        if (name.isBlank() || code.isBlank()) return
        schoolDao.insertSubject(SubjectEntity(name = name.trim(), code = code.trim().uppercase()))
        logAudit(actor.id, actor.userCode, actor.role.name, "SUBJECT_CREATED", "Added subject $name ($code).")
    }

    suspend fun saveQuestion(actor: UserEntity, question: QuestionEntity): Long {
        val id = if (question.id == 0L) {
            questionDao.insertQuestion(question)
        } else {
            questionDao.updateQuestion(question)
            question.id
        }
        logAudit(
            actor.id,
            actor.userCode,
            actor.role.name,
            if (question.id == 0L) "QUESTION_ADDED" else "QUESTION_UPDATED",
            "Saved ${question.type.name} question in topic '${question.topic}'."
        )
        return id
    }

    suspend fun deleteQuestion(actor: UserEntity, question: QuestionEntity) {
        questionDao.deleteQuestion(question.id)
        logAudit(actor.id, actor.userCode, actor.role.name, "QUESTION_DELETED", "Deleted question #${question.id} (${question.topic}).")
    }

    suspend fun bulkImportQuestions(actor: UserEntity, questions: List<QuestionEntity>): Int {
        if (questions.isEmpty()) return 0
        questionDao.insertQuestions(questions)
        logAudit(
            actor.id,
            actor.userCode,
            actor.role.name,
            "CSV_BULK_IMPORT",
            "Imported ${questions.size} questions via CSV."
        )
        return questions.size
    }

    suspend fun createExam(actor: UserEntity, exam: ExamEntity): Long {
        val id = examDao.insertExam(exam)
        logAudit(
            actor.id,
            actor.userCode,
            actor.role.name,
            "EXAM_CREATED",
            "Created exam '${exam.title}' (${exam.questionCount} questions, ${exam.durationMinutes} mins)."
        )
        return id
    }

    suspend fun setResultsReleased(actor: UserEntity, exam: ExamEntity, released: Boolean) {
        examDao.setResultsReleased(exam.id, released)
        logAudit(
            actor.id,
            actor.userCode,
            actor.role.name,
            if (released) "RESULTS_RELEASED" else "RESULTS_WITHHELD",
            "${if (released) "Released" else "Withheld"} results for '${exam.title}'."
        )
    }

    suspend fun startOrResumeExam(
        student: UserEntity,
        examId: Long,
        sessionToken: String
    ): Result<ActiveExamSession> = runCatching {
        val exam = examDao.getExamById(examId) ?: error("Exam not found.")
        val now = System.currentTimeMillis()
        require(exam.isPublished) { "This exam is not published yet." }

        val existing = attemptDao.getAttemptForExamAndStudent(examId, student.id)
        if (existing != null && existing.status != AttemptStatus.IN_PROGRESS) {
            error("You have already submitted this exam.")
        }

        val subjects = schoolDao.getSubjectsOnce().associateBy { it.id }
        val classes = schoolDao.getClassesOnce().associateBy { it.id }
        val subjectName = subjects[exam.subjectId]?.name ?: "Subject"
        val className = classes[exam.classId]?.name ?: "Class"

        val attempt: ExamAttemptEntity = if (existing != null) {
            // Recover interrupted session and bind current sessionToken
            val updated = existing.copy(sessionToken = sessionToken)
            attemptDao.updateAttempt(updated)
            logAudit(student.id, student.userCode, student.role.name, "EXAM_RESUMED", "Recovered active exam '${exam.title}'.")
            updated
        } else {
            require(now in exam.windowStartMillis..exam.windowEndMillis) {
                "Exam is outside its scheduled window."
            }
            val selectedQuestions: List<QuestionEntity> = when (exam.selectionMode) {
                ExamSelectionMode.MANUAL -> {
                    val manualIds = exam.manualQuestionIdsCsv.split(",")
                        .mapNotNull { it.trim().toLongOrNull() }
                    val byId = questionDao.getQuestionsByIds(manualIds).associateBy { it.id }
                    val ordered = manualIds.mapNotNull { byId[it] }
                    if (exam.shuffleQuestions) ordered.shuffled() else ordered
                }
                ExamSelectionMode.RANDOM_FROM_BANK -> {
                    val bank = questionDao.getQuestionsForSubjectAndClass(exam.subjectId, exam.classId)
                    require(bank.isNotEmpty()) { "No questions found in question bank for this subject and class." }
                    val pool = if (exam.shuffleQuestions) bank.shuffled() else bank
                    pool.take(exam.questionCount.coerceAtMost(pool.size))
                }
            }

            require(selectedQuestions.isNotEmpty()) { "Exam has no questions configured." }

            val qOrder = selectedQuestions.map { it.id }
            val optionOrderMap = mutableMapOf<Long, List<String>>()
            selectedQuestions.forEach { q ->
                val rawOpts = JsonCodec.decodeStringList(q.optionsJson)
                val finalOpts = if (exam.shuffleOptions && q.type == QuestionType.MCQ) {
                    rawOpts.shuffled()
                } else {
                    rawOpts
                }
                optionOrderMap[q.id] = finalOpts
            }

            val expiresAt = now + exam.durationMinutes * 60_000L
            val newAttempt = ExamAttemptEntity(
                examId = exam.id,
                studentId = student.id,
                sessionToken = sessionToken,
                startedAtMillis = now,
                expiresAtMillis = expiresAt,
                status = AttemptStatus.IN_PROGRESS,
                questionOrderJson = JsonCodec.encodeLongList(qOrder),
                optionOrderJson = JsonCodec.encodeOptionOrderMap(optionOrderMap)
            )
            val attemptId = attemptDao.insertAttempt(newAttempt)
            logAudit(student.id, student.userCode, student.role.name, "EXAM_STARTED", "Started '${exam.title}' (${qOrder.size} questions).")
            newAttempt.copy(id = attemptId)
        }

        buildActiveSessionDto(attempt, exam, subjectName, className)
    }

    private suspend fun buildActiveSessionDto(
        attempt: ExamAttemptEntity,
        exam: ExamEntity,
        subjectName: String,
        className: String
    ): ActiveExamSession {
        val qIds = JsonCodec.decodeLongList(attempt.questionOrderJson)
        val optionMap = JsonCodec.decodeOptionOrderMap(attempt.optionOrderJson)
        val questionsById = questionDao.getQuestionsByIds(qIds).associateBy { it.id }
        val answersByQId = attemptDao.getAnswersForAttemptOnce(attempt.id).associateBy { it.questionId }

        val uiQuestions = qIds.mapIndexedNotNull { idx, qId ->
            val q = questionsById[qId] ?: return@mapIndexedNotNull null
            val ans = answersByQId[qId]
            val opts = optionMap[qId] ?: JsonCodec.decodeStringList(q.optionsJson)
            // Notice: q.correctAnswer is NEVER placed in StudentExamQuestion!
            StudentExamQuestion(
                questionId = q.id,
                index = idx,
                topic = q.topic,
                type = q.type,
                promptText = q.promptText,
                imageUri = q.imageUri,
                displayOptions = opts,
                marks = if (exam.marksPerQuestion > 0) exam.marksPerQuestion else q.marks,
                selectedAnswer = ans?.selectedAnswer,
                isFlagged = ans?.isFlagged ?: false
            )
        }

        return ActiveExamSession(
            attemptId = attempt.id,
            examId = exam.id,
            examTitle = exam.title,
            subjectName = subjectName,
            className = className,
            durationMinutes = exam.durationMinutes,
            expiresAtMillis = attempt.expiresAtMillis,
            tabLeaveWarnings = attempt.tabLeaveWarnings,
            questions = uiQuestions
        )
    }

    suspend fun saveAnswer(attemptId: Long, questionId: Long, selectedAnswer: String?, isFlagged: Boolean) {
        val existing = attemptDao.getAnswersForAttemptOnce(attemptId).find { it.questionId == questionId }
        attemptDao.upsertAnswer(
            AttemptAnswerEntity(
                attemptId = attemptId,
                questionId = questionId,
                selectedAnswer = selectedAnswer,
                isFlagged = isFlagged,
                isCorrect = existing?.isCorrect,
                marksAwarded = existing?.marksAwarded ?: 0,
                updatedAtMillis = System.currentTimeMillis()
            )
        )
    }

    suspend fun recordTabLeaveWarning(student: UserEntity, attemptId: Long, examTitle: String): Int {
        val attempt = attemptDao.getAttemptById(attemptId) ?: return 0
        if (attempt.status != AttemptStatus.IN_PROGRESS) return attempt.tabLeaveWarnings
        val updatedCount = attempt.tabLeaveWarnings + 1
        attemptDao.updateAttempt(attempt.copy(tabLeaveWarnings = updatedCount))
        logAudit(
            student.id,
            student.userCode,
            student.role.name,
            "EXAM_FOCUS_LOST",
            "Tab/app leave #$updatedCount detected during '$examTitle'."
        )
        return updatedCount
    }

    suspend fun submitExam(
        student: UserEntity,
        attemptId: Long,
        timedOut: Boolean,
        isEffectiveOnline: Boolean
    ): ExamAttemptEntity? {
        return db.withTransaction {
            val attempt = attemptDao.getAttemptById(attemptId) ?: return@withTransaction null
            if (attempt.status != AttemptStatus.IN_PROGRESS) return@withTransaction attempt

            val exam = examDao.getExamById(attempt.examId) ?: return@withTransaction null
            val qIds = JsonCodec.decodeLongList(attempt.questionOrderJson)
            val questions = questionDao.getQuestionsByIds(qIds).associateBy { it.id }
            val existingAnswers = attemptDao.getAnswersForAttemptOnce(attemptId).associateBy { it.questionId }

            var totalScore = 0
            var maxScore = 0
            val gradedAnswers = mutableListOf<AttemptAnswerEntity>()

            qIds.forEach { qId ->
                val q = questions[qId] ?: return@forEach
                val qMarks = if (exam.marksPerQuestion > 0) exam.marksPerQuestion else q.marks
                maxScore += qMarks
                val ans = existingAnswers[qId]
                val chosen = ans?.selectedAnswer?.trim()
                val correct = q.correctAnswer.trim()
                val isCorrect = when (q.type) {
                    QuestionType.FILL_BLANK -> chosen != null && chosen.equals(correct, ignoreCase = true)
                    QuestionType.TRUE_FALSE, QuestionType.MCQ -> chosen != null && chosen == correct
                }
                val awarded = if (isCorrect) qMarks else 0
                totalScore += awarded

                gradedAnswers.add(
                    AttemptAnswerEntity(
                        attemptId = attemptId,
                        questionId = qId,
                        selectedAnswer = ans?.selectedAnswer,
                        isFlagged = ans?.isFlagged ?: false,
                        isCorrect = isCorrect,
                        marksAwarded = awarded,
                        updatedAtMillis = System.currentTimeMillis()
                    )
                )
            }

            attemptDao.upsertAnswers(gradedAnswers)

            val percentage = if (maxScore > 0) (totalScore * 100.0) / maxScore else 0.0
            val grade = DatabaseSeeder.computeWaecGrade(percentage)
            val passed = percentage >= exam.passMarkPercent
            val now = System.currentTimeMillis()
            val syncStatus = if (isEffectiveOnline) SyncStatus.SYNCED else SyncStatus.PENDING_SYNC

            val finalAttempt = attempt.copy(
                submittedAtMillis = now,
                status = if (timedOut) AttemptStatus.TIMED_OUT else AttemptStatus.SUBMITTED,
                totalScore = totalScore,
                maxScore = maxScore,
                percentage = percentage,
                grade = grade,
                passed = passed,
                syncStatus = syncStatus
            )
            attemptDao.updateAttempt(finalAttempt)

            auditSyncDao.insertOutboxItem(
                SyncOutboxEntity(
                    entityType = "EXAM_SUBMISSION",
                    entityId = attemptId,
                    payloadSummary = "${student.userCode} • ${exam.title} • $totalScore/$maxScore (${"%.1f".format(percentage)}%)",
                    status = syncStatus,
                    createdAtMillis = now,
                    syncedAtMillis = if (isEffectiveOnline) now else null
                )
            )

            logAudit(
                student.id,
                student.userCode,
                student.role.name,
                if (timedOut) "EXAM_AUTO_SUBMITTED" else "EXAM_SUBMITTED",
                "Submitted '${exam.title}': $totalScore/$maxScore ($grade) [${syncStatus.name}]."
            )

            finalAttempt
        }
    }

    suspend fun syncPendingOutbox(actor: UserEntity?): Int {
        val pending = auditSyncDao.getPendingOutboxItems()
        if (pending.isEmpty()) return 0
        val now = System.currentTimeMillis()
        db.withTransaction {
            pending.forEach { item ->
                auditSyncDao.markOutboxSynced(item.id, now)
                if (item.entityType == "EXAM_SUBMISSION") {
                    auditSyncDao.markAttemptSynced(item.entityId)
                }
            }
            if (actor != null) {
                auditSyncDao.insertAuditLog(
                    AuditLogEntity(
                        actorUserId = actor.id,
                        actorCode = actor.userCode,
                        actorRole = actor.role.name,
                        action = "OFFLINE_SYNC_COMPLETED",
                        details = "Synced ${pending.size} queued exam submission(s) to school server.",
                        timestampMillis = now
                    )
                )
            }
        }
        return pending.size
    }

    suspend fun buildQuestionAnalysis(examId: Long): List<QuestionAnalysisRow> {
        val attempts = attemptDao.getAttemptsForExamOnce(examId)
            .filter { it.status != AttemptStatus.IN_PROGRESS }
        if (attempts.isEmpty()) return emptyList()

        val attemptIds = attempts.map { it.id }
        val answers = attemptDao.getAnswersForAttemptsOnce(attemptIds)
        val groupedByQ = answers.groupBy { it.questionId }
        val questionsById = questionDao.getQuestionsByIds(groupedByQ.keys.toList()).associateBy { it.id }

        return groupedByQ.mapNotNull { (qId, qAnswers) ->
            val q = questionsById[qId] ?: return@mapNotNull null
            val total = qAnswers.size
            val missed = qAnswers.count { it.isCorrect != true }
            val missRate = if (total > 0) (missed * 100.0) / total else 0.0
            QuestionAnalysisRow(
                questionId = qId,
                topic = q.topic,
                promptText = q.promptText,
                totalAttempts = total,
                missedCount = missed,
                missRatePercent = missRate
            )
        }.sortedByDescending { it.missRatePercent }
    }

    suspend fun getInProgressAttempt(studentId: Long): ExamAttemptEntity? {
        return attemptDao.getInProgressAttemptForStudent(studentId)
    }

    private suspend fun logAudit(
        actorId: Long?,
        actorCode: String,
        actorRole: String,
        action: String,
        details: String
    ) {
        auditSyncDao.insertAuditLog(
            AuditLogEntity(
                actorUserId = actorId,
                actorCode = actorCode,
                actorRole = actorRole,
                action = action,
                details = details
            )
        )
    }
}
