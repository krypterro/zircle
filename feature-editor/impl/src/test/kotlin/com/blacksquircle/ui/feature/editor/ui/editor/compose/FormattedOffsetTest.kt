/*
 * Copyright Squircle CE contributors.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 */

package com.blacksquircle.ui.feature.editor.ui.editor.compose

import org.junit.Assert.assertEquals
import org.junit.Test

class FormattedOffsetTest {

    @Test
    fun `offset after formatted region follows inserted spacing`() {
        val original = "value=1\nprint(value)"
        val formatted = "value = 1\nprint(value)"

        assertEquals(formatted.length, mapFormattedOffset(original, formatted, original.length))
        assertEquals(0, mapFormattedOffset(original, formatted, 0))
    }

    @Test
    fun `offset inside changed region remains bounded`() {
        val original = "a=1"
        val formatted = "a = 1"

        val mapped = mapFormattedOffset(original, formatted, 2)

        assertEquals(true, mapped in 1 until formatted.length)
    }
}
