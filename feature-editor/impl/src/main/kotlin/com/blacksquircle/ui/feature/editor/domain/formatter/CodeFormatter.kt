/*
 * Copyright Squircle CE contributors.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 */

package com.blacksquircle.ui.feature.editor.domain.formatter

import com.blacksquircle.ui.feature.editor.data.model.LanguageScope
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement

internal object CodeFormatter {

    private val supportedLanguages = setOf(
        LanguageScope.PYTHON,
        LanguageScope.PHP,
        LanguageScope.JSON,
        LanguageScope.HTML,
    )

    fun supports(language: String): Boolean = language in supportedLanguages

    fun format(
        language: String,
        source: String,
        tabWidth: Int,
        useSpaces: Boolean,
    ): String {
        require(supports(language)) { "Unsupported syntax: $language" }
        val width = tabWidth.coerceAtLeast(1)
        val indent = if (useSpaces) " ".repeat(width) else "\t"
        val formatted = when (language) {
            LanguageScope.JSON -> formatJson(source, indent)
            LanguageScope.HTML -> formatMarkup(source, indent)
            LanguageScope.PYTHON -> formatPython(source, indent)
            LanguageScope.PHP -> formatPhp(source, indent)
            else -> error("Unsupported syntax: $language")
        }
        return preserveFinalNewline(source, formatted)
    }

    @OptIn(ExperimentalSerializationApi::class)
    private fun formatJson(source: String, indent: String): String {
        val element = Json.parseToJsonElement(source)
        val prettyJson = Json {
            prettyPrint = true
            prettyPrintIndent = indent
        }
        return prettyJson.encodeToString(JsonElement.serializer(), element)
    }

    private fun formatPython(source: String, indent: String): String {
        var tripleQuote: String? = null
        var continuedQuote: Char? = null
        return source.lineSequence().joinToString("\n") { original ->
            val activeContinuedQuote = continuedQuote
            if (activeContinuedQuote != null) {
                continuedQuote = findUnclosedQuote(original, activeContinuedQuote, hashComments = true)
                original
            } else {
                val activeTripleQuote = tripleQuote
                val openingTripleQuote = if (activeTripleQuote == null) findTripleQuote(original) else null
                val delimiter = activeTripleQuote ?: openingTripleQuote
                if (delimiter != null) {
                    if (countUnescaped(original, delimiter) % 2 == 1) {
                        tripleQuote = if (activeTripleQuote == null) delimiter else null
                    }
                    // Whitespace inside a triple-quoted literal is data, not indentation.
                    original
                } else {
                    val nextContinuedQuote = findUnclosedQuote(original, null, hashComments = true)
                    if (nextContinuedQuote != null) {
                        continuedQuote = nextContinuedQuote
                        original
                    } else {
                        val line = original.trimEnd()
                        if (line.isBlank()) {
                            ""
                        } else {
                            val leading = line.takeWhile { it == ' ' || it == '\t' }
                            var columns = 0
                            leading.forEach { char ->
                                columns += if (char == '\t') PYTHON_TAB_STOP - (columns % PYTHON_TAB_STOP) else 1
                            }
                            val normalizedLeading = if (indent == "\t") {
                                "\t".repeat(columns / PYTHON_TAB_STOP) + " ".repeat(columns % PYTHON_TAB_STOP)
                            } else {
                                " ".repeat(columns)
                            }
                            normalizedLeading + formatPythonSpacing(line.drop(leading.length))
                        }
                    }
                }
            }
        }
    }

    private fun formatPythonSpacing(line: String): String {
        val commentIndex = findCommentStart(line, '#')
        val code = if (commentIndex >= 0) line.substring(0, commentIndex) else line
        val comment = if (commentIndex >= 0) line.substring(commentIndex).trimEnd() else ""
        val formattedCode = transformOutsideStrings(code) { segment ->
            segment
                .replace(Regex("""\s*,\s*"""), ", ")
                .replace(Regex("""\s*(==|!=|<=|>=|:=|\+=|-=|\*=|/=|%=)\s*"""), " $1 ")
                .replace(Regex("""(?<![<>=!:+*/%-])\s*=\s*(?!=)"""), " = ")
                .replace(Regex("""[ \t]+"""), " ")
        }.trimEnd()
        return when {
            comment.isEmpty() -> formattedCode
            formattedCode.isEmpty() -> comment
            else -> "$formattedCode  $comment"
        }
    }

