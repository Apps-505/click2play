package com.leclaude.click2play.data.di

import android.content.Context
import androidx.room.Room
import com.leclaude.click2play.data.local.ALL_MIGRATIONS
import com.leclaude.click2play.data.local.Click2PlayDatabase
import com.leclaude.click2play.data.local.dao.AudioClipDao
import com.leclaude.click2play.data.local.dao.WidgetDao
import com.leclaude.click2play.data.repository.DefaultAudioLibraryRepository
import com.leclaude.click2play.data.repository.DefaultWidgetRepository
import com.leclaude.click2play.domain.repository.AudioLibraryRepository
import com.leclaude.click2play.domain.repository.WidgetRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/** Fournit la base de données et ses DAO. */
@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {
    @Provides
    @Singleton
    fun provideDatabase(
        @ApplicationContext context: Context,
    ): Click2PlayDatabase =
        Room
                .databaseBuilder(context, Click2PlayDatabase::class.java, Click2PlayDatabase.NAME)
                .apply { ALL_MIGRATIONS.forEach { addMigrations(it) } }
                .build()

    @Provides
    fun provideAudioClipDao(db: Click2PlayDatabase): AudioClipDao = db.audioClipDao()

    @Provides
    fun provideWidgetDao(db: Click2PlayDatabase): WidgetDao = db.widgetDao()
}

/** Associe les interfaces du domaine à leurs implémentations. */
@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {
    @Binds
    abstract fun bindAudioLibraryRepository(impl: DefaultAudioLibraryRepository): AudioLibraryRepository

    @Binds
    abstract fun bindWidgetRepository(impl: DefaultWidgetRepository): WidgetRepository
}
