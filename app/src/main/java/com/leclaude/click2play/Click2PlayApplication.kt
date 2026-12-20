package com.leclaude.click2play

import android.app.Application
import dagger.hilt.android.HiltAndroidApp

/** Point d'entrée de l'application ; initialise le graphe de dépendances Hilt. */
@HiltAndroidApp
class Click2PlayApplication : Application()
