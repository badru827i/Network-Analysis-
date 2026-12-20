package com.badru827i.networkanalysis.ui.screens

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.badru827i.networkanalysis.ui.components.ErrorBanner
import com.badru827i.networkanalysis.ui.components.GlassCard
import com.badru827i.networkanalysis.ui.components.GlassOutlinedButton
import com.badru827i.networkanalysis.ui.components.GradientPrimaryButton
import com.badru827i.networkanalysis.ui.components.StatusPill
import com.badru827i.networkanalysis.ui.state.NetworkViewModel
import com.badru827i.networkanalysis.ui.theme.AmberWarning
import com.badru827i.networkanalysis.ui.theme.ElectricBlue
import com.badru827i.networkanalysis.ui.theme.EmeraldOnline
import com.badru827i.networkanalysis.ui.theme.Indigo500
import com.badru827i.networkanalysis.ui.theme.LocalGlassPalette
import com.badru827i.networkanalysis.ui.theme.PurpleNeon

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@Composable
fun LoginScreen(
    viewModel: NetworkViewModel,
    onEnterDashboard: () -> Unit
) {
    val glass = LocalGlassPalette.current
    val context = LocalContext.current
    val authBusy by viewModel.authBusy.collectAsStateWithLifecycle()
    val authNotice by viewModel.authNotice.collectAsStateWithLifecycle()
    val configured = viewModel.isGoogleAuthConfigured

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(84.dp)
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(
                        listOf(Indigo500.copy(alpha = 0.28f), PurpleNeon.copy(alpha = 0.28f))
                    )
                )
                .border(
                    1.5.dp,
                    Brush.linearGradient(listOf(ElectricBlue, PurpleNeon)),
                    CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Shield,
                contentDescription = null,
                tint = ElectricBlue,
                modifier = Modifier.size(40.dp)
            )
        }

        Spacer(Modifier.height(20.dp))

        Text(
            text = "Welcome to Network Analysis",
            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
            color = glass.textPrimary,
            textAlign = TextAlign.Center
        )

        Spacer(Modifier.height(8.dp))

        Text(
            text = "Monitor live link metrics, run TCP/DNS/HTTPS diagnostics, and audit TLS posture with zero exposed credentials.",
            style = MaterialTheme.typography.bodyLarge,
            color = glass.textSecondary,
            textAlign = TextAlign.Center
        )

        Spacer(Modifier.height(24.dp))

        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            borderHighlight = true,
            contentPadding = PaddingValues(20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Security,
                        contentDescription = null,
                        tint = ElectricBlue,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Authentication",
                        style = MaterialTheme.typography.titleMedium,
                        color = glass.textPrimary
                    )
                }
                StatusPill(
                    label = if (configured) "OAuth Ready" else "Config Required",
                    color = if (configured) EmeraldOnline else AmberWarning
                )
            }

            Spacer(Modifier.height(10.dp))

            Text(
                text = if (configured) {
                    "Google Credential Manager is ready. Sign in securely or jump straight into Local Operator mode."
                } else {
                    "No GOOGLE_WEB_CLIENT_ID is embedded in this build for security. Configure it in GitHub Secrets to activate Google Sign-In, or use Local Operator mode now."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = glass.textSecondary
            )

            if (!authNotice.isNullOrBlank()) {
                Spacer(Modifier.height(14.dp))
                ErrorBanner(
                    message = authNotice ?: "",
                    onDismiss = { viewModel.clearAuthNotice() }
                )
            }

            Spacer(Modifier.height(20.dp))

            GradientPrimaryButton(
                text = "Continue with Google",
                icon = Icons.Rounded.AccountCircle,
                loading = authBusy,
                enabled = !authBusy,
                onClick = {
                    val activity = context.findActivity()
                    if (activity != null) {
                        viewModel.signInWithGoogle(activity, onEnterDashboard)
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(12.dp))

            GlassOutlinedButton(
                text = "Continue as Local Operator",
                icon = Icons.Rounded.Person,
                enabled = !authBusy,
                onClick = { viewModel.continueAsGuest(onEnterDashboard) },
                modifier = Modifier.fillMaxWidth()
            )
        }

        Spacer(Modifier.height(18.dp))

        Text(
            text = "All network probes run over HTTPS with cleartext traffic disabled by default.",
            style = MaterialTheme.typography.labelMedium,
            color = glass.textSecondary,
            textAlign = TextAlign.Center
        )
    }
}
