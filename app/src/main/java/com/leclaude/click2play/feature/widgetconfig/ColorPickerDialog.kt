package com.leclaude.click2play.feature.widgetconfig

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberSliderState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.leclaude.click2play.R
import android.graphics.Color as AndroidColor

/**
 * Choix d'une couleur personnalisée par teinte, saturation et luminosité (TSL/HSV).
 */
@Composable
fun ColorPickerDialog(initialArgb: Int, onDismiss: () -> Unit, onConfirm: (Int) -> Unit) {
    val initialHsv =
        remember(initialArgb) { FloatArray(HSV_COMPONENTS).also { AndroidColor.colorToHSV(initialArgb, it) } }
    val hue = rememberSliderState(value = initialHsv[0], trackRange = 0f..MAX_HUE)
    val saturation = rememberSliderState(value = initialHsv[1])
    val brightness = rememberSliderState(value = initialHsv[2])
    val argb = AndroidColor.HSVToColor(floatArrayOf(hue.value, saturation.value, brightness.value))

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.config_custom_color)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(argb)),
                )
                Text(stringResource(R.string.color_hue), style = MaterialTheme.typography.labelMedium)
                Slider(state = hue, onValueChange = { hue.value = it })
                Text(stringResource(R.string.color_saturation), style = MaterialTheme.typography.labelMedium)
                Slider(state = saturation, onValueChange = { saturation.value = it })
                Text(stringResource(R.string.color_brightness), style = MaterialTheme.typography.labelMedium)
                Slider(state = brightness, onValueChange = { brightness.value = it })
            }
        },
        confirmButton = { TextButton(onClick = { onConfirm(argb) }) { Text(stringResource(R.string.action_ok)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } },
    )
}

/** Teinte maximale du modèle TSL (degrés). */
private const val MAX_HUE = 360f

/** Nombre de composantes d'une couleur TSL : teinte, saturation, luminosité. */
private const val HSV_COMPONENTS = 3
