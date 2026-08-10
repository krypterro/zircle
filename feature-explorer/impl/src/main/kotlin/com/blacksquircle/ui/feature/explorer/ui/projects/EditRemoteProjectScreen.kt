/*
 * Copyright Squircle CE contributors.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 */

package com.blacksquircle.ui.feature.explorer.ui.projects

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.blacksquircle.ui.core.extensions.daggerViewModel
import com.blacksquircle.ui.ds.button.OutlinedButton
import com.blacksquircle.ui.ds.scaffold.ScaffoldSuite
import com.blacksquircle.ui.ds.textfield.TextField
import com.blacksquircle.ui.ds.toolbar.Toolbar
import com.blacksquircle.ui.feature.explorer.R
import com.blacksquircle.ui.feature.explorer.api.navigation.EditRemoteProjectRoute
import com.blacksquircle.ui.feature.explorer.internal.ExplorerComponent
import com.blacksquircle.ui.ds.R as UiR

@Composable
internal fun EditRemoteProjectScreen(
    navArgs: EditRemoteProjectRoute,
    viewModel: EditRemoteProjectViewModel = daggerViewModel { context ->
        val component = ExplorerComponent.buildOrGet(context)
        EditRemoteProjectViewModel.Factory().also(component::inject)
    },
) {
    val viewState by viewModel.viewState.collectAsStateWithLifecycle()
    LaunchedEffect(navArgs.projectUuid, navArgs.serverUuid) {
        viewModel.load(navArgs.projectUuid, navArgs.serverUuid)
    }
    ScaffoldSuite(
        topBar = {
            Toolbar(
                title = stringResource(
                    if (navArgs.projectUuid == null) R.string.explorer_projects_add_project
                    else R.string.explorer_projects_edit_project,
                ),
                navigationIcon = UiR.drawable.ic_back,
                onNavigationClicked = viewModel::onBackClicked,
            )
        },
    ) { contentPadding ->
        Column(
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier
                .fillMaxSize()
                .padding(contentPadding)
                .padding(16.dp),
        ) {
            TextField(
                inputText = viewState.name,
                onInputChanged = viewModel::onNameChanged,
                labelText = stringResource(R.string.explorer_remote_project_name),
                error = viewState.isInvalid,
                modifier = Modifier.fillMaxWidth(),
            )
            TextField(
                inputText = viewState.path,
                onInputChanged = viewModel::onPathChanged,
                labelText = stringResource(R.string.explorer_remote_project_path),
                error = viewState.isInvalid,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedButton(
                text = stringResource(UiR.string.common_save),
                startIconResId = UiR.drawable.ic_save,
                onClick = { viewModel.onSaveClicked(navArgs.projectUuid, navArgs.serverUuid) },
            )
        }
    }
}
