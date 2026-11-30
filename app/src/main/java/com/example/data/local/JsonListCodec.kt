package com.example.data.local

/**
 * Pure Kotlin JSON array/map codec (no Android org.json stub dependency so JVM unit tests run natively).
 */
object JsonListCodec {
    fun encodeStringList(list: List<String>): String {
        val sb = StringBuilder("[")
        list.forEachIndexed { idx, item ->
            if (idx > 0) sb.append(',')
            sb.append('"').append(escapeJsonString(item)).append('"')
        }
        sb.append(']')
        return sb.toString()
    }

    fun decodeStringList(json: String?): List<String> {
        if (json.isNullOrBlank()) return emptyList()
        val trimmed = json.trim()
        if (!trimmed.startsWith("[") || !trimmed.endsWith("]")) return emptyList()
        val result = mutableListOf<String>()
        var i = 1
        val end = trimmed.length - 1
        while (i < end) {
            while (i < end && (trimmed[i].isWhitespace() || trimmed[i] == ',')) i++
            if (i >= end) break
            if (trimmed[i] == '"') {
                val (parsed, nextIdx) = readJsonString(trimmed, i) ?: break
                if (parsed.isNotEmpty()) result.add(parsed)
                i = nextIdx
            } else {
                i++
            }
        }
        return result
    }

    fun encodeBooleanMap(map: Map<String, Boolean>): String {
        val sb = StringBuilder("{")
        var first = true
        map.forEach { (k, v) ->
            if (!first) sb.append(',')
            first = false
            sb.append('"').append(escapeJsonString(k)).append("\":").append(v)
        }
        sb.append('}')
        return sb.toString()
    }

    fun decodeBooleanMap(json: String?, fallbackKeys: List<String> = emptyList()): LinkedHashMap<String, Boolean> {
        val result = LinkedHashMap<String, Boolean>()
        val trimmed = json?.trim().orEmpty()
        if (trimmed.startsWith("{") && trimmed.endsWith("}")) {
            var i = 1
            val end = trimmed.length - 1
            while (i < end) {
                while (i < end && (trimmed[i].isWhitespace() || trimmed[i] == ',')) i++
                if (i >= end) break
                if (trimmed[i] != '"') {
                    i++
                    continue
                }
                val (key, afterKey) = readJsonString(trimmed, i) ?: break
                var j = afterKey
                while (j < end && (trimmed[j].isWhitespace() || trimmed[j] == ':')) j++
                val valueStart = j
                while (j < end && trimmed[j] != ',' && !trimmed[j].isWhitespace()) j++
                val rawVal = trimmed.substring(valueStart, j)
                result[key] = rawVal.equals("true", ignoreCase = true)
                i = j
            }
        }
        if (result.isEmpty() && fallbackKeys.isNotEmpty()) {
            fallbackKeys.forEach { result[it] = false }
        }
        return result
    }

    private fun escapeJsonString(s: String): String {
        val sb = StringBuilder(s.length)
        for (ch in s) {
            when (ch) {
                '\\' -> sb.append("\\\\")
                '"' -> sb.append("\\\"")
                '\n' -> sb.append("\\n")
                '\r' -> sb.append("\\r")
                '\t' -> sb.append("\\t")
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    private fun readJsonString(src: String, startQuoteIdx: Int): Pair<String, Int>? {
        val sb = StringBuilder()
        var i = startQuoteIdx + 1
        while (i < src.length) {
            val ch = src[i]
            if (ch == '\\' && i + 1 < src.length) {
                val next = src[i + 1]
                when (next) {
                    '\\' -> sb.append('\\')
                    '"' -> sb.append('"')
                    'n' -> sb.append('\n')
                    'r' -> sb.append('\r')
                    't' -> sb.append('\t')
                    else -> sb.append(next)
                }
                i += 2
            } else if (ch == '"') {
                return sb.toString() to (i + 1)
            } else {
                sb.append(ch)
                i++
            }
        }
        return null
    }
}
