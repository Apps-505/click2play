package com.leclaude.click2play.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import com.leclaude.click2play.data.local.entity.AudioClipEntity
import com.leclaude.click2play.data.local.entity.WidgetEntity
import com.leclaude.click2play.data.local.entity.WidgetItemEntity
import com.leclaude.click2play.data.local.entity.WidgetWithCount
import kotlinx.coroutines.flow.Flow

@Dao
abstract class WidgetDao {
    @Query(
        """
        SELECT w.app_widget_id, w.name, w.icon_file_name, w.background_color, w.shape,
               (SELECT COUNT(*) FROM widget_items c WHERE c.app_widget_id = w.app_widget_id) AS clip_count,
               (SELECT a.display_name FROM widget_items f
                INNER JOIN audio_clips a ON a.id = f.clip_id
                WHERE f.app_widget_id = w.app_widget_id
                ORDER BY f.position LIMIT 1) AS first_clip_name
        FROM widgets w
        ORDER BY w.app_widget_id
        """,
    )
    abstract fun observeAllWithCount(): Flow<List<WidgetWithCount>>

    @Query("SELECT * FROM widgets WHERE app_widget_id = :id")
    abstract fun observe(id: Int): Flow<WidgetEntity?>

    @Query("SELECT * FROM widgets WHERE app_widget_id = :id")
    abstract suspend fun get(id: Int): WidgetEntity?

    /** Playlist ordonnée ; un clip présent deux fois est renvoyé deux fois. */
    @Query(
        """
        SELECT a.* FROM widget_items i
        INNER JOIN audio_clips a ON a.id = i.clip_id
        WHERE i.app_widget_id = :id
        ORDER BY i.position
        """,
    )
    abstract suspend fun getPlaylist(id: Int): List<AudioClipEntity>

    /** Version observable de [getPlaylist] (se met à jour si un clip est renommé). */
    @Query(
        """
        SELECT a.* FROM widget_items i
        INNER JOIN audio_clips a ON a.id = i.clip_id
        WHERE i.app_widget_id = :id
        ORDER BY i.position
        """,
    )
    abstract fun observePlaylist(id: Int): Flow<List<AudioClipEntity>>

    @Upsert
    abstract suspend fun upsert(widget: WidgetEntity)

    @Query("DELETE FROM widget_items WHERE app_widget_id = :id")
    abstract suspend fun deleteItems(id: Int)

    @Insert
    abstract suspend fun insertItems(items: List<WidgetItemEntity>)

    /** Remplace atomiquement la configuration et la playlist d'un widget. */
    @Transaction
    open suspend fun replace(
        widget: WidgetEntity,
        clipIds: List<Long>,
    ) {
        upsert(widget)
        deleteItems(widget.appWidgetId)
        insertItems(
            clipIds.mapIndexed { index, clipId ->
                WidgetItemEntity(appWidgetId = widget.appWidgetId, clipId = clipId, position = index)
            },
        )
    }

    @Query("SELECT * FROM widgets WHERE app_widget_id IN (:ids)")
    abstract suspend fun getAll(ids: Collection<Int>): List<WidgetEntity>

    @Query("SELECT * FROM widgets WHERE app_widget_id NOT IN (:ids)")
    abstract suspend fun getAllExcept(ids: Collection<Int>): List<WidgetEntity>

    @Query("DELETE FROM widgets WHERE app_widget_id IN (:ids)")
    abstract suspend fun delete(ids: Collection<Int>)

    @Query("SELECT COUNT(*) FROM widgets WHERE icon_file_name = :fileName")
    abstract suspend fun countIconUsages(fileName: String): Int
}
