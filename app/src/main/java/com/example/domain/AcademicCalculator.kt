package com.example.domain

import kotlin.math.abs

/**
 * Pure-Kotlin grade entry decoupled from Room entities so all academic math can be tested directly.
 */
data class GradeEntry(
    val id: Int = 0,
    val courseCode: String,
    val courseName: String,
    val units: Double,
    val grade: String,
    val academicYear: String,
    val isPEorNSTP: Boolean,
    val isGE: Boolean = false,
    val timestamp: Long = 0L
)

data class GwaStats(
    val overallGwa: Double = 0.0,
    val totalAcademicUnitsForGwa: Double = 0.0,
    val academicUnitsEarned: Double = 0.0,
    val failedUnits: Double = 0.0,
    val pendingUnits: Double = 0.0,
    val remainingUnits: Double = AcademicCalculator.TOTAL_ACADEMIC_UNITS_REQUIRED,
    val peCompletedCount: Int = 0,
    val peUnitsEarned: Double = 0.0,
    val nstpCompletedCount: Int = 0,
    val nstpUnitsEarned: Double = 0.0,
    val underloadedSemesters: List<String> = emptyList()
)

data class SemesterSummary(
    val semesterName: String,
    val sortedGrades: List<GradeEntry>,
    val semGwa: Double,
    val gwaUnits: Double,
    val academicUnitsTaken: Double,
    val peNstpUnits: Double,
    val hasPendingOrFailed: Boolean,
    val standing: String,
    val standingNote: String = ""
)

data class SemesterTrendPoint(
    val semesterName: String,
    val shortLabel: String,
    val gwa: Double,
    val gwaUnits: Double
)

object AcademicCalculator {
    const val TOTAL_ACADEMIC_UNITS_REQUIRED = 158.0
    const val REQUIRED_PE_COUNT = 4
    const val REQUIRED_NSTP_COUNT = 2
    const val MIN_REGULAR_LOAD_UNITS = 15.0
    const val SUMMA_MAX_GWA = 1.20
    const val MAGNA_MAX_GWA = 1.45
    const val CUM_LAUDE_MAX_GWA = 1.75
    const val UNIVERSITY_SCHOLAR_MAX_GWA = 1.45
    const val COLLEGE_SCHOLAR_MAX_GWA = 1.75

    private const val EPS = 1e-9
    private const val MAX_YEAR_SPAN = 50
    private val AY_REGEX = Regex("""^AY (\d{4})-(\d{4})\b""")

    val VALID_GRADES = listOf(
        "1.00", "1.25", "1.50", "1.75",
        "2.00", "2.25", "2.50", "2.75",
        "3.00", "4.00", "5.00",
        "INC", "DRP", "P"
    )

    private val PASSED_TEXT_GRADES = setOf("P", "S", "PASSED", "SATISFACTORY")
    private val FAILED_TEXT_GRADES = setOf("U", "UNSATISFACTORY", "FAIL", "FAILED")

    private fun normalizeGrade(grade: String): String = grade.trim().uppercase()

    fun cleanSemesterName(semStr: String): String =
        semStr.replace(" - START", "").trim()

    fun isRegularSemester(semesterName: String): Boolean =
        semesterName.contains("First Semester") || semesterName.contains("Second Semester")

    fun isDroppedGrade(grade: String): Boolean = normalizeGrade(grade) == "DRP"

    fun isPendingGrade(grade: String): Boolean {
        val norm = normalizeGrade(grade)
        if (norm == "INC") return true
        val numeric = norm.toDoubleOrNull() ?: return false
        return abs(numeric - 4.0) < EPS
    }

    fun isFailedGrade(grade: String): Boolean {
        val norm = normalizeGrade(grade)
        if (norm in FAILED_TEXT_GRADES) return true
        val numeric = norm.toDoubleOrNull() ?: return false
        return abs(numeric - 5.0) < EPS
    }

    fun isPassedGrade(grade: String): Boolean {
        val norm = normalizeGrade(grade)
        if (norm.isEmpty() || norm == "DRP" || norm == "INC" || norm in FAILED_TEXT_GRADES) return false
        if (norm in PASSED_TEXT_GRADES) return true
        val numeric = norm.toDoubleOrNull() ?: return false
        return numeric >= 1.0 - EPS && numeric <= 3.0 + EPS
    }

