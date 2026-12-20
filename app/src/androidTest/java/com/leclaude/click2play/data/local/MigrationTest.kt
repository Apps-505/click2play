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

    private companion object {
        const val DB_NAME = "migration-test"
    }
}
