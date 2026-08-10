/*
 * Copyright Squircle CE contributors.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 */

package com.blacksquircle.ui.feature.explorer.ui.projects

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.blacksquircle.ui.core.effect.ResultEventBus
import com.blacksquircle.ui.core.extensions.daggerViewModel
import com.blacksquircle.ui.ds.SquircleTheme
import com.blacksquircle.ui.ds.button.IconButton
import com.blacksquircle.ui.ds.button.OutlinedButton
import com.blacksquircle.ui.ds.emptyview.EmptyView
import com.blacksquircle.ui.ds.preference.Preference
import com.blacksquircle.ui.ds.preference.PreferenceGroup
import com.blacksquircle.ui.ds.scaffold.ScaffoldSuite
import com.blacksquircle.ui.ds.toolbar.Toolbar
import com.blacksquircle.ui.feature.explorer.R
import com.blacksquircle.ui.feature.explorer.domain.model.WorkspaceModel
import com.blacksquircle.ui.feature.explorer.internal.ExplorerComponent
import com.blacksquircle.ui.feature.explorer.ui.explorer.KEY_SELECT_WORKSPACE
import com.blacksquircle.ui.filesystem.base.model.ServerConfig
import com.blacksquircle.ui.ds.R as UiR

@Composable
internal fun ProjectsScreen(
    viewModel: ProjectsViewModel = daggerViewModel { context ->
        val component = ExplorerComponent.buildOrGet(context)
        ProjectsViewModel.Factory().also(component::inject)
    },
) {
    val viewState by viewModel.viewState.collectAsStateWithLifecycle()
    ProjectsScreen(
        viewState = viewState,
        onBackClicked = viewModel::onBackClicked,
        onAddServerClicked = viewModel::onAddServerClicked,
        onEditServerClicked = viewModel::onEditServerClicked,
        onAddProjectClicked = viewModel::onAddProjectClicked,
        onEditProjectClicked = viewModel::onEditProjectClicked,
        onDeleteProjectClicked = viewModel::onDeleteProjectClicked,
        onOpenProjectClicked = { project ->
            ResultEventBus.sendResult(KEY_SELECT_WORKSPACE, project)
            viewModel.onBackClicked()
        },
    )
}

@Composable
private fun ProjectsScreen(
    viewState: ProjectsViewState,
    onBackClicked: () -> Unit = {},
    onAddServerClicked: () -> Unit = {},
    onEditServerClicked: (String) -> Unit = {},
    onAddProjectClicked: (String) -> Unit = {},
    onOpenProjectClicked: (WorkspaceModel) -> Unit = {},
    onEditProjectClicked: (WorkspaceModel) -> Unit = {},
    onDeleteProjectClicked: (WorkspaceModel) -> Unit = {},
) {
    var collapsedServerUuids by remember { mutableStateOf(emptySet<String>()) }

    ScaffoldSuite(
        topBar = {
            Toolbar(
                title = stringResource(R.string.explorer_projects_title),
                navigationIcon = UiR.drawable.ic_back,
                onNavigationClicked = onBackClicked,
            )
        },
    ) { contentPadding ->
        if (viewState.servers.isEmpty()) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(contentPadding),
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    EmptyView(
                        iconResId = UiR.drawable.ic_server_network,
                        title = stringResource(R.string.explorer_projects_empty_title),
                    )
                    OutlinedButton(
                        text = stringResource(R.string.explorer_projects_add_server),
                        startIconResId = UiR.drawable.ic_plus,
                        onClick = onAddServerClicked,
                    )
                }
            }
        } else {
            LazyColumn(
                contentPadding = contentPadding,
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxSize(),
            ) {
                item {
                    Text(
                        text = stringResource(R.string.explorer_projects_intro),
                        style = SquircleTheme.typography.text14Regular,
                        color = SquircleTheme.colors.colorTextAndIconSecondary,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    )
                }
                item {
                    OutlinedButton(
                        text = stringResource(R.string.explorer_projects_add_server),
                        startIconResId = UiR.drawable.ic_plus,
                        onClick = onAddServerClicked,
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                }
                items(viewState.servers, key = ServerConfig::uuid) { server ->
                    val projects = viewState.projects.filter {
                        it.defaultLocation.filesystemUuid == server.uuid
                    }
                    ServerProjectsCard(
                        server = server,
                        projects = projects,
                        expanded = server.uuid !in collapsedServerUuids,
                        onExpandedChanged = { expanded ->
                            collapsedServerUuids = if (expanded) {
                                collapsedServerUuids - server.uuid
                            } else {
                                collapsedServerUuids + server.uuid
                            }
                        },
                        onEditServerClicked = { onEditServerClicked(server.uuid) },
                        onAddProjectClicked = { onAddProjectClicked(server.uuid) },
                        onOpenProjectClicked = onOpenProjectClicked,
                        onEditProjectClicked = onEditProjectClicked,
                        onDeleteProjectClicked = onDeleteProjectClicked,
                    )
                }
            }
        }
    }
}

