package com.example.domain

import com.example.data.CourseInfo
import com.example.data.CurriculumData

data class CurriculumChecklistItem(
    val course: CourseInfo,
    val matchedGrade: GradeEntry?,
    val isPassed: Boolean,
    val isExtra: Boolean = false,
    val badgeLabel: String? = null,
    val stableKey: String
)

object CurriculumMapper {

    fun mapCurriculum(
        track: String,
        grades: List<GradeEntry>
    ): List<CurriculumChecklistItem> {
        val originalCurriculum = CurriculumData.getCourseListForTrack(track)
        val coreCodes = originalCurriculum
            .filter {
                it.category != "GE" &&
                    it.category != "PE" &&
                    it.category != "NSTP" &&
                    !it.code.equals("CMSC Elective 1", ignoreCase = true) &&
                    !it.code.equals("CMSC Elective 2", ignoreCase = true)
            }
            .map { CourseClassifier.normalizeCode(it.code) }
            .toSet()

        val sortedPassed = grades
            .filter { AcademicCalculator.isPassedGrade(it.grade) }
            .sortedBy { it.timestamp }

        val latestGradeByCode = grades
            .sortedByDescending { it.timestamp }
            .groupBy { CourseClassifier.normalizeCode(it.courseCode) }
            .mapValues { it.value.first() }

        // Bucket each passed record into at most ONE category so nothing is double-mapped
        val takenGEs = mutableListOf<GradeEntry>()
        val takenPEs = mutableListOf<GradeEntry>()
        val takenNSTPs = mutableListOf<GradeEntry>()
        val takenElectives = mutableListOf<GradeEntry>()

        for (record in sortedPassed) {
            val norm = CourseClassifier.normalizeCode(record.courseCode)
            val isNstp = CourseClassifier.isNstpCourse(record.courseCode)
            val isPe = CourseClassifier.isPeCourse(record.courseCode)
            val isExplicitSlot = norm == "CMSC ELECTIVE 1" || norm == "CMSC ELECTIVE 2"
            val isSpecialElective = CurriculumData.SPECIAL_ELECTIVE_CODES.contains(norm) && !coreCodes.contains(norm)

            when {
                isNstp || (record.isPEorNSTP && isNstp) -> takenNSTPs.add(record)
                isPe || record.isPEorNSTP -> takenPEs.add(record)
                norm in coreCodes -> Unit // Handled by core slot lookup
                isExplicitSlot || isSpecialElective -> takenElectives.add(record)
                record.isGE || CourseClassifier.isGeCourse(record.courseCode, CurriculumData.ALL_GE_CODES) ->
                    takenGEs.add(record)
            }
        }

        // Track consumed electives by list index so duplicate passed codes still appear as extra
        val usedElectiveIndices = mutableSetOf<Int>()
        var geIndex = 0
        var peIndex = 0
        var nstpIndex = 0

        val mappedItems = originalCurriculum.map { item ->
            when (item.category) {
                "GE" -> {
                    if (geIndex < takenGEs.size) {
                        val record = takenGEs[geIndex++]
                        val canonical = CourseClassifier.canonicalGeCode(record.courseCode)
                        val matchedGE = (CurriculumData.REQUIRED_GES + CurriculumData.ELECTIVE_GES).find {
                            CourseClassifier.canonicalGeCode(it.code) == canonical
                        }
                        CurriculumChecklistItem(
                            course = item.copy(
                                code = record.courseCode,
                                name = record.courseName,
                                units = record.units,
                                description = matchedGE?.description ?: "General Education recorded subject."
                            ),
                            matchedGrade = record,
                            isPassed = true,
                            badgeLabel = "GE",
                            stableKey = "slot_${item.code}_filled_${record.id}_${record.courseCode}"
                        )
                    } else {
                        CurriculumChecklistItem(
                            course = item,
                            matchedGrade = null,
                            isPassed = false,
                            badgeLabel = "GE",
                            stableKey = "slot_${item.code}"
                        )
                    }
                }

                "PE" -> {
                    if (peIndex < takenPEs.size) {
                        val record = takenPEs[peIndex++]
                        CurriculumChecklistItem(
                            course = item.copy(
                                code = record.courseCode,
                                name = record.courseName,
                                units = record.units,
                                description = "Physical Education recorded subject."
                            ),
                            matchedGrade = record,
                            isPassed = true,
                            badgeLabel = "PE",
                            stableKey = "slot_${item.code}_filled_${record.id}_${record.courseCode}"
                        )
                    } else {
                        CurriculumChecklistItem(
                            course = item,
                            matchedGrade = null,
                            isPassed = false,
                            badgeLabel = "PE",
                            stableKey = "slot_${item.code}"
                        )
                    }
                }

                "NSTP" -> {
                    if (nstpIndex < takenNSTPs.size) {
                        val record = takenNSTPs[nstpIndex++]
                        CurriculumChecklistItem(
                            course = item.copy(
                                code = record.courseCode,
                                name = record.courseName,
                                units = record.units,
                                description = "National Service Training Program recorded subject."
                            ),
                            matchedGrade = record,
                            isPassed = true,
                            badgeLabel = "NSTP",
                            stableKey = "slot_${item.code}_filled_${record.id}_${record.courseCode}"
                        )
                    } else {
                        CurriculumChecklistItem(
                            course = item,
                            matchedGrade = null,
                            isPassed = false,
                            badgeLabel = "NSTP",
                            stableKey = "slot_${item.code}"
                        )
                    }
                }

                "CMSC_MAJOR" -> {
                    val slotNorm = CourseClassifier.normalizeCode(item.code)
                    if (slotNorm == "CMSC ELECTIVE 1" || slotNorm == "CMSC ELECTIVE 2") {
                        // Prefer explicit slot-named record first, then next unused actual elective
                        val explicitIdx = takenElectives.indices.firstOrNull { idx ->
                            idx !in usedElectiveIndices &&
                                CourseClassifier.normalizeCode(takenElectives[idx].courseCode) == slotNorm
                        }
                        val nextIdx = explicitIdx ?: takenElectives.indices.firstOrNull { idx ->
                            idx !in usedElectiveIndices &&
                                CourseClassifier.normalizeCode(takenElectives[idx].courseCode).let {
                                    it != "CMSC ELECTIVE 1" && it != "CMSC ELECTIVE 2"
                                }
                        }
                        if (nextIdx != null) {
                            usedElectiveIndices.add(nextIdx)
                            val nextElective = takenElectives[nextIdx]
                            val rNorm = CourseClassifier.normalizeCode(nextElective.courseCode)
                            val spec = CurriculumData.SPECIAL_ELECTIVES.find {
                                CourseClassifier.normalizeCode(it.code) == rNorm
                            }
                            CurriculumChecklistItem(
                                course = item.copy(
                                    code = nextElective.courseCode,
                                    name = nextElective.courseName,
                                    units = nextElective.units,
                                    description = spec?.description ?: item.description,
                                    prerequisites = spec?.prerequisites ?: item.prerequisites
                                ),
                                matchedGrade = nextElective,
                                isPassed = true,
                                badgeLabel = "ELECTIVE",
                                stableKey = "slot_${item.code}_filled_${nextElective.id}_${nextElective.courseCode}"
                            )
                        } else {
                            val slotAttempt = latestGradeByCode[slotNorm]
                            CurriculumChecklistItem(
                                course = item,
                                matchedGrade = slotAttempt,
                                isPassed = false,
                                badgeLabel = "ELECTIVE",
                                stableKey = "slot_${item.code}"
                            )
                        }
                    } else {
                        val grade = latestGradeByCode[slotNorm]
                        CurriculumChecklistItem(
                            course = item,
                            matchedGrade = grade,
                            isPassed = grade != null && AcademicCalculator.isPassedGrade(grade.grade),
                            badgeLabel = resolveBadgeLabel(item, grade),
                            stableKey = "core_${item.code}"
                        )
                    }
                }

                else -> {
                    val norm = CourseClassifier.normalizeCode(item.code)
                    val grade = latestGradeByCode[norm]
                    CurriculumChecklistItem(
                        course = item,
                        matchedGrade = grade,
                        isPassed = grade != null && AcademicCalculator.isPassedGrade(grade.grade),
                        badgeLabel = resolveBadgeLabel(item, grade),
                        stableKey = "core_${item.code}"
                    )
                }
            }
        }.toMutableList()

        // Append extra passed courses with index-qualified stable keys so nothing vanishes or collides
        takenGEs.drop(geIndex).forEachIndexed { idx, record ->
            mappedItems.add(
                CurriculumChecklistItem(
                    course = CourseInfo(
                        code = record.courseCode,
                        name = record.courseName,
                        units = record.units,
                        description = "Additional General Education course recorded.",
                        prerequisites = "None",
                        year = 5,
                        semester = "Extra Completed",
                        category = "GE"
                    ),
                    matchedGrade = record,
                    isPassed = true,
                    isExtra = true,
                    badgeLabel = "GE",
                    stableKey = "extra_ge_${idx}_${record.id}_${record.courseCode}"
                )
            )
        }
        takenPEs.drop(peIndex).forEachIndexed { idx, record ->
            mappedItems.add(
                CurriculumChecklistItem(
                    course = CourseInfo(
                        code = record.courseCode,
                        name = record.courseName,
                        units = record.units,
                        description = "Additional Physical Education course recorded.",
                        prerequisites = "None",
                        year = 5,
                        semester = "Extra Completed",
                        category = "PE"
                    ),
                    matchedGrade = record,
                    isPassed = true,
                    isExtra = true,
                    badgeLabel = "PE",
                    stableKey = "extra_pe_${idx}_${record.id}_${record.courseCode}"
                )
            )
        }
        takenNSTPs.drop(nstpIndex).forEachIndexed { idx, record ->
            mappedItems.add(
                CurriculumChecklistItem(
                    course = CourseInfo(
                        code = record.courseCode,
                        name = record.courseName,
                        units = record.units,
                        description = "Additional NSTP course recorded.",
                        prerequisites = "None",
                        year = 5,
                        semester = "Extra Completed",
                        category = "NSTP"
                    ),
                    matchedGrade = record,
                    isPassed = true,
                    isExtra = true,
                    badgeLabel = "NSTP",
                    stableKey = "extra_nstp_${idx}_${record.id}_${record.courseCode}"
                )
            )
        }
        var extraElecIdx = 0
        takenElectives.forEachIndexed { idx, record ->
            if (idx !in usedElectiveIndices) {
                val rNorm = CourseClassifier.normalizeCode(record.courseCode)
                val spec = CurriculumData.SPECIAL_ELECTIVES.find {
                    CourseClassifier.normalizeCode(it.code) == rNorm
                }
                mappedItems.add(
                    CurriculumChecklistItem(
                        course = CourseInfo(
                            code = record.courseCode,
                            name = record.courseName,
                            units = record.units,
                            description = spec?.description ?: "Additional elective course recorded.",
                            prerequisites = spec?.prerequisites ?: "Varies",
                            year = 5,
                            semester = "Extra Completed",
                            category = if (rNorm.startsWith("CMSC")) "CMSC_MAJOR" else "OTHER_MAJOR"
                        ),
                        matchedGrade = record,
                        isPassed = true,
                        isExtra = true,
                        badgeLabel = "ELECTIVE",
                        stableKey = "extra_elec_${extraElecIdx++}_${record.id}_${record.courseCode}"
                    )
                )
            }
        }

        return mappedItems
    }

    fun resolveBadgeLabel(course: CourseInfo, gradeRecord: GradeEntry? = null): String? {
        val norm = CourseClassifier.normalizeCode(course.code)
        return when {
            course.category == "GE" || (!course.isTrackSpecific && gradeRecord?.isGE == true) -> "GE"
            course.category == "NSTP" -> "NSTP"
            course.category == "PE" -> "PE"
            gradeRecord?.isPEorNSTP == true -> if (CourseClassifier.isNstpCourse(course.code)) "NSTP" else "PE"
            !course.isTrackSpecific && (
                norm.startsWith("CMSC ELECTIVE") ||
                    norm.startsWith("ELECTIVE") ||
                    CurriculumData.SPECIAL_ELECTIVE_CODES.contains(norm)
                ) -> "ELECTIVE"
            else -> null
        }
    }
}
