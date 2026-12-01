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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.CheckBoxOutlineBlank
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.BacktestApplication
import com.example.data.local.CycleEntity
import com.example.data.local.JsonListCodec
import com.example.data.local.OpportunityEntity
import com.example.data.local.SavedFilterEntity
import com.example.data.local.SettingsEntity
import com.example.data.local.SetupModelEntity
import com.example.data.local.TradeEntity
import com.example.data.local.workspaceEntityJson
import com.example.domain.AnalyticsEngine
import com.example.domain.DashboardFilter
import com.example.domain.FinanceUtils
import com.example.domain.IstDateUtils
import com.example.media.MediaStoreHelper
import com.example.ui.components.CalendarHeatmapGrid
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.MetricCell
import com.example.ui.components.ModeScopeBar
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.TerminalCard
import com.example.ui.components.pnlColor
import com.example.ui.components.rColor
import com.example.ui.theme.LavenderAccent
import com.example.ui.theme.LossRed
import com.example.ui.theme.MonoMediumStyle
import com.example.ui.theme.MonoSmallStyle
import com.example.ui.theme.ProfitGreen
import com.example.ui.theme.SignalBlue
import com.example.ui.theme.VioletPrimary
import com.example.ui.theme.WarningAmber
import kotlinx.coroutines.launch
import kotlinx.serialization.encodeToString

