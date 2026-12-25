package com.example.ui.components

import java.util.Locale

sealed interface MarkdownBlock {
  data class Heading(val level: Int, val text: String) : MarkdownBlock
  data class Paragraph(val text: String) : MarkdownBlock
  data class CodeBlock(val language: String?, val code: String) : MarkdownBlock
  data class Blockquote(val lines: List<String>) : MarkdownBlock
  data class BulletItem(val text: String, val indentLevel: Int) : MarkdownBlock
  data class TaskItem(val text: String, val checked: Boolean, val indentLevel: Int) : MarkdownBlock
  data class OrderedItem(val marker: String, val text: String, val indentLevel: Int) : MarkdownBlock
  data class Table(val headers: List<String>, val rows: List<List<String>>) : MarkdownBlock
  data object HorizontalRule : MarkdownBlock
}

sealed interface InlineToken {
  data class Plain(val text: String) : InlineToken
  data class Bold(val children: List<InlineToken>) : InlineToken
  data class Italic(val children: List<InlineToken>) : InlineToken
  data class BoldItalic(val children: List<InlineToken>) : InlineToken
  data class Strikethrough(val children: List<InlineToken>) : InlineToken
  data class Code(val text: String) : InlineToken
  data class Link(val label: String, val url: String) : InlineToken
}

private val HEADING_REGEX = Regex("""^(#{1,6})\s+(.+?)\s*#*\s*$""")
private val HORIZONTAL_RULE_REGEX = Regex("""^\s*([-*_])(?:\s*\1){2,}\s*$""")
private val TASK_LIST_REGEX = Regex("""^(\s*)[-*+]\s+\[([ xX])]\s+(.*)$""")
private val BULLET_LIST_REGEX = Regex("""^(\s*)(?:[-*+]|•)\s+(.*)$""")
private val ORDERED_LIST_REGEX = Regex("""^(\s*)(\d+)[.)]\s+(.*)$""")
private val BLOCKQUOTE_REGEX = Regex("""^\s*>\s?(.*)$""")
private val TABLE_SEPARATOR_CELL_REGEX = Regex("""^:?-{2,}:?$""")
private val BARE_URL_REGEX = Regex("""^https?://[^\s<>()]+""")

/**
 * Pure-Kotlin Markdown block parser tuned for AI assistant replies (including
 * Chinese prose, partial/unclosed code fences, checklists, and GFM tables).
 */
