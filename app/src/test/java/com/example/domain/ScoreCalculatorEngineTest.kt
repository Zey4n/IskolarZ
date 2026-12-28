package com.example.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ScoreCalculatorEngineTest {

    @Test
    fun `parses legacy v1 array json seamlessly`() {
        val legacyJson = """[{"name":"Quizzes","weight":20,"score":18},{"name":"Exams","weight":80,"score":68}]"""
        val parsed = ScoreCalculatorEngine.parseDraft(legacyJson)
        assertEquals(2, parsed.requirements.size)
        assertEquals(RequirementInputMode.WEIGHTED, parsed.requirements[0].inputMode)
        val eval = ScoreCalculatorEngine.evaluate(parsed)
        assertTrue(eval.isWeightValid)
        assertEquals(86.0, eval.overallPercent, 1e-6)
        assertEquals("1.75", eval.overallUpGrade)
    }

    @Test
    fun `v2 json round trip preserves raw items modes pending and custom scale`() {
        val original = CalculatorDraftData(
            requirements = listOf(
                CalculatorRequirement(
                    name = "Quizzes",
                    weightPercentage = 30.0,
                    inputMode = RequirementInputMode.RAW_ITEMS,
                    items = listOf(
                        ScoreItem("Quiz 1", 18.0, 20.0),
                        ScoreItem("Quiz 2", 22.0, 25.0)
                    )
                ),
                CalculatorRequirement(
                    name = "Midterm",
                    weightPercentage = 30.0,
                    inputMode = RequirementInputMode.PERCENTAGE,
                    percentageInput = 90.0
                ),
                CalculatorRequirement(
                    name = "Finals",
                    weightPercentage = 40.0,
                    inputMode = RequirementInputMode.PERCENTAGE,
                    percentageInput = null,
                    isPending = true
                )
            ),
            gradingScale = ScoreCalculatorEngine.STRICT_UP_SCALE
        )

        val json = ScoreCalculatorEngine.serializeDraft(original)
        val restored = ScoreCalculatorEngine.parseDraft(json)
        assertEquals(3, restored.requirements.size)
        assertEquals(2, restored.requirements[0].items.size)
        assertTrue(restored.requirements[2].isPending)
        assertEquals(96.0, restored.gradingScale.first().minScore, 1e-6)
    }

    @Test
    fun `raw items percentage float tolerance and target solver work correctly`() {
        val draft = CalculatorDraftData(
            requirements = listOf(
                CalculatorRequirement(
                    name = "Quizzes",
                    weightPercentage = 33.3,
                    inputMode = RequirementInputMode.RAW_ITEMS,
                    items = listOf(ScoreItem("Q1", 18.0, 20.0), ScoreItem("Q2", 18.0, 20.0)) // 90%
                ),
                CalculatorRequirement(
                    name = "Labs",
                    weightPercentage = 33.3,
                    inputMode = RequirementInputMode.PERCENTAGE,
                    percentageInput = 90.0
                ),
                CalculatorRequirement(
                    name = "Final Exam",
                    weightPercentage = 33.4,
                    inputMode = RequirementInputMode.PERCENTAGE,
                    percentageInput = null,
                    isPending = true
                )
            ),
            gradingScale = ScoreCalculatorEngine.DEFAULT_UPM_SCALE
        )

        val eval = ScoreCalculatorEngine.evaluate(draft)
        assertTrue("33.3 + 33.3 + 33.4 should pass tolerance check", eval.isWeightValid)
        assertEquals(66.6, eval.gradedWeight, 1e-6)
        assertEquals(33.4, eval.remainingWeight, 1e-6)
        assertEquals(90.0, eval.currentStandingPercent, 1e-6)
        assertEquals("1.25", eval.currentUpGrade)

        val target100 = eval.targetsNeeded.first { it.targetGrade == "1.00" }
        assertEquals(TargetStatus.ACHIEVABLE, target100.status)
        // Needed: (93 - 59.94) / 33.4 * 100 = 98.982%
        assertEquals(((93.0 - (0.9 * 66.6)) / 33.4) * 100.0, target100.neededPercent!!, 1e-4)

        val target300 = eval.targetsNeeded.first { it.targetGrade == "3.00" }
        // Earned = 59.94, cutoff = 60.0 -> needs 0.06 / 33.4 = 0.1796%
        assertEquals(TargetStatus.ACHIEVABLE, target300.status)
        assertEquals(((60.0 - (0.9 * 66.6)) / 33.4) * 100.0, target300.neededPercent!!, 1e-4)

        // When earned >= 60.0 (e.g. 95% on 66.6% graded = 63.27), 3.00 is SECURED
        val securedDraft = draft.copy(
            requirements = listOf(
                CalculatorRequirement("Quizzes", 66.6, RequirementInputMode.PERCENTAGE, percentageInput = 95.0),
                CalculatorRequirement("Final Exam", 33.4, RequirementInputMode.PERCENTAGE, isPending = true)
            )
        )
        val securedEval = ScoreCalculatorEngine.evaluate(securedDraft)
        assertEquals(TargetStatus.SECURED, securedEval.targetsNeeded.first { it.targetGrade == "3.00" }.status)
    }

    @Test
    fun `unreachable target is detected properly`() {
        val draft = CalculatorDraftData(
            requirements = listOf(
                CalculatorRequirement("Work", 70.0, RequirementInputMode.PERCENTAGE, percentageInput = 50.0),
                CalculatorRequirement("Final", 30.0, RequirementInputMode.PERCENTAGE, isPending = true)
            )
        )
        val eval = ScoreCalculatorEngine.evaluate(draft)
        val target100 = eval.targetsNeeded.first { it.targetGrade == "1.00" }
        assertEquals(TargetStatus.UNREACHABLE, target100.status)
    }

    @Test
    fun `sanitizes NaN Infinity duplicate cutoffs and strict parse rejects corrupt json`() {
        val draft = CalculatorDraftData(
            requirements = listOf(
                CalculatorRequirement("Q", 50.0, RequirementInputMode.PERCENTAGE, percentageInput = Double.NaN),
                CalculatorRequirement("E", 50.0, RequirementInputMode.RAW_ITEMS, items = listOf(ScoreItem("Bonus", 5.0, 0.0), ScoreItem("Final", 90.0, 100.0)))
            ),
            gradingScale = listOf(
                GradeCutoff("1.00", 95.0),
                GradeCutoff("1.00", 92.0),
                GradeCutoff("bad", Double.NaN),
                GradeCutoff("3.00", 60.0)
            )
        )
        val eval = ScoreCalculatorEngine.evaluate(draft)
        assertTrue(eval.overallPercent.isFinite())
        assertTrue(eval.currentStandingPercent.isFinite())
        val normalized100 = ScoreCalculatorEngine.normalizeScale(draft.gradingScale).first { it.grade == "1.00" }
        assertEquals(92.0, normalized100.minScore, 1e-9)
        assertTrue(ScoreCalculatorEngine.parseDraftResult("not-json").isFailure)
        assertTrue(ScoreCalculatorEngine.parseDraftResult("""{"version":2,"requirements":[]}""").isFailure)
    }
}
