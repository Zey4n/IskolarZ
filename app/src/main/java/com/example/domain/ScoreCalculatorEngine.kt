package com.example.domain

import kotlin.math.abs

enum class RequirementInputMode {
    RAW_ITEMS,
    PERCENTAGE,
    WEIGHTED
}

enum class TargetStatus {
    SECURED,
    ACHIEVABLE,
    UNREACHABLE
}

data class ScoreItem(
    val label: String,
    val earned: Double,
    val total: Double
)

data class CalculatorRequirement(
    val name: String,
    val weightPercentage: Double,
    val inputMode: RequirementInputMode = RequirementInputMode.WEIGHTED,
    val scorePercentage: Double = 0.0,
    val percentageInput: Double? = null,
    val items: List<ScoreItem> = emptyList(),
    val isPending: Boolean = false
)

data class GradeCutoff(
    val grade: String,
    val minScore: Double
)

data class CalculatorDraftData(
    val requirements: List<CalculatorRequirement>,
    val gradingScale: List<GradeCutoff> = ScoreCalculatorEngine.DEFAULT_UPM_SCALE
)

data class RequirementEvaluation(
    val requirement: CalculatorRequirement,
    val isGraded: Boolean,
    val componentPercent: Double,
    val weightedContribution: Double
)

data class TargetGradeNeeded(
    val targetGrade: String,
    val minScore: Double,
    val neededPercent: Double?,
    val status: TargetStatus
)

data class DraftEvaluation(
    val requirementEvals: List<RequirementEvaluation>,
    val totalWeight: Double,
    val gradedWeight: Double,
    val remainingWeight: Double,
    val earnedWeightedPoints: Double,
    val currentStandingPercent: Double,
    val overallPercent: Double,
    val currentUpGrade: String,
    val overallUpGrade: String,
    val isWeightValid: Boolean,
    val targetsNeeded: List<TargetGradeNeeded>
)

private fun Double.cleanNonNegative(): Double = if (isFinite()) coerceAtLeast(0.0) else 0.0

object ScoreCalculatorEngine {
    const val WEIGHT_TOLERANCE = 0.01
    private const val REMAINING_EPS = 0.001
    private const val EPS = 1e-9

    val DEFAULT_UPM_SCALE: List<GradeCutoff> = listOf(
        GradeCutoff("1.00", 93.0),
        GradeCutoff("1.25", 90.0),
        GradeCutoff("1.50", 87.0),
        GradeCutoff("1.75", 84.0),
        GradeCutoff("2.00", 80.0),
        GradeCutoff("2.25", 75.0),
        GradeCutoff("2.50", 70.0),
        GradeCutoff("2.75", 65.0),
        GradeCutoff("3.00", 60.0),
        GradeCutoff("4.00", 55.0)
    )

    val STRICT_UP_SCALE: List<GradeCutoff> = listOf(
        GradeCutoff("1.00", 96.0),
        GradeCutoff("1.25", 92.0),
        GradeCutoff("1.50", 88.0),
        GradeCutoff("1.75", 84.0),
        GradeCutoff("2.00", 80.0),
        GradeCutoff("2.25", 75.0),
        GradeCutoff("2.50", 70.0),
        GradeCutoff("2.75", 65.0),
        GradeCutoff("3.00", 60.0),
        GradeCutoff("4.00", 55.0)
    )

    val LENIENT_UP_SCALE: List<GradeCutoff> = listOf(
        GradeCutoff("1.00", 92.0),
        GradeCutoff("1.25", 88.0),
        GradeCutoff("1.50", 84.0),
        GradeCutoff("1.75", 80.0),
        GradeCutoff("2.00", 76.0),
        GradeCutoff("2.25", 71.0),
        GradeCutoff("2.50", 66.0),
        GradeCutoff("2.75", 61.0),
        GradeCutoff("3.00", 55.0),
        GradeCutoff("4.00", 50.0)
    )

    private val TARGET_GRADES = listOf("1.00", "1.25", "1.50", "1.75", "2.00", "3.00")