fun parseMarkdownBlocks(rawText: String): List<MarkdownBlock> {
  if (rawText.isBlank()) return emptyList()

  val lines = rawText.replace("\r\n", "\n").replace('\r', '\n').split('\n')
  val blocks = mutableListOf<MarkdownBlock>()
  var i = 0

  while (i < lines.size) {
    val line = lines[i]
    val trimmed = line.trim()

    // Skip blank separator lines
    if (trimmed.isEmpty()) {
      i++
      continue
    }

    // 1. Fenced code block (``` or ~~~)
    if (trimmed.startsWith("```") || trimmed.startsWith("~~~")) {
      val fenceChar = trimmed[0]
      val fenceLen = trimmed.takeWhile { it == fenceChar }.length.coerceAtLeast(3)
      val language = trimmed.drop(fenceLen).trim().ifEmpty { null }
      val codeLines = mutableListOf<String>()
      i++
      while (i < lines.size) {
        val candidate = lines[i].trim()
        if (candidate.length >= fenceLen && candidate.all { it == fenceChar }) {
          i++
          break
        }
        codeLines.add(lines[i])
        i++
      }
      blocks.add(MarkdownBlock.CodeBlock(language = language, code = codeLines.joinToString("\n")))
      continue
    }

    // 2. Horizontal rule (---, ***, ___)
    if (HORIZONTAL_RULE_REGEX.matches(line)) {
      blocks.add(MarkdownBlock.HorizontalRule)
      i++
      continue
    }

    // 3. ATX Heading (# .. ######)
    val headingMatch = HEADING_REGEX.matchEntire(trimmed)
    if (headingMatch != null) {
      val level = headingMatch.groupValues[1].length.coerceIn(1, 6)
      val content = headingMatch.groupValues[2].trim()
      blocks.add(MarkdownBlock.Heading(level = level, text = content))
      i++
      continue
    }

    // 4. GFM Pipe Table (header row + separator row)
    if (i + 1 < lines.size && isTableRowCandidate(line) && isTableSeparatorRow(lines[i + 1])) {
      val headers = splitTableCells(line)
      val rows = mutableListOf<List<String>>()
      i += 2
      while (i < lines.size && lines[i].isNotBlank() && isTableRowCandidate(lines[i])) {
        val rawCells = splitTableCells(lines[i])
        val normalized =
          if (rawCells.size < headers.size) {
            rawCells + List(headers.size - rawCells.size) { "" }
          } else {
            rawCells.take(headers.size)
          }
        rows.add(normalized)
        i++
      }
      blocks.add(MarkdownBlock.Table(headers = headers, rows = rows))
      continue
    }

    // 5. Blockquote (> ...)
    if (BLOCKQUOTE_REGEX.matches(line)) {
      val quoteLines = mutableListOf<String>()
      while (i < lines.size) {
        val match = BLOCKQUOTE_REGEX.matchEntire(lines[i]) ?: break
        quoteLines.add(match.groupValues[1])
        i++
      }
      blocks.add(MarkdownBlock.Blockquote(lines = quoteLines))
      continue
    }

    // 6. Task checklist item (- [ ] / - [x])
    val taskMatch = TASK_LIST_REGEX.matchEntire(line)
    if (taskMatch != null) {
      val indent = (taskMatch.groupValues[1].replace("\t", "  ").length / 2).coerceAtMost(4)
      val checked = taskMatch.groupValues[2].equals("x", ignoreCase = true)
      blocks.add(
        MarkdownBlock.TaskItem(
          text = taskMatch.groupValues[3].trim(),
          checked = checked,
          indentLevel = indent,
        )
      )
      i++
      continue
    }

    // 7. Unordered bullet list (-, *, +, •)
    val bulletMatch = BULLET_LIST_REGEX.matchEntire(line)
    if (bulletMatch != null) {
      val indent = (bulletMatch.groupValues[1].replace("\t", "  ").length / 2).coerceAtMost(4)
      blocks.add(
        MarkdownBlock.BulletItem(
          text = bulletMatch.groupValues[2].trim(),
          indentLevel = indent,
        )
      )
      i++
      continue
    }

    // 8. Ordered list (1. / 1))
    val orderedMatch = ORDERED_LIST_REGEX.matchEntire(line)
    if (orderedMatch != null) {
      val indent = (orderedMatch.groupValues[1].replace("\t", "  ").length / 2).coerceAtMost(4)
      blocks.add(
        MarkdownBlock.OrderedItem(
          marker = "${orderedMatch.groupValues[2]}.",
          text = orderedMatch.groupValues[3].trim(),
          indentLevel = indent,
        )
      )
      i++
      continue
    }

    // 9. Paragraph (collect contiguous plain lines, preserving explicit line breaks)
    val paraLines = mutableListOf<String>()
    while (i < lines.size) {
      val current = lines[i]
      if (current.isBlank() || startsSpecialBlock(lines, i)) break
      paraLines.add(current.trimEnd())
      i++
    }
    if (paraLines.isNotEmpty()) {
      blocks.add(MarkdownBlock.Paragraph(text = paraLines.joinToString("\n")))
    }
  }

  return blocks
}

private fun startsSpecialBlock(lines: List<String>, index: Int): Boolean {
  val line = lines[index]
  val trimmed = line.trim()
  if (trimmed.startsWith("```") || trimmed.startsWith("~~~")) return true
  if (HORIZONTAL_RULE_REGEX.matches(line)) return true
  if (HEADING_REGEX.matches(trimmed)) return true
  if (BLOCKQUOTE_REGEX.matches(line)) return true
  if (TASK_LIST_REGEX.matches(line)) return true
  if (BULLET_LIST_REGEX.matches(line)) return true
  if (ORDERED_LIST_REGEX.matches(line)) return true
  if (index + 1 < lines.size && isTableRowCandidate(line) && isTableSeparatorRow(lines[index + 1])) {
    return true
  }
  return false
}

