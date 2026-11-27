package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.OutlinedFlag
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.local.FontScaleMode
import com.example.data.local.QuestionType
import com.example.data.local.ThemeMode
import com.example.data.local.UserPreferencesState
import com.example.data.repository.StudentExamQuestion
import com.example.data.repository.SyncStateSummary
import com.example.ui.ExamArenaUiState
import com.example.ui.components.ConnectivitySyncPill
import com.example.ui.components.DisplaySettingsMenuButton
import com.example.ui.components.QuestionMediaImage
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.StatusDanger
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExamArenaScreen(
    arenaState: ExamArenaUiState,
    prefs: UserPreferencesState,
    syncSummary: SyncStateSummary,
    onSelectAnswer: (Long, String) -> Unit,
    onToggleFlag: (Long) -> Unit,
    onNavigateQuestion: (Int) -> Unit,
    onExamFocusLost: () -> Unit,
    onDismissTabLeaveDialog: () -> Unit,
    onSubmitExam: () -> Unit,
    onThemeChange: (ThemeMode) -> Unit,
    onHighContrastToggle: (Boolean) -> Unit,
    onFontScaleChange: (FontScaleMode) -> Unit,
    onSyncClick: () -> Unit,
    onExitToDashboard: () -> Unit
) {
    val session = arenaState.session
    if (session == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("Preparing exam session...")
        }
        return
    }

    // Proctoring: detect tab/app switch via ON_STOP
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, session.attemptId) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                onExamFocusLost()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    var showNavigatorSheet by rememberSaveable { mutableStateOf(false) }
    var showSubmitDialog by rememberSaveable { mutableStateOf(false) }
    var showLeaveGuardDialog by rememberSaveable { mutableStateOf(false) }

    // Prevent accidental back navigation during active exam
    BackHandler {
        showLeaveGuardDialog = true
    }

    val questions = session.questions
    val currentQ = questions.getOrNull(arenaState.currentIndex)
    val answeredCount = questions.count { !it.selectedAnswer.isNullOrBlank() }
    val flaggedCount = questions.count { it.isFlagged }
    val unansweredCount = questions.size - answeredCount

    val minutes = arenaState.remainingSeconds / 60
    val seconds = arenaState.remainingSeconds % 60
    val timerText = "%02d:%02d".format(minutes, seconds)
    val timerColor = when {
        arenaState.remainingSeconds <= 60 -> StatusDanger
        arenaState.remainingSeconds <= 300 -> StatusWarning
        else -> MaterialTheme.colorScheme.primary
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = session.examTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                        Text(
                            text = "${session.subjectName} • Auto-saved locally",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = timerColor.copy(alpha = 0.14f),
                        modifier = Modifier.testTag("exam_countdown_timer")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Icon(Icons.Default.Timer, contentDescription = "Countdown", tint = timerColor, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = timerText,
                                fontFamily = JetBrainsMono,
                                fontWeight = FontWeight.Bold,
                                color = timerColor
                            )
                        }
                    }
                    DisplaySettingsMenuButton(
                        themeMode = prefs.themeMode,
                        highContrast = prefs.highContrast,
                        fontScaleMode = prefs.fontScaleMode,
                        onThemeChange = onThemeChange,
                        onHighContrastToggle = onHighContrastToggle,
                        onFontScaleChange = onFontScaleChange
                    )
                }
            )
        },
        bottomBar = {
            Surface(
                tonalElevation = 3.dp,
                shadowElevation = 6.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = { onNavigateQuestion(arenaState.currentIndex - 1) },
                        enabled = arenaState.currentIndex > 0,
                        modifier = Modifier.height(48.dp).testTag("prev_question_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Previous")
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Prev")
                    }

                    if (currentQ != null) {
                        OutlinedButton(
                            onClick = { onToggleFlag(currentQ.questionId) },
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = if (currentQ.isFlagged) StatusWarning else MaterialTheme.colorScheme.onSurface
                            ),
                            modifier = Modifier.height(48.dp).testTag("flag_question_button")
                        ) {
                            Icon(
                                imageVector = if (currentQ.isFlagged) Icons.Default.Flag else Icons.Default.OutlinedFlag,
                                contentDescription = "Flag for review"
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(if (currentQ.isFlagged) "Flagged" else "Flag")
                        }
                    }

                    Spacer(modifier = Modifier.weight(1f))

                    if (arenaState.currentIndex < questions.lastIndex) {
                        Button(
                            onClick = { onNavigateQuestion(arenaState.currentIndex + 1) },
                            modifier = Modifier.height(48.dp).testTag("next_question_button")
                        ) {
                            Text("Next")
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Next")
                        }
                    } else {
                        Button(
                            onClick = { showSubmitDialog = true },
                            colors = ButtonDefaults.buttonColors(containerColor = StatusSuccess),
                            modifier = Modifier.height(48.dp).testTag("open_submit_dialog_button")
                        ) {
                            Icon(Icons.Default.Send, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Submit")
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
            val isWideScreen = maxWidth >= 720.dp

            Row(modifier = Modifier.fillMaxSize()) {
                // Main Question Pane
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Progress & Quick Navigator Trigger
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Question ${arenaState.currentIndex + 1} of ${questions.size}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ConnectivitySyncPill(syncSummary = syncSummary, onSyncClick = onSyncClick)
                            if (!isWideScreen) {
                                OutlinedButton(
                                    onClick = { showNavigatorSheet = true },
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                    modifier = Modifier.testTag("open_navigator_button")
                                ) {
                                    Icon(Icons.Default.GridView, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("$answeredCount/${questions.size}")
                                }
                            }
                        }
                    }

                    LinearProgressIndicator(
                        progress = { if (questions.isNotEmpty()) answeredCount.toFloat() / questions.size else 0f },
                        modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(50))
                    )

                    if (currentQ != null) {
                        ExamQuestionCard(
                            question = currentQ,
                            onSelectAnswer = { ans -> onSelectAnswer(currentQ.questionId, ans) }
                        )
                    }

                    if (!isWideScreen) {
                        OutlinedButton(
                            onClick = { showSubmitDialog = true },
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("submit_exam_secondary_button")
                        ) {
                            Icon(Icons.Default.Send, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Review & Submit Exam ($answeredCount/${questions.size} answered)")
                        }
                    }
                }

                // Persistent Navigator Side Pane on Tablets / Wide Desktop Windows
                if (isWideScreen) {
                    Surface(
                        tonalElevation = 2.dp,
                        modifier = Modifier
                            .width(300.dp)
                            .fillMaxHeight()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Text(
                                text = "Question Navigator",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            QuestionNavigatorGrid(
                                questions = questions,
                                currentIndex = arenaState.currentIndex,
                                onSelectIndex = onNavigateQuestion
                            )
                            Spacer(modifier = Modifier.weight(1f))
                            Button(
                                onClick = { showSubmitDialog = true },
                                colors = ButtonDefaults.buttonColors(containerColor = StatusSuccess),
                                modifier = Modifier.fillMaxWidth().height(50.dp)
                            ) {
                                Icon(Icons.Default.Send, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Finish & Submit")
                            }
                        }
                    }
                }
            }
        }
    }

    // Mobile Question Navigator Bottom Sheet
    if (showNavigatorSheet) {
        ModalBottomSheet(onDismissRequest = { showNavigatorSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text("Question Navigator", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                QuestionNavigatorGrid(
                    questions = questions,
                    currentIndex = arenaState.currentIndex,
                    onSelectIndex = { idx ->
                        onNavigateQuestion(idx)
                        showNavigatorSheet = false
                    }
                )
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    // Tab/App Switch Warning Dialog
    if (arenaState.showTabLeaveDialog) {
        AlertDialog(
            onDismissRequest = onDismissTabLeaveDialog,
            icon = { Icon(Icons.Default.Warning, contentDescription = null, tint = StatusDanger) },
            title = { Text("Exam Focus Warning") },
            text = {
                Text(
                    "Leaving the exam screen is monitored and logged. " +
                        "Total warnings recorded: ${session.tabLeaveWarnings}. " +
                        "Please remain in ScholaCBT until you submit."
                )
            },
            confirmButton = {
                Button(onClick = onDismissTabLeaveDialog) {
                    Text("Return to Exam")
                }
            }
        )
    }

    // Submit Confirmation Dialog
    if (showSubmitDialog) {
        AlertDialog(
            onDismissRequest = { showSubmitDialog = false },
            title = { Text("Submit Exam Now?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Review your attempt summary before final submission:")
                    Text("• Answered: $answeredCount of ${questions.size}", color = StatusSuccess, fontWeight = FontWeight.SemiBold)
                    Text("• Unanswered: $unansweredCount", color = if (unansweredCount > 0) StatusDanger else MaterialTheme.colorScheme.onSurface)
                    Text("• Flagged for Review: $flaggedCount", color = if (flaggedCount > 0) StatusWarning else MaterialTheme.colorScheme.onSurface)
                    if (!syncSummary.isEffectiveOnline) {
                        Text(
                            text = "You are currently offline. Your submission will be graded locally and queued to sync automatically.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = StatusWarning
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showSubmitDialog = false
                        onSubmitExam()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = StatusSuccess),
                    modifier = Modifier.testTag("confirm_submit_exam_button")
                ) {
                    Text("Yes, Submit Exam")
                }
            },
            dismissButton = {
                TextButton(onClick = { showSubmitDialog = false }) {
                    Text("Keep Reviewing")
                }
            }
        )
    }

    // Back-press Pause/Exit Guard
    if (showLeaveGuardDialog) {
        AlertDialog(
            onDismissRequest = { showLeaveGuardDialog = false },
            title = { Text("Leave Exam Screen?") },
            text = {
                Text(
                    "Your answers are auto-saved, and the countdown timer will keep running. " +
                        "You can resume from the Student Dashboard before time expires."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showLeaveGuardDialog = false
                    onExitToDashboard()
                }) {
                    Text("Pause & Go Back")
                }
            },
            dismissButton = {
                Button(onClick = { showLeaveGuardDialog = false }) {
                    Text("Stay in Exam")
                }
            }
        )
    }
}

@Composable
private fun ExamQuestionCard(
    question: StudentExamQuestion,
    onSelectAnswer: (String) -> Unit
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer
                ) {
                    Text(
                        text = "${question.topic} • ${question.type.label}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                Text(
                    text = "${question.marks} mark${if (question.marks > 1) "s" else ""}",
                    style = MaterialTheme.typography.labelMedium,
                    fontFamily = JetBrainsMono,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Text(
                text = question.promptText,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Medium
            )

            QuestionMediaImage(imageUri = question.imageUri)

            when (question.type) {
                QuestionType.MCQ, QuestionType.TRUE_FALSE -> {
                    val optionLabels = listOf("A", "B", "C", "D", "E")
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        question.displayOptions.forEachIndexed { idx, optText ->
                            val isSelected = question.selectedAnswer == optText
                            val labelChar = if (question.type == QuestionType.MCQ) {
                                optionLabels.getOrElse(idx) { "${idx + 1}" }
                            } else {
                                if (idx == 0) "T" else "F"
                            }
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                border = BorderStroke(
                                    width = if (isSelected) 2.dp else 1.dp,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { onSelectAnswer(optText) }
                                    .testTag("option_${question.questionId}_$idx")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp)
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            if (isSelected) {
                                                Icon(
                                                    Icons.Default.Check,
                                                    contentDescription = "Selected",
                                                    tint = MaterialTheme.colorScheme.onPrimary,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            } else {
                                                Text(
                                                    text = labelChar,
                                                    fontWeight = FontWeight.Bold,
                                                    style = MaterialTheme.typography.labelLarge
                                                )
                                            }
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text(
                                        text = optText,
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                                    )
                                }
                            }
                        }
                    }
                }
                QuestionType.FILL_BLANK -> {
                    var draft by remember(question.questionId, question.selectedAnswer) {
                        mutableStateOf(question.selectedAnswer ?: "")
                    }
                    OutlinedTextField(
                        value = draft,
                        onValueChange = {
                            draft = it
                            onSelectAnswer(it)
                        },
                        label = { Text("Type your exact answer") },
                        placeholder = { Text("Enter answer here...") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("fill_blank_input_${question.questionId}")
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun QuestionNavigatorGrid(
    questions: List<StudentExamQuestion>,
    currentIndex: Int,
    onSelectIndex: (Int) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            LegendChip("Answered", StatusSuccess)
            LegendChip("Flagged", StatusWarning)
            LegendChip("Unanswered", MaterialTheme.colorScheme.outline)
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            questions.forEachIndexed { idx, q ->
                val isCurrent = idx == currentIndex
                val isAnswered = !q.selectedAnswer.isNullOrBlank()
                val bgColor = when {
                    q.isFlagged -> StatusWarning.copy(alpha = 0.22f)
                    isAnswered -> StatusSuccess.copy(alpha = 0.22f)
                    else -> MaterialTheme.colorScheme.surfaceVariant
                }
                val textColor = when {
                    q.isFlagged -> StatusWarning
                    isAnswered -> StatusSuccess
                    else -> MaterialTheme.colorScheme.onSurface
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = bgColor,
                    border = if (isCurrent) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onSelectIndex(idx) }
                        .testTag("nav_q_${idx + 1}")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "${idx + 1}",
                            fontFamily = JetBrainsMono,
                            fontWeight = FontWeight.Bold,
                            color = textColor
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LegendChip(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Surface(shape = CircleShape, color = color, modifier = Modifier.size(10.dp)) {}
        Text(label, style = MaterialTheme.typography.labelMedium)
    }
}
