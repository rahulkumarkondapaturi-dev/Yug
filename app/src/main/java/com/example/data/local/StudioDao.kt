package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface StudioDao {

    @Transaction
    @Query("SELECT * FROM video_projects ORDER BY updatedAtMillis DESC")
    fun observeAllProjectsWithScenes(): Flow<List<VideoProjectWithScenes>>

    @Transaction
    @Query("SELECT * FROM video_projects WHERE id = :projectId")
    fun observeProjectWithScenes(projectId: Long): Flow<VideoProjectWithScenes?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProject(project: VideoProjectEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertScenes(scenes: List<SceneEntity>)

    @Update
    suspend fun updateProject(project: VideoProjectEntity)

    @Update
    suspend fun updateScene(scene: SceneEntity)

    @Query("DELETE FROM video_projects WHERE id = :projectId")
    suspend fun deleteProjectById(projectId: Long)

    @Query("UPDATE video_projects SET statusName = :statusName, updatedAtMillis = :updatedAt WHERE id = :projectId")
    suspend fun updateProjectStatus(projectId: Long, statusName: String, updatedAt: Long = System.currentTimeMillis())

    @Query(
        """
        UPDATE video_projects
        SET renderedVideoPath = :videoPath,
            renderedDurationSec = :durationSec,
            renderedAtMillis = :renderedAt,
            statusName = :statusName,
            updatedAtMillis = :renderedAt
        WHERE id = :projectId
        """
    )
    suspend fun updateRenderedVideo(
        projectId: Long,
        videoPath: String,
        durationSec: Int,
        statusName: String,
        renderedAt: Long = System.currentTimeMillis(),
    )

    @Query(
        """
        UPDATE video_projects
        SET subtitleFontName = :fontName,
            subtitleFontSizeSp = :fontSizeSp,
            subtitleColorName = :colorName,
            subtitlePositionName = :positionName,
            subtitleShowBox = :showBox,
            updatedAtMillis = :updatedAt
        WHERE id = :projectId
        """
    )
    suspend fun updateSubtitleStyle(
        projectId: Long,
        fontName: String,
        fontSizeSp: Float,
        colorName: String,
        positionName: String,
        showBox: Boolean,
        updatedAt: Long = System.currentTimeMillis(),
    )

    @Query("SELECT COUNT(*) FROM video_projects")
    suspend fun countProjects(): Int

    @Transaction
    suspend fun insertProjectWithScenes(project: VideoProjectEntity, scenes: List<SceneEntity>): Long {
        val projectId = insertProject(project)
        insertScenes(scenes.map { it.copy(projectId = projectId) })
        return projectId
    }
}
