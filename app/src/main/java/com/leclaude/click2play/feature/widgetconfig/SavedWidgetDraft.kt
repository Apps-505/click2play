package com.leclaude.click2play.feature.widgetconfig

import androidx.lifecycle.SavedStateHandle
import com.leclaude.click2play.domain.model.WidgetIcon

/**
 * Réglages pas encore enregistrés, confiés à Android : il les rend si l'application a été fermée en arrière-plan,
 * et les oublie quand l'écran est quitté.
 */
internal class SavedWidgetDraft(private val handle: SavedStateHandle) {
    fun read(): WidgetConfigDraft? {
        val name = handle.get<String>(KEY_NAME)
        val color = handle.get<Int>(KEY_COLOR)
        val clipIds = handle.get<LongArray>(KEY_CLIPS)
        if (name == null || color == null || clipIds == null) return null
        return WidgetConfigDraft(name, readIcon(), color, clipIds.toList())
    }

    fun write(draft: WidgetConfigDraft) {
        handle[KEY_NAME] = draft.name
        handle[KEY_EMOJI] = (draft.icon as? WidgetIcon.Emoji)?.id
        handle[KEY_IMAGE] = (draft.icon as? WidgetIcon.Custom)?.fileName
        handle[KEY_COLOR] = draft.backgroundColorArgb
        handle[KEY_CLIPS] = draft.clipIds.toLongArray()
    }

    private fun readIcon(): WidgetIcon = handle.get<String>(KEY_EMOJI)?.let(WidgetIcon::Emoji)
        ?: handle.get<String>(KEY_IMAGE)?.let(WidgetIcon::Custom)
        ?: WidgetIcon.AppIcon

    private companion object {
        const val KEY_NAME = "draftName"
        const val KEY_EMOJI = "draftEmoji"
        const val KEY_IMAGE = "draftImage"
        const val KEY_COLOR = "draftColor"
        const val KEY_CLIPS = "draftClips"
    }
}
