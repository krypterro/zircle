/*
 * Copyright Squircle CE contributors.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 */

package com.blacksquircle.ui.feature.editor.domain.formatter

import com.blacksquircle.ui.feature.editor.data.model.LanguageScope
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CodeFormatterTest {

    @Test
    fun `JSON formatter uses editor indentation`() {
        val source = """{"name":"zircle","tools":["format","fold"]}"""

        val result = CodeFormatter.format(LanguageScope.JSON, source, tabWidth = 2, useSpaces = true)

        assertEquals(
            """{
  "name": "zircle",
  "tools": [
    "format",
    "fold"
  ]
}""",
            result,
        )
    }

    @Test
    fun `HTML formatter lays out nested tags`() {
        val source = "<html><body><main><h1>Zircle</h1><br></main></body></html>"

        val result = CodeFormatter.format(LanguageScope.HTML, source, tabWidth = 2, useSpaces = true)

        assertEquals(
            """<html>
  <body>
    <main>
      <h1>Zircle</h1>
      <br>
    </main>
  </body>
</html>""",
            result,
        )
    }

    @Test
    fun `HTML formatter preserves mixed inline text spacing`() {
        val source = "<main><p>Hello <strong>world</strong>!</p></main>"

        val result = CodeFormatter.format(LanguageScope.HTML, source, tabWidth = 2, useSpaces = true)

        assertEquals("<main>\n  <p>Hello <strong>world</strong>!</p>\n</main>", result)
    }

    @Test
    fun `HTML formatter preserves adjacent inline element semantics`() {
        val source = "<p><span>a</span><span>b</span></p>"

        val result = CodeFormatter.format(LanguageScope.HTML, source, tabWidth = 2, useSpaces = true)

        assertEquals(source, result)
    }

    @Test
    fun `HTML formatter preserves documents containing comments`() {
        val source = "<span>a</span><!-- marker --><span>b</span>"

        val result = CodeFormatter.format(LanguageScope.HTML, source, tabWidth = 2, useSpaces = true)

        assertEquals(source, result)
    }

    @Test
    fun `Python formatter normalizes tabs trailing whitespace and operators`() {
        val source = "def greet(name):  \n\tmessage=\"Hello, world\"\n\tif name==\"Deck\":\n\t\tprint(message,name)\n"

        val result = CodeFormatter.format(LanguageScope.PYTHON, source, tabWidth = 4, useSpaces = true)

        assertEquals(
            "def greet(name):\n        message = \"Hello, world\"\n        if name == \"Deck\":\n                print(message, name)\n",
            result,
        )
    }

    @Test
    fun `Python formatter preserves whitespace inside triple quoted strings`() {
        val source = "def template():\n\tvalue = \"\"\"line 1\n  exact  spacing  \nline=3\"\"\"\n\treturn value\n"

        val result = CodeFormatter.format(LanguageScope.PYTHON, source, tabWidth = 4, useSpaces = true)

        assertEquals(
            "def template():\n\tvalue = \"\"\"line 1\n  exact  spacing  \nline=3\"\"\"\n        return value\n",
            result,
        )
    }

    @Test
    fun `PHP formatter normalizes brace hierarchy and spacing`() {
        val source = "<?php\nif (\$ready==true) {\n\$answer=42;\nif (\$answer>=40) {\necho \"ok\";\n}\n}\n"

        val result = CodeFormatter.format(LanguageScope.PHP, source, tabWidth = 4, useSpaces = true)

        assertEquals(
            "<?php\nif (\$ready == true) {\n    \$answer = 42;\n    if (\$answer >= 40) {\n        echo \"ok\";\n    }\n}\n",
            result,
        )
    }

    @Test
    fun `PHP formatter preserves heredoc data and ignores braces in comments`() {
        val source = "<?php\nif (\$ready) { // } stays a comment\n\$text=<<<TXT\na=b  { literal }\nTXT;\necho \$text;\n}\n"

        val result = CodeFormatter.format(LanguageScope.PHP, source, tabWidth = 4, useSpaces = true)

        assertTrue(result.contains("a=b  { literal }\nTXT;"))
        assertTrue(result.contains("    echo \$text;\n}"))
    }

    @Test
    fun `PHP formatter preserves compound assignment operators`() {
        val source = "<?php\n\$text.=\"x\";\n\$mask|=4;\n"

        val result = CodeFormatter.format(LanguageScope.PHP, source, tabWidth = 4, useSpaces = true)

        assertTrue(result.contains("\$text .= \"x\";"))
        assertTrue(result.contains("\$mask |= 4;"))
    }

    @Test
    fun `PHP formatter preserves multiline quoted string data`() {
        val source = "<?php\n\$text=\"first\na=b  { literal }\nlast\";\necho \$text;\n"

        val result = CodeFormatter.format(LanguageScope.PHP, source, tabWidth = 4, useSpaces = true)

        assertTrue(result.contains("\$text=\"first\na=b  { literal }\nlast\";"))
    }

    @Test
    fun `PHP formatter preserves mixed HTML text`() {
        val source = "<p>Hello <strong>world</strong>!</p><?php echo \$name; ?>"

        val result = CodeFormatter.format(LanguageScope.PHP, source, tabWidth = 2, useSpaces = true)

        assertTrue(result.contains("<p>Hello <strong>world</strong>!</p>"))
        assertTrue(result.contains("<?php echo \$name; ?>"))
    }

    @Test
    fun `HTML formatter preserves whitespace in preformatted content`() {
        val source = "<main><pre>  exact  spacing\nline=2</pre></main>"

        val result = CodeFormatter.format(LanguageScope.HTML, source, tabWidth = 2, useSpaces = true)

        assertTrue(result.contains("<pre>  exact  spacing\nline=2</pre>"))
    }

    @Test
    fun `formatter dispatch is based on active syntax scope`() {
        assertTrue(CodeFormatter.supports(LanguageScope.PYTHON))
        assertTrue(CodeFormatter.supports(LanguageScope.PHP))
        assertTrue(CodeFormatter.supports(LanguageScope.JSON))
        assertTrue(CodeFormatter.supports(LanguageScope.HTML))
        assertFalse(CodeFormatter.supports(LanguageScope.XML))
        assertFalse(CodeFormatter.supports(LanguageScope.TEXT))
    }
}
