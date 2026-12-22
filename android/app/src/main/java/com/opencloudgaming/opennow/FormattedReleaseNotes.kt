package com.opencloudgaming.opennow

import android.os.Build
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
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.opencloudgaming.opennow.ui.theme.OpenNowPalette
import java.util.Locale

private val HEADING_REGEX = Regex("""^(#{1,6})\s+(.+)$""")
private val BULLET_REGEX = Regex("""^(\s*)[-*]\s+(.+)$""")
private val CODE_FENCE_REGEX = Regex("""^```""")
private val LINK_REGEX = Regex("""^\[([^\]]+)\]\(([^)\s]+)\)""")

internal sealed interface ReleaseNoteBlock {
    data class Heading(val level: Int, val text: String) : ReleaseNoteBlock
    data class Bullet(val indentLevel: Int, val text: String) : ReleaseNoteBlock
    data class CodeLine(val text: String) : ReleaseNoteBlock
    data class Paragraph(val text: String) : ReleaseNoteBlock
}

internal fun parseReleaseNoteBlocks(markdown: String): List<ReleaseNoteBlock> {
    val blocks = mutableListOf<ReleaseNoteBlock>()
    var inCodeBlock = false
    for (rawLine in markdown.lines()) {
        val trimmed = rawLine.trim()
        if (CODE_FENCE_REGEX.containsMatchIn(trimmed)) {
            inCodeBlock = !inCodeBlock
            continue
        }
        if (inCodeBlock) {
            blocks.add(ReleaseNoteBlock.CodeLine(rawLine))
            continue
        }
        if (
            trimmed.isEmpty() ||
            (trimmed.startsWith("<!--") && trimmed.endsWith("-->")) ||
            trimmed == "---" ||
            trimmed == "***"
        ) {
            continue
        }
        val headingMatch = HEADING_REGEX.matchEntire(trimmed)
        if (headingMatch != null) {
            val level = headingMatch.groupValues[1].length
            val content = headingMatch.groupValues[2].trim()
            if (content.isNotEmpty()) {
                blocks.add(ReleaseNoteBlock.Heading(level = level, text = content))
            }
            continue
        }
        val bulletMatch = BULLET_REGEX.matchEntire(rawLine)
        if (bulletMatch != null) {
            val leadingSpaces = bulletMatch.groupValues[1].replace("\t", "  ").length
            val indentLevel = (leadingSpaces / 2).coerceIn(0, 4)
            val content = bulletMatch.groupValues[2].trim()
            if (content.isNotEmpty()) {
                blocks.add(ReleaseNoteBlock.Bullet(indentLevel = indentLevel, text = content))
            }
            continue
        }
        blocks.add(ReleaseNoteBlock.Paragraph(trimmed))
    }
    return blocks
}

/**
 * Clean Compose renderer for release notes markdown without raw symbols.
 * Supports headings (#..######), fenced code blocks, nested bullet lists, and
 * inline bold (**), italic (* / _), strikethrough (~~), links ([text](url)), and code (`).
 */
@Composable
fun FormattedReleaseNotes(
    notes: String,
    modifier: Modifier = Modifier,
    textColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    accentColor: Color = OpenNowPalette.AccentDefault,
) {
    val configuration = LocalConfiguration.current
    val activeLanguage = remember(configuration) {
        val locale = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            configuration.locales.takeIf { !it.isEmpty }?.get(0)
        } else {
            @Suppress("DEPRECATION")
            configuration.locale
        } ?: Locale.getDefault()
        locale.language.lowercase(Locale.US)
    }
    val blocks = remember(notes, activeLanguage) {
        parseReleaseNoteBlocks(selectLocalizedReleaseNotes(notes, activeLanguage))
    }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        for (block in blocks) {
            when (block) {
                is ReleaseNoteBlock.Heading -> {
                    val style = when (block.level) {
                        1 -> MaterialTheme.typography.titleLarge
                        2 -> MaterialTheme.typography.titleMedium
                        3 -> MaterialTheme.typography.titleSmall
                        else -> MaterialTheme.typography.labelLarge
                    }
                    val weight = when (block.level) {
                        1 -> FontWeight.Black
                        2 -> FontWeight.ExtraBold
                        else -> FontWeight.Bold
                    }
                    val color = if (block.level >= 3) accentColor else MaterialTheme.colorScheme.onSurface
                    val topPadding = when (block.level) {
                        1 -> 8.dp
                        2 -> 6.dp
                        else -> 4.dp
                    }
                    Text(
                        text = parseMarkdownInline(block.text, accentColor),
                        style = style,
                        fontWeight = weight,
                        color = color,
                        modifier = Modifier.padding(top = topPadding),
                    )
                }
                is ReleaseNoteBlock.Bullet -> {
                    Row(
                        modifier = Modifier.padding(start = (4 + block.indentLevel * 14).dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = if (block.indentLevel > 0) "◦" else "•",
                            color = accentColor,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                        )
                        Text(
                            text = parseMarkdownInline(block.text, accentColor),
                            style = MaterialTheme.typography.bodySmall,
                            color = textColor,
                        )
                    }
                }
                is ReleaseNoteBlock.CodeLine -> {
                    Text(
                        text = block.text,
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                RoundedCornerShape(6.dp),
                            )
                            .padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
                is ReleaseNoteBlock.Paragraph -> {
                    Text(
                        text = parseMarkdownInline(block.text, accentColor),
                        style = MaterialTheme.typography.bodySmall,
                        color = textColor,
                    )
                }
            }
        }
    }
}

