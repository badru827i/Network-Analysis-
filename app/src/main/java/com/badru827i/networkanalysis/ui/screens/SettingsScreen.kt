package com.badru827i.networkanalysis.ui.screens

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.badru827i.networkanalysis.BuildConfig
import com.badru827i.networkanalysis.data.model.ThemeMode
import com.badru827i.networkanalysis.ui.components.GlassCard
import com.badru827i.networkanalysis.ui.components.GlassOutlinedButton
import com.badru827i.networkanalysis.ui.components.GradientPrimaryButton
import com.badru827i.networkanalysis.ui.components.InfoRow
import com.badru827i.networkanalysis.ui.components.StatusPill
import com.badru827i.networkanalysis.ui.state.NetworkViewModel
import com.badru827i.networkanalysis.ui.theme.AmberWarning
import com.badru827i.networkanalysis.ui.theme.ElectricBlue
import com.badru827i.networkanalysis.ui.theme.EmeraldOnline
import com.badru827i.networkanalysis.ui.theme.Indigo500
import com.badru827i.networkanalysis.ui.theme.LocalGlassPalette
import com.badru827i.networkanalysis.ui.theme.PurpleNeon
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    viewModel: NetworkViewModel,
    onSignedOut: () -> Unit
) {
    val glass = LocalGlassPalette.current
    val context = LocalContext.current
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val user by viewModel.authUser.collectAsStateWithLifecycle()
    val history by viewModel.history.collectAsStateWithLifecycle()

    var defaultHost by remember(settings.defaultPingHost) { mutableStateOf(settings.defaultPingHost) }
    var defaultUrl by remember(settings.defaultHttpsUrl) { mutableStateOf(settings.defaultHttpsUrl) }
    var timeoutSlider by remember(settings.timeoutSeconds) { mutableFloatStateOf(settings.timeoutSeconds.toFloat()) }
    var showSavedBadge by remember { mutableStateOf(false) }
    var showClearDialog by remember { mutableStateOf(false) }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = ElectricBlue,
        unfocusedBorderColor = glass.glassBorderStart,
        focusedTextColor = glass.textPrimary,
        unfocusedTextColor = glass.textPrimary,
        focusedLabelColor = ElectricBlue,
        unfocusedLabelColor = glass.textSecondary,
        cursorColor = ElectricBlue
    )

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            title = { Text("Clear Diagnostic History?") },
            text = { Text("This removes all ${history.size} logged probe entries from the current session.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.clearHistory()
                        showClearDialog = false
                    }
                ) {
                    Text("Clear")
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column {
                Text(
                    text = "Settings",
                    style = MaterialTheme.typography.headlineMedium,
                    color = glass.textPrimary
                )
                Text(
                    text = "Theme, diagnostic defaults, authentication, and build metadata",
                    style = MaterialTheme.typography.bodyMedium,
                    color = glass.textSecondary
                )
            }
        }

        item {
            GlassCard(modifier = Modifier.fillMaxWidth(), borderHighlight = true) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(Indigo500.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Person,
                                contentDescription = null,
                                tint = ElectricBlue,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(
                                text = user?.displayName ?: "Local Operator",
                                style = MaterialTheme.typography.titleMedium,
                                color = glass.textPrimary
                            )
                            Text(
                                text = user?.email ?: "Offline / Guest Session",
                                style = MaterialTheme.typography.bodyMedium,
                                color = glass.textSecondary
                            )
                        }
                    }
                    StatusPill(
                        label = if (viewModel.isGoogleAuthConfigured) "OAuth Ready" else "Local Mode",
                        color = if (viewModel.isGoogleAuthConfigured) EmeraldOnline else AmberWarning
                    )
                }

                Spacer(Modifier.height(14.dp))

                GlassOutlinedButton(
                    text = "Switch Account / Sign Out",
                    icon = Icons.Rounded.Logout,
                    onClick = { viewModel.signOut(onSignedOut) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Appearance",
                    style = MaterialTheme.typography.titleMedium,
                    color = glass.textPrimary
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ThemeMode.entries.forEach { mode ->
                        val selected = settings.themeMode == mode
                        val icon = when (mode) {
                            ThemeMode.SYSTEM -> Icons.Rounded.BrightnessAuto
                            ThemeMode.DARK -> Icons.Rounded.DarkMode
                            ThemeMode.LIGHT -> Icons.Rounded.LightMode
                        }
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    if (selected) {
                                        Brush.horizontalGradient(listOf(Indigo500, PurpleNeon))
                                    } else {
                                        Brush.horizontalGradient(listOf(glass.glassFillBottom, glass.glassFillBottom))
                                    }
                                )
                                .border(
                                    1.dp,
                                    if (selected) ElectricBlue else glass.glassBorderStart,
                                    RoundedCornerShape(14.dp)
                                )
                                .clickable { viewModel.setThemeMode(mode) }
                                .padding(vertical = 10.dp, horizontal = 8.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = if (selected) Color.White else glass.textSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = mode.label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) Color.White else glass.textPrimary,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Diagnostic Defaults",
                    style = MaterialTheme.typography.titleMedium,
                    color = glass.textPrimary
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = defaultHost,
                    onValueChange = {
                        defaultHost = it
                        showSavedBadge = false
                    },
                    label = { Text("Default Ping Host") },
                    singleLine = true,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = defaultUrl,
                    onValueChange = {
                        defaultUrl = it
                        showSavedBadge = false
                    },
                    label = { Text("Default HTTPS Probe URL") },
                    singleLine = true,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "HTTP Timeout",
                        style = MaterialTheme.typography.bodyMedium,
                        color = glass.textSecondary
                    )
                    Text(
                        text = "${timeoutSlider.roundToInt()} sec",
                        style = MaterialTheme.typography.labelLarge,
                        color = ElectricBlue
                    )
                }
                Slider(
                    value = timeoutSlider,
                    onValueChange = {
                        timeoutSlider = it
                        showSavedBadge = false
                    },
                    valueRange = 3f..20f,
                    colors = SliderDefaults.colors(
                        thumbColor = ElectricBlue,
                        activeTrackColor = Indigo500
                    )
                )
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Save Session History",
                        style = MaterialTheme.typography.bodyMedium,
                        color = glass.textPrimary
                    )
                    Switch(
                        checked = settings.saveHistory,
                        onCheckedChange = { viewModel.setSaveHistory(it) }
                    )
                }
                Spacer(Modifier.height(12.dp))
                GradientPrimaryButton(
                    text = if (showSavedBadge) "Saved!" else "Save Defaults",
                    icon = Icons.Rounded.Save,
                    onClick = {
                        viewModel.setDefaultPingHost(defaultHost)
                        viewModel.setDefaultHttpsUrl(defaultUrl)
                        viewModel.setTimeoutSeconds(timeoutSlider.roundToInt())
                        showSavedBadge = true
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Session History (${history.size})",
                        style = MaterialTheme.typography.titleMedium,
                        color = glass.textPrimary
                    )
                }
                Spacer(Modifier.height(10.dp))
                GlassOutlinedButton(
                    text = "Clear Session History",
                    icon = Icons.Rounded.Delete,
                    enabled = history.isNotEmpty(),
                    onClick = { showClearDialog = true },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Info,
                        contentDescription = null,
                        tint = ElectricBlue,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Build & Platform Info",
                        style = MaterialTheme.typography.titleMedium,
                        color = glass.textPrimary
                    )
                }
                Spacer(Modifier.height(8.dp))
                InfoRow("Package", context.packageName)
                HorizontalDivider(color = glass.divider)
                InfoRow("Version", BuildConfig.VERSION_NAME)
                HorizontalDivider(color = glass.divider)
                InfoRow("Device Android", "API ${Build.VERSION.SDK_INT} (${Build.VERSION.RELEASE})")
                HorizontalDivider(color = glass.divider)
                InfoRow("Target / Min SDK", "API 35 / API 26")
                HorizontalDivider(color = glass.divider)
                InfoRow("Cleartext Policy", "Blocked (HTTPS Only)", valueColor = EmeraldOnline)
            }
        }
    }
}
