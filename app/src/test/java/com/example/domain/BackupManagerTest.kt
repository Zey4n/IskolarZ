package com.example.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupManagerTest {

    @Test
    fun `export and import round trip preserves special chars and nested calculator json`() {
        val profile = BackupProfile("Zey \"Dev\"", "Health Informatics", "AY 2024-2025 First Semester")
        val grades = listOf(
            GradeEntry(
                id = 1,
                courseCode = "CMSC 123",
                courseName = "Data Structures\n(Lab & Lecture)",
                units = 3.0,
                grade = "1.25",
                academicYear = "AY 2025-2026 First Semester",
                isPEorNSTP = false,
                isGE = false,
                timestamp = 1700000000000L
            ),
            GradeEntry(
                id = 2,
                courseCode = "NSTP 1",
                courseName = "CWTS 1",
                units = 3.0,
                grade = "P",
                academicYear = "AY 2024-2025 First Semester",
                isPEorNSTP = true,
                isGE = false,
                timestamp = 1700000001000L
            )
        )
        val draftData = CalculatorDraftData(
            requirements = listOf(
                CalculatorRequirement(
                    name = "Quizzes",
                    weightPercentage = 40.0,
                    inputMode = RequirementInputMode.RAW_ITEMS,
                    items = listOf(ScoreItem("Q1", 19.0, 20.0))
                ),
                CalculatorRequirement(
                    name = "Exam",
                    weightPercentage = 60.0,
                    inputMode = RequirementInputMode.PERCENTAGE,
                    percentageInput = 91.5
                )
            )
        )
        val drafts = listOf(
            BackupDraftEntry(
                id = 5,
                draftName = "CMSC 123 Plan",
                requirementsJson = ScoreCalculatorEngine.serializeDraft(draftData),
                timestamp = 1700000002000L
            )
        )

        val exported = BackupManager.exportToJson(profile, grades, drafts, maxYearEnd = 2031, exportedAt = 12345L)
        val parsedResult = BackupManager.parseFromJson(exported)
        assertTrue(parsedResult.isSuccess)
        val payload = parsedResult.getOrThrow()

        assertEquals(profile.nickname, payload.profile?.nickname)
        assertEquals(profile.track, payload.profile?.track)
        assertEquals(2031, payload.maxYearEnd)
        assertEquals(2, payload.grades.size)
        assertEquals("Data Structures\n(Lab & Lecture)", payload.grades[0].courseName)
        assertTrue(payload.grades[1].isPEorNSTP)
        assertEquals(1, payload.calculatorDrafts.size)

        val restoredDraft = ScoreCalculatorEngine.parseDraft(payload.calculatorDrafts[0].requirementsJson)
        assertEquals(2, restoredDraft.requirements.size)
        assertEquals(19.0, restoredDraft.requirements[0].items[0].earned, 1e-6)
    }

    @Test
    fun `malformed or wrong format backups are rejected cleanly`() {
        assertTrue(BackupManager.parseFromJson("").isFailure)
        assertTrue(BackupManager.parseFromJson("not json").isFailure)
        assertTrue(BackupManager.parseFromJson("""{"format":"other-app","grades":[]}""").isFailure)
        assertTrue(BackupManager.parseFromJson("""{"unrelated":123}""").isFailure)
        assertTrue(BackupManager.parseFromJson("""{"format":"iskolarz-backup","grades":"oops"}""").isFailure)
        assertTrue(BackupManager.parseFromJson("""{"format":"iskolarz-backup","schemaVersion":99,"grades":[]}""").isFailure)
    }

    @Test
    fun `partial backup preserves absent sections and skips invalid rows without fabricating drafts`() {
        val profileOnly = """{"format":"iskolarz-backup","profile":{"nickname":"Test","track":"Health Informatics","startYear":"AY 2024-2025 First Semester"}}"""
        val res = BackupManager.parseFromJson(profileOnly).getOrThrow()
        assertEquals(false, res.includesGrades)
        assertEquals(false, res.includesDrafts)

        val badEntries = """
            {
              "format": "iskolarz-backup",
              "maxYearEnd": 999999999999,
              "grades": [
                {"courseCode":"CMSC 11","courseName":"Intro","units":"NaN","grade":"1.00","academicYear":"AY 2024-2025 First Semester"},
                {"courseCode":"CMSC 21","courseName":"Prog","units":3.0,"grade":"1.25","academicYear":"AY 2024-2025 Second Semester","timestamp":10}
              ],
              "calculatorDrafts": [
                {"draftName":"Corrupt","requirementsJson":"not-json","timestamp":20}
              ]
            }
        """.trimIndent()
        val parsed = BackupManager.parseFromJson(badEntries).getOrThrow()
        assertEquals(2100, parsed.maxYearEnd)
        assertEquals(1, parsed.grades.size)
        assertEquals(1, parsed.skippedGradesCount)
        assertEquals(0, parsed.calculatorDrafts.size)
        assertEquals(1, parsed.skippedDraftsCount)
    }

    @Test
    fun `round trip preserves approvedUnderloadSemesters cleaned and sorted`() {
        val exported = BackupManager.exportToJson(
            profile = null,
            grades = emptyList(),
            drafts = emptyList(),
            approvedUnderloadSemesters = setOf(
                "AY 2025-2026 First Semester",
                "AY 2024-2025 Second Semester - START",
                "   ",
                "AY 2024-2025 First Semester - START",
                "AY 2024-2025 Second Semester"
            )
        )
        val payload = BackupManager.parseFromJson(exported).getOrThrow()
        assertEquals(
            listOf(
                "AY 2024-2025 First Semester",
                "AY 2024-2025 Second Semester",
                "AY 2025-2026 First Semester"
            ),
            payload.approvedUnderloadSemesters
        )

        // Parsing raw unsorted array with dirty entries also cleans, deduplicates, and sorts
        val rawUnsorted = """
            {
              "format": "iskolarz-backup",
              "grades": [],
              "approvedUnderloadSemesters": [
                "AY 2025-2026 Second Semester - START",
                "AY 2024-2025 First Semester",
                "",
                123,
                "AY 2024-2025 First Semester - START"
              ]
            }
        """.trimIndent()
        val parsedRaw = BackupManager.parseFromJson(rawUnsorted).getOrThrow()
        assertEquals(
            listOf(
                "AY 2024-2025 First Semester",
                "AY 2025-2026 Second Semester"
            ),
            parsedRaw.approvedUnderloadSemesters
        )
    }

    @Test
    fun `absent approvedUnderloadSemesters defaults to empty list for backward compatibility`() {
        val legacyBackup = """
            {
              "format": "iskolarz-backup",
              "schemaVersion": 1,
              "grades": []
            }
        """.trimIndent()
        val result = BackupManager.parseFromJson(legacyBackup)
        assertTrue(result.isSuccess)
        assertTrue(result.getOrThrow().approvedUnderloadSemesters.isEmpty())
    }

    @Test
    fun `non-array approvedUnderloadSemesters is rejected cleanly`() {
        val invalidValues = listOf("\"AY 2024-2025 First Semester\"", "{}", "42", "true", "null")
        for (bad in invalidValues) {
            val json = """{"format":"iskolarz-backup","grades":[],"approvedUnderloadSemesters":$bad}"""
            assertTrue("Expected failure for $bad", BackupManager.parseFromJson(json).isFailure)
        }
    }
}