/**
 * Parses inline markdown (**bold**, *italic* / _italic_, ~~strike~~, [label](url), and `code`)
 * into an AnnotatedString, supporting nested inline spans inside bold/italic/strikethrough.
 */
internal fun parseMarkdownInline(
    text: String,
    linkColor: Color = OpenNowPalette.AccentDefault,
): AnnotatedString = buildAnnotatedString {
    appendMarkdownInline(this, text, linkColor)
}

private fun appendMarkdownInline(
    builder: AnnotatedString.Builder,
    text: String,
    linkColor: Color,
) {
    var i = 0
    val len = text.length
    while (i < len) {
        if (text[i] == '`') {
            val end = text.indexOf('`', i + 1)
            if (end != -1 && end > i + 1) {
                val codeText = text.substring(i + 1, end)
                builder.pushStyle(SpanStyle(fontWeight = FontWeight.Medium, fontFamily = FontFamily.Monospace))
                builder.append(codeText)
                builder.pop()
                i = end + 1
                continue
            }
        } else if (text[i] == '[') {
            val linkMatch = LINK_REGEX.find(text.substring(i))
            if (linkMatch != null) {
                val label = linkMatch.groupValues[1]
                builder.pushStyle(SpanStyle(color = linkColor, textDecoration = TextDecoration.Underline))
                appendMarkdownInline(builder, label, linkColor)
                builder.pop()
                i += linkMatch.value.length
                continue
            }
        } else if (i + 1 < len && text[i] == '*' && text[i + 1] == '*') {
            val end = text.indexOf("**", i + 2)
            if (end != -1 && end > i + 2) {
                val boldText = text.substring(i + 2, end)
                builder.pushStyle(SpanStyle(fontWeight = FontWeight.Bold))
                appendMarkdownInline(builder, boldText, linkColor)
                builder.pop()
                i = end + 2
                continue
            }
        } else if (i + 1 < len && text[i] == '~' && text[i + 1] == '~') {
            val end = text.indexOf("~~", i + 2)
            if (end != -1 && end > i + 2) {
                val strikeText = text.substring(i + 2, end)
                builder.pushStyle(SpanStyle(textDecoration = TextDecoration.LineThrough))
                appendMarkdownInline(builder, strikeText, linkColor)
                builder.pop()
                i = end + 2
                continue
            }
        } else if (text[i] == '*' || text[i] == '_') {
            val marker = text[i]
            val prevIsWord = i > 0 && text[i - 1].isLetterOrDigit()
            val nextIsValid = i + 1 < len && !text[i + 1].isWhitespace() && text[i + 1] != marker
            if (!prevIsWord && nextIsValid) {
                val end = text.indexOf(marker, i + 1)
                if (end != -1 && end > i + 1 && !text[end - 1].isWhitespace()) {
                    val italicText = text.substring(i + 1, end)
                    builder.pushStyle(SpanStyle(fontStyle = FontStyle.Italic))
                    appendMarkdownInline(builder, italicText, linkColor)
                    builder.pop()
                    i = end + 1
                    continue
                }
            }
        }
        builder.append(text[i])
        i++
    }
}

/**
 * Selects a locale-specific section from release notes when bilingual markers
 * (`<!-- lang:id -->` / `<!-- lang:en -->` or `## Bahasa Indonesia` / `## English`)
 * are present. Preserves any shared intro lines before the first language marker.
 * Falls back to the full notes when only one language is provided.
 */
internal fun selectLocalizedReleaseNotes(notes: String, languageCode: String): String {
    val wantsIndonesian = languageCode.lowercase(Locale.US) in setOf("id", "in")
    val targetKey = if (wantsIndonesian) "id" else "en"
    val sections = linkedMapOf<String, MutableList<String>>()
    val sharedIntro = mutableListOf<String>()
    var currentLang: String? = null

    for (rawLine in notes.lines()) {
        val trimmed = rawLine.trim().lowercase(Locale.US)
        val detected = when {
            trimmed == "<!-- lang:id -->" || trimmed == "## bahasa indonesia" || trimmed == "# bahasa indonesia" -> "id"
            trimmed == "<!-- lang:en -->" || trimmed == "## english" || trimmed == "# english" -> "en"
            else -> null
        }
        if (detected != null) {
            currentLang = detected
            sections.getOrPut(detected) { mutableListOf() }
            continue
        }
        val lang = currentLang
        if (lang == null) {
            sharedIntro.add(rawLine)
        } else {
            sections.getOrPut(lang) { mutableListOf() }.add(rawLine)
        }
    }

    if (!sections.containsKey("id") || !sections.containsKey("en")) {
        return notes
    }
    val chosen = sections[targetKey]?.joinToString("\n")?.trim()
    if (chosen.isNullOrEmpty()) return notes
    val intro = sharedIntro.joinToString("\n").trim()
    return if (intro.isEmpty()) chosen else "$intro\n$chosen"
}
