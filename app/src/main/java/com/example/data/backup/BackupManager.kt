package com.example.data.backup

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import com.example.data.local.*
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
    val setupsCount: Int = 0,
    val referencesCount: Int = 0,
    val opportunitiesCount: Int = 0,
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
        private const val SCHEMA_VERSION = 3
        private const val BACKUP_JSON_ENTRY = "backup.json"
        private const val MANIFEST_JSON_ENTRY = "manifest.json"
        private const val MAX_ENTRY_BYTES = 50L * 1024L * 1024L
        private const val MAX_TOTAL_BYTES = 300L * 1024L * 1024L
    }

    suspend fun exportFullZip(targetUri: Uri): BackupResult = withContext(Dispatchers.IO) {
        try {
            val outStream = context.contentResolver.openOutputStream(targetUri)
                ?: return@withContext BackupResult(false, "Unable to open destination file.")
            outStream.use { os -> writeFullZipToStream(os) }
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

        val setups = liveDatabase.setupModelDao().getAll()
        val setupVersions = liveDatabase.setupVersionDao().getAllAsc()
        val references = liveDatabase.referenceItemDao().getAll()
        val experiments = liveDatabase.researchExperimentDao().getAll()
        val opportunities = liveDatabase.opportunityDao().getAll()
        val annotations = liveDatabase.mediaAnnotationDao().getAll()
        val instrumentPresets = liveDatabase.instrumentPresetDao().getAll()
        val calculatorPresets = liveDatabase.calculatorPresetDao().getAll()
        val tradingRules = liveDatabase.tradingRuleDao().getAll()
        val dailyPlans = liveDatabase.dailyPlanDao().getAll()
        val savedFilters = liveDatabase.savedFilterDao().getAll()

        val payloadJson = JSONObject().apply {
            put("schemaVersion", SCHEMA_VERSION)
            put("exportedAtMs", System.currentTimeMillis())
            put("timezone", settings.timezoneId)
            put("currency", settings.currencyCode)
            put("settings", BackupJsonCodec.settingsToJson(settings))
            put("cycles", JSONArray().apply { cycles.forEach { put(BackupJsonCodec.cycleToJson(it)) } })
            put("sessions", JSONArray().apply { sessions.forEach { put(BackupJsonCodec.sessionToJson(it)) } })
            put("trades", JSONArray().apply { (trades + templates).forEach { put(BackupJsonCodec.tradeToJson(it)) } })
            put("journalEntries", JSONArray().apply { journals.forEach { put(BackupJsonCodec.journalToJson(it)) } })
            put("voiceNotes", JSONArray().apply { voiceNotes.forEach { put(BackupJsonCodec.voiceNoteToJson(it)) } })
            put("milestones", JSONArray().apply { milestones.forEach { put(BackupJsonCodec.milestoneToJson(it)) } })
            put("datasets", JSONArray().apply { datasets.forEach { put(BackupJsonCodec.datasetToJson(it)) } })
            put("strategies", JSONArray().apply { strategies.forEach { put(BackupJsonCodec.strategyToJson(it)) } })
            put("mistakeTags", JSONArray().apply { mistakeTags.forEach { put(BackupJsonCodec.mistakeMetaToJson(it)) } })
            put("weeklyReviews", JSONArray().apply { weeklyReviews.forEach { put(BackupJsonCodec.weeklyReviewToJson(it)) } })
            put("setupModels", JSONArray().apply { setups.forEach { put(BackupJsonCodec.setupToJson(it)) } })
            put("setupVersions", JSONArray().apply { setupVersions.forEach { put(BackupJsonCodec.setupVersionToJson(it)) } })
            put("references", JSONArray().apply { references.forEach { put(BackupJsonCodec.referenceToJson(it)) } })
            put("researchExperiments", JSONArray().apply { experiments.forEach { put(BackupJsonCodec.experimentToJson(it)) } })
            put("opportunities", JSONArray().apply { opportunities.forEach { put(BackupJsonCodec.opportunityToJson(it)) } })
            put("mediaAnnotations", JSONArray().apply { annotations.forEach { put(BackupJsonCodec.annotationToJson(it)) } })
            put("instrumentPresets", JSONArray().apply { instrumentPresets.forEach { put(BackupJsonCodec.instrumentPresetToJson(it)) } })
            put("calculatorPresets", JSONArray().apply { calculatorPresets.forEach { put(BackupJsonCodec.calculatorPresetToJson(it)) } })
            put("tradingRules", JSONArray().apply { tradingRules.forEach { put(BackupJsonCodec.tradingRuleToJson(it)) } })
            put("dailyPlans", JSONArray().apply { dailyPlans.forEach { put(BackupJsonCodec.dailyPlanToJson(it)) } })
            put("savedFilters", JSONArray().apply { savedFilters.forEach { put(BackupJsonCodec.savedFilterToJson(it)) } })
        }

        val payloadBytes = payloadJson.toString(2).toByteArray(Charsets.UTF_8)
        val payloadSha = FinanceUtils.sha256Hex(payloadBytes)

        val mediaPaths = linkedSetOf<String>()
        cycles.forEach { mediaPaths.addAll(it.screenshotPaths) }
        (trades + templates).forEach { mediaPaths.addAll(it.screenshotPaths) }
        journals.forEach { j ->
            mediaPaths.addAll(j.photoPaths)
            j.attachments().forEach { if (it.path.isNotBlank()) mediaPaths.add(it.path) }
        }
        voiceNotes.forEach { if (it.filePath.isNotBlank()) mediaPaths.add(it.filePath) }
        setups.forEach { s ->
            mediaPaths.addAll(s.idealExamplePaths)
            mediaPaths.addAll(s.failedExamplePaths)
        }
        references.forEach { if (it.uriOrPath.startsWith("media/")) mediaPaths.add(it.uriOrPath) }
        opportunities.forEach { mediaPaths.addAll(it.screenshotPaths) }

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
            put("app", "EdgePrinter")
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
                put("setups", setups.size)
                put("references", references.size)
                put("opportunities", opportunities.size)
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
            "Backup exported: ${trades.size} trades, ${setups.size} setups, ${references.size} references, ${journals.size} journals, ${cycles.size} cycles, ${validMedia.size} media files."
        )
    }

    suspend fun previewBackupZip(sourceUri: Uri): BackupPreview = withContext(Dispatchers.IO) {
        val stagingDir = File(context.cacheDir, "preview_stage_${System.currentTimeMillis()}").apply { mkdirs() }
        try {
            readAndValidateZip(sourceUri, stagingDir).preview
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

            FileOutputStream(safetyFile).use { fos -> writeFullZipToStream(fos) }

            val root = parsed.rootJson!!
            val legacySchema = parsed.preview.schemaVersion < 3
            val settings = BackupJsonCodec.jsonToSettings(root.getJSONObject("settings"))
            val cycles = BackupJsonCodec.parseArray(root.optJSONArray("cycles"), BackupJsonCodec::jsonToCycle)
            val sessions = BackupJsonCodec.parseArray(root.optJSONArray("sessions"), BackupJsonCodec::jsonToSession)
            val trades = BackupJsonCodec.parseArray(root.optJSONArray("trades")) { BackupJsonCodec.jsonToTrade(it, legacySchema) }
            val journals = BackupJsonCodec.parseArray(root.optJSONArray("journalEntries"), BackupJsonCodec::jsonToJournal)
            val voiceNotes = BackupJsonCodec.parseArray(root.optJSONArray("voiceNotes"), BackupJsonCodec::jsonToVoiceNote)
            val milestones = BackupJsonCodec.parseArray(root.optJSONArray("milestones"), BackupJsonCodec::jsonToMilestone)
            val datasets = BackupJsonCodec.parseArray(root.optJSONArray("datasets"), BackupJsonCodec::jsonToDataset)
            val strategies = BackupJsonCodec.parseArray(root.optJSONArray("strategies"), BackupJsonCodec::jsonToStrategy)
            val mistakeTags = BackupJsonCodec.parseArray(root.optJSONArray("mistakeTags"), BackupJsonCodec::jsonToMistakeMeta)
            val weeklyReviews = BackupJsonCodec.parseArray(root.optJSONArray("weeklyReviews"), BackupJsonCodec::jsonToWeeklyReview)

            val setups = BackupJsonCodec.parseArray(root.optJSONArray("setupModels"), BackupJsonCodec::jsonToSetup)
            val setupVersions = BackupJsonCodec.parseArray(root.optJSONArray("setupVersions"), BackupJsonCodec::jsonToSetupVersion)
            val references = BackupJsonCodec.parseArray(root.optJSONArray("references"), BackupJsonCodec::jsonToReference)
            val experiments = BackupJsonCodec.parseArray(root.optJSONArray("researchExperiments"), BackupJsonCodec::jsonToExperiment)
            val opportunities = BackupJsonCodec.parseArray(root.optJSONArray("opportunities"), BackupJsonCodec::jsonToOpportunity)
            val annotations = BackupJsonCodec.parseArray(root.optJSONArray("mediaAnnotations"), BackupJsonCodec::jsonToAnnotation)
            val instrumentPresets = BackupJsonCodec.parseArray(root.optJSONArray("instrumentPresets"), BackupJsonCodec::jsonToInstrumentPreset)
            val calculatorPresets = BackupJsonCodec.parseArray(root.optJSONArray("calculatorPresets"), BackupJsonCodec::jsonToCalculatorPreset)
            val tradingRules = BackupJsonCodec.parseArray(root.optJSONArray("tradingRules"), BackupJsonCodec::jsonToTradingRule)
            val dailyPlans = BackupJsonCodec.parseArray(root.optJSONArray("dailyPlans"), BackupJsonCodec::jsonToDailyPlan)
            val savedFilters = BackupJsonCodec.parseArray(root.optJSONArray("savedFilters"), BackupJsonCodec::jsonToSavedFilter)

            if (!mergeWithExisting) {
                mediaStoreHelper.deleteAllMedia()
                for ((relPath, stagedFile) in parsed.stagedMedia) {
                    val target = mediaStoreHelper.resolveFile(relPath)
                    target.parentFile?.mkdirs()
                    stagedFile.copyTo(target, overwrite = true)
                    if (relPath.startsWith("media/images/")) {
                        mediaStoreHelper.generateThumbnailIfNeeded(relPath, target)
                    }
                }

                liveDatabase.withTransaction {
                    liveDatabase.savedFilterDao().deleteAll()
                    liveDatabase.dailyPlanDao().deleteAll()
                    liveDatabase.tradingRuleDao().deleteAll()
                    liveDatabase.calculatorPresetDao().deleteAll()
                    liveDatabase.instrumentPresetDao().deleteAll()
                    liveDatabase.mediaAnnotationDao().deleteAll()
                    liveDatabase.opportunityDao().deleteAll()
                    liveDatabase.researchExperimentDao().deleteAll()
                    liveDatabase.referenceItemDao().deleteAll()
                    liveDatabase.setupVersionDao().deleteAll()
                    liveDatabase.setupModelDao().deleteAll()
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
                    setups.forEach { liveDatabase.setupModelDao().insert(it) }
                    setupVersions.forEach { liveDatabase.setupVersionDao().insert(it) }
                    references.forEach { liveDatabase.referenceItemDao().insert(it) }
                    experiments.forEach { liveDatabase.researchExperimentDao().insert(it) }
                    opportunities.forEach { liveDatabase.opportunityDao().insert(it) }
                    annotations.forEach { liveDatabase.mediaAnnotationDao().upsert(it) }
                    instrumentPresets.forEach { liveDatabase.instrumentPresetDao().upsert(it) }
                    calculatorPresets.forEach { liveDatabase.calculatorPresetDao().upsert(it) }
                    tradingRules.forEach { liveDatabase.tradingRuleDao().upsert(it) }
                    dailyPlans.forEach { liveDatabase.dailyPlanDao().upsert(it) }
                    savedFilters.forEach { liveDatabase.savedFilterDao().upsert(it) }
                }
                prefs.setActiveSessionRecovery(0L, 0L)
                BackupResult(
                    true,
                    "Replaced data cleanly: ${cycles.size} cycles, ${trades.size} trades, ${setups.size} setups, ${references.size} references, ${journals.size} journals."
                )
            } else {
                for ((relPath, stagedFile) in parsed.stagedMedia) {
                    val target = mediaStoreHelper.resolveFile(relPath)
                    if (!target.exists()) {
                        target.parentFile?.mkdirs()
                        stagedFile.copyTo(target, overwrite = false)
                        if (relPath.startsWith("media/images/")) {
                            mediaStoreHelper.generateThumbnailIfNeeded(relPath, target)
                        }
                    }
                }

                var addedCycles = 0
                var addedTrades = 0
                var addedJournals = 0
                var addedSetups = 0
                var addedRefs = 0

                liveDatabase.withTransaction {
                    val existingSetups = liveDatabase.setupModelDao().getAll()
                    val setupIdMap = HashMap<Long, Long>()
                    for (s in setups) {
                        val dup = existingSetups.firstOrNull { it.uuid == s.uuid }
                        if (dup != null) {
                            setupIdMap[s.id] = dup.id
                        } else {
                            val newId = liveDatabase.setupModelDao().insert(s.copy(id = 0L))
                            setupIdMap[s.id] = newId
                            addedSetups++
                            setupVersions.filter { it.setupId == s.id }.forEach { sv ->
                                liveDatabase.setupVersionDao().insert(sv.copy(id = 0L, setupId = newId))
                            }
                        }
                    }

                    val existingCycles = liveDatabase.cycleDao().getAllCyclesAsc()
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

                    val existingTradeUuids = (liveDatabase.tradeDao().getAllTradesAsc() + liveDatabase.tradeDao().observeTemplates().first()).map { it.uuid }.toSet()
                    val tradeIdMap = HashMap<Long, Long>()
                    for (t in trades) {
                        if (t.uuid in existingTradeUuids) continue
                        val mappedCycleId = t.cycleId?.let { cycleIdMap[it] }
                        val mappedSetupId = t.setupId?.let { setupIdMap[it] }
                        val newId = liveDatabase.tradeDao().insert(
                            t.copy(id = 0L, cycleId = mappedCycleId, setupId = mappedSetupId)
                        )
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
                    }

                    val existingRefUuids = liveDatabase.referenceItemDao().getAll().map { it.uuid }.toSet()
                    for (r in references) {
                        if (r.uuid in existingRefUuids) continue
                        liveDatabase.referenceItemDao().insert(r.copy(id = 0L))
                        addedRefs++
                    }

                    val existingExpUuids = liveDatabase.researchExperimentDao().getAll().map { it.uuid }.toSet()
                    experiments.filter { it.uuid !in existingExpUuids }.forEach {
                        liveDatabase.researchExperimentDao().insert(it.copy(id = 0L, setupId = it.setupId?.let { sid -> setupIdMap[sid] }))
                    }

                    val existingOppUuids = liveDatabase.opportunityDao().getAll().map { it.uuid }.toSet()
                    opportunities.filter { it.uuid !in existingOppUuids }.forEach {
                        liveDatabase.opportunityDao().insert(
                            it.copy(
                                id = 0L,
                                linkedTradeId = it.linkedTradeId?.let { tid -> tradeIdMap[tid] },
                                linkedCycleId = it.linkedCycleId?.let { cid -> cycleIdMap[cid] },
                                setupId = it.setupId?.let { sid -> setupIdMap[sid] }
                            )
                        )
                    }

                    annotations.forEach { a ->
                        if (liveDatabase.mediaAnnotationDao().getByPath(a.mediaPath) == null) {
                            liveDatabase.mediaAnnotationDao().upsert(a.copy(id = 0L))
                        }
                    }

                    val existingPresets = liveDatabase.instrumentPresetDao().getAll().map { it.symbol.uppercase() }.toSet()
                    instrumentPresets.filter { it.symbol.uppercase() !in existingPresets }.forEach {
                        liveDatabase.instrumentPresetDao().upsert(it.copy(id = 0L))
                    }

                    val existingCalcUuids = liveDatabase.calculatorPresetDao().getAll().map { it.uuid }.toSet()
                    calculatorPresets.filter { it.uuid !in existingCalcUuids }.forEach {
                        liveDatabase.calculatorPresetDao().upsert(it.copy(id = 0L))
                    }

                    val existingRuleUuids = liveDatabase.tradingRuleDao().getAll().map { it.uuid }.toSet()
                    tradingRules.filter { it.uuid !in existingRuleUuids }.forEach {
                        liveDatabase.tradingRuleDao().upsert(it.copy(id = 0L))
                    }

                    val existingPlans = liveDatabase.dailyPlanDao().getAll().map { it.dateIso to it.tradeMode }.toSet()
                    dailyPlans.filter { (it.dateIso to it.tradeMode) !in existingPlans }.forEach {
                        liveDatabase.dailyPlanDao().upsert(it.copy(id = 0L))
                    }

                    val existingMilestoneUuids = liveDatabase.milestoneDao().getAll().map { it.uuid }.toSet()
                    milestones.filter { it.uuid !in existingMilestoneUuids }.forEach {
                        liveDatabase.milestoneDao().insert(it.copy(id = 0L))
                    }
                    mistakeTags.forEach { liveDatabase.mistakeTagMetaDao().insertIgnore(it.copy(id = 0L)) }
                }

                BackupResult(
                    true,
                    "Merged backup: +$addedTrades trades, +$addedSetups setups, +$addedRefs references, +$addedJournals journals, +$addedCycles cycles."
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
                    } else if (name.startsWith("media/images/") || name.startsWith("media/audio/") || name.startsWith("media/docs/")) {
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
            setupsCount = root.optJSONArray("setupModels")?.length() ?: 0,
            referencesCount = root.optJSONArray("references")?.length() ?: 0,
            opportunitiesCount = root.optJSONArray("opportunities")?.length() ?: 0,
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
                "Trade ID", "Mode", "Entry Mode", "Review Status", "Cycle #",
                "Historical Date", "Month", "Logged Date", "Instrument", "Direction",
                "Realized R", "Planned R:R", "Outcome", "Outcome Provenance",
                "Points Net", "Stop Points", "Entry", "Stop", "Target", "Exit",
                "Quantity", "Lot Size", "Initial Risk", "Gross Profit", "Gross Loss", "Fees", "Net P&L",
                "Setup", "Setup Version", "Grade", "Timeframe", "Execution",
                "Rule Compliance %", "Mistake Tags", "Rule Violations", "Notes", "Lesson"
            )
            sb.appendLine(headers.joinToString(",") { FinanceUtils.escapeCsvCell(it) })

            for (t in trades) {
                val cycleNum = t.cycleId?.let { cid -> cyclesById[cid]?.cycleNumber?.toString() ?: cid.toString() } ?: ""
                val compPct = t.weightedComplianceScoreOrNull().first?.let { String.format("%.0f%%", it * 100.0) } ?: "N/A"
                val row = listOf(
                    t.id.toString(),
                    t.tradeMode,
                    t.entryMode,
                    t.reviewStatus,
                    cycleNum,
                    t.historicalDateIso,
                    t.historicalMonth,
                    t.loggedDateIst,
                    t.instrument,
                    t.direction,
                    t.rMultiple?.let { String.format("%.2f", it) } ?: "N/A",
                    t.plannedRr?.let { String.format("%.2f", it) } ?: "N/A",
                    t.outcome,
                    t.outcomeProvenance,
                    t.pointsNet?.toString() ?: "",
                    t.stopPoints?.toString() ?: "",
                    t.entryPaise?.let { FinanceUtils.paiseToEditableString(it) } ?: "",
                    t.stopPaise?.let { FinanceUtils.paiseToEditableString(it) } ?: "",
                    t.targetPaise?.let { FinanceUtils.paiseToEditableString(it) } ?: "",
                    t.exitPaise?.let { FinanceUtils.paiseToEditableString(it) } ?: "",
                    t.quantity?.toString() ?: "",
                    t.lotSize.toString(),
                    t.initialRiskPaise?.let { FinanceUtils.paiseToEditableString(it) } ?: "",
                    t.grossProfitPaise?.let { FinanceUtils.paiseToEditableString(it) } ?: "",
                    t.grossLossPaise?.let { FinanceUtils.paiseToEditableString(it) } ?: "",
                    t.feesPaise?.let { FinanceUtils.paiseToEditableString(it) } ?: "",
                    t.netPnlPaise?.let { FinanceUtils.paiseToEditableString(it) } ?: "",
                    t.setupName,
                    t.setupVersion?.let { "v$it" } ?: "",
                    t.setupGrade,
                    t.timeframe,
                    t.executionType,
                    compPct,
                    t.mistakeTags.joinToString("; "),
                    t.ruleViolations.joinToString("; "),
                    t.notes,
                    t.lesson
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
            val tradesByCycle = liveDatabase.tradeDao().getAllTradesAsc()
                .filter { it.tradeMode == TradeEntity.MODE_BACKTEST }
                .groupBy { it.cycleId }
            val sb = StringBuilder()
            val headers = listOf(
                "Cycle #", "Status", "Dataset", "Strategy", "Version", "Started", "Completed",
                "Active Duration", "Trades", "Wins", "Losses", "Breakevens", "Win Rate",
                "Total R", "Avg R", "R PF", "Gross Profit", "Gross Loss", "Fees", "Net P&L", "Max Drawdown",
                "Rule Score", "Confidence", "Focus", "Emotional", "Manual Summary",
                "Best Setup", "Worst Setup", "Mistake Tags", "Biggest Lesson", "Next Improvement"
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
                    cm.totalR?.let { String.format("%.2fR", it) } ?: "N/A",
                    cm.avgR?.let { String.format("%.2fR", it) } ?: "N/A",
                    FinanceUtils.formatProfitFactor(cm.rProfitFactor),
                    cm.grossProfitPaise?.let { FinanceUtils.paiseToEditableString(it) } ?: "N/A",
                    cm.grossLossPaise?.let { FinanceUtils.paiseToEditableString(it) } ?: "N/A",
                    cm.feesPaise?.let { FinanceUtils.paiseToEditableString(it) } ?: "N/A",
                    cm.netPnlPaise?.let { FinanceUtils.paiseToEditableString(it) } ?: "N/A",
                    cm.maxDrawdownPaise?.let { FinanceUtils.paiseToEditableString(it) } ?: "N/A",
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
            sb.appendLine(listOf("Month", "Trades", "Wins", "Win Rate", "Total R", "Avg R", "Net P&L").joinToString(",") { FinanceUtils.escapeCsvCell(it) })
            for (m in monthly) {
                sb.appendLine(
                    listOf(
                        m.month,
                        m.tradeCount.toString(),
                        m.wins.toString(),
                        FinanceUtils.formatPercent(m.winRate),
                        m.totalR?.let { String.format("%.2fR", it) } ?: "N/A",
                        m.avgR?.let { String.format("%.2fR", it) } ?: "N/A",
                        m.netPnlPaise?.let { FinanceUtils.paiseToEditableString(it) } ?: "N/A"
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
                listOf("Mistake Tag", "Count", "% Trades", "Per 100 Trades", "Associated R", "Associated Net P&L", "Avg R", "Trend", "Most Recent Date")
                    .joinToString(",") { FinanceUtils.escapeCsvCell(it) }
            )
            for (s in stats) {
                sb.appendLine(
                    listOf(
                        s.tag,
                        s.count.toString(),
                        FinanceUtils.formatPercent(s.percentOfTrades),
                        String.format("%.1f", s.per100Trades),
                        s.associatedR?.let { String.format("%.2fR", it) } ?: "N/A",
                        s.associatedPnlPaise?.let { FinanceUtils.paiseToEditableString(it) } ?: "N/A",
                        s.avgR?.let { String.format("%.2fR", it) } ?: "N/A",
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
                listOf("Setup", "Trades", "Wins", "Losses", "Win Rate", "Total R", "Avg R", "R PF", "Net P&L", "Rule Adherence %", "Low Sample (<10)")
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
                        s.totalR?.let { String.format("%.2fR", it) } ?: "N/A",
                        s.avgR?.let { String.format("%.2fR", it) } ?: "N/A",
                        FinanceUtils.formatProfitFactor(s.rProfitFactor ?: s.profitFactor),
                        s.netPnlPaise?.let { FinanceUtils.paiseToEditableString(it) } ?: "N/A",
                        s.ruleAdherencePct?.let { String.format("%.0f%%", it) } ?: "N/A",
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
}
