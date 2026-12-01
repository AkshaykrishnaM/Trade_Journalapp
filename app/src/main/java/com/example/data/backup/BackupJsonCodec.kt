package com.example.data.backup

import com.example.data.local.*
import com.example.domain.IstDateUtils
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

internal object BackupJsonCodec {

    fun optNullableLong(j: JSONObject, key: String): Long? =
        if (!j.has(key) || j.isNull(key)) null else j.optLong(key)

    fun optNullableInt(j: JSONObject, key: String): Int? =
        if (!j.has(key) || j.isNull(key)) null else j.optInt(key)

    fun optNullableDouble(j: JSONObject, key: String): Double? =
        if (!j.has(key) || j.isNull(key)) null else j.optDouble(key)

    fun <T> parseArray(arr: JSONArray?, mapper: (JSONObject) -> T): List<T> {
        if (arr == null) return emptyList()
        return buildList {
            for (i in 0 until arr.length()) add(mapper(arr.getJSONObject(i)))
        }
    }

    fun settingsToJson(s: SettingsEntity) = JSONObject().apply {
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
        put("defaultLandingTab", s.defaultLandingTab)
        put("dashboardScope", s.dashboardScope)
        put("dashboardWidgetsJson", s.dashboardWidgetsJson)
        put("openingDisciplineMode", s.openingDisciplineMode)
        put("practicalReminderText", s.practicalReminderText)
        put("personalPrinciplesJson", s.personalPrinciplesJson)
        put("lastCaptureMode", s.lastCaptureMode)
        put("defaultTradeMode", s.defaultTradeMode)
        put("preferredTradeView", s.preferredTradeView)
        put("useCompactDensity", s.useCompactDensity)
        put("hapticsEnabled", s.hapticsEnabled)
        put("reducedMotion", s.reducedMotion)
        put("defaultRiskBudgetPaise", s.defaultRiskBudgetPaise)
        put("defaultRiskPct", s.defaultRiskPct)
    }

    fun jsonToSettings(j: JSONObject) = SettingsEntity(
        id = 1,
        goalCycles = j.optInt("goalCycles", 20).coerceAtLeast(1),
        goalDeadlineIso = j.optString("goalDeadlineIso", "2026-12-15"),
        goalCreatedDateIso = j.optString("goalCreatedDateIso", IstDateUtils.todayIstIso()),
        milestoneCycleNumber = j.optInt("milestoneCycleNumber", 1).coerceAtLeast(1),
        milestoneDateIso = j.optString("milestoneDateIso", "2026-12-01"),
        monthsJson = j.optString("monthsJson", SettingsEntity().monthsJson),
        instrumentsJson = j.optString("instrumentsJson", "[]"),
        strategiesJson = j.optString("strategiesJson", "[]"),
        setupsJson = j.optString("setupsJson", "[]"),
        mistakeTagsJson = j.optString("mistakeTagsJson", SettingsEntity().mistakeTagsJson),
        reviewPromptsJson = j.optString("reviewPromptsJson", SettingsEntity().reviewPromptsJson),
        maxTradesPerDay = j.optInt("maxTradesPerDay", 1).coerceAtLeast(0),
        stopAfterFirstLoss = j.optBoolean("stopAfterFirstLoss", true),
        minPlannedRr = j.optDouble("minPlannedRr", 2.0),
        lastInstrument = j.optString("lastInstrument", ""),
        lastSetup = j.optString("lastSetup", ""),
        lastQuantity = j.optLong("lastQuantity", 0L).coerceAtLeast(0L),
        dailyReminderEnabled = j.optBoolean("dailyReminderEnabled", false),
        dailyReminderHour = j.optInt("dailyReminderHour", 20),
        dailyReminderMinute = j.optInt("dailyReminderMinute", 0),
        themeMode = j.optString("themeMode", SettingsEntity.THEME_DARK),
        currencyCode = j.optString("currencyCode", "INR"),
        timezoneId = j.optString("timezoneId", "Asia/Kolkata"),
        defaultTimeframe = j.optString("defaultTimeframe", "5m"),
        defaultLotSize = j.optLong("defaultLotSize", 1L).coerceAtLeast(1L),
        killSwitchMaxLosses = j.optInt("killSwitchMaxLosses", 1).coerceAtLeast(0),
        confluenceFieldsJson = j.optString("confluenceFieldsJson", "[]"),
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
        currentObjectiveText = j.optString("currentObjectiveText", ""),
        motivationalNote = j.optString("motivationalNote", ""),
        defaultLandingTab = j.optString("defaultLandingTab", "HOME"),
        dashboardScope = j.optString("dashboardScope", TradeEntity.MODE_LIVE),
        dashboardWidgetsJson = j.optString("dashboardWidgetsJson", SettingsEntity().dashboardWidgetsJson),
        openingDisciplineMode = j.optString("openingDisciplineMode", SettingsEntity.DISCIPLINE_EVERY_SESSION),
        practicalReminderText = j.optString("practicalReminderText", SettingsEntity.DEFAULT_PRACTICAL_REMINDER),
        personalPrinciplesJson = j.optString("personalPrinciplesJson", "[]"),
        lastCaptureMode = j.optString("lastCaptureMode", TradeEntity.ENTRY_R_ONLY),
        defaultTradeMode = j.optString("defaultTradeMode", TradeEntity.MODE_BACKTEST),
        preferredTradeView = j.optString("preferredTradeView", SettingsEntity.VIEW_LIST),
        useCompactDensity = j.optBoolean("useCompactDensity", false),
        hapticsEnabled = j.optBoolean("hapticsEnabled", true),
        reducedMotion = j.optBoolean("reducedMotion", false),
        defaultRiskBudgetPaise = j.optLong("defaultRiskBudgetPaise", 0L),
        defaultRiskPct = j.optDouble("defaultRiskPct", 1.0)
    )

