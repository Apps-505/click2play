package com.leclaude.click2play

import android.app.Application
import android.util.Log
import com.leclaude.click2play.core.di.ApplicationScope
import com.leclaude.click2play.di.appModules
import com.leclaude.click2play.domain.repository.AudioLibraryRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import org.koin.android.ext.android.get
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.GlobalContext
import org.koin.core.context.startKoin
import org.koin.core.qualifier.named

/** Point d'entrée de l'application ; démarre l'injection de dépendances (Koin). */
class Click2PlayApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        // Robolectric recrée l'Application à chaque test dans le même processus : Koin n'est démarré qu'une fois.
        if (GlobalContext.getOrNull() == null) {
            startKoin {
                androidContext(this@Click2PlayApplication)
                modules(appModules)
            }
            assignMissingEmojis()
        }
    }

    /** Sons importés avant la 1.5.0. Une erreur est sans gravité : nouvel essai au prochain lancement. */
    @Suppress("TooGenericExceptionCaught") // Sans gravité : nouvel essai au prochain lancement.
    private fun assignMissingEmojis() {
        val library: AudioLibraryRepository = get()
        get<CoroutineScope>(named<ApplicationScope>()).launch {
            try {
                library.assignMissingEmojis()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w("Click2PlayApplication", "Cannot assign emojis", e)
            }
        }
    }
}
