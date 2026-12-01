package com.example.ui.screens

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Compare
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.FolderCopy
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.BacktestApplication
import com.example.data.local.DatasetEntity
import com.example.data.local.JsonListCodec
import com.example.data.local.ReferenceItemEntity
import com.example.data.local.ResearchExperimentEntity
import com.example.data.local.SetupModelEntity
import com.example.domain.IstDateUtils
import com.example.media.ImportedDocInfo
import com.example.media.MediaStoreHelper
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.SideBySideImageCompareDialog
import com.example.ui.components.StatusPill
import com.example.ui.components.TerminalCard
import com.example.ui.theme.LavenderAccent
import com.example.ui.theme.LossRed
import com.example.ui.theme.MonoSmallStyle
import com.example.ui.theme.ProfitGreen
import com.example.ui.theme.SignalBlue
import com.example.ui.theme.VioletPrimary
import com.example.ui.theme.WarningAmber
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReferencesScreen(
    references: List<ReferenceItemEntity>,
    experiments: List<ResearchExperimentEntity>,
    setupModels: List<SetupModelEntity>,
    datasets: List<DatasetEntity>,
    mediaStoreHelper: MediaStoreHelper,
    initialInspectReferenceId: Long? = null,
    onConsumeInspectReferenceId: () -> Unit = {},
    onImportImage: suspend (Uri) -> String?,
    onImportDocument: suspend (Uri) -> ImportedDocInfo?,
    onBuildOpenDocIntent: (String, String) -> Intent?,
    onSaveReference: (ReferenceItemEntity) -> Unit,
    onDeleteReference: (ReferenceItemEntity) -> Unit,
    onSaveExperiment: (ResearchExperimentEntity) -> Unit,
    onDeleteExperiment: (ResearchExperimentEntity) -> Unit,
    onOpenImageAnnotator: (List<String>, Int) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    var activeSection by remember { mutableStateOf("LIBRARY") } // LIBRARY | LAB
    var search by remember { mutableStateOf("") }
    var folderFilter by remember { mutableStateOf("ALL") }
    var typeFilter by remember { mutableStateOf("ALL") }

    var editingRef by remember { mutableStateOf<ReferenceItemEntity?>(null) }
    var showRefDialog by remember { mutableStateOf(false) }

    var editingExp by remember { mutableStateOf<ResearchExperimentEntity?>(null) }
    var showExpDialog by remember { mutableStateOf(false) }

    var comparePair by remember { mutableStateOf<Pair<ReferenceItemEntity, ReferenceItemEntity>?>(null) }
    var showComparePicker by remember { mutableStateOf(false) }

    LaunchedEffect(initialInspectReferenceId, references) {
        if (initialInspectReferenceId != null) {
            references.firstOrNull { it.id == initialInspectReferenceId }?.let { item ->
                if (item.type == ReferenceItemEntity.TYPE_IMAGE && item.uriOrPath.isNotBlank()) {
                    onOpenImageAnnotator(listOf(item.uriOrPath), 0)
                } else {
                    editingRef = item
                    showRefDialog = true
                }
            }
            onConsumeInspectReferenceId()
        }
    }

    val folders = remember(references) { listOf("ALL") + references.map { it.folder }.distinct().sorted() }
    val imageRefs = remember(references) { references.filter { it.type == ReferenceItemEntity.TYPE_IMAGE && it.uriOrPath.isNotBlank() } }

    val filteredRefs = remember(references, search, folderFilter, typeFilter) {
        val q = search.trim().lowercase()
        references.filter { item ->
            val fOk = folderFilter == "ALL" || item.folder == folderFilter
            val tOk = typeFilter == "ALL" || item.type == typeFilter
            val qOk = q.isEmpty() || listOf(item.title, item.folder, item.caption, item.notes, item.tags.joinToString(" "))
                .any { it.lowercase().contains(q) }
            fOk && tOk && qOk
        }.sortedWith(compareByDescending<ReferenceItemEntity> { it.isPinned }.thenByDescending { it.updatedAtMs })
    }

    val filteredExps = remember(experiments, search) {
        val q = search.trim().lowercase()
        experiments.filter { e ->
            q.isEmpty() || listOf(e.title, e.hypothesis, e.observations, e.conclusion, e.datasetName)
                .any { it.lowercase().contains(q) }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 920.dp)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text("References & Lab", style = MaterialTheme.typography.headlineMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("${references.size} reference(s) · ${experiments.size} experiment(s)", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (activeSection == "LIBRARY" && imageRefs.size >= 2) {
                    IconButton(onClick = { showComparePicker = true }) {
                        Icon(Icons.Default.Compare, contentDescription = "Compare 2 charts", tint = SignalBlue)
                    }
                }
                Button(
                    onClick = {
                        if (activeSection == "LIBRARY") {
                            editingRef = null; showRefDialog = true
                        } else {
                            editingExp = null; showExpDialog = true
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = VioletPrimary),
                    modifier = Modifier.testTag("references_add_btn")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (activeSection == "LIBRARY") "Add Ref" else "New Lab", maxLines = 1)
                }
            }
        }

        // Section Switcher
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("LIBRARY" to "Knowledge Vault", "LAB" to "Research Experiments").forEach { (k, lbl) ->
                val sel = activeSection == k
                Surface(
                    modifier = Modifier.weight(1f).clip(RoundedCornerShape(10.dp)).clickable { activeSection = k },
                    shape = RoundedCornerShape(10.dp),
                    color = if (sel) VioletPrimary.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, if (sel) VioletPrimary else MaterialTheme.colorScheme.outline)
                ) { Box(modifier = Modifier.padding(vertical = 10.dp), contentAlignment = Alignment.Center) { Text(lbl, style = MaterialTheme.typography.labelLarge, color = if (sel) VioletPrimary else MaterialTheme.colorScheme.onSurfaceVariant) } }
            }
        }

        OutlinedTextField(
            value = search,
            onValueChange = { search = it },
            placeholder = { Text(if (activeSection == "LIBRARY") "Search charts, PDFs, URLs, notes..." else "Search hypotheses & conclusions...") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        if (activeSection == "LIBRARY") {
            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                folders.forEach { f ->
                    val sel = folderFilter == f
                    Surface(
                        modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable { folderFilter = f },
                        shape = RoundedCornerShape(8.dp),
                        color = if (sel) SignalBlue.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, if (sel) SignalBlue else MaterialTheme.colorScheme.outline)
                    ) { Text(if (f == "ALL") "All Folders" else f, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) }
                }
            }
            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("ALL", ReferenceItemEntity.TYPE_IMAGE, ReferenceItemEntity.TYPE_PDF, ReferenceItemEntity.TYPE_URL, ReferenceItemEntity.TYPE_VIDEO, ReferenceItemEntity.TYPE_NOTE, ReferenceItemEntity.TYPE_CONCEPT).forEach { tp ->
                    val sel = typeFilter == tp
                    Surface(
                        modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable { typeFilter = tp },
                        shape = RoundedCornerShape(8.dp),
                        color = if (sel) VioletPrimary.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, if (sel) VioletPrimary else MaterialTheme.colorScheme.outline)
                    ) { Text(tp.replace("_", " "), style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)) }
                }
            }

            if (filteredRefs.isEmpty()) {
                EmptyStatePanel(
                    icon = Icons.Default.FolderCopy,
                    title = "Reference library is empty",
                    subtitle = "Save study charts, annotated PDFs, web/video resources, and concept notes organized by folders.",
                    actionLabel = "Add Reference",
                    onAction = { editingRef = null; showRefDialog = true }
                )
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 84.dp)
                ) {
                    items(filteredRefs, key = { it.id }) { item ->
                        TerminalCard(onClick = { editingRef = item; showRefDialog = true }) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    StatusPill(item.type.replace("_", " "), SignalBlue, SignalBlue.copy(alpha = 0.14f))
                                    Text(item.folder, style = MonoSmallStyle, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                IconButton(onClick = { onSaveReference(item.copy(isPinned = !item.isPinned)) }, modifier = Modifier.size(34.dp)) {
                                    Icon(
                                        if (item.isPinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                                        contentDescription = "Pin",
                                        tint = if (item.isPinned) VioletPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(item.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            if (item.caption.isNotBlank() || item.notes.isNotBlank()) {
                                Text(item.caption.ifBlank { item.notes }, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 3, overflow = TextOverflow.Ellipsis)
                            }
                            if (item.type == ReferenceItemEntity.TYPE_IMAGE && item.uriOrPath.isNotBlank()) {
                                Spacer(Modifier.height(8.dp))
                                val imgFile = remember(item.uriOrPath) { mediaStoreHelper.resolveThumbnailOrOriginal(item.uriOrPath) }
                                AsyncImage(
                                    model = imgFile,
                                    contentDescription = item.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(150.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { onOpenImageAnnotator(listOf(item.uriOrPath), 0) }
                                )
                            } else if (item.type == ReferenceItemEntity.TYPE_PDF && item.uriOrPath.isNotBlank()) {
                                Spacer(Modifier.height(6.dp))
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text("${item.originalFileName.ifBlank { "Document" }} · ${item.fileSizeBytes / 1024L} KB", style = MonoSmallStyle, color = LavenderAccent, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    OutlinedButton(onClick = {
                                        val intent = onBuildOpenDocIntent(item.uriOrPath, item.mimeType)
                                        if (intent == null) {
                                            onShowMessage("File is missing on device.")
                                        } else {
                                            try {
                                                BacktestApplication.suppressNextForegroundTrigger()
                                                context.startActivity(intent)
                                            } catch (_: ActivityNotFoundException) {
                                                onShowMessage("No installed app can open this document type.")
                                            }
                                        }
                                    }) {
                                        Icon(Icons.Default.Description, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Open PDF")
                                    }
                                }
                            } else if ((item.type == ReferenceItemEntity.TYPE_URL || item.type == ReferenceItemEntity.TYPE_VIDEO) && item.uriOrPath.isNotBlank()) {
                                Spacer(Modifier.height(6.dp))
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text("Requires internet (not cached offline)", style = MaterialTheme.typography.labelSmall, color = WarningAmber, modifier = Modifier.weight(1f))
                                    OutlinedButton(onClick = {
                                        try {
                                            BacktestApplication.suppressNextForegroundTrigger()
                                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(item.uriOrPath)))
                                        } catch (_: Exception) {
                                            onShowMessage("Invalid or unsupported link.")
                                        }
                                    }) {
                                        Icon(Icons.Default.Link, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Open Link")
                                    }
                                }
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                TextButton(onClick = { onDeleteReference(item) }) {
                                    Text("Delete", color = LossRed)
                                }
                            }
                        }
                    }
                }
            }
        } else {
            // Research Experiments Section
            if (filteredExps.isEmpty()) {
                EmptyStatePanel(
                    icon = Icons.Default.Science,
                    title = "No research experiments yet",
                    subtitle = "Form a trading hypothesis, test it on a replay dataset or setup version, and document your evidence.",
                    actionLabel = "New Experiment",
                    onAction = { editingExp = null; showExpDialog = true }
                )
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 84.dp)
                ) {
                    items(filteredExps, key = { it.id }) { exp ->
                        val stColor = when (exp.status) {
                            "VALIDATED" -> ProfitGreen
                            "REJECTED" -> LossRed
                            "TESTING" -> SignalBlue
                            else -> WarningAmber
                        }
                        TerminalCard(onClick = { editingExp = exp; showExpDialog = true }) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                StatusPill(exp.status, stColor, stColor.copy(alpha = 0.14f))
                                Text(exp.dateIso, style = MonoSmallStyle, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(exp.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            Text("Hypothesis: ${exp.hypothesis}", style = MaterialTheme.typography.bodySmall, color = LavenderAccent, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            if (exp.conclusion.isNotBlank()) {
                                Spacer(Modifier.height(4.dp))
                                Text("Conclusion: ${exp.conclusion}", style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                TextButton(onClick = { onDeleteExperiment(exp) }) { Text("Delete", color = LossRed) }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showRefDialog) {
        ReferenceEditorDialog(
            initial = editingRef,
            onImportImage = onImportImage,
            onImportDocument = onImportDocument,
            onSave = {
                onSaveReference(it)
                showRefDialog = false
            },
            onDismiss = { showRefDialog = false }
        )
    }

    if (showExpDialog) {
        ExperimentEditorDialog(
            initial = editingExp,
            setupModels = setupModels,
            datasets = datasets,
            onSave = {
                onSaveExperiment(it)
                showExpDialog = false
            },
            onDismiss = { showExpDialog = false }
        )
    }

    if (showComparePicker) {
        var left by remember { mutableStateOf(imageRefs.firstOrNull()) }
        var right by remember { mutableStateOf(imageRefs.getOrNull(1)) }
        AlertDialog(
            onDismissRequest = { showComparePicker = false },
            title = { Text("Select 2 Charts to Compare") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Left Chart: ${left?.title ?: "None"}", style = MaterialTheme.typography.labelMedium, color = SignalBlue)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        imageRefs.forEach { r ->
                            val sel = left?.id == r.id
                            Surface(
                                modifier = Modifier.clip(RoundedCornerShape(6.dp)).clickable { left = r },
                                shape = RoundedCornerShape(6.dp),
                                color = if (sel) SignalBlue.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(1.dp, if (sel) SignalBlue else MaterialTheme.colorScheme.outline)
                            ) { Text(r.title, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(6.dp)) }
                        }
                    }
                    Text("Right Chart: ${right?.title ?: "None"}", style = MaterialTheme.typography.labelMedium, color = VioletPrimary)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        imageRefs.forEach { r ->
                            val sel = right?.id == r.id
                            Surface(
                                modifier = Modifier.clip(RoundedCornerShape(6.dp)).clickable { right = r },
                                shape = RoundedCornerShape(6.dp),
                                color = if (sel) VioletPrimary.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(1.dp, if (sel) VioletPrimary else MaterialTheme.colorScheme.outline)
                            ) { Text(r.title, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(6.dp)) }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (left != null && right != null) {
                            comparePair = left!! to right!!
                            showComparePicker = false
                        }
                    },
                    enabled = left != null && right != null
                ) { Text("Compare") }
            },
            dismissButton = { TextButton(onClick = { showComparePicker = false }) { Text("Cancel") } }
        )
    }

    comparePair?.let { (left, right) ->
        SideBySideImageCompareDialog(
            leftTitle = left.title,
            leftFile = mediaStoreHelper.resolveFile(left.uriOrPath),
            rightTitle = right.title,
            rightFile = mediaStoreHelper.resolveFile(right.uriOrPath),
            onDismiss = { comparePair = null }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ReferenceEditorDialog(
    initial: ReferenceItemEntity?,
    onImportImage: suspend (Uri) -> String?,
    onImportDocument: suspend (Uri) -> ImportedDocInfo?,
    onSave: (ReferenceItemEntity) -> Unit,
    onDismiss: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var title by remember(initial) { mutableStateOf(initial?.title ?: "") }
    var folder by remember(initial) { mutableStateOf(initial?.folder ?: "Inbox") }
    var type by remember(initial) { mutableStateOf(initial?.type ?: ReferenceItemEntity.TYPE_IMAGE) }
    var uriOrPath by remember(initial) { mutableStateOf(initial?.uriOrPath ?: "") }
    var mimeType by remember(initial) { mutableStateOf(initial?.mimeType ?: "") }
    var originalName by remember(initial) { mutableStateOf(initial?.originalFileName ?: "") }
    var fileSize by remember(initial) { mutableStateOf(initial?.fileSizeBytes ?: 0L) }
    var caption by remember(initial) { mutableStateOf(initial?.caption ?: "") }
    var notes by remember(initial) { mutableStateOf(initial?.notes ?: "") }
    var tagsText by remember(initial) { mutableStateOf(initial?.tags?.joinToString(", ") ?: "") }

    val imgPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            scope.launch {
                onImportImage(uri)?.let { rel ->
                    uriOrPath = rel
                    type = ReferenceItemEntity.TYPE_IMAGE
                }
            }
        }
    }
    val docPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                onImportDocument(uri)?.let { info ->
                    uriOrPath = info.relativePath
                    mimeType = info.mimeType
                    originalName = info.displayName
                    fileSize = info.sizeBytes
                    if (title.isBlank()) title = info.displayName
                    type = ReferenceItemEntity.TYPE_PDF
                }
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Add Reference Item" else "Edit Reference") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = folder, onValueChange = { folder = it }, label = { Text("Folder") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf(ReferenceItemEntity.TYPE_IMAGE, ReferenceItemEntity.TYPE_PDF, ReferenceItemEntity.TYPE_URL, ReferenceItemEntity.TYPE_VIDEO, ReferenceItemEntity.TYPE_NOTE, ReferenceItemEntity.TYPE_CONCEPT).forEach { tp ->
                        val sel = type == tp
                        Surface(
                            modifier = Modifier.clip(RoundedCornerShape(6.dp)).clickable { type = tp },
                            shape = RoundedCornerShape(6.dp),
                            color = if (sel) VioletPrimary.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, if (sel) VioletPrimary else MaterialTheme.colorScheme.outline)
                        ) { Text(tp.replace("_", " "), style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)) }
                    }
                }
                when (type) {
                    ReferenceItemEntity.TYPE_IMAGE -> {
                        OutlinedButton(onClick = {
                            BacktestApplication.suppressNextForegroundTrigger()
                            imgPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        }, modifier = Modifier.fillMaxWidth()) {
                            Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (uriOrPath.isBlank()) "Pick Chart Image" else "Image Selected")
                        }
                    }
                    ReferenceItemEntity.TYPE_PDF -> {
                        OutlinedButton(onClick = {
                            BacktestApplication.suppressNextForegroundTrigger()
                            docPicker.launch(arrayOf("application/pdf", "*/*"))
                        }, modifier = Modifier.fillMaxWidth()) {
                            Icon(Icons.Default.Description, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(originalName.ifBlank { "Import PDF / Document" }, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    ReferenceItemEntity.TYPE_URL, ReferenceItemEntity.TYPE_VIDEO -> {
                        OutlinedTextField(value = uriOrPath, onValueChange = { uriOrPath = it }, label = { Text("https:// URL") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    }
                }
                OutlinedTextField(value = caption, onValueChange = { caption = it }, label = { Text("Caption / Key Takeaway") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Detailed Notes") }, minLines = 3, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = tagsText, onValueChange = { tagsText = it }, label = { Text("Tags (,)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.isBlank()) return@Button
                    onSave(
                        ReferenceItemEntity(
                            id = initial?.id ?: 0L,
                            uuid = initial?.uuid ?: java.util.UUID.randomUUID().toString(),
                            folder = folder.trim().ifBlank { "Inbox" },
                            title = title.trim(),
                            type = type,
                            uriOrPath = uriOrPath.trim(),
                            mimeType = mimeType,
                            fileSizeBytes = fileSize,
                            originalFileName = originalName,
                            caption = caption.trim(),
                            notes = notes.trim(),
                            tagsJson = JsonListCodec.encodeStringList(tagsText.split(",").map { it.trim() }.filter { it.isNotEmpty() }),
                            isPinned = initial?.isPinned ?: false,
                            isFavourite = initial?.isFavourite ?: false,
                            createdAtMs = initial?.createdAtMs ?: System.currentTimeMillis()
                        )
                    )
                },
                enabled = title.isNotBlank()
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ExperimentEditorDialog(
    initial: ResearchExperimentEntity?,
    setupModels: List<SetupModelEntity>,
    datasets: List<DatasetEntity>,
    onSave: (ResearchExperimentEntity) -> Unit,
    onDismiss: () -> Unit
) {
    var title by remember(initial) { mutableStateOf(initial?.title ?: "") }
    var hypothesis by remember(initial) { mutableStateOf(initial?.hypothesis ?: "") }
    var dateIso by remember(initial) { mutableStateOf(initial?.dateIso ?: IstDateUtils.todayIstIso()) }
    var datasetName by remember(initial) { mutableStateOf(initial?.datasetName ?: datasets.firstOrNull()?.name ?: "") }
    var setupId by remember(initial) { mutableStateOf(initial?.setupId) }
    var observations by remember(initial) { mutableStateOf(initial?.observations ?: "") }
    var evidence by remember(initial) { mutableStateOf(initial?.evidenceSummary ?: "") }
    var conclusion by remember(initial) { mutableStateOf(initial?.conclusion ?: "") }
    var status by remember(initial) { mutableStateOf(initial?.status ?: "OPEN") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "New Research Experiment" else "Edit Experiment") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Experiment Title *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = hypothesis, onValueChange = { hypothesis = it }, label = { Text("Hypothesis *") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = dateIso, onValueChange = { dateIso = it }, label = { Text("Date") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = datasetName, onValueChange = { datasetName = it }, label = { Text("Dataset") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf("OPEN", "TESTING", "VALIDATED", "REJECTED").forEach { st ->
                        val sel = status == st
                        Surface(
                            modifier = Modifier.clip(RoundedCornerShape(6.dp)).clickable { status = st },
                            shape = RoundedCornerShape(6.dp),
                            color = if (sel) VioletPrimary.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, if (sel) VioletPrimary else MaterialTheme.colorScheme.outline)
                        ) { Text(st, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)) }
                    }
                }
                if (setupModels.isNotEmpty()) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        setupModels.take(6).forEach { s ->
                            val sel = setupId == s.id
                            Surface(
                                modifier = Modifier.clip(RoundedCornerShape(6.dp)).clickable { setupId = if (sel) null else s.id },
                                shape = RoundedCornerShape(6.dp),
                                color = if (sel) SignalBlue.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(1.dp, if (sel) SignalBlue else MaterialTheme.colorScheme.outline)
                            ) { Text(s.title, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(6.dp)) }
                        }
                    }
                }
                OutlinedTextField(value = observations, onValueChange = { observations = it }, label = { Text("Observations") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = evidence, onValueChange = { evidence = it }, label = { Text("Evidence Summary") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = conclusion, onValueChange = { conclusion = it }, label = { Text("Conclusion") }, minLines = 2, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.isBlank() || hypothesis.isBlank()) return@Button
                    onSave(
                        ResearchExperimentEntity(
                            id = initial?.id ?: 0L,
                            uuid = initial?.uuid ?: java.util.UUID.randomUUID().toString(),
                            title = title.trim(),
                            hypothesis = hypothesis.trim(),
                            dateIso = dateIso.ifBlank { IstDateUtils.todayIstIso() },
                            datasetName = datasetName.trim(),
                            setupId = setupId,
                            observations = observations.trim(),
                            evidenceSummary = evidence.trim(),
                            conclusion = conclusion.trim(),
                            status = status,
                            createdAtMs = initial?.createdAtMs ?: System.currentTimeMillis()
                        )
                    )
                },
                enabled = title.isNotBlank() && hypothesis.isNotBlank()
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