@Composable
private fun ServerProjectsCard(
    server: ServerConfig,
    projects: List<WorkspaceModel>,
    expanded: Boolean,
    onExpandedChanged: (Boolean) -> Unit,
    onEditServerClicked: () -> Unit,
    onAddProjectClicked: () -> Unit,
    onOpenProjectClicked: (WorkspaceModel) -> Unit,
    onEditProjectClicked: (WorkspaceModel) -> Unit,
    onDeleteProjectClicked: (WorkspaceModel) -> Unit,
) {
    PreferenceGroup(server.name)
    Preference(
        title = "${server.address}:${server.port}",
        subtitle = stringResource(R.string.explorer_projects_count, projects.size),
        leadingContent = {
            androidx.compose.material.Icon(
                painter = androidx.compose.ui.res.painterResource(UiR.drawable.ic_server_network),
                contentDescription = null,
                tint = SquircleTheme.colors.colorTextAndIconSecondary,
            )
        },
        trailingContent = {
            IconButton(
                iconResId = if (expanded) UiR.drawable.ic_arrow_up else UiR.drawable.ic_arrow_down,
                contentDescription = stringResource(
                    if (expanded) R.string.explorer_projects_collapse_server
                    else R.string.explorer_projects_expand_server,
                ),
                onClick = { onExpandedChanged(!expanded) },
            )
        },
        onClick = { onExpandedChanged(!expanded) },
    )
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.padding(horizontal = 16.dp),
    ) {
        OutlinedButton(
            text = stringResource(R.string.explorer_projects_edit_server),
            startIconResId = UiR.drawable.ic_pencil,
            onClick = onEditServerClicked,
        )
        OutlinedButton(
            text = stringResource(R.string.explorer_projects_add_project),
            startIconResId = UiR.drawable.ic_plus,
            onClick = onAddProjectClicked,
        )
    }
    if (expanded) {
        projects.forEach { project ->
        Preference(
            title = project.name,
            subtitle = project.defaultLocation.path,
            leadingContent = {
                androidx.compose.material.Icon(
                    painter = androidx.compose.ui.res.painterResource(UiR.drawable.ic_folder),
                    contentDescription = null,
                    tint = SquircleTheme.colors.colorTextAndIconSecondary,
                )
            },
            bottomContent = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        text = stringResource(R.string.explorer_projects_open),
                        startIconResId = UiR.drawable.ic_folder,
                        onClick = { onOpenProjectClicked(project) },
                    )
                    OutlinedButton(
                        text = stringResource(R.string.explorer_projects_edit),
                        startIconResId = UiR.drawable.ic_pencil,
                        onClick = { onEditProjectClicked(project) },
                    )
                    if (!project.uuid.startsWith("legacy-server:")) {
                        OutlinedButton(
                            text = stringResource(R.string.explorer_projects_delete),
                            startIconResId = UiR.drawable.ic_delete,
                            onClick = { onDeleteProjectClicked(project) },
                        )
                    }
                }
            },
        )
        }
    }
}
