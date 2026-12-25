package com.leclaude.click2play.data.local

import com.leclaude.click2play.data.local.entity.AudioClipEntity
import com.leclaude.click2play.data.local.entity.WidgetEntity
import com.leclaude.click2play.data.local.entity.WidgetWithCount
import com.leclaude.click2play.domain.model.AudioClip
import com.leclaude.click2play.domain.model.WidgetIcon
import com.leclaude.click2play.domain.model.WidgetSettings
import com.leclaude.click2play.domain.model.WidgetSummary

// Conversions entre entités Room et modèles du domaine.

fun AudioClipEntity.toDomain() = AudioClip(
    id = id,
    displayName = displayName,
    fileName = fileName,
    mimeType = mimeType,
    durationMs = durationMs,
    sizeBytes = sizeBytes,
    importedAtEpochMs = importedAtEpochMs,
    emoji = emoji,
)

fun widgetIcon(fileName: String?, emoji: String?): WidgetIcon =
    fileName?.let { WidgetIcon.Custom(it) } ?: emoji?.let { WidgetIcon.Emoji(it) } ?: WidgetIcon.AppIcon

fun WidgetIcon.toFileName(): String? = (this as? WidgetIcon.Custom)?.fileName

fun WidgetEntity.toDomain(playlist: List<AudioClip>) = WidgetSettings(
    appWidgetId = appWidgetId,
    name = name,
    icon = widgetIcon(iconFileName, iconEmoji),
    backgroundColorArgb = backgroundColorArgb,
    playlist = playlist,
)

fun WidgetSettings.toEntity() = WidgetEntity(
    appWidgetId = appWidgetId,
    name = name.trim(),
    iconFileName = icon.toFileName(),
    backgroundColorArgb = backgroundColorArgb,
    shape = WidgetEntity.UNUSED_SHAPE,
    iconEmoji = (icon as? WidgetIcon.Emoji)?.id,
)

fun WidgetWithCount.toDomain() = WidgetSummary(
    appWidgetId = appWidgetId,
    name = name,
    icon = widgetIcon(iconFileName, iconEmoji),
    backgroundColorArgb = backgroundColorArgb,
    clipCount = clipCount,
    firstClipName = firstClipName,
)