    fun cycleToJson(c: CycleEntity) = JSONObject().apply {
        put("id", c.id); put("uuid", c.uuid); put("cycleNumber", c.cycleNumber); put("status", c.status)
        put("startedAtMs", c.startedAtMs); put("activeSegmentStartMs", c.activeSegmentStartMs ?: JSONObject.NULL)
        put("accumulatedActiveMs", c.accumulatedActiveMs); put("completedAtMs", c.completedAtMs ?: JSONObject.NULL)
        put("completedDateIst", c.completedDateIst ?: JSONObject.NULL)
        put("monthsChecklistJson", c.monthsChecklistJson); put("monthProgressJson", c.monthProgressJson)
        put("datasetName", c.datasetName); put("strategyName", c.strategyName); put("strategyVersion", c.strategyVersion)
        put("startingCapitalPaise", c.startingCapitalPaise); put("trainingObjective", c.trainingObjective)
        put("behaviorToImprove", c.behaviorToImprove); put("notes", c.notes); put("pausedTotalMs", c.pausedTotalMs)
        put("lastPausedAtMs", c.lastPausedAtMs ?: JSONObject.NULL)
        put("currentReplayMonth", c.currentReplayMonth); put("currentReplayDateIso", c.currentReplayDateIso)
        put("ruleScore", c.ruleScore ?: JSONObject.NULL); put("confidenceScore", c.confidenceScore ?: JSONObject.NULL)
        put("focusScore", c.focusScore ?: JSONObject.NULL); put("emotionalScore", c.emotionalScore ?: JSONObject.NULL)
        put("mistakeTagsJson", c.mistakeTagsJson); put("bestSetup", c.bestSetup); put("worstSetup", c.worstSetup)
        put("biggestImprovement", c.biggestImprovement); put("biggestLesson", c.biggestLesson)
        put("whatToImproveNext", c.whatToImproveNext); put("incompleteConfirmReason", c.incompleteConfirmReason)
        put("screenshotPathsJson", c.screenshotPathsJson); put("archived", c.archived)
        put("manualSummaryUsed", c.manualSummaryUsed); put("manualWins", c.manualWins)
        put("manualLosses", c.manualLosses); put("manualBreakevens", c.manualBreakevens)
        put("manualGrossProfitPaise", c.manualGrossProfitPaise); put("manualGrossLossPaise", c.manualGrossLossPaise)
        put("manualFeesPaise", c.manualFeesPaise); put("manualNetPnlPaise", c.manualNetPnlPaise)
        put("manualMaxDrawdownPaise", c.manualMaxDrawdownPaise); put("manualAvgR", c.manualAvgR ?: JSONObject.NULL)
    }

    fun jsonToCycle(j: JSONObject) = CycleEntity(
        id = j.getLong("id"),
        uuid = j.optString("uuid", UUID.randomUUID().toString()),
        cycleNumber = j.getInt("cycleNumber"),
        status = j.getString("status"),
        startedAtMs = j.getLong("startedAtMs"),
        activeSegmentStartMs = optNullableLong(j, "activeSegmentStartMs"),
        accumulatedActiveMs = j.optLong("accumulatedActiveMs", 0L),
        completedAtMs = optNullableLong(j, "completedAtMs"),
        completedDateIst = if (j.isNull("completedDateIst")) null else j.optString("completedDateIst"),
        monthsChecklistJson = j.optString("monthsChecklistJson", "{}"),
        monthProgressJson = j.optString("monthProgressJson", "[]"),
        datasetName = j.optString("datasetName", "Default Replay Dataset"),
        strategyName = j.optString("strategyName", ""),
        strategyVersion = j.optString("strategyVersion", "v1.0"),
        startingCapitalPaise = j.optLong("startingCapitalPaise", 0L),
        trainingObjective = j.optString("trainingObjective", ""),
        behaviorToImprove = j.optString("behaviorToImprove", ""),
        notes = j.optString("notes", ""),
        pausedTotalMs = j.optLong("pausedTotalMs", 0L),
        lastPausedAtMs = optNullableLong(j, "lastPausedAtMs"),
        currentReplayMonth = j.optString("currentReplayMonth", "May"),
        currentReplayDateIso = j.optString("currentReplayDateIso", "2026-05-01"),
        ruleScore = optNullableInt(j, "ruleScore"),
        confidenceScore = optNullableInt(j, "confidenceScore"),
        focusScore = optNullableInt(j, "focusScore"),
        emotionalScore = optNullableInt(j, "emotionalScore"),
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
        manualAvgR = optNullableDouble(j, "manualAvgR")
    )

    fun sessionToJson(s: BacktestSessionEntity) = JSONObject().apply {
        put("id", s.id); put("uuid", s.uuid); put("cycleId", s.cycleId); put("startedAtMs", s.startedAtMs)
        put("endedAtMs", s.endedAtMs ?: JSONObject.NULL); put("activeDurationMs", s.activeDurationMs)
        put("pausedDurationMs", s.pausedDurationMs); put("historicalMonth", s.historicalMonth)
        put("historicalDateIso", s.historicalDateIso); put("dateLoggedIst", s.dateLoggedIst); put("notes", s.notes)
    }

    fun jsonToSession(j: JSONObject) = BacktestSessionEntity(
        id = j.getLong("id"), uuid = j.optString("uuid", UUID.randomUUID().toString()),
        cycleId = j.getLong("cycleId"), startedAtMs = j.getLong("startedAtMs"),
        endedAtMs = optNullableLong(j, "endedAtMs"),
        activeDurationMs = j.optLong("activeDurationMs", 0L), pausedDurationMs = j.optLong("pausedDurationMs", 0L),
        historicalMonth = j.optString("historicalMonth", "May"),
        historicalDateIso = j.optString("historicalDateIso", "2026-05-01"),
        dateLoggedIst = j.optString("dateLoggedIst", IstDateUtils.todayIstIso()), notes = j.optString("notes", "")
    )

