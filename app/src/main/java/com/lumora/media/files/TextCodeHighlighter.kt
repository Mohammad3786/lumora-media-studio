package com.lumora.media.files

object TextCodeHighlighter {
    fun formatJson(raw: String, indentSpaces: Int = 2): Result<String> = runCatching {
        val trimmed = raw.trim()
        require(trimmed.startsWith("{") || trimmed.startsWith("[")) {
            "Not valid JSON object or array"
        }
        val indent = " ".repeat(indentSpaces)
        val out = StringBuilder(trimmed.length + 32)
        var depth = 0
        var inString = false
        var escaped = false

        var i = 0
        while (i < trimmed.length) {
            val ch = trimmed[i]
            if (inString) {
                out.append(ch)
                if (escaped) {
                    escaped = false
                } else if (ch == '\\') {
                    escaped = true
                } else if (ch == '"') {
                    inString = false
                }
            } else {
                when (ch) {
                    '"' -> {
                        inString = true
                        out.append(ch)
                    }
                    '{', '[' -> {
                        out.append(ch)
                        val nextNonWs = nextNonWhitespace(trimmed, i + 1)
                        if (nextNonWs != '}' && nextNonWs != ']') {
                            depth++
                            out.append('\n').append(indent.repeat(depth))
                        }
                    }
                    '}', ']' -> {
                        val prevNonWs = prevNonWhitespace(trimmed, i - 1)
                        if (prevNonWs != '{' && prevNonWs != '[') {
                            depth = (depth - 1).coerceAtLeast(0)
                            out.append('\n').append(indent.repeat(depth))
                        }
                        out.append(ch)
                    }
                    ',' -> {
                        out.append(",\n").append(indent.repeat(depth))
                    }
                    ':' -> {
                        out.append(": ")
                    }
                    ' ', '\t', '\r', '\n' -> {
                        // Skip extra whitespace outside strings
                    }
                    else -> out.append(ch)
                }
            }
            i++
        }
        require(!inString) { "Unterminated JSON string" }
        require(depth == 0) { "Unbalanced JSON brackets" }
        out.toString()
    }

    private fun nextNonWhitespace(s: String, start: Int): Char? {
        for (idx in start until s.length) {
            if (!s[idx].isWhitespace()) return s[idx]
        }
        return null
    }

    private fun prevNonWhitespace(s: String, start: Int): Char? {
        for (idx in start downTo 0) {
            if (!s[idx].isWhitespace()) return s[idx]
        }
        return null
    }

    fun parseCsv(raw: String, maxRows: Int = 200): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        val lines = raw.lineSequence().take(maxRows)
        for (line in lines) {
            if (line.isBlank()) continue
            val cells = mutableListOf<String>()
            val current = StringBuilder()
            var inQuotes = false
            var i = 0
            while (i < line.length) {
                val ch = line[i]
                when {
                    ch == '"' -> {
                        if (inQuotes && i + 1 < line.length && line[i + 1] == '"') {
                            current.append('"')
                            i++
                        } else {
                            inQuotes = !inQuotes
                        }
                    }
                    ch == ',' && !inQuotes -> {
                        cells.add(current.toString().trim())
                        current.clear()
                    }
                    else -> current.append(ch)
                }
                i++
            }
            cells.add(current.toString().trim())
            rows.add(cells)
        }
        return rows
    }

    fun wordCount(text: String): Int {
        if (text.isBlank()) return 0
        return text.trim().split(Regex("\\s+")).size
    }

    fun lineCount(text: String): Int {
        if (text.isEmpty()) return 1
        return text.count { it == '\n' } + 1
    }

    fun replaceAll(text: String, find: String, replacement: String, ignoreCase: Boolean = true): Pair<String, Int> {
        if (find.isEmpty()) return text to 0
        val regex = Regex(Regex.escape(find), if (ignoreCase) setOf(RegexOption.IGNORE_CASE) else emptySet())
        val matches = regex.findAll(text).count()
        return regex.replace(text, Regex.escapeReplacement(replacement)) to matches
    }
}
