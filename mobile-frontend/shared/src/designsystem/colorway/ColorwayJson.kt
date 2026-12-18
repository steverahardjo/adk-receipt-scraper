package sjrah.saku.designsystem.colorway

import androidx.compose.runtime.Immutable

/**
 * A parsed JSON value.
 *
 * The colorway files are flat objects of strings, so the reader stays deliberately small instead of
 * pulling in a serialization runtime and compiler plugin the toolchain does not configure.
 */
@Immutable
internal sealed interface JsonValue {
    @Immutable
    data class Obj(val fields: Map<String, JsonValue>) : JsonValue

    @Immutable
    data class Arr(val items: List<JsonValue>) : JsonValue

    @Immutable
    data class Text(val value: String) : JsonValue

    @Immutable
    data class Num(val value: Double) : JsonValue

    @Immutable
    data class Bool(val value: Boolean) : JsonValue

    data object Null : JsonValue
}

/** A minimal RFC 8259 JSON reader: enough for the bundled colorway files and nothing more. */
internal object ColorwayJson {
    /**
     * Parses [source] into a [JsonValue].
     *
     * @throws IllegalArgumentException when the text is not valid JSON, naming the offset.
     */
    fun parse(source: String): JsonValue = Reader(source).parseDocument()

    private class Reader(private val source: String) {
        private var index = 0

        fun parseDocument(): JsonValue {
            skipWhitespace()
            val value = parseValue()
            skipWhitespace()
            if (index != source.length) fail("unexpected trailing content")
            return value
        }

        private fun parseValue(): JsonValue {
            if (index >= source.length) fail("unexpected end of input")
            return when (val char = source[index]) {
                '{' -> parseObject()
                '[' -> parseArray()
                '"' -> JsonValue.Text(parseString())
                't' -> parseWord("true", JsonValue.Bool(true))
                'f' -> parseWord("false", JsonValue.Bool(false))
                'n' -> parseWord("null", JsonValue.Null)
                else -> if (char == '-' || char.isDigit()) parseNumber() else fail("unexpected '$char'")
            }
        }

        private fun parseObject(): JsonValue.Obj {
            expect('{')
            skipWhitespace()
            val fields = LinkedHashMap<String, JsonValue>()
            if (peek() == '}') {
                index++
                return JsonValue.Obj(fields)
            }
            while (true) {
                skipWhitespace()
                if (peek() != '"') fail("expected a string key")
                val key = parseString()
                skipWhitespace()
                expect(':')
                skipWhitespace()
                fields[key] = parseValue()
                skipWhitespace()
                when (peek()) {
                    ',' -> index++
                    '}' -> {
                        index++
                        return JsonValue.Obj(fields)
                    }
                    else -> fail("expected ',' or '}'")
                }
            }
        }

        private fun parseArray(): JsonValue.Arr {
            expect('[')
            skipWhitespace()
            val items = ArrayList<JsonValue>()
            if (peek() == ']') {
                index++
                return JsonValue.Arr(items)
            }
            while (true) {
                skipWhitespace()
                items += parseValue()
                skipWhitespace()
                when (peek()) {
                    ',' -> index++
                    ']' -> {
                        index++
                        return JsonValue.Arr(items)
                    }
                    else -> fail("expected ',' or ']'")
                }
            }
        }

        private fun parseString(): String {
            expect('"')
            val builder = StringBuilder()
            while (index < source.length) {
                when (val char = source[index++]) {
                    '"' -> return builder.toString()
                    '\\' -> builder.append(parseEscape())
                    else -> {
                        if (char < ' ') fail("unescaped control character")
                        builder.append(char)
                    }
                }
            }
            fail("unterminated string")
        }

        private fun parseEscape(): Char {
            if (index >= source.length) fail("unterminated escape")
            return when (val char = source[index++]) {
                '"' -> '"'
                '\\' -> '\\'
                '/' -> '/'
                'b' -> '\b'
                'f' -> '\u000C'
                'n' -> '\n'
                'r' -> '\r'
                't' -> '\t'
                'u' -> {
                    if (index + 4 > source.length) fail("truncated unicode escape")
                    val hex = source.substring(index, index + 4)
                    index += 4
                    hex.toIntOrNull(16)?.toChar() ?: fail("invalid unicode escape \"$hex\"")
                }
                else -> fail("unknown escape \"\\$char\"")
            }
        }

        private fun parseNumber(): JsonValue.Num {
            val start = index
            if (peek() == '-') index++
            while (index < source.length && (source[index].isDigit() || source[index] in ".eE+-")) {
                index++
            }
            val literal = source.substring(start, index)
            val number = literal.toDoubleOrNull() ?: fail("invalid number \"$literal\"")
            return JsonValue.Num(number)
        }

        private fun parseWord(word: String, value: JsonValue): JsonValue {
            if (!source.startsWith(word, index)) fail("expected \"$word\"")
            index += word.length
            return value
        }

        private fun expect(char: Char) {
            if (peek() != char) fail("expected '$char'")
            index++
        }

        private fun peek(): Char? = source.getOrNull(index)

        private fun skipWhitespace() {
            while (index < source.length && source[index].isWhitespace()) index++
        }

        private fun fail(message: String): Nothing =
            throw IllegalArgumentException("Invalid JSON at offset $index: $message")
    }
}
