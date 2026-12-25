package com.leclaude.click2play.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import com.leclaude.click2play.data.local.entity.AudioClipEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface AudioClipDao {
    @Query("SELECT * FROM audio_clips")
    fun observeAll(): Flow<List<AudioClipEntity>>

    @Query("SELECT * FROM audio_clips WHERE id = :id")
    suspend fun getById(id: Long): AudioClipEntity?

    @Query("SELECT display_name FROM audio_clips")
    suspend fun getAllNames(): List<String>

    @Query("SELECT * FROM audio_clips WHERE size_bytes = :sizeBytes")
    suspend fun getBySize(sizeBytes: Long): List<AudioClipEntity>

    @Insert
    suspend fun insert(clip: AudioClipEntity): Long

    @Query("UPDATE audio_clips SET display_name = :name WHERE id = :id")
    suspend fun rename(id: Long, name: String)

    @Query("UPDATE audio_clips SET emoji = :emoji WHERE id = :id")
    suspend fun setEmoji(id: Long, emoji: String)

    @Query("SELECT DISTINCT emoji FROM audio_clips WHERE emoji IS NOT NULL")
    suspend fun getUsedEmojis(): List<String>

    @Query("SELECT id FROM audio_clips WHERE emoji IS NULL")
    suspend fun getIdsWithoutEmoji(): List<Long>

    @Delete
    suspend fun delete(clip: AudioClipEntity)

    /**
     * Noms (distincts) des widgets dont la playlist contient ce clip.
     * Un widget sans nom est désigné par le nom de son premier fichier.
     */
    @Query(
        """
        SELECT DISTINCT CASE WHEN TRIM(w.name) = '' THEN
                   (SELECT a.display_name FROM widget_items f
                    INNER JOIN audio_clips a ON a.id = f.clip_id
                    WHERE f.app_widget_id = w.app_widget_id
                    ORDER BY f.position LIMIT 1)
               ELSE w.name END AS label
        FROM widgets w
        INNER JOIN widget_items i ON i.app_widget_id = w.app_widget_id
        WHERE i.clip_id = :clipId
        ORDER BY label
        """,
    )
    suspend fun getWidgetNamesUsing(clipId: Long): List<String>
}
