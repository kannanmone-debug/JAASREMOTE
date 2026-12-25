package com.example.jaasremote.data.db

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "remote_profiles")
data class RemoteProfileEntity(
    @PrimaryKey val id: String,
    val name: String,
    val isDefault: Boolean,
    val isBuiltIn: Boolean,
    val uiStyle: String,
    val layoutPreset: String,
    val hiddenButtonsCsv: String,
    val dpadEnabled: Boolean,
    val navRowEnabled: Boolean,
    val audioRowEnabled: Boolean,
    val buttonSizeScale: Float,
    val buttonSpacingDp: Int,
    val cornerRadiusDp: Int,
    val buttonTransparency: Float,
    val glassBlurDp: Int,
    val glowIntensity: Float,
    val backgroundStyle: String,
    val accentColorHex: String,
    val iconSizeScale: Float,
    val showLabels: Boolean,
    val dpadScale: Float,
    val slotOrderCsv: String,
    val updatedAtMs: Long,
)

@Entity(
    tableName = "custom_buttons",
    indices = [Index(value = ["profileId", "positionOrder"])],
)
data class CustomButtonEntity(
    @PrimaryKey val id: String,
    val profileId: String,
    val name: String,
    val label: String,
    val icon: String,
    val colorHex: String,
    val sizeScale: Float,
    val shape: String,
    val positionOrder: Int,
    val tapAction: String,
    val tapAppPackage: String?,
    val longPressAction: String,
    val longPressAppPackage: String?,
)

@Entity(tableName = "widget_configs")
data class WidgetConfigEntity(
    @PrimaryKey val appWidgetId: Int,
    val widgetType: String,
    val appearance: String,
    val accentColorHex: String,
    val selectedButtonsCsv: String,
    val selectedAppPackagesCsv: String,
    val updatedAtMs: Long,
)