    /**
     * Only finalized UP numeric grades 1.00..3.00 and 5.00 count in GWA.
     * Pending grades (4.00, INC), DRP, and non-numeric Pass/Satisfactory grades are excluded.
     */
    fun isGwaIncludedGrade(grade: String): Boolean {
        val numeric = normalizeGrade(grade).toDoubleOrNull() ?: return false
        val isPassingNumeric = numeric >= 1.0 - EPS && numeric <= 3.0 + EPS
        val isFailingNumeric = abs(numeric - 5.0) < EPS
        return isPassingNumeric || isFailingNumeric
    }

    private enum class GradeKind { PASS_NUMERIC, FAIL_NUMERIC, PASS_NON_NUMERIC, FAIL_NON_NUMERIC, PENDING_NUMERIC, PENDING_INC, DROPPED, UNKNOWN }

    private fun classifyGrade(raw: String): Pair<GradeKind, Double?> {
        val norm = normalizeGrade(raw)
        if (norm.isEmpty()) return GradeKind.UNKNOWN to null
        if (norm == "DRP") return GradeKind.DROPPED to null
        if (norm == "INC") return GradeKind.PENDING_INC to null
        if (norm in PASSED_TEXT_GRADES) return GradeKind.PASS_NON_NUMERIC to null
        if (norm in FAILED_TEXT_GRADES) return GradeKind.FAIL_NON_NUMERIC to null
        val numeric = norm.toDoubleOrNull() ?: return GradeKind.UNKNOWN to null
        if (!numeric.isFinite()) return GradeKind.UNKNOWN to null
        return when {
            numeric >= 1.0 - EPS && numeric <= 3.0 + EPS -> GradeKind.PASS_NUMERIC to numeric
            abs(numeric - 4.0) < EPS -> GradeKind.PENDING_NUMERIC to numeric
            abs(numeric - 5.0) < EPS -> GradeKind.FAIL_NUMERIC to numeric
            else -> GradeKind.UNKNOWN to null
        }
    }

    fun computeGwaStats(
        grades: List<GradeEntry>,
        approvedUnderloadSemesters: Set<String> = emptySet()
    ): GwaStats {
        val cleanedApproved = approvedUnderloadSemesters.map { cleanSemesterName(it) }.toSet()
        var totalWeightedGrades = 0.0
        var totalAcademicUnitsForGwa = 0.0
        var academicUnitsEarned = 0.0
        var failedAcademicUnits = 0.0
        var pendingAcademicUnits = 0.0
        var peCompletedCount = 0
        var peUnitsEarned = 0.0
        var nstpCompletedCount = 0
        var nstpUnitsEarned = 0.0
        val regularSemAcademicUnits = LinkedHashMap<String, Double>()

        for (record in grades) {
            if (!record.units.isFinite() || record.units <= 0.0) continue
            val (kind, numeric) = classifyGrade(record.grade)
            val cleanSem = cleanSemesterName(record.academicYear)

            if (record.isPEorNSTP) {
                if (kind == GradeKind.PASS_NUMERIC || kind == GradeKind.PASS_NON_NUMERIC) {
                    if (CourseClassifier.isNstpCourse(record.courseCode)) {
                        nstpCompletedCount++
                        nstpUnitsEarned += record.units
                    } else {
                        peCompletedCount++
                        peUnitsEarned += record.units
                    }
                }
            } else {
                if (isRegularSemester(cleanSem) && kind != GradeKind.DROPPED) {
                    regularSemAcademicUnits[cleanSem] =
                        (regularSemAcademicUnits[cleanSem] ?: 0.0) + record.units
                }
                when (kind) {
                    GradeKind.PASS_NUMERIC -> {
                        totalWeightedGrades += (numeric ?: 0.0) * record.units
                        totalAcademicUnitsForGwa += record.units
                        academicUnitsEarned += record.units
                    }
                    GradeKind.FAIL_NUMERIC -> {
                        totalWeightedGrades += (numeric ?: 0.0) * record.units
                        totalAcademicUnitsForGwa += record.units
                        failedAcademicUnits += record.units
                    }
                    GradeKind.PASS_NON_NUMERIC -> academicUnitsEarned += record.units
                    GradeKind.FAIL_NON_NUMERIC -> failedAcademicUnits += record.units
                    GradeKind.PENDING_NUMERIC, GradeKind.PENDING_INC -> pendingAcademicUnits += record.units
                    GradeKind.DROPPED, GradeKind.UNKNOWN -> Unit
                }
            }
        }

        val gwa = if (totalAcademicUnitsForGwa > 0.0) {
            totalWeightedGrades / totalAcademicUnitsForGwa
        } else {
            0.0
        }
        val remainingUnits = maxOf(0.0, TOTAL_ACADEMIC_UNITS_REQUIRED - academicUnitsEarned)
        val underloadedSemesters = sortSemestersChronologically(
            regularSemAcademicUnits
                .filter { (sem, units) -> units < MIN_REGULAR_LOAD_UNITS - EPS && sem !in cleanedApproved }
                .keys
                .toList()
        )

        return GwaStats(
            overallGwa = gwa,
            totalAcademicUnitsForGwa = totalAcademicUnitsForGwa,
            academicUnitsEarned = academicUnitsEarned,
            failedUnits = failedAcademicUnits,
            pendingUnits = pendingAcademicUnits,
            remainingUnits = remainingUnits,
            peCompletedCount = peCompletedCount,
            peUnitsEarned = peUnitsEarned,
            nstpCompletedCount = nstpCompletedCount,
            nstpUnitsEarned = nstpUnitsEarned,
            underloadedSemesters = underloadedSemesters
        )
    }

