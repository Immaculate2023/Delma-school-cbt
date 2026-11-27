package com.example.ui

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppDatabase
import com.example.data.local.AppPreferences
import com.example.data.local.AttemptStatus
import com.example.data.local.AuditLogEntity
import com.example.data.local.ClassRoomEntity
import com.example.data.local.ExamAttemptEntity
import com.example.data.local.ExamEntity
import com.example.data.local.FontScaleMode
import com.example.data.local.QuestionEntity
import com.example.data.local.SchoolEntity
import com.example.data.local.SubjectEntity
import com.example.data.local.SyncOutboxEntity
import com.example.data.local.SyncStatus
import com.example.data.local.ThemeMode
import com.example.data.local.UserEntity
import com.example.data.local.UserPreferencesState
import com.example.data.local.UserRole
import com.example.data.repository.ActiveExamSession
import com.example.data.repository.AuthResult
import com.example.data.repository.CbtRepository
import com.example.data.repository.ExamResultRow
import com.example.data.repository.QuestionAnalysisRow
import com.example.data.repository.StudentExamCard
import com.example.data.repository.SyncStateSummary
import com.example.util.CsvHelper
import com.example.util.NetworkMonitor
import com.example.util.PdfReportGenerator
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ExamArenaUiState(
    val session: ActiveExamSession? = null,
    val currentIndex: Int = 0,
    val remainingSeconds: Long = 0L,
    val lastSavedMillis: Long = 0L,
    val showTabLeaveDialog: Boolean = false,
    val isSubmitting: Boolean = false
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val db = AppDatabase.getInstance(application)
    private val prefs = AppPreferences(application)
    private val networkMonitor = NetworkMonitor(application)
    private val repository = CbtRepository(db)

    private val _currentUser = MutableStateFlow<UserEntity?>(null)
    val currentUser: StateFlow<UserEntity?> = _currentUser.asStateFlow()

    private val _sessionToken = MutableStateFlow<String?>(null)

    private val _isInitializing = MutableStateFlow(true)
    val isInitializing: StateFlow<Boolean> = _isInitializing.asStateFlow()

    private val _loginError = MutableStateFlow<String?>(null)
    val loginError: StateFlow<String?> = _loginError.asStateFlow()

    private val _sessionConflictPending = MutableStateFlow(false)
    val sessionConflictPending: StateFlow<Boolean> = _sessionConflictPending.asStateFlow()

    private val _examArenaState = MutableStateFlow(ExamArenaUiState())
    val examArenaState: StateFlow<ExamArenaUiState> = _examArenaState.asStateFlow()

    private val _lastSubmittedAttempt = MutableStateFlow<ExamAttemptEntity?>(null)
    val lastSubmittedAttempt: StateFlow<ExamAttemptEntity?> = _lastSubmittedAttempt.asStateFlow()

    private val _selectedAnalysisExamId = MutableStateFlow<Long?>(null)
    val selectedAnalysisExamId: StateFlow<Long?> = _selectedAnalysisExamId.asStateFlow()

    private val _questionAnalysis = MutableStateFlow<List<QuestionAnalysisRow>>(emptyList())
    val questionAnalysis: StateFlow<List<QuestionAnalysisRow>> = _questionAnalysis.asStateFlow()

    private val _snackbarEvents = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val snackbarEvents: SharedFlow<String> = _snackbarEvents.asSharedFlow()

    private var timerJob: Job? = null

    val preferences: StateFlow<UserPreferencesState> = prefs.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, UserPreferencesState())

    val school: StateFlow<SchoolEntity?> = repository.schoolFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val classes: StateFlow<List<ClassRoomEntity>> = repository.classesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val subjects: StateFlow<List<SubjectEntity>> = repository.subjectsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val users: StateFlow<List<UserEntity>> = repository.usersFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val questions: StateFlow<List<QuestionEntity>> = repository.questionsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val exams: StateFlow<List<ExamEntity>> = repository.examsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val attempts: StateFlow<List<ExamAttemptEntity>> = repository.attemptsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val auditLogs: StateFlow<List<AuditLogEntity>> = repository.auditLogsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val syncOutbox: StateFlow<List<SyncOutboxEntity>> = repository.syncOutboxFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val syncSummary: StateFlow<SyncStateSummary> = combine(
        networkMonitor.isDeviceOnline,
        preferences,
        syncOutbox
    ) { deviceOnline, prefState, outbox ->
        val pendingCount = outbox.count { it.status == SyncStatus.PENDING_SYNC }
        val lastSynced = outbox.mapNotNull { it.syncedAtMillis }.maxOrNull()
        SyncStateSummary(
            isDeviceOnline = deviceOnline,
            simulatedOffline = prefState.simulatedOffline,
            pendingCount = pendingCount,
            lastSyncedAtMillis = lastSynced
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.Eagerly,
        SyncStateSummary(isDeviceOnline = true, simulatedOffline = false, pendingCount = 0, lastSyncedAtMillis = null)
    )

    val studentExamCards: StateFlow<List<StudentExamCard>> = combine(
        currentUser,
        exams,
        subjects,
        classes,
        attempts
    ) { user, examList, subjectList, classList, attemptList ->
        if (user == null || user.role != UserRole.STUDENT) return@combine emptyList()
        val subjectMap = subjectList.associateBy { it.id }
        val classMap = classList.associateBy { it.id }
        val myAttempts = attemptList.filter { it.studentId == user.id }.associateBy { it.examId }

        examList
            .filter { it.isPublished && (user.classId == null || it.classId == user.classId) }
            .map { exam ->
                val attempt = myAttempts[exam.id]
                val canSeeResult = attempt != null &&
                    attempt.status != AttemptStatus.IN_PROGRESS &&
                    exam.resultsReleased
                StudentExamCard(
                    examId = exam.id,
                    title = exam.title,
                    subjectName = subjectMap[exam.subjectId]?.name ?: "Subject",
                    className = classMap[exam.classId]?.name ?: "Class",
                    examType = exam.examType,
                    durationMinutes = exam.durationMinutes,
                    questionCount = exam.questionCount,
                    passMarkPercent = exam.passMarkPercent,
                    windowStartMillis = exam.windowStartMillis,
                    windowEndMillis = exam.windowEndMillis,
                    attemptStatus = attempt?.status,
                    attemptId = attempt?.id,
                    resultsReleased = exam.resultsReleased,
                    totalScore = if (canSeeResult) attempt?.totalScore else null,
                    maxScore = if (canSeeResult) attempt?.maxScore else null,
                    percentage = if (canSeeResult) attempt?.percentage else null,
                    grade = if (canSeeResult) attempt?.grade else null,
                    passed = if (canSeeResult) attempt?.passed else null,
                    syncStatus = attempt?.syncStatus
                )
            }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
            val savedPrefs = prefs.preferencesFlow.first()
            val uid = savedPrefs.activeUserId
            val token = savedPrefs.activeSessionToken
            if (uid != null && !token.isNullOrBlank()) {
                val user = repository.getUserById(uid)
                if (user != null && user.isActive && user.activeSessionToken == token) {
                    _currentUser.value = user
                    _sessionToken.value = token
                    if (user.role == UserRole.STUDENT) {
                        val inProgress = repository.getInProgressAttempt(user.id)
                        if (inProgress != null) {
                            resumeExam(inProgress.examId)
                        }
                    }
                } else {
                    prefs.clearSession()
                }
            }
            _isInitializing.value = false
        }

        // Auto-sync queued items whenever effective connectivity returns
        viewModelScope.launch {
            syncSummary.collect { summary ->
                if (summary.isEffectiveOnline && summary.pendingCount > 0) {
                    val synced = repository.syncPendingOutbox(_currentUser.value)
                    if (synced > 0) {
                        _snackbarEvents.tryEmit("Synced $synced offline record(s) automatically.")
                    }
                }
            }
        }
    }

    fun login(userCode: String, secret: String, forceTakeOver: Boolean = false) {
        viewModelScope.launch {
            _loginError.value = null
            _sessionConflictPending.value = false
            when (val result = repository.login(userCode, secret, forceTakeOver)) {
                is AuthResult.Success -> {
                    val user = repository.getUserById(result.userId)
                    if (user != null) {
                        prefs.saveSession(user.id, result.sessionToken)
                        _sessionToken.value = result.sessionToken
                        _currentUser.value = user
                        if (user.role == UserRole.STUDENT) {
                            val inProgress = repository.getInProgressAttempt(user.id)
                            if (inProgress != null) {
                                resumeExam(inProgress.examId)
                            }
                        }
                    }
                }
                is AuthResult.Error -> {
                    _loginError.value = result.message
                    if (result.message.contains("active session already exists", ignoreCase = true)) {
                        _sessionConflictPending.value = true
                    }
                }
            }
        }
    }

    fun clearLoginError() {
        _loginError.value = null
        _sessionConflictPending.value = false
    }

    fun logout() {
        viewModelScope.launch {
            timerJob?.cancel()
            _currentUser.value?.let { repository.logout(it) }
            prefs.clearSession()
            _sessionToken.value = null
            _currentUser.value = null
            _examArenaState.value = ExamArenaUiState()
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { prefs.setThemeMode(mode) }
    }

    fun setHighContrast(enabled: Boolean) {
        viewModelScope.launch { prefs.setHighContrast(enabled) }
    }

    fun setFontScale(mode: FontScaleMode) {
        viewModelScope.launch { prefs.setFontScale(mode) }
    }

    fun toggleSimulatedOffline() {
        viewModelScope.launch {
            val next = !preferences.value.simulatedOffline
            prefs.setSimulatedOffline(next)
            _snackbarEvents.tryEmit(
                if (next) "Offline Lab Mode enabled — exams save locally & queue sync."
                else "Online Mode restored."
            )
        }
    }

    fun triggerManualSync() {
        viewModelScope.launch {
            if (!syncSummary.value.isEffectiveOnline) {
                _snackbarEvents.tryEmit("Device is offline. Queued records will sync when online.")
                return@launch
            }
            val count = repository.syncPendingOutbox(_currentUser.value)
            _snackbarEvents.tryEmit(
                if (count > 0) "Successfully synced $count queued record(s)."
                else "All records are already synced."
            )
        }
    }

    // --- Exam Arena Actions ---

    fun startExam(examId: Long, onStarted: () -> Unit) {
        resumeExam(examId, onStarted)
    }

    private fun resumeExam(examId: Long, onStarted: (() -> Unit)? = null) {
        val student = _currentUser.value ?: return
        val token = _sessionToken.value ?: return
        viewModelScope.launch {
            repository.startOrResumeExam(student, examId, token)
                .onSuccess { session ->
                    val remaining = ((session.expiresAtMillis - System.currentTimeMillis()) / 1000L)
                        .coerceAtLeast(0L)
                    _examArenaState.value = ExamArenaUiState(
                        session = session,
                        currentIndex = 0,
                        remainingSeconds = remaining,
                        lastSavedMillis = System.currentTimeMillis()
                    )
                    if (remaining <= 0L) {
                        submitActiveExam(timedOut = true)
                    } else {
                        startCountdownTimer(session.expiresAtMillis)
                        onStarted?.invoke()
                    }
                }
                .onFailure {
                    _snackbarEvents.tryEmit(it.message ?: "Unable to start exam.")
                }
        }
    }

    private fun startCountdownTimer(expiresAtMillis: Long) {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            var tickCounter = 0
            while (true) {
                val remaining = ((expiresAtMillis - System.currentTimeMillis()) / 1000L).coerceAtLeast(0L)
                _examArenaState.value = _examArenaState.value.copy(remainingSeconds = remaining)
                if (remaining <= 0L) {
                    submitActiveExam(timedOut = true)
                    break
                }
                // Periodic auto-save heartbeat every 5 seconds
                tickCounter++
                if (tickCounter % 5 == 0) {
                    flushCurrentQuestionSave()
                }
                delay(1000L)
            }
        }
    }

    private suspend fun flushCurrentQuestionSave() {
        val state = _examArenaState.value
        val session = state.session ?: return
        val currentQ = session.questions.getOrNull(state.currentIndex) ?: return
        repository.saveAnswer(
            attemptId = session.attemptId,
            questionId = currentQ.questionId,
            selectedAnswer = currentQ.selectedAnswer,
            isFlagged = currentQ.isFlagged
        )
        _examArenaState.value = _examArenaState.value.copy(lastSavedMillis = System.currentTimeMillis())
    }

    fun selectAnswer(questionId: Long, answer: String) {
        val state = _examArenaState.value
        val session = state.session ?: return
        val updatedQuestions = session.questions.map { q ->
            if (q.questionId == questionId) q.copy(selectedAnswer = answer) else q
        }
        val targetQ = updatedQuestions.find { it.questionId == questionId } ?: return
        _examArenaState.value = state.copy(
            session = session.copy(questions = updatedQuestions),
            lastSavedMillis = System.currentTimeMillis()
        )
        viewModelScope.launch {
            repository.saveAnswer(session.attemptId, questionId, answer, targetQ.isFlagged)
        }
    }

    fun toggleFlagQuestion(questionId: Long) {
        val state = _examArenaState.value
        val session = state.session ?: return
        val updatedQuestions = session.questions.map { q ->
            if (q.questionId == questionId) q.copy(isFlagged = !q.isFlagged) else q
        }
        val targetQ = updatedQuestions.find { it.questionId == questionId } ?: return
        _examArenaState.value = state.copy(
            session = session.copy(questions = updatedQuestions),
            lastSavedMillis = System.currentTimeMillis()
        )
        viewModelScope.launch {
            repository.saveAnswer(session.attemptId, questionId, targetQ.selectedAnswer, targetQ.isFlagged)
        }
    }

    fun navigateToQuestion(index: Int) {
        val session = _examArenaState.value.session ?: return
        if (index in session.questions.indices) {
            _examArenaState.value = _examArenaState.value.copy(currentIndex = index)
        }
    }

    fun onExamFocusLost() {
        val student = _currentUser.value ?: return
        val session = _examArenaState.value.session ?: return
        if (_examArenaState.value.isSubmitting) return
        viewModelScope.launch {
            val warnings = repository.recordTabLeaveWarning(student, session.attemptId, session.examTitle)
            _examArenaState.value = _examArenaState.value.copy(
                session = session.copy(tabLeaveWarnings = warnings),
                showTabLeaveDialog = true
            )
        }
    }

    fun dismissTabLeaveDialog() {
        _examArenaState.value = _examArenaState.value.copy(showTabLeaveDialog = false)
    }

    fun submitActiveExam(timedOut: Boolean = false, onSubmitted: (() -> Unit)? = null) {
        val student = _currentUser.value ?: return
        val session = _examArenaState.value.session ?: return
        if (_examArenaState.value.isSubmitting) return

        _examArenaState.value = _examArenaState.value.copy(isSubmitting = true)
        timerJob?.cancel()

        viewModelScope.launch {
            // Ensure all in-memory answers are flushed before grading
            session.questions.forEach { q ->
                repository.saveAnswer(session.attemptId, q.questionId, q.selectedAnswer, q.isFlagged)
            }
            val result = repository.submitExam(
                student = student,
                attemptId = session.attemptId,
                timedOut = timedOut,
                isEffectiveOnline = syncSummary.value.isEffectiveOnline
            )
            _lastSubmittedAttempt.value = result
            _examArenaState.value = ExamArenaUiState()
            val msg = if (timedOut) {
                "Time elapsed! Exam auto-submitted and graded locally."
            } else if (syncSummary.value.isEffectiveOnline) {
                "Exam submitted and synced!"
            } else {
                "Exam saved offline! Queued to sync when connection returns."
            }
            _snackbarEvents.tryEmit(msg)
            onSubmitted?.invoke()
        }
    }

    // --- Teacher Actions ---

    fun saveQuestion(question: QuestionEntity) {
        val actor = _currentUser.value ?: return
        viewModelScope.launch {
            repository.saveQuestion(actor, question)
            _snackbarEvents.tryEmit("Question saved to bank.")
        }
    }

    fun deleteQuestion(question: QuestionEntity) {
        val actor = _currentUser.value ?: return
        viewModelScope.launch {
            repository.deleteQuestion(actor, question)
            _snackbarEvents.tryEmit("Question deleted.")
        }
    }

    fun importQuestionsFromCsv(context: Context, uri: Uri, subjectId: Long, classId: Long) {
        val actor = _currentUser.value ?: return
        viewModelScope.launch {
            runCatching {
                val text = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                    ?: error("Could not read selected CSV file.")
                val outcome = CsvHelper.parseQuestionsCsv(text, subjectId, classId, actor.id)
                val inserted = repository.bulkImportQuestions(actor, outcome.importedQuestions)
                if (inserted > 0) {
                    _snackbarEvents.tryEmit("Imported $inserted questions (${outcome.skippedRows} skipped).")
                } else {
                    _snackbarEvents.tryEmit(outcome.errors.firstOrNull() ?: "No valid questions found in CSV.")
                }
            }.onFailure {
                _snackbarEvents.tryEmit("CSV import failed: ${it.message}")
            }
        }
    }

    fun writeCsvTemplateToUri(context: Context, uri: Uri) {
        viewModelScope.launch {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use {
                    it.write(CsvHelper.generateQuestionTemplateCsv())
                }
                _snackbarEvents.tryEmit("CSV template saved successfully.")
            }.onFailure {
                _snackbarEvents.tryEmit("Failed to save template: ${it.message}")
            }
        }
    }

    fun createExam(exam: ExamEntity) {
        val actor = _currentUser.value ?: return
        viewModelScope.launch {
            repository.createExam(actor, exam)
            _snackbarEvents.tryEmit("Exam '${exam.title}' published.")
        }
    }

    fun toggleResultsReleased(exam: ExamEntity) {
        val actor = _currentUser.value ?: return
        viewModelScope.launch {
            val next = !exam.resultsReleased
            repository.setResultsReleased(actor, exam, next)
            _snackbarEvents.tryEmit(
                if (next) "Results released to students." else "Results hidden from students."
            )
        }
    }

    fun loadExamAnalytics(examId: Long) {
        _selectedAnalysisExamId.value = examId
        viewModelScope.launch {
            _questionAnalysis.value = repository.buildQuestionAnalysis(examId)
        }
    }

    fun getResultsForExam(examId: Long): List<ExamResultRow> {
        val userMap = users.value.associateBy { it.id }
        return attempts.value
            .filter { it.examId == examId && it.status != AttemptStatus.IN_PROGRESS }
            .sortedByDescending { it.percentage }
            .map { attempt ->
                val stu = userMap[attempt.studentId]
                ExamResultRow(
                    attemptId = attempt.id,
                    studentId = attempt.studentId,
                    studentCode = stu?.userCode ?: "STD",
                    studentName = stu?.fullName ?: "Student",
                    totalScore = attempt.totalScore,
                    maxScore = attempt.maxScore,
                    percentage = attempt.percentage,
                    grade = attempt.grade,
                    passed = attempt.passed,
                    tabLeaveWarnings = attempt.tabLeaveWarnings,
                    submittedAtMillis = attempt.submittedAtMillis,
                    syncStatus = attempt.syncStatus
                )
            }
    }

    fun exportResultsCsvToUri(context: Context, uri: Uri, examTitle: String, rows: List<ExamResultRow>) {
        viewModelScope.launch {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use {
                    it.write(CsvHelper.generateResultsCsv(examTitle, rows))
                }
                _snackbarEvents.tryEmit("Excel-ready CSV results exported.")
            }.onFailure {
                _snackbarEvents.tryEmit("CSV export failed: ${it.message}")
            }
        }
    }

    fun printOrShareClassPdf(context: Context, exam: ExamEntity, printDirectly: Boolean) {
        val currentSchool = school.value ?: return
        val subjectName = subjects.value.find { it.id == exam.subjectId }?.name ?: "Subject"
        val className = classes.value.find { it.id == exam.classId }?.name ?: "Class"
        val rows = getResultsForExam(exam.id)
        val file = PdfReportGenerator.createClassReportPdf(
            context, currentSchool, exam.title, subjectName, className, rows
        )
        if (printDirectly) {
            PdfReportGenerator.printPdfFile(context, file, "${exam.title} Marksheet")
        } else {
            PdfReportGenerator.shareFile(context, file, "application/pdf", "Share Class Results PDF")
        }
    }

    fun printOrShareStudentSlip(context: Context, examId: Long, attemptId: Long, printDirectly: Boolean) {
        val currentSchool = school.value ?: return
        val exam = exams.value.find { it.id == examId } ?: return
        val subjectName = subjects.value.find { it.id == exam.subjectId }?.name ?: "Subject"
        val className = classes.value.find { it.id == exam.classId }?.name ?: "Class"
        val row = getResultsForExam(examId).find { it.attemptId == attemptId } ?: return
        val file = PdfReportGenerator.createStudentReportSlipPdf(
            context, currentSchool, exam.title, subjectName, className, row
        )
        if (printDirectly) {
            PdfReportGenerator.printPdfFile(context, file, "Result Slip - ${row.studentCode}")
        } else {
            PdfReportGenerator.shareFile(context, file, "application/pdf", "Share Student Result Slip")
        }
    }

    // --- Admin Actions ---

    fun updateSchoolProfile(schoolEntity: SchoolEntity) {
        val actor = _currentUser.value ?: return
        viewModelScope.launch {
            repository.updateSchool(actor, schoolEntity)
            _snackbarEvents.tryEmit("School profile saved.")
        }
    }

    fun addClassRoom(name: String, level: String) {
        val actor = _currentUser.value ?: return
        viewModelScope.launch {
            repository.createClassRoom(actor, name, level)
            _snackbarEvents.tryEmit("Class '$name' added.")
        }
    }

    fun addSubject(name: String, code: String) {
        val actor = _currentUser.value ?: return
        viewModelScope.launch {
            repository.createSubject(actor, name, code)
            _snackbarEvents.tryEmit("Subject '$name' added.")
        }
    }

    fun createUserAccount(
        userCode: String,
        fullName: String,
        role: UserRole,
        secret: String,
        classId: Long?,
        subjectIdsCsv: String
    ) {
        val actor = _currentUser.value ?: return
        viewModelScope.launch {
            repository.createUser(actor, userCode, fullName, role, secret, classId, subjectIdsCsv)
                .onSuccess {
                    _snackbarEvents.tryEmit("Created $role account $userCode.")
                }
                .onFailure {
                    _snackbarEvents.tryEmit(it.message ?: "Failed to create user.")
                }
        }
    }

    fun resetStudentSession(targetUser: UserEntity) {
        val actor = _currentUser.value ?: return
        viewModelScope.launch {
            repository.resetStudentSession(actor, targetUser)
            _snackbarEvents.tryEmit("Session lock cleared for ${targetUser.userCode}.")
        }
    }

    fun toggleUserActive(targetUser: UserEntity) {
        val actor = _currentUser.value ?: return
        viewModelScope.launch {
            repository.toggleUserActive(actor, targetUser)
        }
    }
}
