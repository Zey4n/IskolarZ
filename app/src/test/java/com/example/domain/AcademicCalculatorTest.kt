package com.example.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AcademicCalculatorTest {

    @Test
    fun `latin honors uses UP 1_20 summa cutoff`() {
        assertEquals("Summa Cum Laude", AcademicCalculator.getLatinHonor(1.00, 120.0))
        assertEquals("Summa Cum Laude", AcademicCalculator.getLatinHonor(1.2000, 120.0))
        assertEquals("Magna Cum Laude", AcademicCalculator.getLatinHonor(1.2001, 120.0))
        assertEquals("Magna Cum Laude", AcademicCalculator.getLatinHonor(1.25, 120.0))
        assertEquals("Magna Cum Laude", AcademicCalculator.getLatinHonor(1.45, 120.0))
        assertEquals("Cum Laude", AcademicCalculator.getLatinHonor(1.4501, 120.0))
        assertEquals("Cum Laude", AcademicCalculator.getLatinHonor(1.75, 120.0))
        assertEquals("", AcademicCalculator.getLatinHonor(1.7501, 120.0))
        assertEquals("", AcademicCalculator.getLatinHonor(1.10, 0.0))
        assertEquals("", AcademicCalculator.getLatinHonor(0.0, 120.0))
    }

    @Test
    fun `grade classifiers handle pending 4_00 INC DRP P and 5_00 accurately`() {
        assertTrue(AcademicCalculator.isPassedGrade("1.00"))
        assertTrue(AcademicCalculator.isPassedGrade("3.00"))
        assertTrue(AcademicCalculator.isPassedGrade("P"))
        assertTrue(AcademicCalculator.isPassedGrade("S"))
        assertFalse(AcademicCalculator.isPassedGrade("4.00"))
        assertFalse(AcademicCalculator.isPassedGrade("5.00"))
        assertFalse(AcademicCalculator.isPassedGrade("INC"))
        assertFalse(AcademicCalculator.isPassedGrade("DRP"))

        assertTrue(AcademicCalculator.isPendingGrade("4.00"))
        assertTrue(AcademicCalculator.isPendingGrade("4.0"))
        assertTrue(AcademicCalculator.isPendingGrade("INC"))
        assertFalse(AcademicCalculator.isPendingGrade("5.00"))

        assertTrue(AcademicCalculator.isFailedGrade("5.00"))
        assertTrue(AcademicCalculator.isFailedGrade("5.0"))
        assertFalse(AcademicCalculator.isFailedGrade("4.00"))

        assertTrue(AcademicCalculator.isGwaIncludedGrade("1.00"))
        assertTrue(AcademicCalculator.isGwaIncludedGrade("3.00"))
        assertTrue(AcademicCalculator.isGwaIncludedGrade("5.00"))
        assertFalse(AcademicCalculator.isGwaIncludedGrade("4.00"))
        assertFalse(AcademicCalculator.isGwaIncludedGrade("INC"))
        assertFalse(AcademicCalculator.isGwaIncludedGrade("DRP"))
        assertFalse(AcademicCalculator.isGwaIncludedGrade("P"))
    }

    @Test
    fun `computeGwaStats excludes pending 4_00 INC DRP P and counts PE and NSTP`() {
        val grades = listOf(
            GradeEntry(1, "CMSC 11", "Intro to CS", 3.0, "1.00", "AY 2024-2025 First Semester", false),
            GradeEntry(2, "Math 83", "Analysis I", 5.0, "2.00", "AY 2024-2025 First Semester", false),
            GradeEntry(3, "CMSC 21", "Prog Fund", 3.0, "5.00", "AY 2024-2025 Second Semester", false),
            GradeEntry(4, "Physics 71", "Elem Physics", 4.0, "4.00", "AY 2024-2025 Second Semester", false),
            GradeEntry(5, "Chem 32", "Biomolecules", 3.0, "INC", "AY 2024-2025 Second Semester", false),
            GradeEntry(6, "Kas 1", "Kasaysayan", 3.0, "DRP", "AY 2024-2025 Second Semester", false, isGE = true),
            GradeEntry(7, "Wika 1", "Wika", 3.0, "P", "AY 2024-2025 Second Semester", false, isGE = true),
            GradeEntry(8, "PE 1", "PE 1", 2.0, "1.00", "AY 2024-2025 First Semester", true),
            GradeEntry(9, "PE 2", "PE 2", 2.0, "DRP", "AY 2024-2025 Second Semester", true),
            GradeEntry(10, "NSTP 1", "CWTS 1", 3.0, "P", "AY 2024-2025 First Semester", true)
        )

        val stats = AcademicCalculator.computeGwaStats(grades)
        // Weighted: (1.00*3 + 2.00*5 + 5.00*3) / (3 + 5 + 3) = 28 / 11
        assertEquals(11.0, stats.totalAcademicUnitsForGwa, 1e-9)
        assertEquals(28.0 / 11.0, stats.overallGwa, 1e-9)
        // Earned: CMSC 11 (3) + Math 83 (5) + Wika 1 (3) = 11
        assertEquals(11.0, stats.academicUnitsEarned, 1e-9)
        assertEquals(3.0, stats.failedUnits, 1e-9)
        assertEquals(7.0, stats.pendingUnits, 1e-9) // Physics 71 (4) + Chem 32 (3)
        assertEquals(147.0, stats.remainingUnits, 1e-9)
        assertEquals(1, stats.peCompletedCount)
        assertEquals(2.0, stats.peUnitsEarned, 1e-9)
        assertEquals(1, stats.nstpCompletedCount)
        assertEquals(3.0, stats.nstpUnitsEarned, 1e-9)
    }

    @Test
    fun `semester sorting places midyear after second semester`() {
        val raw = listOf(
            "AY 2024-2025 Midyear",
            "AY 2024-2025 Second Semester",
            "AY 2025-2026 First Semester",
            "AY 2024-2025 First Semester",
            "Credited Units"
        )
        val sorted = AcademicCalculator.sortSemestersChronologically(raw)
        assertEquals(
            listOf(
                "Credited Units",
                "AY 2024-2025 First Semester",
                "AY 2024-2025 Second Semester",
                "AY 2024-2025 Midyear",
                "AY 2025-2026 First Semester"
            ),
            sorted
        )
    }

    @Test
    fun `sortSemestersNewestFirst puts latest sem on top and credited units last`() {
        val raw = listOf(
            "AY 2025-2026 First Semester",
            "AY 2025-2026 Midyear",
            "AY 2025-2026 Second Semester",
            "AY 2026-2027 First Semester",
            "Credited Units"
        )
        assertEquals(
            listOf(
                "AY 2026-2027 First Semester",
                "AY 2025-2026 Midyear",
                "AY 2025-2026 Second Semester",
                "AY 2025-2026 First Semester",
                "Credited Units"
            ),
            AcademicCalculator.sortSemestersNewestFirst(raw)
        )
    }

    @Test
    fun `computeSemesterSummary sorts course numbers naturally and keeps Math 10 with GEs`() {
        val sem = "AY 2025-2026 First Semester"
        val grades = listOf(
            GradeEntry(1, "Ethics 1", "Ethics", 3.0, "DRP", sem, false, isGE = true),
            GradeEntry(2, "Math 101", "Stat", 3.0, "1.75", sem, false),
            GradeEntry(3, "Math 83", "Calc 1", 5.0, "1.00", sem, false),
            GradeEntry(4, "Math 10", "Math Culture", 3.0, "1.50", sem, false, isGE = true),
            GradeEntry(5, "CMSC 123", "Data Struct", 3.0, "1.25", sem, false),
            GradeEntry(6, "CMSC 21", "Prog Fund", 3.0, "1.00", sem, false),
            GradeEntry(7, "Comm 10", "Comm", 3.0, "1.25", sem, false, isGE = true)
        )
        val summary = AcademicCalculator.computeSemesterSummary(grades, sem)
        assertEquals(
            listOf("CMSC 21", "CMSC 123", "Math 83", "Math 101", "Comm 10", "Ethics 1", "Math 10"),
            summary.sortedGrades.map { it.courseCode }
        )
    }

    @Test
    fun `computeSemesterSummary excludes non-numeric and pending grades and blocks standing`() {
        val sem = "AY 2024-2025 First Semester"
        val grades = listOf(
            GradeEntry(1, "CMSC 11", "Intro", 3.0, "1.25", sem, false),
            GradeEntry(2, "Wika 1", "Wika", 3.0, "P", sem, false, isGE = true),
            GradeEntry(3, "Math 83", "Calc", 5.0, "INC", sem, false)
        )
        val summary = AcademicCalculator.computeSemesterSummary(grades, sem)
        assertEquals(3.0, summary.gwaUnits, 1e-9)
        assertEquals(1.25, summary.semGwa, 1e-9)
        assertEquals(11.0, summary.academicUnitsTaken, 1e-9)
        assertTrue(summary.hasPendingOrFailed)
        assertEquals("", summary.standing)
        assertEquals("Pending / Failed Subject", summary.standingNote)
    }

    @Test
    fun `semestral standing enforces official UP US and CS rules without Honor Roll`() {
        val sem = "AY 2025-2026 First Semester"
        // Official cutoffs with >= 15 academic units and no pending/failed grades
        assertEquals("University Scholar", AcademicCalculator.getSemestralStanding(1.45, sem, 15.0, false))
        assertEquals("College Scholar", AcademicCalculator.getSemestralStanding(1.4501, sem, 15.0, false))
        assertEquals("College Scholar", AcademicCalculator.getSemestralStanding(1.75, sem, 15.0, false))
        // No official "Honor Roll" between 1.75 and 2.00
        assertEquals("", AcademicCalculator.getSemestralStanding(1.7501, sem, 15.0, false))
        assertEquals("", AcademicCalculator.getSemestralStanding(2.00, sem, 15.0, false))

        // Qualifying GWA with 15u enrolled minus 3u DRP = 12u -> ineligible
        val drpGrades = listOf(
            GradeEntry(1, "CMSC 11", "A", 3.0, "1.00", sem, false),
            GradeEntry(2, "CMSC 21", "B", 3.0, "1.00", sem, false),
            GradeEntry(3, "CMSC 55", "C", 3.0, "1.25", sem, false),
            GradeEntry(4, "Math 101", "D", 3.0, "1.25", sem, false),
            GradeEntry(5, "Kas 1", "E", 3.0, "DRP", sem, false, isGE = true)
        )
        val drpSummary = AcademicCalculator.computeSemesterSummary(drpGrades, sem)
        assertEquals(12.0, drpSummary.academicUnitsTaken, 1e-9)
        assertEquals("", drpSummary.standing)
        assertEquals("Needs ≥15u for US/CS", drpSummary.standingNote)

        // 15 academic units with 1.00 GWA, but 5.00 in PE -> ineligible
        val peFailGrades = listOf(
            GradeEntry(1, "CMSC 11", "A", 3.0, "1.00", sem, false),
            GradeEntry(2, "CMSC 21", "B", 3.0, "1.00", sem, false),
            GradeEntry(3, "CMSC 55", "C", 3.0, "1.00", sem, false),
            GradeEntry(4, "Math 101", "D", 3.0, "1.00", sem, false),
            GradeEntry(5, "Kas 1", "E", 3.0, "1.00", sem, false, isGE = true),
            GradeEntry(6, "PE 1", "PE", 2.0, "5.00", sem, true)
        )
        val peFailSummary = AcademicCalculator.computeSemesterSummary(peFailGrades, sem)
        assertEquals(15.0, peFailSummary.academicUnitsTaken, 1e-9)
        assertTrue(peFailSummary.hasPendingOrFailed)
        assertEquals("", peFailSummary.standing)
        assertEquals("Pending / Failed Subject", peFailSummary.standingNote)

        // Midyear term is never eligible for US/CS
        val midyearSummary = AcademicCalculator.computeSemesterSummary(
            listOf(GradeEntry(1, "CMSC 190", "Practicum", 3.0, "1.00", "AY 2025-2026 Midyear", false)),
            "AY 2025-2026 Midyear"
        )
        assertEquals("", midyearSummary.standing)
        assertEquals("Non-Regular Term", midyearSummary.standingNote)
    }

    @Test
    fun `computeGwaStats flags underloaded regular semesters and ignores midyear and credited`() {
        val grades = listOf(
            GradeEntry(1, "Wika 1", "Wika", 3.0, "1.25", "Credited Units", false, isGE = true),
            GradeEntry(2, "CMSC 11", "Intro", 3.0, "1.25", "AY 2024-2025 First Semester", false),
            GradeEntry(3, "Math 83", "Calc 1", 5.0, "1.50", "AY 2024-2025 First Semester", false),
            GradeEntry(4, "Math 101", "Stat", 3.0, "1.25", "AY 2024-2025 First Semester", false),
            GradeEntry(5, "Kas 1", "Kas", 3.0, "1.00", "AY 2024-2025 First Semester", false, isGE = true),
            GradeEntry(6, "Comm 10", "Comm", 3.0, "1.00", "AY 2024-2025 First Semester", false, isGE = true), // 17u
            GradeEntry(7, "CMSC 21", "Prog", 3.0, "1.50", "AY 2024-2025 Second Semester", false), // 3u -> underloaded
            GradeEntry(8, "PE 1", "PE 1", 2.0, "1.00", "AY 2024-2025 Second Semester", true),
            GradeEntry(9, "GE 7", "GE 7", 3.0, "1.25", "AY 2024-2025 Midyear", false, isGE = true)
        )
        val stats = AcademicCalculator.computeGwaStats(grades)
        assertEquals(listOf("AY 2024-2025 Second Semester"), stats.underloadedSemesters)
    }

    @Test
    fun `failing 5_00 in 15u load is not underloaded and START suffix does not split terms`() {
        val sem = "AY 2025-2026 First Semester"
        val grades = listOf(
            GradeEntry(1, "CMSC 11", "A", 3.0, "1.00", "$sem - START", false),
            GradeEntry(2, "CMSC 21", "B", 3.0, "1.00", sem, false),
            GradeEntry(3, "CMSC 55", "C", 3.0, "1.25", sem, false),
            GradeEntry(4, "Math 101", "D", 3.0, "1.25", sem, false),
            GradeEntry(5, "Kas 1", "E", 3.0, "5.00", sem, false, isGE = true)
        )
        val stats = AcademicCalculator.computeGwaStats(grades)
        assertTrue(stats.underloadedSemesters.isEmpty())
        val summary = AcademicCalculator.computeSemesterSummary(grades, sem)
        assertEquals(15.0, summary.academicUnitsTaken, 1e-9)
        assertTrue(summary.hasPendingOrFailed)
        assertEquals("", summary.standing)
        assertEquals("", AcademicCalculator.getLatinHonor(Double.NaN, 100.0))
        assertEquals("", AcademicCalculator.getLatinHonor(0.99, 100.0))
    }

    @Test
    fun `getAvailableSemesters honors maxYearEnd extension`() {
        val semesters = AcademicCalculator.getAvailableSemesters(
            startYearAndSem = "AY 2024-2025 First Semester",
            grades = emptyList(),
            maxYearEnd = 2032
        )
        assertEquals("Credited Units", semesters.first())
        assertTrue(semesters.contains("AY 2024-2025 First Semester - START"))
        assertTrue(semesters.contains("AY 2032-2033 Midyear"))
    }

    @Test
    fun `approved underload semester clears underloadedSemesters and sets standingNote`() {
        val approvedSem = "AY 2024-2025 First Semester"
        val unapprovedSem = "AY 2024-2025 Second Semester"
        val grades = listOf(
            GradeEntry(1, "CMSC 11", "Intro", 3.0, "1.00", "$approvedSem - START", false),
            GradeEntry(2, "CMSC 21", "Prog", 3.0, "1.25", approvedSem, false),
            GradeEntry(3, "Math 101", "Stat", 3.0, "1.25", approvedSem, false),
            GradeEntry(4, "Kas 1", "Kas", 3.0, "1.00", approvedSem, false, isGE = true), // 12u approved
            GradeEntry(5, "CMSC 55", "Discrete", 3.0, "1.25", unapprovedSem, false),
            GradeEntry(6, "Comm 10", "Comm", 3.0, "1.25", unapprovedSem, false, isGE = true) // 6u unapproved
        )

        // Without approval both regular semesters are flagged underloaded
        val statsUnapproved = AcademicCalculator.computeGwaStats(grades)
        assertEquals(listOf(approvedSem, unapprovedSem), statsUnapproved.underloadedSemesters)

        // Approving with " - START" suffix normalizes and clears only the approved semester
        val statsApproved = AcademicCalculator.computeGwaStats(
            grades = grades,
            approvedUnderloadSemesters = setOf("$approvedSem - START")
        )
        assertEquals(listOf(unapprovedSem), statsApproved.underloadedSemesters)

        // Semester summary reports "Approved Underload" when approved, and "Needs ≥15u for US/CS" otherwise
        val summaryUnapproved = AcademicCalculator.computeSemesterSummary(grades, approvedSem)
        assertEquals("", summaryUnapproved.standing)
        assertEquals("Needs ≥15u for US/CS", summaryUnapproved.standingNote)

        val summaryApproved = AcademicCalculator.computeSemesterSummary(
            grades = grades,
            semesterName = approvedSem,
            approvedUnderloadSemesters = setOf("$approvedSem - START")
        )
        assertEquals("", summaryApproved.standing)
        assertEquals("Approved Underload", summaryApproved.standingNote)
    }

    @Test
    fun `computeSemesterTrend returns chronological short labels and excludes credited and drp-only terms`() {
        val grades = listOf(
            // Excluded: Credited Units
            GradeEntry(1, "Wika 1", "Wika", 3.0, "1.25", "Credited Units", false, isGE = true),
            // Included (unsorted): AY 2024-2025 Midyear -> 24-25 MY
            GradeEntry(2, "Ethics 1", "Ethics", 3.0, "1.50", "AY 2024-2025 Midyear", false, isGE = true),
            // Excluded: DRP-only term
            GradeEntry(3, "CMSC 123", "Data Struct", 3.0, "DRP", "AY 2025-2026 First Semester", false),
            // Included (unsorted): AY 2024-2025 Second Semester -> 24-25 S2 (includes 5.00, ignores DRP and PE)
            GradeEntry(4, "CMSC 21", "Prog", 3.0, "1.00", "AY 2024-2025 Second Semester", false),
            GradeEntry(5, "Math 83", "Calc 1", 3.0, "5.00", "AY 2024-2025 Second Semester", false),
            GradeEntry(6, "Kas 1", "Kas", 3.0, "DRP", "AY 2024-2025 Second Semester", false, isGE = true),
            GradeEntry(7, "PE 2", "PE 2", 2.0, "1.00", "AY 2024-2025 Second Semester", true),
            // Included (unsorted): AY 2024-2025 First Semester - START -> 24-25 S1
            GradeEntry(8, "CMSC 11", "Intro", 3.0, "1.25", "AY 2024-2025 First Semester - START", false),
            GradeEntry(9, "Math 101", "Stat", 3.0, "1.75", "AY 2024-2025 First Semester", false),
            GradeEntry(10, "PE 1", "PE 1", 2.0, "1.00", "AY 2024-2025 First Semester", true),
            // Excluded: P/INC-only term (no GWA-included grades)
            GradeEntry(11, "CMSC 190", "Practicum", 3.0, "P", "AY 2025-2026 Second Semester", false),
            GradeEntry(12, "CMSC 199", "Thesis", 3.0, "INC", "AY 2025-2026 Second Semester", false)
        )

        val trend = AcademicCalculator.computeSemesterTrend(grades)
        assertEquals(3, trend.size)

        assertEquals("AY 2024-2025 First Semester", trend[0].semesterName)
        assertEquals("24-25 S1", trend[0].shortLabel)
        assertEquals(6.0, trend[0].gwaUnits, 1e-9)
        assertEquals(1.50, trend[0].gwa, 1e-9)

        assertEquals("AY 2024-2025 Second Semester", trend[1].semesterName)
        assertEquals("24-25 S2", trend[1].shortLabel)
        assertEquals(6.0, trend[1].gwaUnits, 1e-9)
        assertEquals(3.00, trend[1].gwa, 1e-9)

        assertEquals("AY 2024-2025 Midyear", trend[2].semesterName)
        assertEquals("24-25 MY", trend[2].shortLabel)
        assertEquals(3.0, trend[2].gwaUnits, 1e-9)
        assertEquals(1.50, trend[2].gwa, 1e-9)
    }
}
