package com.example.ui.screens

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
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LockReset
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.AuditLogEntity
import com.example.data.local.ClassRoomEntity
import com.example.data.local.ExamAttemptEntity
import com.example.data.local.ExamEntity
import com.example.data.local.FontScaleMode
import com.example.data.local.SchoolEntity
import com.example.data.local.SubjectEntity
import com.example.data.local.SyncOutboxEntity
import com.example.data.local.SyncStatus
import com.example.data.local.ThemeMode
import com.example.data.local.UserEntity
import com.example.data.local.UserPreferencesState
import com.example.data.local.UserRole
import com.example.data.repository.SyncStateSummary
import com.example.ui.components.ConnectivitySyncPill
import com.example.ui.components.DisplaySettingsMenuButton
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
fun AdminDashboardScreen(
    admin: UserEntity,
    school: SchoolEntity?,
    classes: List<ClassRoomEntity>,
    subjects: List<SubjectEntity>,
    users: List<UserEntity>,
    exams: List<ExamEntity>,
    attempts: List<ExamAttemptEntity>,
    auditLogs: List<AuditLogEntity>,
    syncOutbox: List<SyncOutboxEntity>,
    prefs: UserPreferencesState,
    syncSummary: SyncStateSummary,
    onUpdateSchool: (SchoolEntity) -> Unit,
    onAddClass: (String, String) -> Unit,
    onAddSubject: (String, String) -> Unit,
    onCreateUser: (String, String, UserRole, String, Long?, String) -> Unit,
    onResetSession: (UserEntity) -> Unit,
    onToggleUserActive: (UserEntity) -> Unit,
    onToggleOfflineMode: () -> Unit,
    onSyncNow: () -> Unit,
    onThemeChange: (ThemeMode) -> Unit,
    onHighContrastToggle: (Boolean) -> Unit,
    onFontScaleChange: (FontScaleMode) -> Unit,
    onOpenGuide: () -> Unit,
    onLogout: () -> Unit
) {
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var showAddUserDialog by remember { mutableStateOf(false) }

    val navItems = listOf(
        Triple("Overview & Sync", Icons.Default.AdminPanelSettings, 0),
        Triple("Users & Classes", Icons.Default.People, 1),
        Triple("Audit Trail", Icons.Default.History, 2)
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(admin.fullName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            text = "${admin.userCode} • School Administrator",
                            style = MaterialTheme.typography.labelMedium,
                            fontFamily = JetBrainsMono,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    ConnectivitySyncPill(syncSummary = syncSummary, onSyncClick = onSyncNow)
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
        },
        floatingActionButton = {
            if (selectedTab == 1) {
                FloatingActionButton(
                    onClick = { showAddUserDialog = true },
                    modifier = Modifier.testTag("add_user_fab")
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Add User")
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
        BoxWithConstraints(modifier = Modifier.fillMaxSize().padding(padding)) {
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
                        0 -> AdminOverviewSyncTab(
                            school = school,
                            users = users,
                            exams = exams,
                            attempts = attempts,
                            syncOutbox = syncOutbox,
                            prefs = prefs,
                            syncSummary = syncSummary,
                            onUpdateSchool = onUpdateSchool,
                            onToggleOfflineMode = onToggleOfflineMode,
                            onSyncNow = onSyncNow
                        )
                        1 -> AdminUsersClassesTab(
                            classes = classes,
                            subjects = subjects,
                            users = users,
                            onAddClass = onAddClass,
                            onAddSubject = onAddSubject,
                            onAddUserClick = { showAddUserDialog = true },
                            onResetSession = onResetSession,
                            onToggleUserActive = onToggleUserActive
                        )
                        2 -> AdminAuditTrailTab(auditLogs = auditLogs)
                    }
                }
            }
        }
    }

    if (showAddUserDialog) {
        AddUserDialog(
            classes = classes,
            subjects = subjects,
            onDismiss = { showAddUserDialog = false },
            onCreate = { code, name, role, secret, clsId, subjCsv ->
                onCreateUser(code, name, role, secret, clsId, subjCsv)
                showAddUserDialog = false
            }
        )
    }
}

