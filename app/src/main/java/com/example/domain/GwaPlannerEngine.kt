package com.example.domain

data class PlannedCourse(
    val id: Int,
    val name: String,
    val units: Double,
    val targetGrade: Double
)

data class GwaTargetRequirement(
    val honorLabel: String,
    val targetGwa: Double,
    val neededSemestralGwa: Double,
    val status: TargetStatus
)

data class GwaProjection(
    val currentGwa: Double,
    val currentGwaUnits: Double,
    val plannedUnits: Double,
    val projectedGwa: Double,
    val projectedHonor: String,
    val targets: List<GwaTargetRequirement>
)

object GwaPlannerEngine {
    private const val EPS = 1e-9
    private const val BEST_UP_GRADE = 1.00
    private const val MIN_PASSING_UP_GRADE = 3.00

    private val HONOR_TARGETS = listOf(
        "Summa Cum Laude" to AcademicCalculator.SUMMA_MAX_GWA,
        "Magna Cum Laude" to AcademicCalculator.MAGNA_MAX_GWA,
        "Cum Laude" to AcademicCalculator.CUM_LAUDE_MAX_GWA
    )

    fun project(
        currentGwa: Double,
        currentGwaUnits: Double,
        plannedCourses: List<PlannedCourse>
    ): GwaProjection {
        val hasValidCurrent =
            currentGwa.isFinite() && currentGwa >= 0.0 &&
                currentGwaUnits.isFinite() && currentGwaUnits > 0.0
        val safeCurrentUnits = if (hasValidCurrent) currentGwaUnits else 0.0
        val safeCurrentGwa = if (hasValidCurrent) currentGwa else 0.0

        var plannedUnits = 0.0
        var plannedWeighted = 0.0
        for (course in plannedCourses) {
            if (!course.units.isFinite() || course.units <= 0.0 ||
                !course.targetGrade.isFinite() || course.targetGrade < 0.0
            ) {
                continue
            }
            plannedUnits += course.units
            plannedWeighted += course.units * course.targetGrade
        }

        val totalUnits = safeCurrentUnits + plannedUnits
        val projectedGwa = if (totalUnits > 0.0) {
            ((safeCurrentGwa * safeCurrentUnits) + plannedWeighted) / totalUnits
        } else {
            0.0
        }
        val projectedHonor = AcademicCalculator.getLatinHonor(projectedGwa, totalUnits)

        val targets = if (plannedUnits > 0.0) {
            HONOR_TARGETS.map { (honorLabel, targetGwa) ->
                val neededSemGwa = ((targetGwa * totalUnits) - (safeCurrentGwa * safeCurrentUnits)) / plannedUnits
                val status = when {
                    neededSemGwa >= MIN_PASSING_UP_GRADE - EPS -> TargetStatus.SECURED
                    neededSemGwa >= BEST_UP_GRADE - EPS -> TargetStatus.ACHIEVABLE
                    else -> TargetStatus.UNREACHABLE
                }
                GwaTargetRequirement(
                    honorLabel = honorLabel,
                    targetGwa = targetGwa,
                    neededSemestralGwa = neededSemGwa,
                    status = status
                )
            }
        } else {
            emptyList()
        }

        return GwaProjection(
            currentGwa = safeCurrentGwa,
            currentGwaUnits = safeCurrentUnits,
            plannedUnits = plannedUnits,
            projectedGwa = projectedGwa,
            projectedHonor = projectedHonor,
            targets = targets
        )
    }

    fun projectBulk(
        currentGwa: Double,
        currentGwaUnits: Double,
        additionalUnits: Double,
        assumedGrade: Double
    ): GwaProjection {
        val planned = if (
            additionalUnits.isFinite() && additionalUnits > 0.0 &&
            assumedGrade.isFinite() && assumedGrade >= 0.0
        ) {
            listOf(
                PlannedCourse(
                    id = 0,
                    name = "Planned Load",
                    units = additionalUnits,
                    targetGrade = assumedGrade
                )
            )
        } else {
            emptyList()
        }
        return project(currentGwa, currentGwaUnits, planned)
    }
}
