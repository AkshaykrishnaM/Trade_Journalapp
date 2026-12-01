package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.CycleEntity
import com.example.data.local.JournalEntryEntity
import com.example.data.local.OpportunityEntity
import com.example.data.local.ReferenceItemEntity
import com.example.data.local.ResearchExperimentEntity
import com.example.data.local.SetupModelEntity
import com.example.data.local.TradeEntity
import com.example.data.local.VoiceNoteEntity
import com.example.domain.FinanceUtils
import com.example.ui.theme.LavenderAccent
import com.example.ui.theme.LossRed
import com.example.ui.theme.ProfitGreen
import com.example.ui.theme.SignalBlue
import com.example.ui.theme.VioletPrimary
import com.example.ui.theme.WarningAmber

sealed interface GlobalSearchResult {
    val badge: String
    val badgeColor: Color
    val title: String
    val subtitle: String

    data class TradeHit(val trade: TradeEntity, override val title: String, override val subtitle: String) : GlobalSearchResult {
        override val badge = trade.tradeMode
        override val badgeColor = when (trade.outcome) {
            TradeEntity.OUTCOME_WIN -> ProfitGreen
            TradeEntity.OUTCOME_LOSS -> LossRed
            else -> SignalBlue
        }
    }

    data class SetupHit(val setup: SetupModelEntity) : GlobalSearchResult {
        override val badge = "PLAYBOOK"
        override val badgeColor = VioletPrimary
        override val title = setup.title
        override val subtitle = "${setup.status} · v${setup.currentVersion} · ${setup.marketContext.ifBlank { setup.description }}".trim()
    }

    data class ReferenceHit(val item: ReferenceItemEntity) : GlobalSearchResult {
        override val badge = item.type
        override val badgeColor = SignalBlue
        override val title = item.title
        override val subtitle = "${item.folder} · ${item.caption.ifBlank { item.notes }}".trim()
    }

    data class ExperimentHit(val exp: ResearchExperimentEntity) : GlobalSearchResult {
        override val badge = "LAB"
        override val badgeColor = LavenderAccent
        override val title = exp.title
        override val subtitle = "${exp.status} · ${exp.hypothesis}"
    }

    data class OpportunityHit(val opp: OpportunityEntity) : GlobalSearchResult {
        override val badge = "STUDY"
        override val badgeColor = WarningAmber
        override val title = "${opp.instrument.ifBlank { "Study" }} · ${opp.setupName.ifBlank { opp.classification }}"
        override val subtitle = "${opp.historicalDateIso} · ${opp.reasoning}"
    }

    data class JournalHit(val entry: JournalEntryEntity) : GlobalSearchResult {
        override val badge = "JOURNAL"
        override val badgeColor = LavenderAccent
        override val title = entry.title
        override val subtitle = "${entry.dateIso} · ${entry.folder} · ${entry.body}"
    }

    data class VoiceHit(val note: VoiceNoteEntity) : GlobalSearchResult {
        override val badge = "VOICE"
        override val badgeColor = SignalBlue
        override val title = note.title
        override val subtitle = note.dateIso
    }

