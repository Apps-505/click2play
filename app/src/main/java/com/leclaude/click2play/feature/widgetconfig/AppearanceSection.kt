package com.leclaude.click2play.feature.widgetconfig

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.leclaude.click2play.R
import com.leclaude.click2play.core.util.ColorUtils
import com.leclaude.click2play.domain.model.WidgetIcon
import com.leclaude.click2play.ui.components.WidgetPreview
import java.io.File

/** Aspect du widget : aperçu, nom, icône et fond. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun AppearanceSection(
    state: WidgetConfigUiState,
    iconFile: File?,
    onNameChange: (String) -> Unit,
    onUseAppIcon: () -> Unit,
    onPickEmoji: () -> Unit,
    onPickIcon: () -> Unit,
    onColorChange: (Int) -> Unit,
    onCustomColor: () -> Unit,
) {
    Box(Modifier.padding(16.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                WidgetPreview(
                    name = state.name,
                    backgroundArgb = state.backgroundColorArgb,
                    iconFile = iconFile,
                    emojiId = (state.icon as? WidgetIcon.Emoji)?.id,
                    size = 88.dp,
                )
                OutlinedTextField(
                    value = state.name,
                    onValueChange = onNameChange,
                    label = { Text(stringResource(R.string.config_name_optional)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    modifier = Modifier.weight(1f),
                )
            }

            Text(stringResource(R.string.config_icon), style = MaterialTheme.typography.titleMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = state.icon is WidgetIcon.AppIcon,
                    onClick = onUseAppIcon,
                    label = { Text(stringResource(R.string.config_icon_app)) },
                )
                FilterChip(
                    selected = state.icon is WidgetIcon.Emoji,
                    onClick = onPickEmoji,
                    label = { Text(stringResource(R.string.config_icon_emoji)) },
                )
                FilterChip(
                    selected = state.icon is WidgetIcon.Custom,
                    onClick = onPickIcon,
                    label = {
                        val isCustom = state.icon is WidgetIcon.Custom
                        Text(stringResource(if (isCustom) R.string.config_icon_change else R.string.config_icon_custom))
                    },
                )
            }

            Text(stringResource(R.string.config_background), style = MaterialTheme.typography.titleMedium)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ColorUtils.PALETTE.forEach { argb ->
                    ColorSwatch(argb, selected = argb == state.backgroundColorArgb) { onColorChange(argb) }
                }
                val isCustom = state.backgroundColorArgb !in ColorUtils.PALETTE
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(
                            if (isCustom) {
                                Color(
                                    state.backgroundColorArgb,
                                )
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant
                            },
                        ).border(
                            width = if (isCustom) 3.dp else 1.dp,
                            color = MaterialTheme.colorScheme.outline,
                            shape = CircleShape,
                        ).clickable(onClick = onCustomColor),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Rounded.Palette,
                        contentDescription = stringResource(R.string.config_custom_color),
                        tint = if (isCustom) {
                            Color(
                                ColorUtils.contentColorFor(state.backgroundColorArgb),
                            )
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
                }
            }
        }
    }
    HorizontalDivider()
}

@Composable
private fun ColorSwatch(argb: Int, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(Color(argb))
            .border(if (selected) 3.dp else 1.dp, MaterialTheme.colorScheme.outline, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (selected) {
            Icon(Icons.Rounded.Check, contentDescription = null, tint = Color(ColorUtils.contentColorFor(argb)))
        }
    }
}
