package com.example.nc

import java.util.Locale
import kotlin.math.roundToInt

object NcTransformTools {

    fun renumberLines(code: String, start: Int = 10, step: Int = 10): String {
        var n = start
        return code.split('\n').joinToString("\n") { line ->
            val trimmed = line.trim()
            if (trimmed.isEmpty() || trimmed == "%" || (trimmed.startsWith("(") && trimmed.endsWith(")")) || trimmed.startsWith(";")) {
                line
            } else {
                val withoutN = line.replaceFirst(Regex("^\\s*N\\d+\\s*", RegexOption.IGNORE_CASE), "")
                val result = "N$n $withoutN".trimEnd()
                n += step
                result
            }
        }
    }

    fun stripLineNumbers(code: String): String {
        return code.split('\n').joinToString("\n") { line ->
            line.replaceFirst(Regex("^\\s*N\\d+\\s*", RegexOption.IGNORE_CASE), "")
        }
    }

    fun formatSpaces(code: String): String {
        val wordRegex = Regex("([A-Za-z][+-]?\\d*(?:\\.\\d+)?)")
        return code.split('\n').joinToString("\n") { line ->
            val trimmed = line.trim()
            if (trimmed.isEmpty() || trimmed.startsWith("(") || trimmed.startsWith(";") || trimmed == "%") {
                trimmed
            } else {
                val commentPart = Regex("(\\(.*\\)|;.*)$").find(trimmed)?.value ?: ""
                val codePart = if (commentPart.isNotEmpty()) trimmed.removeSuffix(commentPart).trim() else trimmed
                val formattedCode = wordRegex.findAll(codePart).joinToString(" ") { it.value.uppercase(Locale.US) }
                if (commentPart.isNotEmpty()) "$formattedCode $commentPart".trim() else formattedCode
            }
        }
    }

    fun scaleWord(code: String, letter: Char, factor: Float): String {
        val target = letter.uppercaseChar()
        val regex = Regex("\\b($target)([+-]?\\d+(?:\\.\\d+)?)", RegexOption.IGNORE_CASE)
        return code.split('\n').joinToString("\n") { line ->
            transformOutsideComments(line) { part ->
                regex.replace(part) { m ->
                    val num = m.groupValues[2].toFloatOrNull() ?: return@replace m.value
                    val scaled = (num * factor).roundToInt().coerceAtLeast(1)
                    "$target$scaled"
                }
            }
        }
    }

    fun shiftAxis(code: String, axis: Char, delta: Float): String {
        val target = axis.uppercaseChar()
        val regex = Regex("($target)([+-]?\\d+(?:\\.\\d+)?)", RegexOption.IGNORE_CASE)
        return code.split('\n').joinToString("\n") { line ->
            transformOutsideComments(line) { part ->
                regex.replace(part) { m ->
                    val num = m.groupValues[2].toFloatOrNull() ?: return@replace m.value
                    val shifted = num + delta
                    "$target${formatCoord(shifted)}"
                }
            }
        }
    }

    fun mirrorAxis(code: String, axis: Char): String {
        val target = axis.uppercaseChar()
        val centerLetter = when (target) {
            'X' -> 'I'
            'Y' -> 'J'
            else -> 'K'
        }
        val coordRegex = Regex("($target|$centerLetter)([+-]?\\d+(?:\\.\\d+)?)", RegexOption.IGNORE_CASE)
        val arcRegex = Regex("\\bG0?([23])\\b", RegexOption.IGNORE_CASE)

        return code.split('\n').joinToString("\n") { line ->
            transformOutsideComments(line) { part ->
                var out = coordRegex.replace(part) { m ->
                    val ltr = m.groupValues[1].uppercase(Locale.US)
                    val num = m.groupValues[2].toFloatOrNull() ?: return@replace m.value
                    "$ltr${formatCoord(-num)}"
                }
                out = arcRegex.replace(out) { m ->
                    if (m.groupValues[1] == "2") "G03" else "G02"
                }
                out
            }
        }
    }

    fun stripComments(code: String): String {
        return code.split('\n').mapNotNull { line ->
            var cleaned = line.replace(Regex("\\([^)]*\\)"), " ")
            val semi = cleaned.indexOf(';')
            if (semi >= 0) cleaned = cleaned.substring(0, semi)
            cleaned.trim().takeIf { it.isNotEmpty() }
        }.joinToString("\n")
    }

    fun replaceAll(code: String, find: String, replace: String, caseSensitive: Boolean): Pair<String, Int> {
        if (find.isEmpty()) return code to 0
        val opts = if (caseSensitive) emptySet() else setOf(RegexOption.IGNORE_CASE)
        val regex = Regex(Regex.escape(find), opts)
        val count = regex.findAll(code).count()
        val updated = regex.replace(code, Regex.escapeReplacement(replace))
        return updated to count
    }

    private fun transformOutsideComments(line: String, transform: (String) -> String): String {
        val semiIdx = line.indexOf(';')
        val preSemi = if (semiIdx >= 0) line.substring(0, semiIdx) else line
        val semiPart = if (semiIdx >= 0) line.substring(semiIdx) else ""
        val parenRegex = Regex("\\([^)]*\\)")
        val sb = StringBuilder()
        var last = 0
        for (m in parenRegex.findAll(preSemi)) {
            sb.append(transform(preSemi.substring(last, m.range.first)))
            sb.append(m.value)
            last = m.range.last + 1
        }
        sb.append(transform(preSemi.substring(last)))
        sb.append(semiPart)
        return sb.toString()
    }

    private fun formatCoord(v: Float): String {
        val rounded = (v * 1000f).roundToInt() / 1000f
        return if (rounded % 1f == 0f) {
            rounded.toInt().toString()
        } else {
            String.format(Locale.US, "%.3f", rounded).trimEnd('0').trimEnd('.')
        }
    }
}
