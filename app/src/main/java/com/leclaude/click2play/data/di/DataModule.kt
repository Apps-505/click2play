package com.leclaude.click2play.data.di

import androidx.room.Room
import com.leclaude.click2play.core.di.IoDispatcher
import com.leclaude.click2play.data.local.ALL_MIGRATIONS
import com.leclaude.click2play.data.local.Click2PlayDatabase
import com.leclaude.click2play.data.repository.DefaultAudioLibraryRepository
import com.leclaude.click2play.data.repository.DefaultSettingsRepository
import com.leclaude.click2play.data.repository.DefaultWidgetRepository
import com.leclaude.click2play.data.storage.AppFileStorage
import com.leclaude.click2play.domain.repository.AudioLibraryRepository
import com.leclaude.click2play.domain.repository.SettingsRepository
import com.leclaude.click2play.domain.repository.WidgetRepository
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.dsl.bind
import org.koin.core.module.dsl.singleOf
import org.koin.core.qualifier.named
import org.koin.dsl.module

/** Fournit la base de données et ses DAO. */
val databaseModule =
    module {
        single {
            Room
                .databaseBuilder(androidContext(), Click2PlayDatabase::class.java, Click2PlayDatabase.NAME)
                .apply { ALL_MIGRATIONS.forEach { addMigrations(it) } }
                .build()
        }
        factory { get<Click2PlayDatabase>().audioClipDao() }
        factory { get<Click2PlayDatabase>().widgetDao() }
    }

/** Associe les interfaces du domaine à leurs implémentations, et fournit le stockage de fichiers. */
val repositoryModule =
    module {
        singleOf(::AppFileStorage)
        singleOf(::DefaultSettingsRepository) { bind<SettingsRepository>() }
        single<AudioLibraryRepository> {
            DefaultAudioLibraryRepository(
                dao = get(),
                storage = get(),
                inspector = get(),
                trimmer = get(),
                io = get(named<IoDispatcher>()),
            )
        }
        single<WidgetRepository> {
            DefaultWidgetRepository(
                dao = get(),
                storage = get(),
                io = get(named<IoDispatcher>()),
            )
        }
    }
