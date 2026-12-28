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
import com.example.domain.GwaStats
import com.example.domain.ScoreCalculatorEngine
import com.example.domain.SemesterSummary
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Calendar

sealed interface ProfileUiState {
    data object Loading : ProfileUiState
    data object NeedsOnboarding : ProfileUiState
    data class Ready(val profile: UserProfileEntity) : ProfileUiState
}

class IskolarZViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: IskolarZRepository
    private val prefs = application.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    // GWA visibility state - hidden by default on subsequent launches once records exist
    private var hasUserToggledGwa = false
    var isGwaVisible by mutableStateOf(false)
        private set

    fun toggleGwaVisibility() {
        hasUserToggledGwa = true
        isGwaVisible = !isGwaVisible
    }

    // Tab state (survives configuration changes)
    var currentTab by mutableIntStateOf(0)

    // Persisted max year to generate semesters for (extended by user via Edit Profile)
    var maxYearEnd by mutableIntStateOf(
        prefs.getInt(KEY_MAX_YEAR_END, defaultMaxYearEnd())
    )
        private set

    val userProfile: StateFlow<UserProfileEntity?>
    val profileUiState: StateFlow<ProfileUiState>
    val gradeRecords: StateFlow<List<GradeRecordEntity>>
    val calculatorDrafts: StateFlow<List<CalculatorDraftEntity>>
    val gwaStatsState: StateFlow<GwaStats>
    val curriculumState: StateFlow<List<CurriculumChecklistItem>>
    val sortedSemestersWithGrades: StateFlow<List<String>>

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

        gwaStatsState = gradeRecords
            .map { grades -> AcademicCalculator.computeGwaStats(grades.map { it.toDomain() }) }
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

        viewModelScope.launch {
            val profile = repository.getUserProfileDirect()
            val count = repository.getGradesCountDirect()
            if (!hasUserToggledGwa) {
                isGwaVisible = !(profile != null && count > 0)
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
        maxYearEnd += 1
        prefs.edit().putInt(KEY_MAX_YEAR_END, maxYearEnd).apply()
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
        AcademicCalculator.computeSemesterSummary(grades.map { it.toDomain() }, semesterName)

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
            maxYearEnd = maxYearEnd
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

                withContext(Dispatchers.Main) {
                    val newMaxYear = maxOf(maxYearEnd, payload.maxYearEnd)
                    maxYearEnd = newMaxYear
                    prefs.edit().putInt(KEY_MAX_YEAR_END, newMaxYear).apply()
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

        private fun defaultMaxYearEnd(): Int {
            val currentYear = Calendar.getInstance().get(Calendar.YEAR)
            return maxOf(2029, currentYear + 4)
        }
    }
}