    private fun formatPhp(source: String, indent: String): String {
        // Mixed PHP/HTML needs markup-aware handling; never trim or reflow literal page text as PHP.
        if (source.contains("?>")) {
            return source
        }

        var level = 0
        var blockComment = false
        var heredocEnd: String? = null
        var multilineQuote: Char? = null
        return source.lineSequence().joinToString("\n") { original ->
            val activeHeredoc = heredocEnd
            val activeMultilineQuote = multilineQuote
            if (activeHeredoc != null) {
                if (original.trim().removeSuffix(";") == activeHeredoc) heredocEnd = null
                original
            } else if (activeMultilineQuote != null) {
                multilineQuote = findUnclosedQuote(
                    original,
                    activeMultilineQuote,
                    hashComments = true,
                    slashComments = true,
                )
                original
            } else {
                val nextMultilineQuote = findUnclosedQuote(
                    original,
                    null,
                    hashComments = true,
                    slashComments = true,
                )
                val trimmed = original.trim()
                if (nextMultilineQuote != null) {
                    multilineQuote = nextMultilineQuote
                    original
                } else if (trimmed.isEmpty()) {
                    ""
                } else {
                    val heredocMatch = HEREDOC_START.find(trimmed)
                    val (structure, nextBlockComment) = stripPhpStructure(trimmed, blockComment)
                    blockComment = nextBlockComment
                    val closesFirst = structure.trimStart().startsWith("}")
                    if (closesFirst) level = (level - 1).coerceAtLeast(0)
                    val formatted = transformOutsideStrings(trimmed) { segment ->
                        segment
                            .replace(Regex("""\s*(===|!==|<<=|>>=|\?\?=|=>|==|!=|<=|>=|\+=|-=|\*=|/=|%=|\.=|&=|\|=|\^=)\s*"""), " $1 ")
                            .replace(Regex("""(?<![<>=!:+*/%&|^?.-])\s*=\s*(?!=|>)"""), " = ")
                            .replace(Regex("""[ \t]+"""), " ")
                    }.trimEnd()
                    val result = indent.repeat(level) + formatted
                    val opens = structure.count { it == '{' }
                    val closes = structure.count { it == '}' } - if (closesFirst) 1 else 0
                    level = (level + opens - closes).coerceAtLeast(0)
                    if (heredocMatch != null) heredocEnd = heredocMatch.groupValues[1]
                    result
                }
            }
        }
    }

