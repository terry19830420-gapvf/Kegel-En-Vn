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
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "user_profile")
data class UserProfileEntity(
    @PrimaryKey val id: Int = 1,
    val displayName: String = "",
    val preferredLanguage: String = AppLanguage.EN.code,
    val showSecondarySubtitle: Boolean = true,
    val dailyGoalSessions: Int = 2,
    val hapticsEnabled: Boolean = true,
    val soundEnabled: Boolean = false,
    val preferredRoutineId: String = "gentle_awakening",
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "training_sessions")
data class TrainingSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val routineId: String,
    val routineName: String,
    val dateKey: String,
    val completedReps: Int,
    val durationSeconds: Int,
    val squeezeSeconds: Int,
    val holdSeconds: Int,
    val relaxSeconds: Int,
    val feeling: String,
    val note: String? = null,
    val createdAtMillis: Long,
    val updatedAtMillis: Long
)

@Dao
interface SenCoreDao {
    @Query("SELECT * FROM user_profile WHERE id = 1 LIMIT 1")
    fun observeProfile(): Flow<UserProfileEntity?>

    @Query("SELECT * FROM user_profile WHERE id = 1 LIMIT 1")
    suspend fun getProfile(): UserProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProfile(profile: UserProfileEntity)

    @Query("SELECT * FROM training_sessions ORDER BY createdAtMillis DESC")
    fun observeSessions(): Flow<List<TrainingSessionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(session: TrainingSessionEntity): Long

    @Query(
        "UPDATE training_sessions " +
            "SET feeling = :feeling, note = :note, updatedAtMillis = :updatedAtMillis " +
            "WHERE id = :id"
    )
    suspend fun updateSessionReflection(
        id: Long,
        feeling: String,
        note: String?,
        updatedAtMillis: Long
    )

    @Query("DELETE FROM training_sessions WHERE id = :id")
    suspend fun deleteSessionById(id: Long)
}

@Database(
    entities = [UserProfileEntity::class, TrainingSessionEntity::class],
    version = 1,
    exportSchema = false
)
abstract class SenCoreDatabase : RoomDatabase() {
    abstract fun senCoreDao(): SenCoreDao

    companion object {
        @Volatile
        private var INSTANCE: SenCoreDatabase? = null

        fun getInstance(context: Context): SenCoreDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    SenCoreDatabase::class.java,
                    "sencore_local.db"
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
    }
}
