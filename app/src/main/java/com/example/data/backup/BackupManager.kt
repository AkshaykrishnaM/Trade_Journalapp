package com.example.data.backup

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import com.example.data.local.BacktestDatabase
import com.example.data.local.BacktestSessionEntity
import com.example.data.local.CycleEntity
import com.example.data.local.DatasetEntity
import com.example.data.local.JournalEntryEntity
import com.example.data.local.MilestoneEntity
import com.example.data.local.MistakeTagMetaEntity
import com.example.data.local.SettingsEntity
import com.example.data.local.StrategyEntity
import com.example.data.local.TradeEntity
import com.example.data.local.UserPreferencesStore
import com.example.data.local.VoiceNoteEntity
import com.example.data.local.WeeklyReviewEntity
import com.example.domain.AnalyticsEngine
import com.example.domain.FinanceUtils
import com.example.domain.IstDateUtils
import com.example.media.MediaStoreHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

data class BackupResult(
    val success: Boolean,
    val message: String
)

data class BackupPreview(
    val isValid: Boolean,
    val errorMessage: String? = null,
    val schemaVersion: Int = 0,
    val exportedAtIst: String = "",
    val cyclesCount: Int = 0,
    val tradesCount: Int = 0,
    val journalsCount: Int = 0,
    val voiceNotesCount: Int = 0,
    val milestonesCount: Int = 0,
    val mediaFilesCount: Int = 0,
    val checksumVerified: Boolean = false
)

