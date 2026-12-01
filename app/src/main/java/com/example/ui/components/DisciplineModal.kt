package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.local.SettingsEntity
import com.example.data.local.TradingRuleEntity
import com.example.ui.theme.ChampagneAccent
import com.example.ui.theme.LavenderAccent
import com.example.ui.theme.SelectedAccentGradientBrush
import com.example.ui.theme.VioletPrimary

/**
 * Mandatory App-Open Discipline Modal displayed once per genuine foreground session
 * (after biometric unlock if enabled, controlled strictly by BacktestApplication lifecycle tracking).
 * Quotes 1 and 2 are verbatim per user specification.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DisciplineModalDialog(
    settings: SettingsEntity,
    activeRules: List<TradingRuleEntity>,
    onDismiss: () -> Unit,
    onEditPreferences: () -> Unit
) {
    val doHaptic = rememberPerformHaptic()

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 24.dp)
                .heightIn(max = 720.dp)
                .testTag("discipline_modal"),
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, VioletPrimary.copy(alpha = 0.55f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    EdgePrinterBrandBadge(size = 42.dp)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Execution Check",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Discipline • Precision • Execution",
                            style = MaterialTheme.typography.labelMedium,
                            color = LavenderAccent
                        )
                    }
                    Icon(
                        imageVector = Icons.Default.VerifiedUser,
                        contentDescription = null,
                        tint = VioletPrimary
                    )
                }

                // Quote 1 (verbatim)
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, VioletPrimary.copy(alpha = 0.28f))
                ) {
                    Text(
                        text = "“${SettingsEntity.QUOTE_ONE}”",
                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(14.dp)
                    )
                }

                // Quote 2 (verbatim)
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                    border = BorderStroke(1.dp, ChampagneAccent.copy(alpha = 0.35f))
                ) {
                    Text(
                        text = "“${SettingsEntity.QUOTE_TWO}”",
                        style = MaterialTheme.typography.bodyMedium.copy(fontStyle = FontStyle.Italic),
                        color = ChampagneAccent,
                        modifier = Modifier.padding(14.dp)
                    )
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outline)

                // Practical trading discipline reminder (clearly separated, user-editable)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "PRACTICAL REMINDER",
                        style = MaterialTheme.typography.labelMedium,
                        color = LavenderAccent
                    )
                    Text(
                        text = settings.practicalReminderText.ifBlank { SettingsEntity.DEFAULT_PRACTICAL_REMINDER },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // User personal principles if added
                val principles = settings.personalPrinciples()
                if (principles.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "PERSONAL PRINCIPLES",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        principles.forEach { p ->
                            Text(
                                text = "• ${p.text}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(SelectedAccentGradientBrush)
                ) {
                    Button(
                        onClick = {
                            doHaptic()
                            onDismiss()
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.Transparent,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("discipline_begin_button")
                    ) {
                        Text(
                            "Begin with discipline",
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}
