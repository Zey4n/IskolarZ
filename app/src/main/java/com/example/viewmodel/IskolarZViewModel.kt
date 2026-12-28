package com.example.viewmodel

import android.app.Application
import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.CalculatorDraftEntity
import com.example.data.GradeRecordEntity
import com.example.data.IskolarZDatabase
import com.example.data.IskolarZRepository
import com.example.data.UserProfileEntity
import com.example.data.toBackup
import com.example.data.toDomain
import com.example.data.toEntity
import com.example.domain.AcademicCalculator
import com.example.domain.BackupManager
import com.example.domain.BackupPayload
import com.example.domain.BackupSummary
import com.example.domain.CalculatorDraftData
import com.example.domain.CourseClassifier
import com.example.domain.CurriculumChecklistItem
import com.example.domain.CurriculumMapper
import com.example.domain.DraftEvaluation
import com.example.domain.GwaStats
import com.example.domain.ScoreCalculatorEngine
import com.example.domain.SemesterSummary
import com.example.domain.SemesterTrendPoint
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Calendar

data class EvaluatedDraftUi(
    val entity: CalculatorDraftEntity,
    val draftData: CalculatorDraftData,
    val evaluation: DraftEvaluation
)

sealed interface ProfileUiState {
    data object Loading : ProfileUiState
    data object NeedsOnboarding : ProfileUiState
    data class Ready(val profile: UserProfileEntity) : ProfileUiState
}

class IskolarZViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: IskolarZRepository

    // GWA visibility state - hidden by default on subsequent launches once records exist
    private var hasUserToggledGwa = false
    private var hasInitializedGwaVisibility = false
    var isGwaVisible by mutableStateOf(false)
        private set

    fun toggleGwaVisibility() {
        hasUserToggledGwa = true
        isGwaVisible = !isGwaVisible
    }

    // Tab state (survives configuration changes)
    var currentTab by mutableIntStateOf(0)

    // Persisted max year to generate semesters for (loaded asynchronously from SharedPreferences)
    var maxYearEnd by mutableIntStateOf(defaultMaxYearEnd())
        private set

    private val _approvedUnderloadSemesters = MutableStateFlow<Set<String>>(emptySet())
    val approvedUnderloadSemesters: StateFlow<Set<String>> = _approvedUnderloadSemesters.asStateFlow()

    val userProfile: StateFlow<UserProfileEntity?>
    val profileUiState: StateFlow<ProfileUiState>
    val gradeRecords: StateFlow<List<GradeRecordEntity>>
    val calculatorDrafts: StateFlow<List<CalculatorDraftEntity>>
    val evaluatedDrafts: StateFlow<List<EvaluatedDraftUi>>
    val gwaStatsState: StateFlow<GwaStats>
    val curriculumState: StateFlow<List<CurriculumChecklistItem>>
    val sortedSemestersWithGrades: StateFlow<List<String>>
    val semesterSummaries: StateFlow<Map<String, SemesterSummary>>
    val semesterTrend: StateFlow<List<SemesterTrendPoint>>

    init {
        val db = IskolarZDatabase.getDatabase(application)
        repository = IskolarZRepository(db)

        userProfile = repository.userProfile
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

        profileUiState = repository.userProfile
            .map { profile ->
                if (profile != null) ProfileUiState.Ready(profile) else ProfileUiState.NeedsOnboarding
            }
            .distinctUntilChanged()
            .stateIn(viewModelScope, SharingStarted.Eagerly, ProfileUiState.Loading)

        gradeRecords = repository.allGrades
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

        calculatorDrafts = repository.allDrafts
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

        evaluatedDrafts = calculatorDrafts
            .map { drafts ->
                drafts.map { entity ->
                    val data = ScoreCalculatorEngine.parseDraft(entity.requirementsJson)
                    EvaluatedDraftUi(
                        entity = entity,
                        draftData = data,
                        evaluation = ScoreCalculatorEngine.evaluate(data)
                    )
                }
            }
            .distinctUntilChanged()
            .flowOn(Dispatchers.Default)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

        gwaStatsState = combine(gradeRecords, _approvedUnderloadSemesters) { grades, approved ->
            AcademicCalculator.computeGwaStats(
                grades = grades.map { it.toDomain() },
                approvedUnderloadSemesters = approved
            )
        }
            .distinctUntilChanged()
            .flowOn(Dispatchers.Default)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), GwaStats())

        curriculumState = combine(
            userProfile.map { it?.track ?: "Health Informatics" }.distinctUntilChanged(),
            gradeRecords
        ) { track, grades ->
            CurriculumMapper.mapCurriculum(track, grades.map { it.toDomain() })
        }
            .distinctUntilChanged()
            .flowOn(Dispatchers.Default)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

        sortedSemestersWithGrades = gradeRecords
            .map { grades ->
                AcademicCalculator.sortSemestersNewestFirst(grades.map { it.academicYear })
            }
            .distinctUntilChanged()
            .flowOn(Dispatchers.Default)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

        semesterSummaries = combine(gradeRecords, _approvedUnderloadSemesters) { grades, approved ->
            val grouped = grades
                .map { it.toDomain() }
                .groupBy { AcademicCalculator.cleanSemesterName(it.academicYear) }
            val result = LinkedHashMap<String, SemesterSummary>(grouped.size)
            for ((sem, semGrades) in grouped) {
                result[sem] = AcademicCalculator.computeSemesterSummary(
                    grades = semGrades,
                    semesterName = sem,
                    approvedUnderloadSemesters = approved
                )
            }
            result
        }
            .distinctUntilChanged()
            .flowOn(Dispatchers.Default)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

        semesterTrend = gradeRecords
            .map { grades ->
                AcademicCalculator.computeSemesterTrend(grades.map { it.toDomain() })
            }
            .distinctUntilChanged()
            .flowOn(Dispatchers.Default)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

        // Zero main-thread SharedPreferences I/O at startup
        viewModelScope.launch(Dispatchers.IO) {
            val prefs = application.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val loadedMaxYear = prefs.getInt(KEY_MAX_YEAR_END, defaultMaxYearEnd())
            val loadedApproved = prefs.getStringSet(KEY_APPROVED_UNDERLOAD_SEMS, emptySet())
                .orEmpty()
                .map { AcademicCalculator.cleanSemesterName(it) }
                .filter { it.isNotEmpty() }
                .toSet()

            _approvedUnderloadSemesters.value = loadedApproved
            withContext(Dispatchers.Main) {
                maxYearEnd = maxOf(maxYearEnd, loadedMaxYear)
            }
        }

        // Derive initial GWA visibility once from Room flows without extra direct queries
        viewModelScope.launch {
            val (profile, hasGrades) = combine(
                repository.userProfile,
                repository.allGrades
            ) { profile, grades ->
                profile to grades.isNotEmpty()
            }.first()
            if (!hasUserToggledGwa && !hasInitializedGwaVisibility) {
                hasInitializedGwaVisibility = true
                isGwaVisible = !(profile != null && hasGrades)
            }
        }
    }

    // Profile initialization / edit
    fun saveProfile(nickname: String, track: String, startYear: String) {
        viewModelScope.launch {
            repository.saveUserProfile(
                UserProfileEntity(
                    id = 1,
                    nickname = nickname.trim(),
                    track = track,
                    startYear = startYear.replace(" - START", "").trim()
                )
            )
        }
    }

    // Extend selectable academic years (persisted across launches)
    fun incrementMaxYear() {
        val nextMaxYear = maxYearEnd + 1
        maxYearEnd = nextMaxYear
        viewModelScope.launch(Dispatchers.IO) {
            getApplication<Application>()
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putInt(KEY_MAX_YEAR_END, nextMaxYear)
                .apply()
        }
    }

    fun toggleApprovedUnderload(semesterName: String) {
        val cleaned = AcademicCalculator.cleanSemesterName(semesterName)
        if (cleaned.isEmpty()) return
        val updated = LinkedHashSet(_approvedUnderloadSemesters.value)
        if (!updated.add(cleaned)) {
            updated.remove(cleaned)
        }
        val snapshot = updated.toSet()
        _approvedUnderloadSemesters.value = snapshot
        viewModelScope.launch(Dispatchers.IO) {
            getApplication<Application>()
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putStringSet(KEY_APPROVED_UNDERLOAD_SEMS, HashSet(snapshot))
                .apply()
        }
    }

    fun getAvailableSemesters(profile: UserProfileEntity?): List<String> {
        val domainGrades = gradeRecords.value.map { it.toDomain() }
        return AcademicCalculator.getAvailableSemesters(
            startYearAndSem = profile?.startYear ?: "",
            grades = domainGrades,
            maxYearEnd = maxYearEnd
        )
    }

    fun getDefaultSemesterForNewGrade(profile: UserProfileEntity?): String {
        val latest = sortedSemestersWithGrades.value.firstOrNull { it != "Credited Units" }
            ?: sortedSemestersWithGrades.value.firstOrNull()
        if (latest != null) return latest
        val available = getAvailableSemesters(profile)
        return available.firstOrNull { it != "Credited Units" } ?: "Credited Units"
    }

    // Insert Grade
    fun addGrade(
        courseCode: String,
        courseName: String,
        units: Double,
        grade: String,
        academicYear: String,
        isPEorNSTP: Boolean,
        isGE: Boolean = false
    ) {
        val cleanCode = courseCode.trim()
        val isNstp = CourseClassifier.isNstpCourse(cleanCode)
        val finalIsPeOrNstp = isPEorNSTP || isNstp
        val finalIsGe = if (finalIsPeOrNstp) false else isGE

        viewModelScope.launch {
            repository.insertGrade(
                GradeRecordEntity(
                    courseCode = cleanCode,
                    courseName = courseName.trim(),
                    units = units,
                    grade = grade.trim(),
                    academicYear = academicYear.replace(" - START", "").trim(),
                    isPEorNSTP = finalIsPeOrNstp,
                    isGE = finalIsGe
                )
            )
        }
    }

    // Edit Grade (Update)
    fun updateGradeRecord(entity: GradeRecordEntity) {
        val cleanCode = entity.courseCode.trim()
        val isNstp = CourseClassifier.isNstpCourse(cleanCode)
        val finalIsPeOrNstp = entity.isPEorNSTP || isNstp
        val finalIsGe = if (finalIsPeOrNstp) false else entity.isGE

        viewModelScope.launch {
            repository.updateGrade(
                entity.copy(
                    courseCode = cleanCode,
                    courseName = entity.courseName.trim(),
                    grade = entity.grade.trim(),
                    academicYear = entity.academicYear.replace(" - START", "").trim(),
                    isPEorNSTP = finalIsPeOrNstp,
                    isGE = finalIsGe
                )
            )
        }
    }

    fun deleteGrade(entity: GradeRecordEntity) {
        viewModelScope.launch {
            repository.deleteGradeById(entity.id)
        }
    }

    // Delegated domain helpers
    fun isPassedGrade(grade: String): Boolean = AcademicCalculator.isPassedGrade(grade)
    fun isFailedGrade(grade: String): Boolean = AcademicCalculator.isFailedGrade(grade)
    fun isPendingGrade(grade: String): Boolean = AcademicCalculator.isPendingGrade(grade)
    fun getLatinHonor(gwa: Double, totalEarned: Double): String =
        AcademicCalculator.getLatinHonor(gwa, totalEarned)

    fun computeSemesterSummary(grades: List<GradeRecordEntity>, semesterName: String): SemesterSummary =
        AcademicCalculator.computeSemesterSummary(
            grades = grades.map { it.toDomain() },
            semesterName = semesterName,
            approvedUnderloadSemesters = _approvedUnderloadSemesters.value
        )

    // Calculator Actions
    fun saveCalculatorDraft(id: Int = 0, name: String, draftData: CalculatorDraftData) {
        val json = ScoreCalculatorEngine.serializeDraft(draftData)
        viewModelScope.launch {
            repository.insertDraft(
                CalculatorDraftEntity(
                    id = id,
                    draftName = name.trim(),
                    requirementsJson = json
                )
            )
        }
    }

    fun deleteCalculatorDraft(draft: CalculatorDraftEntity) {
        viewModelScope.launch {
            repository.deleteDraftById(draft.id)
        }
    }

    fun parseCalculatorDraft(json: String): CalculatorDraftData =
        ScoreCalculatorEngine.parseDraft(json)

    // Backup Export / Import
    suspend fun exportBackupJson(): String = withContext(Dispatchers.IO) {
        val profile = repository.getUserProfileDirect()?.toBackup()
        val grades = repository.getAllGradesDirect().map { it.toDomain() }
        val drafts = repository.getAllDraftsDirect().map { it.toBackup() }
        BackupManager.exportToJson(
            profile = profile,
            grades = grades,
            drafts = drafts,
            maxYearEnd = maxYearEnd,
            approvedUnderloadSemesters = _approvedUnderloadSemesters.value
        )
    }

    fun previewBackupJson(json: String): Result<BackupPayload> =
        BackupManager.parseFromJson(json)

    suspend fun importBackupPayload(payload: BackupPayload): Result<BackupSummary> =
        withContext(Dispatchers.IO) {
            try {
                val profileEntity = payload.profile?.toEntity()
                val gradeEntities = payload.grades.map { it.toEntity().copy(id = 0) }
                val draftEntities = payload.calculatorDrafts.map { it.toEntity().copy(id = 0) }

                repository.replaceAllData(
                    profile = profileEntity,
                    grades = gradeEntities,
                    drafts = draftEntities,
                    replaceGrades = payload.includesGrades,
                    replaceDrafts = payload.includesDrafts
                )

                val importedApproved = if (payload.includesApprovedUnderloads) {
                    payload.approvedUnderloadSemesters
                        .map { AcademicCalculator.cleanSemesterName(it) }
                        .filter { it.isNotEmpty() }
                        .toSet()
                } else {
                    null
                }
                val currentMaxYear = withContext(Dispatchers.Main) { maxYearEnd }
                val newMaxYear = maxOf(currentMaxYear, payload.maxYearEnd)

                getApplication<Application>()
                    .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                    .edit()
                    .apply {
                        putInt(KEY_MAX_YEAR_END, newMaxYear)
                        if (importedApproved != null) {
                            putStringSet(KEY_APPROVED_UNDERLOAD_SEMS, HashSet(importedApproved))
                        }
                    }
                    .apply()

                if (importedApproved != null) {
                    _approvedUnderloadSemesters.value = importedApproved
                }
                withContext(Dispatchers.Main) {
                    maxYearEnd = newMaxYear
                }

                Result.success(
                    BackupSummary(
                        gradesCount = if (payload.includesGrades) gradeEntities.size else 0,
                        draftsCount = if (payload.includesDrafts) draftEntities.size else 0,
                        hasProfile = profileEntity != null
                    )
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    companion object {
        private const val PREFS_NAME = "iskolarz_prefs"
        private const val KEY_MAX_YEAR_END = "max_year_end"
        private const val KEY_APPROVED_UNDERLOAD_SEMS = "approved_underload_sems"

        private fun defaultMaxYearEnd(): Int {
            val currentYear = Calendar.getInstance().get(Calendar.YEAR)
            return maxOf(2029, currentYear + 4)
        }
    }
}
