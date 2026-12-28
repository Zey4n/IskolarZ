package com.example.domain

data class BackupProfile(
    val nickname: String,
    val track: String,
    val startYear: String
)

data class BackupDraftEntry(
    val id: Int = 0,
    val draftName: String,
    val requirementsJson: String,
    val timestamp: Long = 0L
)

data class BackupPayload(
    val schemaVersion: Int,
    val exportedAt: Long,
    val profile: BackupProfile?,
    val grades: List<GradeEntry>,
    val calculatorDrafts: List<BackupDraftEntry>,
    val maxYearEnd: Int = 2029,
    val includesGrades: Boolean = true,
    val includesDrafts: Boolean = true,
    val skippedGradesCount: Int = 0,
    val skippedDraftsCount: Int = 0,
    val approvedUnderloadSemesters: List<String> = emptyList(),
    val includesApprovedUnderloads: Boolean = false
)

data class BackupSummary(
    val gradesCount: Int,
    val draftsCount: Int,
    val hasProfile: Boolean
)

object BackupManager {
    const val CURRENT_SCHEMA_VERSION = 1
    const val FORMAT_TAG = "iskolarz-backup"

    fun exportToJson(
        profile: BackupProfile?,
        grades: List<GradeEntry>,
        drafts: List<BackupDraftEntry>,
        maxYearEnd: Int = 2029,
        exportedAt: Long = System.currentTimeMillis(),
        approvedUnderloadSemesters: Set<String> = emptySet()
    ): String {
        val root = LinkedHashMap<String, Any?>()
        root["format"] = FORMAT_TAG
        root["schemaVersion"] = CURRENT_SCHEMA_VERSION
        root["exportedAt"] = exportedAt
        root["maxYearEnd"] = maxYearEnd

        if (profile != null) {
            root["profile"] = mapOf(
                "nickname" to profile.nickname,
                "track" to profile.track,
                "startYear" to profile.startYear
            )
        } else {
            root["profile"] = null
        }

        root["grades"] = grades.map { g ->
            mapOf(
                "courseCode" to g.courseCode,
                "courseName" to g.courseName,
                "units" to g.units,
                "grade" to g.grade,
                "academicYear" to g.academicYear,
                "isPEorNSTP" to g.isPEorNSTP,
                "isGE" to g.isGE,
                "timestamp" to g.timestamp
            )
        }

        root["calculatorDrafts"] = drafts.map { d ->
            mapOf(
                "draftName" to d.draftName,
                "requirementsJson" to d.requirementsJson,
                "timestamp" to d.timestamp
            )
        }

        root["approvedUnderloadSemesters"] = AcademicCalculator.sortSemestersChronologically(
            approvedUnderloadSemesters
                .map { AcademicCalculator.cleanSemesterName(it) }
                .filter { it.isNotEmpty() }
        )

        return SimpleJson.stringify(root, pretty = true)
    }