    fun tradeToJson(t: TradeEntity) = JSONObject().apply {
        put("id", t.id); put("uuid", t.uuid); put("tradeMode", t.tradeMode); put("entryMode", t.entryMode)
        put("cycleId", t.cycleId ?: JSONObject.NULL); put("historicalDateIso", t.historicalDateIso)
        put("historicalMonth", t.historicalMonth); put("loggedDateIst", t.loggedDateIst)
        put("createdAtMs", t.createdAtMs); put("actualCaptureTimestampMs", t.actualCaptureTimestampMs)
        put("instrument", t.instrument); put("direction", t.direction)
        put("entryPaise", t.entryPaise ?: JSONObject.NULL); put("stopPaise", t.stopPaise ?: JSONObject.NULL)
        put("exitPaise", t.exitPaise ?: JSONObject.NULL); put("quantity", t.quantity ?: JSONObject.NULL)
        put("targetPaise", t.targetPaise ?: JSONObject.NULL); put("feesPaise", t.feesPaise ?: JSONObject.NULL)
        put("grossProfitPaise", t.grossProfitPaise ?: JSONObject.NULL)
        put("grossLossPaise", t.grossLossPaise ?: JSONObject.NULL)
        put("netPnlPaise", t.netPnlPaise ?: JSONObject.NULL)
        put("initialRiskPaise", t.initialRiskPaise ?: JSONObject.NULL)
        put("isManualPnlOverride", t.isManualPnlOverride)
        put("rMultiple", t.rMultiple ?: JSONObject.NULL); put("isManualROverride", t.isManualROverride)
        put("plannedRr", t.plannedRr ?: JSONObject.NULL); put("outcome", t.outcome)
        put("outcomeProvenance", t.outcomeProvenance); put("isManualOutcomeOverride", t.isManualOutcomeOverride)
        put("pointsNet", t.pointsNet ?: JSONObject.NULL); put("stopPoints", t.stopPoints ?: JSONObject.NULL)
        put("pointValueMultiplier", t.pointValueMultiplier ?: JSONObject.NULL)
        put("partialFillsJson", t.partialFillsJson); put("maeR", t.maeR ?: JSONObject.NULL)
        put("mfeR", t.mfeR ?: JSONObject.NULL); put("setupId", t.setupId ?: JSONObject.NULL)
        put("setupVersion", t.setupVersion ?: JSONObject.NULL); put("setupName", t.setupName)
        put("setupGrade", t.setupGrade); put("datasetName", t.datasetName); put("timeframe", t.timeframe)
        put("executionType", t.executionType); put("reviewStatus", t.reviewStatus)
        put("ruleFollowedPlan", t.ruleFollowedPlan); put("ruleWaitedConfirmation", t.ruleWaitedConfirmation)
        put("ruleRespectedStop", t.ruleRespectedStop); put("ruleWithinDailyLimit", t.ruleWithinDailyLimit)
        put("ruleCorrectLevel", t.ruleCorrectLevel); put("ruleCorrectSize", t.ruleCorrectSize)
        put("ruleMinRr", t.ruleMinRr); put("ruleAvoidedChasing", t.ruleAvoidedChasing)
        put("ruleAvoidedRevenge", t.ruleAvoidedRevenge); put("ruleRespectedKillSwitch", t.ruleRespectedKillSwitch)
        put("ruleExitedOnPlan", t.ruleExitedOnPlan); put("ruleEvaluationsJson", t.ruleEvaluationsJson)
        put("mistakeTagsJson", t.mistakeTagsJson); put("screenshotPathsJson", t.screenshotPathsJson)
        put("screenshotAnnotationsJson", t.screenshotAnnotationsJson)
        put("linkedReferenceIdsJson", t.linkedReferenceIdsJson); put("notes", t.notes); put("lesson", t.lesson)
        put("ruleViolationsJson", t.ruleViolationsJson); put("marketSegment", t.marketSegment)
        put("underlyingBias", t.underlyingBias); put("optionStrike", t.optionStrike)
        put("expiryDateIso", t.expiryDateIso); put("entryTimeText", t.entryTimeText)
        put("exitTimeText", t.exitTimeText); put("lotSize", t.lotSize)
        put("strategyName", t.strategyName); put("strategyVersion", t.strategyVersion)
        put("entryModel", t.entryModel); put("marketCondition", t.marketCondition)
        put("entryConfirmation", t.entryConfirmation); put("exitReason", t.exitReason)
        put("confluenceJson", t.confluenceJson); put("secondTradeJustification", t.secondTradeJustification)
        put("isTemplate", t.isTemplate); put("templateName", t.templateName)
    }

