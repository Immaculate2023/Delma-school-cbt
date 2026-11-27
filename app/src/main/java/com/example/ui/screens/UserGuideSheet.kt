package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UserGuideScreen(onBack: () -> Unit) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("ScholaCBT User Guide & Architecture") },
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
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            GuideSectionCard(
                icon = Icons.Default.Person,
                title = "For Students (WAEC / JAMB / Termly CBT)",
                bullets = listOf(
                    "Sign in using your Student ID (e.g., STD001) and 4-digit PIN (default: 1234).",
                    "Tap Start Exam. Your timer runs continuously even if the app closes or power drops.",
                    "Answers auto-save locally every few seconds and immediately on selection.",
                    "Use the Question Navigator to jump to Answered, Unanswered, or Flagged questions.",
                    "Avoid leaving the app during an active exam — tab/app switches are logged as warnings.",
                    "Once your teacher releases results, view your WAEC grade and export/print your PDF Result Slip."
                )
            )
            GuideSectionCard(
                icon = Icons.Default.School,
                title = "For Teachers",
                bullets = listOf(
                    "Sign in with your Staff ID (TCH001–TCH003, default password: teach123).",
                    "Question Bank: Create MCQ (A–E), True/False, or Fill-in-the-Blank questions with math symbols (√, π, ², θ) and diagrams via Photo Picker.",
                    "Bulk Upload: Download the CSV Template, add questions in Excel, and import in one tap.",
                    "Exam Builder: Configure duration, pass mark, random vs manual question picking, and per-student question/option shuffling.",
                    "Results & Analytics: Review Most-Missed Questions, export Excel CSV or Class PDF Marksheet, and toggle Release Results when ready."
                )
            )
            GuideSectionCard(
                icon = Icons.Default.AdminPanelSettings,
                title = "For School Admins",
                bullets = listOf(
                    "Sign in with ADM001 (default password: admin123).",
                    "Manage School Name, Term/Session, Classes, Subjects, Teacher accounts, and Student IDs.",
                    "Clear active session locks if a student's terminal froze and they must switch devices.",
                    "Inspect the Security Audit Trail for logins, exam starts, tab-leave warnings, and result releases."
                )
            )
            GuideSectionCard(
                icon = Icons.Default.CloudOff,
                title = "Offline-First Architecture & Sync",
                bullets = listOf(
                    "All questions, attempts, and PBKDF2-salted credentials reside in local SQLite (Room).",
                    "Correct answers are stripped from Student Exam UI state until submission grading.",
                    "When offline, submitted exams enter the Sync Outbox and sync automatically when connection returns."
                )
            )
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun GuideSectionCard(
    icon: ImageVector,
    title: String,
    bullets: List<String>
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            bullets.forEach { bullet ->
                Text(
                    text = "• $bullet",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
