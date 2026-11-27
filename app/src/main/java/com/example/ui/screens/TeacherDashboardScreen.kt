package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.LibraryBooks
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.ClassRoomEntity
import com.example.data.local.ExamEntity
import com.example.data.local.ExamSelectionMode
import com.example.data.local.FontScaleMode
import com.example.data.local.JsonCodec
import com.example.data.local.QuestionEntity
import com.example.data.local.QuestionType
import com.example.data.local.SubjectEntity
import com.example.data.local.ThemeMode
import com.example.data.local.UserEntity
import com.example.data.local.UserPreferencesState
import com.example.data.repository.ExamResultRow
import com.example.data.repository.QuestionAnalysisRow
import com.example.data.repository.SyncStateSummary
import com.example.ui.components.ConnectivitySyncPill
import com.example.ui.components.DisplaySettingsMenuButton
import com.example.ui.components.GradePill
import com.example.ui.components.MetricBadge
import com.example.ui.components.QuestionMediaImage
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.StatusDanger
import com.example.ui.theme.StatusInfo
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TeacherDashboardScreen(
    teacher: UserEntity,
    classes: List<ClassRoomEntity>,
    subjects: List<SubjectEntity>,
    questions: List<QuestionEntity>,
    exams: List<ExamEntity>,
    selectedAnalysisExamId: Long?,
    questionAnalysis: List<QuestionAnalysisRow>,
    getResultsForExam: (Long) -> List<ExamResultRow>,
    prefs: UserPreferencesState,
    syncSummary: SyncStateSummary,
    onSaveQuestion: (QuestionEntity) -> Unit,
    onDeleteQuestion: (QuestionEntity) -> Unit,
    onImportCsv: (Uri, Long, Long) -> Unit,
    onWriteCsvTemplate: (Uri) -> Unit,
    onCreateExam: (ExamEntity) -> Unit,
    onToggleReleaseResults: (ExamEntity) -> Unit,
    onLoadAnalytics: (Long) -> Unit,
    onExportResultsCsv: (Uri, String, List<ExamResultRow>) -> Unit,
    onPrintOrShareClassPdf: (ExamEntity, Boolean) -> Unit,
    onSyncClick: () -> Unit,
    onThemeChange: (ThemeMode) -> Unit,
    onHighContrastToggle: (Boolean) -> Unit,
    onFontScaleChange: (FontScaleMode) -> Unit,
    onOpenGuide: () -> Unit,
    onLogout: () -> Unit
) {
    val context = LocalContext.current
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var showQuestionDialog by remember { mutableStateOf(false) }
    var editingQuestion by remember { mutableStateOf<QuestionEntity?>(null) }
    var showExamBuilderDialog by remember { mutableStateOf(false) }

    // Default target subject & class for CSV import
    var csvSubjectId by remember(subjects) { mutableStateOf(subjects.firstOrNull()?.id ?: 1L) }
    var csvClassId by remember(classes) { mutableStateOf(classes.firstOrNull()?.id ?: 1L) }

    val csvImportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onImportCsv(uri, csvSubjectId, csvClassId)
        }
    }

    val csvTemplateLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            onWriteCsvTemplate(uri)
        }
    }

    var pendingCsvExportExam by remember { mutableStateOf<ExamEntity?>(null) }
    val resultsCsvExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        val exam = pendingCsvExportExam
        if (uri != null && exam != null) {
            onExportResultsCsv(uri, exam.title, getResultsForExam(exam.id))
        }
        pendingCsvExportExam = null
    }

    LaunchedEffect(exams, selectedAnalysisExamId) {
        if (selectedAnalysisExamId == null && exams.isNotEmpty()) {
            onLoadAnalytics(exams.first().id)
        }
    }

    val navItems = listOf(
        Triple("Exams", Icons.Default.Assignment, 0),
        Triple("Question Bank", Icons.Default.LibraryBooks, 1),
        Triple("Results", Icons.Default.Assessment, 2)
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(teacher.fullName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            text = "${teacher.userCode} • Teacher Portal",
                            style = MaterialTheme.typography.labelMedium,
                            fontFamily = JetBrainsMono,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    ConnectivitySyncPill(syncSummary = syncSummary, onSyncClick = onSyncClick)
                    DisplaySettingsMenuButton(
                        themeMode = prefs.themeMode,
                        highContrast = prefs.highContrast,
                        fontScaleMode = prefs.fontScaleMode,
                        onThemeChange = onThemeChange,
                        onHighContrastToggle = onHighContrastToggle,
                        onFontScaleChange = onFontScaleChange
                    )
                    IconButton(onClick = onOpenGuide) {
                        Icon(Icons.AutoMirrored.Filled.HelpOutline, contentDescription = "Guide")
                    }
                    IconButton(onClick = onLogout, modifier = Modifier.testTag("logout_button")) {
                        Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = "Sign Out")
                    }
                }
            )
        },
        floatingActionButton = {
            when (selectedTab) {
                0 -> FloatingActionButton(
                    onClick = { showExamBuilderDialog = true },
                    modifier = Modifier.testTag("create_exam_fab")
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Create Exam")
                }
                1 -> FloatingActionButton(
                    onClick = {
                        editingQuestion = null
                        showQuestionDialog = true
                    },
                    modifier = Modifier.testTag("add_question_fab")
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Add Question")
                }
            }
        },
        bottomBar = {
            BoxWithConstraints {
                if (maxWidth < 720.dp) {
                    NavigationBar {
                        navItems.forEach { (label, icon, idx) ->
                            NavigationBarItem(
                                selected = selectedTab == idx,
                                onClick = { selectedTab = idx },
                                icon = { Icon(icon, contentDescription = label) },
                                label = { Text(label) }
                            )
                        }
                    }
                }
            }
        }
    ) { padding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            val isWide = maxWidth >= 720.dp
            Row(modifier = Modifier.fillMaxSize()) {
                if (isWide) {
                    NavigationRail {
                        navItems.forEach { (label, icon, idx) ->
                            NavigationRailItem(
                                selected = selectedTab == idx,
                                onClick = { selectedTab = idx },
                                icon = { Icon(icon, contentDescription = label) },
                                label = { Text(label) }
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    when (selectedTab) {
                        0 -> TeacherExamsTab(
                            exams = exams,
                            subjects = subjects,
                            classes = classes,
                            onCreateExamClick = { showExamBuilderDialog = true },
                            onToggleRelease = onToggleReleaseResults,
                            onInspectResults = { examId ->
                                onLoadAnalytics(examId)
                                selectedTab = 2
                            }
                        )
                        1 -> TeacherQuestionBankTab(
                            questions = questions,
                            subjects = subjects,
                            classes = classes,
                            csvSubjectId = csvSubjectId,
                            csvClassId = csvClassId,
                            onCsvTargetChange = { sId, cId ->
                                csvSubjectId = sId
                                csvClassId = cId
                            },
                            onDownloadTemplate = {
                                csvTemplateLauncher.launch("ScholaCBT_Question_Template.csv")
                            },
                            onImportCsvClick = {
                                csvImportLauncher.launch(arrayOf("text/csv", "text/comma-separated-values", "*/*"))
                            },
                            onEditQuestion = { q ->
                                editingQuestion = q
                                showQuestionDialog = true
                            },
                            onDeleteQuestion = onDeleteQuestion
                        )
                        2 -> TeacherResultsTab(
                            exams = exams,
                            subjects = subjects,
                            classes = classes,
                            selectedExamId = selectedAnalysisExamId ?: exams.firstOrNull()?.id,
                            questionAnalysis = questionAnalysis,
                            getResultsForExam = getResultsForExam,
                            onSelectExam = onLoadAnalytics,
                            onToggleRelease = onToggleReleaseResults,
                            onExportCsv = { exam ->
                                pendingCsvExportExam = exam
                                resultsCsvExportLauncher.launch("${exam.title.replace(" ", "_")}_Results.csv")
                            },
                            onPrintClassPdf = { exam -> onPrintOrShareClassPdf(exam, true) },
                            onShareClassPdf = { exam -> onPrintOrShareClassPdf(exam, false) }
                        )
                    }
                }
            }
        }
    }

    if (showQuestionDialog) {
        QuestionEditorDialog(
            initial = editingQuestion,
            teacherId = teacher.id,
            subjects = subjects,
            classes = classes,
            onDismiss = { showQuestionDialog = false },
            onSave = { q ->
                onSaveQuestion(q)
                showQuestionDialog = false
            }
        )
    }

    if (showExamBuilderDialog) {
        ExamBuilderDialog(
            teacherId = teacher.id,
            subjects = subjects,
            classes = classes,
            questions = questions,
            onDismiss = { showExamBuilderDialog = false },
            onCreate = { exam ->
                onCreateExam(exam)
                showExamBuilderDialog = false
            }
        )
    }
}

@Composable
private fun TeacherExamsTab(
    exams: List<ExamEntity>,
    subjects: List<SubjectEntity>,
    classes: List<ClassRoomEntity>,
    onCreateExamClick: () -> Unit,
    onToggleRelease: (ExamEntity) -> Unit,
    onInspectResults: (Long) -> Unit
) {
    val subjectMap = subjects.associateBy { it.id }
    val classMap = classes.associateBy { it.id }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Row(
                modifier = Modifier.widthIn(max = 860.dp).fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Configured CBT Exams", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                OutlinedButton(onClick = onCreateExamClick) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("New Exam")
                }
            }
        }

        items(exams, key = { it.id }) { exam ->
            val subjectName = subjectMap[exam.subjectId]?.name ?: "Subject"
            val className = classMap[exam.classId]?.name ?: "Class"
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.widthIn(max = 860.dp).fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.primaryContainer) {
                            Text(
                                text = "${exam.examType} • $subjectName • $className",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        Text(
                            text = if (exam.resultsReleased) "Released" else "Results Hidden",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (exam.resultsReleased) StatusSuccess else StatusWarning,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Text(exam.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        text = "${exam.questionCount} Qs • ${exam.durationMinutes} mins • Pass ${exam.passMarkPercent}% • ${exam.selectionMode.label}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Release Results", style = MaterialTheme.typography.labelLarge)
                            Spacer(modifier = Modifier.width(8.dp))
                            Switch(
                                checked = exam.resultsReleased,
                                onCheckedChange = { onToggleRelease(exam) },
                                modifier = Modifier.testTag("release_switch_${exam.id}")
                            )
                        }
                        OutlinedButton(onClick = { onInspectResults(exam.id) }) {
                            Icon(Icons.Default.Analytics, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Results & Analysis")
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TeacherQuestionBankTab(
    questions: List<QuestionEntity>,
    subjects: List<SubjectEntity>,
    classes: List<ClassRoomEntity>,
    csvSubjectId: Long,
    csvClassId: Long,
    onCsvTargetChange: (Long, Long) -> Unit,
    onDownloadTemplate: () -> Unit,
    onImportCsvClick: () -> Unit,
    onEditQuestion: (QuestionEntity) -> Unit,
    onDeleteQuestion: (QuestionEntity) -> Unit
) {
    var filterSubjectId by remember { mutableStateOf<Long?>(null) }
    var filterClassId by remember { mutableStateOf<Long?>(null) }
    var searchTopic by remember { mutableStateOf("") }

    val subjectMap = subjects.associateBy { it.id }
    val classMap = classes.associateBy { it.id }

    val filtered = questions.filter { q ->
        (filterSubjectId == null || q.subjectId == filterSubjectId) &&
            (filterClassId == null || q.classId == filterClassId) &&
            (searchTopic.isBlank() || q.topic.contains(searchTopic, ignoreCase = true) || q.promptText.contains(searchTopic, ignoreCase = true))
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.widthIn(max = 860.dp).fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Bulk CSV Question Upload", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        text = "Download the CSV template, populate questions in Excel, then bulk import directly into the selected Subject & Class.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        subjects.forEach { s ->
                            FilterChip(
                                selected = csvSubjectId == s.id,
                                onClick = { onCsvTargetChange(s.id, csvClassId) },
                                label = { Text("CSV: ${s.code}") }
                            )
                        }
                        classes.forEach { c ->
                            FilterChip(
                                selected = csvClassId == c.id,
                                onClick = { onCsvTargetChange(csvSubjectId, c.id) },
                                label = { Text(c.name) }
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(
                            onClick = onDownloadTemplate,
                            modifier = Modifier.weight(1f).testTag("download_csv_template_button")
                        ) {
                            Icon(Icons.Default.Download, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("CSV Template")
                        }
                        Button(
                            onClick = onImportCsvClick,
                            modifier = Modifier.weight(1f).testTag("import_csv_button")
                        ) {
                            Icon(Icons.Default.UploadFile, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Import CSV")
                        }
                    }
                }
            }
        }

        item {
            Column(
                modifier = Modifier.widthIn(max = 860.dp).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = searchTopic,
                    onValueChange = { searchTopic = it },
                    label = { Text("Search by topic or keyword") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = filterSubjectId == null,
                        onClick = { filterSubjectId = null },
                        label = { Text("All Subjects (${questions.size})") }
                    )
                    subjects.forEach { sub ->
                        FilterChip(
                            selected = filterSubjectId == sub.id,
                            onClick = { filterSubjectId = if (filterSubjectId == sub.id) null else sub.id },
                            label = { Text(sub.code) }
                        )
                    }
                    classes.forEach { cls ->
                        FilterChip(
                            selected = filterClassId == cls.id,
                            onClick = { filterClassId = if (filterClassId == cls.id) null else cls.id },
                            label = { Text(cls.name) }
                        )
                    }
                }
            }
        }

        items(filtered, key = { it.id }) { q ->
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.widthIn(max = 860.dp).fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${subjectMap[q.subjectId]?.code ?: "SUB"} • ${classMap[q.classId]?.name ?: "CLS"} • ${q.topic} • ${q.type.label}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row {
                            IconButton(onClick = { onEditQuestion(q) }) {
                                Icon(Icons.Default.Edit, contentDescription = "Edit Question")
                            }
                            IconButton(onClick = { onDeleteQuestion(q) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete Question", tint = StatusDanger)
                            }
                        }
                    }
                    Text(q.promptText, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                    QuestionMediaImage(imageUri = q.imageUri)
                    Text(
                        text = "Answer: ${q.correctAnswer}  •  ${q.marks} mk(s)",
                        style = MaterialTheme.typography.labelMedium,
                        color = StatusSuccess,
                        fontFamily = JetBrainsMono
                    )
                }
            }
        }
    }
}

@Composable
private fun TeacherResultsTab(
    exams: List<ExamEntity>,
    subjects: List<SubjectEntity>,
    classes: List<ClassRoomEntity>,
    selectedExamId: Long?,
    questionAnalysis: List<QuestionAnalysisRow>,
    getResultsForExam: (Long) -> List<ExamResultRow>,
    onSelectExam: (Long) -> Unit,
    onToggleRelease: (ExamEntity) -> Unit,
    onExportCsv: (ExamEntity) -> Unit,
    onPrintClassPdf: (ExamEntity) -> Unit,
    onShareClassPdf: (ExamEntity) -> Unit
) {
    val selectedExam = exams.find { it.id == selectedExamId } ?: exams.firstOrNull()
    val results = selectedExam?.let { getResultsForExam(it.id) } ?: emptyList()
    val subjectMap = subjects.associateBy { it.id }
    val classMap = classes.associateBy { it.id }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Column(modifier = Modifier.widthIn(max = 860.dp).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Results & Question Analysis", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    exams.forEach { exam ->
                        FilterChip(
                            selected = selectedExam?.id == exam.id,
                            onClick = { onSelectExam(exam.id) },
                            label = { Text(exam.title) }
                        )
                    }
                }
            }
        }

        if (selectedExam != null) {
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.widthIn(max = 860.dp).fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        val avgPct = if (results.isNotEmpty()) results.map { it.percentage }.average() else 0.0
                        val passCount = results.count { it.passed }

                        Text(
                            text = "${selectedExam.title} (${subjectMap[selectedExam.subjectId]?.name ?: ""} • ${classMap[selectedExam.classId]?.name ?: ""})",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            MetricBadge("Submissions", results.size.toString(), MaterialTheme.colorScheme.primary, Modifier.weight(1f))
                            MetricBadge("Class Avg", "${"%.1f".format(avgPct)}%", StatusInfo, Modifier.weight(1f))
                            MetricBadge("Passed", "$passCount/${results.size}", StatusSuccess, Modifier.weight(1f))
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Release Scores to Students", fontWeight = FontWeight.SemiBold)
                            Switch(
                                checked = selectedExam.resultsReleased,
                                onCheckedChange = { onToggleRelease(selectedExam) }
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(onClick = { onExportCsv(selectedExam) }, modifier = Modifier.weight(1f)) {
                                Icon(Icons.Default.Download, contentDescription = null)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Excel CSV")
                            }
                            OutlinedButton(onClick = { onPrintClassPdf(selectedExam) }, modifier = Modifier.weight(1f)) {
                                Icon(Icons.Default.Print, contentDescription = null)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Print PDF")
                            }
                            Button(onClick = { onShareClassPdf(selectedExam) }, modifier = Modifier.weight(1f)) {
                                Icon(Icons.Default.Share, contentDescription = null)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Share PDF")
                            }
                        }
                    }
                }
            }

            item {
                Column(modifier = Modifier.widthIn(max = 860.dp).fillMaxWidth()) {
                    Text("Most-Missed Questions Analysis", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
            }

            if (questionAnalysis.isEmpty()) {
                item {
                    Card(modifier = Modifier.widthIn(max = 860.dp).fillMaxWidth()) {
                        Text("No completed submissions yet for question analytics.", modifier = Modifier.padding(16.dp))
                    }
                }
            } else {
                items(questionAnalysis, key = { "qa_${it.questionId}" }) { row ->
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier.widthIn(max = 860.dp).fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(row.topic, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                Text(
                                    text = "${row.missedCount}/${row.totalAttempts} missed (${"%.0f".format(row.missRatePercent)}%)",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontFamily = JetBrainsMono,
                                    color = if (row.missRatePercent >= 50.0) StatusDanger else StatusWarning
                                )
                            }
                            Text(row.promptText, style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            LinearProgressIndicator(
                                progress = { (row.missRatePercent / 100.0).toFloat().coerceIn(0f, 1f) },
                                color = if (row.missRatePercent >= 50.0) StatusDanger else StatusWarning,
                                modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(50))
                            )
                        }
                    }
                }
            }

            item {
                Column(modifier = Modifier.widthIn(max = 860.dp).fillMaxWidth()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("Per-Student Marksheet (${results.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
            }

            items(results, key = { "res_${it.attemptId}" }) { row ->
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.widthIn(max = 860.dp).fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${row.studentName} (${row.studentCode})", fontWeight = FontWeight.SemiBold)
                            Text(
                                text = "Score: ${row.totalScore}/${row.maxScore} (${"%.1f".format(row.percentage)}%) • Warnings: ${row.tabLeaveWarnings}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        GradePill(grade = row.grade, passed = row.passed)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun QuestionEditorDialog(
    initial: QuestionEntity?,
    teacherId: Long,
    subjects: List<SubjectEntity>,
    classes: List<ClassRoomEntity>,
    onDismiss: () -> Unit,
    onSave: (QuestionEntity) -> Unit
) {
    val context = LocalContext.current
    var subjectId by remember { mutableStateOf(initial?.subjectId ?: subjects.firstOrNull()?.id ?: 1L) }
    var classId by remember { mutableStateOf(initial?.classId ?: classes.firstOrNull()?.id ?: 1L) }
    var topic by remember { mutableStateOf(initial?.topic ?: "") }
    var qType by remember { mutableStateOf(initial?.type ?: QuestionType.MCQ) }
    var promptText by remember { mutableStateOf(initial?.promptText ?: "") }
    var imageUri by remember { mutableStateOf(initial?.imageUri) }

    val initOpts = initial?.let { JsonCodec.decodeStringList(it.optionsJson) } ?: emptyList()
    var optA by remember { mutableStateOf(initOpts.getOrElse(0) { "" }) }
    var optB by remember { mutableStateOf(initOpts.getOrElse(1) { "" }) }
    var optC by remember { mutableStateOf(initOpts.getOrElse(2) { "" }) }
    var optD by remember { mutableStateOf(initOpts.getOrElse(3) { "" }) }
    var optE by remember { mutableStateOf(initOpts.getOrElse(4) { "" }) }
    var correctAnswer by remember { mutableStateOf(initial?.correctAnswer ?: "") }
    var marksText by remember { mutableStateOf((initial?.marks ?: 2).toString()) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            imageUri = uri.toString()
        }
    }

    val mathSymbols = listOf("√", "π", "²", "³", "×", "÷", "±", "≤", "≥", "≠", "θ", "Δ", "∑", "∫", "°")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Add Question to Bank" else "Edit Question") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    subjects.forEach { s ->
                        FilterChip(
                            selected = subjectId == s.id,
                            onClick = { subjectId = s.id },
                            label = { Text(s.code) }
                        )
                    }
                    classes.forEach { c ->
                        FilterChip(
                            selected = classId == c.id,
                            onClick = { classId = c.id },
                            label = { Text(c.name) }
                        )
                    }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    QuestionType.entries.forEach { t ->
                        FilterChip(
                            selected = qType == t,
                            onClick = { qType = t },
                            label = { Text(t.label) }
                        )
                    }
                }
                OutlinedTextField(
                    value = topic,
                    onValueChange = { topic = it },
                    label = { Text("Topic (e.g. Trigonometry)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = promptText,
                    onValueChange = { promptText = it },
                    label = { Text("Question Prompt") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                // Math Symbol Quick-Insert Bar
                Text("Insert Math Symbol:", style = MaterialTheme.typography.labelMedium)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    mathSymbols.forEach { sym ->
                        AssistChip(
                            onClick = { promptText += sym },
                            label = { Text(sym, fontFamily = JetBrainsMono) }
                        )
                    }
                }

                // Zero-permission Photo Picker for question diagram
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedButton(
                        onClick = {
                            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        }
                    ) {
                        Icon(Icons.Default.Image, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (imageUri == null) "Attach Diagram" else "Change Diagram")
                    }
                    if (imageUri != null) {
                        TextButton(onClick = { imageUri = null }) {
                            Text("Remove")
                        }
                    }
                }

                when (qType) {
                    QuestionType.MCQ -> {
                        OutlinedTextField(value = optA, onValueChange = { optA = it }, label = { Text("Option A") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = optB, onValueChange = { optB = it }, label = { Text("Option B") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = optC, onValueChange = { optC = it }, label = { Text("Option C") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = optD, onValueChange = { optD = it }, label = { Text("Option D") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = optE, onValueChange = { optE = it }, label = { Text("Option E (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(
                            value = correctAnswer,
                            onValueChange = { correctAnswer = it },
                            label = { Text("Correct Answer (exact option text)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    QuestionType.TRUE_FALSE -> {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(selected = correctAnswer == "True", onClick = { correctAnswer = "True" }, label = { Text("True") })
                            FilterChip(selected = correctAnswer == "False", onClick = { correctAnswer = "False" }, label = { Text("False") })
                        }
                    }
                    QuestionType.FILL_BLANK -> {
                        OutlinedTextField(
                            value = correctAnswer,
                            onValueChange = { correctAnswer = it },
                            label = { Text("Exact Expected Answer") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                OutlinedTextField(
                    value = marksText,
                    onValueChange = { marksText = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Marks") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val opts = when (qType) {
                        QuestionType.MCQ -> listOf(optA, optB, optC, optD, optE).map { it.trim() }.filter { it.isNotBlank() }
                        QuestionType.TRUE_FALSE -> listOf("True", "False")
                        QuestionType.FILL_BLANK -> emptyList()
                    }
                    val finalCorrect = if (qType == QuestionType.TRUE_FALSE && correctAnswer.isBlank()) "True" else correctAnswer.trim()
                    if (promptText.isNotBlank() && finalCorrect.isNotBlank()) {
                        onSave(
                            QuestionEntity(
                                id = initial?.id ?: 0L,
                                subjectId = subjectId,
                                classId = classId,
                                topic = topic.ifBlank { "General" },
                                type = qType,
                                promptText = promptText.trim(),
                                imageUri = imageUri,
                                optionsJson = JsonCodec.encodeStringList(opts),
                                correctAnswer = finalCorrect,
                                marks = marksText.toIntOrNull()?.coerceAtLeast(1) ?: 1,
                                createdByUserId = teacherId
                            )
                        )
                    }
                }
            ) {
                Text("Save Question")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ExamBuilderDialog(
    teacherId: Long,
    subjects: List<SubjectEntity>,
    classes: List<ClassRoomEntity>,
    questions: List<QuestionEntity>,
    onDismiss: () -> Unit,
    onCreate: (ExamEntity) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var examType by remember { mutableStateOf("WAEC Mock") }
    var subjectId by remember { mutableStateOf(subjects.firstOrNull()?.id ?: 1L) }
    var classId by remember { mutableStateOf(classes.firstOrNull()?.id ?: 1L) }
    var durationText by remember { mutableStateOf("30") }
    var qCountText by remember { mutableStateOf("10") }
    var marksPerQText by remember { mutableStateOf("2") }
    var passMarkText by remember { mutableStateOf("50") }
    var selectionMode by remember { mutableStateOf(ExamSelectionMode.RANDOM_FROM_BANK) }
    var shuffleQ by remember { mutableStateOf(true) }
    var shuffleOpts by remember { mutableStateOf(true) }
    var manualSelectedIds by remember { mutableStateOf<Set<Long>>(emptySet()) }

    val matchingBank = questions.filter { it.subjectId == subjectId && it.classId == classId }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create CBT Examination") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Exam Title") },
                    placeholder = { Text("e.g. Second Term Mathematics Exam") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("WAEC Mock", "JAMB CBT", "NECO Prep", "Class Test").forEach { t ->
                        FilterChip(selected = examType == t, onClick = { examType = t }, label = { Text(t) })
                    }
                }
                Text("Subject & Class:", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    subjects.forEach { s ->
                        FilterChip(selected = subjectId == s.id, onClick = { subjectId = s.id }, label = { Text(s.code) })
                    }
                    classes.forEach { c ->
                        FilterChip(selected = classId == c.id, onClick = { classId = c.id }, label = { Text(c.name) })
                    }
                }
                Text("Bank questions available: ${matchingBank.size}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = durationText,
                        onValueChange = { durationText = it.filter { c -> c.isDigit() } },
                        label = { Text("Mins") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = qCountText,
                        onValueChange = { qCountText = it.filter { c -> c.isDigit() } },
                        label = { Text("# Qs") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = marksPerQText,
                        onValueChange = { marksPerQText = it.filter { c -> c.isDigit() } },
                        label = { Text("Marks/Q") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = passMarkText,
                        onValueChange = { passMarkText = it.filter { c -> c.isDigit() } },
                        label = { Text("Pass %") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ExamSelectionMode.entries.forEach { mode ->
                        FilterChip(
                            selected = selectionMode == mode,
                            onClick = { selectionMode = mode },
                            label = { Text(mode.label) }
                        )
                    }
                }
                if (selectionMode == ExamSelectionMode.MANUAL) {
                    matchingBank.forEach { q ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    manualSelectedIds = if (q.id in manualSelectedIds) {
                                        manualSelectedIds - q.id
                                    } else {
                                        manualSelectedIds + q.id
                                    }
                                }
                        ) {
                            Checkbox(
                                checked = q.id in manualSelectedIds,
                                onCheckedChange = { checked ->
                                    manualSelectedIds = if (checked) manualSelectedIds + q.id else manualSelectedIds - q.id
                                }
                            )
                            Text(q.promptText, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Randomize Questions")
                    Switch(checked = shuffleQ, onCheckedChange = { shuffleQ = it })
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Randomize Options")
                    Switch(checked = shuffleOpts, onCheckedChange = { shuffleOpts = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val now = System.currentTimeMillis()
                    val qCount = if (selectionMode == ExamSelectionMode.MANUAL && manualSelectedIds.isNotEmpty()) {
                        manualSelectedIds.size
                    } else {
                        (qCountText.toIntOrNull() ?: 5).coerceAtLeast(1)
                    }
                    if (title.isNotBlank()) {
                        onCreate(
                            ExamEntity(
                                title = title.trim(),
                                subjectId = subjectId,
                                classId = classId,
                                examType = examType,
                                windowStartMillis = now - 3_600_000L,
                                windowEndMillis = now + 7 * 86_400_000L,
                                durationMinutes = (durationText.toIntOrNull() ?: 20).coerceAtLeast(1),
                                questionCount = qCount,
                                marksPerQuestion = (marksPerQText.toIntOrNull() ?: 2).coerceAtLeast(1),
                                passMarkPercent = (passMarkText.toIntOrNull() ?: 50).coerceIn(1, 100),
                                selectionMode = selectionMode,
                                manualQuestionIdsCsv = manualSelectedIds.joinToString(","),
                                shuffleQuestions = shuffleQ,
                                shuffleOptions = shuffleOpts,
                                resultsReleased = false,
                                isPublished = true,
                                createdByUserId = teacherId
                            )
                        )
                    }
                }
            ) {
                Text("Publish Exam")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
