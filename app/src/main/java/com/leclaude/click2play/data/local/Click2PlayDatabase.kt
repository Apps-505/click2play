package com.leclaude.click2play.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import com.leclaude.click2play.data.local.dao.AudioClipDao
import com.leclaude.click2play.data.local.dao.WidgetDao
import com.leclaude.click2play.data.local.entity.AudioClipEntity
import com.leclaude.click2play.data.local.entity.WidgetEntity
import com.leclaude.click2play.data.local.entity.WidgetItemEntity

/**
 * Base de données locale.
 *
 * Toute évolution du schéma doit incrémenter [version] et fournir une migration
 * (ou une `AutoMigration`) ; les schémas sont exportés dans `app/schemas/`.
 */
@Database(
    entities = [AudioClipEntity::class, WidgetEntity::class, WidgetItemEntity::class],
    version = 1,
    exportSchema = true,
)
abstract class Click2PlayDatabase : RoomDatabase() {
    abstract fun audioClipDao(): AudioClipDao
    abstract fun widgetDao(): WidgetDao

    companion object {
        const val NAME = "click2play.db"
    }
}
