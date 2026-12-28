package com.example.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Update
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.domain.BackupDraftEntry
import com.example.domain.BackupProfile
import com.example.domain.GradeEntry
import kotlinx.coroutines.flow.Flow

// 1. User Profile Entity
@Entity(tableName = "user_profile")
data class UserProfileEntity(
    @PrimaryKey val id: Int = 1,
    val nickname: String,
    val track: String, // "Health Informatics" or "Statistical Computing"
    val startYear: String
)

// 2. Grade Record Entity
@Entity(tableName = "grade_records")
data class GradeRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val courseCode: String,
    val courseName: String,
    val units: Double,
    val grade: String,         // "1.00", "1.25", ..., "4.00", "5.00", "INC", "DRP", "P"
    val academicYear: String,  // e.g. "AY 2022-2023 First Semester", "Credited Units"
    val isPEorNSTP: Boolean,
    val isGE: Boolean = false,
    val timestamp: Long = System.currentTimeMillis()
)

// 3. Calculator Draft Entity
@Entity(tableName = "calculator_drafts")
data class CalculatorDraftEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val draftName: String,
    val requirementsJson: String, // v1 JSON array or v2 JSON object with gradingScale + raw items
    val timestamp: Long = System.currentTimeMillis()
)

// Mapping helpers between Room entities and pure-Kotlin domain models
fun GradeRecordEntity.toDomain(): GradeEntry = GradeEntry(
    id = id,
    courseCode = courseCode,
    courseName = courseName,
    units = units,
    grade = grade,
    academicYear = academicYear,
    isPEorNSTP = isPEorNSTP,
    isGE = isGE,
    timestamp = timestamp
)

fun GradeEntry.toEntity(): GradeRecordEntity = GradeRecordEntity(
    id = id,
    courseCode = courseCode,
    courseName = courseName,
    units = units,
    grade = grade,
    academicYear = academicYear,
    isPEorNSTP = isPEorNSTP,
    isGE = isGE,
    timestamp = timestamp
)

fun UserProfileEntity.toBackup(): BackupProfile = BackupProfile(
    nickname = nickname,
    track = track,
    startYear = startYear
)

fun BackupProfile.toEntity(): UserProfileEntity = UserProfileEntity(
    id = 1,
    nickname = nickname,
    track = track,
    startYear = startYear
)

fun CalculatorDraftEntity.toBackup(): BackupDraftEntry = BackupDraftEntry(
    id = id,
    draftName = draftName,
    requirementsJson = requirementsJson,
    timestamp = timestamp
)

fun BackupDraftEntry.toEntity(): CalculatorDraftEntity = CalculatorDraftEntity(
    id = id,
    draftName = draftName,
    requirementsJson = requirementsJson,
    timestamp = timestamp
)

// DAOs
@Dao
interface UserProfileDao {
    @Query("SELECT * FROM user_profile WHERE id = 1 LIMIT 1")
    fun getUserProfileFlow(): Flow<UserProfileEntity?>

    @Query("SELECT * FROM user_profile WHERE id = 1 LIMIT 1")
    suspend fun getUserProfile(): UserProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdateProfile(profile: UserProfileEntity)

    @Query("DELETE FROM user_profile")
    suspend fun deleteAll()
}

@Dao
interface GradeRecordDao {
    @Query("SELECT * FROM grade_records ORDER BY timestamp DESC")
    fun getAllGradesFlow(): Flow<List<GradeRecordEntity>>

    @Query("SELECT * FROM grade_records ORDER BY timestamp DESC")
    suspend fun getAllGradesOnce(): List<GradeRecordEntity>

    @Query("SELECT COUNT(*) FROM grade_records")
    suspend fun getGradesCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGrade(gradeRecord: GradeRecordEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(records: List<GradeRecordEntity>)

    @Update
    suspend fun updateGrade(gradeRecord: GradeRecordEntity)

    @Query("DELETE FROM grade_records WHERE id = :id")
    suspend fun deleteGradeById(id: Int)

    @Query("DELETE FROM grade_records WHERE courseCode = :code")
    suspend fun deleteGradeByCode(code: String)

    @Query("DELETE FROM grade_records")
    suspend fun deleteAll()
}

@Dao
interface CalculatorDraftDao {
    @Query("SELECT * FROM calculator_drafts ORDER BY timestamp DESC")
    fun getAllDraftsFlow(): Flow<List<CalculatorDraftEntity>>

    @Query("SELECT * FROM calculator_drafts ORDER BY timestamp DESC")
    suspend fun getAllDraftsOnce(): List<CalculatorDraftEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDraft(draft: CalculatorDraftEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(drafts: List<CalculatorDraftEntity>)

    @Query("DELETE FROM calculator_drafts WHERE id = :id")
    suspend fun deleteDraftById(id: Int)

    @Query("DELETE FROM calculator_drafts")
    suspend fun deleteAll()
}

@Database(
    entities = [
        UserProfileEntity::class,
        GradeRecordEntity::class,
        CalculatorDraftEntity::class
    ],
    version = 2,
    exportSchema = true
)
abstract class IskolarZDatabase : RoomDatabase() {
    abstract val userProfileDao: UserProfileDao
    abstract val gradeRecordDao: GradeRecordDao
    abstract val calculatorDraftDao: CalculatorDraftDao

    companion object {
        const val DATABASE_NAME = "iskolarz_db"

        /**
         * Safe non-destructive migration from v1 to v2.
         * Adds `isGE` column to `grade_records` only if it is missing.
         */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                var hasIsGeColumn = false
                db.query("PRAGMA table_info(`grade_records`)").use { cursor ->
                    val nameIndex = cursor.getColumnIndex("name")
                    while (cursor.moveToNext()) {
                        if (nameIndex >= 0 && cursor.getString(nameIndex) == "isGE") {
                            hasIsGeColumn = true
                            break
                        }
                    }
                }
                if (!hasIsGeColumn) {
                    db.execSQL("ALTER TABLE `grade_records` ADD COLUMN `isGE` INTEGER NOT NULL DEFAULT 0")
                }

                // Ensure calculator_drafts exists if upgrading from an older schema without it
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `calculator_drafts` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `draftName` TEXT NOT NULL,
                        `requirementsJson` TEXT NOT NULL,
                        `timestamp` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        @Volatile
        private var INSTANCE: IskolarZDatabase? = null

        fun getDatabase(context: Context): IskolarZDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    IskolarZDatabase::class.java,
                    DATABASE_NAME
                )
                    .setJournalMode(JournalMode.WRITE_AHEAD_LOGGING)
                    .addMigrations(MIGRATION_1_2)
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
