package com.leclaude.click2play.data.local

import com.leclaude.click2play.data.local.entity.AudioClipEntity
import com.leclaude.click2play.data.local.entity.WidgetEntity
import com.leclaude.click2play.data.local.entity.WidgetWithCount
import com.leclaude.click2play.domain.model.AudioClip
import com.leclaude.click2play.domain.model.WidgetIcon
import com.leclaude.click2play.domain.model.WidgetSettings
import com.leclaude.click2play.domain.model.WidgetShape
import com.leclaude.click2play.domain.model.WidgetSummary

// Conversions entre entités Room et modèles du domaine.

fun AudioClipEntity.toDomain() =
    AudioClip(
        id = id,
        displayName = displayName,
        fileName = fileName,
        mimeType = mimeType,
        durationMs = durationMs,
        sizeBytes = sizeBytes,
        importedAtEpochMs = importedAtEpochMs,
    )

fun iconFromFileName(fileName: String?): WidgetIcon = fileName?.let { WidgetIcon.Custom(it) } ?: WidgetIcon.AppIcon

fun WidgetIcon.toFileName(): String? = (this as? WidgetIcon.Custom)?.fileName

/** Valeur inconnue (ex. base plus récente) : carré arrondi. */
fun shapeFromName(name: String): WidgetShape =
    WidgetShape.entries.firstOrNull { it.name == name } ?: WidgetShape.ROUNDED_SQUARE

fun WidgetEntity.toDomain(playlist: List<AudioClip>) =
    WidgetSettings(
        appWidgetId = appWidgetId,
        name = name,
        icon = iconFromFileName(iconFileName),
        backgroundColorArgb = backgroundColorArgb,
        shape = shapeFromName(shape),
        playlist = playlist,
    )

fun WidgetSettings.toEntity() =
    WidgetEntity(
        appWidgetId = appWidgetId,
        name = name.trim(),
        iconFileName = icon.toFileName(),
        backgroundColorArgb = backgroundColorArgb,
        shape = shape.name,
    )

fun WidgetWithCount.toDomain() =
    WidgetSummary(
        appWidgetId = appWidgetId,
        name = name,
        icon = iconFromFileName(iconFileName),
        backgroundColorArgb = backgroundColorArgb,
        shape = shapeFromName(shape),
        clipCount = clipCount,
        firstClipName = firstClipName,
    )
