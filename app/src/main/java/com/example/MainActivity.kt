package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.data.local.UserRole
import com.example.ui.MainViewModel
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.ExamArenaScreen
import com.example.ui.screens.LoginScreen
import com.example.ui.screens.StudentDashboardScreen
import com.example.ui.screens.StudentResultSlipScreen
import com.example.ui.screens.TeacherDashboardScreen
import com.example.ui.screens.UserGuideScreen
import com.example.ui.theme.ScholaCbtTheme

private object AppRoutes {
    const val LOGIN = "login"
    const val STUDENT_HOME = "student_home"
    const val EXAM_ARENA = "exam_arena"
    const val STUDENT_RESULT_SLIP = "student_result_slip"
    const val TEACHER_HOME = "teacher_home"
    const val ADMIN_HOME = "admin_home"
    const val USER_GUIDE = "user_guide"
}

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val prefs by viewModel.preferences.collectAsStateWithLifecycle()

            ScholaCbtTheme(
                themeMode = prefs.themeMode,
                highContrast = prefs.highContrast,
                fontScaleMode = prefs.fontScaleMode
            ) {
                ScholaCbtApp(viewModel = viewModel)
            }
        }
    }
}

@Composable
private fun ScholaCbtApp(viewModel: MainViewModel) {
    val context = LocalContext.current
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }

    val isInitializing by viewModel.isInitializing.collectAsStateWithLifecycle()
    val currentUser by viewModel.currentUser.collectAsStateWithLifecycle()
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val syncSummary by viewModel.syncSummary.collectAsStateWithLifecycle()
    val school by viewModel.school.collectAsStateWithLifecycle()
    val classes by viewModel.classes.collectAsStateWithLifecycle()
    val subjects by viewModel.subjects.collectAsStateWithLifecycle()
    val users by viewModel.users.collectAsStateWithLifecycle()
    val questions by viewModel.questions.collectAsStateWithLifecycle()
    val exams by viewModel.exams.collectAsStateWithLifecycle()
    val attempts by viewModel.attempts.collectAsStateWithLifecycle()
    val auditLogs by viewModel.auditLogs.collectAsStateWithLifecycle()
    val syncOutbox by viewModel.syncOutbox.collectAsStateWithLifecycle()
    val studentCards by viewModel.studentExamCards.collectAsStateWithLifecycle()
    val arenaState by viewModel.examArenaState.collectAsStateWithLifecycle()
    val loginError by viewModel.loginError.collectAsStateWithLifecycle()
    val sessionConflict by viewModel.sessionConflictPending.collectAsStateWithLifecycle()
    val selectedAnalysisExamId by viewModel.selectedAnalysisExamId.collectAsStateWithLifecycle()
    val questionAnalysis by viewModel.questionAnalysis.collectAsStateWithLifecycle()

    var slipExamId by remember { mutableLongStateOf(0L) }
    var slipAttemptId by remember { mutableLongStateOf(0L) }

    LaunchedEffect(Unit) {
        viewModel.snackbarEvents.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    // Automatically route when user logs in/out or recovers an active exam session
    LaunchedEffect(isInitializing, currentUser, arenaState.session?.attemptId) {
        if (isInitializing) return@LaunchedEffect
        val user = currentUser
        val currentRoute = navController.currentDestination?.route
        if (user == null) {
            if (currentRoute != AppRoutes.LOGIN && currentRoute != AppRoutes.USER_GUIDE) {
                navController.navigate(AppRoutes.LOGIN) {
                    popUpTo(0) { inclusive = true }
                }
            }
        } else {
            val targetRoute = when {
                user.role == UserRole.STUDENT && arenaState.session != null -> AppRoutes.EXAM_ARENA
                user.role == UserRole.STUDENT -> AppRoutes.STUDENT_HOME
                user.role == UserRole.TEACHER -> AppRoutes.TEACHER_HOME
                else -> AppRoutes.ADMIN_HOME
            }
            val inStudentFlow = user.role == UserRole.STUDENT &&
                (currentRoute == AppRoutes.STUDENT_HOME || currentRoute == AppRoutes.EXAM_ARENA || currentRoute == AppRoutes.STUDENT_RESULT_SLIP)
            val shouldNavigate = when {
                currentRoute == AppRoutes.LOGIN -> true
                targetRoute == AppRoutes.EXAM_ARENA && currentRoute != AppRoutes.EXAM_ARENA -> true
                currentRoute == AppRoutes.EXAM_ARENA && arenaState.session == null -> true
                !inStudentFlow && currentRoute != targetRoute && currentRoute != AppRoutes.USER_GUIDE -> true
                else -> false
            }
            if (shouldNavigate) {
                navController.navigate(targetRoute) {
                    popUpTo(0) { inclusive = true }
                }
            }
        }
    }

    if (isInitializing) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            NavHost(
                navController = navController,
                startDestination = AppRoutes.LOGIN
            ) {
                composable(AppRoutes.LOGIN) {
                    LoginScreen(
                        school = school,
                        prefs = prefs,
                        syncSummary = syncSummary,
                        loginError = loginError,
                        sessionConflictPending = sessionConflict,
                        onLogin = { code, secret, takeOver -> viewModel.login(code, secret, takeOver) },
                        onClearError = { viewModel.clearLoginError() },
                        onThemeChange = viewModel::setThemeMode,
                        onHighContrastToggle = viewModel::setHighContrast,
                        onFontScaleChange = viewModel::setFontScale,
                        onSyncClick = viewModel::triggerManualSync,
                        onOpenGuide = { navController.navigate(AppRoutes.USER_GUIDE) }
                    )
                }

                composable(AppRoutes.STUDENT_HOME) {
                    val user = currentUser
                    if (user != null) {
                        StudentDashboardScreen(
                            student = user,
                            school = school,
                            examCards = studentCards,
                            prefs = prefs,
                            syncSummary = syncSummary,
                            onStartOrResumeExam = { examId ->
                                viewModel.startExam(examId) {
                                    navController.navigate(AppRoutes.EXAM_ARENA)
                                }
                            },
                            onViewResultSlip = { examId, attemptId ->
                                slipExamId = examId
                                slipAttemptId = attemptId
                                navController.navigate(AppRoutes.STUDENT_RESULT_SLIP)
                            },
                            onToggleOfflineMode = viewModel::toggleSimulatedOffline,
                            onSyncClick = viewModel::triggerManualSync,
                            onThemeChange = viewModel::setThemeMode,
                            onHighContrastToggle = viewModel::setHighContrast,
                            onFontScaleChange = viewModel::setFontScale,
                            onOpenGuide = { navController.navigate(AppRoutes.USER_GUIDE) },
                            onLogout = viewModel::logout
                        )
                    }
                }

                composable(AppRoutes.EXAM_ARENA) {
                    ExamArenaScreen(
                        arenaState = arenaState,
                        prefs = prefs,
                        syncSummary = syncSummary,
                        onSelectAnswer = viewModel::selectAnswer,
                        onToggleFlag = viewModel::toggleFlagQuestion,
                        onNavigateQuestion = viewModel::navigateToQuestion,
                        onExamFocusLost = viewModel::onExamFocusLost,
                        onDismissTabLeaveDialog = viewModel::dismissTabLeaveDialog,
                        onSubmitExam = {
                            viewModel.submitActiveExam(timedOut = false) {
                                navController.navigate(AppRoutes.STUDENT_HOME) {
                                    popUpTo(AppRoutes.STUDENT_HOME) { inclusive = true }
                                }
                            }
                        },
                        onThemeChange = viewModel::setThemeMode,
                        onHighContrastToggle = viewModel::setHighContrast,
                        onFontScaleChange = viewModel::setFontScale,
                        onSyncClick = viewModel::triggerManualSync,
                        onExitToDashboard = {
                            navController.navigate(AppRoutes.STUDENT_HOME) {
                                popUpTo(AppRoutes.STUDENT_HOME) { inclusive = true }
                            }
                        }
                    )
                }

                composable(AppRoutes.STUDENT_RESULT_SLIP) {
                    val exam = exams.find { it.id == slipExamId }
                    val subjectName = subjects.find { it.id == exam?.subjectId }?.name ?: "Subject"
                    val className = classes.find { it.id == exam?.classId }?.name ?: "Class"
                    val row = viewModel.getResultsForExam(slipExamId).find { it.attemptId == slipAttemptId }
                    StudentResultSlipScreen(
                        school = school,
                        examTitle = exam?.title ?: "Examination",
                        subjectName = subjectName,
                        className = className,
                        resultRow = row,
                        onPrintSlip = {
                            viewModel.printOrShareStudentSlip(context, slipExamId, slipAttemptId, printDirectly = true)
                        },
                        onShareSlip = {
                            viewModel.printOrShareStudentSlip(context, slipExamId, slipAttemptId, printDirectly = false)
                        },
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(AppRoutes.TEACHER_HOME) {
                    val user = currentUser
                    if (user != null) {
                        TeacherDashboardScreen(
                            teacher = user,
                            classes = classes,
                            subjects = subjects,
                            questions = questions,
                            exams = exams,
                            selectedAnalysisExamId = selectedAnalysisExamId,
                            questionAnalysis = questionAnalysis,
                            getResultsForExam = viewModel::getResultsForExam,
                            prefs = prefs,
                            syncSummary = syncSummary,
                            onSaveQuestion = viewModel::saveQuestion,
                            onDeleteQuestion = viewModel::deleteQuestion,
                            onImportCsv = { uri, subId, clsId -> viewModel.importQuestionsFromCsv(context, uri, subId, clsId) },
                            onWriteCsvTemplate = { uri -> viewModel.writeCsvTemplateToUri(context, uri) },
                            onCreateExam = viewModel::createExam,
                            onToggleReleaseResults = viewModel::toggleResultsReleased,
                            onLoadAnalytics = viewModel::loadExamAnalytics,
                            onExportResultsCsv = { uri, title, rows -> viewModel.exportResultsCsvToUri(context, uri, title, rows) },
                            onPrintOrShareClassPdf = { exam, print -> viewModel.printOrShareClassPdf(context, exam, print) },
                            onSyncClick = viewModel::triggerManualSync,
                            onThemeChange = viewModel::setThemeMode,
                            onHighContrastToggle = viewModel::setHighContrast,
                            onFontScaleChange = viewModel::setFontScale,
                            onOpenGuide = { navController.navigate(AppRoutes.USER_GUIDE) },
                            onLogout = viewModel::logout
                        )
                    }
                }

                composable(AppRoutes.ADMIN_HOME) {
                    val user = currentUser
                    if (user != null) {
                        AdminDashboardScreen(
                            admin = user,
                            school = school,
                            classes = classes,
                            subjects = subjects,
                            users = users,
                            exams = exams,
                            attempts = attempts,
                            auditLogs = auditLogs,
                            syncOutbox = syncOutbox,
                            prefs = prefs,
                            syncSummary = syncSummary,
                            onUpdateSchool = viewModel::updateSchoolProfile,
                            onAddClass = viewModel::addClassRoom,
                            onAddSubject = viewModel::addSubject,
                            onCreateUser = viewModel::createUserAccount,
                            onResetSession = viewModel::resetStudentSession,
                            onToggleUserActive = viewModel::toggleUserActive,
                            onToggleOfflineMode = viewModel::toggleSimulatedOffline,
                            onSyncNow = viewModel::triggerManualSync,
                            onThemeChange = viewModel::setThemeMode,
                            onHighContrastToggle = viewModel::setHighContrast,
                            onFontScaleChange = viewModel::setFontScale,
                            onOpenGuide = { navController.navigate(AppRoutes.USER_GUIDE) },
                            onLogout = viewModel::logout
                        )
                    }
                }

                composable(AppRoutes.USER_GUIDE) {
                    UserGuideScreen(onBack = { navController.popBackStack() })
                }
            }
        }
    }
}
