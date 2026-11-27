package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.LockClock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.AttemptStatus
import com.example.data.local.FontScaleMode
import com.example.data.local.SchoolEntity
import com.example.data.local.SyncStatus
import com.example.data.local.ThemeMode
import com.example.data.local.UserEntity
import com.example.data.local.UserPreferencesState
import com.example.data.repository.ExamResultRow
import com.example.data.repository.StudentExamCard
import com.example.data.repository.SyncStateSummary
import com.example.ui.components.ConnectivitySyncPill
import com.example.ui.components.DisplaySettingsMenuButton
import com.example.ui.components.GradePill
import com.example.ui.components.MetricBadge
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.StatusDanger
import com.example.ui.theme.StatusInfo
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudentDashboardScreen(
    student: UserEntity,
    school: SchoolEntity?,
    examCards: List<StudentExamCard>,
    prefs: UserPreferencesState,
    syncSummary: SyncStateSummary,
    onStartOrResumeExam: (Long) -> Unit,
    onViewResultSlip: (examId: Long, attemptId: Long) -> Unit,
    onToggleOfflineMode: () -> Unit,
    onSyncClick: () -> Unit,
    onThemeChange: (ThemeMode) -> Unit,
    onHighContrastToggle: (Boolean) -> Unit,
    onFontScaleChange: (FontScaleMode) -> Unit,
    onOpenGuide: () -> Unit,
    onLogout: () -> Unit
) {
    val activeResume = examCards.find { it.attemptStatus == AttemptStatus.IN_PROGRESS }
    val pendingExams = examCards.filter { it.attemptStatus == null || it.attemptStatus == AttemptStatus.IN_PROGRESS }
    val completedExams = examCards.filter { it.attemptStatus != null && it.attemptStatus != AttemptStatus.IN_PROGRESS }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(student.fullName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            text = "${student.userCode} • Student Portal",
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
                        Icon(Icons.AutoMirrored.Filled.HelpOutline, contentDescription = "User Guide")
                    }
                    IconButton(onClick = onLogout, modifier = Modifier.testTag("logout_button")) {
                        Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = "Sign Out")
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            item {
                Column(modifier = Modifier.widthIn(max = 820.dp).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    // School & Offline Test Bar
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = school?.name ?: "Emerald Heights Secondary School",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "${school?.currentTerm ?: "Second Term"} • Offline-Ready CBT Terminal",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Default.WifiOff,
                                    contentDescription = null,
                                    tint = if (prefs.simulatedOffline) StatusWarning else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Offline Test", style = MaterialTheme.typography.labelMedium)
                                Spacer(modifier = Modifier.width(6.dp))
                                Switch(
                                    checked = prefs.simulatedOffline,
                                    onCheckedChange = { onToggleOfflineMode() },
                                    modifier = Modifier.testTag("offline_lab_switch")
                                )
                            }
                        }
                    }

                    // Resume Interrupted Exam Alert
                    if (activeResume != null) {
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = StatusWarning.copy(alpha = 0.16f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Interrupted Exam Recovered",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = StatusWarning,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "${activeResume.title} is in progress. Your saved answers & timer are intact.",
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Button(
                                    onClick = { onStartOrResumeExam(activeResume.examId) },
                                    colors = ButtonDefaults.buttonColors(containerColor = StatusWarning),
                                    modifier = Modifier.testTag("resume_exam_button")
                                ) {
                                    Icon(Icons.Default.Refresh, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Resume")
                                }
                            }
                        }
                    }

                    // Quick KPI Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        MetricBadge(
                            label = "Assigned Exams",
                            value = pendingExams.size.toString(),
                            accentColor = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.weight(1f)
                        )
                        MetricBadge(
                            label = "Completed",
                            value = completedExams.size.toString(),
                            accentColor = StatusInfo,
                            modifier = Modifier.weight(1f)
                        )
                        MetricBadge(
                            label = "Released Results",
                            value = completedExams.count { it.resultsReleased }.toString(),
                            accentColor = StatusSuccess,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            item {
                Column(modifier = Modifier.widthIn(max = 820.dp).fillMaxWidth()) {
                    Text(
                        text = "Available & Upcoming Examinations",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            if (pendingExams.isEmpty()) {
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.widthIn(max = 820.dp).fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = StatusSuccess)
                            Spacer(modifier = Modifier.height(8.dp))
                            Text("All assigned exams have been completed!", style = MaterialTheme.typography.titleMedium)
                        }
                    }
                }
            } else {
                items(pendingExams, key = { "pending_${it.examId}" }) { card ->
                    StudentPendingExamCard(
                        card = card,
                        onStartOrResume = { onStartOrResumeExam(card.examId) },
                        modifier = Modifier.widthIn(max = 820.dp).fillMaxWidth()
                    )
                }
            }

            if (completedExams.isNotEmpty()) {
                item {
                    Column(modifier = Modifier.widthIn(max = 820.dp).fillMaxWidth()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Submitted Exams & Results",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                items(completedExams, key = { "done_${it.examId}" }) { card ->
                    StudentCompletedExamCard(
                        card = card,
                        onViewSlip = {
                            card.attemptId?.let { aId -> onViewResultSlip(card.examId, aId) }
                        },
                        modifier = Modifier.widthIn(max = 820.dp).fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
private fun StudentPendingExamCard(
    card: StudentExamCard,
    onStartOrResume: () -> Unit,
    modifier: Modifier = Modifier
) {
    val now = System.currentTimeMillis()
    val inWindow = now in card.windowStartMillis..card.windowEndMillis
    val dateFmt = SimpleDateFormat("dd MMM, HH:mm", Locale.getDefault())

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = "${card.examType} • ${card.subjectName}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                Text(
                    text = card.className,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = card.title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Schedule, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("${card.durationMinutes} mins", style = MaterialTheme.typography.bodyMedium)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Assignment, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("${card.questionCount} questions • Pass ${card.passMarkPercent}%", style = MaterialTheme.typography.bodyMedium)
                }
            }
            Text(
                text = "Window: ${dateFmt.format(Date(card.windowStartMillis))} – ${dateFmt.format(Date(card.windowEndMillis))}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Button(
                onClick = onStartOrResume,
                enabled = inWindow || card.attemptStatus == AttemptStatus.IN_PROGRESS,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("start_exam_${card.examId}")
            ) {
                Icon(Icons.Default.PlayArrow, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    when {
                        card.attemptStatus == AttemptStatus.IN_PROGRESS -> "Resume Exam"
                        inWindow -> "Start CBT Exam"
                        else -> "Outside Exam Window"
                    }
                )
            }
        }
    }
}

