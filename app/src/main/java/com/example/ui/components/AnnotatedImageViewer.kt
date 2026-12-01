package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Paint
import android.graphics.Path as AndroidPath
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CropSquare
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Draw
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.LinearScale
import androidx.compose.material.icons.filled.NorthEast
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.ZoomIn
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
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.BacktestApplication
import com.example.data.local.AnnotationPoint
import com.example.data.local.AnnotationStroke
import com.example.data.local.MediaAnnotationEntity
import com.example.media.MediaStoreHelper
import com.example.ui.theme.LossRed
import com.example.ui.theme.MonoSmallStyle
import com.example.ui.theme.ProfitGreen
import com.example.ui.theme.SignalBlue
import com.example.ui.theme.VioletPrimary
import com.example.ui.theme.WarningAmber
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

private object AnnotTools {
    const val LINE = "LINE"
    const val ARROW = "ARROW"
    const val RECT = "RECT"
    const val FREEHAND = "FREEHAND"
    const val TEXT = "TEXT"
}

private val PALETTE_COLORS = listOf(
    "#8B5CF6" to Color(0xFF8B5CF6),
    "#22C55E" to Color(0xFF22C55E),
    "#EF4444" to Color(0xFFEF4444),
    "#F59E0B" to Color(0xFFF59E0B),
    "#60A5FA" to Color(0xFF60A5FA),
    "#F8FAFC" to Color(0xFFF8FAFC)
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AnnotatedImageViewerDialog(
    imagePaths: List<String>,
    initialIndex: Int = 0,
    mediaStoreHelper: MediaStoreHelper,
    existingAnnotations: Map<String, List<AnnotationStroke>>,
    onSaveAnnotations: (mediaPath: String, strokes: List<AnnotationStroke>) -> Unit,
    onExportFeedback: (String) -> Unit,
    onDismiss: () -> Unit
) {
    if (imagePaths.isEmpty()) {
        onDismiss()
        return
    }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val pagerState = rememberPagerState(
        initialPage = initialIndex.coerceIn(0, imagePaths.lastIndex),
        pageCount = { imagePaths.size }
    )
    val activePath = imagePaths[pagerState.currentPage]

    var isAnnotating by remember { mutableStateOf(false) }
    var selectedTool by remember { mutableStateOf(AnnotTools.ARROW) }
    var selectedColorHex by remember { mutableStateOf("#8B5CF6") }
    var strokeWidthPx by remember { mutableFloatStateOf(5f) }

    val undoStack = remember(activePath) {
        mutableStateListOf<AnnotationStroke>().apply {
            addAll(existingAnnotations[activePath].orEmpty())
        }
    }
    val redoStack = remember(activePath) { mutableStateListOf<AnnotationStroke>() }
    var draftStroke by remember(activePath) { mutableStateOf<AnnotationStroke?>(null) }

    var pendingTextAnchor by remember { mutableStateOf<AnnotationPoint?>(null) }
    var textLabelInput by remember { mutableStateOf("") }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("image/png")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val ok = renderAnnotatedCopyToUri(
                    context = context,
                    imageFile = mediaStoreHelper.resolveFile(activePath),
                    strokes = undoStack.toList(),
                    destUri = uri
                )
                onExportFeedback(if (ok) "Annotated copy exported." else "Failed to export annotated image.")
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = Color.Black.copy(alpha = 0.96f)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .systemBarsPadding()
            ) {
                // Top Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatusPill(
                        text = "${pagerState.currentPage + 1} / ${imagePaths.size}",
                        textColor = SignalBlue,
                        backgroundColor = SignalBlue.copy(alpha = 0.16f)
                    )
                    OutlinedButton(
                        onClick = { isAnnotating = !isAnnotating },
                        border = BorderStroke(1.dp, if (isAnnotating) VioletPrimary else Color.White.copy(alpha = 0.3f))
                    ) {
                        Icon(
                            imageVector = if (isAnnotating) Icons.Default.ZoomIn else Icons.Default.Edit,
                            contentDescription = null,
                            tint = if (isAnnotating) VioletPrimary else Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (isAnnotating) "View/Zoom" else "Annotate",
                            color = if (isAnnotating) VioletPrimary else Color.White,
                            maxLines = 1
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    IconButton(
                        onClick = {
                            BacktestApplication.suppressNextForegroundTrigger()
                            exportLauncher.launch("edgeprinter_annotated_${System.currentTimeMillis()}.png")
                        },
                        modifier = Modifier.testTag("export_annotated_btn")
                    ) {
                        Icon(Icons.Default.FileDownload, contentDescription = "Export annotated copy", tint = Color.White)
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("close_annotated_viewer")
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Close viewer", tint = Color.White)
                    }
                }

                // Multi-image pager (locked while drawing so gestures do not conflict)
                HorizontalPager(
                    state = pagerState,
                    userScrollEnabled = !isAnnotating,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) { pageIdx ->
                    val pagePath = imagePaths[pageIdx]
                    val file = remember(pagePath) { mediaStoreHelper.resolveFile(pagePath) }
                    val pageStrokes = if (pagePath == activePath) undoStack.toList() else existingAnnotations[pagePath].orEmpty()
                    val activeDraft = if (pagePath == activePath) draftStroke else null

                    AnnotatableImageStage(
                        imageFile = file,
                        strokes = pageStrokes,
                        draftStroke = activeDraft,
                        isAnnotating = isAnnotating && pagePath == activePath,
                        selectedTool = selectedTool,
                        selectedColorHex = selectedColorHex,
                        strokeWidthPx = strokeWidthPx,
                        onDraftUpdate = { draftStroke = it },
                        onCommitStroke = { stroke ->
                            undoStack.add(stroke)
                            redoStack.clear()
                            draftStroke = null
                        },
                        onRequestTextAt = { pt ->
                            pendingTextAnchor = pt
                            textLabelInput = ""
                        }
                    )
                }

                // Annotation Controls Bar
                if (isAnnotating) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        color = MaterialTheme.colorScheme.surface
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf(
                                    Triple(AnnotTools.ARROW, Icons.Default.NorthEast, "Arrow"),
                                    Triple(AnnotTools.LINE, Icons.Default.LinearScale, "Line"),
                                    Triple(AnnotTools.RECT, Icons.Default.CropSquare, "Box"),
                                    Triple(AnnotTools.FREEHAND, Icons.Default.Draw, "Draw"),
                                    Triple(AnnotTools.TEXT, Icons.Default.TextFields, "Text")
                                ).forEach { (toolKey, icon, label) ->
                                    val selected = selectedTool == toolKey
                                    Surface(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable { selectedTool = toolKey },
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (selected) VioletPrimary.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceVariant,
                                        border = BorderStroke(1.dp, if (selected) VioletPrimary else MaterialTheme.colorScheme.outline)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(icon, contentDescription = label, tint = if (selected) VioletPrimary else MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(16.dp))
                                            Text(label, style = MaterialTheme.typography.labelMedium, color = if (selected) VioletPrimary else MaterialTheme.colorScheme.onSurface)
                                        }
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                PALETTE_COLORS.forEach { (hex, col) ->
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(CircleShape)
                                            .background(col)
                                            .border(
                                                width = if (selectedColorHex == hex) 2.5.dp else 1.dp,
                                                color = if (selectedColorHex == hex) Color.White else MaterialTheme.colorScheme.outline,
                                                shape = CircleShape
                                            )
                                            .clickable { selectedColorHex = hex }
                                    )
                                }
                                Spacer(Modifier.weight(1f))
                                listOf(3f to "S", 6f to "M", 10f to "L").forEach { (w, tag) ->
                                    Surface(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable { strokeWidthPx = w },
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (strokeWidthPx == w) VioletPrimary.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant,
                                        border = BorderStroke(1.dp, if (strokeWidthPx == w) VioletPrimary else MaterialTheme.colorScheme.outline)
                                    ) {
                                        Text(
                                            tag,
                                            style = MonoSmallStyle,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                        )
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(
                                    onClick = {
                                        if (undoStack.isNotEmpty()) {
                                            redoStack.add(undoStack.removeAt(undoStack.lastIndex))
                                        }
                                    },
                                    enabled = undoStack.isNotEmpty()
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = "Undo")
                                }
                                IconButton(
                                    onClick = {
                                        if (redoStack.isNotEmpty()) {
                                            undoStack.add(redoStack.removeAt(redoStack.lastIndex))
                                        }
                                    },
                                    enabled = redoStack.isNotEmpty()
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.Redo, contentDescription = "Redo")
                                }
                                IconButton(
                                    onClick = {
                                        undoStack.clear()
                                        redoStack.clear()
                                    },
                                    enabled = undoStack.isNotEmpty()
                                ) {
                                    Icon(Icons.Default.DeleteSweep, contentDescription = "Clear annotations", tint = LossRed)
                                }
                                Spacer(Modifier.weight(1f))
                                Button(
                                    onClick = {
                                        onSaveAnnotations(activePath, undoStack.toList())
                                        isAnnotating = false
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = VioletPrimary)
                                ) {
                                    Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Save Layers")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (pendingTextAnchor != null) {
        AlertDialog(
            onDismissRequest = { pendingTextAnchor = null },
            title = { Text("Add Chart Label") },
            text = {
                OutlinedTextField(
                    value = textLabelInput,
                    onValueChange = { textLabelInput = it },
                    label = { Text("Label (e.g., Sweep / Entry / BOS)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val pt = pendingTextAnchor
                        val txt = textLabelInput.trim()
                        if (pt != null && txt.isNotEmpty()) {
                            undoStack.add(
                                AnnotationStroke(
                                    tool = AnnotTools.TEXT,
                                    colorHex = selectedColorHex,
                                    strokeWidth = strokeWidthPx,
                                    points = listOf(pt),
                                    text = txt
                                )
                            )
                            redoStack.clear()
                        }
                        pendingTextAnchor = null
                    }
                ) { Text("Add") }
            },
            dismissButton = {
                TextButton(onClick = { pendingTextAnchor = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun AnnotatableImageStage(
    imageFile: File,
    strokes: List<AnnotationStroke>,
    draftStroke: AnnotationStroke?,
    isAnnotating: Boolean,
    selectedTool: String,
    selectedColorHex: String,
    strokeWidthPx: Float,
    onDraftUpdate: (AnnotationStroke?) -> Unit,
    onCommitStroke: (AnnotationStroke) -> Unit,
    onRequestTextAt: (AnnotationPoint) -> Unit
) {
    var scale by remember(imageFile.path) { mutableFloatStateOf(1f) }
    var offset by remember(imageFile.path) { mutableStateOf(Offset.Zero) }
    val dims = remember(imageFile.path) { readImageAspectRatio(imageFile) }

    LaunchedEffect(isAnnotating) {
        if (isAnnotating) {
            scale = 1f
            offset = Offset.Zero
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .then(
                if (!isAnnotating) {
                    Modifier.pointerInput(imageFile.path) {
                        detectTransformGestures { _, pan, zoom, _ ->
                            val nextScale = (scale * zoom).coerceIn(1f, 4.5f)
                            scale = nextScale
                            offset = if (nextScale > 1f) Offset(offset.x + pan.x, offset.y + pan.y) else Offset.Zero
                        }
                    }
                } else Modifier
            ),
        contentAlignment = Alignment.Center
    ) {
        val boxW = constraints.maxWidth.toFloat().coerceAtLeast(1f)
        val boxH = constraints.maxHeight.toFloat().coerceAtLeast(1f)
        val imgRatio = dims.first.toFloat() / dims.second.toFloat().coerceAtLeast(1f)
        val fitSize = remember(boxW, boxH, imgRatio) {
            val boxRatio = boxW / boxH
            if (imgRatio > boxRatio) {
                Size(boxW, boxW / imgRatio)
            } else {
                Size(boxH * imgRatio, boxH)
            }
        }
        val widthDp = with(androidx.compose.ui.platform.LocalDensity.current) { fitSize.width.toDp() }
        val heightDp = with(androidx.compose.ui.platform.LocalDensity.current) { fitSize.height.toDp() }

        Box(
            modifier = Modifier
                .size(width = widthDp, height = heightDp)
                .graphicsLayer(
                    scaleX = scale,
                    scaleY = scale,
                    translationX = offset.x,
                    translationY = offset.y
                )
        ) {
            AsyncImage(
                model = imageFile,
                contentDescription = "Annotated chart screenshot",
                contentScale = ContentScale.FillBounds,
                modifier = Modifier.fillMaxSize()
            )

            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .then(
                        if (isAnnotating) {
                            if (selectedTool == AnnotTools.TEXT) {
                                Modifier.pointerInput(selectedTool, selectedColorHex, strokeWidthPx) {
                                    detectTapGestures { tap ->
                                        val norm = AnnotationPoint(
                                            x = (tap.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f),
                                            y = (tap.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                                        )
                                        onRequestTextAt(norm)
                                    }
                                }
                            } else {
                                Modifier.pointerInput(selectedTool, selectedColorHex, strokeWidthPx) {
                                    var pointsBuffer = mutableListOf<AnnotationPoint>()
                                    detectDragGestures(
                                        onDragStart = { start ->
                                            val pt = AnnotationPoint(
                                                x = (start.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f),
                                                y = (start.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                                            )
                                            pointsBuffer = mutableListOf(pt, pt)
                                            onDraftUpdate(
                                                AnnotationStroke(
                                                    tool = selectedTool,
                                                    colorHex = selectedColorHex,
                                                    strokeWidth = strokeWidthPx,
                                                    points = pointsBuffer.toList()
                                                )
                                            )
                                        },
                                        onDrag = { change, _ ->
                                            change.consume()
                                            val pt = AnnotationPoint(
                                                x = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f),
                                                y = (change.position.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                                            )
                                            if (selectedTool == AnnotTools.FREEHAND) {
                                                pointsBuffer.add(pt)
                                            } else if (pointsBuffer.size >= 2) {
                                                pointsBuffer[1] = pt
                                            }
                                            onDraftUpdate(
                                                AnnotationStroke(
                                                    tool = selectedTool,
                                                    colorHex = selectedColorHex,
                                                    strokeWidth = strokeWidthPx,
                                                    points = pointsBuffer.toList()
                                                )
                                            )
                                        },
                                        onDragEnd = {
                                            if (pointsBuffer.size >= 2) {
                                                onCommitStroke(
                                                    AnnotationStroke(
                                                        tool = selectedTool,
                                                        colorHex = selectedColorHex,
                                                        strokeWidth = strokeWidthPx,
                                                        points = pointsBuffer.toList()
                                                    )
                                                )
                                            } else {
                                                onDraftUpdate(null)
                                            }
                                        },
                                        onDragCancel = { onDraftUpdate(null) }
                                    )
                                }
                            }
                        } else Modifier
                    )
            ) {
                strokes.forEach { drawVectorStroke(it) }
                draftStroke?.let { drawVectorStroke(it) }
            }
        }
    }
}

private fun DrawScope.drawVectorStroke(stroke: AnnotationStroke) {
    if (stroke.points.isEmpty()) return
    val color = parseHexColor(stroke.colorHex)
    val pts = stroke.points.map { Offset(it.x * size.width, it.y * size.height) }

    when (stroke.tool) {
        AnnotTools.LINE -> if (pts.size >= 2) {
            drawLine(color, pts.first(), pts.last(), strokeWidth = stroke.strokeWidth, cap = StrokeCap.Round)
        }
        AnnotTools.ARROW -> if (pts.size >= 2) {
            val start = pts.first()
            val end = pts.last()
            drawLine(color, start, end, strokeWidth = stroke.strokeWidth, cap = StrokeCap.Round)
            val angle = atan2((end.y - start.y).toDouble(), (end.x - start.x).toDouble())
            val headLen = (16f + stroke.strokeWidth * 2f)
            val a1 = angle - Math.toRadians(28.0)
            val a2 = angle + Math.toRadians(28.0)
            drawLine(
                color,
                end,
                Offset((end.x - headLen * cos(a1)).toFloat(), (end.y - headLen * sin(a1)).toFloat()),
                strokeWidth = stroke.strokeWidth,
                cap = StrokeCap.Round
            )
            drawLine(
                color,
                end,
                Offset((end.x - headLen * cos(a2)).toFloat(), (end.y - headLen * sin(a2)).toFloat()),
                strokeWidth = stroke.strokeWidth,
                cap = StrokeCap.Round
            )
        }
        AnnotTools.RECT -> if (pts.size >= 2) {
            val l = min(pts.first().x, pts.last().x)
            val t = min(pts.first().y, pts.last().y)
            val r = max(pts.first().x, pts.last().x)
            val b = max(pts.first().y, pts.last().y)
            val rect = Rect(l, t, r, b)
            drawRect(color.copy(alpha = 0.14f), topLeft = rect.topLeft, size = rect.size)
            drawRect(color, topLeft = rect.topLeft, size = rect.size, style = Stroke(width = stroke.strokeWidth))
        }
        AnnotTools.FREEHAND -> if (pts.size >= 2) {
            val path = Path().apply {
                moveTo(pts.first().x, pts.first().y)
                pts.drop(1).forEach { lineTo(it.x, it.y) }
            }
            drawPath(path, color = color, style = Stroke(width = stroke.strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
        AnnotTools.TEXT -> {
            val anchor = pts.first()
            val textPaint = Paint().apply {
                this.color = color.toArgb()
                textSize = (34f + stroke.strokeWidth * 2f)
                isAntiAlias = true
                isFakeBoldText = true
                setShadowLayer(6f, 0f, 2f, android.graphics.Color.BLACK)
            }
            drawContext.canvas.nativeCanvas.drawText(stroke.text, anchor.x, anchor.y, textPaint)
        }
    }
}

private fun parseHexColor(hex: String): Color = try {
    Color(android.graphics.Color.parseColor(hex))
} catch (_: Exception) {
    VioletPrimary
}

private fun readImageAspectRatio(file: File): Pair<Int, Int> {
    if (!file.exists()) return 16 to 9
    val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(file.absolutePath, opts)
    return if (opts.outWidth > 0 && opts.outHeight > 0) opts.outWidth to opts.outHeight else 16 to 9
}

private suspend fun renderAnnotatedCopyToUri(
    context: android.content.Context,
    imageFile: File,
    strokes: List<AnnotationStroke>,
    destUri: android.net.Uri
): Boolean = withContext(Dispatchers.IO) {
    try {
        val original = BitmapFactory.decodeFile(imageFile.absolutePath) ?: return@withContext false
        val mutable = original.copy(Bitmap.Config.ARGB_8888, true)
        original.recycle()
        val canvas = AndroidCanvas(mutable)
        val w = mutable.width.toFloat()
        val h = mutable.height.toFloat()
        val scaleFactor = (max(w, h) / 1080f).coerceAtLeast(1f)

        strokes.forEach { stroke ->
            if (stroke.points.isEmpty()) return@forEach
            val colorInt = try { android.graphics.Color.parseColor(stroke.colorHex) } catch (_: Exception) { android.graphics.Color.MAGENTA }
            val paint = Paint().apply {
                color = colorInt
                strokeWidth = stroke.strokeWidth * scaleFactor
                isAntiAlias = true
                style = Paint.Style.STROKE
                strokeCap = Paint.Cap.ROUND
                strokeJoin = Paint.Join.ROUND
            }
            val pts = stroke.points.map { (it.x * w) to (it.y * h) }
            when (stroke.tool) {
                AnnotTools.LINE -> if (pts.size >= 2) {
                    canvas.drawLine(pts.first().first, pts.first().second, pts.last().first, pts.last().second, paint)
                }
                AnnotTools.ARROW -> if (pts.size >= 2) {
                    val (sx, sy) = pts.first()
                    val (ex, ey) = pts.last()
                    canvas.drawLine(sx, sy, ex, ey, paint)
                    val angle = atan2((ey - sy).toDouble(), (ex - sx).toDouble())
                    val headLen = (18f + stroke.strokeWidth * 2f) * scaleFactor
                    val a1 = angle - Math.toRadians(28.0)
                    val a2 = angle + Math.toRadians(28.0)
                    canvas.drawLine(ex, ey, (ex - headLen * cos(a1)).toFloat(), (ey - headLen * sin(a1)).toFloat(), paint)
                    canvas.drawLine(ex, ey, (ex - headLen * cos(a2)).toFloat(), (ey - headLen * sin(a2)).toFloat(), paint)
                }
                AnnotTools.RECT -> if (pts.size >= 2) {
                    val l = min(pts.first().first, pts.last().first)
                    val t = min(pts.first().second, pts.last().second)
                    val r = max(pts.first().first, pts.last().first)
                    val b = max(pts.first().second, pts.last().second)
                    canvas.drawRect(l, t, r, b, paint)
                }
                AnnotTools.FREEHAND -> if (pts.size >= 2) {
                    val path = AndroidPath().apply {
                        moveTo(pts.first().first, pts.first().second)
                        pts.drop(1).forEach { lineTo(it.first, it.second) }
                    }
                    canvas.drawPath(path, paint)
                }
                AnnotTools.TEXT -> {
                    paint.style = Paint.Style.FILL
                    paint.textSize = (34f + stroke.strokeWidth * 2f) * scaleFactor
                    paint.isFakeBoldText = true
                    paint.setShadowLayer(6f * scaleFactor, 0f, 2f * scaleFactor, android.graphics.Color.BLACK)
                    canvas.drawText(stroke.text, pts.first().first, pts.first().second, paint)
                }
            }
        }

        context.contentResolver.openOutputStream(destUri)?.use { out ->
            mutable.compress(Bitmap.CompressFormat.PNG, 95, out)
        } ?: run {
            mutable.recycle()
            return@withContext false
        }
        mutable.recycle()
        true
    } catch (_: Exception) {
        false
    }
}

@Composable
fun SideBySideImageCompareDialog(
    leftTitle: String,
    leftFile: File,
    rightTitle: String,
    rightFile: File,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = Color.Black.copy(alpha = 0.96f)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .systemBarsPadding()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Chart Side-by-Side Comparison",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close compare", tint = Color.White)
                    }
                }

                BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    val useRow = maxWidth >= 560.dp
                    if (useRow) {
                        Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            ComparePane(leftTitle, leftFile, Modifier.weight(1f).fillMaxSize())
                            ComparePane(rightTitle, rightFile, Modifier.weight(1f).fillMaxSize())
                        }
                    } else {
                        Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            ComparePane(leftTitle, leftFile, Modifier.weight(1f).fillMaxWidth())
                            ComparePane(rightTitle, rightFile, Modifier.weight(1f).fillMaxWidth())
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ComparePane(
    title: String,
    file: File,
    modifier: Modifier
) {
    var scale by remember(file.path) { mutableFloatStateOf(1f) }
    var offset by remember(file.path) { mutableStateOf(Offset.Zero) }
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF0E121B))
            .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(12.dp))
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium,
            color = SignalBlue,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .pointerInput(file.path) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        val next = (scale * zoom).coerceIn(1f, 4f)
                        scale = next
                        offset = if (next > 1f) Offset(offset.x + pan.x, offset.y + pan.y) else Offset.Zero
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            AsyncImage(
                model = file,
                contentDescription = title,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer(scaleX = scale, scaleY = scale, translationX = offset.x, translationY = offset.y)
            )
        }
    }
}
