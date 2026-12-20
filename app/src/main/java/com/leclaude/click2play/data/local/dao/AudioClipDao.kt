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

    @Insert
    suspend fun insert(clip: AudioClipEntity): Long

    @Query("UPDATE audio_clips SET display_name = :name WHERE id = :id")
    suspend fun rename(id: Long, name: String)

    @Delete
    suspend fun delete(clip: AudioClipEntity)

    /** Noms des widgets (distincts) dont la playlist contient ce clip. */
    @Query(
        """
        SELECT DISTINCT w.name FROM widgets w
        INNER JOIN widget_items i ON i.app_widget_id = w.app_widget_id
        WHERE i.clip_id = :clipId
        ORDER BY w.name
        """,
    )
    suspend fun getWidgetNamesUsing(clipId: Long): List<String>
}
