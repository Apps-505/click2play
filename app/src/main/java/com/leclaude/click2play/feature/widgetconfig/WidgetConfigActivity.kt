package com.leclaude.click2play.feature.widgetconfig

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.core.net.toUri
import com.leclaude.click2play.ui.NotificationPermissionEffect
import com.leclaude.click2play.ui.theme.Click2PlayTheme
import dagger.hilt.android.AndroidEntryPoint

/**
 * Activité de configuration d'un widget.
 *
 * Ouverte par le système à la pose du widget, par l'option « Reconfigurer » du
 * lanceur (Android 12+), ou depuis l'application ([intent]).
 *
 * À la pose, le résultat `RESULT_CANCELED` (par défaut) annule l'ajout du widget ;
 * `RESULT_OK` est renvoyé après l'enregistrement.
 */
@AndroidEntryPoint
class WidgetConfigActivity : ComponentActivity() {
    private val viewModel: WidgetConfigViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val appWidgetId = viewModel.appWidgetId
        setResult(RESULT_CANCELED, resultIntent(appWidgetId))
        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish()
            return
        }

        enableEdgeToEdge()
        setContent {
            Click2PlayTheme {
                NotificationPermissionEffect()
                WidgetConfigRoute(
                    viewModel = viewModel,
                    onClose = ::finish,
                    onSaved = {
                        setResult(RESULT_OK, resultIntent(appWidgetId))
                        finish()
                    },
                )
            }
        }
    }

    private fun resultIntent(appWidgetId: Int) = Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)

    companion object {
        /** Intention pour modifier un widget existant depuis l'application. */
        fun intent(
            context: Context,
            appWidgetId: Int,
        ): Intent =
            Intent(context, WidgetConfigActivity::class.java)
                .setData("click2play://configure/$appWidgetId".toUri())
                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
    }
}