    fun jsonToTrade(j: JSONObject, legacySchema: Boolean) = TradeEntity(
        id = j.getLong("id"),
        uuid = j.optString("uuid", UUID.randomUUID().toString()),
        tradeMode = j.optString("tradeMode", TradeEntity.MODE_BACKTEST),
        entryMode = j.optString("entryMode", if (legacySchema) TradeEntity.ENTRY_DETAILED else TradeEntity.ENTRY_R_ONLY),
        cycleId = optNullableLong(j, "cycleId"),
        historicalDateIso = j.getString("historicalDateIso"),
        historicalMonth = j.optString("historicalMonth", "May"),
        loggedDateIst = j.optString("loggedDateIst", IstDateUtils.todayIstIso()),
        createdAtMs = j.getLong("createdAtMs"),
        actualCaptureTimestampMs = j.optLong("actualCaptureTimestampMs", j.getLong("createdAtMs")),
        instrument = j.optString("instrument", ""),
        direction = j.optString("direction", "LONG"),
        entryPaise = optNullableLong(j, "entryPaise"),
        stopPaise = optNullableLong(j, "stopPaise"),
        exitPaise = optNullableLong(j, "exitPaise"),
        quantity = optNullableLong(j, "quantity"),
        targetPaise = optNullableLong(j, "targetPaise"),
        feesPaise = optNullableLong(j, "feesPaise"),
        grossProfitPaise = optNullableLong(j, "grossProfitPaise"),
        grossLossPaise = optNullableLong(j, "grossLossPaise"),
        netPnlPaise = optNullableLong(j, "netPnlPaise"),
        initialRiskPaise = optNullableLong(j, "initialRiskPaise"),
        isManualPnlOverride = j.optBoolean("isManualPnlOverride", false),
        rMultiple = optNullableDouble(j, "rMultiple"),
        isManualROverride = j.optBoolean("isManualROverride", false),
        plannedRr = optNullableDouble(j, "plannedRr"),
        outcome = j.optString("outcome", TradeEntity.OUTCOME_OPEN),
        outcomeProvenance = j.optString("outcomeProvenance", if (legacySchema) TradeEntity.PROVENANCE_PRICES else TradeEntity.PROVENANCE_USER_R),
        isManualOutcomeOverride = j.optBoolean("isManualOutcomeOverride", false),
        pointsNet = optNullableDouble(j, "pointsNet"),
        stopPoints = optNullableDouble(j, "stopPoints"),
        pointValueMultiplier = optNullableDouble(j, "pointValueMultiplier"),
        partialFillsJson = j.optString("partialFillsJson", "[]"),
        maeR = optNullableDouble(j, "maeR"),
        mfeR = optNullableDouble(j, "mfeR"),
        setupId = optNullableLong(j, "setupId"),
        setupVersion = optNullableInt(j, "setupVersion"),
        setupName = j.optString("setupName", ""),
        setupGrade = j.optString("setupGrade", ""),
        datasetName = j.optString("datasetName", ""),
        timeframe = j.optString("timeframe", ""),
        executionType = j.optString("executionType", "PLANNED"),
        reviewStatus = j.optString("reviewStatus", TradeEntity.REVIEW_READY),
        ruleFollowedPlan = j.optBoolean("ruleFollowedPlan", true),
        ruleWaitedConfirmation = j.optBoolean("ruleWaitedConfirmation", true),
        ruleRespectedStop = j.optBoolean("ruleRespectedStop", true),
        ruleWithinDailyLimit = j.optBoolean("ruleWithinDailyLimit", true),
        ruleCorrectLevel = j.optBoolean("ruleCorrectLevel", true),
        ruleCorrectSize = j.optBoolean("ruleCorrectSize", true),
        ruleMinRr = j.optBoolean("ruleMinRr", true),
        ruleAvoidedChasing = j.optBoolean("ruleAvoidedChasing", true),
        ruleAvoidedRevenge = j.optBoolean("ruleAvoidedRevenge", true),
        ruleRespectedKillSwitch = j.optBoolean("ruleRespectedKillSwitch", true),
        ruleExitedOnPlan = j.optBoolean("ruleExitedOnPlan", true),
        ruleEvaluationsJson = j.optString("ruleEvaluationsJson", "[]"),
        mistakeTagsJson = j.optString("mistakeTagsJson", "[]"),
        screenshotPathsJson = j.optString("screenshotPathsJson", "[]"),
        screenshotAnnotationsJson = j.optString("screenshotAnnotationsJson", "[]"),
        linkedReferenceIdsJson = j.optString("linkedReferenceIdsJson", "[]"),
        notes = j.optString("notes", ""),
        lesson = j.optString("lesson", ""),
        ruleViolationsJson = j.optString("ruleViolationsJson", "[]"),
        marketSegment = j.optString("marketSegment", "FUTURES"),
        underlyingBias = j.optString("underlyingBias", "NEUTRAL"),
        optionStrike = j.optString("optionStrike", ""),
        expiryDateIso = j.optString("expiryDateIso", ""),
        entryTimeText = j.optString("entryTimeText", ""),
        exitTimeText = j.optString("exitTimeText", ""),
        lotSize = j.optLong("lotSize", 1L),
        strategyName = j.optString("strategyName", ""),
        strategyVersion = j.optString("strategyVersion", ""),
        entryModel = j.optString("entryModel", ""),
        marketCondition = j.optString("marketCondition", ""),
        entryConfirmation = j.optString("entryConfirmation", ""),
        exitReason = j.optString("exitReason", ""),
        confluenceJson = j.optString("confluenceJson", "[]"),
        secondTradeJustification = j.optString("secondTradeJustification", ""),
        isTemplate = j.optBoolean("isTemplate", false),
        templateName = j.optString("templateName", "")
    )

    fun journalToJson(e: JournalEntryEntity) = JSONObject().apply {
        put("id", e.id); put("uuid", e.uuid); put("dateIso", e.dateIso)
        put("createdAtMs", e.createdAtMs); put("updatedAtMs", e.updatedAtMs)
        put("title", e.title); put("category", e.category); put("mood", e.mood)
        put("confidence", e.confidence); put("energy", e.energy); put("focus", e.focus)
        put("emotionalState", e.emotionalState); put("body", e.body); put("tagsJson", e.tagsJson)
        put("linkedCycleId", e.linkedCycleId ?: JSONObject.NULL)
        put("linkedTradeId", e.linkedTradeId ?: JSONObject.NULL)
        put("linkedStrategy", e.linkedStrategy); put("photoPathsJson", e.photoPathsJson)
        put("voiceNoteIdsJson", e.voiceNoteIdsJson); put("isDailyReview", e.isDailyReview)
        put("folder", e.folder); put("isPinned", e.isPinned); put("isQuickIdea", e.isQuickIdea)
        put("checklistJson", e.checklistJson); put("attachmentPathsJson", e.attachmentPathsJson)
        put("linkedSetupIdsJson", e.linkedSetupIdsJson); put("linkedReferenceIdsJson", e.linkedReferenceIdsJson)
    }

