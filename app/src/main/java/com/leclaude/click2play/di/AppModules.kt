package com.leclaude.click2play.di

import com.leclaude.click2play.core.di.coroutinesModule
import com.leclaude.click2play.data.di.databaseModule
import com.leclaude.click2play.data.di.repositoryModule
import com.leclaude.click2play.feature.di.viewModelModule
import com.leclaude.click2play.media.di.mediaModule
import com.leclaude.click2play.widget.widgetModule

/** Tous les modules Koin de l'application, chargés au démarrage par `Click2PlayApplication`. */
val appModules =
    listOf(
        coroutinesModule,
        databaseModule,
        repositoryModule,
        mediaModule,
        widgetModule,
        viewModelModule,
    )
