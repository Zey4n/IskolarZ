package com.example.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GwaPlannerEngineTest {

    @Test
    fun `project computes accurate weighted gwa and latin honor including 1_20 summa cutoff`() {
        val magnaCourses = listOf(
            PlannedCourse(1, "CMSC 123", 3.0, 1.00),
            PlannedCourse(2, "CMSC 124", 3.0, 1.25),
            PlannedCourse(3, "Math 101", 4.0, 1.00)
        )
        val magnaProjection = GwaPlannerEngine.project(
            currentGwa = 1.25,
            currentGwaUnits = 30.0,
            plannedCourses = magnaCourses
        )
        // (30 * 1.25 + 3 * 1.00 + 3 * 1.25 + 4 * 1.00) / 40 = 48.25 / 40 = 1.20625
        assertEquals(1.25, magnaProjection.currentGwa, 1e-9)
        assertEquals(30.0, magnaProjection.currentGwaUnits, 1e-9)
        assertEquals(10.0, magnaProjection.plannedUnits, 1e-9)
        assertEquals(48.25 / 40.0, magnaProjection.projectedGwa, 1e-9)
        assertEquals("Magna Cum Laude", magnaProjection.projectedHonor)

        // Exact 1.20 Summa cutoff: (30 * 1.25 + 15 * 1.10) / 45 = 54.0 / 45.0 = 1.20
        val summaProjection = GwaPlannerEngine.project(
            currentGwa = 1.25,
            currentGwaUnits = 30.0,
            plannedCourses = listOf(PlannedCourse(1, "CMSC 125", 15.0, 1.10))
        )
        assertEquals(1.20, summaProjection.projectedGwa, 1e-9)
        assertEquals("Summa Cum Laude", summaProjection.projectedHonor)

        // Just above 1.20 drops to Magna Cum Laude
        val justAboveSumma = GwaPlannerEngine.project(
            currentGwa = 1.2001,
            currentGwaUnits = 100.0,
            plannedCourses = listOf(PlannedCourse(1, "CMSC 126", 10.0, 1.2001))
        )
        assertEquals(1.2001, justAboveSumma.projectedGwa, 1e-9)
        assertEquals("Magna Cum Laude", justAboveSumma.projectedHonor)

        // Cum Laude and non-honor projections
        val cumLaude = GwaPlannerEngine.project(
            currentGwa = 1.75,
            currentGwaUnits = 60.0,
            plannedCourses = listOf(PlannedCourse(1, "CMSC 127", 15.0, 1.75))
        )
        assertEquals(1.75, cumLaude.projectedGwa, 1e-9)
        assertEquals("Cum Laude", cumLaude.projectedHonor)

        val noHonor = GwaPlannerEngine.project(
            currentGwa = 1.80,
            currentGwaUnits = 60.0,
            plannedCourses = listOf(PlannedCourse(1, "CMSC 128", 15.0, 2.00))
        )
        assertEquals(1.84, noHonor.projectedGwa, 1e-9)
        assertEquals("", noHonor.projectedHonor)
    }

    @Test
    fun `inverted UP target solver classifies SECURED ACHIEVABLE and UNREACHABLE statuses`() {
        val projection = GwaPlannerEngine.project(
            currentGwa = 1.25,
            currentGwaUnits = 100.0,
            plannedCourses = listOf(PlannedCourse(1, "Semester Load", 15.0, 1.25))
        )
        assertEquals(3, projection.targets.size)

        val byLabel = projection.targets.associateBy { it.honorLabel }
        val summa = byLabel.getValue("Summa Cum Laude")
        val magna = byLabel.getValue("Magna Cum Laude")
        val cumLaude = byLabel.getValue("Cum Laude")

        // Summa (1.20): (1.20 * 115 - 125) / 15 = 13 / 15 = 0.8666... < 1.00
        assertEquals(1.20, summa.targetGwa, 1e-9)
        assertEquals(13.0 / 15.0, summa.neededSemestralGwa, 1e-9)
        assertEquals(TargetStatus.UNREACHABLE, summa.status)

        // Magna (1.45): (1.45 * 115 - 125) / 15 = 41.75 / 15 = 2.7833...
        assertEquals(1.45, magna.targetGwa, 1e-9)
        assertEquals(41.75 / 15.0, magna.neededSemestralGwa, 1e-9)
        assertEquals(TargetStatus.ACHIEVABLE, magna.status)

        // Cum Laude (1.75): (1.75 * 115 - 125) / 15 = 76.25 / 15 = 5.0833... >= 3.00
        assertEquals(1.75, cumLaude.targetGwa, 1e-9)
        assertEquals(76.25 / 15.0, cumLaude.neededSemestralGwa, 1e-9)
        assertEquals(TargetStatus.SECURED, cumLaude.status)
    }

    @Test
    fun `inverted UP target solver handles exact 1_00 and 3_00 boundaries`() {
        // Exact 3.00 boundary for Cum Laude (1.75): (1.75 * 90 - 1.50 * 75) / 15 = 3.00 -> SECURED
        val securedBoundary = GwaPlannerEngine.project(
            currentGwa = 1.50,
            currentGwaUnits = 75.0,
            plannedCourses = listOf(PlannedCourse(1, "Load", 15.0, 1.50))
        ).targets.associateBy { it.honorLabel }.getValue("Cum Laude")
        assertEquals(3.00, securedBoundary.neededSemestralGwa, 1e-9)
        assertEquals(TargetStatus.SECURED, securedBoundary.status)

        // Just below 3.00 -> ACHIEVABLE: (1.75 * 90 - 1.51 * 75) / 15 = 2.95
        val belowSecured = GwaPlannerEngine.project(
            currentGwa = 1.51,
            currentGwaUnits = 75.0,
            plannedCourses = listOf(PlannedCourse(1, "Load", 15.0, 1.50))
        ).targets.associateBy { it.honorLabel }.getValue("Cum Laude")
        assertEquals(2.95, belowSecured.neededSemestralGwa, 1e-9)
        assertEquals(TargetStatus.ACHIEVABLE, belowSecured.status)

        // Exact 1.00 boundary for Summa (1.20): (1.20 * 75 - 1.25 * 60) / 15 = 1.00 -> ACHIEVABLE
        val achievableBoundary = GwaPlannerEngine.project(
            currentGwa = 1.25,
            currentGwaUnits = 60.0,
            plannedCourses = listOf(PlannedCourse(1, "Load", 15.0, 1.25))
        ).targets.associateBy { it.honorLabel }.getValue("Summa Cum Laude")
        assertEquals(1.00, achievableBoundary.neededSemestralGwa, 1e-9)
        assertEquals(TargetStatus.ACHIEVABLE, achievableBoundary.status)

        // Just below 1.00 -> UNREACHABLE: (1.20 * 75 - 1.26 * 60) / 15 = 0.96
        val belowAchievable = GwaPlannerEngine.project(
            currentGwa = 1.26,
            currentGwaUnits = 60.0,
            plannedCourses = listOf(PlannedCourse(1, "Load", 15.0, 1.25))
        ).targets.associateBy { it.honorLabel }.getValue("Summa Cum Laude")
        assertEquals(0.96, belowAchievable.neededSemestralGwa, 1e-9)
        assertEquals(TargetStatus.UNREACHABLE, belowAchievable.status)
    }

    @Test
    fun `projectBulk matches project output`() {
        val bulk = GwaPlannerEngine.projectBulk(
            currentGwa = 1.42,
            currentGwaUnits = 60.0,
            additionalUnits = 15.0,
            assumedGrade = 1.25
        )
        val explicit = GwaPlannerEngine.project(
            currentGwa = 1.42,
            currentGwaUnits = 60.0,
            plannedCourses = listOf(
                PlannedCourse(id = 0, name = "Planned Load", units = 15.0, targetGrade = 1.25)
            )
        )

        assertEquals(explicit.currentGwa, bulk.currentGwa, 1e-9)
        assertEquals(explicit.currentGwaUnits, bulk.currentGwaUnits, 1e-9)
        assertEquals(explicit.plannedUnits, bulk.plannedUnits, 1e-9)
        assertEquals(explicit.projectedGwa, bulk.projectedGwa, 1e-9)
        assertEquals(explicit.projectedHonor, bulk.projectedHonor)
        assertEquals(explicit.targets.size, bulk.targets.size)
        for (i in explicit.targets.indices) {
            assertEquals(explicit.targets[i].honorLabel, bulk.targets[i].honorLabel)
            assertEquals(explicit.targets[i].targetGwa, bulk.targets[i].targetGwa, 1e-9)
            assertEquals(explicit.targets[i].neededSemestralGwa, bulk.targets[i].neededSemestralGwa, 1e-9)
            assertEquals(explicit.targets[i].status, bulk.targets[i].status)
        }
    }

    @Test
    fun `edge cases handle empty planned list zero current units and invalid numeric inputs`() {
        // Empty planned list returns empty targets and keeps current GWA
        val emptyPlan = GwaPlannerEngine.project(
            currentGwa = 1.35,
            currentGwaUnits = 45.0,
            plannedCourses = emptyList()
        )
        assertEquals(0.0, emptyPlan.plannedUnits, 1e-9)
        assertEquals(1.35, emptyPlan.projectedGwa, 1e-9)
        assertEquals("Magna Cum Laude", emptyPlan.projectedHonor)
        assertTrue(emptyPlan.targets.isEmpty())

        // Zero current units with valid planned courses projects strictly from planned load
        val zeroCurrentWithPlan = GwaPlannerEngine.project(
            currentGwa = 1.90,
            currentGwaUnits = 0.0,
            plannedCourses = listOf(
                PlannedCourse(1, "CMSC 11", 3.0, 1.00),
                PlannedCourse(2, "Math 83", 5.0, 1.50)
            )
        )
        assertEquals(0.0, zeroCurrentWithPlan.currentGwa, 1e-9)
        assertEquals(0.0, zeroCurrentWithPlan.currentGwaUnits, 1e-9)
        assertEquals(8.0, zeroCurrentWithPlan.plannedUnits, 1e-9)
        assertEquals(10.5 / 8.0, zeroCurrentWithPlan.projectedGwa, 1e-9)
        assertEquals("Magna Cum Laude", zeroCurrentWithPlan.projectedHonor)
        assertEquals(3, zeroCurrentWithPlan.targets.size)
        zeroCurrentWithPlan.targets.forEach { target ->
            assertEquals(target.targetGwa, target.neededSemestralGwa, 1e-9)
            assertEquals(TargetStatus.ACHIEVABLE, target.status)
        }

        // Zero current units and empty plan
        val completelyEmpty = GwaPlannerEngine.project(1.20, 0.0, emptyList())
        assertEquals(0.0, completelyEmpty.projectedGwa, 1e-9)
        assertEquals("", completelyEmpty.projectedHonor)
        assertTrue(completelyEmpty.targets.isEmpty())

        // Negative / NaN / Infinity inputs are safely ignored
        val mixedInvalidCourses = listOf(
            PlannedCourse(1, "Neg Units", -3.0, 1.00),
            PlannedCourse(2, "Zero Units", 0.0, 1.00),
            PlannedCourse(3, "NaN Units", Double.NaN, 1.00),
            PlannedCourse(4, "Inf Units", Double.POSITIVE_INFINITY, 1.00),
            PlannedCourse(5, "Neg Grade", 3.0, -1.00),
            PlannedCourse(6, "NaN Grade", 3.0, Double.NaN),
            PlannedCourse(7, "PosInf Grade", 3.0, Double.POSITIVE_INFINITY),
            PlannedCourse(8, "NegInf Grade", 3.0, Double.NEGATIVE_INFINITY),
            PlannedCourse(9, "Valid", 6.0, 1.25)
        )
        val filtered = GwaPlannerEngine.project(
            currentGwa = 1.50,
            currentGwaUnits = 30.0,
            plannedCourses = mixedInvalidCourses
        )
        assertEquals(6.0, filtered.plannedUnits, 1e-9)
        assertEquals((30.0 * 1.50 + 6.0 * 1.25) / 36.0, filtered.projectedGwa, 1e-9)

        // Invalid current GWA or current units safely fall back to zero current state
        val invalidCurrentGwa = GwaPlannerEngine.project(Double.NaN, 30.0, listOf(PlannedCourse(1, "Valid", 3.0, 1.50)))
        assertEquals(0.0, invalidCurrentGwa.currentGwa, 1e-9)
        assertEquals(0.0, invalidCurrentGwa.currentGwaUnits, 1e-9)
        assertEquals(1.50, invalidCurrentGwa.projectedGwa, 1e-9)

        val invalidCurrentNeg = GwaPlannerEngine.project(-1.2, 30.0, listOf(PlannedCourse(1, "Valid", 3.0, 1.25)))
        assertEquals(0.0, invalidCurrentNeg.currentGwa, 1e-9)
        assertEquals(0.0, invalidCurrentNeg.currentGwaUnits, 1e-9)
        assertEquals(1.25, invalidCurrentNeg.projectedGwa, 1e-9)

        val invalidCurrentUnitsInf = GwaPlannerEngine.project(1.25, Double.POSITIVE_INFINITY, listOf(PlannedCourse(1, "Valid", 3.0, 1.75)))
        assertEquals(0.0, invalidCurrentUnitsInf.currentGwa, 1e-9)
        assertEquals(0.0, invalidCurrentUnitsInf.currentGwaUnits, 1e-9)
        assertEquals(1.75, invalidCurrentUnitsInf.projectedGwa, 1e-9)

        // projectBulk with invalid inputs returns empty targets matching project(..., emptyList())
        val bulkInvalidUnits = GwaPlannerEngine.projectBulk(1.30, 30.0, -5.0, 1.25)
        assertEquals(0.0, bulkInvalidUnits.plannedUnits, 1e-9)
        assertEquals(1.30, bulkInvalidUnits.projectedGwa, 1e-9)
        assertTrue(bulkInvalidUnits.targets.isEmpty())

        val bulkNaNGrade = GwaPlannerEngine.projectBulk(1.30, 30.0, 15.0, Double.NaN)
        assertEquals(0.0, bulkNaNGrade.plannedUnits, 1e-9)
        assertTrue(bulkNaNGrade.targets.isEmpty())

        val bulkInfUnits = GwaPlannerEngine.projectBulk(1.30, 30.0, Double.POSITIVE_INFINITY, 1.25)
        assertEquals(0.0, bulkInfUnits.plannedUnits, 1e-9)
        assertTrue(bulkInfUnits.targets.isEmpty())
    }
}