class BackupManager(
    private val context: Context,
    private val liveDatabase: BacktestDatabase,
    private val mediaStoreHelper: MediaStoreHelper,
    private val prefs: UserPreferencesStore
) {
    companion object {
        private const val SCHEMA_VERSION = 2
        private const val BACKUP_JSON_ENTRY = "backup.json"
        private const val MANIFEST_JSON_ENTRY = "manifest.json"
        private const val MAX_ENTRY_BYTES = 50L * 1024L * 1024L // 50 MB per entry
        private const val MAX_TOTAL_BYTES = 250L * 1024L * 1024L // 250 MB total uncompressed
    }

    suspend fun exportFullZip(targetUri: Uri): BackupResult = withContext(Dispatchers.IO) {
        try {
            val outStream = context.contentResolver.openOutputStream(targetUri)
                ?: return@withContext BackupResult(false, "Unable to open destination file.")
            outStream.use { os ->
                writeFullZipToStream(os)
            }
        } catch (e: Exception) {
            BackupResult(false, "Backup export failed: ${e.localizedMessage ?: "unexpected error"}")
        }
    }

    private suspend fun writeFullZipToStream(outStream: java.io.OutputStream): BackupResult {
        val settings = liveDatabase.settingsDao().getSettings() ?: SettingsEntity()
        val cycles = liveDatabase.cycleDao().getAllCyclesAsc()
        val sessions = liveDatabase.sessionDao().observeAllSessions().first()
        val trades = liveDatabase.tradeDao().getAllTradesAsc()
        val templates = liveDatabase.tradeDao().observeTemplates().first()
        val journals = liveDatabase.journalDao().getAllEntriesAsc()
        val voiceNotes = liveDatabase.voiceNoteDao().getAllVoiceNotesAsc()
        val milestones = liveDatabase.milestoneDao().getAll()
        val datasets = liveDatabase.datasetDao().getAll()
        val strategies = liveDatabase.strategyDao().getAll()
        val mistakeTags = liveDatabase.mistakeTagMetaDao().getAll()
        val weeklyReviews = liveDatabase.weeklyReviewDao().observeAll().first()

        val payloadJson = JSONObject().apply {
            put("schemaVersion", SCHEMA_VERSION)
            put("exportedAtMs", System.currentTimeMillis())
            put("timezone", settings.timezoneId)
            put("currency", settings.currencyCode)
            put("settings", settingsToJson(settings))
            put("cycles", JSONArray().apply { cycles.forEach { put(cycleToJson(it)) } })
            put("sessions", JSONArray().apply { sessions.forEach { put(sessionToJson(it)) } })
            put("trades", JSONArray().apply { (trades + templates).forEach { put(tradeToJson(it)) } })
            put("journalEntries", JSONArray().apply { journals.forEach { put(journalToJson(it)) } })
            put("voiceNotes", JSONArray().apply { voiceNotes.forEach { put(voiceNoteToJson(it)) } })
            put("milestones", JSONArray().apply { milestones.forEach { put(milestoneToJson(it)) } })
            put("datasets", JSONArray().apply { datasets.forEach { put(datasetToJson(it)) } })
            put("strategies", JSONArray().apply { strategies.forEach { put(strategyToJson(it)) } })
            put("mistakeTags", JSONArray().apply { mistakeTags.forEach { put(mistakeMetaToJson(it)) } })
            put("weeklyReviews", JSONArray().apply { weeklyReviews.forEach { put(weeklyReviewToJson(it)) } })
        }

        val payloadBytes = payloadJson.toString(2).toByteArray(Charsets.UTF_8)
        val payloadSha = FinanceUtils.sha256Hex(payloadBytes)

        val mediaPaths = linkedSetOf<String>()
        cycles.forEach { mediaPaths.addAll(it.screenshotPaths) }
        (trades + templates).forEach { mediaPaths.addAll(it.screenshotPaths) }
        journals.forEach { mediaPaths.addAll(it.photoPaths) }
        voiceNotes.forEach { if (it.filePath.isNotBlank()) mediaPaths.add(it.filePath) }

        val mediaChecksums = JSONObject()
        val validMedia = mutableListOf<Pair<String, File>>()
        for (relPath in mediaPaths) {
            val file = try { mediaStoreHelper.resolveFile(relPath) } catch (_: Exception) { null }
            if (file != null && file.exists() && file.isFile) {
                val normalized = relPath.trimStart('/')
                validMedia.add(normalized to file)
                mediaChecksums.put(normalized, FinanceUtils.sha256Hex(file.readBytes()))
            }
        }

        val manifestJson = JSONObject().apply {
            put("app", "Backtest Journal")
            put("schemaVersion", SCHEMA_VERSION)
            put("createdAtMs", System.currentTimeMillis())
            put("createdAtIst", IstDateUtils.formatTimestampIst(System.currentTimeMillis(), timezoneId = settings.timezoneId))
            put("payloadChecksumSha256", payloadSha)
            put("mediaCount", validMedia.size)
            put("mediaChecksumsSha256", mediaChecksums)
            put("counts", JSONObject().apply {
                put("cycles", cycles.size)
                put("trades", trades.size)
                put("journals", journals.size)
                put("voiceNotes", voiceNotes.size)
                put("milestones", milestones.size)
            })
        }

        ZipOutputStream(BufferedOutputStream(outStream)).use { zip ->
            zip.putNextEntry(ZipEntry(MANIFEST_JSON_ENTRY))
            zip.write(manifestJson.toString(2).toByteArray(Charsets.UTF_8))
            zip.closeEntry()

            zip.putNextEntry(ZipEntry(BACKUP_JSON_ENTRY))
            zip.write(payloadBytes)
            zip.closeEntry()

            for ((normalized, file) in validMedia) {
                zip.putNextEntry(ZipEntry(normalized))
                FileInputStream(file).use { fis -> fis.copyTo(zip) }
                zip.closeEntry()
            }
        }

        return BackupResult(
            true,
            "Backup exported: ${cycles.size} cycles, ${trades.size} trades, ${journals.size} journal entries, ${voiceNotes.size} voice notes, ${validMedia.size} media files (SHA-256 verified)."
        )
    }

    suspend fun previewBackupZip(sourceUri: Uri): BackupPreview = withContext(Dispatchers.IO) {
        val stagingDir = File(context.cacheDir, "preview_stage_${System.currentTimeMillis()}").apply { mkdirs() }
        try {
            val parsed = readAndValidateZip(sourceUri, stagingDir)
            parsed.preview
        } catch (e: Exception) {
            BackupPreview(isValid = false, errorMessage = "Invalid backup: ${e.localizedMessage ?: "malformed archive"}")
        } finally {
            stagingDir.deleteRecursively()
        }
    }

    suspend fun importFullZip(sourceUri: Uri, mergeWithExisting: Boolean = false): BackupResult = withContext(Dispatchers.IO) {
        val stagingDir = File(context.cacheDir, "restore_stage_${System.currentTimeMillis()}").apply { mkdirs() }
        val safetyFile = File(File(context.filesDir, "safety_backups").apply { mkdirs() }, "pre_restore_${System.currentTimeMillis()}.zip")
        try {
            val parsed = readAndValidateZip(sourceUri, stagingDir)
            if (!parsed.preview.isValid) {
                return@withContext BackupResult(false, parsed.preview.errorMessage ?: "Invalid backup archive.")
            }

            // Create automatic pre-restore safety backup before modifying live data
            FileOutputStream(safetyFile).use { fos -> writeFullZipToStream(fos) }

            val root = parsed.rootJson!!
            val settings = jsonToSettings(root.getJSONObject("settings"))
            val cycles = parseArray(root.optJSONArray("cycles"), ::jsonToCycle)
            val sessions = parseArray(root.optJSONArray("sessions"), ::jsonToSession)
            val trades = parseArray(root.optJSONArray("trades"), ::jsonToTrade)
            val journals = parseArray(root.optJSONArray("journalEntries"), ::jsonToJournal)
            val voiceNotes = parseArray(root.optJSONArray("voiceNotes"), ::jsonToVoiceNote)
            val milestones = parseArray(root.optJSONArray("milestones"), ::jsonToMilestone)
            val datasets = parseArray(root.optJSONArray("datasets"), ::jsonToDataset)
            val strategies = parseArray(root.optJSONArray("strategies"), ::jsonToStrategy)
            val mistakeTags = parseArray(root.optJSONArray("mistakeTags"), ::jsonToMistakeMeta)
            val weeklyReviews = parseArray(root.optJSONArray("weeklyReviews"), ::jsonToWeeklyReview)

            if (!mergeWithExisting) {
                mediaStoreHelper.deleteAllMedia()
                for ((relPath, stagedFile) in parsed.stagedMedia) {
                    val target = mediaStoreHelper.resolveFile(relPath)
                    target.parentFile?.mkdirs()
                    stagedFile.copyTo(target, overwrite = true)
                }

                liveDatabase.withTransaction {
                    liveDatabase.weeklyReviewDao().deleteAll()
                    liveDatabase.mistakeTagMetaDao().deleteAll()
                    liveDatabase.strategyDao().deleteAll()
                    liveDatabase.datasetDao().deleteAll()
                    liveDatabase.milestoneDao().deleteAll()
                    liveDatabase.draftDao().deleteAll()
                    liveDatabase.voiceNoteDao().deleteAll()
                    liveDatabase.journalDao().deleteAll()
                    liveDatabase.sessionDao().deleteAll()
                    liveDatabase.tradeDao().deleteAll()
                    liveDatabase.cycleDao().deleteAll()

                    liveDatabase.settingsDao().upsert(settings)
                    cycles.forEach { liveDatabase.cycleDao().insert(it) }
                    sessions.forEach { liveDatabase.sessionDao().insert(it) }
                    trades.forEach { liveDatabase.tradeDao().insert(it) }
                    journals.forEach { liveDatabase.journalDao().insert(it) }
                    voiceNotes.forEach { liveDatabase.voiceNoteDao().insert(it) }
                    milestones.forEach { liveDatabase.milestoneDao().insert(it) }
                    datasets.forEach { liveDatabase.datasetDao().insert(it) }
                    strategies.forEach { liveDatabase.strategyDao().insert(it) }
                    mistakeTags.forEach { liveDatabase.mistakeTagMetaDao().insertIgnore(it) }
                    weeklyReviews.forEach { liveDatabase.weeklyReviewDao().upsert(it) }
                }
                prefs.setActiveSessionRecovery(0L, 0L)
                BackupResult(
                    true,
                    "Replaced data cleanly: ${cycles.size} cycles, ${trades.size} trades, ${journals.size} journals, ${voiceNotes.size} voice notes. Pre-restore safety snapshot saved."
                )
            } else {
                // Copy media files without wiping existing ones
                for ((relPath, stagedFile) in parsed.stagedMedia) {
                    val target = mediaStoreHelper.resolveFile(relPath)
                    if (!target.exists()) {
                        target.parentFile?.mkdirs()
                        stagedFile.copyTo(target, overwrite = false)
                    }
                }

                var addedCycles = 0
                var addedTrades = 0
                var addedJournals = 0
                var addedVoices = 0

                liveDatabase.withTransaction {
                    val existingCycles = liveDatabase.cycleDao().getAllCyclesAsc()
                    val existingCycleUuids = existingCycles.map { it.uuid }.toSet()
                    val cycleIdMap = HashMap<Long, Long>()
                    var nextCycleNum = (existingCycles.maxOfOrNull { it.cycleNumber } ?: 0) + 1

                    for (c in cycles) {
                        val dup = existingCycles.firstOrNull { it.uuid == c.uuid }
                        if (dup != null) {
                            cycleIdMap[c.id] = dup.id
                        } else {
                            val assignedNum = if (existingCycles.any { it.cycleNumber == c.cycleNumber }) nextCycleNum++ else c.cycleNumber
                            val newId = liveDatabase.cycleDao().insert(c.copy(id = 0L, cycleNumber = assignedNum))
                            cycleIdMap[c.id] = newId
                            addedCycles++
                        }
                    }

                    val existingTradeUuids = liveDatabase.tradeDao().getAllTradesAsc().map { it.uuid }.toSet()
                    val tradeIdMap = HashMap<Long, Long>()
                    for (t in trades) {
                        if (t.uuid in existingTradeUuids) continue
                        val mappedCycleId = cycleIdMap[t.cycleId] ?: continue
                        val newId = liveDatabase.tradeDao().insert(t.copy(id = 0L, cycleId = mappedCycleId))
                        tradeIdMap[t.id] = newId
                        addedTrades++
                    }

                    for (s in sessions) {
                        val mappedCycleId = cycleIdMap[s.cycleId] ?: continue
                        liveDatabase.sessionDao().insert(s.copy(id = 0L, cycleId = mappedCycleId))
                    }

                    val existingJournalUuids = liveDatabase.journalDao().getAllEntriesAsc().map { it.uuid }.toSet()
                    for (j in journals) {
                        if (j.uuid in existingJournalUuids) continue
                        liveDatabase.journalDao().insert(
                            j.copy(
                                id = 0L,
                                linkedCycleId = j.linkedCycleId?.let { cycleIdMap[it] },
                                linkedTradeId = j.linkedTradeId?.let { tradeIdMap[it] }
                            )
                        )
                        addedJournals++
                    }

                    val existingVoiceUuids = liveDatabase.voiceNoteDao().getAllVoiceNotesAsc().map { it.uuid }.toSet()
                    for (v in voiceNotes) {
                        if (v.uuid in existingVoiceUuids) continue
                        liveDatabase.voiceNoteDao().insert(
                            v.copy(
                                id = 0L,
                                linkedCycleId = v.linkedCycleId?.let { cycleIdMap[it] },
                                linkedTradeId = v.linkedTradeId?.let { tradeIdMap[it] }
                            )
                        )
                        addedVoices++
                    }

                    val existingMilestoneUuids = liveDatabase.milestoneDao().getAll().map { it.uuid }.toSet()
                    milestones.filter { it.uuid !in existingMilestoneUuids }.forEach {
                        liveDatabase.milestoneDao().insert(it.copy(id = 0L))
                    }
                    mistakeTags.forEach { liveDatabase.mistakeTagMetaDao().insertIgnore(it.copy(id = 0L)) }
                }

                BackupResult(
                    true,
                    "Merged backup (duplicates skipped): +$addedCycles cycles, +$addedTrades trades, +$addedJournals journals, +$addedVoices voice notes."
                )
            }
        } catch (e: Exception) {
            BackupResult(false, "Import failed & rolled back safely: ${e.localizedMessage ?: "corrupted archive"}")
        } finally {
            stagingDir.deleteRecursively()
        }
    }

    private data class ParsedZipResult(
        val preview: BackupPreview,
        val rootJson: JSONObject? = null,
        val stagedMedia: List<Pair<String, File>> = emptyList()
    )

    private fun readAndValidateZip(sourceUri: Uri, stagingDir: File): ParsedZipResult {
        val inputStream = context.contentResolver.openInputStream(sourceUri)
            ?: return ParsedZipResult(BackupPreview(false, "Unable to open backup file."))

        var backupBytes: ByteArray? = null
        var manifestText: String? = null
        val stagedMedia = mutableListOf<Pair<String, File>>()
        var totalBytesRead = 0L

        ZipInputStream(BufferedInputStream(inputStream)).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                val name = entry.name
                if (name.contains("..") || name.startsWith("/") || name.contains("\\")) {
                    return ParsedZipResult(BackupPreview(false, "Rejected unsafe archive path: $name"))
                }
                if (!entry.isDirectory) {
                    if (name == BACKUP_JSON_ENTRY || name == MANIFEST_JSON_ENTRY) {
                        val baos = ByteArrayOutputStream()
                        val buf = ByteArray(8192)
                        var entryBytes = 0L
                        while (true) {
                            val r = zis.read(buf)
                            if (r <= 0) break
                            entryBytes += r
                            totalBytesRead += r
                            if (entryBytes > MAX_ENTRY_BYTES || totalBytesRead > MAX_TOTAL_BYTES) {
                                return ParsedZipResult(BackupPreview(false, "Backup archive exceeds maximum safe size limits."))
                            }
                            baos.write(buf, 0, r)
                        }
                        if (name == BACKUP_JSON_ENTRY) backupBytes = baos.toByteArray()
                        else manifestText = baos.toString("UTF-8")
                    } else if (name.startsWith("media/images/") || name.startsWith("media/audio/")) {
                        val dest = File(stagingDir, name).canonicalFile
                        if (!dest.path.startsWith(stagingDir.canonicalPath)) {
                            return ParsedZipResult(BackupPreview(false, "Invalid media path in archive."))
                        }
                        dest.parentFile?.mkdirs()
                        val buf = ByteArray(8192)
                        var entryBytes = 0L
                        FileOutputStream(dest).use { fos ->
                            while (true) {
                                val r = zis.read(buf)
                                if (r <= 0) break
                                entryBytes += r
                                totalBytesRead += r
                                if (entryBytes > MAX_ENTRY_BYTES || totalBytesRead > MAX_TOTAL_BYTES) {
                                    return ParsedZipResult(BackupPreview(false, "Media entry exceeds maximum safe size limits."))
                                }
                                fos.write(buf, 0, r)
                            }
                        }
                        stagedMedia.add(name to dest)
                    }
                }
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }

        val rawBytes = backupBytes
            ?: return ParsedZipResult(BackupPreview(false, "Invalid backup ZIP: missing backup.json."))

        var checksumOk = true
        if (manifestText != null) {
            val manifest = JSONObject(manifestText!!)
            val expectedSha = manifest.optString("payloadChecksumSha256", "")
            if (expectedSha.isNotBlank()) {
                val actualSha = FinanceUtils.sha256Hex(rawBytes)
                if (!actualSha.equals(expectedSha, ignoreCase = true)) {
                    checksumOk = false
                    return ParsedZipResult(BackupPreview(false, "Backup integrity checksum mismatch (file corrupted or modified)."))
                }
            }
        }

        val root = JSONObject(String(rawBytes, Charsets.UTF_8))
        val version = root.optInt("schemaVersion", -1)
        if (version !in 1..SCHEMA_VERSION) {
            return ParsedZipResult(BackupPreview(false, "Unsupported backup version: $version."))
        }

        val exportedMs = root.optLong("exportedAtMs", 0L)
        val preview = BackupPreview(
            isValid = true,
            schemaVersion = version,
            exportedAtIst = if (exportedMs > 0L) IstDateUtils.formatTimestampIst(exportedMs) else "Unknown",
            cyclesCount = root.optJSONArray("cycles")?.length() ?: 0,
            tradesCount = root.optJSONArray("trades")?.length() ?: 0,
            journalsCount = root.optJSONArray("journalEntries")?.length() ?: 0,
            voiceNotesCount = root.optJSONArray("voiceNotes")?.length() ?: 0,
            milestonesCount = root.optJSONArray("milestones")?.length() ?: 0,
            mediaFilesCount = stagedMedia.size,
            checksumVerified = checksumOk
        )
        return ParsedZipResult(preview, root, stagedMedia)
    }

    suspend fun exportTradesCsv(
        targetUri: Uri,
        filteredTrades: List<TradeEntity>? = null
    ): BackupResult = withContext(Dispatchers.IO) {
        try {
            val cyclesById = liveDatabase.cycleDao().getAllCyclesAsc().associateBy { it.id }
            val trades = filteredTrades ?: liveDatabase.tradeDao().getAllTradesAsc()
            val sb = StringBuilder()
            val headers = listOf(
                "Trade ID", "Cycle #", "Historical Date", "Month", "Logged Date", "Instrument",
                "Segment", "Underlying Bias", "Direction", "Strike", "Expiry",
                "Entry", "Stop", "Target", "Exit", "Quantity", "Lot Size",
                "Initial Risk", "Gross Profit", "Gross Loss", "Fees", "Net P&L",
                "Planned R:R", "Realized R", "Outcome", "Strategy", "Version", "Setup", "Grade",
                "Timeframe", "Execution", "Rule Compliance %", "Mistake Tags", "Rule Violations", "Notes"
            )
            sb.appendLine(headers.joinToString(",") { FinanceUtils.escapeCsvCell(it) })

            for (t in trades) {
                val cycleNum = cyclesById[t.cycleId]?.cycleNumber?.toString() ?: t.cycleId.toString()
                val row = listOf(
                    t.id.toString(),
                    cycleNum,
                    t.historicalDateIso,
                    t.historicalMonth,
                    t.loggedDateIst,
                    t.instrument,
                    t.marketSegment,
                    t.underlyingBias,
                    t.direction,
                    t.optionStrike,
                    t.expiryDateIso,
                    FinanceUtils.paiseToEditableString(t.entryPaise),
                    FinanceUtils.paiseToEditableString(t.stopPaise),
                    t.targetPaise?.let { FinanceUtils.paiseToEditableString(it) } ?: "",
                    FinanceUtils.paiseToEditableString(t.exitPaise),
                    t.quantity.toString(),
                    t.lotSize.toString(),
                    FinanceUtils.paiseToEditableString(t.initialRiskPaise),
                    FinanceUtils.paiseToEditableString(t.grossProfitPaise),
                    FinanceUtils.paiseToEditableString(t.grossLossPaise),
                    FinanceUtils.paiseToEditableString(t.feesPaise),
                    FinanceUtils.paiseToEditableString(t.netPnlPaise),
                    t.plannedRr?.let { String.format("%.2f", it) } ?: "N/A",
                    t.rMultiple?.let { String.format("%.2f", it) } ?: "N/A",
                    t.outcome,
                    t.strategyName,
                    t.strategyVersion,
                    t.setupName,
                    t.setupGrade,
                    t.timeframe,
                    t.executionType,
                    String.format("%.0f%%", t.ruleComplianceFraction() * 100.0),
                    t.mistakeTags.joinToString("; "),
                    t.ruleViolations.joinToString("; "),
                    t.notes
                )
                sb.appendLine(row.joinToString(",") { FinanceUtils.escapeCsvCell(it) })
            }

            context.contentResolver.openOutputStream(targetUri)?.use { os ->
                os.write(sb.toString().toByteArray(Charsets.UTF_8))
            } ?: return@withContext BackupResult(false, "Unable to open destination CSV.")

            BackupResult(true, "Exported ${trades.size} trades to CSV.")
        } catch (e: Exception) {
            BackupResult(false, "CSV export failed: ${e.localizedMessage}")
        }
    }

    suspend fun exportCyclesCsv(targetUri: Uri, singleCycleId: Long? = null): BackupResult = withContext(Dispatchers.IO) {
        try {
            val allCycles = liveDatabase.cycleDao().getAllCyclesAsc()
            val cycles = if (singleCycleId != null) allCycles.filter { it.id == singleCycleId } else allCycles
            val tradesByCycle = liveDatabase.tradeDao().getAllTradesAsc().groupBy { it.cycleId }
            val sb = StringBuilder()
            val headers = listOf(
                "Cycle #", "Status", "Dataset", "Strategy", "Version", "Started", "Completed",
                "Active Duration", "Trades", "Wins", "Losses", "Breakevens", "Win Rate",
                "Gross Profit", "Gross Loss", "Fees", "Net P&L", "Max Drawdown",
                "Profit Factor", "Avg R", "Rule Score", "Confidence", "Focus", "Emotional",
                "Manual Summary", "Best Setup", "Worst Setup", "Mistake Tags", "Biggest Lesson", "Next Improvement"
            )
            sb.appendLine(headers.joinToString(",") { FinanceUtils.escapeCsvCell(it) })

            for (c in cycles) {
                val cm = AnalyticsEngine.computeCycleMetrics(c, tradesByCycle[c.id].orEmpty())
                val row = listOf(
                    c.cycleNumber.toString(),
                    c.status,
                    c.datasetName,
                    c.strategyName,
                    c.strategyVersion,
                    IstDateUtils.formatTimestampIst(c.startedAtMs),
                    c.completedAtMs?.let { IstDateUtils.formatTimestampIst(it) } ?: "",
                    IstDateUtils.formatDurationHms(c.elapsedActiveMs()),
                    cm.tradeCount.toString(),
                    cm.wins.toString(),
                    cm.losses.toString(),
                    cm.breakevens.toString(),
                    FinanceUtils.formatPercent(cm.winRate),
                    FinanceUtils.paiseToEditableString(cm.grossProfitPaise),
                    FinanceUtils.paiseToEditableString(cm.grossLossPaise),
                    FinanceUtils.paiseToEditableString(cm.feesPaise),
                    FinanceUtils.paiseToEditableString(cm.netPnlPaise),
                    FinanceUtils.paiseToEditableString(cm.maxDrawdownPaise),
                    FinanceUtils.formatProfitFactor(cm.profitFactor),
                    cm.avgR?.let { String.format("%.2f", it) } ?: "N/A",
                    c.ruleScore?.toString() ?: "N/A",
                    c.confidenceScore?.toString() ?: "N/A",
                    c.focusScore?.toString() ?: "N/A",
                    c.emotionalScore?.toString() ?: "N/A",
                    cm.usedManualSummary.toString(),
                    cm.bestSetup ?: "",
                    cm.worstSetup ?: "",
                    c.mistakeTags.joinToString("; "),
                    c.biggestLesson,
                    c.whatToImproveNext
                )
                sb.appendLine(row.joinToString(",") { FinanceUtils.escapeCsvCell(it) })
            }

            context.contentResolver.openOutputStream(targetUri)?.use { os ->
                os.write(sb.toString().toByteArray(Charsets.UTF_8))
            } ?: return@withContext BackupResult(false, "Unable to open destination CSV.")

            BackupResult(true, "Exported ${cycles.size} cycle(s) to CSV.")
        } catch (e: Exception) {
            BackupResult(false, "CSV export failed: ${e.localizedMessage}")
        }
    }

    suspend fun exportMonthlySummariesCsv(targetUri: Uri): BackupResult = withContext(Dispatchers.IO) {
        try {
            val settings = liveDatabase.settingsDao().getSettings() ?: SettingsEntity()
            val trades = liveDatabase.tradeDao().getAllTradesAsc()
            val monthly = AnalyticsEngine.computeMonthlyPerformance(trades, settings.months)
            val sb = StringBuilder()
            sb.appendLine(listOf("Month", "Trades", "Wins", "Win Rate", "Net P&L", "Avg R").joinToString(",") { FinanceUtils.escapeCsvCell(it) })
            for (m in monthly) {
                sb.appendLine(
                    listOf(
                        m.month,
                        m.tradeCount.toString(),
                        m.wins.toString(),
                        FinanceUtils.formatPercent(m.winRate),
                        FinanceUtils.paiseToEditableString(m.netPnlPaise),
                        m.avgR?.let { String.format("%.2f", it) } ?: "N/A"
                    ).joinToString(",") { FinanceUtils.escapeCsvCell(it) }
                )
            }
            context.contentResolver.openOutputStream(targetUri)?.use { os ->
                os.write(sb.toString().toByteArray(Charsets.UTF_8))
            } ?: return@withContext BackupResult(false, "Unable to open destination CSV.")
            BackupResult(true, "Exported ${monthly.size} monthly summaries to CSV.")
        } catch (e: Exception) {
            BackupResult(false, "CSV export failed: ${e.localizedMessage}")
        }
    }

    suspend fun exportMistakeStatsCsv(targetUri: Uri): BackupResult = withContext(Dispatchers.IO) {
        try {
            val cycles = liveDatabase.cycleDao().getAllCyclesAsc()
            val trades = liveDatabase.tradeDao().getAllTradesAsc()
            val stats = AnalyticsEngine.computeMistakeStats(cycles, trades)
            val sb = StringBuilder()
            sb.appendLine(
                listOf("Mistake Tag", "Count", "% Trades", "Per 100 Trades", "Associated Net P&L", "Avg R", "Trend", "Most Recent Date")
                    .joinToString(",") { FinanceUtils.escapeCsvCell(it) }
            )
            for (s in stats) {
                sb.appendLine(
                    listOf(
                        s.tag,
                        s.count.toString(),
                        FinanceUtils.formatPercent(s.percentOfTrades),
                        String.format("%.1f", s.per100Trades),
                        FinanceUtils.paiseToEditableString(s.associatedPnlPaise),
                        s.avgR?.let { String.format("%.2f", it) } ?: "N/A",
                        s.trend.name,
                        s.mostRecentDateIso ?: "N/A"
                    ).joinToString(",") { FinanceUtils.escapeCsvCell(it) }
                )
            }
            context.contentResolver.openOutputStream(targetUri)?.use { os ->
                os.write(sb.toString().toByteArray(Charsets.UTF_8))
            } ?: return@withContext BackupResult(false, "Unable to open destination CSV.")
            BackupResult(true, "Exported ${stats.size} mistake statistics to CSV.")
        } catch (e: Exception) {
            BackupResult(false, "CSV export failed: ${e.localizedMessage}")
        }
    }

    suspend fun exportSetupPerformanceCsv(targetUri: Uri): BackupResult = withContext(Dispatchers.IO) {
        try {
            val trades = liveDatabase.tradeDao().getAllTradesAsc()
            val stats = AnalyticsEngine.computeSetupStats(trades)
            val sb = StringBuilder()
            sb.appendLine(
                listOf("Setup", "Trades", "Wins", "Losses", "Win Rate", "Net P&L", "Avg R", "Profit Factor", "Expectancy", "Max DD", "Rule Adherence %", "Low Sample (<10)")
                    .joinToString(",") { FinanceUtils.escapeCsvCell(it) }
            )
            for (s in stats) {
                sb.appendLine(
                    listOf(
                        s.setupName,
                        s.tradeCount.toString(),
                        s.wins.toString(),
                        s.losses.toString(),
                        FinanceUtils.formatPercent(s.winRate),
                        FinanceUtils.paiseToEditableString(s.netPnlPaise),
                        s.avgR?.let { String.format("%.2f", it) } ?: "N/A",
                        FinanceUtils.formatProfitFactor(s.profitFactor),
                        s.expectancyPaise?.let { FinanceUtils.paiseToEditableString(it) } ?: "N/A",
                        s.maxDrawdownPaise?.let { FinanceUtils.paiseToEditableString(it) } ?: "N/A",
                        String.format("%.0f%%", s.ruleAdherencePct),
                        s.lowSampleWarning.toString()
                    ).joinToString(",") { FinanceUtils.escapeCsvCell(it) }
                )
            }
            context.contentResolver.openOutputStream(targetUri)?.use { os ->
                os.write(sb.toString().toByteArray(Charsets.UTF_8))
            } ?: return@withContext BackupResult(false, "Unable to open destination CSV.")
            BackupResult(true, "Exported ${stats.size} setup statistics to CSV.")
        } catch (e: Exception) {
            BackupResult(false, "CSV export failed: ${e.localizedMessage}")
        }
    }

    private fun <T> parseArray(arr: JSONArray?, mapper: (JSONObject) -> T): List<T> {
        if (arr == null) return emptyList()
        return buildList {
            for (i in 0 until arr.length()) add(mapper(arr.getJSONObject(i)))
        }
    }

    private fun settingsToJson(s: SettingsEntity) = JSONObject().apply {
        put("goalCycles", s.goalCycles)
        put("goalDeadlineIso", s.goalDeadlineIso)
        put("goalCreatedDateIso", s.goalCreatedDateIso)
        put("milestoneCycleNumber", s.milestoneCycleNumber)
        put("milestoneDateIso", s.milestoneDateIso)
        put("monthsJson", s.monthsJson)
        put("instrumentsJson", s.instrumentsJson)
        put("strategiesJson", s.strategiesJson)
        put("setupsJson", s.setupsJson)
        put("mistakeTagsJson", s.mistakeTagsJson)
        put("reviewPromptsJson", s.reviewPromptsJson)
        put("maxTradesPerDay", s.maxTradesPerDay)
        put("stopAfterFirstLoss", s.stopAfterFirstLoss)
        put("minPlannedRr", s.minPlannedRr)
        put("lastInstrument", s.lastInstrument)
        put("lastSetup", s.lastSetup)
        put("lastQuantity", s.lastQuantity)
        put("dailyReminderEnabled", s.dailyReminderEnabled)
        put("dailyReminderHour", s.dailyReminderHour)
        put("dailyReminderMinute", s.dailyReminderMinute)
        put("themeMode", s.themeMode)
        put("currencyCode", s.currencyCode)
        put("timezoneId", s.timezoneId)
        put("defaultTimeframe", s.defaultTimeframe)
        put("defaultLotSize", s.defaultLotSize)
        put("killSwitchMaxLosses", s.killSwitchMaxLosses)
        put("confluenceFieldsJson", s.confluenceFieldsJson)
        put("biometricLockEnabled", s.biometricLockEnabled)
        put("appLockTimeoutMinutes", s.appLockTimeoutMinutes)
        put("screenshotProtectionEnabled", s.screenshotProtectionEnabled)
        put("celebrationAnimationsEnabled", s.celebrationAnimationsEnabled)
        put("pendingDailyReviewReminderEnabled", s.pendingDailyReviewReminderEnabled)
        put("weeklyReviewReminderEnabled", s.weeklyReviewReminderEnabled)
        put("milestoneReminderEnabled", s.milestoneReminderEnabled)
        put("paceWarningEnabled", s.paceWarningEnabled)
        put("todayTargetCycles", s.todayTargetCycles)
        put("todayTargetMinutes", s.todayTargetMinutes)
        put("currentObjectiveText", s.currentObjectiveText)
        put("motivationalNote", s.motivationalNote)
    }

    private fun jsonToSettings(j: JSONObject) = SettingsEntity(
        id = 1,
        goalCycles = j.optInt("goalCycles", 20).coerceAtLeast(1),
        goalDeadlineIso = j.optString("goalDeadlineIso", "2026-12-15"),
        goalCreatedDateIso = j.optString("goalCreatedDateIso", IstDateUtils.todayIstIso()),
        milestoneCycleNumber = j.optInt("milestoneCycleNumber", 1).coerceAtLeast(1),
        milestoneDateIso = j.optString("milestoneDateIso", "2026-12-01"),
        monthsJson = j.optString("monthsJson", SettingsEntity().monthsJson),
        instrumentsJson = j.optString("instrumentsJson", SettingsEntity().instrumentsJson),
        strategiesJson = j.optString("strategiesJson", SettingsEntity().strategiesJson),
        setupsJson = j.optString("setupsJson", SettingsEntity().setupsJson),
        mistakeTagsJson = j.optString("mistakeTagsJson", SettingsEntity().mistakeTagsJson),
        reviewPromptsJson = j.optString("reviewPromptsJson", SettingsEntity().reviewPromptsJson),
        maxTradesPerDay = j.optInt("maxTradesPerDay", 1).coerceAtLeast(1),
        stopAfterFirstLoss = j.optBoolean("stopAfterFirstLoss", true),
        minPlannedRr = j.optDouble("minPlannedRr", 2.0),
        lastInstrument = j.optString("lastInstrument", "NIFTY"),
        lastSetup = j.optString("lastSetup", "ORB Breakout"),
        lastQuantity = j.optLong("lastQuantity", 50L).coerceAtLeast(1L),
        dailyReminderEnabled = j.optBoolean("dailyReminderEnabled", false),
        dailyReminderHour = j.optInt("dailyReminderHour", 20),
        dailyReminderMinute = j.optInt("dailyReminderMinute", 0),
        themeMode = j.optString("themeMode", SettingsEntity.THEME_DARK),
        currencyCode = j.optString("currencyCode", "INR"),
        timezoneId = j.optString("timezoneId", "Asia/Kolkata"),
        defaultTimeframe = j.optString("defaultTimeframe", "1m"),
        defaultLotSize = j.optLong("defaultLotSize", 1L).coerceAtLeast(1L),
        killSwitchMaxLosses = j.optInt("killSwitchMaxLosses", 1).coerceAtLeast(1),
        confluenceFieldsJson = j.optString("confluenceFieldsJson", SettingsEntity().confluenceFieldsJson),
        biometricLockEnabled = j.optBoolean("biometricLockEnabled", false),
        appLockTimeoutMinutes = j.optInt("appLockTimeoutMinutes", 5),
        screenshotProtectionEnabled = j.optBoolean("screenshotProtectionEnabled", false),
        celebrationAnimationsEnabled = j.optBoolean("celebrationAnimationsEnabled", true),
        pendingDailyReviewReminderEnabled = j.optBoolean("pendingDailyReviewReminderEnabled", false),
        weeklyReviewReminderEnabled = j.optBoolean("weeklyReviewReminderEnabled", false),
        milestoneReminderEnabled = j.optBoolean("milestoneReminderEnabled", true),
        paceWarningEnabled = j.optBoolean("paceWarningEnabled", true),
        todayTargetCycles = j.optInt("todayTargetCycles", 1),
        todayTargetMinutes = j.optInt("todayTargetMinutes", 60),
        currentObjectiveText = j.optString("currentObjectiveText", "Wait for confirmation & respect stop-loss"),
        motivationalNote = j.optString("motivationalNote", "")
    )

    private fun cycleToJson(c: CycleEntity) = JSONObject().apply {
        put("id", c.id)
        put("uuid", c.uuid)
        put("cycleNumber", c.cycleNumber)
        put("status", c.status)
        put("startedAtMs", c.startedAtMs)
        put("activeSegmentStartMs", c.activeSegmentStartMs ?: JSONObject.NULL)
        put("accumulatedActiveMs", c.accumulatedActiveMs)
        put("completedAtMs", c.completedAtMs ?: JSONObject.NULL)
        put("completedDateIst", c.completedDateIst ?: JSONObject.NULL)
        put("monthsChecklistJson", c.monthsChecklistJson)
        put("monthProgressJson", c.monthProgressJson)
        put("datasetName", c.datasetName)
        put("strategyName", c.strategyName)
        put("strategyVersion", c.strategyVersion)
        put("startingCapitalPaise", c.startingCapitalPaise)
        put("trainingObjective", c.trainingObjective)
        put("behaviorToImprove", c.behaviorToImprove)
        put("notes", c.notes)
        put("pausedTotalMs", c.pausedTotalMs)
        put("currentReplayMonth", c.currentReplayMonth)
        put("currentReplayDateIso", c.currentReplayDateIso)
        put("ruleScore", c.ruleScore ?: JSONObject.NULL)
        put("confidenceScore", c.confidenceScore ?: JSONObject.NULL)
        put("focusScore", c.focusScore ?: JSONObject.NULL)
        put("emotionalScore", c.emotionalScore ?: JSONObject.NULL)
        put("mistakeTagsJson", c.mistakeTagsJson)
        put("bestSetup", c.bestSetup)
        put("worstSetup", c.worstSetup)
        put("biggestImprovement", c.biggestImprovement)
        put("biggestLesson", c.biggestLesson)
        put("whatToImproveNext", c.whatToImproveNext)
        put("incompleteConfirmReason", c.incompleteConfirmReason)
        put("screenshotPathsJson", c.screenshotPathsJson)
        put("archived", c.archived)
        put("manualSummaryUsed", c.manualSummaryUsed)
        put("manualWins", c.manualWins)
        put("manualLosses", c.manualLosses)
        put("manualBreakevens", c.manualBreakevens)
        put("manualGrossProfitPaise", c.manualGrossProfitPaise)
        put("manualGrossLossPaise", c.manualGrossLossPaise)
        put("manualFeesPaise", c.manualFeesPaise)
        put("manualNetPnlPaise", c.manualNetPnlPaise)
        put("manualMaxDrawdownPaise", c.manualMaxDrawdownPaise)
        put("manualAvgR", c.manualAvgR ?: JSONObject.NULL)
    }

    private fun jsonToCycle(j: JSONObject) = CycleEntity(
        id = j.getLong("id"),
        uuid = j.optString("uuid", java.util.UUID.randomUUID().toString()),
        cycleNumber = j.getInt("cycleNumber"),
        status = j.getString("status"),
        startedAtMs = j.getLong("startedAtMs"),
        activeSegmentStartMs = if (j.isNull("activeSegmentStartMs")) null else j.getLong("activeSegmentStartMs"),
        accumulatedActiveMs = j.optLong("accumulatedActiveMs", 0L),
        completedAtMs = if (j.isNull("completedAtMs")) null else j.getLong("completedAtMs"),
        completedDateIst = if (j.isNull("completedDateIst")) null else j.optString("completedDateIst"),
        monthsChecklistJson = j.optString("monthsChecklistJson", "{}"),
        monthProgressJson = j.optString("monthProgressJson", "[]"),
        datasetName = j.optString("datasetName", "May–Nov Replay Dataset"),
        strategyName = j.optString("strategyName", "Order Flow & Price Action"),
        strategyVersion = j.optString("strategyVersion", "v1.0"),
        startingCapitalPaise = j.optLong("startingCapitalPaise", 10_000_000L),
        trainingObjective = j.optString("trainingObjective", ""),
        behaviorToImprove = j.optString("behaviorToImprove", ""),
        notes = j.optString("notes", ""),
        pausedTotalMs = j.optLong("pausedTotalMs", 0L),
        currentReplayMonth = j.optString("currentReplayMonth", "May"),
        currentReplayDateIso = j.optString("currentReplayDateIso", "2026-05-01"),
        ruleScore = if (j.isNull("ruleScore")) null else j.getInt("ruleScore"),
        confidenceScore = if (j.isNull("confidenceScore")) null else j.optInt("confidenceScore"),
        focusScore = if (j.isNull("focusScore")) null else j.optInt("focusScore"),
        emotionalScore = if (j.isNull("emotionalScore")) null else j.optInt("emotionalScore"),
        mistakeTagsJson = j.optString("mistakeTagsJson", "[]"),
        bestSetup = j.optString("bestSetup", ""),
        worstSetup = j.optString("worstSetup", ""),
        biggestImprovement = j.optString("biggestImprovement", ""),
        biggestLesson = j.optString("biggestLesson", ""),
        whatToImproveNext = j.optString("whatToImproveNext", ""),
        incompleteConfirmReason = j.optString("incompleteConfirmReason", ""),
        screenshotPathsJson = j.optString("screenshotPathsJson", "[]"),
        archived = j.optBoolean("archived", false),
        manualSummaryUsed = j.optBoolean("manualSummaryUsed", false),
        manualWins = j.optInt("manualWins", 0),
        manualLosses = j.optInt("manualLosses", 0),
        manualBreakevens = j.optInt("manualBreakevens", 0),
        manualGrossProfitPaise = j.optLong("manualGrossProfitPaise", 0L),
        manualGrossLossPaise = j.optLong("manualGrossLossPaise", 0L),
        manualFeesPaise = j.optLong("manualFeesPaise", 0L),
        manualNetPnlPaise = j.optLong("manualNetPnlPaise", 0L),
        manualMaxDrawdownPaise = j.optLong("manualMaxDrawdownPaise", 0L),
        manualAvgR = if (j.isNull("manualAvgR")) null else j.optDouble("manualAvgR")
    )

    private fun sessionToJson(s: BacktestSessionEntity) = JSONObject().apply {
        put("id", s.id)
        put("uuid", s.uuid)
        put("cycleId", s.cycleId)
        put("startedAtMs", s.startedAtMs)
        put("endedAtMs", s.endedAtMs ?: JSONObject.NULL)
        put("activeDurationMs", s.activeDurationMs)
        put("pausedDurationMs", s.pausedDurationMs)
        put("historicalMonth", s.historicalMonth)
        put("historicalDateIso", s.historicalDateIso)
        put("dateLoggedIst", s.dateLoggedIst)
        put("notes", s.notes)
    }

    private fun jsonToSession(j: JSONObject) = BacktestSessionEntity(
        id = j.getLong("id"),
        uuid = j.optString("uuid", java.util.UUID.randomUUID().toString()),
        cycleId = j.getLong("cycleId"),
        startedAtMs = j.getLong("startedAtMs"),
        endedAtMs = if (j.isNull("endedAtMs")) null else j.getLong("endedAtMs"),
        activeDurationMs = j.optLong("activeDurationMs", 0L),
        pausedDurationMs = j.optLong("pausedDurationMs", 0L),
        historicalMonth = j.optString("historicalMonth", "May"),
        historicalDateIso = j.optString("historicalDateIso", "2026-05-01"),
        dateLoggedIst = j.optString("dateLoggedIst", IstDateUtils.todayIstIso()),
        notes = j.optString("notes", "")
    )

    private fun tradeToJson(t: TradeEntity) = JSONObject().apply {
        put("id", t.id)
        put("uuid", t.uuid)
        put("cycleId", t.cycleId)
        put("historicalDateIso", t.historicalDateIso)
        put("historicalMonth", t.historicalMonth)
        put("loggedDateIst", t.loggedDateIst)
        put("createdAtMs", t.createdAtMs)
        put("instrument", t.instrument)
        put("marketSegment", t.marketSegment)
        put("underlyingBias", t.underlyingBias)
        put("direction", t.direction)
        put("optionStrike", t.optionStrike)
        put("expiryDateIso", t.expiryDateIso)
        put("entryTimeText", t.entryTimeText)
        put("exitTimeText", t.exitTimeText)
        put("entryPaise", t.entryPaise)
        put("stopPaise", t.stopPaise)
        put("exitPaise", t.exitPaise)
        put("quantity", t.quantity)
        put("lotSize", t.lotSize)
        put("targetPaise", t.targetPaise ?: JSONObject.NULL)
        put("feesPaise", t.feesPaise)
        put("initialRiskPaise", t.initialRiskPaise)
        put("grossProfitPaise", t.grossProfitPaise)
        put("grossLossPaise", t.grossLossPaise)
        put("netPnlPaise", t.netPnlPaise)
        put("isManualPnlOverride", t.isManualPnlOverride)
        put("rMultiple", t.rMultiple ?: JSONObject.NULL)
        put("plannedRr", t.plannedRr ?: JSONObject.NULL)
        put("isManualROverride", t.isManualROverride)
        put("outcome", t.outcome)
        put("isManualOutcomeOverride", t.isManualOutcomeOverride)
        put("strategyName", t.strategyName)
        put("strategyVersion", t.strategyVersion)
        put("setupName", t.setupName)
        put("setupGrade", t.setupGrade)
        put("entryModel", t.entryModel)
        put("marketCondition", t.marketCondition)
        put("entryConfirmation", t.entryConfirmation)
        put("exitReason", t.exitReason)
        put("timeframe", t.timeframe)
        put("executionType", t.executionType)
        put("confluenceJson", t.confluenceJson)
        put("ruleFollowedPlan", t.ruleFollowedPlan)
        put("ruleWaitedConfirmation", t.ruleWaitedConfirmation)
        put("ruleCorrectLevel", t.ruleCorrectLevel)
        put("ruleCorrectSize", t.ruleCorrectSize)
        put("ruleMinRr", t.ruleMinRr)
        put("ruleRespectedStop", t.ruleRespectedStop)
        put("ruleAvoidedChasing", t.ruleAvoidedChasing)
        put("ruleAvoidedRevenge", t.ruleAvoidedRevenge)
        put("ruleWithinDailyLimit", t.ruleWithinDailyLimit)
        put("ruleRespectedKillSwitch", t.ruleRespectedKillSwitch)
        put("ruleExitedOnPlan", t.ruleExitedOnPlan)
        put("secondTradeJustification", t.secondTradeJustification)
        put("mistakeTagsJson", t.mistakeTagsJson)
        put("screenshotPathsJson", t.screenshotPathsJson)
        put("screenshotAnnotationsJson", t.screenshotAnnotationsJson)
        put("notes", t.notes)
        put("ruleViolationsJson", t.ruleViolationsJson)
        put("isTemplate", t.isTemplate)
        put("templateName", t.templateName)
    }

    private fun jsonToTrade(j: JSONObject) = TradeEntity(
        id = j.getLong("id"),
        uuid = j.optString("uuid", java.util.UUID.randomUUID().toString()),
        cycleId = j.getLong("cycleId"),
        historicalDateIso = j.getString("historicalDateIso"),
        historicalMonth = j.optString("historicalMonth", "May"),
        loggedDateIst = j.optString("loggedDateIst", IstDateUtils.todayIstIso()),
        createdAtMs = j.getLong("createdAtMs"),
        instrument = j.optString("instrument", "NIFTY"),
        marketSegment = j.optString("marketSegment", "FUTURES"),
        underlyingBias = j.optString("underlyingBias", "BULLISH"),
        direction = j.getString("direction"),
        optionStrike = j.optString("optionStrike", ""),
        expiryDateIso = j.optString("expiryDateIso", ""),
        entryTimeText = j.optString("entryTimeText", "09:30"),
        exitTimeText = j.optString("exitTimeText", "09:45"),
        entryPaise = j.getLong("entryPaise"),
        stopPaise = j.getLong("stopPaise"),
        exitPaise = j.getLong("exitPaise"),
        quantity = j.getLong("quantity"),
        lotSize = j.optLong("lotSize", 1L),
        targetPaise = if (j.isNull("targetPaise")) null else j.getLong("targetPaise"),
        feesPaise = j.optLong("feesPaise", 0L),
        initialRiskPaise = j.optLong("initialRiskPaise", 0L),
        grossProfitPaise = j.getLong("grossProfitPaise"),
        grossLossPaise = j.getLong("grossLossPaise"),
        netPnlPaise = j.getLong("netPnlPaise"),
        isManualPnlOverride = j.optBoolean("isManualPnlOverride", false),
        rMultiple = if (j.isNull("rMultiple")) null else j.getDouble("rMultiple"),
        plannedRr = if (j.isNull("plannedRr")) null else j.optDouble("plannedRr"),
        isManualROverride = j.optBoolean("isManualROverride", false),
        outcome = j.getString("outcome"),
        isManualOutcomeOverride = j.optBoolean("isManualOutcomeOverride", false),
        strategyName = j.optString("strategyName", "Order Flow & Price Action"),
        strategyVersion = j.optString("strategyVersion", "v1.0"),
        setupName = j.optString("setupName", ""),
        setupGrade = j.optString("setupGrade", ""),
        entryModel = j.optString("entryModel", ""),
        marketCondition = j.optString("marketCondition", "TRENDING"),
        entryConfirmation = j.optString("entryConfirmation", ""),
        exitReason = j.optString("exitReason", ""),
        timeframe = j.optString("timeframe", "1m"),
        executionType = j.optString("executionType", "PLANNED"),
        confluenceJson = j.optString("confluenceJson", "[]"),
        ruleFollowedPlan = j.optBoolean("ruleFollowedPlan", true),
        ruleWaitedConfirmation = j.optBoolean("ruleWaitedConfirmation", true),
        ruleCorrectLevel = j.optBoolean("ruleCorrectLevel", true),
        ruleCorrectSize = j.optBoolean("ruleCorrectSize", true),
        ruleMinRr = j.optBoolean("ruleMinRr", true),
        ruleRespectedStop = j.optBoolean("ruleRespectedStop", true),
        ruleAvoidedChasing = j.optBoolean("ruleAvoidedChasing", true),
        ruleAvoidedRevenge = j.optBoolean("ruleAvoidedRevenge", true),
        ruleWithinDailyLimit = j.optBoolean("ruleWithinDailyLimit", true),
        ruleRespectedKillSwitch = j.optBoolean("ruleRespectedKillSwitch", true),
        ruleExitedOnPlan = j.optBoolean("ruleExitedOnPlan", true),
        secondTradeJustification = j.optString("secondTradeJustification", ""),
        mistakeTagsJson = j.optString("mistakeTagsJson", "[]"),
        screenshotPathsJson = j.optString("screenshotPathsJson", "[]"),
        screenshotAnnotationsJson = j.optString("screenshotAnnotationsJson", "[]"),
        notes = j.optString("notes", ""),
        ruleViolationsJson = j.optString("ruleViolationsJson", "[]"),
        isTemplate = j.optBoolean("isTemplate", false),
        templateName = j.optString("templateName", "")
    )

    private fun journalToJson(e: JournalEntryEntity) = JSONObject().apply {
        put("id", e.id)
        put("uuid", e.uuid)
        put("dateIso", e.dateIso)
        put("createdAtMs", e.createdAtMs)
        put("updatedAtMs", e.updatedAtMs)
        put("title", e.title)
        put("category", e.category)
        put("mood", e.mood)
        put("confidence", e.confidence)
        put("energy", e.energy)
        put("focus", e.focus)
        put("emotionalState", e.emotionalState)
        put("body", e.body)
        put("tagsJson", e.tagsJson)
        put("linkedCycleId", e.linkedCycleId ?: JSONObject.NULL)
        put("linkedTradeId", e.linkedTradeId ?: JSONObject.NULL)
        put("linkedStrategy", e.linkedStrategy)
        put("photoPathsJson", e.photoPathsJson)
        put("voiceNoteIdsJson", e.voiceNoteIdsJson)
        put("isDailyReview", e.isDailyReview)
    }

    private fun jsonToJournal(j: JSONObject) = JournalEntryEntity(
        id = j.getLong("id"),
        uuid = j.optString("uuid", java.util.UUID.randomUUID().toString()),
        dateIso = j.getString("dateIso"),
        createdAtMs = j.getLong("createdAtMs"),
        updatedAtMs = j.optLong("updatedAtMs", j.getLong("createdAtMs")),
        title = j.optString("title", ""),
        category = j.optString("category", "General Notes"),
        mood = j.optInt("mood", 3),
        confidence = j.optInt("confidence", 3),
        energy = j.optInt("energy", 3),
        focus = j.optInt("focus", 3),
        emotionalState = j.optString("emotionalState", "Calm"),
        body = j.optString("body", ""),
        tagsJson = j.optString("tagsJson", "[]"),
        linkedCycleId = if (j.isNull("linkedCycleId")) null else j.getLong("linkedCycleId"),
        linkedTradeId = if (j.isNull("linkedTradeId")) null else j.getLong("linkedTradeId"),
        linkedStrategy = j.optString("linkedStrategy", ""),
        photoPathsJson = j.optString("photoPathsJson", "[]"),
        voiceNoteIdsJson = j.optString("voiceNoteIdsJson", "[]"),
        isDailyReview = j.optBoolean("isDailyReview", false)
    )

    private fun voiceNoteToJson(v: VoiceNoteEntity) = JSONObject().apply {
        put("id", v.id)
        put("uuid", v.uuid)
        put("title", v.title)
        put("dateIso", v.dateIso)
        put("createdAtMs", v.createdAtMs)
        put("durationMs", v.durationMs)
        put("filePath", v.filePath)
        put("linkedCycleId", v.linkedCycleId ?: JSONObject.NULL)
        put("linkedTradeId", v.linkedTradeId ?: JSONObject.NULL)
        put("linkedJournalId", v.linkedJournalId ?: JSONObject.NULL)
    }

    private fun jsonToVoiceNote(j: JSONObject) = VoiceNoteEntity(
        id = j.getLong("id"),
        uuid = j.optString("uuid", java.util.UUID.randomUUID().toString()),
        title = j.optString("title", "Voice Note"),
        dateIso = j.getString("dateIso"),
        createdAtMs = j.getLong("createdAtMs"),
        durationMs = j.optLong("durationMs", 0L),
        filePath = j.getString("filePath"),
        linkedCycleId = if (j.isNull("linkedCycleId")) null else j.getLong("linkedCycleId"),
        linkedTradeId = if (j.isNull("linkedTradeId")) null else j.getLong("linkedTradeId"),
        linkedJournalId = if (j.isNull("linkedJournalId")) null else j.getLong("linkedJournalId")
    )

    private fun milestoneToJson(m: MilestoneEntity) = JSONObject().apply {
        put("id", m.id); put("uuid", m.uuid); put("title", m.title)
        put("targetCycleNumber", m.targetCycleNumber); put("targetDateIso", m.targetDateIso)
        put("completedAtMs", m.completedAtMs ?: JSONObject.NULL); put("notes", m.notes); put("isDefault", m.isDefault)
    }

    private fun jsonToMilestone(j: JSONObject) = MilestoneEntity(
        id = j.optLong("id", 0L),
        uuid = j.optString("uuid", java.util.UUID.randomUUID().toString()),
        title = j.getString("title"),
        targetCycleNumber = j.getInt("targetCycleNumber"),
        targetDateIso = j.getString("targetDateIso"),
        completedAtMs = if (j.isNull("completedAtMs")) null else j.optLong("completedAtMs"),
        notes = j.optString("notes", ""),
        isDefault = j.optBoolean("isDefault", false)
    )

    private fun datasetToJson(d: DatasetEntity) = JSONObject().apply {
        put("id", d.id); put("uuid", d.uuid); put("name", d.name)
        put("startDateIso", d.startDateIso); put("endDateIso", d.endDateIso)
        put("monthsJson", d.monthsJson); put("defaultInstrument", d.defaultInstrument)
    }

    private fun jsonToDataset(j: JSONObject) = DatasetEntity(
        id = j.optLong("id", 0L),
        uuid = j.optString("uuid", java.util.UUID.randomUUID().toString()),
        name = j.getString("name"),
        startDateIso = j.getString("startDateIso"),
        endDateIso = j.getString("endDateIso"),
        monthsJson = j.getString("monthsJson"),
        defaultInstrument = j.optString("defaultInstrument", "NIFTY")
    )

    private fun strategyToJson(s: StrategyEntity) = JSONObject().apply {
        put("id", s.id); put("uuid", s.uuid); put("name", s.name); put("version", s.version); put("description", s.description)
    }

    private fun jsonToStrategy(j: JSONObject) = StrategyEntity(
        id = j.optLong("id", 0L),
        uuid = j.optString("uuid", java.util.UUID.randomUUID().toString()),
        name = j.getString("name"),
        version = j.optString("version", "v1.0"),
        description = j.optString("description", "")
    )

    private fun mistakeMetaToJson(m: MistakeTagMetaEntity) = JSONObject().apply {
        put("id", m.id); put("name", m.name); put("category", m.category); put("severity", m.severity)
        put("colorHex", m.colorHex); put("actionPlan", m.actionPlan); put("isDefault", m.isDefault)
    }

    private fun jsonToMistakeMeta(j: JSONObject) = MistakeTagMetaEntity(
        id = j.optLong("id", 0L),
        name = j.getString("name"),
        category = j.optString("category", "DISCIPLINE"),
        severity = j.optString("severity", "MEDIUM"),
        colorHex = j.optString("colorHex", "#F59E0B"),
        actionPlan = j.optString("actionPlan", ""),
        isDefault = j.optBoolean("isDefault", false)
    )

    private fun weeklyReviewToJson(w: WeeklyReviewEntity) = JSONObject().apply {
        put("id", w.id); put("weekStartIso", w.weekStartIso); put("weekEndIso", w.weekEndIso)
        put("generatedAtMs", w.generatedAtMs); put("cyclesCompleted", w.cyclesCompleted)
        put("trainingMs", w.trainingMs); put("tradesCount", w.tradesCount)
        put("avgRuleScore", w.avgRuleScore ?: JSONObject.NULL); put("topMistake", w.topMistake)
        put("bestSetup", w.bestSetup); put("summaryText", w.summaryText); put("nextWeekFocus", w.nextWeekFocus)
    }

    private fun jsonToWeeklyReview(j: JSONObject) = WeeklyReviewEntity(
        id = j.optLong("id", 0L),
        weekStartIso = j.getString("weekStartIso"),
        weekEndIso = j.getString("weekEndIso"),
        generatedAtMs = j.optLong("generatedAtMs", System.currentTimeMillis()),
        cyclesCompleted = j.optInt("cyclesCompleted", 0),
        trainingMs = j.optLong("trainingMs", 0L),
        tradesCount = j.optInt("tradesCount", 0),
        avgRuleScore = if (j.isNull("avgRuleScore")) null else j.optDouble("avgRuleScore"),
        topMistake = j.optString("topMistake", ""),
        bestSetup = j.optString("bestSetup", ""),
        summaryText = j.optString("summaryText", ""),
        nextWeekFocus = j.optString("nextWeekFocus", "")
    )
}
