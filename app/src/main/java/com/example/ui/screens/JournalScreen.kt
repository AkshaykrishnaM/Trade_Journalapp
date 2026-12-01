package com.example.ui.screens

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.example.BacktestApplication
import com.example.data.local.AttachmentRecord
import com.example.data.local.ChecklistItemRecord
import com.example.data.local.CycleEntity
import com.example.data.local.JournalEntryEntity
import com.example.data.local.JsonListCodec
import com.example.data.local.ReferenceItemEntity
import com.example.data.local.SettingsEntity
import com.example.data.local.SetupModelEntity
import com.example.data.local.TradeEntity
import com.example.data.local.VoiceNoteEntity
import com.example.domain.IstDateUtils
import com.example.media.ImportedDocInfo
import com.example.media.MediaStoreHelper
import com.example.media.PlaybackUiState
import com.example.media.RecorderStatus
import com.example.media.RecorderUiState
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.MarkdownTextView
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.TerminalCard
import com.example.ui.theme.LavenderAccent
import com.example.ui.theme.LossRed
import com.example.ui.theme.MonoLargeStyle
import com.example.ui.theme.MonoMediumStyle
import com.example.ui.theme.MonoSmallStyle
import com.example.ui.theme.ProfitGreen
import com.example.ui.theme.SignalBlue
import com.example.ui.theme.VioletPrimary
import com.example.ui.theme.WarningAmber
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.io.File

private enum class JournalEntriesViewMode(val label: String) {
    LIST("List"),
    TIMELINE("Timeline"),
    CALENDAR("Calendar")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun JournalScreen(
    entries: List<JournalEntryEntity>,
    voiceNotes: List<VoiceNoteEntity>,
    cycles: List<CycleEntity>,
    trades: List<TradeEntity>,
    setupModels: List<SetupModelEntity>,
    references: List<ReferenceItemEntity>,
    playbackState: PlaybackUiState,
    mediaStoreHelper: MediaStoreHelper,
    onAddEntry: (useDailyTemplate: Boolean, defaultCategory: String) -> Unit,
    onEditEntry: (JournalEntryEntity) -> Unit,
    onSaveEntryDirect: (JournalEntryEntity) -> Unit,
    onDeleteEntry: (JournalEntryEntity) -> Unit,
    onOpenVoiceRecorder: (linkedCycleId: Long?, linkedJournalId: Long?) -> Unit,
    onTogglePlayback: (VoiceNoteEntity) -> Unit,
    onSeekPlayback: (Long, Long) -> Unit,
    onCycleSpeed: () -> Unit,
    onRenameVoiceNote: (VoiceNoteEntity, String) -> Unit,
    onDeleteVoiceNote: (VoiceNoteEntity) -> Unit,
    onBuildOpenDocIntent: (String, String) -> Intent?,
    onOpenImageAnnotator: (List<String>, Int) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Entries, 1 = Voice Notes
    var viewMode by remember { mutableStateOf(JournalEntriesViewMode.LIST) }
    var searchQuery by remember { mutableStateOf("") }
    var folderFilter by remember { mutableStateOf<String?>(null) }
    var categoryFilter by remember { mutableStateOf<String?>(null) }
    var pinnedOnly by remember { mutableStateOf(false) }
    var quickIdeasOnly by remember { mutableStateOf(false) }
    var selectedCalendarDate by remember { mutableStateOf<String?>(null) }

    var renamingNote by remember { mutableStateOf<VoiceNoteEntity?>(null) }
    var renameText by remember { mutableStateOf("") }

    val cyclesById = remember(cycles) { cycles.associateBy { it.id } }
    val tradesById = remember(trades) { trades.associateBy { it.id } }
    val setupsById = remember(setupModels) { setupModels.associateBy { it.id } }
    val refsById = remember(references) { references.associateBy { it.id } }
    val voiceByJournal = remember(voiceNotes) { voiceNotes.groupBy { it.linkedJournalId } }

    val availableFolders = remember(entries) {
        (listOf("General", "Pre-market", "Post-market", "Setups", "Psychology", "Ideas") +
            entries.map { it.folder }.filter { it.isNotBlank() }).distinct()
    }

    val filteredEntries = remember(entries, searchQuery, folderFilter, categoryFilter, pinnedOnly, quickIdeasOnly, selectedCalendarDate) {
        val q = searchQuery.trim().lowercase()
        entries.filter { e ->
            (folderFilter == null || e.folder.equals(folderFilter, ignoreCase = true)) &&
                (categoryFilter == null || e.category == categoryFilter) &&
                (!pinnedOnly || e.isPinned) &&
                (!quickIdeasOnly || e.isQuickIdea) &&
                (selectedCalendarDate == null || e.dateIso == selectedCalendarDate) &&
                (q.isEmpty() ||
                    e.title.lowercase().contains(q) ||
                    e.body.lowercase().contains(q) ||
                    e.category.lowercase().contains(q) ||
                    e.folder.lowercase().contains(q) ||
                    e.emotionalState.lowercase().contains(q) ||
                    e.dateIso.lowercase().contains(q) ||
                    e.tags.any { it.lowercase().contains(q) })
        }.sortedWith(compareByDescending<JournalEntryEntity> { it.isPinned }.thenByDescending { it.dateIso }.thenByDescending { it.createdAtMs })
    }

    val entriesByDate = remember(filteredEntries) {
        filteredEntries.groupBy { it.dateIso }.entries.sortedByDescending { it.key }
    }

    val calendarDateSummary = remember(entries) {
        entries.groupBy { it.dateIso }.entries.sortedByDescending { it.key }.take(42)
    }

    val filteredVoiceNotes = remember(voiceNotes, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) voiceNotes else voiceNotes.filter { v ->
            v.title.lowercase().contains(q) || v.dateIso.lowercase().contains(q)
        }
    }