@Composable
private fun StudentCompletedExamCard(
    card: StudentExamCard,
    onViewSlip: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(card.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        text = "${card.subjectName} • ${if (card.syncStatus == SyncStatus.PENDING_SYNC) "Queued Offline" else "Synced"}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (card.syncStatus == SyncStatus.PENDING_SYNC) StatusWarning else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (card.resultsReleased && card.grade != null && card.passed != null) {
                    GradePill(grade = card.grade, passed = card.passed)
                } else {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Icon(Icons.Default.LockClock, contentDescription = null)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Pending Release", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }

            if (card.resultsReleased && card.totalScore != null && card.maxScore != null && card.percentage != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Score: ${card.totalScore} / ${card.maxScore} (${"%.1f".format(card.percentage)}%)",
                        style = MaterialTheme.typography.titleMedium,
                        fontFamily = JetBrainsMono,
                        color = if (card.passed == true) StatusSuccess else StatusDanger
                    )
                    OutlinedButton(
                        onClick = onViewSlip,
                        modifier = Modifier.testTag("view_slip_${card.examId}")
                    ) {
                        Icon(Icons.Default.Download, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Result Slip / PDF")
                    }
                }
            } else {
                Text(
                    text = "Submitted securely. Your teacher will release scores and report slips shortly.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudentResultSlipScreen(
    school: SchoolEntity?,
    examTitle: String,
    subjectName: String,
    className: String,
    resultRow: ExamResultRow?,
    onPrintSlip: () -> Unit,
    onShareSlip: () -> Unit,
    onBack: () -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Candidate Result Slip") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (resultRow == null) {
                Text("Result details unavailable.")
                return@Column
            }
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                modifier = Modifier.widthIn(max = 560.dp).fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(22.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = school?.name ?: "Emerald Heights Secondary School",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "${school?.currentTerm ?: "Second Term"} • ${school?.academicSession ?: "2025/2026"}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Candidate: ${resultRow.studentName}", fontWeight = FontWeight.SemiBold)
                            Text("Student ID: ${resultRow.studentCode}", fontFamily = JetBrainsMono)
                            Text("Class: $className")
                            Text("Exam: $examTitle ($subjectName)")
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        MetricBadge(
                            label = "Raw Score",
                            value = "${resultRow.totalScore}/${resultRow.maxScore}",
                            accentColor = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.weight(1f)
                        )
                        MetricBadge(
                            label = "Percentage",
                            value = "${"%.1f".format(resultRow.percentage)}%",
                            accentColor = if (resultRow.passed) StatusSuccess else StatusDanger,
                            modifier = Modifier.weight(1f)
                        )
                        MetricBadge(
                            label = "WAEC Grade",
                            value = resultRow.grade,
                            accentColor = if (resultRow.passed) StatusSuccess else StatusDanger,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Text(
                        text = if (resultRow.passed) "REMARK: PASSED" else "REMARK: NEEDS IMPROVEMENT (BELOW PASS MARK)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (resultRow.passed) StatusSuccess else StatusDanger
                    )
                    if (resultRow.tabLeaveWarnings > 0) {
                        Text(
                            text = "Proctoring Note: ${resultRow.tabLeaveWarnings} focus/tab leave warning(s) logged.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = StatusWarning
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onPrintSlip,
                            modifier = Modifier.weight(1f).height(48.dp).testTag("print_slip_button")
                        ) {
                            Icon(Icons.Default.Print, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Print Slip")
                        }
                        OutlinedButton(
                            onClick = onShareSlip,
                            modifier = Modifier.weight(1f).height(48.dp).testTag("share_slip_button")
                        ) {
                            Icon(Icons.Default.Share, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Share PDF")
                        }
                    }
                }
            }
        }
    }
}
