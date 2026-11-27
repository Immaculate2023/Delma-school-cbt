package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Contrast
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.FormatSize
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.FontScaleMode
import com.example.data.local.ThemeMode
import com.example.data.repository.SyncStateSummary
import com.example.ui.theme.StatusDanger
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning
import androidx.compose.foundation.Image

@Composable
fun ConnectivitySyncPill(
    syncSummary: SyncStateSummary,
    onSyncClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bgColor = when {
        !syncSummary.isEffectiveOnline -> StatusWarning.copy(alpha = 0.16f)
        syncSummary.pendingCount > 0 -> StatusWarning.copy(alpha = 0.16f)
        else -> StatusSuccess.copy(alpha = 0.14f)
    }
    val fgColor = when {
        !syncSummary.isEffectiveOnline -> StatusWarning
        syncSummary.pendingCount > 0 -> StatusWarning
        else -> StatusSuccess
    }
    val label = when {
        !syncSummary.isEffectiveOnline && syncSummary.pendingCount > 0 ->
            "Offline • ${syncSummary.pendingCount} queued"
        !syncSummary.isEffectiveOnline ->
            "Offline Mode • Local DB"
        syncSummary.pendingCount > 0 ->
            "Online • Sync ${syncSummary.pendingCount}"
        else ->
            "Synced"
    }

    Surface(
        shape = RoundedCornerShape(50),
        color = bgColor,
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onSyncClick)
            .testTag("sync_status_pill")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            Icon(
                imageVector = when {
                    !syncSummary.isEffectiveOnline -> Icons.Default.CloudOff
                    syncSummary.pendingCount > 0 -> Icons.Default.Sync
                    else -> Icons.Default.CloudDone
                },
                contentDescription = label,
                tint = fgColor,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = fgColor,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun DisplaySettingsMenuButton(
    themeMode: ThemeMode,
    highContrast: Boolean,
    fontScaleMode: FontScaleMode,
    onThemeChange: (ThemeMode) -> Unit,
    onHighContrastToggle: (Boolean) -> Unit,
    onFontScaleChange: (FontScaleMode) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    Box {
        IconButton(
            onClick = { expanded = true },
            modifier = Modifier.testTag("display_settings_button")
        ) {
            Icon(
                imageVector = if (themeMode == ThemeMode.DARK) Icons.Default.DarkMode else Icons.Default.LightMode,
                contentDescription = "Theme and readability settings"
            )
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(
                text = { Text("Light Theme" + if (themeMode == ThemeMode.LIGHT) " ✓" else "") },
                leadingIcon = { Icon(Icons.Default.LightMode, contentDescription = null) },
                onClick = {
                    onThemeChange(ThemeMode.LIGHT)
                    expanded = false
                }
            )
            DropdownMenuItem(
                text = { Text("Dark Theme" + if (themeMode == ThemeMode.DARK) " ✓" else "") },
                leadingIcon = { Icon(Icons.Default.DarkMode, contentDescription = null) },
                onClick = {
                    onThemeChange(ThemeMode.DARK)
                    expanded = false
                }
            )
            DropdownMenuItem(
                text = { Text("High Contrast: " + if (highContrast) "ON" else "OFF") },
                leadingIcon = { Icon(Icons.Default.Contrast, contentDescription = null) },
                onClick = {
                    onHighContrastToggle(!highContrast)
                    expanded = false
                }
            )
            val nextScale = when (fontScaleMode) {
                FontScaleMode.NORMAL -> FontScaleMode.LARGE
                FontScaleMode.LARGE -> FontScaleMode.EXTRA_LARGE
                FontScaleMode.EXTRA_LARGE -> FontScaleMode.NORMAL
            }
            DropdownMenuItem(
                text = { Text("Font Size: ${fontScaleMode.label} → ${nextScale.label}") },
                leadingIcon = { Icon(Icons.Default.FormatSize, contentDescription = null) },
                onClick = {
                    onFontScaleChange(nextScale)
                    expanded = false
                }
            )
        }
    }
}

@Composable
fun QuestionMediaImage(
    imageUri: String?,
    modifier: Modifier = Modifier
) {
    if (imageUri.isNullOrBlank()) return

    val context = LocalContext.current
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = Color.White,
        tonalElevation = 1.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        when (imageUri) {
            "drawable://img_geometry_triangle" -> Image(
                painter = painterResource(id = R.drawable.img_geometry_triangle),
                contentDescription = "Geometry right triangle reference diagram",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(190.dp)
                    .padding(8.dp)
            )
            "drawable://img_cell_diagram" -> Image(
                painter = painterResource(id = R.drawable.img_cell_diagram),
                contentDescription = "Plant cell cross-section diagram",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp)
                    .padding(8.dp)
            )
            else -> AsyncImage(
                model = imageUri,
                contentDescription = "Question diagram attachment",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp)
                    .padding(8.dp)
            )
        }
    }
}

@Composable
fun MetricBadge(
    label: String,
    value: String,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = accentColor.copy(alpha = 0.12f),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
                color = accentColor,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun GradePill(grade: String, passed: Boolean) {
    val color = if (passed) StatusSuccess else StatusDanger
    Surface(
        shape = CircleShape,
        color = color.copy(alpha = 0.15f)
    ) {
        Text(
            text = grade,
            style = MaterialTheme.typography.labelLarge,
            color = color,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
        )
    }
}