    /**
     * Filters non-finite cutoffs, deduplicates by grade label (keeping lowest minScore per grade
     * so grade lookup and target solver always agree), and sorts descending by minScore.
     */
    fun normalizeScale(scale: List<GradeCutoff>): List<GradeCutoff> {
        val deduped = LinkedHashMap<String, GradeCutoff>()
        val source = if (scale.isEmpty()) DEFAULT_UPM_SCALE else scale
        for (cutoff in source) {
            val grade = cutoff.grade.trim()
            if (grade.isEmpty() || !cutoff.minScore.isFinite()) continue
            val existing = deduped[grade]
            if (existing == null || cutoff.minScore < existing.minScore) {
                deduped[grade] = GradeCutoff(grade, cutoff.minScore)
            }
        }
        val result = if (deduped.isEmpty()) DEFAULT_UPM_SCALE else deduped.values.toList()
        return result.sortedByDescending { it.minScore }
    }

    private fun getUpGradeNormalized(score: Double, sortedScale: List<GradeCutoff>): String {
        if (!score.isFinite()) return "—"
        for (cutoff in sortedScale) {
            if (score + EPS >= cutoff.minScore) {
                return cutoff.grade
            }
        }
        return "5.00"
    }

    fun getUpGrade(score: Double, scale: List<GradeCutoff> = DEFAULT_UPM_SCALE): String =
        getUpGradeNormalized(score, normalizeScale(scale))

    fun evaluate(draft: CalculatorDraftData): DraftEvaluation {
        val scale = normalizeScale(draft.gradingScale)
        var totalWeight = 0.0
        var gradedWeight = 0.0
        var earnedWeightedPoints = 0.0

        val reqEvals = draft.requirements.map { req ->
            val weight = req.weightPercentage.cleanNonNegative()
            totalWeight += weight

            var isGraded = false
            var compPercent = 0.0
            var weightedContribution = 0.0

            if (!req.isPending && weight > 0.0) {
                when (req.inputMode) {
                    RequirementInputMode.RAW_ITEMS -> {
                        var sumEarned = 0.0
                        var sumTotal = 0.0
                        for (item in req.items) {
                            val total = item.total.cleanNonNegative()
                            val earned = item.earned.cleanNonNegative()
                            if (total > 0.0) {
                                sumTotal += total
                                sumEarned += earned
                            } else if (earned > 0.0) {
                                // Bonus-only item (0 total denominator)
                                sumEarned += earned
                            }
                        }
                        if (sumTotal > 0.0) {
                            val ratio = sumEarned / sumTotal
                            if (ratio.isFinite()) {
                                compPercent = ratio * 100.0
                                weightedContribution = ratio * weight
                                isGraded = true
                            }
                        }
                    }
                    RequirementInputMode.PERCENTAGE -> {
                        val pctInput = req.percentageInput
                        if (pctInput != null && pctInput.isFinite()) {
                            compPercent = pctInput.coerceAtLeast(0.0)
                            weightedContribution = (compPercent / 100.0) * weight
                            isGraded = true
                        }
                    }
                    RequirementInputMode.WEIGHTED -> {
                        if (req.scorePercentage.isFinite()) {
                            weightedContribution = req.scorePercentage.coerceAtLeast(0.0)
                            compPercent = (weightedContribution / weight) * 100.0
                            isGraded = true
                        }
                    }
                }
            }

            if (isGraded) {
                gradedWeight += weight
                earnedWeightedPoints += weightedContribution
            }

            RequirementEvaluation(
                requirement = req,
                isGraded = isGraded,
                componentPercent = compPercent,
                weightedContribution = weightedContribution
            )
        }

        val remainingWeight = maxOf(0.0, totalWeight - gradedWeight)
        val currentStandingPercent = if (gradedWeight > 0.0) {
            (earnedWeightedPoints / gradedWeight) * 100.0
        } else {
            0.0
        }
        val overallPercent = if (totalWeight > 0.0) {
            (earnedWeightedPoints / totalWeight) * 100.0
        } else {
            0.0
        }
        val isWeightValid = totalWeight > 0.0 && abs(totalWeight - 100.0) <= WEIGHT_TOLERANCE

        val targets = if (remainingWeight > REMAINING_EPS && totalWeight > 0.0) {
            val scaleByGrade = scale.associateBy { it.grade }
            TARGET_GRADES.mapNotNull { gradeLabel ->
                val cutoff = scaleByGrade[gradeLabel] ?: return@mapNotNull null
                val targetWeightedTotal = (cutoff.minScore / 100.0) * totalWeight
                val neededWeighted = targetWeightedTotal - earnedWeightedPoints
                val status = when {
                    neededWeighted <= EPS -> TargetStatus.SECURED
                    neededWeighted <= remainingWeight + EPS -> TargetStatus.ACHIEVABLE
                    else -> TargetStatus.UNREACHABLE
                }
                val neededPct = (neededWeighted / remainingWeight) * 100.0
                TargetGradeNeeded(
                    targetGrade = gradeLabel,
                    minScore = cutoff.minScore,
                    neededPercent = neededPct,
                    status = status
                )
            }
        } else {
            emptyList()
        }

        return DraftEvaluation(
            requirementEvals = reqEvals,
            totalWeight = totalWeight,
            gradedWeight = gradedWeight,
            remainingWeight = remainingWeight,
            earnedWeightedPoints = earnedWeightedPoints,
            currentStandingPercent = currentStandingPercent,
            overallPercent = overallPercent,
            currentUpGrade = if (gradedWeight > 0.0) getUpGradeNormalized(currentStandingPercent, scale) else "—",
            overallUpGrade = if (totalWeight > 0.0) getUpGradeNormalized(overallPercent, scale) else "—",
            isWeightValid = isWeightValid,
            targetsNeeded = targets
        )
    }

