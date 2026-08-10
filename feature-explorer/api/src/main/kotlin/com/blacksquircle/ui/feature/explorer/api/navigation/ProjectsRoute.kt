/*
 * Copyright Squircle CE contributors.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 */

package com.blacksquircle.ui.feature.explorer.api.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

/** Full-screen management for server configuration and named remote projects. */
@Serializable
data object ProjectsRoute : NavKey
