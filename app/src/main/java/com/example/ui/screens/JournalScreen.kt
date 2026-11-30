package com.example.ui.screens

import android.Manifest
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
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.example.data.local.CycleEntity
import com.example.data.local.JournalEntryEntity
import com.example.data.local.JsonListCodec
import com.example.data.local.SettingsEntity
import com.example.data.local.TradeEntity
import com.example.data.local.VoiceNoteEntity
import com.example.domain.IstDateUtils
import com.example.media.MediaStoreHelper
import com.example.media.PlaybackUiState
import com.example.media.RecorderStatus
import com.example.media.RecorderUiState
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.FullscreenImageViewerDialog
import com.example.ui.components.StatusPill
import com.example.ui.components.TerminalCard
import com.example.ui.theme.LossRed
import com.example.ui.theme.MonoLargeStyle
import com.example.ui.theme.MonoMediumStyle
import com.example.ui.theme.MonoSmallStyle
import com.example.ui.theme.TelemetryBlue
import com.example.ui.theme.WarningAmber
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.io.File

@Composable
fun JournalScreen(
    entries: List<JournalEntryEntity>,
    voiceNotes: List<VoiceNoteEntity>,
    cycles: List<CycleEntity>,
    trades: List<TradeEntity>,
    playbackState: PlaybackUiState,
    mediaStoreHelper: MediaStoreHelper,
    onAddEntry: (useDailyTemplate: Boolean, defaultCategory: String) -> Unit,
    onEditEntry: (JournalEntryEntity) -> Unit,
    onDeleteEntry: (JournalEntryEntity) -> Unit,
    onOpenVoiceRecorder: (linkedCycleId: Long?, linkedJournalId: Long?) -> Unit,
    onTogglePlayback: (VoiceNoteEntity) -> Unit,
    onSeekPlayback: (Long, Long) -> Unit,
    onCycleSpeed: () -> Unit,
    onRenameVoiceNote: (VoiceNoteEntity, String) -> Unit,
    onDeleteVoiceNote: (VoiceNoteEntity) -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Entries, 1 = Voice Notes
    var searchQuery by remember { mutableStateOf("") }
    var categoryFilter by remember { mutableStateOf<String?>(null) }
    var renamingNote by remember { mutableStateOf<VoiceNoteEntity?>(null) }
    var renameText by remember { mutableStateOf("") }
    var previewPhoto by remember { mutableStateOf<File?>(null) }

    val cyclesById = remember(cycles) { cycles.associateBy { it.id } }
    val tradesById = remember(trades) { trades.associateBy { it.id } }
    val voiceByJournal = remember(voiceNotes) { voiceNotes.groupBy { it.linkedJournalId } }

    val filteredEntries = remember(entries, searchQuery, categoryFilter) {
        val q = searchQuery.trim().lowercase()
        entries.filter { e ->
            (categoryFilter == null || e.category == categoryFilter) &&
                (q.isEmpty() ||
                    e.title.lowercase().contains(q) ||
                    e.body.lowercase().contains(q) ||
                    e.category.lowercase().contains(q) ||
                    e.emotionalState.lowercase().contains(q) ||
                    e.dateIso.lowercase().contains(q) ||
                    e.tags.any { it.lowercase().contains(q) })
        }
    }

    val filteredVoiceNotes = remember(voiceNotes, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) voiceNotes else voiceNotes.filter { v ->
            v.title.lowercase().contains(q) || v.dateIso.lowercase().contains(q)
        }
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 108.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Entries (${entries.size})", "Voice Notes (${voiceNotes.size})").forEachIndexed { idx, label ->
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
                        placeholder = { Text(if (selectedTab == 0) "Search entries, categories, moods, tags..." else "Search voice notes...") },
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
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            FilterChip(
                                selected = categoryFilter == null,
                                onClick = { categoryFilter = null },
                                label = { Text("All") }
                            )
                            JournalEntryEntity.CATEGORIES.forEach { cat ->
                                FilterChip(
                                    selected = categoryFilter == cat,
                                    onClick = { categoryFilter = if (categoryFilter == cat) null else cat },
                                    label = { Text(cat) }
                                )
                            }
                        }

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { onAddEntry(true, "Daily Review") },
                                modifier = Modifier.weight(1f).height(46.dp).testTag("daily_review_template_button"),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp)
                            ) {
                                Text("Daily Review", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            OutlinedButton(
                                onClick = { onAddEntry(false, "Market Observation") },
                                modifier = Modifier.weight(1f).height(46.dp),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp)
                            ) {
                                Text("+ Observation", maxLines = 1, overflow = TextOverflow.Ellipsis)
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
                if (filteredEntries.isEmpty()) {
                    item {
                        EmptyStatePanel(
                            icon = Icons.Default.Book,
                            title = if (entries.isEmpty()) "No Journal Entries Yet" else "No Matching Entries",
                            subtitle = "Capture market observations, trading psychology, post-trade analysis, or your guided daily review.",
                            actionLabel = if (entries.isEmpty()) "New Journal Entry" else null,
                            onAction = if (entries.isEmpty()) ({ onAddEntry(false, "General Notes") }) else null
                        )
                    }
                } else {
                    items(filteredEntries, key = { it.id }) { entry ->
                        JournalEntryCard(
                            entry = entry,
                            linkedCycleNum = entry.linkedCycleId?.let { cyclesById[it]?.cycleNumber },
                            linkedTrade = entry.linkedTradeId?.let { tradesById[it] },
                            linkedVoiceNotes = voiceByJournal[entry.id].orEmpty(),
                            playbackState = playbackState,
                            mediaStoreHelper = mediaStoreHelper,
                            onEdit = { onEditEntry(entry) },
                            onDelete = { onDeleteEntry(entry) },
                            onRecordAttachedVoice = { onOpenVoiceRecorder(entry.linkedCycleId, entry.id) },
                            onToggleVoice = onTogglePlayback,
                            onPreviewPhoto = { previewPhoto = it }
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
                            subtitle = "Record quick debrief audio notes in AAC (.m4a) locally on your device.",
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

    previewPhoto?.let { file ->
        FullscreenImageViewerDialog(imageFile = file, stage = "Journal Photo", onDismiss = { previewPhoto = null })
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
    linkedVoiceNotes: List<VoiceNoteEntity>,
    playbackState: PlaybackUiState,
    mediaStoreHelper: MediaStoreHelper,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onRecordAttachedVoice: () -> Unit,
    onToggleVoice: (VoiceNoteEntity) -> Unit,
    onPreviewPhoto: (File) -> Unit
) {
    TerminalCard(
        modifier = Modifier.fillMaxWidth().testTag("journal_card_${entry.id}"),
        onClick = onEdit,
        contentPadding = PaddingValues(14.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = entry.title.ifBlank { "Untitled Reflection" },
                style = MaterialTheme.typography.titleMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${IstDateUtils.formatIsoDisplay(entry.dateIso)} · ${entry.category}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        if (entry.body.isNotBlank()) {
            Spacer(Modifier.height(8.dp))
            Text(text = entry.body, style = MaterialTheme.typography.bodyMedium, maxLines = 4, overflow = TextOverflow.Ellipsis)
        }

        Spacer(Modifier.height(8.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            StatusPill(
                text = "${entry.emotionalState} · M${entry.mood} C${entry.confidence} F${entry.focus}",
                textColor = TelemetryBlue,
                backgroundColor = TelemetryBlue.copy(alpha = 0.14f)
            )
            if (entry.isDailyReview) StatusPill("DAILY REVIEW", MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.primaryContainer)
            if (linkedCycleNum != null) StatusPill("Cycle #$linkedCycleNum", TelemetryBlue, TelemetryBlue.copy(alpha = 0.14f))
            if (linkedTrade != null) StatusPill("${linkedTrade.instrument} (${linkedTrade.direction})", MaterialTheme.colorScheme.onSurfaceVariant, MaterialTheme.colorScheme.surfaceVariant)
            if (entry.linkedStrategy.isNotBlank()) StatusPill(entry.linkedStrategy, MaterialTheme.colorScheme.onSurfaceVariant, MaterialTheme.colorScheme.surfaceVariant)
            entry.tags.forEach { tag -> StatusPill(tag, MaterialTheme.colorScheme.onSurfaceVariant, MaterialTheme.colorScheme.surfaceVariant) }
        }

        if (entry.photoPaths.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                entry.photoPaths.take(4).forEach { rel ->
                    val file = remember(rel) { runCatching { mediaStoreHelper.resolveFile(rel) }.getOrNull() }
                    if (file != null && file.exists()) {
                        AsyncImage(
                            model = file,
                            contentDescription = "Journal photo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.size(54.dp).clip(RoundedCornerShape(8.dp)).clickable { onPreviewPhoto(file) }
                        )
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
                        Icon(if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow, contentDescription = "Play voice attachment", tint = TelemetryBlue, modifier = Modifier.size(18.dp))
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
                Icon(Icons.Default.Mic, contentDescription = null, modifier = Modifier.size(16.dp), tint = TelemetryBlue)
                Spacer(Modifier.width(4.dp))
                Text("Voice", color = TelemetryBlue, maxLines = 1, softWrap = false)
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
                color = TelemetryBlue.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, TelemetryBlue.copy(alpha = 0.4f))
            ) {
                Text("${playbackState.speed}x", style = MonoSmallStyle, color = TelemetryBlue, modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp))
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JournalEditorSheet(
    editingEntry: JournalEntryEntity?,
    useDailyTemplate: Boolean,
    initialCategory: String = "General Notes",
    cycles: List<CycleEntity>,
    trades: List<TradeEntity>,
    settings: SettingsEntity,
    mediaStoreHelper: MediaStoreHelper,
    onLoadDraft: suspend () -> String?,
    onSaveDraft: (String) -> Unit,
    onClearDraft: () -> Unit,
    onImportImage: suspend (Uri) -> String?,
    onCreateCameraUri: () -> Pair<Uri, File>,
    onCommitCameraPhoto: suspend (File) -> String?,
    onSaveEntry: (JournalEntryEntity) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val templateText = remember(settings.reviewPrompts) {
        settings.reviewPrompts.joinToString("\n\n") { "$it\n- " }
    }

    val entryKey: Long = editingEntry?.id ?: -1L
    val defaults = remember(entryKey, useDailyTemplate, initialCategory, templateText, settings.timezoneId) {
        buildJournalEditorDefaults(editingEntry, useDailyTemplate, initialCategory, templateText, settings.timezoneId)
    }

    var dateIso by remember(entryKey) { mutableStateOf(defaults.dateIso) }
    var category by remember(entryKey, initialCategory, useDailyTemplate) { mutableStateOf(defaults.category) }
    var title by remember(entryKey, useDailyTemplate, initialCategory) { mutableStateOf(defaults.title) }
    var mood by remember(entryKey) { mutableIntStateOf(defaults.mood) }
    var confidence by remember(entryKey) { mutableIntStateOf(defaults.confidence) }
    var energy by remember(entryKey) { mutableIntStateOf(defaults.energy) }
    var focus by remember(entryKey) { mutableIntStateOf(defaults.focus) }
    var emotionalState by remember(entryKey) { mutableStateOf(defaults.emotionalState) }
    var linkedStrategy by remember(entryKey) { mutableStateOf(defaults.linkedStrategy) }

    var body by remember(entryKey, useDailyTemplate) { mutableStateOf(defaults.body) }
    var tagsInput by remember(entryKey) { mutableStateOf(defaults.tagsInput) }
    var linkedCycleId by remember(entryKey) { mutableStateOf(defaults.linkedCycleId) }
    var linkedTradeId by remember(entryKey) { mutableStateOf(defaults.linkedTradeId) }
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
                    text = if (editingEntry == null) "New Journal Entry" else "Edit Journal Entry",
                    style = MaterialTheme.typography.headlineSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (restoredDraftBanner) {
                    TextButton(onClick = { title = ""; body = ""; tagsInput = ""; restoredDraftBanner = false; onClearDraft() }, contentPadding = PaddingValues(horizontal = 8.dp)) {
                        Text("Clear Draft", color = WarningAmber, maxLines = 1, softWrap = false)
                    }
                }
            }

            if (restoredDraftBanner) {
                Text("Autosaved local draft restored.", style = MaterialTheme.typography.bodySmall, color = TelemetryBlue)
            }

            // Category chips
            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                JournalEntryEntity.CATEGORIES.forEach { cat ->
                    FilterChip(
                        selected = category == cat,
                        onClick = {
                            category = cat
                            if (cat == "Daily Review") isDailyReview = true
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

            // Psychology / Emotional State
            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("Calm", "Focused", "Confident", "FOMO", "Impatient", "Frustrated", "Tired").forEach { st ->
                    FilterChip(selected = emotionalState == st, onClick = { emotionalState = st }, label = { Text(st) })
                }
            }

            // Mood, Confidence, Energy, Focus 1-5 compact selectors
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CompactRatingPicker("Mood", mood, Modifier.weight(1f)) { mood = it }
                CompactRatingPicker("Conf", confidence, Modifier.weight(1f)) { confidence = it }
                CompactRatingPicker("Energy", energy, Modifier.weight(1f)) { energy = it }
                CompactRatingPicker("Focus", focus, Modifier.weight(1f)) { focus = it }
            }

            OutlinedTextField(value = body, onValueChange = { body = it }, label = { Text("Reflection / Notes") }, minLines = 5, maxLines = 12, modifier = Modifier.fillMaxWidth().testTag("journal_body_input"))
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

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = { photoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Gallery")
                }
                OutlinedButton(
                    onClick = {
                        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
                        if (granted) {
                            val (uri, file) = onCreateCameraUri()
                            pendingCameraFile = file
                            takePictureLauncher.launch(uri)
                        } else cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Camera")
                }
            }

            if (photoPaths.isNotEmpty()) {
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    photoPaths.forEach { rel ->
                        val file = remember(rel) { runCatching { mediaStoreHelper.resolveFile(rel) }.getOrNull() }
                        Box(modifier = Modifier.size(78.dp)) {
                            if (file != null && file.exists()) {
                                AsyncImage(model = file, contentDescription = "Journal photo", contentScale = ContentScale.Crop, modifier = Modifier.size(78.dp).clip(RoundedCornerShape(8.dp)))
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
                            linkedStrategy = linkedStrategy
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
                color = TelemetryBlue,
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
                placeholder = { Text("e.g. Cycle #${activeCycle?.cycleNumber ?: 1} Debrief") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            val targetCycleId = initialCycleId ?: activeCycle?.id
            if (targetCycleId != null) {
                FilterChip(
                    selected = linkToCycle,
                    onClick = { linkToCycle = !linkToCycle },
                    label = { Text("Link to Cycle #${activeCycle?.cycleNumber ?: targetCycleId}") },
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = TelemetryBlue.copy(alpha = 0.16f), selectedLabelColor = TelemetryBlue)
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
                                if (granted) { permissionDeniedMsg = null; onStartRecording() }
                                else micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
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
    val photoPaths: List<String>,
    val isDailyReview: Boolean
)

private fun buildJournalEditorDefaults(
    editingEntry: JournalEntryEntity?,
    useDailyTemplate: Boolean,
    initialCategory: String,
    templateText: String,
    timezoneId: String
): JournalEditorDefaults {
    if (editingEntry == null) {
        val today = IstDateUtils.todayIstIso(timezoneId = timezoneId)
        val defaultTitle = when {
            useDailyTemplate -> "Daily Review — ${IstDateUtils.formatIsoShort(today)}"
            initialCategory == "Market Observation" -> "Market Observation — ${IstDateUtils.formatIsoShort(today)}"
            else -> ""
        }
        return JournalEditorDefaults(
            dateIso = today,
            category = if (useDailyTemplate) "Daily Review" else initialCategory,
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
            photoPaths = emptyList(),
            isDailyReview = useDailyTemplate
        )
    }
    return JournalEditorDefaults(
        dateIso = editingEntry.dateIso,
        category = editingEntry.category,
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
        photoPaths = editingEntry.photoPaths,
        isDailyReview = editingEntry.isDailyReview
    )
}