    fun serializeDraft(draft: CalculatorDraftData): String {
        val reqList = draft.requirements.map { req ->
            val map = LinkedHashMap<String, Any?>()
            map["name"] = req.name
            map["weight"] = req.weightPercentage.cleanNonNegative()
            map["mode"] = req.inputMode.name
            map["score"] = req.scorePercentage.cleanNonNegative()
            if (req.percentageInput != null && req.percentageInput.isFinite()) {
                map["percentage"] = req.percentageInput.coerceAtLeast(0.0)
            }
            map["pending"] = req.isPending
            if (req.items.isNotEmpty()) {
                map["items"] = req.items.map { item ->
                    mapOf(
                        "label" to item.label,
                        "earned" to item.earned.cleanNonNegative(),
                        "total" to item.total.cleanNonNegative()
                    )
                }
            }
            map
        }

        val scaleList = normalizeScale(draft.gradingScale).map { cutoff ->
            mapOf(
                "grade" to cutoff.grade,
                "minScore" to cutoff.minScore
            )
        }

        val root = LinkedHashMap<String, Any?>()
        root["version"] = 2
        root["requirements"] = reqList
        root["gradingScale"] = scaleList
        return SimpleJson.stringify(root)
    }

    /**
     * Strict parser used by BackupManager to avoid silently turning corrupt drafts into sample data.
     */
    fun parseDraftResult(json: String): Result<CalculatorDraftData> {
        val trimmed = json.trim()
        if (trimmed.isEmpty()) {
            return Result.failure(IllegalArgumentException("Empty calculator draft JSON"))
        }
        return try {
            val data = if (trimmed.startsWith("[")) {
                parseLegacyV1Array(SimpleJson.parseArray(trimmed))
            } else {
                parseV2Object(SimpleJson.parseObject(trimmed))
            }
            if (data.requirements.isEmpty()) {
                Result.failure(IllegalArgumentException("Draft contains no requirements"))
            } else {
                Result.success(data)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Backward-compatible UI parser with safe fallback for legacy/corrupt saved drafts.
     */
    fun parseDraft(json: String): CalculatorDraftData =
        parseDraftResult(json).getOrElse { defaultFallbackDraft() }

    private fun parseLegacyV1Array(arr: JsonArr): CalculatorDraftData {
        val requirements = ArrayList<CalculatorRequirement>(arr.size)
        for (i in 0 until arr.size) {
            val obj = arr.getObjectOrNull(i) ?: continue
            requirements.add(
                CalculatorRequirement(
                    name = obj.getString("name", "Requirement ${i + 1}"),
                    weightPercentage = obj.getDouble("weight", 0.0).cleanNonNegative(),
                    inputMode = RequirementInputMode.WEIGHTED,
                    scorePercentage = obj.getDouble("score", 0.0).cleanNonNegative()
                )
            )
        }
        return CalculatorDraftData(
            requirements = requirements,
            gradingScale = DEFAULT_UPM_SCALE
        )
    }

    private fun parseV2Object(root: JsonObj): CalculatorDraftData {
        val reqArr = root.getArrayOrNull("requirements")
            ?: throw JsonParseException("Missing 'requirements' array")
        val requirements = ArrayList<CalculatorRequirement>(reqArr.size)
        for (i in 0 until reqArr.size) {
            val obj = reqArr.getObjectOrNull(i) ?: continue
            val modeName = obj.getString("mode", RequirementInputMode.WEIGHTED.name).uppercase()
            val mode = try {
                RequirementInputMode.valueOf(modeName)
            } catch (_: Exception) {
                RequirementInputMode.WEIGHTED
            }
            val itemsArr = obj.getArrayOrNull("items")
            val items = if (itemsArr != null) {
                buildList {
                    for (j in 0 until itemsArr.size) {
                        val itemObj = itemsArr.getObjectOrNull(j) ?: continue
                        add(
                            ScoreItem(
                                label = itemObj.getString("label", "Item ${j + 1}"),
                                earned = itemObj.getDouble("earned", 0.0).cleanNonNegative(),
                                total = itemObj.getDouble("total", 0.0).cleanNonNegative()
                            )
                        )
                    }
                }
            } else {
                emptyList()
            }
            requirements.add(
                CalculatorRequirement(
                    name = obj.getString("name", "Requirement ${i + 1}"),
                    weightPercentage = obj.getDouble("weight", 0.0).cleanNonNegative(),
                    inputMode = mode,
                    scorePercentage = obj.getDouble("score", 0.0).cleanNonNegative(),
                    percentageInput = obj.getDoubleOrNull("percentage")?.cleanNonNegative(),
                    items = items,
                    isPending = obj.getBoolean("pending", false)
                )
            )
        }

        val scaleArr = root.getArrayOrNull("gradingScale")
        val parsedScale = if (scaleArr != null && scaleArr.size > 0) {
            buildList {
                for (i in 0 until scaleArr.size) {
                    val obj = scaleArr.getObjectOrNull(i) ?: continue
                    val grade = obj.getString("grade").trim()
                    val min = obj.getDoubleOrNull("minScore") ?: continue
                    if (grade.isNotEmpty() && min.isFinite()) {
                        add(GradeCutoff(grade, min))
                    }
                }
            }
        } else {
            DEFAULT_UPM_SCALE
        }

        return CalculatorDraftData(
            requirements = requirements,
            gradingScale = normalizeScale(parsedScale)
        )
    }

    fun defaultFallbackDraft(): CalculatorDraftData = CalculatorDraftData(
        requirements = listOf(
            CalculatorRequirement(
                name = "Quizzes",
                weightPercentage = 20.0,
                inputMode = RequirementInputMode.RAW_ITEMS,
                items = listOf(ScoreItem("Quiz 1", 18.0, 20.0))
            ),
            CalculatorRequirement(
                name = "Exams",
                weightPercentage = 80.0,
                inputMode = RequirementInputMode.PERCENTAGE,
                percentageInput = 85.0
            )
        ),
        gradingScale = DEFAULT_UPM_SCALE
    )
}