@Composable
private fun AdminOverviewSyncTab(
    school: SchoolEntity?,
    users: List<UserEntity>,
    exams: List<ExamEntity>,
    attempts: List<ExamAttemptEntity>,
    syncOutbox: List<SyncOutboxEntity>,
    prefs: UserPreferencesState,
    syncSummary: SyncStateSummary,
    onUpdateSchool: (SchoolEntity) -> Unit,
    onToggleOfflineMode: () -> Unit,
    onSyncNow: () -> Unit
) {
    var schoolName by remember(school) { mutableStateOf(school?.name ?: "") }
    var term by remember(school) { mutableStateOf(school?.currentTerm ?: "") }
    var session by remember(school) { mutableStateOf(school?.academicSession ?: "") }
    val dateFmt = SimpleDateFormat("dd MMM, HH:mm:ss", Locale.getDefault())

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Column(modifier = Modifier.widthIn(max = 860.dp).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    MetricBadge("Students", users.count { it.role == UserRole.STUDENT }.toString(), MaterialTheme.colorScheme.primary, Modifier.weight(1f))
                    MetricBadge("Teachers", users.count { it.role == UserRole.TEACHER }.toString(), StatusInfo, Modifier.weight(1f))
                    MetricBadge("Exams", exams.size.toString(), StatusSuccess, Modifier.weight(1f))
                    MetricBadge("Queued Sync", syncSummary.pendingCount.toString(), if (syncSummary.pendingCount > 0) StatusWarning else StatusSuccess, Modifier.weight(1f))
                }

                // School Configuration Card
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("School Profile & Academic Term", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        OutlinedTextField(value = schoolName, onValueChange = { schoolName = it }, label = { Text("School Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(value = term, onValueChange = { term = it }, label = { Text("Current Term") }, singleLine = true, modifier = Modifier.weight(1f))
                            OutlinedTextField(value = session, onValueChange = { session = it }, label = { Text("Session") }, singleLine = true, modifier = Modifier.weight(1f))
                        }
                        Button(
                            onClick = {
                                val current = school ?: return@Button
                                onUpdateSchool(current.copy(name = schoolName.trim(), currentTerm = term.trim(), academicSession = session.trim()))
                            }
                        ) {
                            Text("Save School Settings")
                        }
                    }
                }

                // Offline-First Sync Center
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.CloudSync, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Offline-First Sync Queue", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            }
                            Button(onClick = onSyncNow) {
                                Icon(Icons.Default.Sync, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Sync Now")
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Simulate Offline Network (Testing)", style = MaterialTheme.typography.bodyMedium)
                            Switch(checked = prefs.simulatedOffline, onCheckedChange = { onToggleOfflineMode() })
                        }
                        Text(
                            text = "Total Submissions: ${attempts.size} • Pending Outbox Items: ${syncSummary.pendingCount}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        items(syncOutbox.take(15), key = { it.id }) { item ->
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.widthIn(max = 860.dp).fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(item.payloadSummary, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                        Text(dateFmt.format(Date(item.createdAtMillis)), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = (if (item.status == SyncStatus.SYNCED) StatusSuccess else StatusWarning).copy(alpha = 0.15f)
                    ) {
                        Text(
                            text = item.status.name,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (item.status == SyncStatus.SYNCED) StatusSuccess else StatusWarning,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AdminUsersClassesTab(
    classes: List<ClassRoomEntity>,
    subjects: List<SubjectEntity>,
    users: List<UserEntity>,
    onAddClass: (String, String) -> Unit,
    onAddSubject: (String, String) -> Unit,
    onAddUserClick: () -> Unit,
    onResetSession: (UserEntity) -> Unit,
    onToggleUserActive: (UserEntity) -> Unit
) {
    var roleFilter by remember { mutableStateOf<UserRole?>(null) }
    var newClassName by remember { mutableStateOf("") }
    var newSubjectName by remember { mutableStateOf("") }
    var newSubjectCode by remember { mutableStateOf("") }
    val classMap = classes.associateBy { it.id }

    val filteredUsers = users.filter { roleFilter == null || it.role == roleFilter }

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
                    Text("Classes & Subjects", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = newClassName,
                            onValueChange = { newClassName = it },
                            label = { Text("New Class (e.g. SS 1 Arts)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Button(onClick = {
                            if (newClassName.isNotBlank()) {
                                onAddClass(newClassName, "Secondary")
                                newClassName = ""
                            }
                        }) { Text("Add") }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = newSubjectName,
                            onValueChange = { newSubjectName = it },
                            label = { Text("Subject Name") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = newSubjectCode,
                            onValueChange = { newSubjectCode = it },
                            label = { Text("Code") },
                            singleLine = true,
                            modifier = Modifier.width(96.dp)
                        )
                        Button(onClick = {
                            if (newSubjectName.isNotBlank() && newSubjectCode.isNotBlank()) {
                                onAddSubject(newSubjectName, newSubjectCode)
                                newSubjectName = ""
                                newSubjectCode = ""
                            }
                        }) { Text("Add") }
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        classes.forEach { c ->
                            Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                                Text(c.name, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                            }
                        }
                        subjects.forEach { s ->
                            Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.primaryContainer) {
                                Text("${s.code}: ${s.name}", style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                            }
                        }
                    }
                }
            }
        }

        item {
            Column(modifier = Modifier.widthIn(max = 860.dp).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("School Accounts (${filteredUsers.size})", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    OutlinedButton(onClick = onAddUserClick) {
                        Icon(Icons.Default.Add, contentDescription = null)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("New User")
                    }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = roleFilter == null, onClick = { roleFilter = null }, label = { Text("All") })
                    UserRole.entries.forEach { role ->
                        FilterChip(
                            selected = roleFilter == role,
                            onClick = { roleFilter = if (roleFilter == role) null else role },
                            label = { Text(role.name) }
                        )
                    }
                }
            }
        }

        items(filteredUsers, key = { it.id }) { u ->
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
                        Text("${u.fullName} (${u.userCode})", fontWeight = FontWeight.SemiBold)
                        val clsLabel = u.classId?.let { classMap[it]?.name } ?: "All Classes"
                        val lockLabel = if (!u.activeSessionToken.isNullOrBlank()) " • Active Session" else ""
                        Text(
                            text = "${u.role.name} • $clsLabel$lockLabel",
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (!u.activeSessionToken.isNullOrBlank()) StatusInfo else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (!u.activeSessionToken.isNullOrBlank()) {
                            IconButton(onClick = { onResetSession(u) }) {
                                Icon(Icons.Default.LockReset, contentDescription = "Reset Session Lock", tint = StatusWarning)
                            }
                        }
                        Switch(
                            checked = u.isActive,
                            onCheckedChange = { onToggleUserActive(u) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminAuditTrailTab(auditLogs: List<AuditLogEntity>) {
    var filterText by remember { mutableStateOf("") }
    val dateFmt = SimpleDateFormat("dd MMM, HH:mm:ss", Locale.getDefault())
    val filtered = auditLogs.filter {
        filterText.isBlank() ||
            it.actorCode.contains(filterText, ignoreCase = true) ||
            it.action.contains(filterText, ignoreCase = true) ||
            it.details.contains(filterText, ignoreCase = true)
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Column(modifier = Modifier.widthIn(max = 860.dp).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Security & Activity Audit Trail", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                OutlinedTextField(
                    value = filterText,
                    onValueChange = { filterText = it },
                    label = { Text("Filter logs by ID, action, or event") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        items(filtered, key = { it.id }) { log ->
            val badgeColor = when {
                log.action.contains("FAIL") || log.action.contains("FOCUS_LOST") || log.action.contains("CONFLICT") -> StatusDanger
                log.action.contains("SYNC") || log.action.contains("RELEASED") -> StatusSuccess
                else -> MaterialTheme.colorScheme.primary
            }
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.widthIn(max = 860.dp).fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${log.action} • ${log.actorCode} (${log.actorRole})",
                            style = MaterialTheme.typography.labelLarge,
                            fontFamily = JetBrainsMono,
                            color = badgeColor
                        )
                        Text(
                            text = dateFmt.format(Date(log.timestampMillis)),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(log.details, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddUserDialog(
    classes: List<ClassRoomEntity>,
    subjects: List<SubjectEntity>,
    onDismiss: () -> Unit,
    onCreate: (String, String, UserRole, String, Long?, String) -> Unit
) {
    var userCode by remember { mutableStateOf("") }
    var fullName by remember { mutableStateOf("") }
    var role by remember { mutableStateOf(UserRole.STUDENT) }
    var secret by remember { mutableStateOf("1234") }
    var classId by remember { mutableStateOf(classes.firstOrNull()?.id) }
    var selectedSubIds by remember { mutableStateOf<Set<Long>>(emptySet()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create User Account") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    UserRole.entries.forEach { r ->
                        FilterChip(
                            selected = role == r,
                            onClick = { role = r },
                            label = { Text(r.name) }
                        )
                    }
                }
                OutlinedTextField(
                    value = userCode,
                    onValueChange = { userCode = it },
                    label = { Text("User / Student ID (e.g. STD021)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = fullName,
                    onValueChange = { fullName = it },
                    label = { Text("Full Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = secret,
                    onValueChange = { secret = it },
                    label = { Text("Initial PIN / Password") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (role == UserRole.STUDENT) {
                    Text("Assign Class:", style = MaterialTheme.typography.labelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        classes.forEach { c ->
                            FilterChip(selected = classId == c.id, onClick = { classId = c.id }, label = { Text(c.name) })
                        }
                    }
                }
                if (role == UserRole.TEACHER) {
                    Text("Assign Subjects:", style = MaterialTheme.typography.labelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        subjects.forEach { s ->
                            FilterChip(
                                selected = s.id in selectedSubIds,
                                onClick = {
                                    selectedSubIds = if (s.id in selectedSubIds) selectedSubIds - s.id else selectedSubIds + s.id
                                },
                                label = { Text(s.code) }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (userCode.isNotBlank() && fullName.isNotBlank() && secret.length >= 4) {
                        onCreate(
                            userCode,
                            fullName,
                            role,
                            secret,
                            if (role == UserRole.STUDENT) classId else null,
                            selectedSubIds.joinToString(",")
                        )
                    }
                }
            ) {
                Text("Create Account")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