    fun jsonToJournal(j: JSONObject) = JournalEntryEntity(
        id = j.getLong("id"), uuid = j.optString("uuid", UUID.randomUUID().toString()),
        dateIso = j.getString("dateIso"), createdAtMs = j.getLong("createdAtMs"),
        updatedAtMs = j.optLong("updatedAtMs", j.getLong("createdAtMs")),
        title = j.optString("title", ""), category = j.optString("category", "General Notes"),
        mood = j.optInt("mood", 3), confidence = j.optInt("confidence", 3),
        energy = j.optInt("energy", 3), focus = j.optInt("focus", 3),
        emotionalState = j.optString("emotionalState", "Calm"), body = j.optString("body", ""),
        tagsJson = j.optString("tagsJson", "[]"),
        linkedCycleId = optNullableLong(j, "linkedCycleId"),
        linkedTradeId = optNullableLong(j, "linkedTradeId"),
        linkedStrategy = j.optString("linkedStrategy", ""),
        photoPathsJson = j.optString("photoPathsJson", "[]"),
        voiceNoteIdsJson = j.optString("voiceNoteIdsJson", "[]"),
        isDailyReview = j.optBoolean("isDailyReview", false),
        folder = j.optString("folder", "General"),
        isPinned = j.optBoolean("isPinned", false),
        isQuickIdea = j.optBoolean("isQuickIdea", false),
        checklistJson = j.optString("checklistJson", "[]"),
        attachmentPathsJson = j.optString("attachmentPathsJson", "[]"),
        linkedSetupIdsJson = j.optString("linkedSetupIdsJson", "[]"),
        linkedReferenceIdsJson = j.optString("linkedReferenceIdsJson", "[]")
    )

    fun voiceNoteToJson(v: VoiceNoteEntity) = JSONObject().apply {
        put("id", v.id); put("uuid", v.uuid); put("title", v.title); put("dateIso", v.dateIso)
        put("createdAtMs", v.createdAtMs); put("durationMs", v.durationMs); put("filePath", v.filePath)
        put("linkedCycleId", v.linkedCycleId ?: JSONObject.NULL)
        put("linkedTradeId", v.linkedTradeId ?: JSONObject.NULL)
        put("linkedJournalId", v.linkedJournalId ?: JSONObject.NULL)
    }

    fun jsonToVoiceNote(j: JSONObject) = VoiceNoteEntity(
        id = j.getLong("id"), uuid = j.optString("uuid", UUID.randomUUID().toString()),
        title = j.optString("title", "Voice Note"), dateIso = j.getString("dateIso"),
        createdAtMs = j.getLong("createdAtMs"), durationMs = j.optLong("durationMs", 0L),
        filePath = j.getString("filePath"), linkedCycleId = optNullableLong(j, "linkedCycleId"),
        linkedTradeId = optNullableLong(j, "linkedTradeId"), linkedJournalId = optNullableLong(j, "linkedJournalId")
    )

    fun milestoneToJson(m: MilestoneEntity) = JSONObject().apply {
        put("id", m.id); put("uuid", m.uuid); put("title", m.title)
        put("targetCycleNumber", m.targetCycleNumber); put("targetDateIso", m.targetDateIso)
        put("completedAtMs", m.completedAtMs ?: JSONObject.NULL); put("notes", m.notes); put("isDefault", m.isDefault)
    }

    fun jsonToMilestone(j: JSONObject) = MilestoneEntity(
        id = j.optLong("id", 0L), uuid = j.optString("uuid", UUID.randomUUID().toString()),
        title = j.getString("title"), targetCycleNumber = j.getInt("targetCycleNumber"),
        targetDateIso = j.getString("targetDateIso"), completedAtMs = optNullableLong(j, "completedAtMs"),
        notes = j.optString("notes", ""), isDefault = j.optBoolean("isDefault", false)
    )

    fun datasetToJson(d: DatasetEntity) = JSONObject().apply {
        put("id", d.id); put("uuid", d.uuid); put("name", d.name)
        put("startDateIso", d.startDateIso); put("endDateIso", d.endDateIso)
        put("monthsJson", d.monthsJson); put("defaultInstrument", d.defaultInstrument)
    }

    fun jsonToDataset(j: JSONObject) = DatasetEntity(
        id = j.optLong("id", 0L), uuid = j.optString("uuid", UUID.randomUUID().toString()),
        name = j.getString("name"), startDateIso = j.getString("startDateIso"),
        endDateIso = j.getString("endDateIso"), monthsJson = j.getString("monthsJson"),
        defaultInstrument = j.optString("defaultInstrument", "")
    )

    fun strategyToJson(s: StrategyEntity) = JSONObject().apply {
        put("id", s.id); put("uuid", s.uuid); put("name", s.name); put("version", s.version); put("description", s.description)
    }

    fun jsonToStrategy(j: JSONObject) = StrategyEntity(
        id = j.optLong("id", 0L), uuid = j.optString("uuid", UUID.randomUUID().toString()),
        name = j.getString("name"), version = j.optString("version", "v1.0"), description = j.optString("description", "")
    )

    fun mistakeMetaToJson(m: MistakeTagMetaEntity) = JSONObject().apply {
        put("id", m.id); put("name", m.name); put("category", m.category); put("severity", m.severity)
        put("colorHex", m.colorHex); put("actionPlan", m.actionPlan); put("isDefault", m.isDefault)
    }

