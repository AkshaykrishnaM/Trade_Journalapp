package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LavenderAccent

/**
 * Pure Kotlin offline Markdown renderer for trading journal notes & pre-market plans.
 * Supports headings (#, ##), bullet/numbered lists, code blocks/inline code, bold (**), and italic (*).
 */
@Composable
fun MarkdownTextView(
    markdown: String,
    modifier: Modifier = Modifier,
    maxBlocks: Int = Int.MAX_VALUE
) {
    val lines = remember(markdown) { markdown.lines() }
    val codeBg = MaterialTheme.colorScheme.surfaceVariant
    val accent = LavenderAccent
    val onSurface = MaterialTheme.colorScheme.onSurface
    val muted = MaterialTheme.colorScheme.onSurfaceVariant

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        var inCodeBlock = false
        var codeBuffer = StringBuilder()
        var rendered = 0

        for (rawLine in lines) {
            if (rendered >= maxBlocks) break
            val trimmed = rawLine.trimEnd()
            if (trimmed.trimStart().startsWith("```")) {
                if (inCodeBlock) {
                    Text(
                        text = codeBuffer.toString().trimEnd(),
                        fontFamily = FontFamily.Monospace,
                        fontSize = 12.sp,
                        color = onSurface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(codeBg, RoundedCornerShape(8.dp))
                            .padding(8.dp)
                    )
                    codeBuffer = StringBuilder()
                    inCodeBlock = false
                    rendered++
                } else {
                    inCodeBlock = true
                }
                continue
            }
            if (inCodeBlock) {
                codeBuffer.appendLine(rawLine)
                continue
            }

            if (trimmed.isBlank()) {
                continue
            }

            when {
                trimmed.startsWith("## ") -> {
                    Text(
                        text = parseInlineMarkdown(trimmed.removePrefix("## "), accent, codeBg),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = accent
                    )
                    rendered++
                }
                trimmed.startsWith("# ") -> {
                    Text(
                        text = parseInlineMarkdown(trimmed.removePrefix("# "), accent, codeBg),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = onSurface
                    )
                    rendered++
                }
                trimmed.startsWith("- ") || trimmed.startsWith("* ") -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text("•", color = accent, style = MaterialTheme.typography.bodyMedium)
                        Text(
                            text = parseInlineMarkdown(trimmed.drop(2), accent, codeBg),
                            style = MaterialTheme.typography.bodyMedium,
                            color = onSurface,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    rendered++
                }
                trimmed.startsWith("> ") -> {
                    Text(
                        text = parseInlineMarkdown(trimmed.removePrefix("> "), accent, codeBg),
                        style = MaterialTheme.typography.bodySmall,
                        fontStyle = FontStyle.Italic,
                        color = muted,
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(codeBg.copy(alpha = 0.6f), RoundedCornerShape(6.dp))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                    rendered++
                }
                else -> {
                    Text(
                        text = parseInlineMarkdown(trimmed, accent, codeBg),
                        style = MaterialTheme.typography.bodyMedium,
                        color = onSurface
                    )
                    rendered++
                }
            }
        }
        if (inCodeBlock && codeBuffer.isNotEmpty() && rendered < maxBlocks) {
            Text(
                text = codeBuffer.toString().trimEnd(),
                fontFamily = FontFamily.Monospace,
                fontSize = 12.sp,
                color = onSurface,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(codeBg, RoundedCornerShape(8.dp))
                    .padding(8.dp)
            )
        }
    }
}

private fun parseInlineMarkdown(
    text: String,
    accent: Color,
    codeBg: Color
): AnnotatedString = buildAnnotatedString {
    var i = 0
    while (i < text.length) {
        when {
            text.startsWith("**", i) -> {
                val end = text.indexOf("**", i + 2)
                if (end > i + 2) {
                    withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                        append(text.substring(i + 2, end))
                    }
                    i = end + 2
                } else {
                    append(text[i])
                    i++
                }
            }
            text[i] == '`' -> {
                val end = text.indexOf('`', i + 1)
                if (end > i + 1) {
                    withStyle(
                        SpanStyle(
                            fontFamily = FontFamily.Monospace,
                            background = codeBg,
                            color = accent
                        )
                    ) {
                        append(text.substring(i + 1, end))
                    }
                    i = end + 1
                } else {
                    append(text[i])
                    i++
                }
            }
            text[i] == '*' && !text.startsWith("**", i) -> {
                val end = text.indexOf('*', i + 1)
                if (end > i + 1) {
                    withStyle(SpanStyle(fontStyle = FontStyle.Italic)) {
                        append(text.substring(i + 1, end))
                    }
                    i = end + 1
                } else {
                    append(text[i])
                    i++
                }
            }
            else -> {
                append(text[i])
                i++
            }
        }
    }
}
