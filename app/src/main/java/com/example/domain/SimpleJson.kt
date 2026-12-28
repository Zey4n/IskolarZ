package com.example.domain

/**
 * Lightweight, zero-dependency JSON parser and serializer for pure-Kotlin domain logic.
 * Supports objects, arrays, strings (with RFC 8259 escape handling), finite numbers, booleans, and null.
 */
object SimpleJson {

    private const val MAX_DEPTH = 64
    private const val MAX_EXACT_DOUBLE_LONG = 9_223_372_036_854_774_784.0 // largest double < Long.MAX_VALUE

    fun parse(input: String): Any? {
        val parser = Parser(input)
        val value = parser.parseValue(0)
        parser.skipWhitespace()
        if (!parser.isAtEnd()) {
            throw JsonParseException("Unexpected trailing character at index ${parser.index}")
        }
        return value
    }

    fun parseObject(input: String): JsonObj {
        val parsed = parse(input)
        if (parsed is Map<*, *>) {
            @Suppress("UNCHECKED_CAST")
            return JsonObj(parsed as Map<String, Any?>)
        }
        throw JsonParseException("Expected JSON object")
    }

    fun parseArray(input: String): JsonArr {
        val parsed = parse(input)
        if (parsed is List<*>) {
            return JsonArr(parsed)
        }
        throw JsonParseException("Expected JSON array")
    }

    fun stringify(value: Any?, pretty: Boolean = false): String {
        val sb = StringBuilder()
        writeValue(sb, value, pretty, 0)
        return sb.toString()
    }

    private fun writeValue(sb: StringBuilder, value: Any?, pretty: Boolean, indent: Int) {
        when (value) {
            null -> sb.append("null")
            is Boolean -> sb.append(if (value) "true" else "false")
            is Int, is Long, is Short, is Byte -> sb.append(value.toString())
            is Double -> {
                when {
                    !value.isFinite() -> sb.append("0")
                    value == 0.0 -> sb.append("0") // normalizes -0.0
                    value % 1.0 == 0.0 && value >= Long.MIN_VALUE.toDouble() && value <= MAX_EXACT_DOUBLE_LONG ->
                        sb.append(value.toLong().toString())
                    else -> sb.append(value.toString())
                }
            }
            is Float -> writeValue(sb, value.toDouble(), pretty, indent)
            is String -> writeString(sb, value)
            is JsonObj -> writeObject(sb, value.raw, pretty, indent)
            is JsonArr -> writeArray(sb, value.raw, pretty, indent)
            is Map<*, *> -> {
                @Suppress("UNCHECKED_CAST")
                writeObject(sb, value as Map<String, Any?>, pretty, indent)
            }
            is List<*> -> writeArray(sb, value, pretty, indent)
            else -> writeString(sb, value.toString())
        }
    }

    private fun writeObject(sb: StringBuilder, map: Map<String, Any?>, pretty: Boolean, indent: Int) {
        if (map.isEmpty()) {
            sb.append("{}")
            return
        }
        sb.append('{')
        var first = true
        for ((k, v) in map) {
            if (!first) sb.append(',')
            first = false
            if (pretty) {
                sb.append('\n')
                appendIndent(sb, indent + 1)
            }
            writeString(sb, k)
            sb.append(if (pretty) ": " else ":")
            writeValue(sb, v, pretty, indent + 1)
        }
        if (pretty) {
            sb.append('\n')
            appendIndent(sb, indent)
        }
        sb.append('}')
    }

    private fun writeArray(sb: StringBuilder, list: List<*>, pretty: Boolean, indent: Int) {
        if (list.isEmpty()) {
            sb.append("[]")
            return
        }
        sb.append('[')
        for (i in list.indices) {
            if (i > 0) sb.append(',')
            if (pretty) {
                sb.append('\n')
                appendIndent(sb, indent + 1)
            }
            writeValue(sb, list[i], pretty, indent + 1)
        }
        if (pretty) {
            sb.append('\n')
            appendIndent(sb, indent)
        }
        sb.append(']')
    }

    private fun appendIndent(sb: StringBuilder, indent: Int) {
        repeat(indent * 2) { sb.append(' ') }
    }

    private fun writeString(sb: StringBuilder, value: String) {
        sb.append('"')
        var i = 0
        while (i < value.length) {
            val ch = value[i]
            when (ch) {
                '"' -> sb.append("\\\"")
                '\\' -> sb.append("\\\\")
                '\b' -> sb.append("\\b")
                '\u000C' -> sb.append("\\f")
                '\n' -> sb.append("\\n")
                '\r' -> sb.append("\\r")
                '\t' -> sb.append("\\t")
                else -> {
                    if (ch.code < 0x20 || ch.isHighSurrogate() || ch.isLowSurrogate()) {
                        if (ch.isHighSurrogate() && i + 1 < value.length && value[i + 1].isLowSurrogate()) {
                            sb.append(ch)
                            sb.append(value[i + 1])
                            i++
                        } else {
                            sb.append("\\u")
                            sb.append(ch.code.toString(16).padStart(4, '0'))
                        }
                    } else {
                        sb.append(ch)
                    }
                }
            }
            i++
        }
        sb.append('"')
    }