    fun jsonToMistakeMeta(j: JSONObject) = MistakeTagMetaEntity(
        id = j.optLong("id", 0L), name = j.getString("name"),
        category = j.optString("category", "DISCIPLINE"), severity = j.optString("severity", "MEDIUM"),
        colorHex = j.optString("colorHex", "#F59E0B"), actionPlan = j.optString("actionPlan", ""),
        isDefault = j.optBoolean("isDefault", false)
    )

    fun weeklyReviewToJson(w: WeeklyReviewEntity) = JSONObject().apply {
        put("id", w.id); put("weekStartIso", w.weekStartIso); put("weekEndIso", w.weekEndIso)
        put("generatedAtMs", w.generatedAtMs); put("cyclesCompleted", w.cyclesCompleted)
        put("trainingMs", w.trainingMs); put("tradesCount", w.tradesCount)
        put("avgRuleScore", w.avgRuleScore ?: JSONObject.NULL); put("topMistake", w.topMistake)
        put("bestSetup", w.bestSetup); put("summaryText", w.summaryText); put("nextWeekFocus", w.nextWeekFocus)
    }

    fun jsonToWeeklyReview(j: JSONObject) = WeeklyReviewEntity(
        id = j.optLong("id", 0L), weekStartIso = j.getString("weekStartIso"), weekEndIso = j.getString("weekEndIso"),
        generatedAtMs = j.optLong("generatedAtMs", System.currentTimeMillis()),
        cyclesCompleted = j.optInt("cyclesCompleted", 0), trainingMs = j.optLong("trainingMs", 0L),
        tradesCount = j.optInt("tradesCount", 0), avgRuleScore = optNullableDouble(j, "avgRuleScore"),
        topMistake = j.optString("topMistake", ""), bestSetup = j.optString("bestSetup", ""),
        summaryText = j.optString("summaryText", ""), nextWeekFocus = j.optString("nextWeekFocus", "")
    )

    // --- v3 new entities ---

    fun setupToJson(s: SetupModelEntity) = JSONObject().apply {
        put("id", s.id); put("uuid", s.uuid); put("title", s.title); put("description", s.description)
        put("marketContext", s.marketContext); put("instrumentsJson", s.instrumentsJson)
        put("timeframesJson", s.timeframesJson); put("requiredConditionsJson", s.requiredConditionsJson)
        put("optionalConfirmationsJson", s.optionalConfirmationsJson); put("avoidConditionsJson", s.avoidConditionsJson)
        put("entryLogic", s.entryLogic); put("invalidationLogic", s.invalidationLogic)
        put("riskTargetLogic", s.riskTargetLogic); put("checklistJson", s.checklistJson); put("notes", s.notes)
        put("idealExamplePathsJson", s.idealExamplePathsJson); put("failedExamplePathsJson", s.failedExamplePathsJson)
        put("linkedReferenceIdsJson", s.linkedReferenceIdsJson); put("tagsJson", s.tagsJson)
        put("status", s.status); put("currentVersion", s.currentVersion)
        put("isPinned", s.isPinned); put("isFavourite", s.isFavourite)
        put("createdAtMs", s.createdAtMs); put("updatedAtMs", s.updatedAtMs)
    }

    fun jsonToSetup(j: JSONObject) = SetupModelEntity(
        id = j.getLong("id"), uuid = j.optString("uuid", UUID.randomUUID().toString()),
        title = j.getString("title"), description = j.optString("description", ""),
        marketContext = j.optString("marketContext", ""), instrumentsJson = j.optString("instrumentsJson", "[]"),
        timeframesJson = j.optString("timeframesJson", "[]"), requiredConditionsJson = j.optString("requiredConditionsJson", "[]"),
        optionalConfirmationsJson = j.optString("optionalConfirmationsJson", "[]"), avoidConditionsJson = j.optString("avoidConditionsJson", "[]"),
        entryLogic = j.optString("entryLogic", ""), invalidationLogic = j.optString("invalidationLogic", ""),
        riskTargetLogic = j.optString("riskTargetLogic", ""), checklistJson = j.optString("checklistJson", "[]"),
        notes = j.optString("notes", ""), idealExamplePathsJson = j.optString("idealExamplePathsJson", "[]"),
        failedExamplePathsJson = j.optString("failedExamplePathsJson", "[]"),
        linkedReferenceIdsJson = j.optString("linkedReferenceIdsJson", "[]"), tagsJson = j.optString("tagsJson", "[]"),
        status = j.optString("status", SetupModelEntity.STATUS_RESEARCH), currentVersion = j.optInt("currentVersion", 1),
        isPinned = j.optBoolean("isPinned", false), isFavourite = j.optBoolean("isFavourite", false),
        createdAtMs = j.optLong("createdAtMs", System.currentTimeMillis()), updatedAtMs = j.optLong("updatedAtMs", System.currentTimeMillis())
    )

    fun setupVersionToJson(v: SetupVersionEntity) = JSONObject().apply {
        put("id", v.id); put("setupId", v.setupId); put("versionNumber", v.versionNumber)
        put("title", v.title); put("snapshotJson", v.snapshotJson); put("changeSummary", v.changeSummary)
        put("createdAtMs", v.createdAtMs)
    }

    fun jsonToSetupVersion(j: JSONObject) = SetupVersionEntity(
        id = j.optLong("id", 0L), setupId = j.getLong("setupId"), versionNumber = j.getInt("versionNumber"),
        title = j.optString("title", ""), snapshotJson = j.getString("snapshotJson"),
        changeSummary = j.optString("changeSummary", ""), createdAtMs = j.optLong("createdAtMs", System.currentTimeMillis())
    )

