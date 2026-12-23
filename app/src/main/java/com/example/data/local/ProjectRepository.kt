package com.example.data.local

import com.example.data.model.ProjectStatus
import com.example.data.model.SubtitleStyleConfig
import kotlinx.coroutines.flow.Flow

class ProjectRepository(private val dao: StudioDao) {

    fun observeAllProjects(): Flow<List<VideoProjectWithScenes>> =
        dao.observeAllProjectsWithScenes()

    fun observeProject(projectId: Long): Flow<VideoProjectWithScenes?> =
        dao.observeProjectWithScenes(projectId)

    suspend fun saveProjectWithScenes(
        project: VideoProjectEntity,
        scenes: List<SceneEntity>,
    ): Long = dao.insertProjectWithScenes(project, scenes)

    suspend fun updateProject(project: VideoProjectEntity) {
        dao.updateProject(project.copy(updatedAtMillis = System.currentTimeMillis()))
    }

    suspend fun updateScene(scene: SceneEntity) {
        dao.updateScene(scene)
    }

    suspend fun updateProjectStatus(projectId: Long, status: ProjectStatus) {
        dao.updateProjectStatus(projectId, status.name)
    }

    suspend fun saveRenderedVideo(
        projectId: Long,
        videoPath: String,
        durationSec: Int,
    ) {
        dao.updateRenderedVideo(
            projectId = projectId,
            videoPath = videoPath,
            durationSec = durationSec,
            statusName = ProjectStatus.RENDERED_LOCAL.name,
        )
    }

    suspend fun updateSubtitleStyle(projectId: Long, config: SubtitleStyleConfig) {
        dao.updateSubtitleStyle(
            projectId = projectId,
            fontName = config.font.name,
            fontSizeSp = config.fontSizeSp,
            colorName = config.colorPreset.name,
            positionName = config.position.name,
            showBox = config.showBackgroundBox,
        )
    }

    suspend fun deleteProject(projectId: Long) {
        dao.deleteProjectById(projectId)
    }

    suspend fun countProjects(): Int = dao.countProjects()
}