    data class CycleHit(val cycle: CycleEntity) : GlobalSearchResult {
        override val badge = "CYCLE"
        override val badgeColor = VioletPrimary
        override val title = "Cycle #${cycle.cycleNumber} (${cycle.status})"
        override val subtitle = "${cycle.datasetName} · ${cycle.strategyName.ifBlank { cycle.trainingObjective }}"
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun GlobalSearchSheet(
    trades: List<TradeEntity>,
    setups: List<SetupModelEntity>,
    references: List<ReferenceItemEntity>,
    experiments: List<ResearchExperimentEntity>,
    opportunities: List<OpportunityEntity>,
    journals: List<JournalEntryEntity>,
    voiceNotes: List<VoiceNoteEntity>,
    cycles: List<CycleEntity>,
    onSelectResult: (GlobalSearchResult) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var query by remember { mutableStateOf("") }
    var scopeFilter by remember { mutableStateOf("ALL") }

    val results = remember(query, scopeFilter, trades, setups, references, experiments, opportunities, journals, voiceNotes, cycles) {
        val q = query.trim().lowercase()
        val list = mutableListOf<GlobalSearchResult>()
        if (scopeFilter == "ALL" || scopeFilter == "TRADES") {
            trades.filter {
                q.isEmpty() || listOf(it.instrument, it.setupName, it.notes, it.lesson, it.mistakeTags.joinToString(" "), it.historicalDateIso)
                    .any { f -> f.lowercase().contains(q) }
            }.take(20).forEach { t ->
                val rStr = t.rMultiple?.let { FinanceUtils.formatRMultiple(it) } ?: t.outcome
                list.add(
                    GlobalSearchResult.TradeHit(
                        trade = t,
                        title = "${t.instrument.ifBlank { "Trade" }} · ${t.setupName.ifBlank { t.direction }} · $rStr",
                        subtitle = "${t.historicalDateIso} · ${t.notes.ifBlank { t.reviewStatus }}"
                    )
                )
            }
        }
        if (scopeFilter == "ALL" || scopeFilter == "PLAYBOOK") {
            setups.filter {
                q.isEmpty() || listOf(it.title, it.description, it.marketContext, it.tags.joinToString(" "), it.notes)
                    .any { f -> f.lowercase().contains(q) }
            }.forEach { list.add(GlobalSearchResult.SetupHit(it)) }
        }
        if (scopeFilter == "ALL" || scopeFilter == "REFERENCES") {
            references.filter {
                q.isEmpty() || listOf(it.title, it.folder, it.caption, it.notes, it.tags.joinToString(" "))
                    .any { f -> f.lowercase().contains(q) }
            }.forEach { list.add(GlobalSearchResult.ReferenceHit(it)) }
        }
        if (scopeFilter == "ALL" || scopeFilter == "LAB") {
            experiments.filter {
                q.isEmpty() || listOf(it.title, it.hypothesis, it.observations, it.conclusion)
                    .any { f -> f.lowercase().contains(q) }
            }.forEach { list.add(GlobalSearchResult.ExperimentHit(it)) }
        }
        if (scopeFilter == "ALL" || scopeFilter == "OPPS") {
            opportunities.filter {
                q.isEmpty() || listOf(it.instrument, it.setupName, it.reasoning, it.classification)
                    .any { f -> f.lowercase().contains(q) }
            }.forEach { list.add(GlobalSearchResult.OpportunityHit(it)) }
        }
        if (scopeFilter == "ALL" || scopeFilter == "JOURNAL") {
            journals.filter {
                q.isEmpty() || listOf(it.title, it.body, it.folder, it.category, it.tags.joinToString(" "))
                    .any { f -> f.lowercase().contains(q) }
            }.forEach { list.add(GlobalSearchResult.JournalHit(it)) }
            voiceNotes.filter {
                q.isEmpty() || it.title.lowercase().contains(q)
            }.forEach { list.add(GlobalSearchResult.VoiceHit(it)) }
        }
        if (scopeFilter == "ALL" || scopeFilter == "CYCLES") {
            cycles.filter {
                q.isEmpty() || listOf(it.datasetName, it.strategyName, it.trainingObjective, it.notes, "#${it.cycleNumber}")
                    .any { f -> f.lowercase().contains(q) }
            }.forEach { list.add(GlobalSearchResult.CycleHit(it)) }
        }
        list.take(60)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 380.dp, max = 640.dp)
                .padding(horizontal = 16.dp)
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Search Workspace", style = MaterialTheme.typography.titleLarge)
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "Close search")
                }
            }

            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search trades, setups, references, experiments, notes...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Default.Close, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("global_search_input")
            )

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(
                    "ALL" to "All",
                    "TRADES" to "Trades",
                    "PLAYBOOK" to "Playbook",
                    "REFERENCES" to "References",
                    "LAB" to "Lab",
                    "OPPS" to "Studies",
                    "JOURNAL" to "Journal",
                    "CYCLES" to "Cycles"
                ).forEach { (key, label) ->
                    val selected = scopeFilter == key
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { scopeFilter = key },
                        shape = RoundedCornerShape(8.dp),
                        color = if (selected) VioletPrimary.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, if (selected) VioletPrimary else MaterialTheme.colorScheme.outline)
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selected) VioletPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            if (results.isEmpty()) {
                EmptyStatePanel(
                    icon = Icons.Default.Search,
                    title = "No matching records",
                    subtitle = if (query.isBlank()) "Your workspace is empty. Capture trades, define setups, or add notes." else "Try another keyword or clear module filter."
                )
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 12.dp)
                ) {
                    items(results) { item ->
                        TerminalCard(
                            modifier = Modifier.fillMaxWidth(),
                            onClick = { onSelectResult(item) }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                StatusPill(
                                    text = item.badge,
                                    textColor = item.badgeColor,
                                    backgroundColor = item.badgeColor.copy(alpha = 0.14f)
                                )
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = item.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = item.subtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