    fun referenceToJson(r: ReferenceItemEntity) = JSONObject().apply {
        put("id", r.id); put("uuid", r.uuid); put("folder", r.folder); put("title", r.title)
        put("type", r.type); put("uriOrPath", r.uriOrPath); put("mimeType", r.mimeType)
        put("fileSizeBytes", r.fileSizeBytes); put("originalFileName", r.originalFileName)
        put("caption", r.caption); put("notes", r.notes); put("tagsJson", r.tagsJson)
        put("isPinned", r.isPinned); put("isFavourite", r.isFavourite)
        put("linkedSetupIdsJson", r.linkedSetupIdsJson); put("linkedTradeIdsJson", r.linkedTradeIdsJson)
        put("linkedJournalIdsJson", r.linkedJournalIdsJson)
        put("createdAtMs", r.createdAtMs); put("updatedAtMs", r.updatedAtMs)
    }

    fun jsonToReference(j: JSONObject) = ReferenceItemEntity(
        id = j.optLong("id", 0L), uuid = j.optString("uuid", UUID.randomUUID().toString()),
        folder = j.optString("folder", "Inbox"), title = j.getString("title"),
        type = j.getString("type"), uriOrPath = j.optString("uriOrPath", ""),
        mimeType = j.optString("mimeType", ""), fileSizeBytes = j.optLong("fileSizeBytes", 0L),
        originalFileName = j.optString("originalFileName", ""), caption = j.optString("caption", ""),
        notes = j.optString("notes", ""), tagsJson = j.optString("tagsJson", "[]"),
        isPinned = j.optBoolean("isPinned", false), isFavourite = j.optBoolean("isFavourite", false),
        linkedSetupIdsJson = j.optString("linkedSetupIdsJson", "[]"),
        linkedTradeIdsJson = j.optString("linkedTradeIdsJson", "[]"),
        linkedJournalIdsJson = j.optString("linkedJournalIdsJson", "[]"),
        createdAtMs = j.optLong("createdAtMs", System.currentTimeMillis()),
        updatedAtMs = j.optLong("updatedAtMs", System.currentTimeMillis())
    )

    fun experimentToJson(e: ResearchExperimentEntity) = JSONObject().apply {
        put("id", e.id); put("uuid", e.uuid); put("title", e.title); put("hypothesis", e.hypothesis)
        put("dateIso", e.dateIso); put("datasetName", e.datasetName)
        put("setupId", e.setupId ?: JSONObject.NULL); put("setupVersion", e.setupVersion ?: JSONObject.NULL)
        put("observations", e.observations); put("evidenceSummary", e.evidenceSummary)
        put("conclusion", e.conclusion); put("status", e.status)
        put("createdAtMs", e.createdAtMs); put("updatedAtMs", e.updatedAtMs)
    }

    fun jsonToExperiment(j: JSONObject) = ResearchExperimentEntity(
        id = j.optLong("id", 0L), uuid = j.optString("uuid", UUID.randomUUID().toString()),
        title = j.getString("title"), hypothesis = j.optString("hypothesis", ""),
        dateIso = j.getString("dateIso"), datasetName = j.optString("datasetName", ""),
        setupId = optNullableLong(j, "setupId"), setupVersion = optNullableInt(j, "setupVersion"),
        observations = j.optString("observations", ""), evidenceSummary = j.optString("evidenceSummary", ""),
        conclusion = j.optString("conclusion", ""), status = j.optString("status", "OPEN"),
        createdAtMs = j.optLong("createdAtMs", System.currentTimeMillis()),
        updatedAtMs = j.optLong("updatedAtMs", System.currentTimeMillis())
    )

    fun opportunityToJson(o: OpportunityEntity) = JSONObject().apply {
        put("id", o.id); put("uuid", o.uuid); put("tradeMode", o.tradeMode)
        put("historicalDateIso", o.historicalDateIso); put("actualTimestampMs", o.actualTimestampMs)
        put("datasetName", o.datasetName); put("instrument", o.instrument); put("direction", o.direction)
        put("setupId", o.setupId ?: JSONObject.NULL); put("setupName", o.setupName)
        put("classification", o.classification); put("hypotheticalR", o.hypotheticalR ?: JSONObject.NULL)
        put("screenshotPathsJson", o.screenshotPathsJson); put("reasoning", o.reasoning)
        put("linkedTradeId", o.linkedTradeId ?: JSONObject.NULL); put("linkedCycleId", o.linkedCycleId ?: JSONObject.NULL)
        put("userConfirmedGroupKey", o.userConfirmedGroupKey); put("createdAtMs", o.createdAtMs)
    }

    fun jsonToOpportunity(j: JSONObject) = OpportunityEntity(
        id = j.optLong("id", 0L), uuid = j.optString("uuid", UUID.randomUUID().toString()),
        tradeMode = j.optString("tradeMode", TradeEntity.MODE_BACKTEST),
        historicalDateIso = j.getString("historicalDateIso"),
        actualTimestampMs = j.optLong("actualTimestampMs", System.currentTimeMillis()),
        datasetName = j.optString("datasetName", ""), instrument = j.optString("instrument", ""),
        direction = j.optString("direction", "LONG"), setupId = optNullableLong(j, "setupId"),
        setupName = j.optString("setupName", ""), classification = j.optString("classification", OpportunityEntity.CLASS_MISSED),
        hypotheticalR = optNullableDouble(j, "hypotheticalR"),
        screenshotPathsJson = j.optString("screenshotPathsJson", "[]"), reasoning = j.optString("reasoning", ""),
        linkedTradeId = optNullableLong(j, "linkedTradeId"), linkedCycleId = optNullableLong(j, "linkedCycleId"),
        userConfirmedGroupKey = j.optString("userConfirmedGroupKey", ""),
        createdAtMs = j.optLong("createdAtMs", System.currentTimeMillis())
    )

    fun annotationToJson(a: MediaAnnotationEntity) = JSONObject().apply {
        put("id", a.id); put("mediaPath", a.mediaPath); put("layersJson", a.layersJson); put("updatedAtMs", a.updatedAtMs)
    }

