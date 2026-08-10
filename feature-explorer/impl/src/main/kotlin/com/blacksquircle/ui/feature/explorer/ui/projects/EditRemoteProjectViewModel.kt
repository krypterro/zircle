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
import com.blacksquircle.ui.feature.explorer.domain.model.WorkspaceType
import com.blacksquircle.ui.feature.explorer.domain.repository.ExplorerRepository
import com.blacksquircle.ui.feature.servers.api.interactor.ServerInteractor
import com.blacksquircle.ui.navigation.api.Navigator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Provider

internal data class EditRemoteProjectViewState(
    val name: String = "",
    val path: String = "/",
    val isLoading: Boolean = false,
    val isInvalid: Boolean = false,
) : ViewState

internal class EditRemoteProjectViewModel @Inject constructor(
    private val explorerRepository: ExplorerRepository,
    private val serverInteractor: ServerInteractor,
    private val navigator: Navigator,
) : ViewModel() {

    private val _viewState = MutableStateFlow(EditRemoteProjectViewState())
    val viewState: StateFlow<EditRemoteProjectViewState> = _viewState.asStateFlow()

    fun load(projectUuid: String?, serverUuid: String) {
        if (_viewState.value.isLoading) return
        viewModelScope.launch {
            _viewState.update { it.copy(isLoading = true) }
            if (projectUuid == null) {
                val server = serverInteractor.loadServer(serverUuid)
                _viewState.value = EditRemoteProjectViewState(
                    path = server.initialDir.trim().ifBlank { "/" },
                )
                return@launch
            }
            val project = explorerRepository.loadWorkspace(projectUuid)
            if (project?.type != WorkspaceType.SERVER || project.uuid.startsWith("legacy-server:")) {
                navigator.goBack()
                return@launch
            }
            _viewState.value = EditRemoteProjectViewState(
                name = project.name,
                path = project.defaultLocation.path.ifBlank { "/" },
            )
        }
    }

    fun onNameChanged(name: String) = _viewState.update { it.copy(name = name, isInvalid = false) }
    fun onPathChanged(path: String) = _viewState.update { it.copy(path = path, isInvalid = false) }

    fun onSaveClicked(projectUuid: String?, serverUuid: String) {
        val state = _viewState.value
        if (state.name.isBlank() || state.path.isBlank()) {
            _viewState.update { it.copy(isInvalid = true) }
            return
        }
        viewModelScope.launch {
            explorerRepository.upsertRemoteProject(
                uuid = projectUuid,
                serverUuid = serverUuid,
                name = state.name.trim(),
                remotePath = state.path.trim(),
            )
            navigator.goBack()
        }
    }

    fun onBackClicked() = navigator.goBack()

    class Factory : ViewModelProvider.Factory {
        @Inject lateinit var viewModelProvider: Provider<EditRemoteProjectViewModel>

        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return viewModelProvider.get() as T
        }
    }
}
