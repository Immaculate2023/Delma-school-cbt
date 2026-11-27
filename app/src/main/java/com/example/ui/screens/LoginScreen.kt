package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.FontScaleMode
import com.example.data.local.SchoolEntity
import com.example.data.local.ThemeMode
import com.example.data.local.UserPreferencesState
import com.example.data.repository.SyncStateSummary
import com.example.ui.components.ConnectivitySyncPill
import com.example.ui.components.DisplaySettingsMenuButton
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.StatusDanger

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun LoginScreen(
    school: SchoolEntity?,
    prefs: UserPreferencesState,
    syncSummary: SyncStateSummary,
    loginError: String?,
    sessionConflictPending: Boolean,
    onLogin: (userCode: String, secret: String, forceTakeOver: Boolean) -> Unit,
    onClearError: () -> Unit,
    onThemeChange: (ThemeMode) -> Unit,
    onHighContrastToggle: (Boolean) -> Unit,
    onFontScaleChange: (FontScaleMode) -> Unit,
    onSyncClick: () -> Unit,
    onOpenGuide: () -> Unit
) {
    var userCode by rememberSaveable { mutableStateOf("") }
    var secret by rememberSaveable { mutableStateOf("") }
    var showSecret by rememberSaveable { mutableStateOf(false) }
    var showDemoAccounts by rememberSaveable { mutableStateOf(true) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.School,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "ScholaCBT",
                            fontWeight = FontWeight.Bold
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
                    IconButton(onClick = onOpenGuide, modifier = Modifier.testTag("guide_button")) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.HelpOutline,
                            contentDescription = "Open User Guide"
                        )
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier.widthIn(max = 560.dp).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Hero School Banner
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp)
                        .clip(RoundedCornerShape(22.dp))
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_school_banner),
                        contentDescription = stringResource(id = R.string.cd_school_banner),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color.Black.copy(alpha = 0.15f),
                                        Color(0xFF062E22).copy(alpha = 0.88f)
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.secondary
                        ) {
                            Text(
                                text = "${school?.currentTerm ?: "Second Term"} • ${school?.academicSession ?: "2025/2026"}",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        Text(
                            text = school?.name ?: "Emerald Heights Secondary School",
                            style = MaterialTheme.typography.headlineSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "WAEC • JAMB • NECO & Termly Offline-First CBT",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.88f)
                        )
                    }
                }

                // Login Card
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text(
                            text = "Portal Sign In",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Enter your Student ID, Staff ID, or Admin ID along with your PIN or password.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        OutlinedTextField(
                            value = userCode,
                            onValueChange = {
                                userCode = it
                                onClearError()
                            },
                            label = { Text(stringResource(id = R.string.user_id_label)) },
                            placeholder = { Text("e.g. STD001, TCH001, ADM001") },
                            leadingIcon = { Icon(Icons.Default.Badge, contentDescription = null) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("login_user_id_input")
                        )

                        OutlinedTextField(
                            value = secret,
                            onValueChange = {
                                secret = it
                                onClearError()
                            },
                            label = { Text(stringResource(id = R.string.pin_password_label)) },
                            placeholder = { Text("Enter 4-digit PIN or password") },
                            leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
                            trailingIcon = {
                                IconButton(onClick = { showSecret = !showSecret }) {
                                    Icon(
                                        imageVector = if (showSecret) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                        contentDescription = if (showSecret) "Hide password" else "Show password"
                                    )
                                }
                            },
                            visualTransformation = if (showSecret) VisualTransformation.None else PasswordVisualTransformation(),
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(onDone = { onLogin(userCode, secret, false) }),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("login_password_input")
                        )

                        if (!loginError.isNullOrBlank()) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = StatusDanger.copy(alpha = 0.12f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Warning,
                                            contentDescription = null,
                                            tint = StatusDanger
                                        )
                                        Text(
                                            text = loginError,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = StatusDanger
                                        )
                                    }
                                    if (sessionConflictPending) {
                                        OutlinedButton(
                                            onClick = { onLogin(userCode, secret, true) },
                                            modifier = Modifier.testTag("take_over_session_button")
                                        ) {
                                            Text("Take Over Active Session")
                                        }
                                    }
                                }
                            }
                        }

                        Button(
                            onClick = { onLogin(userCode, secret, false) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("login_submit_button")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Login, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(stringResource(id = R.string.login_cta))
                        }
                    }
                }

                // Quick Demo Accounts Card
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Seeded Demo Accounts (Tap to Fill)",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            TextButton(onClick = { showDemoAccounts = !showDemoAccounts }) {
                                Icon(
                                    imageVector = if (showDemoAccounts) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                    contentDescription = if (showDemoAccounts) "Collapse" else "Expand"
                                )
                            }
                        }
                        AnimatedVisibility(visible = showDemoAccounts) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(
                                    text = "All credentials below are verified against PBKDF2-salted hashes in local SQLite.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    AssistChip(
                                        onClick = { userCode = "STD001"; secret = "1234"; onClearError() },
                                        label = { Text("Student: STD001 / 1234", fontFamily = JetBrainsMono) },
                                        modifier = Modifier.testTag("demo_student_chip")
                                    )
                                    AssistChip(
                                        onClick = { userCode = "STD002"; secret = "1234"; onClearError() },
                                        label = { Text("Student 2: STD002 / 1234", fontFamily = JetBrainsMono) }
                                    )
                                    AssistChip(
                                        onClick = { userCode = "TCH001"; secret = "teach123"; onClearError() },
                                        label = { Text("Teacher: TCH001 / teach123", fontFamily = JetBrainsMono) },
                                        modifier = Modifier.testTag("demo_teacher_chip")
                                    )
                                    AssistChip(
                                        onClick = { userCode = "ADM001"; secret = "admin123"; onClearError() },
                                        label = { Text("Admin: ADM001 / admin123", fontFamily = JetBrainsMono) },
                                        modifier = Modifier.testTag("demo_admin_chip")
                                    )
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}