    private fun formatMarkup(source: String, indent: String): String {
        if (source.contains("<!--") || hasUnsafeInlineAdjacency(source)) {
            return source
        }
        val tokens = tokenizeMarkup(source)
        val lines = mutableListOf<String>()
        var level = 0
        var index = 0
        while (index < tokens.size) {
            val token = tokens[index]
            when (token.type) {
                MarkupTokenType.CLOSE -> {
                    level = (level - 1).coerceAtLeast(0)
                    lines += indent.repeat(level) + token.text.trim()
                }
                MarkupTokenType.OPEN -> {
                    val rawText = tokens.getOrNull(index + 1)
                    val rawClose = tokens.getOrNull(index + 2)
                    if (token.name.lowercase() in RAW_TAGS &&
                        rawText?.type == MarkupTokenType.RAW_TEXT &&
                        rawClose?.type == MarkupTokenType.CLOSE &&
                        rawClose.name.equals(token.name, ignoreCase = true)
                    ) {
                        // Text in pre/textarea and string-like regions in script/style is data.
                        lines += indent.repeat(level) + token.text.trim() + rawText.text + rawClose.text.trim()
                        index += 2
                    } else {
                        val matchingClose = findMatchingClose(tokens, index)
                        val hasMixedContent = matchingClose != null &&
                            hasDirectText(tokens, index, matchingClose) &&
                            hasDirectChildTag(tokens, index, matchingClose)
                        if (matchingClose != null && hasMixedContent) {
                            val mixed = tokens.subList(index, matchingClose + 1)
                                .joinToString(separator = "") { it.text }
                                .trim()
                            lines += indent.repeat(level) + mixed
                            index = matchingClose
                        } else {
                            val textToken = tokens.getOrNull(index + 1)
                            val closeToken = tokens.getOrNull(index + 2)
                            if (textToken?.type == MarkupTokenType.TEXT &&
                                closeToken?.type == MarkupTokenType.CLOSE &&
                                closeToken.name.equals(token.name, ignoreCase = true)
                            ) {
                                val innerText = if (token.name.lowercase() in INLINE_TAGS) {
                                    textToken.text
                                } else {
                                    textToken.text.trim()
                                }
                                lines += indent.repeat(level) + token.text.trim() +
                                    innerText + closeToken.text.trim()
                                index += 2
                            } else {
                                lines += indent.repeat(level) + token.text.trim()
                                if (!token.isVoid) level++
                            }
                        }
                    }
                }
                MarkupTokenType.RAW_TEXT -> {
                    token.text.trim('\n', '\r').lineSequence().forEach { rawLine ->
                        lines += indent.repeat(level) + rawLine.trimEnd()
                    }
                }
                MarkupTokenType.TEXT -> {
                    val text = token.text.trim()
                    if (text.isNotEmpty()) lines += indent.repeat(level) + text
                }
                MarkupTokenType.SINGLE -> lines += indent.repeat(level) + token.text.trim()
            }
            index++
        }
        return lines.joinToString("\n")
    }

    private fun hasUnsafeInlineAdjacency(source: String): Boolean {
        val closeOpenUnsafe = CLOSE_OPEN_BOUNDARY.findAll(source).any { match ->
            match.groupValues[2].isEmpty() &&
                match.groupValues[1].lowercase() in INLINE_TAGS &&
                match.groupValues[3].lowercase() in INLINE_TAGS
        }
        if (closeOpenUnsafe) return true
        return VOID_OPEN_BOUNDARY.findAll(source).any { match ->
            match.groupValues[1].isEmpty() && match.groupValues[2].lowercase() in INLINE_TAGS
        }
    }

    private fun hasDirectText(tokens: List<MarkupToken>, openIndex: Int, closeIndex: Int): Boolean {
        var depth = 0
        for (index in openIndex + 1 until closeIndex) {
            when (tokens[index].type) {
                MarkupTokenType.OPEN -> depth++
                MarkupTokenType.CLOSE -> depth--
                MarkupTokenType.TEXT -> if (depth == 0 && tokens[index].text.isNotBlank()) return true
                else -> Unit
            }
        }
        return false
    }

    private fun hasDirectChildTag(
        tokens: List<MarkupToken>,
        openIndex: Int,
        closeIndex: Int,
    ): Boolean {
        var depth = 0
        for (index in openIndex + 1 until closeIndex) {
            when (tokens[index].type) {
                MarkupTokenType.OPEN -> {
                    if (depth == 0) return true
                    depth++
                }
                MarkupTokenType.CLOSE -> depth--
                MarkupTokenType.SINGLE -> if (depth == 0) return true
                else -> Unit
            }
        }
        return false
    }

    private fun findMatchingClose(tokens: List<MarkupToken>, openIndex: Int): Int? {
        val name = tokens[openIndex].name
        var depth = 0
        for (index in openIndex + 1 until tokens.size) {
            val token = tokens[index]
            if (token.name.equals(name, ignoreCase = true)) {
                if (token.type == MarkupTokenType.OPEN) depth++
                if (token.type == MarkupTokenType.CLOSE) {
                    if (depth == 0) return index
                    depth--
                }
            }
        }
        return null
    }