    /**
     * UP Manila Latin Honors GWA brackets:
     * - Summa Cum Laude: 1.00 to 1.20
     * - Magna Cum Laude: > 1.20 to 1.45
     * - Cum Laude: > 1.45 to 1.75
     */
    fun getLatinHonor(gwa: Double, totalEarned: Double): String {
        if (!gwa.isFinite() || !totalEarned.isFinite() || totalEarned <= 0.0 || gwa < 1.0 - EPS) return ""
        return when {
            gwa <= SUMMA_MAX_GWA + EPS -> "Summa Cum Laude"
            gwa <= MAGNA_MAX_GWA + EPS -> "Magna Cum Laude"
            gwa <= CUM_LAUDE_MAX_GWA + EPS -> "Cum Laude"
            else -> ""
        }
    }

    /**
     * Official UP Code / UP Manila honorific scholarship brackets (regular semesters only):
     * - University Scholar: GWA <= 1.45, >= 15 academic units, no grade below 3.00 or uncompleted INC
     * - College Scholar: > 1.45 to <= 1.75, >= 15 academic units, no grade below 3.00 or uncompleted INC
     */
    fun getSemestralStanding(
        gwa: Double,
        semesterName: String,
        academicUnitsTaken: Double = MIN_REGULAR_LOAD_UNITS,
        hasPendingOrFailed: Boolean = false
    ): String {
        if (
            !gwa.isFinite() ||
            !academicUnitsTaken.isFinite() ||
            !isRegularSemester(semesterName) ||
            gwa < 1.0 - EPS ||
            gwa > COLLEGE_SCHOLAR_MAX_GWA + EPS ||
            hasPendingOrFailed ||
            academicUnitsTaken < MIN_REGULAR_LOAD_UNITS - EPS
        ) {
            return ""
        }
        return if (gwa <= UNIVERSITY_SCHOLAR_MAX_GWA + EPS) "University Scholar" else "College Scholar"
    }

    private data class SortableGradeKey(
        val entry: GradeEntry,
        val category: Int,
        val prefix: String,
        val majorNum: Int,
        val minorNum: Int,
        val normCode: String
    )