private fun isTableRowCandidate(line: String): Boolean {
  val trimmed = line.trim()
  if (trimmed.isEmpty() || !trimmed.contains('|')) return false
  val cells = splitTableCells(trimmed)
  return cells.size >= 2
}

private fun isTableSeparatorRow(line: String): Boolean {
  val trimmed = line.trim()
  if (!trimmed.contains('|')) return false
  val cells = splitTableCells(trimmed)
  return cells.size >= 2 && cells.all { cell -> TABLE_SEPARATOR_CELL_REGEX.matches(cell.trim()) }
}

private fun splitTableCells(line: String): List<String> {
  var body = line.trim()
  if (body.startsWith("|")) body = body.drop(1)
  if (body.endsWith("|") && !body.endsWith("\\|")) body = body.dropLast(1)

  val cells = mutableListOf<String>()
  val current = StringBuilder()
  var idx = 0
  while (idx < body.length) {
    val ch = body[idx]
    if (ch == '\\' && idx + 1 < body.length && body[idx + 1] == '|') {
      current.append('|')
      idx += 2
    } else if (ch == '|') {
      cells.add(current.toString().trim())
      current.clear()
      idx++
    } else {
      current.append(ch)
      idx++
    }
  }
  cells.add(current.toString().trim())
  return cells
}

/**
 * Only allows http/https links so untrusted AI text cannot trigger arbitrary URI schemes.
 */
fun isSafeWebUrl(rawUrl: String): Boolean {
  val lower = rawUrl.trim().lowercase(Locale.ROOT)
  return lower.startsWith("https://") || lower.startsWith("http://")
}

/**
 * Parses inline Markdown spans (bold, italic, bold-italic, strikethrough, inline code,
 * links, bare http(s) URLs, and backslash escapes) safely without throwing on unmatched tokens.
 */