private enum class TradesViewMode(val label: String) {
    GALLERY("Visual Cards"),
    LIST("Compact List"),
    CALENDAR("Calendar"),
    BOARD("Review Board"),
    STUDIES("Missed / Studies")
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun TradesScreen(
    settings: SettingsEntity,
    cycles: List<CycleEntity>,
    trades: List<TradeEntity>,
    opportunities: List<OpportunityEntity>,
    setupModels: List<SetupModelEntity>,
    savedFilters: List<SavedFilterEntity>,
    mediaStoreHelper: MediaStoreHelper,
    initialFilter: DashboardFilter,
    onAddTrade: (TradeEditorPrefill?) -> Unit,
    onEditTrade: (TradeEntity) -> Unit,
    onDuplicateTrade: (TradeEntity) -> Unit,
    onDeleteTrade: (TradeEntity) -> Unit,
    onBulkUpdateTrades: (List<TradeEntity>, tag: String?, reviewStatus: String?) -> Unit,
    onBulkDeleteTrades: (List<TradeEntity>) -> Unit,
    onSaveOpportunity: (OpportunityEntity) -> Unit,
    onDeleteOpportunity: (OpportunityEntity) -> Unit,
    onSaveSavedFilter: (SavedFilterEntity) -> Unit,
    onDeleteSavedFilter: (SavedFilterEntity) -> Unit,
    onExportTradesCsv: (Uri, List<TradeEntity>) -> Unit,
    onOpenImageAnnotator: (List<String>, Int) -> Unit,
    onImportImage: suspend (Uri) -> String?
) {
    val cycleById = remember(cycles) { cycles.associateBy { it.id } }
    var filter by remember(initialFilter) { mutableStateOf(initialFilter) }
    var searchText by remember { mutableStateOf(initialFilter.searchText ?: "") }
    var viewMode by remember {
        mutableStateOf(
            when (settings.preferredTradeView) {
                SettingsEntity.VIEW_CALENDAR -> TradesViewMode.CALENDAR
                SettingsEntity.VIEW_BOARD -> TradesViewMode.BOARD
                else -> TradesViewMode.GALLERY
            }
        )
    }

    var showFilterSheet by remember { mutableStateOf(false) }
    var showSaveFilterDialog by remember { mutableStateOf(false) }
    var saveFilterName by remember { mutableStateOf("") }

    var multiSelectActive by remember { mutableStateOf(false) }
    var selectedTradeIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var bulkTagDialog by remember { mutableStateOf(false) }
    var bulkReviewDialog by remember { mutableStateOf(false) }

    var inspectingTrade by remember { mutableStateOf<TradeEntity?>(null) }
    var editingOpp by remember { mutableStateOf<OpportunityEntity?>(null) }
    var showOppDialog by remember { mutableStateOf(false) }
    var oppModeFilter by remember { mutableStateOf("ALL") }

    val effectiveFilter = remember(filter, searchText) {
        filter.copy(searchText = searchText.ifBlank { null })
    }
    val filteredTrades = remember(trades, effectiveFilter) {
        AnalyticsEngine.filterTrades(trades, effectiveFilter)
            .sortedWith(compareByDescending<TradeEntity> { it.historicalDateIso }.thenByDescending { it.createdAtMs })
    }
    val filteredOpps = remember(opportunities, filter.tradeMode, oppModeFilter, searchText) {
        val activeScope = filter.tradeMode ?: if (oppModeFilter == "ALL") null else oppModeFilter
        val q = searchText.trim().lowercase()
        opportunities.filter { o ->
            val modeOk = activeScope == null || o.tradeMode == activeScope
            val textOk = q.isEmpty() || listOf(o.instrument, o.setupName, o.reasoning, o.classification, o.historicalDateIso)
                .any { it.lowercase().contains(q) }
            modeOk && textOk
        }.sortedByDescending { it.historicalDateIso }
    }

    val csvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) onExportTradesCsv(uri, filteredTrades)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 920.dp)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Header + Quick Action buttons
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Trades & Execution", style = MaterialTheme.typography.headlineMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    text = if (viewMode == TradesViewMode.STUDIES) "${filteredOpps.size} study item(s) · excluded from P&L"
                    else "${filteredTrades.size} executed trade(s)",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = {
                        BacktestApplication.suppressNextForegroundTrigger()
                        csvLauncher.launch("edgeprinter_trades_${IstDateUtils.todayIstIso()}.csv")
                    }
                ) {
                    Icon(Icons.Default.Download, contentDescription = "Export CSV")
                }
                IconButton(onClick = {
                    if (viewMode == TradesViewMode.STUDIES) {
                        editingOpp = null
                        showOppDialog = true
                    } else {
                        onAddTrade(
                            TradeEditorPrefill(
                                tradeMode = filter.tradeMode ?: settings.defaultTradeMode
                            )
                        )
                    }
                }, modifier = Modifier.testTag("trades_add_btn")) {
                    Icon(Icons.Default.Add, contentDescription = "Add trade or study", tint = VioletPrimary)
                }
            }
        }

        // Scope Selector
        ModeScopeBar(
            selectedScope = filter.tradeMode ?: "ALL",
            onSelectScope = { scope ->
                filter = filter.copy(tradeMode = if (scope == "ALL") null else scope)
            },
            includeAll = true
        )

        // View Switcher (scrollable row cleanly handles 360dp phones)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            TradesViewMode.entries.forEach { vm ->
                val sel = viewMode == vm
                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { viewMode = vm }
                        .testTag("trades_view_${vm.name.lowercase()}"),
                    shape = RoundedCornerShape(10.dp),
                    color = if (sel) VioletPrimary.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, if (sel) VioletPrimary else MaterialTheme.colorScheme.outline)
                ) {
                    Text(
                        text = vm.label,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (sel) VioletPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        maxLines = 1
                    )
                }
            }
        }

        // Search + Filter + Multi-select Controls
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = searchText,
                onValueChange = { searchText = it },
                placeholder = { Text("Search symbol, setup, notes...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchText.isNotEmpty()) {
                        IconButton(onClick = { searchText = "" }) {
                            Icon(Icons.Default.Close, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = { showFilterSheet = true }) {
                Icon(
                    Icons.Default.FilterList,
                    contentDescription = "Filters",
                    tint = if (filter.isActive) VioletPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (viewMode != TradesViewMode.STUDIES && filteredTrades.isNotEmpty()) {
                IconButton(onClick = {
                    multiSelectActive = !multiSelectActive
                    if (!multiSelectActive) selectedTradeIds = emptySet()
                }) {
                    Icon(
                        if (multiSelectActive) Icons.Default.CheckBox else Icons.Default.CheckBoxOutlineBlank,
                        contentDescription = "Bulk select",
                        tint = if (multiSelectActive) VioletPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Saved Filters Strip
        if (savedFilters.isNotEmpty() || filter.isActive) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (filter.isActive) {
                    Surface(
                        modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable { showSaveFilterDialog = true },
                        shape = RoundedCornerShape(8.dp),
                        color = SignalBlue.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, SignalBlue.copy(alpha = 0.45f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Bookmark, contentDescription = null, tint = SignalBlue, modifier = Modifier.size(14.dp))
                            Text("Save View", style = MaterialTheme.typography.labelSmall, color = SignalBlue)
                        }
                    }
                    Surface(
                        modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable {
                            filter = DashboardFilter()
                            searchText = ""
                        },
                        shape = RoundedCornerShape(8.dp),
                        color = LossRed.copy(alpha = 0.14f)
                    ) {
                        Text("Clear Filters", style = MaterialTheme.typography.labelSmall, color = LossRed, modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp))
                    }
                }
                savedFilters.forEach { sf ->
                    Surface(
                        modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable {
                            runCatching {
                                val parsed = workspaceEntityJson.decodeFromString<DashboardFilter>(sf.filterJson)
                                filter = parsed
                                searchText = parsed.searchText ?: ""
                            }
                        },
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 8.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(sf.name, style = MaterialTheme.typography.labelSmall)
                            Icon(
                                Icons.Default.Close,
                                contentDescription = "Delete saved filter",
                                modifier = Modifier.size(14.dp).clickable { onDeleteSavedFilter(sf) }
                            )
                        }
                    }
                }
            }
        }

        // Bulk Action Bar
        if (multiSelectActive && selectedTradeIds.isNotEmpty()) {
            val selectedList = filteredTrades.filter { it.id in selectedTradeIds }
            TerminalCard(borderColor = VioletPrimary) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("${selectedList.size} selected", style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f))
                    TextButton(onClick = { bulkTagDialog = true }) { Text("Tag") }
                    TextButton(onClick = { bulkReviewDialog = true }) { Text("Status") }
                    TextButton(onClick = {
                        onBulkDeleteTrades(selectedList)
                        selectedTradeIds = emptySet()
                        multiSelectActive = false
                    }) { Text("Delete", color = LossRed) }
                }
            }
        }

        // Main View Content
        when (viewMode) {
            TradesViewMode.LIST -> {
                if (filteredTrades.isEmpty()) {
                    EmptyStatePanel(
                        icon = Icons.Default.ShowChart,
                        title = "No trades logged yet",
                        subtitle = "Log your first Live, Paper, or Backtest trade in seconds — R-only or detailed.",
                        actionLabel = "Capture Trade",
                        onAction = { onAddTrade(TradeEditorPrefill(tradeMode = filter.tradeMode ?: settings.defaultTradeMode)) }
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(bottom = 84.dp)
                    ) {
                        items(filteredTrades, key = { it.id }) { trade ->
                            TradeCompactCard(
                                trade = trade,
                                currencyCode = settings.currencyCode,
                                cycleNumber = trade.cycleId?.let { cycleById[it]?.cycleNumber },
                                multiSelectActive = multiSelectActive,
                                isSelected = trade.id in selectedTradeIds,
                                mediaStoreHelper = mediaStoreHelper,
                                onToggleSelect = {
                                    selectedTradeIds = if (trade.id in selectedTradeIds) selectedTradeIds - trade.id else selectedTradeIds + trade.id
                                },
                                onClick = {
                                    if (multiSelectActive) {
                                        selectedTradeIds = if (trade.id in selectedTradeIds) selectedTradeIds - trade.id else selectedTradeIds + trade.id
                                    } else {
                                        inspectingTrade = trade
                                    }
                                },
                                onOpenImages = { paths, idx -> onOpenImageAnnotator(paths, idx) }
                            )
                        }
                    }
                }
            }

            TradesViewMode.GALLERY -> {
                if (filteredTrades.isEmpty()) {
                    EmptyStatePanel(
                        icon = Icons.Default.Image,
                        title = "No trades in gallery",
                        subtitle = "Attach real chart screenshots when logging trades, or inspect concise trade cards here.",
                        actionLabel = "Capture Trade",
                        onAction = { onAddTrade(TradeEditorPrefill(tradeMode = filter.tradeMode ?: settings.defaultTradeMode)) }
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 84.dp)
                    ) {
                        items(filteredTrades, key = { it.id }) { trade ->
                            TradeGalleryCard(
                                trade = trade,
                                currencyCode = settings.currencyCode,
                                mediaStoreHelper = mediaStoreHelper,
                                onClick = { inspectingTrade = trade },
                                onOpenImages = { idx -> onOpenImageAnnotator(trade.screenshotPaths, idx) }
                            )
                        }
                    }
                }
            }

            TradesViewMode.CALENDAR -> {
                var useLogged by remember { mutableStateOf(false) }
                val cells = remember(filteredTrades, useLogged) {
                    AnalyticsEngine.computeCalendarHeatmap(filteredTrades, useLoggedDate = useLogged)
                }
                var pickedDate by remember(cells) { mutableStateOf(cells.lastOrNull()?.dateIso) }
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 84.dp)
                ) {
                    item {
                        TerminalCard {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("Activity Heatmap", style = MaterialTheme.typography.titleSmall)
                                TextButton(onClick = { useLogged = !useLogged }) {
                                    Text(if (useLogged) "By Logged Date" else "By Trade Date")
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            CalendarHeatmapGrid(cells = cells, currencyCode = settings.currencyCode)
                            if (cells.isNotEmpty()) {
                                Spacer(Modifier.height(8.dp))
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    cells.takeLast(14).forEach { c ->
                                        val sel = pickedDate == c.dateIso
                                        Surface(
                                            modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable { pickedDate = c.dateIso },
                                            shape = RoundedCornerShape(8.dp),
                                            color = if (sel) VioletPrimary.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant,
                                            border = BorderStroke(1.dp, if (sel) VioletPrimary else MaterialTheme.colorScheme.outline)
                                        ) {
                                            Text(c.dateIso, style = MonoSmallStyle, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                    val dayTrades = filteredTrades.filter {
                        pickedDate == null || (if (useLogged) it.loggedDateIst else it.historicalDateIso) == pickedDate
                    }
                    items(dayTrades, key = { it.id }) { trade ->
                        TradeCompactCard(
                            trade = trade,
                            currencyCode = settings.currencyCode,
                            cycleNumber = trade.cycleId?.let { cycleById[it]?.cycleNumber },
                            multiSelectActive = false,
                            isSelected = false,
                            mediaStoreHelper = mediaStoreHelper,
                            onToggleSelect = {},
                            onClick = { inspectingTrade = trade },
                            onOpenImages = onOpenImageAnnotator
                        )
                    }
                }
            }

            TradesViewMode.BOARD -> {
                val buckets = listOf(
                    TradeEntity.REVIEW_DRAFT to "Draft",
                    TradeEntity.REVIEW_READY to "Ready",
                    TradeEntity.REVIEW_IN_REVIEW to "In Review",
                    TradeEntity.REVIEW_REVIEWED to "Reviewed"
                )
                var selectedLane by remember { mutableStateOf(TradeEntity.REVIEW_READY) }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        buckets.forEach { (statusKey, title) ->
                            val cnt = filteredTrades.count { it.reviewStatus == statusKey }
                            val sel = selectedLane == statusKey
                            Surface(
                                modifier = Modifier.clip(RoundedCornerShape(10.dp)).clickable { selectedLane = statusKey },
                                shape = RoundedCornerShape(10.dp),
                                color = if (sel) VioletPrimary.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(1.dp, if (sel) VioletPrimary else MaterialTheme.colorScheme.outline)
                            ) {
                                Text("$title ($cnt)", style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp))
                            }
                        }
                    }
                    val laneTrades = filteredTrades.filter { it.reviewStatus == selectedLane }
                    if (laneTrades.isEmpty()) {
                        EmptyStatePanel(
                            icon = Icons.Default.ShowChart,
                            title = "No trades in this review stage",
                            subtitle = "Use the stage pills above to move between Draft, Ready, In Review, and Reviewed."
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            contentPadding = PaddingValues(bottom = 84.dp)
                        ) {
                            items(laneTrades, key = { it.id }) { t ->
                                TerminalCard(onClick = { inspectingTrade = t }) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("${t.instrument.ifBlank { "Trade #${t.id}" }} · ${t.setupName.ifBlank { t.direction }}", style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text("${t.historicalDateIso} · ${FinanceUtils.formatRMultiple(t.rMultiple)}", style = MonoSmallStyle, color = rColor(t.rMultiple))
                                        }
                                        val nextStage = when (t.reviewStatus) {
                                            TradeEntity.REVIEW_DRAFT -> TradeEntity.REVIEW_READY
                                            TradeEntity.REVIEW_READY -> TradeEntity.REVIEW_IN_REVIEW
                                            TradeEntity.REVIEW_IN_REVIEW -> TradeEntity.REVIEW_REVIEWED
                                            else -> null
                                        }
                                        if (nextStage != null) {
                                            TextButton(onClick = {
                                                onBulkUpdateTrades(listOf(t), null, nextStage)
                                            }) {
                                                Text("Advance ->")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            TradesViewMode.STUDIES -> {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = WarningAmber.copy(alpha = 0.1f),
                        border = BorderStroke(1.dp, WarningAmber.copy(alpha = 0.35f))
                    ) {
                        Text(
                            text = "Observed & missed opportunities stay strictly excluded from executed trade P&L, Win Rate, and R metrics.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                    if (filteredOpps.isEmpty()) {
                        EmptyStatePanel(
                            icon = Icons.Default.ShowChart,
                            title = "No observed opportunities",
                            subtitle = "Track missed setups, hesitations, and valid rejections without distorting executed stats.",
                            actionLabel = "Log Opportunity",
                            onAction = { editingOpp = null; showOppDialog = true }
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            contentPadding = PaddingValues(bottom = 84.dp)
                        ) {
                            items(filteredOpps, key = { it.id }) { opp ->
                                TerminalCard(onClick = { editingOpp = opp; showOppDialog = true }) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        StatusPill(opp.classification, WarningAmber, WarningAmber.copy(alpha = 0.14f))
                                        Text(opp.historicalDateIso, style = MonoSmallStyle, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        text = "${opp.instrument.ifBlank { "Instrument" }} · ${opp.setupName.ifBlank { opp.direction }}",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    if (opp.reasoning.isNotBlank()) {
                                        Text(opp.reasoning, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    }
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                        if (opp.linkedTradeId == null) {
                                            TextButton(onClick = {
                                                onAddTrade(
                                                    TradeEditorPrefill(
                                                        tradeMode = opp.tradeMode,
                                                        instrument = opp.instrument,
                                                        direction = opp.direction,
                                                        setupId = opp.setupId,
                                                        setupName = opp.setupName,
                                                        notes = opp.reasoning,
                                                        attachedImagePaths = opp.screenshotPaths
                                                    )
                                                )
                                            }) {
                                                Text("Log Executed Trade")
                                            }
                                        }
                                        TextButton(onClick = { onDeleteOpportunity(opp) }) {
                                            Text("Delete", color = LossRed)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Trade Detail Sheet
    inspectingTrade?.let { trade ->
        TradeDetailModalSheet(
            trade = trade,
            currencyCode = settings.currencyCode,
            cycle = trade.cycleId?.let { cycleById[it] },
            mediaStoreHelper = mediaStoreHelper,
            onOpenImages = { idx -> onOpenImageAnnotator(trade.screenshotPaths, idx) },
            onEdit = {
                inspectingTrade = null
                onEditTrade(trade)
            },
            onDuplicate = {
                inspectingTrade = null
                onDuplicateTrade(trade)
            },
            onDelete = {
                inspectingTrade = null
                onDeleteTrade(trade)
            },
            onDismiss = { inspectingTrade = null }
        )
    }

    // Filter Sheet
    if (showFilterSheet) {
        TradesFilterModalSheet(
            currentFilter = filter,
            cycles = cycles,
            setups = setupModels,
            mistakeTags = settings.mistakeTags,
            onApply = { filter = it; showFilterSheet = false },
            onDismiss = { showFilterSheet = false }
        )
    }

    if (showSaveFilterDialog) {
        AlertDialog(
            onDismissRequest = { showSaveFilterDialog = false },
            title = { Text("Save Filter View") },
            text = {
                OutlinedTextField(
                    value = saveFilterName,
                    onValueChange = { saveFilterName = it },
                    label = { Text("View Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (saveFilterName.isNotBlank()) {
                            onSaveSavedFilter(
                                SavedFilterEntity(
                                    name = saveFilterName.trim(),
                                    scope = "TRADES",
                                    filterJson = workspaceEntityJson.encodeToString(effectiveFilter)
                                )
                            )
                            saveFilterName = ""
                            showSaveFilterDialog = false
                        }
                    }
                ) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showSaveFilterDialog = false }) { Text("Cancel") } }
        )
    }

    if (bulkTagDialog) {
        val selectedList = filteredTrades.filter { it.id in selectedTradeIds }
        AlertDialog(
            onDismissRequest = { bulkTagDialog = false },
            title = { Text("Add Tag to ${selectedList.size} Trades") },
            text = {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    settings.mistakeTags.forEach { tag ->
                        Surface(
                            modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable {
                                onBulkUpdateTrades(selectedList, tag, null)
                                bulkTagDialog = false
                            },
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Text(tag, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { bulkTagDialog = false }) { Text("Close") } }
        )
    }

    if (bulkReviewDialog) {
        val selectedList = filteredTrades.filter { it.id in selectedTradeIds }
        AlertDialog(
            onDismissRequest = { bulkReviewDialog = false },
            title = { Text("Set Review Status") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        TradeEntity.REVIEW_DRAFT to "Draft",
                        TradeEntity.REVIEW_READY to "Ready",
                        TradeEntity.REVIEW_IN_REVIEW to "In Review",
                        TradeEntity.REVIEW_REVIEWED to "Reviewed"
                    ).forEach { (st, lbl) ->
                        OutlinedButton(
                            onClick = {
                                onBulkUpdateTrades(selectedList, null, st)
                                bulkReviewDialog = false
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text(lbl) }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { bulkReviewDialog = false }) { Text("Cancel") } }
        )
    }

    if (showOppDialog) {
        OpportunityEditorDialog(
            initial = editingOpp,
            defaultMode = filter.tradeMode ?: settings.defaultTradeMode,
            setupModels = setupModels,
            cycles = cycles,
            onImportImage = onImportImage,
            onSave = {
                onSaveOpportunity(it)
                showOppDialog = false
            },
            onDismiss = { showOppDialog = false }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TradeCompactCard(
    trade: TradeEntity,
    currencyCode: String,
    cycleNumber: Int?,
    multiSelectActive: Boolean,
    isSelected: Boolean,
    mediaStoreHelper: MediaStoreHelper,
    onToggleSelect: () -> Unit,
    onClick: () -> Unit,
    onOpenImages: (List<String>, Int) -> Unit
) {
    TerminalCard(
        borderColor = if (isSelected) VioletPrimary else MaterialTheme.colorScheme.outline,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (multiSelectActive) {
                Icon(
                    if (isSelected) Icons.Default.CheckBox else Icons.Default.CheckBoxOutlineBlank,
                    contentDescription = "Select trade",
                    tint = if (isSelected) VioletPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.clickable(onClick = onToggleSelect)
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    StatusPill(trade.tradeMode, SignalBlue, SignalBlue.copy(alpha = 0.14f))
                    StatusPill(
                        trade.outcome,
                        when (trade.outcome) {
                            TradeEntity.OUTCOME_WIN -> ProfitGreen
                            TradeEntity.OUTCOME_LOSS -> LossRed
                            else -> LavenderAccent
                        },
                        when (trade.outcome) {
                            TradeEntity.OUTCOME_WIN -> ProfitGreen.copy(alpha = 0.14f)
                            TradeEntity.OUTCOME_LOSS -> LossRed.copy(alpha = 0.14f)
                            else -> LavenderAccent.copy(alpha = 0.14f)
                        }
                    )
                    if (cycleNumber != null) {
                        Text("C#$cycleNumber", style = MonoSmallStyle, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Text(
                    text = listOf(
                        trade.instrument.ifBlank { "Unnamed" },
                        trade.setupName.ifBlank { trade.direction }
                    ).joinToString(" · "),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${trade.historicalDateIso} · ${trade.reviewStatus}" +
                        if (trade.mistakeTags.isNotEmpty()) " · ${trade.mistakeTags.first()}" else "",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = if (trade.rMultiple != null) FinanceUtils.formatRMultiple(trade.rMultiple) else "OPEN",
                    style = MonoMediumStyle,
                    color = rColor(trade.rMultiple),
                    maxLines = 1
                )
                Text(
                    text = FinanceUtils.formatMoneyOrDash(trade.netPnlPaise, showSign = true, currencyCode),
                    style = MonoSmallStyle,
                    color = trade.netPnlPaise?.let { pnlColor(it) } ?: MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
        }
        if (trade.screenshotPaths.isNotEmpty()) {
            Spacer(Modifier.height(6.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                itemsIndexed(trade.screenshotPaths.take(4)) { idx, path ->
                    val file = remember(path) { mediaStoreHelper.resolveThumbnailOrOriginal(path) }
                    AsyncImage(
                        model = file,
                        contentDescription = "Chart thumbnail",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onOpenImages(trade.screenshotPaths, idx) }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TradeGalleryCard(
    trade: TradeEntity,
    currencyCode: String,
    mediaStoreHelper: MediaStoreHelper,
    onClick: () -> Unit,
    onOpenImages: (Int) -> Unit
) {
    val isLong = trade.direction.equals("LONG", ignoreCase = true)
    val sideColor = if (isLong) ProfitGreen else LossRed

    TerminalCard(onClick = onClick) {
        // 16:9 Chart Hero Area (EdgeBook visual card header)
        if (trade.screenshotPaths.isNotEmpty()) {
            val heroFile = remember(trade.screenshotPaths.first()) {
                mediaStoreHelper.resolveThumbnailOrOriginal(trade.screenshotPaths.first())
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(190.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onOpenImages(0) }
            ) {
                AsyncImage(
                    model = heroFile,
                    contentDescription = "Primary chart screenshot",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                // Top-left Mode & Date pill overlay
                Surface(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp),
                    shape = RoundedCornerShape(8.dp),
                    color = androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.72f)
                ) {
                    Text(
                        text = "${trade.tradeMode} • ${trade.historicalDateIso}",
                        style = MonoSmallStyle,
                        color = androidx.compose.ui.graphics.Color.White,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                // Top-right Grade pill overlay if graded
                if (trade.setupGrade.isNotBlank()) {
                    Surface(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(10.dp),
                        shape = RoundedCornerShape(8.dp),
                        color = VioletPrimary.copy(alpha = 0.88f)
                    ) {
                        Text(
                            text = "Grade ${trade.setupGrade}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = androidx.compose.ui.graphics.Color.White,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
                if (trade.screenshotPaths.size > 1) {
                    Surface(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(10.dp),
                        shape = RoundedCornerShape(8.dp),
                        color = androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.75f)
                    ) {
                        Text(
                            text = "1/${trade.screenshotPaths.size} Charts",
                            style = MonoSmallStyle,
                            color = androidx.compose.ui.graphics.Color.White,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        } else {
            // Sleek Chart Placeholder Banner when no screenshot was attached yet
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(84.dp)
                    .clip(RoundedCornerShape(12.dp)),
                shape = RoundedCornerShape(12.dp),
                color = VioletPrimary.copy(alpha = 0.08f),
                border = BorderStroke(1.dp, VioletPrimary.copy(alpha = 0.25f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.ShowChart,
                            contentDescription = null,
                            tint = LavenderAccent,
                            modifier = Modifier.size(22.dp)
                        )
                        Column {
                            Text(
                                text = "${trade.tradeMode} • ${trade.historicalDateIso}",
                                style = MonoSmallStyle,
                                color = LavenderAccent
                            )
                            Text(
                                text = "Tap card to inspect or attach chart screenshot",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    if (trade.setupGrade.isNotBlank()) {
                        StatusPill(
                            text = "Grade ${trade.setupGrade}",
                            textColor = VioletPrimary,
                            backgroundColor = VioletPrimary.copy(alpha = 0.16f)
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        // Primary Metadata Row: Symbol + Direction + Signed R Badge
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = trade.instrument.ifBlank { "Trade #${trade.id}" },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                StatusPill(
                    text = if (isLong) "▲ LONG" else "▼ SHORT",
                    textColor = sideColor,
                    backgroundColor = sideColor.copy(alpha = 0.15f)
                )
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (trade.netPnlPaise != null) {
                    Text(
                        text = FinanceUtils.formatMoneyOrDash(trade.netPnlPaise, showSign = true, currencyCode),
                        style = MonoSmallStyle,
                        color = pnlColor(trade.netPnlPaise)
                    )
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = rColor(trade.rMultiple).copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, rColor(trade.rMultiple).copy(alpha = 0.45f))
                ) {
                    Text(
                        text = if (trade.rMultiple != null) FinanceUtils.formatRMultiple(trade.rMultiple) else trade.outcome,
                        style = MonoMediumStyle,
                        fontWeight = FontWeight.Bold,
                        color = rColor(trade.rMultiple),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }
        }

        // Playbook Setup & Behavioral Tag Chips Row
        val hasChips = trade.setupName.isNotBlank() || trade.timeframe.isNotBlank() || trade.mistakeTags.isNotEmpty()
        if (hasChips) {
            Spacer(Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (trade.setupName.isNotBlank()) {
                    StatusPill(
                        text = "Playbook: ${trade.setupName}",
                        textColor = LavenderAccent,
                        backgroundColor = VioletPrimary.copy(alpha = 0.16f)
                    )
                }
                if (trade.timeframe.isNotBlank()) {
                    StatusPill(
                        text = trade.timeframe,
                        textColor = SignalBlue,
                        backgroundColor = SignalBlue.copy(alpha = 0.14f)
                    )
                }
                trade.mistakeTags.take(3).forEach { tag ->
                    StatusPill(
                        text = tag,
                        textColor = WarningAmber,
                        backgroundColor = WarningAmber.copy(alpha = 0.14f)
                    )
                }
            }
        }

        if (trade.notes.isNotBlank()) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = trade.notes,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun TradeDetailModalSheet(
    trade: TradeEntity,
    currencyCode: String,
    cycle: CycleEntity?,
    mediaStoreHelper: MediaStoreHelper,
    onOpenImages: (Int) -> Unit,
    onEdit: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, containerColor = MaterialTheme.colorScheme.surface) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("${trade.instrument.ifBlank { "Trade #${trade.id}" }} · ${trade.direction}", style = MaterialTheme.typography.titleLarge)
                    Text("${trade.tradeMode} · ${trade.historicalDateIso} · ${trade.setupName.ifBlank { "No setup linked" }}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                IconButton(onClick = onDismiss) { Icon(Icons.Default.Close, contentDescription = "Close") }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MetricCell("Realized R", FinanceUtils.formatRMultiple(trade.rMultiple), Modifier.weight(1f), rColor(trade.rMultiple))
                MetricCell("Net P&L", FinanceUtils.formatMoneyOrDash(trade.netPnlPaise, showSign = true, currencyCode), Modifier.weight(1f), trade.netPnlPaise?.let { pnlColor(it) } ?: MaterialTheme.colorScheme.onSurfaceVariant)
                MetricCell("Review", trade.reviewStatus, Modifier.weight(1f), SignalBlue)
            }

            if (cycle != null) {
                Text("Linked Backtest Cycle: #${cycle.cycleNumber} (${cycle.datasetName})", style = MaterialTheme.typography.bodySmall, color = LavenderAccent)
            }

            if (trade.screenshotPaths.isNotEmpty()) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    itemsIndexed(trade.screenshotPaths) { idx, path ->
                        val f = remember(path) { mediaStoreHelper.resolveThumbnailOrOriginal(path) }
                        AsyncImage(
                            model = f,
                            contentDescription = "Trade chart ${idx + 1}",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.size(110.dp).clip(RoundedCornerShape(10.dp)).clickable { onOpenImages(idx) }
                        )
                    }
                }
            }

            if (trade.notes.isNotBlank()) {
                TerminalCard {
                    Text("Notes", style = MaterialTheme.typography.labelMedium, color = LavenderAccent)
                    Spacer(Modifier.height(4.dp))
                    Text(trade.notes, style = MaterialTheme.typography.bodyMedium)
                }
            }

            if (trade.mistakeTags.isNotEmpty()) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    trade.mistakeTags.forEach { tag -> StatusPill(tag, WarningAmber, WarningAmber.copy(alpha = 0.14f)) }
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onDuplicate, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Copy")
                }
                OutlinedButton(onClick = onDelete, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Default.Delete, contentDescription = null, tint = LossRed, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Delete", color = LossRed)
                }
                Button(onClick = onEdit, colors = ButtonDefaults.buttonColors(containerColor = VioletPrimary), modifier = Modifier.weight(1.2f)) {
                    Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Edit")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun TradesFilterModalSheet(
    currentFilter: DashboardFilter,
    cycles: List<CycleEntity>,
    setups: List<SetupModelEntity>,
    mistakeTags: List<String>,
    onApply: (DashboardFilter) -> Unit,
    onDismiss: () -> Unit
) {
    var draft by remember(currentFilter) { mutableStateOf(currentFilter) }
    var fromText by remember(currentFilter) { mutableStateOf(currentFilter.dateFromIso ?: "") }
    var toText by remember(currentFilter) { mutableStateOf(currentFilter.dateToIso ?: "") }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, containerColor = MaterialTheme.colorScheme.surface) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Filter Trades", style = MaterialTheme.typography.titleLarge)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = fromText, onValueChange = { fromText = it }, label = { Text("From YYYY-MM-DD") }, singleLine = true, modifier = Modifier.weight(1f))
                OutlinedTextField(value = toText, onValueChange = { toText = it }, label = { Text("To YYYY-MM-DD") }, singleLine = true, modifier = Modifier.weight(1f))
            }
            Text("Outcome", style = MaterialTheme.typography.labelMedium, color = LavenderAccent)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(null to "All", TradeEntity.OUTCOME_WIN to "Win", TradeEntity.OUTCOME_LOSS to "Loss", TradeEntity.OUTCOME_BREAKEVEN to "BE", TradeEntity.OUTCOME_OPEN to "Open").forEach { (k, lbl) ->
                    val sel = draft.outcome == k
                    Surface(
                        modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable { draft = draft.copy(outcome = k) },
                        shape = RoundedCornerShape(8.dp),
                        color = if (sel) VioletPrimary.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, if (sel) VioletPrimary else MaterialTheme.colorScheme.outline)
                    ) { Text(lbl, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) }
                }
            }
            Text("Grade", style = MaterialTheme.typography.labelMedium, color = LavenderAccent)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(null to "Any", "A+" to "A+", "A" to "A", "B" to "B", "C" to "C").forEach { (k, lbl) ->
                    val sel = draft.executionGrade == k
                    Surface(
                        modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable { draft = draft.copy(executionGrade = k) },
                        shape = RoundedCornerShape(8.dp),
                        color = if (sel) VioletPrimary.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, if (sel) VioletPrimary else MaterialTheme.colorScheme.outline)
                    ) { Text(lbl, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) }
                }
            }
            if (setups.isNotEmpty()) {
                Text("Setup", style = MaterialTheme.typography.labelMedium, color = LavenderAccent)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    setups.take(10).forEach { s ->
                        val sel = draft.setupId == s.id
                        Surface(
                            modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable { draft = draft.copy(setupId = if (sel) null else s.id) },
                            shape = RoundedCornerShape(8.dp),
                            color = if (sel) VioletPrimary.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, if (sel) VioletPrimary else MaterialTheme.colorScheme.outline)
                        ) { Text(s.title, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)) }
                    }
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { onApply(DashboardFilter()) }, modifier = Modifier.weight(1f)) { Text("Reset") }
                Button(
                    onClick = { onApply(draft.copy(dateFromIso = fromText.ifBlank { null }, dateToIso = toText.ifBlank { null })) },
                    colors = ButtonDefaults.buttonColors(containerColor = VioletPrimary),
                    modifier = Modifier.weight(1f)
                ) { Text("Apply") }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OpportunityEditorDialog(
    initial: OpportunityEntity?,
    defaultMode: String,
    setupModels: List<SetupModelEntity>,
    cycles: List<CycleEntity>,
    onImportImage: suspend (Uri) -> String?,
    onSave: (OpportunityEntity) -> Unit,
    onDismiss: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var tradeMode by remember(initial) { mutableStateOf(initial?.tradeMode ?: defaultMode) }
    var dateIso by remember(initial) { mutableStateOf(initial?.historicalDateIso ?: IstDateUtils.todayIstIso()) }
    var instrument by remember(initial) { mutableStateOf(initial?.instrument ?: "") }
    var direction by remember(initial) { mutableStateOf(initial?.direction ?: "LONG") }
    var classification by remember(initial) { mutableStateOf(initial?.classification ?: OpportunityEntity.CLASS_MISSED) }
    var setupId by remember(initial) { mutableStateOf(initial?.setupId) }
    var setupName by remember(initial) { mutableStateOf(initial?.setupName ?: "") }
    var hypRText by remember(initial) { mutableStateOf(initial?.hypotheticalR?.toString() ?: "") }
    var reasoning by remember(initial) { mutableStateOf(initial?.reasoning ?: "") }
    var shots by remember(initial) { mutableStateOf(initial?.screenshotPaths ?: emptyList()) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            scope.launch { onImportImage(uri)?.let { shots = (shots + it).distinct() } }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Log Observed Opportunity" else "Edit Opportunity") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(TradeEntity.MODE_LIVE, TradeEntity.MODE_PAPER, TradeEntity.MODE_BACKTEST).forEach { m ->
                        val sel = tradeMode == m
                        Surface(
                            modifier = Modifier.weight(1f).clip(RoundedCornerShape(8.dp)).clickable { tradeMode = m },
                            shape = RoundedCornerShape(8.dp),
                            color = if (sel) VioletPrimary.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, if (sel) VioletPrimary else MaterialTheme.colorScheme.outline)
                        ) { Box(modifier = Modifier.padding(vertical = 6.dp), contentAlignment = Alignment.Center) { Text(m, style = MaterialTheme.typography.labelSmall) } }
                    }
                }
                OutlinedTextField(value = instrument, onValueChange = { instrument = it }, label = { Text("Instrument") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = setupName, onValueChange = { setupName = it }, label = { Text("Setup Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    OpportunityEntity.ALL_CLASSES.forEach { c ->
                        val sel = classification == c
                        Surface(
                            modifier = Modifier.clip(RoundedCornerShape(6.dp)).clickable { classification = c },
                            shape = RoundedCornerShape(6.dp),
                            color = if (sel) WarningAmber.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, if (sel) WarningAmber else MaterialTheme.colorScheme.outline)
                        ) { Text(c.replace("_", " "), style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)) }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = dateIso, onValueChange = { dateIso = it }, label = { Text("Date") }, singleLine = true, modifier = Modifier.weight(1.2f))
                    OutlinedTextField(value = hypRText, onValueChange = { hypRText = it }, label = { Text("Hyp R") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(0.8f))
                }
                OutlinedTextField(value = reasoning, onValueChange = { reasoning = it }, label = { Text("Why missed / skipped / observed") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                OutlinedButton(onClick = {
                    BacktestApplication.suppressNextForegroundTrigger()
                    picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Attach Chart (${shots.size})")
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                onSave(
                    OpportunityEntity(
                        id = initial?.id ?: 0L,
                        uuid = initial?.uuid ?: java.util.UUID.randomUUID().toString(),
                        tradeMode = tradeMode,
                        historicalDateIso = dateIso.ifBlank { IstDateUtils.todayIstIso() },
                        instrument = instrument.trim(),
                        direction = direction,
                        setupId = setupId,
                        setupName = setupName.trim(),
                        classification = classification,
                        hypotheticalR = hypRText.trim().toDoubleOrNull(),
                        screenshotPathsJson = JsonListCodec.encodeStringList(shots),
                        reasoning = reasoning.trim(),
                        linkedCycleId = cycles.firstOrNull { !it.isCompleted }?.id
                    )
                )
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