    fun computeSemesterSummary(
        grades: List<GradeEntry>,
        semesterName: String,
        approvedUnderloadSemesters: Set<String> = emptySet()
    ): SemesterSummary {
        val targetSem = cleanSemesterName(semesterName)
        val cleanedApproved = approvedUnderloadSemesters.map { cleanSemesterName(it) }.toSet()
        val sortedGrades = grades
            .filter { cleanSemesterName(it.academicYear) == targetSem }
            .map { entry ->
                val (major, minor) = CourseClassifier.courseNumberKey(entry.courseCode)
                SortableGradeKey(
                    entry = entry,
                    category = CourseClassifier.getSortCategory(entry.courseCode, entry.isPEorNSTP, entry.isGE),
                    prefix = CourseClassifier.coursePrefix(entry.courseCode),
                    majorNum = major,
                    minorNum = minor,
                    normCode = CourseClassifier.normalizeCode(entry.courseCode)
                )
            }
            .sortedWith(
                compareBy(
                    { it.category },
                    { it.prefix },
                    { it.majorNum },
                    { it.minorNum },
                    { it.normCode }
                )
            )
            .map { it.entry }

        var gwaWeighted = 0.0
        var gwaUnits = 0.0
        var academicUnitsTaken = 0.0
        var peNstpUnits = 0.0
        var hasPendingOrFailed = false

        for (record in sortedGrades) {
            if (!record.units.isFinite() || record.units <= 0.0) continue
            val (kind, numeric) = classifyGrade(record.grade)
            if (kind == GradeKind.DROPPED) continue

            if (record.isPEorNSTP) {
                peNstpUnits += record.units
                if (kind == GradeKind.FAIL_NUMERIC || kind == GradeKind.FAIL_NON_NUMERIC ||
                    kind == GradeKind.PENDING_NUMERIC || kind == GradeKind.PENDING_INC
                ) {
                    hasPendingOrFailed = true
                }
            } else {
                academicUnitsTaken += record.units
                when (kind) {
                    GradeKind.PASS_NUMERIC -> {
                        gwaWeighted += (numeric ?: 0.0) * record.units
                        gwaUnits += record.units
                    }
                    GradeKind.FAIL_NUMERIC -> {
                        gwaWeighted += (numeric ?: 0.0) * record.units
                        gwaUnits += record.units
                        hasPendingOrFailed = true
                    }
                    GradeKind.FAIL_NON_NUMERIC, GradeKind.PENDING_NUMERIC, GradeKind.PENDING_INC -> {
                        hasPendingOrFailed = true
                    }
                    GradeKind.PASS_NON_NUMERIC, GradeKind.DROPPED, GradeKind.UNKNOWN -> Unit
                }
            }
        }

        val isRegular = isRegularSemester(targetSem)
        val isApprovedUnderload = isRegular &&
            academicUnitsTaken > 0.0 &&
            academicUnitsTaken < MIN_REGULAR_LOAD_UNITS - EPS &&
            targetSem in cleanedApproved
        val semGwa = if (gwaUnits > 0.0) gwaWeighted / gwaUnits else 0.0
        val standing = getSemestralStanding(
            gwa = semGwa,
            semesterName = targetSem,
            academicUnitsTaken = academicUnitsTaken,
            hasPendingOrFailed = hasPendingOrFailed
        )
        val standingNote = when {
            standing.isNotEmpty() -> ""
            !isRegular -> "Non-Regular Term"
            academicUnitsTaken <= 0.0 -> "No Academic Units"
            hasPendingOrFailed -> "Pending / Failed Subject"
            isApprovedUnderload -> "Approved Underload"
            gwaUnits > 0.0 && semGwa <= COLLEGE_SCHOLAR_MAX_GWA + EPS && academicUnitsTaken < MIN_REGULAR_LOAD_UNITS - EPS ->
                "Needs ≥15u for US/CS"
            else -> "Regular Academic Standing"
        }

        return SemesterSummary(
            semesterName = targetSem,
            sortedGrades = sortedGrades,
            semGwa = semGwa,
            gwaUnits = gwaUnits,
            academicUnitsTaken = academicUnitsTaken,
            peNstpUnits = peNstpUnits,
            hasPendingOrFailed = hasPendingOrFailed,
            standing = standing,
            standingNote = standingNote
        )
    }

    private fun formatShortSemesterLabel(cleanedSem: String): String? {
        val match = AY_REGEX.find(cleanedSem) ?: return null
        val startYear = match.groupValues[1].takeLast(2)
        val endYear = match.groupValues[2].takeLast(2)
        val termSuffix = when {
            cleanedSem.contains("First Semester") -> "S1"
            cleanedSem.contains("Second Semester") -> "S2"
            cleanedSem.contains("Midyear") -> "MY"
            else -> return null
        }
        return "$startYear-$endYear $termSuffix"
    }

