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

package com.blacksquircle.ui.ds

import android.annotation.SuppressLint
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.material.Colors as MaterialColors
import androidx.compose.material.darkColors as materialDarkColors
import androidx.compose.material.lightColors as materialLightColors

internal val LocalColors = staticCompositionLocalOf { Colors.darkColors() }

@Immutable
class Colors internal constructor(
    val colorPrimary: Color,
    val colorOutline: Color,
    val colorBackgroundPrimary: Color,
    val colorBackgroundSecondary: Color,
    val colorBackgroundTertiary: Color,
    val colorTextAndIconPrimary: Color,
    val colorTextAndIconPrimaryInverse: Color,
    val colorTextAndIconSecondary: Color,
    val colorTextAndIconDisabled: Color,
    val colorTextAndIconAdditional: Color,
    val colorTextAndIconSuccess: Color,
    val colorTextAndIconError: Color,
    val isDark: Boolean,
) {

    companion object {

        fun lightColors() = Colors(
            colorPrimary = Color(0xFF006782),
            colorOutline = Color(0xFFB8D4DA),
            colorBackgroundPrimary = Color(0xFFF4FBFC),
            colorBackgroundSecondary = Color(0xFFE8F4F6),
            colorBackgroundTertiary = Color(0xFFD4E8EC),
            colorTextAndIconPrimary = Color(0xFF092A35),
            colorTextAndIconPrimaryInverse = Color(0xFFFFFFFF),
            colorTextAndIconSecondary = Color(0xFF486B75),
            colorTextAndIconDisabled = Color(0xFF7D9CA4),
            colorTextAndIconAdditional = Color(0xFF007F99),
            colorTextAndIconSuccess = Color(0xFF16734A),
            colorTextAndIconError = Color(0xFFB3261E),
            isDark = false,
        )

        fun darkColors() = Colors(
            colorPrimary = Color(0xFFFFB300),
            colorOutline = Color(0xFF1D5C70),
            colorBackgroundPrimary = Color(0xFF001D2A),
            colorBackgroundSecondary = Color(0xFF003047),
            colorBackgroundTertiary = Color(0xFF06445F),
            colorTextAndIconPrimary = Color(0xFFE8F6F8),
            colorTextAndIconPrimaryInverse = Color(0xFF001D2A),
            colorTextAndIconSecondary = Color(0xFFA7C8D1),
            colorTextAndIconDisabled = Color(0xFF5A7A84),
            colorTextAndIconAdditional = Color(0xFF6ED3E5),
            colorTextAndIconSuccess = Color(0xFF8BCF8A),
            colorTextAndIconError = Color(0xFFFF8A80),
            isDark = true,
        )

        fun dynamicColors(
            colorPrimary: Color,
            colorOutline: Color,
            colorBackgroundPrimary: Color,
            colorBackgroundSecondary: Color,
            colorBackgroundTertiary: Color,
            colorTextAndIconPrimary: Color,
            colorTextAndIconPrimaryInverse: Color,
            colorTextAndIconSecondary: Color,
            colorTextAndIconDisabled: Color,
            colorTextAndIconAdditional: Color,
            colorTextAndIconSuccess: Color,
            colorTextAndIconError: Color,
            isDark: Boolean,
        ) = Colors(
            colorPrimary = colorPrimary,
            colorOutline = colorOutline,
            colorBackgroundPrimary = colorBackgroundPrimary,
            colorBackgroundSecondary = colorBackgroundSecondary,
            colorBackgroundTertiary = colorBackgroundTertiary,
            colorTextAndIconPrimary = colorTextAndIconPrimary,
            colorTextAndIconPrimaryInverse = colorTextAndIconPrimaryInverse,
            colorTextAndIconSecondary = colorTextAndIconSecondary,
            colorTextAndIconDisabled = colorTextAndIconDisabled,
            colorTextAndIconAdditional = colorTextAndIconAdditional,
            colorTextAndIconSuccess = colorTextAndIconSuccess,
            colorTextAndIconError = colorTextAndIconError,
            isDark = isDark,
        )
    }

    @SuppressLint("ConflictingOnColor")
    fun toMaterialColors(): MaterialColors {
        return if (isDark) {
            materialDarkColors(
                primary = colorPrimary,
                primaryVariant = colorPrimary,
                secondary = colorPrimary,
                secondaryVariant = colorPrimary,
                background = colorBackgroundPrimary,
                surface = colorBackgroundSecondary,
                error = colorTextAndIconError,
                onPrimary = Color.Black,
                onSecondary = Color.Black,
                onBackground = Color.White,
                onSurface = Color.White,
                onError = Color.Black,
            )
        } else {
            materialLightColors(
                primary = colorPrimary,
                primaryVariant = colorPrimary,
                secondary = colorPrimary,
                secondaryVariant = colorPrimary,
                background = colorBackgroundPrimary,
                surface = colorBackgroundSecondary,
                error = colorTextAndIconError,
                onPrimary = Color.White,
                onSecondary = Color.Black,
                onBackground = Color.Black,
                onSurface = Color.Black,
                onError = Color.White,
            )
        }
    }
}