/*
 * Copyright Squircle CE contributors.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.blacksquircle.ui.feature.explorer.data.repository

import android.content.Context
import android.net.Uri
import com.blacksquircle.ui.core.database.dao.workspace.WorkspaceDao
import com.blacksquircle.ui.core.extensions.PermissionException
import com.blacksquircle.ui.core.extensions.extractFilePath
import com.blacksquircle.ui.core.extensions.isStorageAccessGranted
import com.blacksquircle.ui.core.provider.coroutine.DispatcherProvider
import com.blacksquircle.ui.core.settings.SettingsManager
import com.blacksquircle.ui.feature.explorer.api.factory.FilesystemFactory
import com.blacksquircle.ui.feature.explorer.data.manager.TaskManager
import com.blacksquircle.ui.feature.explorer.data.mapper.WorkspaceMapper
import com.blacksquircle.ui.feature.explorer.data.workspace.DefaultWorkspaceSource
import com.blacksquircle.ui.feature.explorer.data.workspace.ServerWorkspaceSource
import com.blacksquircle.ui.feature.explorer.data.workspace.UserWorkspaceSource
import com.blacksquircle.ui.feature.explorer.data.workspace.createLocalWorkspace
import com.blacksquircle.ui.feature.explorer.domain.model.TaskStatus
import com.blacksquircle.ui.feature.explorer.domain.model.TaskType
import com.blacksquircle.ui.feature.explorer.domain.model.WorkspaceModel
import com.blacksquircle.ui.feature.explorer.domain.model.WorkspaceType
import com.blacksquircle.ui.feature.explorer.domain.repository.ExplorerRepository
import com.blacksquircle.ui.feature.git.api.interactor.GitInteractor
import com.blacksquircle.ui.feature.servers.api.interactor.ServerInteractor
import com.blacksquircle.ui.filesystem.base.Filesystem
import com.blacksquircle.ui.filesystem.base.exception.FileNotFoundException
import com.blacksquircle.ui.filesystem.base.model.FileModel
import com.blacksquircle.ui.filesystem.local.LocalFilesystem
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.collectIndexed
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

internal class ExplorerRepositoryImpl(
    private val dispatcherProvider: DispatcherProvider,
    private val settingsManager: SettingsManager,
    private val taskManager: TaskManager,
    private val gitInteractor: GitInteractor,
    private val filesystemFactory: FilesystemFactory,
    private val workspaceDao: WorkspaceDao,
    private val defaultWorkspaceSource: DefaultWorkspaceSource,
    private val userWorkspaceSource: UserWorkspaceSource,
    private val serverWorkspaceSource: ServerWorkspaceSource,
    private val serverInteractor: ServerInteractor,
    private val context: Context,
) : ExplorerRepository {

    private var _currentWorkspace: WorkspaceModel? = null
    override val currentWorkspace: WorkspaceModel
        get() = _currentWorkspace ?: context.createLocalWorkspace()

    override suspend fun loadWorkspaces(): Flow<List<WorkspaceModel>> {
        return combine(
            defaultWorkspaceSource.workspaceFlow,
            userWorkspaceSource.workspaceFlow,
            serverWorkspaceSource.workspaceFlow,
        ) { default, user, servers ->
            default + user + servers
        }.onEach { workspaces ->
            _currentWorkspace = workspaces
                .find { it.uuid == settingsManager.workspace }
                ?: workspaces.first()
        }
    }

    override suspend fun selectWorkspace(workspace: WorkspaceModel) {
        settingsManager.workspace = workspace.uuid
        _currentWorkspace = workspace
    }

    override suspend fun createWorkspace(fileUri: Uri) {
        withContext(dispatcherProvider.io()) {
            val absolutePath = fileUri.extractFilePath()
                ?: throw FileNotFoundException(fileUri.toString())
            createWorkspace(absolutePath)
        }
    }

    override suspend fun createWorkspace(filePath: String) {
        withContext(dispatcherProvider.io()) {
            val defaultLocation = FileModel(
                fileUri = LocalFilesystem.LOCAL_SCHEME + filePath,
                filesystemUuid = LocalFilesystem.LOCAL_UUID,
                isDirectory = true,
            )
            val workspace = WorkspaceModel(
                uuid = UUID.randomUUID().toString(),
                name = defaultLocation.name,
                type = WorkspaceType.CUSTOM,
                defaultLocation = defaultLocation,
            )
            val workspaceEntity = WorkspaceMapper.toEntity(workspace)
            workspaceDao.insert(workspaceEntity)
        }
    }

    override suspend fun loadWorkspace(uuid: String): WorkspaceModel? {
        return withContext(dispatcherProvider.io()) {
            workspaceDao.load(uuid)?.let(WorkspaceMapper::toModel)
        }
    }

    override suspend fun upsertRemoteProject(
        uuid: String?,
        serverUuid: String,
        name: String,
        remotePath: String,
    ) {
        withContext(dispatcherProvider.io()) {
            if (uuid != null) {
                val existing = workspaceDao.load(uuid)
                    ?: throw IllegalArgumentException("Remote project not found")
                check(existing.type == WorkspaceType.SERVER.value) {
                    "Workspace is not a remote project"
                }
                check(existing.filesystemUuid == serverUuid) {
                    "Remote project cannot be moved to another server"
                }
            }
            val server = serverInteractor.loadServer(serverUuid)
            val path = remotePath.trim(File.separatorChar)
            val fileUri = if (path.isEmpty()) server.scheme.value else server.scheme.value + File.separator + path
            workspaceDao.insert(
                WorkspaceMapper.toEntity(
                    WorkspaceModel(
                        uuid = uuid ?: UUID.randomUUID().toString(),
                        name = name,
                        type = WorkspaceType.SERVER,
                        defaultLocation = FileModel(
                            fileUri = fileUri,
                            filesystemUuid = serverUuid,
                            isDirectory = true,
                        ),
                    )
                )
            )
        }
    }

    override suspend fun deleteWorkspace(uuid: String) {
        withContext(dispatcherProvider.io()) {
            workspaceDao.delete(uuid)
        }
    }

    override suspend fun listFiles(parent: FileModel): List<FileModel> {
        return withContext(dispatcherProvider.io()) {
            // Remote filesystems authenticate over their own transport and do not need
            // Android's local-storage permission. Applying this gate to every workspace
            // blocked a newly created SFTP project before FilesystemFactory could connect.
            if (parent.filesystemUuid == LocalFilesystem.LOCAL_UUID && !context.isStorageAccessGranted()) {
                throw PermissionException()
            }
            val filesystem = currentFilesystem()
            filesystem.listFiles(parent)
        }
    }

    override fun createFile(parent: FileModel, fileName: String, isFolder: Boolean): String {
        return taskManager.execute(TaskType.CREATE) { update ->
            val filesystem = currentFilesystem()
            val fileModel = parent.copy(
                fileUri = parent.fileUri + File.separator + fileName,
                name = fileName,
                isDirectory = isFolder,
            )

            val progress = TaskStatus.Progress(
                count = 1,
                totalCount = 1,
                details = fileModel.path
            )
            update(progress)

            filesystem.createFile(fileModel)
            delay(100)
        }
    }

    override fun renameFile(source: FileModel, fileName: String): String {
        return taskManager.execute(TaskType.RENAME) { update ->
            val filesystem = currentFilesystem()
            val progress = TaskStatus.Progress(
                count = 1,
                totalCount = 1,
                details = source.path
            )
            update(progress)

            filesystem.renameFile(source, fileName)
            delay(100)
        }
    }

    override fun deleteFiles(source: List<FileModel>): String {
        return taskManager.execute(TaskType.DELETE) { update ->
            val filesystem = currentFilesystem()
            source.forEachIndexed { index, fileModel ->
                val progress = TaskStatus.Progress(
                    count = index + 1,
                    totalCount = source.size,
                    details = fileModel.path,
                )
                update(progress)

                filesystem.deleteFile(fileModel)
                delay(100)
            }
        }
    }

    override fun copyFiles(source: List<FileModel>, dest: FileModel): String {
        return taskManager.execute(TaskType.COPY) { update ->
            val filesystem = currentFilesystem()
            source.forEachIndexed { index, fileModel ->
                val progress = TaskStatus.Progress(
                    count = index + 1,
                    totalCount = source.size,
                    details = fileModel.path,
                )
                update(progress)

                filesystem.copyFile(fileModel, dest)
                delay(100)
            }
        }
    }

    override fun moveFiles(source: List<FileModel>, dest: FileModel): String {
        return taskManager.execute(TaskType.MOVE) { update ->
            val filesystem = currentFilesystem()
            source.forEachIndexed { index, fileModel ->
                val progress = TaskStatus.Progress(
                    count = index + 1,
                    totalCount = source.size,
                    details = fileModel.path,
                )
                update(progress)

                filesystem.copyFile(fileModel, dest)
                filesystem.deleteFile(fileModel)
                delay(100)
            }
        }
    }

    override fun compressFiles(source: List<FileModel>, dest: FileModel, fileName: String): String {
        return taskManager.execute(TaskType.COMPRESS) { update ->
            val filesystem = currentFilesystem()
            val child = dest.copy(
                fileUri = dest.fileUri + File.separator + fileName,
                name = fileName,
                isDirectory = false,
            )

            filesystem.compressFiles(source, child)
                .collectIndexed { index, fileModel ->
                    val progress = TaskStatus.Progress(
                        count = index + 1,
                        totalCount = source.size,
                        details = fileModel.path,
                    )
                    update(progress)
                    delay(100)
                }
        }
    }

    override fun extractFiles(source: FileModel, dest: FileModel): String {
        return taskManager.execute(TaskType.EXTRACT) { update ->
            val filesystem = currentFilesystem()
            filesystem.extractFiles(source, dest)
                .onStart {
                    val progress = TaskStatus.Progress(
                        count = -1,
                        totalCount = -1,
                        details = source.path
                    )
                    update(progress)
                }
                .collect()
        }
    }

    override fun cloneRepository(parent: FileModel, url: String): String {
        return taskManager.execute(TaskType.CLONE) { update ->
            gitInteractor.cloneRepository(parent, url).collect { details ->
                val progress = TaskStatus.Progress(
                    count = -1,
                    totalCount = -1,
                    details = details,
                )
                update(progress)
            }
        }
    }

    private suspend fun currentFilesystem(): Filesystem {
        val filesystemUuid = currentWorkspace.defaultLocation.filesystemUuid
        return filesystemFactory.create(filesystemUuid)
    }
}