    fun computeSemesterTrend(grades: List<GradeEntry>): List<SemesterTrendPoint> {
        val weightedBySem = LinkedHashMap<String, Double>()
        val unitsBySem = LinkedHashMap<String, Double>()

        for (record in grades) {
            if (record.isPEorNSTP || !record.units.isFinite() || record.units <= 0.0) continue
            val cleanedSem = cleanSemesterName(record.academicYear)
            if (cleanedSem == "Credited Units" || parseSemesterToVal(cleanedSem) == 0.0) continue
            if (formatShortSemesterLabel(cleanedSem) == null) continue

            val (kind, numeric) = classifyGrade(record.grade)
            if (kind == GradeKind.PASS_NUMERIC || kind == GradeKind.FAIL_NUMERIC) {
                weightedBySem[cleanedSem] = (weightedBySem[cleanedSem] ?: 0.0) + (numeric ?: 0.0) * record.units
                unitsBySem[cleanedSem] = (unitsBySem[cleanedSem] ?: 0.0) + record.units
            }
        }

        return sortSemestersChronologically(unitsBySem.keys.toList()).mapNotNull { sem ->
            val gwaUnits = unitsBySem[sem] ?: return@mapNotNull null
            if (gwaUnits <= 0.0) return@mapNotNull null
            val shortLabel = formatShortSemesterLabel(sem) ?: return@mapNotNull null
            SemesterTrendPoint(
                semesterName = sem,
                shortLabel = shortLabel,
                gwa = (weightedBySem[sem] ?: 0.0) / gwaUnits,
                gwaUnits = gwaUnits
            )
        }
    }

    fun parseSemesterToVal(semStr: String): Double {
        val cleaned = cleanSemesterName(semStr)
        if (cleaned == "Credited Units" || cleaned.isEmpty()) return 0.0

        val match = AY_REGEX.find(cleaned) ?: return 0.0
        val year = match.groupValues[1].toIntOrNull() ?: return 0.0

        val semVal = when {
            cleaned.contains("First Semester") -> 0.1
            cleaned.contains("Second Semester") -> 0.2
            cleaned.contains("Midyear") -> 0.3
            else -> 0.0
        }
        return year + semVal
    }

    fun sortSemestersChronologically(semesters: List<String>): List<String> =
        semesters
            .map { cleanSemesterName(it) }
            .distinct()
            .map { it to parseSemesterToVal(it) }
            .sortedWith(compareBy({ it.second }, { it.first }))
            .map { it.first }

    fun sortSemestersNewestFirst(semesters: List<String>): List<String> =
        semesters
            .map { cleanSemesterName(it) }
            .distinct()
            .map { it to parseSemesterToVal(it) }
            .sortedWith(compareByDescending<Pair<String, Double>> { it.second }.thenBy { it.first })
            .map { it.first }

    fun getAvailableSemesters(
        startYearAndSem: String,
        grades: List<GradeEntry>,
        maxYearEnd: Int
    ): List<String> {
        val cleanedStart = cleanSemesterName(startYearAndSem)
        val startVal = parseSemesterToVal(cleanedStart)

        val matchStart = AY_REGEX.find(cleanedStart)
        val parsedStartYear = matchStart?.groupValues?.get(1)?.toIntOrNull() ?: 2024

        var minRecYear = parsedStartYear
        var maxRecVal = startVal
        val nonStandard = LinkedHashSet<String>()

        for (record in grades) {
            val cleanedRec = cleanSemesterName(record.academicYear)
            if (cleanedRec.isEmpty() || cleanedRec == "Credited Units") continue
            val v = parseSemesterToVal(cleanedRec)
            if (v > 0.0) {
                val recYear = v.toInt()
                if (recYear < minRecYear) minRecYear = recYear
                if (v > maxRecVal) maxRecVal = v
            } else {
                nonStandard.add(cleanedRec)
            }
        }

        val effectiveStartYear = minOf(parsedStartYear, minRecYear)
        val baseYear = if (maxRecVal > 0.0) maxRecVal.toInt() else effectiveStartYear
        val safeMaxYearEnd = maxOf(baseYear + 1, maxYearEnd)
            .coerceIn(effectiveStartYear, (effectiveStartYear + MAX_YEAR_SPAN).coerceAtMost(2100))

        val list = mutableListOf("Credited Units")
        val semPairs = listOf(
            "First Semester" to 0.1,
            "Second Semester" to 0.2,
            "Midyear" to 0.3
        )
        for (year in effectiveStartYear..safeMaxYearEnd) {
            val ay = "AY $year-${year + 1}"
            for ((sem, offset) in semPairs) {
                val option = "$ay $sem"
                val optionVal = year + offset
                val includeBeforeStart = year < parsedStartYear
                if (includeBeforeStart || optionVal >= startVal) {
                    if (option == cleanedStart) {
                        list.add("$option - START")
                    } else {
                        list.add(option)
                    }
                }
            }
        }
        nonStandard.forEach { if (it !in list) list.add(it) }
        return list
    }
}
