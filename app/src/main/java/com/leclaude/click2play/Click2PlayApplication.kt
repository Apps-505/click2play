package com.leclaude.click2play

import android.app.Application
import com.leclaude.click2play.di.appModules
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.GlobalContext
import org.koin.core.context.startKoin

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
        }
    }
}