    fun openAttachment(att: AttachmentRecord) {
        val intent = onBuildOpenDocIntent(att.path, att.mimeType)
        if (intent == null) {
            onShowMessage("File '${att.displayName}' is missing on disk.")
            return
        }
        try {
            BacktestApplication.suppressNextForegroundTrigger()
            context.startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            onShowMessage("No installed app can open '${att.displayName}'.")
        } catch (_: Exception) {
            onShowMessage("Unable to open attachment.")
        }
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 108.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Notebook (${entries.size})", "Voice Notes (${voiceNotes.size})").forEachIndexed { idx, label ->
                            val active = selectedTab == idx
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { selectedTab = idx }
                                    .testTag("journal_subtab_$idx"),
                                shape = RoundedCornerShape(10.dp),
                                color = if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(horizontal = 6.dp)
                                    )
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text(if (selectedTab == 0) "Search notes, folders, moods, tags..." else "Search voice notes...") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(Icons.Default.Close, contentDescription = "Clear")
                                }
                            }
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )

                    if (selectedTab == 0) {
                        // View mode switcher
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            JournalEntriesViewMode.entries.forEach { vm ->
                                val active = viewMode == vm
                                FilterChip(
                                    selected = active,
                                    onClick = {
                                        viewMode = vm
                                        if (vm != JournalEntriesViewMode.CALENDAR) selectedCalendarDate = null
                                    },
                                    label = { Text(vm.label, maxLines = 1, softWrap = false) }
                                )
                            }
                            FilterChip(
                                selected = pinnedOnly,
                                onClick = { pinnedOnly = !pinnedOnly },
                                label = { Text("Pinned", maxLines = 1, softWrap = false) }
                            )
                            FilterChip(
                                selected = quickIdeasOnly,
                                onClick = { quickIdeasOnly = !quickIdeasOnly },
                                label = { Text("Ideas", maxLines = 1, softWrap = false) }
                            )
                        }

                        // Folder filter row
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            FilterChip(
                                selected = folderFilter == null,
                                onClick = { folderFilter = null },
                                label = { Text("All Folders") }
                            )
                            availableFolders.forEach { fld ->
                                FilterChip(
                                    selected = folderFilter == fld,
                                    onClick = { folderFilter = if (folderFilter == fld) null else fld },
                                    label = { Text(fld, maxLines = 1, softWrap = false) }
                                )
                            }
                        }

                        // Category filter row
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            FilterChip(
                                selected = categoryFilter == null,
                                onClick = { categoryFilter = null },
                                label = { Text("All Types") }
                            )
                            JournalEntryEntity.CATEGORIES.forEach { cat ->
                                FilterChip(
                                    selected = categoryFilter == cat,
                                    onClick = { categoryFilter = if (categoryFilter == cat) null else cat },
                                    label = { Text(cat, maxLines = 1, softWrap = false) }
                                )
                            }
                        }

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { onAddEntry(true, "Daily Review") },
                                modifier = Modifier.weight(1f).height(48.dp).testTag("daily_review_template_button"),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp)
                            ) {
                                Text("Daily Review", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            OutlinedButton(
                                onClick = { onAddEntry(false, "Idea Inbox") },
                                modifier = Modifier.weight(1f).height(48.dp),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp)
                            ) {
                                Text("+ Quick Idea", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            Button(
                                onClick = { onAddEntry(false, "Daily Journal") },
                                modifier = Modifier.weight(1f).height(48.dp),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp)
                            ) {
                                Text("+ Entry", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    } else {
                        Button(
                            onClick = { onOpenVoiceRecorder(null, null) },
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("journal_record_voice_button"),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(Icons.Default.Mic, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Record New Voice Note", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            if (selectedTab == 0) {
                if (viewMode == JournalEntriesViewMode.CALENDAR) {
                    item {
                        TerminalCard(modifier = Modifier.fillMaxWidth()) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                SectionHeader("Journal Dates", "Tap any date to filter entries")
                                if (selectedCalendarDate != null) {
                                    TextButton(onClick = { selectedCalendarDate = null }) {
                                        Text("All Dates", color = LavenderAccent)
                                    }
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            if (calendarDateSummary.isEmpty()) {
                                Text("No dated journal entries yet.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            } else {
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    calendarDateSummary.forEach { (dateIso, list) ->
                                        val selected = selectedCalendarDate == dateIso
                                        Surface(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .clickable { selectedCalendarDate = if (selected) null else dateIso },
                                            shape = RoundedCornerShape(8.dp),
                                            color = if (selected) VioletPrimary.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceVariant,
                                            border = BorderStroke(1.dp, if (selected) VioletPrimary else MaterialTheme.colorScheme.outline)
                                        ) {
                                            Text(
                                                text = "${dateIso.takeLast(5)} (${list.size})",
                                                style = MonoSmallStyle,
                                                color = if (selected) LavenderAccent else MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (filteredEntries.isEmpty()) {
                    item {
                        EmptyStatePanel(
                            icon = Icons.Default.Book,
                            title = if (entries.isEmpty()) "No Journal Entries Yet" else "No Matching Entries",
                            subtitle = "Write Markdown reflections, checklists, psychology notes, pre-market plans, or attach PDFs & chart images.",
                            actionLabel = if (entries.isEmpty()) "New Journal Entry" else null,
                            onAction = if (entries.isEmpty()) ({ onAddEntry(false, "Daily Journal") }) else null
                        )
                    }
                } else if (viewMode == JournalEntriesViewMode.TIMELINE) {
                    entriesByDate.forEach { (dateIso, dayEntries) ->
                        item(key = "header_$dateIso") {
                            Text(
                                text = IstDateUtils.formatIsoDisplay(dateIso),
                                style = MaterialTheme.typography.labelLarge,
                                color = LavenderAccent,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }
                        items(dayEntries, key = { it.id }) { entry ->
                            JournalEntryCard(
                                entry = entry,
                                linkedCycleNum = entry.linkedCycleId?.let { cyclesById[it]?.cycleNumber },
                                linkedTrade = entry.linkedTradeId?.let { tradesById[it] },
                                linkedSetups = entry.linkedSetupIds.mapNotNull { setupsById[it] },
                                linkedReferences = entry.linkedReferenceIds.mapNotNull { refsById[it] },
                                linkedVoiceNotes = voiceByJournal[entry.id].orEmpty(),
                                playbackState = playbackState,
                                mediaStoreHelper = mediaStoreHelper,
                                onTogglePin = { onSaveEntryDirect(entry.copy(isPinned = !entry.isPinned, updatedAtMs = System.currentTimeMillis())) },
                                onToggleChecklistItem = { idx ->
                                    val items = entry.checklist().toMutableList()
                                    if (idx in items.indices) {
                                        items[idx] = items[idx].copy(checked = !items[idx].checked)
                                        onSaveEntryDirect(
                                            entry.copy(
                                                checklistJson = JournalEntryEntity.encodeChecklist(items),
                                                updatedAtMs = System.currentTimeMillis()
                                            )
                                        )
                                    }
                                },
                                onEdit = { onEditEntry(entry) },
                                onDelete = { onDeleteEntry(entry) },
                                onRecordAttachedVoice = { onOpenVoiceRecorder(entry.linkedCycleId, entry.id) },
                                onToggleVoice = onTogglePlayback,
                                onOpenAttachment = ::openAttachment,
                                onOpenImage = { idx -> onOpenImageAnnotator(entry.photoPaths, idx) }
                            )
                        }
                    }
                } else {
                    items(filteredEntries, key = { it.id }) { entry ->
                        JournalEntryCard(
                            entry = entry,
                            linkedCycleNum = entry.linkedCycleId?.let { cyclesById[it]?.cycleNumber },
                            linkedTrade = entry.linkedTradeId?.let { tradesById[it] },
                            linkedSetups = entry.linkedSetupIds.mapNotNull { setupsById[it] },
                            linkedReferences = entry.linkedReferenceIds.mapNotNull { refsById[it] },
                            linkedVoiceNotes = voiceByJournal[entry.id].orEmpty(),
                            playbackState = playbackState,
                            mediaStoreHelper = mediaStoreHelper,
                            onTogglePin = { onSaveEntryDirect(entry.copy(isPinned = !entry.isPinned, updatedAtMs = System.currentTimeMillis())) },
                            onToggleChecklistItem = { idx ->
                                val items = entry.checklist().toMutableList()
                                if (idx in items.indices) {
                                    items[idx] = items[idx].copy(checked = !items[idx].checked)
                                    onSaveEntryDirect(
                                        entry.copy(
                                            checklistJson = JournalEntryEntity.encodeChecklist(items),
                                            updatedAtMs = System.currentTimeMillis()
                                        )
                                    )
                                }
                            },
                            onEdit = { onEditEntry(entry) },
                            onDelete = { onDeleteEntry(entry) },
                            onRecordAttachedVoice = { onOpenVoiceRecorder(entry.linkedCycleId, entry.id) },
                            onToggleVoice = onTogglePlayback,
                            onOpenAttachment = ::openAttachment,
                            onOpenImage = { idx -> onOpenImageAnnotator(entry.photoPaths, idx) }
                        )
                    }
                }
            } else {
                playbackState.error?.let { err ->
                    item { Text(err, style = MaterialTheme.typography.bodySmall, color = WarningAmber) }
                }
                if (filteredVoiceNotes.isEmpty()) {
                    item {
                        EmptyStatePanel(
                            icon = Icons.Default.Mic,
                            title = if (voiceNotes.isEmpty()) "No Voice Notes Yet" else "No Matching Voice Notes",
                            subtitle = "Record offline AAC (.m4a) audio debriefs and attach them to journal notes or cycles.",
                            actionLabel = if (voiceNotes.isEmpty()) "Record Voice Note" else null,
                            onAction = if (voiceNotes.isEmpty()) ({ onOpenVoiceRecorder(null, null) }) else null
                        )
                    }
                } else {
                    items(filteredVoiceNotes, key = { it.id }) { note ->
                        VoiceNoteCard(
                            note = note,
                            linkedCycleNum = note.linkedCycleId?.let { cyclesById[it]?.cycleNumber },
                            playbackState = playbackState,
                            onTogglePlay = { onTogglePlayback(note) },
                            onSeek = { pos -> onSeekPlayback(note.id, pos) },
                            onCycleSpeed = onCycleSpeed,
                            onRename = { renamingNote = note; renameText = note.title },
                            onDelete = { onDeleteVoiceNote(note) }
                        )
                    }
                }
            }
        }
    }

    renamingNote?.let { note ->
        AlertDialog(
            onDismissRequest = { renamingNote = null },
            title = { Text("Rename Voice Note") },
            text = {
                OutlinedTextField(value = renameText, onValueChange = { renameText = it }, label = { Text("Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            },
            confirmButton = {
                Button(onClick = { onRenameVoiceNote(note, renameText); renamingNote = null }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { renamingNote = null }) { Text("Cancel") }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun JournalEntryCard(
    entry: JournalEntryEntity,
    linkedCycleNum: Int?,
    linkedTrade: TradeEntity?,
    linkedSetups: List<SetupModelEntity>,
    linkedReferences: List<ReferenceItemEntity>,
    linkedVoiceNotes: List<VoiceNoteEntity>,
    playbackState: PlaybackUiState,
    mediaStoreHelper: MediaStoreHelper,
    onTogglePin: () -> Unit,
    onToggleChecklistItem: (Int) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onRecordAttachedVoice: () -> Unit,
    onToggleVoice: (VoiceNoteEntity) -> Unit,
    onOpenAttachment: (AttachmentRecord) -> Unit,
    onOpenImage: (Int) -> Unit
) {
    val checklist = remember(entry.checklistJson) { entry.checklist() }
    val attachments = remember(entry.attachmentPathsJson) { entry.attachments() }
    var expanded by remember(entry.id) { mutableStateOf(false) }

    TerminalCard(
        modifier = Modifier.fillMaxWidth().testTag("journal_card_${entry.id}"),
        onClick = { expanded = !expanded },
        borderColor = if (entry.isPinned) VioletPrimary.copy(alpha = 0.6f) else MaterialTheme.colorScheme.outline,
        contentPadding = PaddingValues(14.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = entry.title.ifBlank { "Untitled Reflection" },
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${IstDateUtils.formatIsoDisplay(entry.dateIso)} · ${entry.folder} · ${entry.category}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(onClick = onTogglePin, modifier = Modifier.size(40.dp)) {
                Icon(
                    imageVector = if (entry.isPinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                    contentDescription = "Pin journal entry",
                    tint = if (entry.isPinned) LavenderAccent else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (entry.body.isNotBlank()) {
            Spacer(Modifier.height(8.dp))
            MarkdownTextView(
                markdown = entry.body,
                maxBlocks = if (expanded) Int.MAX_VALUE else 5
            )
            if (!expanded && entry.body.lines().size > 5) {
                Text("Tap card to read full note", style = MaterialTheme.typography.labelSmall, color = LavenderAccent, modifier = Modifier.padding(top = 4.dp))
            }
        }

        if (checklist.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                val visibleItems = if (expanded) checklist else checklist.take(3)
                visibleItems.forEachIndexed { idx, item ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onToggleChecklistItem(idx) }
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(checked = item.checked, onCheckedChange = { onToggleChecklistItem(idx) })
                        Text(
                            text = item.text,
                            style = MaterialTheme.typography.bodySmall.copy(
                                textDecoration = if (item.checked) TextDecoration.LineThrough else TextDecoration.None
                            ),
                            color = if (item.checked) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
                if (!expanded && checklist.size > 3) {
                    Text("+${checklist.size - 3} more checklist item(s)", style = MaterialTheme.typography.labelSmall, color = SignalBlue)
                }
            }
        }

        Spacer(Modifier.height(8.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            if (entry.isQuickIdea) StatusPill("IDEA", WarningAmber, WarningAmber.copy(alpha = 0.14f))
            if (entry.isDailyReview) StatusPill("DAILY REVIEW", MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.primaryContainer)
            StatusPill(
                text = "${entry.emotionalState} · M${entry.mood} C${entry.confidence} F${entry.focus}",
                textColor = SignalBlue,
                backgroundColor = SignalBlue.copy(alpha = 0.14f)
            )
            if (linkedCycleNum != null) StatusPill("Cycle #$linkedCycleNum", SignalBlue, SignalBlue.copy(alpha = 0.14f))
            if (linkedTrade != null) StatusPill("${linkedTrade.instrument} (${linkedTrade.direction})", MaterialTheme.colorScheme.onSurfaceVariant, MaterialTheme.colorScheme.surfaceVariant)
            linkedSetups.forEach { s -> StatusPill("Setup: ${s.title}", LavenderAccent, VioletPrimary.copy(alpha = 0.16f)) }
            linkedReferences.forEach { r -> StatusPill("Ref: ${r.title}", ProfitGreen, ProfitGreen.copy(alpha = 0.12f)) }
            if (entry.linkedStrategy.isNotBlank()) StatusPill(entry.linkedStrategy, MaterialTheme.colorScheme.onSurfaceVariant, MaterialTheme.colorScheme.surfaceVariant)
            entry.tags.forEach { tag -> StatusPill(tag, MaterialTheme.colorScheme.onSurfaceVariant, MaterialTheme.colorScheme.surfaceVariant) }
        }

        if (entry.photoPaths.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                entry.photoPaths.forEachIndexed { idx, rel ->
                    val file = remember(rel) { runCatching { mediaStoreHelper.resolveFile(rel) }.getOrNull() }
                    if (file != null && file.exists()) {
                        AsyncImage(
                            model = file,
                            contentDescription = "Journal photo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(60.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onOpenImage(idx) }
                        )
                    }
                }
            }
        }

        if (attachments.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                attachments.forEach { att ->
                    Surface(
                        modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable { onOpenAttachment(att) },
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Row(modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Description, contentDescription = null, tint = SignalBlue, modifier = Modifier.size(16.dp))
                            Text(att.displayName, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }

        if (linkedVoiceNotes.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            linkedVoiceNotes.forEach { vn ->
                val isPlaying = playbackState.playingNoteId == vn.id && playbackState.isPlaying
                Surface(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp).clip(RoundedCornerShape(8.dp)).clickable { onToggleVoice(vn) },
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow, contentDescription = "Play voice attachment", tint = SignalBlue, modifier = Modifier.size(18.dp))
                        Text("${vn.title} (${IstDateUtils.formatDurationHms(vn.durationMs)})", style = MonoSmallStyle, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                    }
                }
            }
        }

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            TextButton(onClick = onRecordAttachedVoice, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)) {
                Icon(Icons.Default.Mic, contentDescription = null, modifier = Modifier.size(16.dp), tint = SignalBlue)
                Spacer(Modifier.width(4.dp))
                Text("Voice", color = SignalBlue, maxLines = 1, softWrap = false)
            }
            TextButton(onClick = onEdit, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)) {
                Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Edit", maxLines = 1, softWrap = false)
            }
            TextButton(onClick = onDelete, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)) {
                Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(16.dp), tint = LossRed)
                Spacer(Modifier.width(4.dp))
                Text("Delete", color = LossRed, maxLines = 1, softWrap = false)
            }
        }
    }
}

@Composable
private fun VoiceNoteCard(
    note: VoiceNoteEntity,
    linkedCycleNum: Int?,
    playbackState: PlaybackUiState,
    onTogglePlay: () -> Unit,
    onSeek: (Long) -> Unit,
    onCycleSpeed: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit
) {
    val isActive = playbackState.playingNoteId == note.id
    val isPlaying = isActive && playbackState.isPlaying
    val duration = if (isActive && playbackState.durationMs > 0L) playbackState.durationMs else note.durationMs.coerceAtLeast(1000L)
    val position = if (isActive) playbackState.positionMs.coerceIn(0L, duration) else 0L

    TerminalCard(
        modifier = Modifier.fillMaxWidth().testTag("voice_note_card_${note.id}"),
        borderColor = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
        contentPadding = PaddingValues(14.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Surface(
                modifier = Modifier.size(48.dp).clip(CircleShape).clickable(onClick = onTogglePlay),
                shape = CircleShape,
                color = if (isPlaying) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, if (isPlaying) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = if (isPlaying) "Pause audio" else "Play audio",
                        tint = if (isPlaying) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary
                    )
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(note.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    text = buildString {
                        append(IstDateUtils.formatIsoDisplay(note.dateIso))
                        append(" · ")
                        append(IstDateUtils.formatDurationHms(duration))
                        if (linkedCycleNum != null) append(" · Cycle #$linkedCycleNum")
                    },
                    style = MonoSmallStyle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Surface(
                modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable(onClick = onCycleSpeed),
                shape = RoundedCornerShape(8.dp),
                color = SignalBlue.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, SignalBlue.copy(alpha = 0.4f))
            ) {
                Text("${playbackState.speed}x", style = MonoSmallStyle, color = SignalBlue, modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp))
            }
        }

        Spacer(Modifier.height(6.dp))
        Slider(
            value = position.toFloat(),
            onValueChange = { if (isActive) onSeek(it.toLong()) },
            valueRange = 0f..duration.toFloat(),
            enabled = isActive,
            colors = SliderDefaults.colors(thumbColor = MaterialTheme.colorScheme.primary, activeTrackColor = MaterialTheme.colorScheme.primary)
        )

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "${IstDateUtils.formatDurationHms(position)} / ${IstDateUtils.formatDurationHms(duration)}",
                style = MonoSmallStyle,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Row {
                TextButton(onClick = onRename, contentPadding = PaddingValues(horizontal = 8.dp)) { Text("Rename", maxLines = 1, softWrap = false) }
                TextButton(onClick = onDelete, contentPadding = PaddingValues(horizontal = 8.dp)) { Text("Delete", color = LossRed, maxLines = 1, softWrap = false) }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun JournalEditorSheet(
    editingEntry: JournalEntryEntity?,
    useDailyTemplate: Boolean,
    initialCategory: String = "Daily Journal",
    initialPreAttachedPhotos: List<String> = emptyList(),
    cycles: List<CycleEntity>,
    trades: List<TradeEntity>,
    setupModels: List<SetupModelEntity>,
    references: List<ReferenceItemEntity>,
    settings: SettingsEntity,
    mediaStoreHelper: MediaStoreHelper,
    onLoadDraft: suspend () -> String?,
    onSaveDraft: (String) -> Unit,
    onClearDraft: () -> Unit,
    onImportImage: suspend (Uri) -> String?,
    onImportDocument: suspend (Uri) -> ImportedDocInfo?,
    onCreateCameraUri: () -> Pair<Uri, File>,
    onCommitCameraPhoto: suspend (File) -> String?,
    onOpenImageAnnotator: (List<String>, Int) -> Unit,
    onSaveEntry: (JournalEntryEntity) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val templateText = remember(settings.reviewPrompts) {
        settings.reviewPrompts.joinToString("\n\n") { "## $it\n- " }
    }

    val entryKey: Long = editingEntry?.id ?: -1L
    val defaults = remember(entryKey, useDailyTemplate, initialCategory, templateText, settings.timezoneId, initialPreAttachedPhotos) {
        buildJournalEditorDefaults(editingEntry, useDailyTemplate, initialCategory, templateText, settings.timezoneId, initialPreAttachedPhotos)
    }

    var dateIso by remember(entryKey) { mutableStateOf(defaults.dateIso) }
    var category by remember(entryKey, initialCategory, useDailyTemplate) { mutableStateOf(defaults.category) }
    var folder by remember(entryKey) { mutableStateOf(defaults.folder) }
    var isPinned by remember(entryKey) { mutableStateOf(defaults.isPinned) }
    var isQuickIdea by remember(entryKey, initialCategory) { mutableStateOf(defaults.isQuickIdea) }
    var title by remember(entryKey, useDailyTemplate, initialCategory) { mutableStateOf(defaults.title) }
    var mood by remember(entryKey) { mutableIntStateOf(defaults.mood) }
    var confidence by remember(entryKey) { mutableIntStateOf(defaults.confidence) }
    var energy by remember(entryKey) { mutableIntStateOf(defaults.energy) }
    var focus by remember(entryKey) { mutableIntStateOf(defaults.focus) }
    var emotionalState by remember(entryKey) { mutableStateOf(defaults.emotionalState) }
    var linkedStrategy by remember(entryKey) { mutableStateOf(defaults.linkedStrategy) }

    var body by remember(entryKey, useDailyTemplate) { mutableStateOf(defaults.body) }
    var previewMarkdown by remember { mutableStateOf(false) }
    var tagsInput by remember(entryKey) { mutableStateOf(defaults.tagsInput) }
    var linkedCycleId by remember(entryKey) { mutableStateOf(defaults.linkedCycleId) }
    var linkedTradeId by remember(entryKey) { mutableStateOf(defaults.linkedTradeId) }
    var linkedSetupIds by remember(entryKey) { mutableStateOf(defaults.linkedSetupIds) }
    var linkedRefIds by remember(entryKey) { mutableStateOf(defaults.linkedRefIds) }
    var checklist by remember(entryKey) { mutableStateOf(defaults.checklist) }
    var newChecklistText by remember { mutableStateOf("") }
    var attachments by remember(entryKey) { mutableStateOf(defaults.attachments) }
    var photoPaths by remember(entryKey) { mutableStateOf(defaults.photoPaths) }
    var isDailyReview by remember(entryKey, useDailyTemplate) { mutableStateOf(defaults.isDailyReview) }
    var restoredDraftBanner by remember { mutableStateOf(false) }

    var showCycleMenu by remember { mutableStateOf(false) }
    var showTradeMenu by remember { mutableStateOf(false) }
    var showStrategyMenu by remember { mutableStateOf(false) }
    var pendingCameraFile by remember { mutableStateOf<File?>(null) }

    LaunchedEffect(entryKey, useDailyTemplate) {
        if (editingEntry == null && !useDailyTemplate) {
            val raw = onLoadDraft()
            if (!raw.isNullOrBlank()) {
                try {
                    val obj = JSONObject(raw)
                    val dTitle = obj.optString("title", "")
                    val dBody = obj.optString("body", "")
                    if (dTitle.isNotBlank() || dBody.isNotBlank()) {
                        title = dTitle
                        body = dBody
                        mood = obj.optInt("mood", 3)
                        tagsInput = obj.optString("tags", "")
                        restoredDraftBanner = true
                    }
                } catch (_: Exception) {}
            }
        }
    }

    LaunchedEffect(title, body, mood, tagsInput) {
        if (editingEntry == null && (title.isNotBlank() || body.isNotBlank())) {
            delay(600L)
            val json = JSONObject().apply {
                put("title", title); put("body", body); put("mood", mood); put("tags", tagsInput)
            }.toString()
            onSaveDraft(json)
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            scope.launch {
                val saved = onImportImage(uri)
                if (saved != null) photoPaths = photoPaths + saved
            }
        }
    }
    val docPickerLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                val info = onImportDocument(uri)
                if (info != null) {
                    attachments = attachments + AttachmentRecord(
                        path = info.relativePath,
                        displayName = info.displayName,
                        mimeType = info.mimeType,
                        sizeBytes = info.sizeBytes
                    )
                }
            }
        }
    }
    val takePictureLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { success ->
        val file = pendingCameraFile
        if (success && file != null) {
            scope.launch {
                val saved = onCommitCameraPhoto(file)
                if (saved != null) photoPaths = photoPaths + saved
            }
        }
        pendingCameraFile = null
    }
    val cameraPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            BacktestApplication.suppressNextForegroundTrigger()
            val (uri, file) = onCreateCameraUri()
            pendingCameraFile = file
            takePictureLauncher.launch(uri)
        }
    }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .imePadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = if (editingEntry == null) "New Journal Note" else "Edit Journal Note",
                    style = MaterialTheme.typography.headlineSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = { isPinned = !isPinned }) {
                    Icon(
                        imageVector = if (isPinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                        contentDescription = "Pin",
                        tint = if (isPinned) LavenderAccent else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = { isQuickIdea = !isQuickIdea }) {
                    Icon(
                        imageVector = if (isQuickIdea) Icons.Filled.Lightbulb else Icons.Outlined.Lightbulb,
                        contentDescription = "Quick Idea",
                        tint = if (isQuickIdea) WarningAmber else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (restoredDraftBanner) {
                    TextButton(onClick = { title = ""; body = ""; tagsInput = ""; restoredDraftBanner = false; onClearDraft() }, contentPadding = PaddingValues(horizontal = 8.dp)) {
                        Text("Clear Draft", color = WarningAmber, maxLines = 1, softWrap = false)
                    }
                }
            }

            if (restoredDraftBanner) {
                Text("Autosaved local draft restored.", style = MaterialTheme.typography.bodySmall, color = SignalBlue)
            }

            // Folder selector
            OutlinedTextField(
                value = folder,
                onValueChange = { folder = it },
                label = { Text("Folder") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("General", "Pre-market", "Post-market", "Setups", "Psychology", "Ideas").forEach { fld ->
                    FilterChip(selected = folder == fld, onClick = { folder = fld }, label = { Text(fld) })
                }
            }

            // Category chips
            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                JournalEntryEntity.CATEGORIES.forEach { cat ->
                    FilterChip(
                        selected = category == cat,
                        onClick = {
                            category = cat
                            if (cat == "Daily Review") isDailyReview = true
                            if (cat == "Idea Inbox") isQuickIdea = true
                        },
                        label = { Text(cat) }
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = dateIso, onValueChange = { dateIso = it }, label = { Text("Date (YYYY-MM-DD)") }, singleLine = true, modifier = Modifier.weight(1.1f))
                OutlinedButton(
                    onClick = {
                        isDailyReview = true
                        category = "Daily Review"
                        body = if (body.isBlank()) templateText else "$body\n\n$templateText"
                    },
                    modifier = Modifier.height(56.dp).weight(0.95f),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp)
                ) { Text("Prompts", maxLines = 1, overflow = TextOverflow.Ellipsis) }
            }

            OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("journal_title_input"))

            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("Calm", "Focused", "Confident", "FOMO", "Impatient", "Frustrated", "Tired").forEach { st ->
                    FilterChip(selected = emotionalState == st, onClick = { emotionalState = st }, label = { Text(st) })
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CompactRatingPicker("Mood", mood, Modifier.weight(1f)) { mood = it }
                CompactRatingPicker("Conf", confidence, Modifier.weight(1f)) { confidence = it }
                CompactRatingPicker("Energy", energy, Modifier.weight(1f)) { energy = it }
                CompactRatingPicker("Focus", focus, Modifier.weight(1f)) { focus = it }
            }

            // Markdown formatting bar + Preview toggle
            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                FilterChip(
                    selected = previewMarkdown,
                    onClick = { previewMarkdown = !previewMarkdown },
                    label = { Text(if (previewMarkdown) "Edit" else "Preview MD") }
                )
                listOf(
                    "H1" to "\n# ",
                    "H2" to "\n## ",
                    "Bold" to "**text**",
                    "Bullet" to "\n- ",
                    "Quote" to "\n> ",
                    "Code" to "`code`"
                ).forEach { (label, snippet) ->
                    Surface(
                        modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable {
                            previewMarkdown = false
                            body = if (body.isBlank()) snippet.trimStart('\n') else "$body$snippet"
                        },
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Text(label, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp))
                    }
                }
            }

            if (previewMarkdown) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Box(modifier = Modifier.padding(12.dp)) {
                        if (body.isBlank()) Text("Nothing to preview.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        else MarkdownTextView(markdown = body)
                    }
                }
            } else {
                OutlinedTextField(
                    value = body,
                    onValueChange = { body = it },
                    label = { Text("Markdown Reflection / Notes") },
                    minLines = 5,
                    maxLines = 12,
                    modifier = Modifier.fillMaxWidth().testTag("journal_body_input")
                )
            }

            // Interactive Checklist Builder
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Action Checklist (${checklist.size})", style = MaterialTheme.typography.labelMedium, color = LavenderAccent)
                    checklist.forEachIndexed { idx, item ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = item.checked,
                                onCheckedChange = { chk ->
                                    val copy = checklist.toMutableList()
                                    copy[idx] = item.copy(checked = chk)
                                    checklist = copy
                                }
                            )
                            Text(item.text, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                            IconButton(onClick = { checklist = checklist.filterIndexed { i, _ -> i != idx } }, modifier = Modifier.size(32.dp)) {
                                Icon(Icons.Default.Close, contentDescription = "Remove checklist item", modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = newChecklistText,
                            onValueChange = { newChecklistText = it },
                            label = { Text("Add checklist item") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = {
                            if (newChecklistText.isNotBlank()) {
                                checklist = checklist + ChecklistItemRecord(text = newChecklistText.trim(), checked = false)
                                newChecklistText = ""
                            }
                        }) {
                            Icon(Icons.Default.Add, contentDescription = "Add checklist item")
                        }
                    }
                }
            }

            OutlinedTextField(value = tagsInput, onValueChange = { tagsInput = it }, label = { Text("Tags (comma separated)") }, singleLine = true, modifier = Modifier.fillMaxWidth())

            // Optional links: Cycle, Trade, Strategy
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(modifier = Modifier.weight(1f)) {
                    val linkedCycle = cycles.firstOrNull { it.id == linkedCycleId }
                    OutlinedButton(onClick = { showCycleMenu = true }, modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(horizontal = 6.dp)) {
                        Text(linkedCycle?.let { "Cycle #${it.cycleNumber}" } ?: "Cycle", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    DropdownMenu(expanded = showCycleMenu, onDismissRequest = { showCycleMenu = false }) {
                        DropdownMenuItem(text = { Text("No Cycle") }, onClick = { linkedCycleId = null; showCycleMenu = false })
                        cycles.forEach { c -> DropdownMenuItem(text = { Text("Cycle #${c.cycleNumber}") }, onClick = { linkedCycleId = c.id; showCycleMenu = false }) }
                    }
                }
                Box(modifier = Modifier.weight(1f)) {
                    val linkedTrade = trades.firstOrNull { it.id == linkedTradeId }
                    OutlinedButton(onClick = { showTradeMenu = true }, modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(horizontal = 6.dp)) {
                        Text(linkedTrade?.let { "${it.instrument} ${it.historicalDateIso.takeLast(5)}" } ?: "Trade", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    DropdownMenu(expanded = showTradeMenu, onDismissRequest = { showTradeMenu = false }) {
                        DropdownMenuItem(text = { Text("No Trade") }, onClick = { linkedTradeId = null; showTradeMenu = false })
                        trades.take(25).forEach { t -> DropdownMenuItem(text = { Text("${t.historicalDateIso} · ${t.instrument}") }, onClick = { linkedTradeId = t.id; showTradeMenu = false }) }
                    }
                }
                Box(modifier = Modifier.weight(1f)) {
                    OutlinedButton(onClick = { showStrategyMenu = true }, modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(horizontal = 6.dp)) {
                        Text(linkedStrategy.ifBlank { "Strategy" }, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    DropdownMenu(expanded = showStrategyMenu, onDismissRequest = { showStrategyMenu = false }) {
                        DropdownMenuItem(text = { Text("No Strategy") }, onClick = { linkedStrategy = ""; showStrategyMenu = false })
                        settings.strategies.forEach { st -> DropdownMenuItem(text = { Text(st) }, onClick = { linkedStrategy = st; showStrategyMenu = false }) }
                    }
                }
            }

            if (setupModels.isNotEmpty()) {
                Text("Link Playbook Setups (optional)", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    setupModels.forEach { s ->
                        val sel = s.id in linkedSetupIds
                        FilterChip(
                            selected = sel,
                            onClick = { linkedSetupIds = if (sel) linkedSetupIds - s.id else linkedSetupIds + s.id },
                            label = { Text(s.title) }
                        )
                    }
                }
            }

            if (references.isNotEmpty()) {
                Text("Link Reference Items (optional)", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    references.take(12).forEach { r ->
                        val sel = r.id in linkedRefIds
                        FilterChip(
                            selected = sel,
                            onClick = { linkedRefIds = if (sel) linkedRefIds - r.id else linkedRefIds + r.id },
                            label = { Text(r.title, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                        )
                    }
                }
            }

            // Media & Document pickers
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = {
                        BacktestApplication.suppressNextForegroundTrigger()
                        photoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 6.dp)
                ) {
                    Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Gallery", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                OutlinedButton(
                    onClick = {
                        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
                        BacktestApplication.suppressNextForegroundTrigger()
                        if (granted) {
                            val (uri, file) = onCreateCameraUri()
                            pendingCameraFile = file
                            takePictureLauncher.launch(uri)
                        } else cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                    },
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 6.dp)
                ) {
                    Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Camera", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                OutlinedButton(
                    onClick = {
                        BacktestApplication.suppressNextForegroundTrigger()
                        docPickerLauncher.launch(arrayOf("application/pdf", "*/*"))
                    },
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 6.dp)
                ) {
                    Icon(Icons.Default.AttachFile, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("PDF/Doc", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }

            if (photoPaths.isNotEmpty()) {
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    photoPaths.forEachIndexed { idx, rel ->
                        val file = remember(rel) { runCatching { mediaStoreHelper.resolveFile(rel) }.getOrNull() }
                        Box(modifier = Modifier.size(78.dp)) {
                            if (file != null && file.exists()) {
                                AsyncImage(
                                    model = file,
                                    contentDescription = "Journal photo",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.size(78.dp).clip(RoundedCornerShape(8.dp)).clickable { onOpenImageAnnotator(photoPaths, idx) }
                                )
                            }
                            Box(
                                modifier = Modifier.align(Alignment.TopEnd).padding(3.dp).size(22.dp).clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.background.copy(alpha = 0.85f))
                                    .clickable { photoPaths = photoPaths - rel },
                                contentAlignment = Alignment.Center
                            ) { Icon(Icons.Default.Close, contentDescription = "Remove", modifier = Modifier.size(14.dp)) }
                        }
                    }
                }
            }

            if (attachments.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    attachments.forEach { att ->
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Default.Description, contentDescription = null, tint = SignalBlue, modifier = Modifier.size(18.dp))
                            Text(att.displayName, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            IconButton(onClick = { attachments = attachments - att }, modifier = Modifier.size(30.dp)) {
                                Icon(Icons.Default.Close, contentDescription = "Remove file", modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }

            Button(
                onClick = {
                    val now = IstDateUtils.nowMs()
                    val tagsList = tagsInput.split(",").map { it.trim() }.filter { it.isNotEmpty() }.distinct()
                    val validDate = if (IstDateUtils.isValidIsoDate(dateIso)) dateIso.trim() else IstDateUtils.todayIstIso(now, settings.timezoneId)
                    onSaveEntry(
                        JournalEntryEntity(
                            id = editingEntry?.id ?: 0L,
                            dateIso = validDate,
                            createdAtMs = editingEntry?.createdAtMs ?: now,
                            updatedAtMs = now,
                            title = title.trim().ifBlank { "$category — ${IstDateUtils.formatIsoShort(validDate)}" },
                            mood = mood,
                            body = body.trim(),
                            tagsJson = JsonListCodec.encodeStringList(tagsList),
                            linkedCycleId = linkedCycleId,
                            linkedTradeId = linkedTradeId,
                            photoPathsJson = JsonListCodec.encodeStringList(photoPaths),
                            isDailyReview = isDailyReview,
                            category = category,
                            confidence = confidence,
                            energy = energy,
                            focus = focus,
                            emotionalState = emotionalState,
                            linkedStrategy = linkedStrategy,
                            folder = folder.trim().ifBlank { "General" },
                            isPinned = isPinned,
                            isQuickIdea = isQuickIdea,
                            checklistJson = JournalEntryEntity.encodeChecklist(checklist),
                            attachmentPathsJson = JournalEntryEntity.encodeAttachments(attachments),
                            linkedSetupIdsJson = JsonListCodec.encodeStringList(linkedSetupIds.map { it.toString() }),
                            linkedReferenceIdsJson = JsonListCodec.encodeStringList(linkedRefIds.map { it.toString() })
                        )
                    )
                    onDismiss()
                },
                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("save_journal_button"),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(if (editingEntry == null) "SAVE ENTRY" else "UPDATE ENTRY", fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun CompactRatingPicker(label: String, value: Int, modifier: Modifier = Modifier, onChange: (Int) -> Unit) {
    Surface(
        modifier = modifier.clip(RoundedCornerShape(10.dp)).clickable { onChange(if (value >= 5) 1 else value + 1) },
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, letterSpacing = 0.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "$value/5",
                style = MonoMediumStyle.copy(fontSize = 16.sp),
                color = SignalBlue,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VoiceRecorderSheet(
    recorderState: RecorderUiState,
    activeCycle: CycleEntity?,
    initialCycleId: Long? = null,
    onStartRecording: () -> Boolean,
    onPauseRecording: () -> Unit,
    onResumeRecording: () -> Unit,
    onStopAndSave: (title: String, linkedCycleId: Long?) -> Unit,
    onCancelRecording: () -> Unit,
    onClearError: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var noteTitle by remember { mutableStateOf("") }
    var linkToCycle by remember { mutableStateOf(initialCycleId != null || activeCycle != null) }
    var permissionDeniedMsg by remember { mutableStateOf<String?>(null) }

    val micPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            permissionDeniedMsg = null
            onStartRecording()
        } else {
            permissionDeniedMsg = "Microphone permission was denied. Enable Microphone permission in Android Settings to record voice notes."
        }
    }

    ModalBottomSheet(
        onDismissRequest = {
            if (recorderState.status != RecorderStatus.IDLE) onCancelRecording()
            onDismiss()
        },
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).navigationBarsPadding().imePadding(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text("Record Voice Note", style = MaterialTheme.typography.headlineSmall)
            OutlinedTextField(
                value = noteTitle,
                onValueChange = { noteTitle = it },
                label = { Text("Voice Note Title (optional)") },
                placeholder = { Text("e.g. Debrief Note") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            val targetCycleId = initialCycleId ?: activeCycle?.id
            if (targetCycleId != null) {
                FilterChip(
                    selected = linkToCycle,
                    onClick = { linkToCycle = !linkToCycle },
                    label = { Text("Link to Cycle #${activeCycle?.cycleNumber ?: targetCycleId}") },
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = SignalBlue.copy(alpha = 0.16f), selectedLabelColor = SignalBlue)
                )
            }
            Text(
                text = IstDateUtils.formatDurationHms(recorderState.elapsedMs),
                style = MonoLargeStyle.copy(fontSize = 36.sp),
                color = when (recorderState.status) {
                    RecorderStatus.RECORDING -> LossRed
                    RecorderStatus.PAUSED -> WarningAmber
                    RecorderStatus.IDLE -> MaterialTheme.colorScheme.onSurfaceVariant
                }
            )
            Text(
                text = when (recorderState.status) {
                    RecorderStatus.RECORDING -> "Recording AAC audio locally..."
                    RecorderStatus.PAUSED -> "Recording paused"
                    RecorderStatus.IDLE -> "Tap Record to start (microphone requested only now)"
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            permissionDeniedMsg?.let { msg ->
                Surface(shape = RoundedCornerShape(10.dp), color = WarningAmber.copy(alpha = 0.14f), border = BorderStroke(1.dp, WarningAmber)) {
                    Text(msg, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(12.dp))
                }
            }
            recorderState.error?.let { err -> Text(err, style = MaterialTheme.typography.bodySmall, color = LossRed) }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                when (recorderState.status) {
                    RecorderStatus.IDLE -> {
                        Button(
                            onClick = {
                                onClearError()
                                val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                                if (granted) {
                                    permissionDeniedMsg = null
                                    onStartRecording()
                                } else {
                                    BacktestApplication.suppressNextForegroundTrigger()
                                    micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                }
                            },
                            modifier = Modifier.fillMaxWidth().height(54.dp).testTag("voice_start_record_button"),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = LossRed, contentColor = MaterialTheme.colorScheme.onError)
                        ) {
                            Icon(Icons.Default.Mic, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("START RECORDING", fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    RecorderStatus.RECORDING -> {
                        OutlinedButton(
                            onClick = onPauseRecording,
                            modifier = Modifier.weight(1f).height(52.dp),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp),
                            border = BorderStroke(1.dp, WarningAmber),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = WarningAmber)
                        ) {
                            Icon(Icons.Default.Pause, contentDescription = null); Spacer(Modifier.width(4.dp)); Text("Pause", maxLines = 1, softWrap = false)
                        }
                        Button(
                            onClick = { onStopAndSave(noteTitle, if (linkToCycle) targetCycleId else null); onDismiss() },
                            modifier = Modifier.weight(1f).height(52.dp),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp)
                        ) {
                            Icon(Icons.Default.Stop, contentDescription = null); Spacer(Modifier.width(4.dp)); Text("Stop & Save", fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    RecorderStatus.PAUSED -> {
                        OutlinedButton(
                            onClick = onResumeRecording,
                            modifier = Modifier.weight(1f).height(52.dp),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp)
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null); Spacer(Modifier.width(4.dp)); Text("Resume", maxLines = 1, softWrap = false)
                        }
                        Button(
                            onClick = { onStopAndSave(noteTitle, if (linkToCycle) targetCycleId else null); onDismiss() },
                            modifier = Modifier.weight(1f).height(52.dp),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp)
                        ) {
                            Icon(Icons.Default.Stop, contentDescription = null); Spacer(Modifier.width(4.dp)); Text("Save", fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                        }
                    }
                }
            }
            if (recorderState.status != RecorderStatus.IDLE) {
                TextButton(onClick = { onCancelRecording(); onDismiss() }) { Text("Discard Recording", color = LossRed) }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

private data class JournalEditorDefaults(
    val dateIso: String,
    val category: String,
    val folder: String,
    val isPinned: Boolean,
    val isQuickIdea: Boolean,
    val title: String,
    val mood: Int,
    val confidence: Int,
    val energy: Int,
    val focus: Int,
    val emotionalState: String,
    val linkedStrategy: String,
    val body: String,
    val tagsInput: String,
    val linkedCycleId: Long?,
    val linkedTradeId: Long?,
    val linkedSetupIds: Set<Long>,
    val linkedRefIds: Set<Long>,
    val checklist: List<ChecklistItemRecord>,
    val attachments: List<AttachmentRecord>,
    val photoPaths: List<String>,
    val isDailyReview: Boolean
)

private fun buildJournalEditorDefaults(
    editingEntry: JournalEntryEntity?,
    useDailyTemplate: Boolean,
    initialCategory: String,
    templateText: String,
    timezoneId: String,
    preAttachedPhotos: List<String>
): JournalEditorDefaults {
    if (editingEntry == null) {
        val today = IstDateUtils.todayIstIso(timezoneId = timezoneId)
        val defaultTitle = when {
            useDailyTemplate -> "Daily Review — ${IstDateUtils.formatIsoShort(today)}"
            initialCategory == "Market Observation" -> "Market Observation — ${IstDateUtils.formatIsoShort(today)}"
            initialCategory == "Idea Inbox" -> "Quick Idea — ${IstDateUtils.formatIsoShort(today)}"
            else -> ""
        }
        return JournalEditorDefaults(
            dateIso = today,
            category = if (useDailyTemplate) "Daily Review" else initialCategory,
            folder = if (initialCategory == "Idea Inbox") "Ideas" else "General",
            isPinned = false,
            isQuickIdea = initialCategory == "Idea Inbox",
            title = defaultTitle,
            mood = 3,
            confidence = 3,
            energy = 3,
            focus = 3,
            emotionalState = "Calm",
            linkedStrategy = "",
            body = if (useDailyTemplate) templateText else "",
            tagsInput = "",
            linkedCycleId = null,
            linkedTradeId = null,
            linkedSetupIds = emptySet(),
            linkedRefIds = emptySet(),
            checklist = emptyList(),
            attachments = emptyList(),
            photoPaths = preAttachedPhotos,
            isDailyReview = useDailyTemplate
        )
    }
    return JournalEditorDefaults(
        dateIso = editingEntry.dateIso,
        category = editingEntry.category,
        folder = editingEntry.folder,
        isPinned = editingEntry.isPinned,
        isQuickIdea = editingEntry.isQuickIdea,
        title = editingEntry.title,
        mood = editingEntry.mood,
        confidence = editingEntry.confidence,
        energy = editingEntry.energy,
        focus = editingEntry.focus,
        emotionalState = editingEntry.emotionalState,
        linkedStrategy = editingEntry.linkedStrategy,
        body = editingEntry.body,
        tagsInput = editingEntry.tags.joinToString(", "),
        linkedCycleId = editingEntry.linkedCycleId,
        linkedTradeId = editingEntry.linkedTradeId,
        linkedSetupIds = editingEntry.linkedSetupIds.toSet(),
        linkedRefIds = editingEntry.linkedReferenceIds.toSet(),
        checklist = editingEntry.checklist(),
        attachments = editingEntry.attachments(),
        photoPaths = editingEntry.photoPaths + preAttachedPhotos,
        isDailyReview = editingEntry.isDailyReview
    )
}
