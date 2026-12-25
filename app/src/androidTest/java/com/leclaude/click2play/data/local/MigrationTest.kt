package com.leclaude.click2play.data.local

import androidx.room.testing.MigrationTestHelper
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Vérifie les migrations de la base à partir des schémas exportés dans `app/schemas/`.
 */
@RunWith(AndroidJUnit4::class)
class MigrationTest {
    @get:Rule
    val helper =
        MigrationTestHelper(
            InstrumentationRegistry.getInstrumentation(),
            Click2PlayDatabase::class.java,
        )

    @Test
    fun migrate1To2_keepsWidgetsAndDefaultsToRoundedSquare() {
        helper.createDatabase(DB_NAME, 1).use { db ->
            db.execSQL(
                "INSERT INTO widgets (app_widget_id, name, icon_file_name, background_color) " +
                    "VALUES (5, 'Jingles', NULL, -16777216)",
            )
        }

        helper.runMigrationsAndValidate(DB_NAME, 2, true, MIGRATION_1_2).use { db ->
            db.query("SELECT name, shape FROM widgets WHERE app_widget_id = 5").use { cursor ->
                assertThat(cursor.moveToFirst()).isTrue()
                assertThat(cursor.getString(0)).isEqualTo("Jingles")
                assertThat(cursor.getString(1)).isEqualTo("ROUNDED_SQUARE")
            }
        }
    }

    @Test
    fun migrate2To3_keepsSoundsAndWidgetsWithoutEmoji() {
        helper.createDatabase(DB_NAME, 2).use { db ->
            db.execSQL(
                "INSERT INTO audio_clips " +
                    "(id, display_name, file_name, mime_type, duration_ms, size_bytes, imported_at) " +
                    "VALUES (3, 'Buzzer', 'a.mp3', 'audio/mpeg', 1000, 10, 20)",
            )
            db.execSQL(
                "INSERT INTO widgets (app_widget_id, name, icon_file_name, background_color, shape) " +
                    "VALUES (5, 'Jingles', 'photo.png', -16777216, 'CIRCLE')",
            )
        }

        helper.runMigrationsAndValidate(DB_NAME, 3, true, MIGRATION_2_3).use { db ->
            db.query("SELECT display_name, imported_at, emoji FROM audio_clips WHERE id = 3").use { cursor ->
                assertThat(cursor.moveToFirst()).isTrue()
                assertThat(cursor.getString(0)).isEqualTo("Buzzer")
                assertThat(cursor.getLong(1)).isEqualTo(20)
                assertThat(cursor.isNull(2)).isTrue()
            }
            db.query("SELECT icon_file_name, icon_emoji FROM widgets WHERE app_widget_id = 5").use { cursor ->
                assertThat(cursor.moveToFirst()).isTrue()
                assertThat(cursor.getString(0)).isEqualTo("photo.png")
                assertThat(cursor.isNull(1)).isTrue()
            }
        }
    }

    private companion object {
        const val DB_NAME = "migration-test"
    }
}
