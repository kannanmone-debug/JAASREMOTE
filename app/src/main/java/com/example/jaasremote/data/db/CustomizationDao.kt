package com.example.jaasremote.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface CustomizationDao {

    // --- Remote Profiles ---
    @Query("SELECT * FROM remote_profiles ORDER BY isDefault DESC, updatedAtMs ASC")
    fun observeProfiles(): Flow<List<RemoteProfileEntity>>

    @Query("SELECT * FROM remote_profiles ORDER BY isDefault DESC, updatedAtMs ASC")
    suspend fun getProfilesOnce(): List<RemoteProfileEntity>

    @Query("SELECT * FROM remote_profiles WHERE id = :profileId LIMIT 1")
    suspend fun getProfileById(profileId: String): RemoteProfileEntity?

    @Query("SELECT COUNT(*) FROM remote_profiles")
    suspend fun getProfileCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProfile(profile: RemoteProfileEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertProfilesIfAbsent(profiles: List<RemoteProfileEntity>)

    @Query("DELETE FROM remote_profiles WHERE id = :profileId")
    suspend fun deleteProfileById(profileId: String)

    @Query("UPDATE remote_profiles SET isDefault = CASE WHEN id = :profileId THEN 1 ELSE 0 END")
    suspend fun setDefaultProfile(profileId: String)

    // --- Custom Buttons ---
    @Query("SELECT * FROM custom_buttons WHERE profileId = :profileId ORDER BY positionOrder ASC, name ASC")
    fun observeCustomButtons(profileId: String): Flow<List<CustomButtonEntity>>

    @Query("SELECT * FROM custom_buttons WHERE profileId = :profileId ORDER BY positionOrder ASC, name ASC")
    suspend fun getCustomButtonsOnce(profileId: String): List<CustomButtonEntity>

    @Query("SELECT COALESCE(MAX(positionOrder), -1) FROM custom_buttons WHERE profileId = :profileId")
    suspend fun getMaxButtonOrder(profileId: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCustomButton(button: CustomButtonEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCustomButtons(buttons: List<CustomButtonEntity>)

    @Query("DELETE FROM custom_buttons WHERE id = :buttonId")
    suspend fun deleteCustomButton(buttonId: String)

    @Query("DELETE FROM custom_buttons WHERE profileId = :profileId")
    suspend fun deleteAllCustomButtonsForProfile(profileId: String)

    @Transaction
    suspend fun reorderCustomButtons(profileId: String, orderedIds: List<String>) {
        orderedIds.forEachIndexed { index, id ->
            updateButtonOrder(profileId, id, index)
        }
    }

    @Query("UPDATE custom_buttons SET positionOrder = :order WHERE profileId = :profileId AND id = :buttonId")
    suspend fun updateButtonOrder(profileId: String, buttonId: String, order: Int)

    @Transaction
    suspend fun deleteProfileWithButtons(profileId: String) {
        deleteAllCustomButtonsForProfile(profileId)
        deleteProfileById(profileId)
    }

    // --- Widget Configs ---
    @Query("SELECT * FROM widget_configs WHERE appWidgetId = :appWidgetId LIMIT 1")
    suspend fun getWidgetConfig(appWidgetId: Int): WidgetConfigEntity?

    @Query("SELECT * FROM widget_configs")
    suspend fun getAllWidgetConfigs(): List<WidgetConfigEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWidgetConfig(config: WidgetConfigEntity)

    @Query("DELETE FROM widget_configs WHERE appWidgetId = :appWidgetId")
    suspend fun deleteWidgetConfig(appWidgetId: Int)
}