    fun jsonToAnnotation(j: JSONObject) = MediaAnnotationEntity(
        id = j.optLong("id", 0L), mediaPath = j.getString("mediaPath"),
        layersJson = j.optString("layersJson", "[]"), updatedAtMs = j.optLong("updatedAtMs", System.currentTimeMillis())
    )

    fun instrumentPresetToJson(p: InstrumentPresetEntity) = JSONObject().apply {
        put("id", p.id); put("uuid", p.uuid); put("symbol", p.symbol); put("lotSize", p.lotSize)
        put("tickSize", p.tickSize); put("pointMultiplier", p.pointMultiplier)
        put("currencyCode", p.currencyCode); put("notes", p.notes)
    }

    fun jsonToInstrumentPreset(j: JSONObject) = InstrumentPresetEntity(
        id = j.optLong("id", 0L), uuid = j.optString("uuid", UUID.randomUUID().toString()),
        symbol = j.getString("symbol"), lotSize = j.optDouble("lotSize", 1.0),
        tickSize = j.optDouble("tickSize", 0.05), pointMultiplier = j.optDouble("pointMultiplier", 1.0),
        currencyCode = j.optString("currencyCode", "INR"), notes = j.optString("notes", "")
    )

    fun calculatorPresetToJson(p: CalculatorPresetEntity) = JSONObject().apply {
        put("id", p.id); put("uuid", p.uuid); put("name", p.name); put("toolType", p.toolType)
        put("inputsJson", p.inputsJson); put("formulaExpression", p.formulaExpression)
        put("notes", p.notes); put("updatedAtMs", p.updatedAtMs)
    }

    fun jsonToCalculatorPreset(j: JSONObject) = CalculatorPresetEntity(
        id = j.optLong("id", 0L), uuid = j.optString("uuid", UUID.randomUUID().toString()),
        name = j.getString("name"), toolType = j.optString("toolType", "CUSTOM_FORMULA"),
        inputsJson = j.optString("inputsJson", "{}"), formulaExpression = j.optString("formulaExpression", ""),
        notes = j.optString("notes", ""), updatedAtMs = j.optLong("updatedAtMs", System.currentTimeMillis())
    )

    fun tradingRuleToJson(r: TradingRuleEntity) = JSONObject().apply {
        put("id", r.id); put("uuid", r.uuid); put("title", r.title); put("description", r.description)
        put("ruleType", r.ruleType); put("numericValue", r.numericValue ?: JSONObject.NULL)
        put("applicability", r.applicability); put("weight", r.weight); put("isCritical", r.isCritical)
        put("version", r.version); put("isActive", r.isActive); put("createdAtMs", r.createdAtMs)
    }

    fun jsonToTradingRule(j: JSONObject) = TradingRuleEntity(
        id = j.optLong("id", 0L), uuid = j.optString("uuid", UUID.randomUUID().toString()),
        title = j.getString("title"), description = j.optString("description", ""),
        ruleType = j.optString("ruleType", TradingRuleEntity.TYPE_CUSTOM),
        numericValue = optNullableDouble(j, "numericValue"), applicability = j.optString("applicability", "ALL"),
        weight = j.optDouble("weight", 1.0), isCritical = j.optBoolean("isCritical", false),
        version = j.optInt("version", 1), isActive = j.optBoolean("isActive", true),
        createdAtMs = j.optLong("createdAtMs", System.currentTimeMillis())
    )

    fun dailyPlanToJson(d: DailyPlanEntity) = JSONObject().apply {
        put("id", d.id); put("uuid", d.uuid); put("dateIso", d.dateIso); put("tradeMode", d.tradeMode)
        put("marketBias", d.marketBias); put("keyLevels", d.keyLevels)
        put("maxRiskPaise", d.maxRiskPaise ?: JSONObject.NULL); put("maxRiskR", d.maxRiskR ?: JSONObject.NULL)
        put("preSessionChecklistJson", d.preSessionChecklistJson); put("postSessionChecklistJson", d.postSessionChecklistJson)
        put("focusSetupIdsJson", d.focusSetupIdsJson); put("notes", d.notes)
        put("dailyReflection", d.dailyReflection); put("updatedAtMs", d.updatedAtMs)
    }

    fun jsonToDailyPlan(j: JSONObject) = DailyPlanEntity(
        id = j.optLong("id", 0L), uuid = j.optString("uuid", UUID.randomUUID().toString()),
        dateIso = j.getString("dateIso"), tradeMode = j.optString("tradeMode", TradeEntity.MODE_LIVE),
        marketBias = j.optString("marketBias", ""), keyLevels = j.optString("keyLevels", ""),
        maxRiskPaise = optNullableLong(j, "maxRiskPaise"), maxRiskR = optNullableDouble(j, "maxRiskR"),
        preSessionChecklistJson = j.optString("preSessionChecklistJson", "[]"),
        postSessionChecklistJson = j.optString("postSessionChecklistJson", "[]"),
        focusSetupIdsJson = j.optString("focusSetupIdsJson", "[]"), notes = j.optString("notes", ""),
        dailyReflection = j.optString("dailyReflection", ""), updatedAtMs = j.optLong("updatedAtMs", System.currentTimeMillis())
    )

    fun savedFilterToJson(f: SavedFilterEntity) = JSONObject().apply {
        put("id", f.id); put("name", f.name); put("scope", f.scope)
        put("filterJson", f.filterJson); put("createdAtMs", f.createdAtMs)
    }

    fun jsonToSavedFilter(j: JSONObject) = SavedFilterEntity(
        id = j.optLong("id", 0L), name = j.getString("name"),
        scope = j.optString("scope", "TRADES"), filterJson = j.getString("filterJson"),
        createdAtMs = j.optLong("createdAtMs", System.currentTimeMillis())
    )
}
