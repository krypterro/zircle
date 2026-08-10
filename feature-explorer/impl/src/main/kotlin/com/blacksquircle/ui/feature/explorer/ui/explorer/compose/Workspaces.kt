/*
 * Copyright Squircle CE contributors.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 */

package com.blacksquircle.ui.feature.explorer.ui.explorer.compose

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.util.fastForEach
import com.blacksquircle.ui.ds.SquircleTheme
import com.blacksquircle.ui.ds.preference.Preference
import com.blacksquircle.ui.ds.preference.PreferenceGroup
import com.blacksquircle.ui.feature.explorer.R
import com.blacksquircle.ui.feature.explorer.domain.model.WorkspaceModel
import com.blacksquircle.ui.feature.explorer.domain.model.WorkspaceType
import com.blacksquircle.ui.filesystem.base.model.ServerConfig
import com.blacksquircle.ui.ds.R as UiR

/** A small, launch-only switcher. Setup and destructive actions live in ProjectsScreen. */
@Composable
internal fun Workspaces(
    workspaces: List<WorkspaceModel>,
    servers: List<ServerConfig>,
    selectedServerUuid: String?,
    selectedWorkspace: WorkspaceModel?,
    onWorkspaceClicked: (WorkspaceModel) -> Unit,
    onServerClicked: (String) -> Unit,
    onServerBackClicked: () -> Unit,
    onAddProjectClicked: () -> Unit,
    onManageServerClicked: () -> Unit,
    onAddWorkspaceClicked: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val localWorkspaces = workspaces.filterNot { it.type == WorkspaceType.SERVER }
    val serverProjects = workspaces.filter {
        it.type == WorkspaceType.SERVER && it.defaultLocation.filesystemUuid == selectedServerUuid
    }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
    ) {
        if (selectedServerUuid == null) {
            PreferenceGroup(stringResource(R.string.explorer_switcher_files))
            localWorkspaces.fastForEach { workspace ->
                WorkspaceRow(workspace, workspace == selectedWorkspace, onWorkspaceClicked)
            }
            Preference(
                title = stringResource(R.string.explorer_workspace_button_add),
                leadingContent = { SwitcherIcon(UiR.drawable.ic_folder_plus) },
                onClick = onAddWorkspaceClicked,
            )

            PreferenceGroup(stringResource(R.string.explorer_switcher_remote))
            servers.fastForEach { server ->
                Preference(
                    title = server.name,
                    subtitle = "${server.address}:${server.port}",
                    leadingContent = { SwitcherIcon(UiR.drawable.ic_server_network) },
                    trailingContent = { SwitcherIcon(UiR.drawable.ic_arrow_right) },
                    onClick = { onServerClicked(server.uuid) },
                )
            }
            Preference(
                title = stringResource(R.string.explorer_projects_manage),
                subtitle = stringResource(R.string.explorer_switcher_manage_subtitle),
                leadingContent = { SwitcherIcon(UiR.drawable.ic_settings) },
                onClick = onManageServerClicked,
            )
        } else {
            Preference(
                title = stringResource(R.string.explorer_switcher_all_servers),
                leadingContent = { SwitcherIcon(UiR.drawable.ic_back) },
                onClick = onServerBackClicked,
            )
            PreferenceGroup(stringResource(R.string.explorer_switcher_projects))
            serverProjects.fastForEach { workspace ->
                WorkspaceRow(workspace, workspace == selectedWorkspace, onWorkspaceClicked)
            }
            Preference(
                title = stringResource(R.string.explorer_projects_manage),
                subtitle = stringResource(R.string.explorer_switcher_manage_project_subtitle),
                leadingContent = { SwitcherIcon(UiR.drawable.ic_settings) },
                trailingContent = { SwitcherIcon(UiR.drawable.ic_arrow_right) },
                onClick = onManageServerClicked,
            )
        }
    }
}

@Composable
private fun WorkspaceRow(
    workspace: WorkspaceModel,
    selected: Boolean,
    onClick: (WorkspaceModel) -> Unit,
) {
    val title = when (workspace.type) {
        WorkspaceType.LOCAL -> stringResource(R.string.explorer_workspace_button_files)
        WorkspaceType.ROOT -> stringResource(R.string.explorer_workspace_button_root)
        WorkspaceType.CUSTOM, WorkspaceType.SERVER -> workspace.name
    }
    Preference(
        title = title,
        subtitle = if (workspace.type == WorkspaceType.SERVER) workspace.defaultLocation.path else null,
        leadingContent = {
            SwitcherIcon(
                when (workspace.type) {
                    WorkspaceType.LOCAL, WorkspaceType.CUSTOM, WorkspaceType.SERVER -> UiR.drawable.ic_folder
                    WorkspaceType.ROOT -> UiR.drawable.ic_folder_pound
                },
            )
        },
        trailingContent = {
            if (selected) SwitcherIcon(UiR.drawable.ic_check)
        },
        onClick = { onClick(workspace) },
    )
}

@Composable
private fun SwitcherIcon(resource: Int) {
    Icon(
        painter = painterResource(resource),
        contentDescription = null,
        tint = SquircleTheme.colors.colorTextAndIconSecondary,
    )
}