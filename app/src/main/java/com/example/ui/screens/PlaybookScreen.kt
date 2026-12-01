package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.BacktestApplication
import com.example.data.local.JsonListCodec
import com.example.data.local.ReferenceItemEntity
import com.example.data.local.SettingsEntity
import com.example.data.local.SetupModelEntity
import com.example.data.local.SetupVersionEntity
import com.example.data.local.TradeEntity
import com.example.data.local.workspaceEntityJson
import com.example.domain.AnalyticsEngine
import com.example.domain.FinanceUtils
import com.example.domain.IstDateUtils
import com.example.media.MediaStoreHelper
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.MetricCell
import com.example.ui.components.ModeScopeBar
import com.example.ui.components.ShadcnAccordionCard
import com.example.ui.components.StatusPill
import com.example.ui.components.TerminalCard
import com.example.ui.components.rColor
import com.example.ui.theme.LavenderAccent
import com.example.ui.theme.LossRed
import com.example.ui.theme.MonoSmallStyle
import com.example.ui.theme.ProfitGreen
import com.example.ui.theme.SignalBlue
import com.example.ui.theme.VioletPrimary
import com.example.ui.theme.WarningAmber
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun PlaybookScreen(
    settings: SettingsEntity,
    setupModels: List<SetupModelEntity>,
    trades: List<TradeEntity>,
    references: List<ReferenceItemEntity>,
    mediaStoreHelper: MediaStoreHelper,
    initialInspectSetupId: Long? = null,
    onConsumeInspectSetupId: () -> Unit = {},
    onLoadVersions: suspend (Long) -> List<SetupVersionEntity>,
    onSaveSetup: (SetupModelEntity, String) -> Unit,
    onCloneSetup: (SetupModelEntity) -> Unit,
    onTogglePin: (SetupModelEntity) -> Unit,
    onToggleFav: (SetupModelEntity) -> Unit,
    onDeleteSetup: (SetupModelEntity) -> Unit,
    onUseSetupInTrade: (SetupModelEntity) -> Unit,
    onOpenImageAnnotator: (List<String>, Int) -> Unit,
    onImportImage: suspend (Uri) -> String?
) {
    var search by remember { mutableStateOf("") }
    var statusFilter by remember { mutableStateOf("ALL") }
    var sortBy by remember { mutableStateOf("PINNED_RECENT") }
    var statsScope by remember { mutableStateOf("ALL") }

    var editingSetup by remember { mutableStateOf<SetupModelEntity?>(null) }
    var showEditor by remember { mutableStateOf(false) }
    var inspectingSetup by remember { mutableStateOf<SetupModelEntity?>(null) }
    var checklistSetup by remember { mutableStateOf<SetupModelEntity?>(null) }

    LaunchedEffect(initialInspectSetupId, setupModels) {
        if (initialInspectSetupId != null) {
            setupModels.firstOrNull { it.id == initialInspectSetupId }?.let { inspectingSetup = it }
            onConsumeInspectSetupId()
        }
    }

    val setupStatsById = remember(trades, statsScope) {
        val scoped = if (statsScope == "ALL") trades else trades.filter { it.tradeMode == statsScope }
        AnalyticsEngine.computeSetupStats(scoped).associateBy { it.setupId }
    }

    val filteredSetups = remember(setupModels, search, statusFilter, sortBy, setupStatsById) {
        val q = search.trim().lowercase()
        setupModels.filter { s ->
            val matchStatus = when (statusFilter) {
                "ALL" -> s.status != SetupModelEntity.STATUS_ARCHIVED
                "PINNED" -> s.isPinned
                else -> s.status.equals(statusFilter, ignoreCase = true)
            }
            val matchQuery = q.isEmpty() || listOf(
                s.title, s.description, s.marketContext, s.tags.joinToString(" "), s.instruments.joinToString(" ")
            ).any { it.lowercase().contains(q) }
            matchStatus && matchQuery
        }.let { list ->
            when (sortBy) {
                "TITLE" -> list.sortedBy { it.title.lowercase() }
                "AVG_R" -> list.sortedByDescending { setupStatsById[it.id]?.avgR ?: Double.NEGATIVE_INFINITY }
                "SAMPLE" -> list.sortedByDescending { setupStatsById[it.id]?.tradeCount ?: 0 }
                else -> list.sortedWith(
                    compareByDescending<SetupModelEntity> { it.isPinned }
                        .thenByDescending { it.isFavourite }
                        .thenByDescending { it.updatedAtMs }
                )
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 920.dp)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Playbook", style = MaterialTheme.typography.headlineMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("${setupModels.size} visual setup model(s) · live win rate & R expectancy", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Button(
                onClick = { editingSetup = null; showEditor = true },
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = VioletPrimary),
                modifier = Modifier.testTag("playbook_new_setup_btn")
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("New Setup", maxLines = 1)
            }
        }

        OutlinedTextField(
            value = search,
            onValueChange = { search = it },
            placeholder = { Text("Search setups, context, tags...") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            trailingIcon = {
                if (search.isNotEmpty()) {
                    IconButton(onClick = { search = "" }) { Icon(Icons.Default.Close, contentDescription = "Clear") }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.fillMaxWidth()
        )

        Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(
                "ALL" to "Active All",
                "PINNED" to "Pinned",
                SetupModelEntity.STATUS_RESEARCH to "Research",
                SetupModelEntity.STATUS_TESTING to "Testing",
                SetupModelEntity.STATUS_ACTIVE to "Live Active",
                SetupModelEntity.STATUS_ARCHIVED to "Archived"
            ).forEach { (k, lbl) ->
                val sel = statusFilter == k
                Surface(
                    modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable { statusFilter = k },
                    shape = RoundedCornerShape(8.dp),
                    color = if (sel) VioletPrimary.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, if (sel) VioletPrimary else MaterialTheme.colorScheme.outline)
                ) { Text(lbl, style = MaterialTheme.typography.labelMedium, color = if (sel) LavenderAccent else MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) }
            }
        }

        ModeScopeBar(
            selectedScope = statsScope,
            onSelectScope = { statsScope = it },
            includeAll = true
        )

        if (filteredSetups.isEmpty()) {
            EmptyStatePanel(
                icon = Icons.Default.MenuBook,
                title = "No setups yet",
                subtitle = "No setups yet. Define a setup to build your playbook.",
                actionLabel = "Define Setup",
                onAction = { editingSetup = null; showEditor = true }
            )
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 84.dp)
            ) {
                items(filteredSetups, key = { it.id }) { setup ->
                    val stat = setupStatsById[setup.id]
                    val statusColor = when (setup.status) {
                        SetupModelEntity.STATUS_ACTIVE -> ProfitGreen
                        SetupModelEntity.STATUS_TESTING -> SignalBlue
                        SetupModelEntity.STATUS_ARCHIVED -> WarningAmber
                        else -> LavenderAccent
                    }
                    // Gather example charts from setup or linked trades for EdgeBook visual card look
                    val visualChartPaths = remember(setup, trades) {
                        (setup.idealExamplePaths + trades.filter { it.setupId == setup.id }.flatMap { it.screenshotPaths })
                            .distinct()
                            .take(3)
                    }

                    TerminalCard(onClick = { inspectingSetup = setup }) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                StatusPill(setup.status, statusColor, statusColor.copy(alpha = 0.14f))
                                StatusPill("v${setup.currentVersion}", SignalBlue, SignalBlue.copy(alpha = 0.14f))
                            }
                            Row {
                                IconButton(onClick = { onTogglePin(setup) }, modifier = Modifier.size(34.dp)) {
                                    Icon(
                                        if (setup.isPinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                                        contentDescription = "Pin setup",
                                        tint = if (setup.isPinned) VioletPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                IconButton(onClick = { onToggleFav(setup) }, modifier = Modifier.size(34.dp)) {
                                    Icon(
                                        if (setup.isFavourite) Icons.Filled.Star else Icons.Outlined.StarOutline,
                                        contentDescription = "Favourite setup",
                                        tint = if (setup.isFavourite) WarningAmber else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(6.dp))
                        Text(setup.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        if (setup.marketContext.isNotBlank() || setup.description.isNotBlank()) {
                            Text(
                                setup.marketContext.ifBlank { setup.description },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        // EdgeBook Visual Example Chart Strip (if setup or trades have charts)
                        if (visualChartPaths.isNotEmpty()) {
                            Spacer(Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                visualChartPaths.forEachIndexed { idx, path ->
                                    val f = remember(path) { mediaStoreHelper.resolveThumbnailOrOriginal(path) }
                                    AsyncImage(
                                        model = f,
                                        contentDescription = "${setup.title} chart example ${idx + 1}",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(82.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(MaterialTheme.colorScheme.surfaceVariant)
                                            .clickable { onOpenImageAnnotator(visualChartPaths, idx) }
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(10.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            MetricCell("Trades", stat?.tradeCount?.toString() ?: "0", Modifier.weight(1f))
                            MetricCell("Win Rate", FinanceUtils.formatPercent(stat?.winRate), Modifier.weight(1f), SignalBlue)
                            MetricCell("Avg R", FinanceUtils.formatRMultiple(stat?.avgR), Modifier.weight(1f), rColor(stat?.avgR))
                        }

                        if (setup.tags.isNotEmpty()) {
                            Spacer(Modifier.height(8.dp))
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                setup.tags.take(4).forEach { tag ->
                                    StatusPill(tag, LavenderAccent, LavenderAccent.copy(alpha = 0.12f))
                                }
                            }
                        }

                        Spacer(Modifier.height(8.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                            TextButton(onClick = { checklistSetup = setup }) {
                                Icon(Icons.Default.Checklist, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Checklist")
                            }
                            TextButton(onClick = { onUseSetupInTrade(setup) }) {
                                Text("Log Trade", fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
        }
    }

    // Detail Sheet
    inspectingSetup?.let { setup ->
        SetupDetailSheet(
            setup = setup,
            trades = trades.filter { it.setupId == setup.id },
            references = references,
            mediaStoreHelper = mediaStoreHelper,
            onLoadVersions = { onLoadVersions(setup.id) },
            onRestoreVersion = { restored ->
                inspectingSetup = null
                editingSetup = restored.copy(id = setup.id, currentVersion = setup.currentVersion)
                showEditor = true
            },
            onEdit = {
                inspectingSetup = null
                editingSetup = setup
                showEditor = true
            },
            onClone = {
                inspectingSetup = null
                onCloneSetup(setup)
            },
            onDelete = {
                inspectingSetup = null
                onDeleteSetup(setup)
            },
            onUseInTrade = {
                inspectingSetup = null
                onUseSetupInTrade(setup)
            },
            onOpenImages = onOpenImageAnnotator,
            onDismiss = { inspectingSetup = null }
        )
    }

    // Fast Read-Only Execution Checklist Overlay
    checklistSetup?.let { setup ->
        AlertDialog(
            onDismissRequest = { checklistSetup = null },
            title = { Text("${setup.title} · Checklist") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (setup.requiredConditions.isNotEmpty()) {
                        Text("REQUIRED CONDITIONS", style = MaterialTheme.typography.labelSmall, color = ProfitGreen)
                        setup.requiredConditions.forEach { c -> Text("• $c", style = MaterialTheme.typography.bodySmall) }
                    }
                    if (setup.checklistItems.isNotEmpty()) {
                        Text("EXECUTION CHECKLIST", style = MaterialTheme.typography.labelSmall, color = LavenderAccent)
                        setup.checklistItems.forEach { c -> Text("[ ] $c", style = MaterialTheme.typography.bodySmall) }
                    }
                    if (setup.avoidConditions.isNotEmpty()) {
                        Text("AVOID / INVALIDATION", style = MaterialTheme.typography.labelSmall, color = LossRed)
                        setup.avoidConditions.forEach { c -> Text("× $c", style = MaterialTheme.typography.bodySmall) }
                    }
                    if (setup.requiredConditions.isEmpty() && setup.checklistItems.isEmpty() && setup.avoidConditions.isEmpty()) {
                        Text("No checklist lines defined yet. Edit this setup to add pre-entry conditions.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val s = setup
                    checklistSetup = null
                    onUseSetupInTrade(s)
                }) { Text("Capture Trade") }
            },
            dismissButton = { TextButton(onClick = { checklistSetup = null }) { Text("Close") } }
        )
    }

    if (showEditor) {
        SetupEditorSheet(
            initial = editingSetup,
            mediaStoreHelper = mediaStoreHelper,
            onImportImage = onImportImage,
            onSave = { model, summary ->
                onSaveSetup(model, summary)
                showEditor = false
            },
            onDismiss = { showEditor = false }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun SetupDetailSheet(
    setup: SetupModelEntity,
    trades: List<TradeEntity>,
    references: List<ReferenceItemEntity>,
    mediaStoreHelper: MediaStoreHelper,
    onLoadVersions: suspend () -> List<SetupVersionEntity>,
    onRestoreVersion: (SetupModelEntity) -> Unit,
    onEdit: () -> Unit,
    onClone: () -> Unit,
    onDelete: () -> Unit,
    onUseInTrade: () -> Unit,
    onOpenImages: (List<String>, Int) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var scopeTab by remember { mutableStateOf("ALL") }
    var versions by remember(setup.id, setup.currentVersion) { mutableStateOf<List<SetupVersionEntity>>(emptyList()) }
    var showVersions by remember { mutableStateOf(false) }

    LaunchedEffect(setup.id, setup.currentVersion) {
        versions = onLoadVersions()
    }

    val scopedTrades = remember(trades, scopeTab) {
        if (scopeTab == "ALL") trades else trades.filter { it.tradeMode == scopeTab }
    }
    val stat = remember(scopedTrades) { AnalyticsEngine.computeSetupStats(scopedTrades).firstOrNull() }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, containerColor = MaterialTheme.colorScheme.surface) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 640.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("${setup.title} · v${setup.currentVersion}", style = MaterialTheme.typography.titleLarge)
                    Text(setup.status, style = MaterialTheme.typography.bodySmall, color = LavenderAccent)
                }
                IconButton(onClick = { showVersions = !showVersions }) {
                    Icon(Icons.Default.History, contentDescription = "Version history", tint = SignalBlue)
                }
                IconButton(onClick = onDismiss) { Icon(Icons.Default.Close, contentDescription = "Close") }
            }

            if (showVersions) {
                TerminalCard {
                    Text("Version History (${versions.size})", style = MaterialTheme.typography.titleSmall)
                    Spacer(Modifier.height(6.dp))
                    versions.forEach { v ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("v${v.versionNumber}: ${v.changeSummary}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                                Text(IstDateUtils.formatTimestampIst(v.createdAtMs, "dd MMM yyyy HH:mm"), style = MonoSmallStyle, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            TextButton(onClick = {
                                runCatching {
                                    val snap = workspaceEntityJson.decodeFromString<SetupModelEntity>(v.snapshotJson)
                                    onRestoreVersion(snap)
                                }
                            }) { Text("Load") }
                        }
                    }
                }
            }

            ModeScopeBar(selectedScope = scopeTab, onSelectScope = { scopeTab = it }, includeAll = true)

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MetricCell("Sample (n)", "${stat?.tradeCount ?: 0}", Modifier.weight(1f))
                MetricCell("Win Rate", FinanceUtils.formatPercent(stat?.winRate), Modifier.weight(1f), SignalBlue)
                MetricCell("Total R", FinanceUtils.formatRMultiple(stat?.totalR), Modifier.weight(1f), rColor(stat?.totalR))
                MetricCell("Avg R", FinanceUtils.formatRMultiple(stat?.avgR), Modifier.weight(1f), rColor(stat?.avgR))
            }
            if (stat?.lowSampleWarning == true) {
                Text("Small sample (n < 10 closed trades) — treat win rate and R edge cautiously.", style = MaterialTheme.typography.bodySmall, color = WarningAmber)
            }

            if (setup.description.isNotBlank() || setup.marketContext.isNotBlank()) {
                TerminalCard {
                    if (setup.marketContext.isNotBlank()) {
                        Text("Market Context: ${setup.marketContext}", style = MaterialTheme.typography.bodyMedium)
                    }
                    if (setup.description.isNotBlank()) {
                        Spacer(Modifier.height(4.dp))
                        Text(setup.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            listOf(
                "Required Conditions" to setup.requiredConditions,
                "Optional Confirmations" to setup.optionalConfirmations,
                "Avoid Conditions" to setup.avoidConditions,
                "Execution Checklist" to setup.checklistItems
            ).forEach { (heading, itemsList) ->
                if (itemsList.isNotEmpty()) {
                    TerminalCard {
                        Text(heading, style = MaterialTheme.typography.labelMedium, color = LavenderAccent)
                        Spacer(Modifier.height(4.dp))
                        itemsList.forEach { line -> Text("• $line", style = MaterialTheme.typography.bodySmall) }
                    }
                }
            }

            if (setup.entryLogic.isNotBlank() || setup.invalidationLogic.isNotBlank() || setup.riskTargetLogic.isNotBlank()) {
                TerminalCard {
                    if (setup.entryLogic.isNotBlank()) Text("Entry: ${setup.entryLogic}", style = MaterialTheme.typography.bodySmall)
                    if (setup.invalidationLogic.isNotBlank()) Text("Invalidation: ${setup.invalidationLogic}", style = MaterialTheme.typography.bodySmall)
                    if (setup.riskTargetLogic.isNotBlank()) Text("Risk & Targets: ${setup.riskTargetLogic}", style = MaterialTheme.typography.bodySmall)
                }
            }

            if (setup.idealExamplePaths.isNotEmpty() || setup.failedExamplePaths.isNotEmpty()) {
                Text("Examples", style = MaterialTheme.typography.labelMedium, color = LavenderAccent)
                val allExamples = setup.idealExamplePaths + setup.failedExamplePaths
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    itemsIndexed(allExamples) { idx, path ->
                        val f = remember(path) { mediaStoreHelper.resolveThumbnailOrOriginal(path) }
                        AsyncImage(
                            model = f,
                            contentDescription = "Setup example ${idx + 1}",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.size(96.dp).clip(RoundedCornerShape(10.dp)).clickable { onOpenImages(allExamples, idx) }
                        )
                    }
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onClone, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Clone")
                }
                OutlinedButton(onClick = onDelete, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Default.Delete, contentDescription = null, tint = LossRed, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Delete", color = LossRed)
                }
                Button(onClick = onEdit, colors = ButtonDefaults.buttonColors(containerColor = VioletPrimary), modifier = Modifier.weight(1f)) {
                    Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Edit")
                }
            }
            Button(
                onClick = onUseInTrade,
                colors = ButtonDefaults.buttonColors(containerColor = ProfitGreen),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Capture Trade With This Setup", color = androidx.compose.ui.graphics.Color.Black, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun SetupEditorSheet(
    initial: SetupModelEntity?,
    mediaStoreHelper: MediaStoreHelper,
    onImportImage: suspend (Uri) -> String?,
    onSave: (SetupModelEntity, String) -> Unit,
    onDismiss: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var title by remember(initial) { mutableStateOf(initial?.title ?: "") }
    var status by remember(initial) { mutableStateOf(initial?.status ?: SetupModelEntity.STATUS_ACTIVE) }
    var marketContext by remember(initial) { mutableStateOf(initial?.marketContext ?: "") }
    var description by remember(initial) { mutableStateOf(initial?.description ?: "") }
    var instrumentsText by remember(initial) { mutableStateOf(initial?.instruments?.joinToString(", ") ?: "") }
    var timeframesText by remember(initial) { mutableStateOf(initial?.timeframes?.joinToString(", ") ?: "") }
    var requiredText by remember(initial) { mutableStateOf(initial?.requiredConditions?.joinToString("\n") ?: "") }
    var confirmText by remember(initial) { mutableStateOf(initial?.optionalConfirmations?.joinToString("\n") ?: "") }
    var avoidText by remember(initial) { mutableStateOf(initial?.avoidConditions?.joinToString("\n") ?: "") }
    var checklistText by remember(initial) { mutableStateOf(initial?.checklistItems?.joinToString("\n") ?: "") }
    var entryLogic by remember(initial) { mutableStateOf(initial?.entryLogic ?: "") }
    var invalidationLogic by remember(initial) { mutableStateOf(initial?.invalidationLogic ?: "") }
    var riskTargetLogic by remember(initial) { mutableStateOf(initial?.riskTargetLogic ?: "") }
    var tagsText by remember(initial) { mutableStateOf(initial?.tags?.joinToString(", ") ?: "") }
    var changeSummary by remember { mutableStateOf("") }
    var idealShots by remember(initial) { mutableStateOf(initial?.idealExamplePaths ?: emptyList()) }
    var failedShots by remember(initial) { mutableStateOf(initial?.failedExamplePaths ?: emptyList()) }
    var pickingIdeal by remember { mutableStateOf(true) }
    var expandAdvancedRules by remember { mutableStateOf(false) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(6)) { uris ->
        if (uris.isNotEmpty()) {
            scope.launch {
                val paths = uris.mapNotNull { onImportImage(it) }
                if (pickingIdeal) idealShots = (idealShots + paths).distinct()
                else failedShots = (failedShots + paths).distinct()
            }
        }
    }

    fun splitLines(s: String): List<String> = s.lines().map { it.trim() }.filter { it.isNotEmpty() }
    fun splitComma(s: String): List<String> = s.split(",").map { it.trim() }.filter { it.isNotEmpty() }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, containerColor = MaterialTheme.colorScheme.surface) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text(if (initial == null) "New Playbook Setup" else "Edit ${initial.title}", style = MaterialTheme.typography.titleLarge)
                    Text("Name your setup, drop example charts & optionally add rules", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                IconButton(onClick = onDismiss) { Icon(Icons.Default.Close, contentDescription = "Close") }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outline)
            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .heightIn(max = 540.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Setup Name * (e.g. Opening Range Breakout)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("setup_title_input")
                )

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(SetupModelEntity.STATUS_ACTIVE, SetupModelEntity.STATUS_TESTING, SetupModelEntity.STATUS_RESEARCH, SetupModelEntity.STATUS_ARCHIVED).forEach { st ->
                        val sel = status == st
                        Surface(
                            modifier = Modifier.weight(1f).clip(RoundedCornerShape(8.dp)).clickable { status = st },
                            shape = RoundedCornerShape(8.dp),
                            color = if (sel) VioletPrimary.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, if (sel) VioletPrimary else MaterialTheme.colorScheme.outline)
                        ) { Box(modifier = Modifier.padding(vertical = 8.dp), contentAlignment = Alignment.Center) { Text(st, style = MaterialTheme.typography.labelSmall) } }
                    }
                }

                // Visual Chart Examples Dropzone right at the top (EdgeBook style)
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    border = BorderStroke(1.dp, VioletPrimary.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Visual Chart Examples", style = MaterialTheme.typography.labelMedium, color = LavenderAccent)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = {
                                pickingIdeal = true
                                BacktestApplication.suppressNextForegroundTrigger()
                                picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(10.dp)) {
                                Icon(Icons.Outlined.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Ideal Charts (${idealShots.size})", maxLines = 1)
                            }
                            OutlinedButton(onClick = {
                                pickingIdeal = false
                                BacktestApplication.suppressNextForegroundTrigger()
                                picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(10.dp)) {
                                Text("Failed Charts (${failedShots.size})", maxLines = 1)
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = marketContext,
                    onValueChange = { marketContext = it },
                    label = { Text("Market Context / Core Thesis") },
                    placeholder = { Text("When does this edge appear? What is the key trigger?") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = checklistText,
                    onValueChange = { checklistText = it },
                    label = { Text("Quick Execution Checklist (one per line)") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )

                // Radix/shadcn Collapsible Drawer for Detailed Rules & Conditions
                ShadcnAccordionCard(
                    title = "Detailed Conditions, Triggers & Tags",
                    subtitle = "Optional entry/stop/target rules, invalidations & timeframes",
                    icon = Icons.Outlined.Tune,
                    expanded = expandAdvancedRules,
                    onToggle = { expandAdvancedRules = !expandAdvancedRules },
                    accentColor = SignalBlue,
                    badgeText = "Optional"
                ) {
                    OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Detailed Overview") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = instrumentsText, onValueChange = { instrumentsText = it }, label = { Text("Instruments (,)") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = timeframesText, onValueChange = { timeframesText = it }, label = { Text("Timeframes (,)") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    OutlinedTextField(value = requiredText, onValueChange = { requiredText = it }, label = { Text("Required Conditions (one per line)") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = confirmText, onValueChange = { confirmText = it }, label = { Text("Optional Confirmations (one per line)") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = avoidText, onValueChange = { avoidText = it }, label = { Text("Avoid / No-Trade Conditions") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = entryLogic, onValueChange = { entryLogic = it }, label = { Text("Entry Trigger Logic") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = invalidationLogic, onValueChange = { invalidationLogic = it }, label = { Text("Stop / Invalidation Logic") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = riskTargetLogic, onValueChange = { riskTargetLogic = it }, label = { Text("Target / Exit Management") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = tagsText, onValueChange = { tagsText = it }, label = { Text("Tags (,)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    if (initial != null) {
                        OutlinedTextField(value = changeSummary, onValueChange = { changeSummary = it }, label = { Text("Version Change Note (for v${initial.currentVersion + 1})") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    }
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outline)
            Row(modifier = Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f), shape = RoundedCornerShape(10.dp)) { Text("Cancel") }
                Button(
                    onClick = {
                        if (title.isBlank()) return@Button
                        val entity = SetupModelEntity(
                            id = initial?.id ?: 0L,
                            uuid = initial?.uuid ?: java.util.UUID.randomUUID().toString(),
                            title = title.trim(),
                            description = description.trim(),
                            marketContext = marketContext.trim(),
                            instrumentsJson = JsonListCodec.encodeStringList(splitComma(instrumentsText)),
                            timeframesJson = JsonListCodec.encodeStringList(splitComma(timeframesText)),
                            requiredConditionsJson = JsonListCodec.encodeStringList(splitLines(requiredText)),
                            optionalConfirmationsJson = JsonListCodec.encodeStringList(splitLines(confirmText)),
                            avoidConditionsJson = JsonListCodec.encodeStringList(splitLines(avoidText)),
                            entryLogic = entryLogic.trim(),
                            invalidationLogic = invalidationLogic.trim(),
                            riskTargetLogic = riskTargetLogic.trim(),
                            checklistJson = JsonListCodec.encodeStringList(splitLines(checklistText)),
                            idealExamplePathsJson = JsonListCodec.encodeStringList(idealShots),
                            failedExamplePathsJson = JsonListCodec.encodeStringList(failedShots),
                            tagsJson = JsonListCodec.encodeStringList(splitComma(tagsText)),
                            status = status,
                            currentVersion = initial?.currentVersion ?: 1,
                            isPinned = initial?.isPinned ?: false,
                            isFavourite = initial?.isFavourite ?: false,
                            createdAtMs = initial?.createdAtMs ?: System.currentTimeMillis()
                        )
                        onSave(entity, changeSummary.trim())
                    },
                    enabled = title.isNotBlank(),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = VioletPrimary),
                    modifier = Modifier.weight(1.3f).testTag("save_setup_btn")
                ) { Text("Save Setup", fontWeight = FontWeight.SemiBold) }
            }
        }
    }
}