    private class Parser(private val src: String) {
        var index: Int = 0
            private set

        fun isAtEnd(): Boolean = index >= src.length

        fun skipWhitespace() {
            while (index < src.length) {
                when (src[index]) {
                    ' ', '\t', '\n', '\r' -> index++
                    else -> return
                }
            }
        }

        fun parseValue(depth: Int): Any? {
            if (depth > MAX_DEPTH) {
                throw JsonParseException("JSON nesting depth exceeds limit ($MAX_DEPTH)")
            }
            skipWhitespace()
            if (isAtEnd()) throw JsonParseException("Unexpected end of JSON input")
            return when (val ch = src[index]) {
                '{' -> parseObj(depth + 1)
                '[' -> parseArr(depth + 1)
                '"' -> parseStr()
                't' -> parseLiteral("true", true)
                'f' -> parseLiteral("false", false)
                'n' -> parseLiteral("null", null)
                '-', in '0'..'9' -> parseNumber()
                else -> throw JsonParseException("Unexpected character '$ch' at index $index")
            }
        }

        private fun parseObj(depth: Int): Map<String, Any?> {
            expect('{')
            val map = LinkedHashMap<String, Any?>()
            skipWhitespace()
            if (peek() == '}') {
                index++
                return map
            }
            while (true) {
                skipWhitespace()
                if (peek() != '"') throw JsonParseException("Expected string key at index $index")
                val key = parseStr()
                skipWhitespace()
                expect(':')
                val value = parseValue(depth)
                map[key] = value
                skipWhitespace()
                when (val sep = next()) {
                    ',' -> continue
                    '}' -> return map
                    else -> throw JsonParseException("Expected ',' or '}' in object at index ${index - 1}, got '$sep'")
                }
            }
        }

        private fun parseArr(depth: Int): List<Any?> {
            expect('[')
            val list = ArrayList<Any?>()
            skipWhitespace()
            if (peek() == ']') {
                index++
                return list
            }
            while (true) {
                list.add(parseValue(depth))
                skipWhitespace()
                when (val sep = next()) {
                    ',' -> continue
                    ']' -> return list
                    else -> throw JsonParseException("Expected ',' or ']' in array at index ${index - 1}, got '$sep'")
                }
            }
        }

        private fun parseStr(): String {
            expect('"')
            val sb = StringBuilder()
            while (index < src.length) {
                val ch = src[index++]
                when (ch) {
                    '"' -> return sb.toString()
                    '\\' -> {
                        if (index >= src.length) throw JsonParseException("Unterminated escape sequence")
                        when (val esc = src[index++]) {
                            '"' -> sb.append('"')
                            '\\' -> sb.append('\\')
                            '/' -> sb.append('/')
                            'b' -> sb.append('\b')
                            'f' -> sb.append('\u000C')
                            'n' -> sb.append('\n')
                            'r' -> sb.append('\r')
                            't' -> sb.append('\t')
                            'u' -> {
                                if (index + 4 > src.length) {
                                    throw JsonParseException("Incomplete unicode escape at index $index")
                                }
                                var codePoint = 0
                                for (k in 0 until 4) {
                                    val digit = hexDigit(src[index + k])
                                        ?: throw JsonParseException("Invalid unicode escape at index $index")
                                    codePoint = (codePoint shl 4) or digit
                                }
                                sb.append(codePoint.toChar())
                                index += 4
                            }
                            else -> throw JsonParseException("Invalid escape character '\\$esc' at index ${index - 1}")
                        }
                    }
                    else -> {
                        if (ch.code < 0x20) {
                            throw JsonParseException("Unescaped control character in string at index ${index - 1}")
                        }
                        sb.append(ch)
                    }
                }
            }
            throw JsonParseException("Unterminated string literal")
        }

        private fun hexDigit(c: Char): Int? = when (c) {
            in '0'..'9' -> c - '0'
            in 'a'..'f' -> c - 'a' + 10
            in 'A'..'F' -> c - 'A' + 10
            else -> null
        }

        private fun parseLiteral(literal: String, result: Any?): Any? {
            if (!src.startsWith(literal, index)) {
                throw JsonParseException("Expected '$literal' at index $index")
            }
            index += literal.length
            return result
        }

