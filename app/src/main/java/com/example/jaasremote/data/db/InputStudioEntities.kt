package com.example.jaasremote.data.db

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

/**
 * Room v3 entity storing Keyboard & Mouse Studio profiles.
 * Added via non-destructive MIGRATION_2_3; preserves all P1–P5 tables intact.
 */
@Entity(tableName = "input_profiles")
data class InputProfileEntity(
    @PrimaryKey val id: String,
    val name: String,
    val isDefault: Boolean,
    val isBuiltIn: Boolean,
    val activeKeyboardLayout: String,
    val activeMouseMode: String,
    val keyboardConfigJson: String,
    val mouseConfigJson: String,
    val customButtonsJson: String,
    val updatedAtMs: Long,
)

@Dao
interface InputStudioDao {
    @Query("SELECT * FROM input_profiles ORDER BY isDefault DESC, isBuiltIn DESC, name ASC")
    fun observeProfiles(): Flow<List<InputProfileEntity>>

    @Query("SELECT * FROM input_profiles ORDER BY isDefault DESC, isBuiltIn DESC, name ASC")
    suspend fun getProfilesOnce(): List<InputProfileEntity>

    @Query("SELECT * FROM input_profiles WHERE id = :id LIMIT 1")
    suspend fun getProfileById(id: String): InputProfileEntity?

    @Query("SELECT COUNT(*) FROM input_profiles")
    suspend fun getProfileCount(): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIfAbsent(profiles: List<InputProfileEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProfile(profile: InputProfileEntity)

    @Query("DELETE FROM input_profiles WHERE id = :id")
    suspend fun deleteProfile(id: String)

    @Query("UPDATE input_profiles SET isDefault = CASE WHEN id = :id THEN 1 ELSE 0 END")
    suspend fun markDefault(id: String)

    @Transaction
    suspend fun setDefaultProfile(id: String) {
        markDefault(id)
    }
}