    private fun tokenizeMarkup(source: String): List<MarkupToken> {
        val tokens = mutableListOf<MarkupToken>()
        var index = 0
        while (index < source.length) {
            val open = source.indexOf('<', index)
            if (open < 0) {
                tokens += MarkupToken(MarkupTokenType.TEXT, source.substring(index))
                break
            }
            if (open > index) {
                tokens += MarkupToken(MarkupTokenType.TEXT, source.substring(index, open))
            }
            val end = when {
                source.startsWith("<!--", open) -> source.indexOf("-->", open + 4)
                    .let { if (it < 0) source.lastIndex else it + 2 }
                source.startsWith("<![CDATA[", open) -> source.indexOf("]]>", open + 9)
                    .let { if (it < 0) source.lastIndex else it + 2 }
                source.startsWith("<?", open) -> source.indexOf("?>", open + 2)
                    .let { if (it < 0) findTagEnd(source, open) else it + 1 }
                else -> findTagEnd(source, open)
            }
            val tag = source.substring(open, (end + 1).coerceAtMost(source.length))
            val name = tagName(tag)
            val lowerName = name.lowercase()
            val isClose = tag.startsWith("</")
            val isSingle = tag.startsWith("<!") || tag.startsWith("<?") ||
                tag.endsWith("/>") || lowerName in VOID_TAGS
            val type = when {
                isClose -> MarkupTokenType.CLOSE
                isSingle -> MarkupTokenType.SINGLE
                else -> MarkupTokenType.OPEN
            }
            tokens += MarkupToken(type, tag, name, isSingle)
            index = end + 1

            if (type == MarkupTokenType.OPEN && lowerName in RAW_TAGS) {
                val closeStart = source.indexOf("</$name", index, ignoreCase = true)
                if (closeStart >= 0) {
                    if (closeStart > index) {
                        tokens += MarkupToken(
                            MarkupTokenType.RAW_TEXT,
                            source.substring(index, closeStart),
                        )
                    }
                    index = closeStart
                }
            }
        }
        return tokens
    }

    private fun findTagEnd(source: String, start: Int): Int {
        var quote: Char? = null
        for (index in start + 1 until source.length) {
            val char = source[index]
            if (quote != null) {
                if (char == quote && source.getOrNull(index - 1) != '\\') quote = null
            } else if (char == '\'' || char == '"' || char == '`') {
                quote = char
            } else if (char == '>') {
                return index
            }
        }
        return source.lastIndex
    }

    private fun tagName(tag: String): String {
        return tag
            .removePrefix("</")
            .removePrefix("<")
            .trimStart()
            .takeWhile { it.isLetterOrDigit() || it == ':' || it == '-' }
    }

    private fun findTripleQuote(line: String): String? {
        var quote: Char? = null
        var index = 0
        while (index < line.length) {
            val char = line[index]
            if (quote == null) {
                if (char == '#') return null
                if (line.startsWith("\"\"\"", index)) return "\"\"\""
                if (line.startsWith("'''", index)) return "'''"
                if (char == '\'' || char == '"' || char == '`') quote = char
            } else if (char == '\\') {
                index++
            } else if (char == quote) {
                quote = null
            }
            index++
        }
        return null
    }

    private fun countUnescaped(source: String, value: String): Int {
        var count = 0
        var index = 0
        while (index <= source.length - value.length) {
            if (source.startsWith(value, index) && (index == 0 || source[index - 1] != '\\')) {
                count++
                index += value.length
            } else {
                index++
            }
        }
        return count
    }

    private fun findUnclosedQuote(
        source: String,
        initialQuote: Char?,
        hashComments: Boolean,
        slashComments: Boolean = false,
    ): Char? {
        var quote = initialQuote
        var index = 0
        while (index < source.length) {
            val char = source[index]
            val next = source.getOrNull(index + 1)
            if (quote != null) {
                if (char == '\\') {
                    index++
                } else if (char == quote) {
                    quote = null
                }
            } else {
                if (hashComments && char == '#') break
                if (slashComments && char == '/' && next == '/') break
                if (char == '\'' || char == '"' || char == '`') quote = char
            }
            index++
        }
        return quote
    }

