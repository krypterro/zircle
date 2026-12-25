/*
 * Copyright Squircle CE contributors.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 */

package com.blacksquircle.ui.feature.editor.syntax

import android.util.Log
import io.mockk.every
import io.mockk.mockkStatic
import org.eclipse.tm4e.core.grammar.IToken
import org.eclipse.tm4e.core.registry.IGrammarSource
import org.eclipse.tm4e.core.registry.IRegistryOptions
import org.eclipse.tm4e.core.registry.Registry
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class PhpGrammarTest {

    @Test
    fun `HTML text is not colored as PHP while PHP tags still are`() {
        mockkStatic(Log::class)
        every { Log.i(any(), any()) } returns 0
        val assetRoot = sequenceOf(
            File("src/main/assets"),
            File("feature-editor/impl/src/main/assets"),
        ).first(File::isDirectory)
        val grammarFiles = mapOf(
            "text.html.php" to File(assetRoot, "languages/php/syntaxes/html.tmLanguage.json"),
            "source.php" to File(assetRoot, "languages/php/syntaxes/php.tmLanguage.json"),
            "text.html.basic" to File(assetRoot, "languages/html/syntaxes/html.tmLanguage.json"),
        )
        val registry = Registry(object : IRegistryOptions {
            override fun getGrammarSource(scopeName: String): IGrammarSource {
                return grammarFiles[scopeName]?.let(IGrammarSource::fromFile)
                    ?: IGrammarSource.fromString(
                        IGrammarSource.ContentType.JSON,
                        """{"scopeName":"stub","patterns":[]}""",
                    )
            }
        })
        val grammar = checkNotNull(registry.loadGrammar("text.html.php"))
        var state = grammar.tokenizeLine("<p>use case</p>")
        val htmlLine = "<p>use case</p>"
        val htmlTokens = state.tokens

        state = grammar.tokenizeLine("<?php", state.ruleStack, null)
        val phpUseLine = "use Vendor\\Package;"
        state = grammar.tokenizeLine(phpUseLine, state.ruleStack, null)
        val phpUseTokens = state.tokens
        state = grammar.tokenizeLine("switch (\$x) {", state.ruleStack, null)
        val phpCaseLine = "case 1:"
        state = grammar.tokenizeLine(phpCaseLine, state.ruleStack, null)
        val phpCaseTokens = state.tokens

        val htmlUseScopes = tokenAt(htmlTokens, htmlLine.indexOf("use")).scopes
        val htmlCaseScopes = tokenAt(htmlTokens, htmlLine.indexOf("case")).scopes
        val phpUseScopes = tokenAt(phpUseTokens, phpUseLine.indexOf("use")).scopes
        val phpCaseScopes = tokenAt(phpCaseTokens, phpCaseLine.indexOf("case")).scopes

        assertFalse(htmlUseScopes.any { it.startsWith("keyword.") })
        assertFalse(htmlCaseScopes.any { it.startsWith("keyword.") })
        assertTrue(phpUseScopes.toString(), phpUseScopes.any { it.startsWith("keyword.") })
        assertTrue(phpCaseScopes.toString(), phpCaseScopes.any { it.startsWith("keyword.") })
    }

    private fun tokenAt(tokens: Array<IToken>, offset: Int): IToken {
        return tokens.first { offset in it.startIndex until it.endIndex }
    }
}
