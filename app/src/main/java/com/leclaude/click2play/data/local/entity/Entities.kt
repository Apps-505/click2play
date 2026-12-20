package com.leclaude.click2play.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/** Fichier audio importé (table `audio_clips`). */
@Entity(tableName = "audio_clips")
data class AudioClipEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "display_name") val displayName: String,
    @ColumnInfo(name = "file_name") val fileName: String,
    @ColumnInfo(name = "mime_type") val mimeType: String?,
    @ColumnInfo(name = "duration_ms") val durationMs: Long,
    @ColumnInfo(name = "size_bytes") val sizeBytes: Long,
    @ColumnInfo(name = "imported_at") val importedAtEpochMs: Long,
)

/**
 * Configuration d'un widget (table `widgets`).
 *
 * @property name nom facultatif (chaîne vide si absent).
 * @property iconFileName nom du fichier d'icône personnalisée, ou `null` pour l'icône de l'application.
 * @property shape nom d'une valeur de [com.leclaude.click2play.domain.model.WidgetShape] (ajouté en version 2).
 */
@Entity(tableName = "widgets")
data class WidgetEntity(
    @PrimaryKey @ColumnInfo(name = "app_widget_id") val appWidgetId: Int,
    val name: String,
    @ColumnInfo(name = "icon_file_name") val iconFileName: String?,
    @ColumnInfo(name = "background_color") val backgroundColorArgb: Int,
    val shape: String,
)

/**
 * Élément de playlist d'un widget (table `widget_items`).
 *
 * - Suppression du widget : ses éléments sont supprimés (CASCADE).
 * - Suppression d'un clip utilisé : refusée par la base (RESTRICT), en plus du contrôle applicatif.
 * - Les doublons sont autorisés : la clé est un identifiant propre, l'ordre est donné par [position].
 */
@Entity(
    tableName = "widget_items",
    foreignKeys = [
        ForeignKey(
            entity = WidgetEntity::class,
            parentColumns = ["app_widget_id"],
            childColumns = ["app_widget_id"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = AudioClipEntity::class,
            parentColumns = ["id"],
            childColumns = ["clip_id"],
            onDelete = ForeignKey.RESTRICT,
        ),
    ],
    indices = [Index("app_widget_id"), Index("clip_id")],
)
data class WidgetItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "app_widget_id") val appWidgetId: Int,
    @ColumnInfo(name = "clip_id") val clipId: Long,
    val position: Int,
)

/** Projection : widget, nombre d'éléments de sa playlist et nom du premier fichier. */
data class WidgetWithCount(
    @ColumnInfo(name = "app_widget_id") val appWidgetId: Int,
    val name: String,
    @ColumnInfo(name = "icon_file_name") val iconFileName: String?,
    @ColumnInfo(name = "background_color") val backgroundColorArgb: Int,
    val shape: String,
    @ColumnInfo(name = "clip_count") val clipCount: Int,
    @ColumnInfo(name = "first_clip_name") val firstClipName: String?,
)
