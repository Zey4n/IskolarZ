package com.example.data

import androidx.room.withTransaction
import kotlinx.coroutines.flow.Flow

class IskolarZRepository(private val db: IskolarZDatabase) {
    val userProfile: Flow<UserProfileEntity?> = db.userProfileDao.getUserProfileFlow()
    val allGrades: Flow<List<GradeRecordEntity>> = db.gradeRecordDao.getAllGradesFlow()
    val allDrafts: Flow<List<CalculatorDraftEntity>> = db.calculatorDraftDao.getAllDraftsFlow()

    suspend fun getUserProfileDirect(): UserProfileEntity? =
        db.userProfileDao.getUserProfile()

    suspend fun getGradesCountDirect(): Int =
        db.gradeRecordDao.getGradesCount()

    suspend fun getAllGradesDirect(): List<GradeRecordEntity> =
        db.gradeRecordDao.getAllGradesOnce()

    suspend fun getAllDraftsDirect(): List<CalculatorDraftEntity> =
        db.calculatorDraftDao.getAllDraftsOnce()

    suspend fun saveUserProfile(profile: UserProfileEntity) {
        db.userProfileDao.insertOrUpdateProfile(profile)
    }

    suspend fun insertGrade(record: GradeRecordEntity) {
        db.gradeRecordDao.insertGrade(record)
    }

    suspend fun updateGrade(record: GradeRecordEntity) {
        db.gradeRecordDao.updateGrade(record)
    }

    suspend fun deleteGradeById(id: Int) {
        db.gradeRecordDao.deleteGradeById(id)
    }

    suspend fun deleteGradeByCode(code: String) {
        db.gradeRecordDao.deleteGradeByCode(code)
    }

    suspend fun insertDraft(draft: CalculatorDraftEntity) {
        db.calculatorDraftDao.insertDraft(draft)
    }

    suspend fun deleteDraftById(id: Int) {
        db.calculatorDraftDao.deleteDraftById(id)
    }

    /**
     * Atomically replaces local data during backup restore so a failure can never leave partial state.
     */
    suspend fun replaceAllData(
        profile: UserProfileEntity?,
        grades: List<GradeRecordEntity>,
        drafts: List<CalculatorDraftEntity>,
        replaceGrades: Boolean = true,
        replaceDrafts: Boolean = true
    ) {
        db.withTransaction {
            if (profile != null) {
                db.userProfileDao.insertOrUpdateProfile(profile)
            }
            if (replaceGrades) {
                db.gradeRecordDao.deleteAll()
                if (grades.isNotEmpty()) {
                    db.gradeRecordDao.insertAll(grades)
                }
            }
            if (replaceDrafts) {
                db.calculatorDraftDao.deleteAll()
                if (drafts.isNotEmpty()) {
                    db.calculatorDraftDao.insertAll(drafts)
                }
            }
        }
    }
}