        private fun parseNumber(): Number {
            val start = index
            if (peek() == '-') index++
            if (isAtEnd() || src[index] !in '0'..'9') {
                throw JsonParseException("Invalid number at index $start")
            }
            if (src[index] == '0') {
                index++
            } else {
                while (!isAtEnd() && src[index] in '0'..'9') index++
            }
            var isFloating = false
            if (peek() == '.') {
                isFloating = true
                index++
                if (isAtEnd() || src[index] !in '0'..'9') {
                    throw JsonParseException("Invalid fractional number at index $start")
                }
                while (!isAtEnd() && src[index] in '0'..'9') index++
            }
            if (peek() == 'e' || peek() == 'E') {
                isFloating = true
                index++
                if (peek() == '+' || peek() == '-') index++
                if (isAtEnd() || src[index] !in '0'..'9') {
                    throw JsonParseException("Invalid exponent in number at index $start")
                }
                while (!isAtEnd() && src[index] in '0'..'9') index++
            }
            val token = src.substring(start, index)
            if (isFloating) {
                val d = token.toDoubleOrNull()
                    ?: throw JsonParseException("Invalid double '$token'")
                if (!d.isFinite()) {
                    throw JsonParseException("Number out of finite range: '$token'")
                }
                return d
            } else {
                token.toLongOrNull()?.let { return it }
                val d = token.toDoubleOrNull()
                    ?: throw JsonParseException("Invalid number '$token'")
                if (!d.isFinite()) {
                    throw JsonParseException("Number out of finite range: '$token'")
                }
                return d
            }
        }

        private fun peek(): Char? = if (index < src.length) src[index] else null

        private fun next(): Char {
            if (index >= src.length) throw JsonParseException("Unexpected end of JSON input")
            return src[index++]
        }

        private fun expect(expected: Char) {
            if (index >= src.length || src[index] != expected) {
                val actual = if (index < src.length) "'${src[index]}'" else "EOF"
                throw JsonParseException("Expected '$expected' at index $index, got $actual")
            }
            index++
        }
    }
}

class JsonParseException(message: String) : RuntimeException(message)

class JsonObj(val raw: Map<String, Any?>) {
    fun has(key: String): Boolean = raw.containsKey(key) && raw[key] != null
    fun containsKey(key: String): Boolean = raw.containsKey(key)
    fun getString(key: String, default: String = ""): String = when (val v = raw[key]) {
        is String -> v
        is Number -> v.toString()
        is Boolean -> v.toString()
        else -> default
    }
    fun getStringOrNull(key: String): String? = raw[key] as? String
    fun getDouble(key: String, default: Double = 0.0): Double =
        getDoubleOrNull(key) ?: default
    fun getDoubleOrNull(key: String): Double? {
        val d = when (val v = raw[key]) {
            is Number -> v.toDouble()
            is String -> v.trim().toDoubleOrNull()
            else -> null
        } ?: return null
        return if (d.isFinite()) d else null
    }
    fun getLong(key: String, default: Long = 0L): Long = when (val v = raw[key]) {
        is Long -> v
        is Int -> v.toLong()
        is Short -> v.toLong()
        is Byte -> v.toLong()
        is Number -> {
            val d = v.toDouble()
            if (!d.isFinite()) default
            else if (d >= Long.MAX_VALUE.toDouble()) Long.MAX_VALUE
            else if (d <= Long.MIN_VALUE.toDouble()) Long.MIN_VALUE
            else d.toLong()
        }
        is String -> v.trim().toLongOrNull() ?: default
        else -> default
    }
    fun getInt(key: String, default: Int = 0): Int =
        getLong(key, default.toLong()).coerceIn(Int.MIN_VALUE.toLong(), Int.MAX_VALUE.toLong()).toInt()
    fun getBoolean(key: String, default: Boolean = false): Boolean = when (val v = raw[key]) {
        is Boolean -> v
        is String -> v.equals("true", ignoreCase = true)
        else -> default
    }
    fun getObjectOrNull(key: String): JsonObj? {
        val v = raw[key]
        if (v is Map<*, *>) {
            @Suppress("UNCHECKED_CAST")
            return JsonObj(v as Map<String, Any?>)
        }
        return null
    }
    fun getArrayOrNull(key: String): JsonArr? {
        val v = raw[key]
        return if (v is List<*>) JsonArr(v) else null
    }
}

class JsonArr(val raw: List<Any?>) {
    val size: Int get() = raw.size
    fun getObjectOrNull(index: Int): JsonObj? {
        val v = raw.getOrNull(index)
        if (v is Map<*, *>) {
            @Suppress("UNCHECKED_CAST")
            return JsonObj(v as Map<String, Any?>)
        }
        return null
    }
}