fun parseInlineMarkdown(input: String): List<InlineToken> {
  val tokens = mutableListOf<InlineToken>()
  val plainBuf = StringBuilder()
  var i = 0

  fun flushPlain() {
    if (plainBuf.isNotEmpty()) {
      tokens.add(InlineToken.Plain(plainBuf.toString()))
      plainBuf.clear()
    }
  }

  while (i < input.length) {
    val ch = input[i]

    // 1. Backslash escape
    if (ch == '\\' && i + 1 < input.length && input[i + 1] in "\\`*_{}[]()#+-.!~|") {
      plainBuf.append(input[i + 1])
      i += 2
      continue
    }

    // 2. Inline code (`...`)
    if (ch == '`') {
      val tickCount = input.substring(i).takeWhile { it == '`' }.length
      val delimiter = "`".repeat(tickCount)
      val end = input.indexOf(delimiter, startIndex = i + tickCount)
      if (end != -1) {
        flushPlain()
        tokens.add(InlineToken.Code(input.substring(i + tickCount, end)))
        i = end + tickCount
        continue
      }
    }

    // 3. Markdown link [label](url)
    if (ch == '[') {
      val closeBracket = input.indexOf(']', startIndex = i + 1)
      if (closeBracket != -1 && closeBracket + 1 < input.length && input[closeBracket + 1] == '(') {
        val closeParen = input.indexOf(')', startIndex = closeBracket + 2)
        if (closeParen != -1) {
          val label = input.substring(i + 1, closeBracket)
          val url = input.substring(closeBracket + 2, closeParen).trim()
          if (label.isNotEmpty() && isSafeWebUrl(url)) {
            flushPlain()
            tokens.add(InlineToken.Link(label = label, url = url))
            i = closeParen + 1
            continue
          } else if (label.isNotEmpty() && url.isNotEmpty()) {
            // Strip unsafe scheme target cleanly while keeping readable label
            flushPlain()
            tokens.add(InlineToken.Plain(label))
            i = closeParen + 1
            continue
          }
        }
      }
    }

    // 4. Bare http(s) URL
    if ((ch == 'h' || ch == 'H') &&
      (input.startsWith("https://", startIndex = i, ignoreCase = true) ||
        input.startsWith("http://", startIndex = i, ignoreCase = true))
    ) {
      val match = BARE_URL_REGEX.find(input.substring(i))
      if (match != null) {
        val trimmedUrl = match.value.trimEnd('.', ',', ';', ':', '!', '?', ')', ']', '，', '。', '！', '？', '；', '）')
        if (trimmedUrl.length > 8 && isSafeWebUrl(trimmedUrl)) {
          flushPlain()
          tokens.add(InlineToken.Link(label = trimmedUrl, url = trimmedUrl))
          i += trimmedUrl.length
          continue
        }
      }
    }

    // 5. Bold + Italic (***...*** or ___...___)
    if ((input.startsWith("***", i) || input.startsWith("___", i)) && i + 3 < input.length) {
      val delim = input.substring(i, i + 3)
      val end = input.indexOf(delim, startIndex = i + 3)
      if (end != -1 && end > i + 3) {
        flushPlain()
        tokens.add(InlineToken.BoldItalic(parseInlineMarkdown(input.substring(i + 3, end))))
        i = end + 3
        continue
      }
    }

    // 6. Bold (**...** or __...__)
    if ((input.startsWith("**", i) || input.startsWith("__", i)) && i + 2 < input.length) {
      val delim = input.substring(i, i + 2)
      val end = input.indexOf(delim, startIndex = i + 2)
      if (end != -1 && end > i + 2) {
        flushPlain()
        tokens.add(InlineToken.Bold(parseInlineMarkdown(input.substring(i + 2, end))))
        i = end + 2
        continue
      }
    }

    // 7. Strikethrough (~~...~~)
    if (input.startsWith("~~", i) && i + 2 < input.length) {
      val end = input.indexOf("~~", startIndex = i + 2)
      if (end != -1 && end > i + 2) {
        flushPlain()
        tokens.add(InlineToken.Strikethrough(parseInlineMarkdown(input.substring(i + 2, end))))
        i = end + 2
        continue
      }
    }

    // 8. Italic (*...* or _..._) — avoid breaking math like "3 * 4" or snake_case
    if ((ch == '*' || ch == '_') && i + 1 < input.length && !input[i + 1].isWhitespace()) {
      val isUnderscoreWordInternal =
        ch == '_' && i > 0 && input[i - 1].isLetterOrDigit()
      if (!isUnderscoreWordInternal) {
        val end = findClosingSingleEmphasis(input, ch, startIndex = i + 1)
        if (end != -1 && end > i + 1) {
          flushPlain()
          tokens.add(InlineToken.Italic(parseInlineMarkdown(input.substring(i + 1, end))))
          i = end + 1
          continue
        }
      }
    }

    plainBuf.append(ch)
    i++
  }

  flushPlain()
  return tokens
}

private fun findClosingSingleEmphasis(input: String, delimiter: Char, startIndex: Int): Int {
  var idx = startIndex
  while (idx < input.length) {
    val ch = input[idx]
    if (ch == '\\' && idx + 1 < input.length) {
      idx += 2
      continue
    }
    if (ch == delimiter) {
      val prevIsSpace = idx > 0 && input[idx - 1].isWhitespace()
      val nextIsSame = idx + 1 < input.length && input[idx + 1] == delimiter
      val isUnderscoreWordInternal =
        delimiter == '_' && idx + 1 < input.length && input[idx + 1].isLetterOrDigit()
      if (!prevIsSpace && !nextIsSame && !isUnderscoreWordInternal) {
        return idx
      }
    }
    idx++
  }
  return -1
}