    fun parseFromJson(json: String, nowMillis: Long = System.currentTimeMillis()): Result<BackupPayload> {
        return try {
            val trimmed = json.trim()
            if (trimmed.isEmpty()) {
                return Result.failure(IllegalArgumentException("Backup file is empty."))
            }
            val root = SimpleJson.parseObject(trimmed)
            val format = root.getString("format")
            if (format.isNotEmpty() && format != FORMAT_TAG) {
                return Result.failure(IllegalArgumentException("This file is not an IskolarZ backup."))
            }

            val includesProfile = root.containsKey("profile") && root.raw["profile"] != null
            val includesGrades = root.containsKey("grades")
            val includesDrafts = root.containsKey("calculatorDrafts")
            val includesApprovedUnderloads = root.containsKey("approvedUnderloadSemesters")

            if (!includesGrades && !includesDrafts && !includesProfile) {
                return Result.failure(IllegalArgumentException("Backup file is missing IskolarZ data sections."))
            }
            if (includesProfile && root.getObjectOrNull("profile") == null) {
                return Result.failure(IllegalArgumentException("Invalid 'profile' section in backup."))
            }
            if (includesGrades && root.getArrayOrNull("grades") == null) {
                return Result.failure(IllegalArgumentException("Invalid 'grades' section in backup."))
            }
            if (includesDrafts && root.getArrayOrNull("calculatorDrafts") == null) {
                return Result.failure(IllegalArgumentException("Invalid 'calculatorDrafts' section in backup."))
            }
            if (includesApprovedUnderloads && root.getArrayOrNull("approvedUnderloadSemesters") == null) {
                return Result.failure(IllegalArgumentException("Invalid 'approvedUnderloadSemesters' section in backup."))
            }

            val schemaVersion = root.getInt("schemaVersion", CURRENT_SCHEMA_VERSION)
            if (schemaVersion > CURRENT_SCHEMA_VERSION) {
                return Result.failure(
                    IllegalArgumentException("Backup version ($schemaVersion) is newer than this app supports.")
                )
            }
            val exportedAt = root.getLong("exportedAt", nowMillis)
            val maxYearEnd = root.getLong("maxYearEnd", 2029L).coerceIn(2025L, 2100L).toInt()

            val profileObj = root.getObjectOrNull("profile")
            val profile = if (profileObj != null) {
                val nickname = profileObj.getString("nickname").trim()
                val track = profileObj.getString("track").trim().ifEmpty { "Health Informatics" }
                val startYear = profileObj.getString("startYear").trim().ifEmpty { "AY 2024-2025 First Semester" }
                if (nickname.isNotEmpty()) BackupProfile(nickname, track, startYear) else null
            } else {
                null
            }

            val gradesArr = root.getArrayOrNull("grades")
            var skippedGrades = 0
            val seenGrades = HashSet<String>()
            val grades = buildList {
                if (gradesArr != null) {
                    for (i in 0 until gradesArr.size) {
                        val obj = gradesArr.getObjectOrNull(i)
                        if (obj == null) {
                            skippedGrades++
                            continue
                        }
                        val code = obj.getString("courseCode").trim()
                        val name = obj.getString("courseName").trim()
                        val units = obj.getDoubleOrNull("units")
                        val grade = obj.getString("grade").trim()
                        val academicYear = AcademicCalculator.cleanSemesterName(obj.getString("academicYear"))
                        if (
                            code.isEmpty() ||
                            name.isEmpty() ||
                            units == null ||
                            !units.isFinite() ||
                            units <= 0.0 ||
                            grade.isEmpty() ||
                            academicYear.isEmpty()
                        ) {
                            skippedGrades++
                            continue
                        }
                        val isPeOrNstp = obj.getBoolean("isPEorNSTP", false) || CourseClassifier.isPeOrNstpCourse(code)
                        val isGe = if (isPeOrNstp) false else obj.getBoolean("isGE", false)
                        val ts = obj.getLong("timestamp", nowMillis + i)
                        val dedupeKey = "${CourseClassifier.normalizeCode(code)}|$academicYear|$grade|$units|$ts"
                        if (!seenGrades.add(dedupeKey)) {
                            skippedGrades++
                            continue
                        }
                        add(
                            GradeEntry(
                                id = 0,
                                courseCode = code,
                                courseName = name,
                                units = units,
                                grade = grade,
                                academicYear = academicYear,
                                isPEorNSTP = isPeOrNstp,
                                isGE = isGe,
                                timestamp = ts
                            )
                        )
                    }
                }
            }

            val draftsArr = root.getArrayOrNull("calculatorDrafts")
            var skippedDrafts = 0
            val seenDrafts = HashSet<String>()
            val drafts = buildList {
                if (draftsArr != null) {
                    for (i in 0 until draftsArr.size) {
                        val obj = draftsArr.getObjectOrNull(i)
                        if (obj == null) {
                            skippedDrafts++
                            continue
                        }
                        val draftName = obj.getString("draftName").trim()
                        val reqJson = obj.getString("requirementsJson")
                        if (draftName.isEmpty() || reqJson.isEmpty()) {
                            skippedDrafts++
                            continue
                        }
                        val parsed = ScoreCalculatorEngine.parseDraftResult(reqJson).getOrNull()
                        if (parsed == null) {
                            skippedDrafts++
                            continue
                        }
                        val ts = obj.getLong("timestamp", nowMillis + i)
                        val normalizedJson = ScoreCalculatorEngine.serializeDraft(parsed)
                        val dedupeKey = "$draftName|$normalizedJson|$ts"
                        if (!seenDrafts.add(dedupeKey)) {
                            skippedDrafts++
                            continue
                        }
                        add(
                            BackupDraftEntry(
                                id = 0,
                                draftName = draftName,
                                requirementsJson = normalizedJson,
                                timestamp = ts
                            )
                        )
                    }
                }
            }

            val approvedUnderloadArr = root.getArrayOrNull("approvedUnderloadSemesters")
            val approvedUnderloadSemesters = if (approvedUnderloadArr != null) {
                AcademicCalculator.sortSemestersChronologically(
                    buildList {
                        for (i in 0 until approvedUnderloadArr.size) {
                            val rawSem = approvedUnderloadArr.raw[i] as? String ?: continue
                            val cleaned = AcademicCalculator.cleanSemesterName(rawSem)
                            if (cleaned.isNotEmpty()) add(cleaned)
                        }
                    }
                )
            } else {
                emptyList()
            }

            Result.success(
                BackupPayload(
                    schemaVersion = schemaVersion,
                    exportedAt = exportedAt,
                    profile = profile,
                    grades = grades,
                    calculatorDrafts = drafts,
                    maxYearEnd = maxYearEnd,
                    includesGrades = includesGrades,
                    includesDrafts = includesDrafts,
                    skippedGradesCount = skippedGrades,
                    skippedDraftsCount = skippedDrafts,
                    approvedUnderloadSemesters = approvedUnderloadSemesters,
                    includesApprovedUnderloads = includesApprovedUnderloads
                )
            )
        } catch (e: Exception) {
            Result.failure(IllegalArgumentException("Invalid backup JSON: ${e.message ?: "parse error"}"))
        }
    }
}