    private fun transformOutsideStrings(source: String, transform: (String) -> String): String {
        val result = StringBuilder()
        val plain = StringBuilder()
        var quote: Char? = null
        var index = 0

        fun flushPlain() {
            if (plain.isNotEmpty()) {
                result.append(transform(plain.toString()))
                plain.clear()
            }
        }

        while (index < source.length) {
            val char = source[index]
            if (quote == null) {
                if (char == '\'' || char == '"' || char == '`') {
                    flushPlain()
                    quote = char
                    result.append(char)
                } else {
                    plain.append(char)
                }
            } else {
                result.append(char)
                if (char == '\\' && index + 1 < source.length) {
                    result.append(source[++index])
                } else if (char == quote) {
                    quote = null
                }
            }
            index++
        }
        flushPlain()
        return result.toString()
    }

    private fun findCommentStart(source: String, marker: Char): Int {
        var quote: Char? = null
        var index = 0
        while (index < source.length) {
            val char = source[index]
            if (quote == null) {
                if (char == '\'' || char == '"' || char == '`') quote = char
                else if (char == marker) return index
            } else if (char == '\\') {
                index++
            } else if (char == quote) {
                quote = null
            }
            index++
        }
        return -1
    }

    private fun stripPhpStructure(source: String, initiallyInBlockComment: Boolean): Pair<String, Boolean> {
        val result = StringBuilder()
        var quote: Char? = null
        var inBlockComment = initiallyInBlockComment
        var index = 0
        while (index < source.length) {
            val char = source[index]
            val next = source.getOrNull(index + 1)
            when {
                inBlockComment && char == '*' && next == '/' -> {
                    inBlockComment = false
                    index++
                }
                inBlockComment -> Unit
                quote != null && char == '\\' -> index++
                quote != null && char == quote -> quote = null
                quote != null -> Unit
                char == '\'' || char == '"' || char == '`' -> quote = char
                char == '/' && next == '*' -> {
                    inBlockComment = true
                    index++
                }
                char == '/' && next == '/' -> break
                char == '#' -> break
                else -> result.append(char)
            }
            index++
        }
        return result.toString() to inBlockComment
    }

    private fun preserveFinalNewline(source: String, formatted: String): String {
        val clean = formatted.trimEnd('\n', '\r')
        return if (source.endsWith("\n") || source.endsWith("\r")) "$clean\n" else clean
    }

    private data class MarkupToken(
        val type: MarkupTokenType,
        val text: String,
        val name: String = "",
        val isVoid: Boolean = false,
    )

    private enum class MarkupTokenType { OPEN, CLOSE, SINGLE, TEXT, RAW_TEXT }

    private const val PYTHON_TAB_STOP = 8
    private val HEREDOC_START = Regex("""<<<\s*['"]?([A-Za-z_][A-Za-z0-9_]*)['"]?""")
    private val CLOSE_OPEN_BOUNDARY = Regex("""</([A-Za-z0-9:-]+)>(\s*)<([A-Za-z0-9:-]+)(?:\s|>)""")
    private val VOID_OPEN_BOUNDARY = Regex(
        """<(?:area|base|br|col|embed|hr|img|input|link|meta|param|source|track|wbr)\b[^>]*>(\s*)<([A-Za-z0-9:-]+)(?:\s|>)""",
        RegexOption.IGNORE_CASE,
    )
    private val RAW_TAGS = setOf("pre", "textarea", "script", "style")
    private val INLINE_TAGS = setOf(
        "a", "abbr", "b", "bdi", "bdo", "br", "button", "cite", "code", "data", "del",
        "dfn", "em", "i", "img", "input", "ins", "kbd", "label", "mark", "q", "s",
        "samp", "select", "small", "span", "strong", "sub", "sup", "textarea", "time",
        "u", "var", "wbr",
    )
    private val VOID_TAGS = setOf(
        "area", "base", "br", "col", "embed", "hr", "img", "input", "link", "meta",
        "param", "source", "track", "wbr",
    )
}
