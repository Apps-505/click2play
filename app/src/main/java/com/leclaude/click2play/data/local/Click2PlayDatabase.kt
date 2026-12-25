package com.leclaude.click2play.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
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
    version = 3,
    exportSchema = true,
)
abstract class Click2PlayDatabase : RoomDatabase() {
    abstract fun audioClipDao(): AudioClipDao

    abstract fun widgetDao(): WidgetDao

    companion object {
        const val NAME = "click2play.db"
    }
}

/** Version 1 → 2 : forme du widget (carré arrondi par défaut pour les widgets existants). */
val MIGRATION_1_2: Migration =
    object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE widgets ADD COLUMN shape TEXT NOT NULL DEFAULT 'ROUNDED_SQUARE'")
        }
    }

/** Version 2 → 3 : emojis des sons (attribués au lancement suivant) et des widgets (aucun). */
val MIGRATION_2_3: Migration =
    object : Migration(2, 3) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE audio_clips ADD COLUMN emoji TEXT")
            db.execSQL("ALTER TABLE widgets ADD COLUMN icon_emoji TEXT")
        }
    }

/** Toutes les migrations, dans l'ordre. */
val ALL_MIGRATIONS: Array<Migration> = arrayOf(MIGRATION_1_2, MIGRATION_2_3)
