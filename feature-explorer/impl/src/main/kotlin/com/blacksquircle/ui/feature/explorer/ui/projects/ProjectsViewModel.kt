/*
 * Copyright Squircle CE contributors.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 */

package com.blacksquircle.ui.feature.explorer.ui.projects

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.blacksquircle.ui.core.mvi.ViewState
import com.blacksquircle.ui.feature.explorer.api.navigation.EditRemoteProjectRoute
import com.blacksquircle.ui.feature.explorer.api.navigation.DeleteWorkspaceRoute
import com.blacksquircle.ui.feature.explorer.domain.model.WorkspaceModel
import com.blacksquircle.ui.feature.explorer.domain.model.WorkspaceType
import com.blacksquircle.ui.feature.explorer.domain.repository.ExplorerRepository
import com.blacksquircle.ui.feature.servers.api.interactor.ServerInteractor
import com.blacksquircle.ui.feature.servers.api.navigation.ServerDetailsRoute
import com.blacksquircle.ui.filesystem.base.model.ServerConfig
import com.blacksquircle.ui.navigation.api.Navigator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Provider

internal data class ProjectsViewState(
    val servers: List<ServerConfig> = emptyList(),
    val projects: List<WorkspaceModel> = emptyList(),
) : ViewState

internal class ProjectsViewModel @Inject constructor(
    private val explorerRepository: ExplorerRepository,
    private val serverInteractor: ServerInteractor,
    private val navigator: Navigator,
) : ViewModel() {

    private val _viewState = MutableStateFlow(ProjectsViewState())
    val viewState: StateFlow<ProjectsViewState> = _viewState.asStateFlow()

    init {
        viewModelScope.launch {
            combine(
                serverInteractor.flowAll(),
                explorerRepository.loadWorkspaces(),
            ) { servers, workspaces ->
                ProjectsViewState(
                    servers = servers,
                    projects = workspaces.filter { it.type == WorkspaceType.SERVER },
                )
            }.collect { state -> _viewState.value = state }
        }
    }

    fun onBackClicked() = navigator.goBack()

    fun onAddServerClicked() = navigator.navigate(ServerDetailsRoute(serverId = null))

    fun onEditServerClicked(serverUuid: String) {
        navigator.navigate(ServerDetailsRoute(serverId = serverUuid))
    }

    fun onAddProjectClicked(serverUuid: String) {
        navigator.navigate(EditRemoteProjectRoute(serverUuid = serverUuid))
    }

    fun onEditProjectClicked(project: WorkspaceModel) {
        navigator.navigate(
            EditRemoteProjectRoute(
                serverUuid = project.defaultLocation.filesystemUuid,
                projectUuid = project.uuid,
            )
        )
    }

    fun onDeleteProjectClicked(project: WorkspaceModel) {
        if (!project.uuid.startsWith("legacy-server:")) {
            navigator.navigate(DeleteWorkspaceRoute(project.uuid, project.name))
        }
    }

    class Factory : ViewModelProvider.Factory {
        @Inject lateinit var viewModelProvider: Provider<ProjectsViewModel>

        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return viewModelProvider.get() as T
        }
    }
}
