package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalPodPalette
import com.example.ui.theme.PodPalette
import kotlinx.coroutines.delay

/**
 * Human-friendly Markdown renderer for AI assistant bubbles, harmonized with
 * the Stitch cool metallic gray + Electric Cobalt / Acid Mint tactile palette.
 */
@Composable
fun MarmotMarkdownText(
  markdown: String,
  baseColor: Color,
  modifier: Modifier = Modifier,
  expandWidth: Boolean = true,
) {
  val palette = LocalPodPalette.current
  val blocks = remember(markdown) { parseMarkdownBlocks(markdown) }
  val bodyStyle = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.5.sp, lineHeight = 20.5.sp)

  SelectionContainer(modifier = modifier) {
    Column(
      verticalArrangement = Arrangement.spacedBy(7.dp),
      modifier = if (expandWidth) Modifier.fillMaxWidth() else Modifier,
    ) {
      blocks.forEachIndexed { index, block ->
        when (block) {
          is MarkdownBlock.Heading -> {
            MarkdownHeadingView(
              block = block,
              baseColor = baseColor,
              palette = palette,
              addTopSpacing = index > 0,
            )
          }

          is MarkdownBlock.Paragraph -> {
            val annotated =
              remember(block.text, baseColor, palette) {
                buildInlineAnnotatedString(block.text, baseColor, palette)
              }
            Text(
              text = annotated,
              style = bodyStyle,
              color = baseColor,
            )
          }

          is MarkdownBlock.BulletItem -> {
            val indentDp = (block.indentLevel * 14).dp
            val annotated =
              remember(block.text, baseColor, palette) {
                buildInlineAnnotatedString(block.text, baseColor, palette)
              }
            Row(
              modifier = Modifier.fillMaxWidth().padding(start = indentDp),
              verticalAlignment = Alignment.Top,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Box(
                modifier =
                  Modifier.padding(top = 8.dp)
                    .size(if (block.indentLevel == 0) 5.5.dp else 5.dp)
                    .clip(CircleShape)
                    .then(
                      if (block.indentLevel == 0) {
                        Modifier.background(palette.accentPrimary)
                      } else {
                        Modifier.border(1.4.dp, palette.accentSecondary, CircleShape)
                      }
                    ),
              )
              Text(
                text = annotated,
                style = bodyStyle,
                color = baseColor,
                modifier = Modifier.weight(1f),
              )
            }
          }

          is MarkdownBlock.TaskItem -> {
            val indentDp = (block.indentLevel * 14).dp
            val itemColor = if (block.checked) palette.lcdTextSecondary else baseColor
            val annotated =
              remember(block.text, itemColor, block.checked, palette) {
                val base = buildInlineAnnotatedString(block.text, itemColor, palette)
                if (block.checked) {
                  buildAnnotatedString {
                    withStyle(SpanStyle(textDecoration = TextDecoration.LineThrough)) {
                      append(base)
                    }
                  }
                } else {
                  base
                }
              }
            Row(
              modifier = Modifier.fillMaxWidth().padding(start = indentDp),
              verticalAlignment = Alignment.Top,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Box(
                contentAlignment = Alignment.Center,
                modifier =
                  Modifier.padding(top = 3.dp)
                    .size(15.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(if (block.checked) palette.accentPositive else Color.Transparent)
                    .border(
                      width = 1.4.dp,
                      color = if (block.checked) palette.accentPositive else palette.outlineStrong,
                      shape = RoundedCornerShape(4.dp),
                    ),
              ) {
                if (block.checked) {
                  Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = "已完成",
                    tint = Color.White,
                    modifier = Modifier.size(11.dp),
                  )
                }
              }
              Text(
                text = annotated,
                style = bodyStyle,
                color = itemColor,
                modifier = Modifier.weight(1f),
              )
            }
          }

          is MarkdownBlock.OrderedItem -> {
            val indentDp = (block.indentLevel * 14).dp
            val annotated =
              remember(block.text, baseColor, palette) {
                buildInlineAnnotatedString(block.text, baseColor, palette)
              }
            Row(
              modifier = Modifier.fillMaxWidth().padding(start = indentDp),
              verticalAlignment = Alignment.Top,
              horizontalArrangement = Arrangement.spacedBy(7.dp),
            ) {
              Text(
                text = block.marker,
                fontFamily = JetBrainsMonoFamily,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = palette.accentPrimary,
                modifier = Modifier.padding(top = 2.dp).widthIn(min = 18.dp),
              )
              Text(
                text = annotated,
                style = bodyStyle,
                color = baseColor,
                modifier = Modifier.weight(1f),
              )
            }
          }

          is MarkdownBlock.Blockquote -> {
            val quoteText = remember(block.lines) { block.lines.joinToString("\n") }
            val quoteColor = palette.lcdTextSecondary
            val annotated =
              remember(quoteText, quoteColor, palette) {
                buildInlineAnnotatedString(quoteText, quoteColor, palette)
              }
            Row(
              modifier =
                Modifier.fillMaxWidth()
                  .height(IntrinsicSize.Min)
                  .clip(RoundedCornerShape(topEnd = 10.dp, bottomEnd = 10.dp, topStart = 4.dp, bottomStart = 4.dp))
                  .background(palette.surfaceRecessed.copy(alpha = if (palette.isDarkLcd) 0.72f else 0.78f)),
            ) {
              Box(
                modifier =
                  Modifier.width(3.5.dp)
                    .fillMaxHeight()
                    .background(palette.accentPrimary.copy(alpha = 0.85f)),
              )
              Text(
                text = annotated,
                style = bodyStyle.copy(fontSize = 13.sp, lineHeight = 19.5.sp),
                color = quoteColor,
                modifier = Modifier.weight(1f).padding(horizontal = 10.dp, vertical = 8.dp),
              )
            }
          }

          is MarkdownBlock.CodeBlock -> {
            MarkdownCodeBlockCard(
              language = block.language,
              code = block.code,
              palette = palette,
            )
          }

          is MarkdownBlock.Table -> {
            MarkdownTableView(
              table = block,
              baseColor = baseColor,
              palette = palette,
            )
          }

          MarkdownBlock.HorizontalRule -> {
            HorizontalDivider(
              color = palette.lcdDivider.copy(alpha = 0.9f),
              thickness = 1.dp,
              modifier = Modifier.padding(vertical = 3.dp),
            )
          }
        }
      }
    }
  }
}

@Composable
private fun MarkdownHeadingView(
  block: MarkdownBlock.Heading,
  baseColor: Color,
  palette: PodPalette,
  addTopSpacing: Boolean,
) {
  val fontSize =
    when (block.level) {
      1 -> 16.5.sp
      2 -> 15.sp
      3 -> 14.sp
      else -> 13.5.sp
    }
  val lineHeight =
    when (block.level) {
      1 -> 22.sp
      2 -> 21.sp
      else -> 19.5.sp
    }
  val annotated =
    remember(block.text, baseColor, palette) {
      buildInlineAnnotatedString(block.text, baseColor, palette)
    }

  Column(
    modifier = Modifier.fillMaxWidth().padding(top = if (addTopSpacing) 5.dp else 0.dp),
    verticalArrangement = Arrangement.spacedBy(4.dp),
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      if (block.level == 2) {
        Box(
          modifier =
            Modifier.width(3.dp)
              .height(14.dp)
              .clip(RoundedCornerShape(999.dp))
              .background(palette.accentPrimary),
        )
      }
      Text(
        text = annotated,
        style =
          MaterialTheme.typography.titleMedium.copy(
            fontSize = fontSize,
            lineHeight = lineHeight,
            fontWeight = FontWeight.Bold,
          ),
        color = baseColor,
      )
    }
    if (block.level == 1) {
      HorizontalDivider(color = palette.lcdDivider, thickness = 1.dp)
    }
  }
}

@Composable
private fun MarkdownCodeBlockCard(
  language: String?,
  code: String,
  palette: PodPalette,
) {
  val context = LocalContext.current
  var copied by remember(code) { mutableStateOf(false) }

  LaunchedEffect(copied) {
    if (copied) {
      delay(1600)
      copied = false
    }
  }

  val containerColor = if (palette.isDarkLcd) Color(0xFF0A0D13) else Color(0xFF141923)
  val headerColor = if (palette.isDarkLcd) Color(0xFF121824) else Color(0xFF1D2433)
  val borderColor = if (palette.isDarkLcd) Color(0xFF283040) else Color(0xFF2A3347)

  Column(
    modifier =
      Modifier.fillMaxWidth()
        .clip(RoundedCornerShape(12.dp))
        .background(containerColor)
        .border(1.dp, borderColor, RoundedCornerShape(12.dp))
        .testTag("markdown_code_block"),
  ) {
    Row(
      modifier =
        Modifier.fillMaxWidth()
          .background(headerColor)
          .padding(start = 11.dp, end = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Text(
        text = language?.uppercase() ?: "CODE",
        fontFamily = JetBrainsMonoFamily,
        fontSize = 10.sp,
        fontWeight = FontWeight.SemiBold,
        color = Color(0xFF9FB0CA),
        letterSpacing = 0.8.sp,
      )
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        modifier =
          Modifier.height(48.dp)
            .clip(RoundedCornerShape(8.dp))
            .clickable {
              val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
              clipboard?.setPrimaryClip(ClipData.newPlainText("code", code))
              copied = true
            }
            .padding(horizontal = 10.dp)
            .testTag("markdown_copy_code_button"),
      ) {
        Icon(
          imageVector = if (copied) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
          contentDescription = if (copied) "已复制代码" else "复制代码",
          tint = if (copied) palette.limeAccent else Color(0xFFC3D0E6),
          modifier = Modifier.size(14.dp),
        )
        Text(
          text = if (copied) "已复制" else "复制",
          fontSize = 11.sp,
          fontWeight = FontWeight.Medium,
          color = if (copied) palette.limeAccent else Color(0xFFC3D0E6),
        )
      }
    }

    Box(
      modifier =
        Modifier.fillMaxWidth()
          .horizontalScroll(rememberScrollState())
          .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
      Text(
        text = code,
        fontFamily = JetBrainsMonoFamily,
        fontSize = 11.5.sp,
        lineHeight = 17.5.sp,
        color = Color(0xFFE9EEF7),
      )
    }
  }
}

@Composable
private fun MarkdownTableView(
  table: MarkdownBlock.Table,
  baseColor: Color,
  palette: PodPalette,
) {
  val colCount = table.headers.size
  if (colCount == 0) return

  Box(
    modifier =
      Modifier.fillMaxWidth()
        .clip(RoundedCornerShape(12.dp))
        .border(1.dp, palette.lcdDivider, RoundedCornerShape(12.dp))
        .background(palette.lcdSurface)
        .horizontalScroll(rememberScrollState())
        .testTag("markdown_table"),
  ) {
    Column(modifier = Modifier.width(IntrinsicSize.Max)) {
      // Header row
      Row(
        modifier =
          Modifier.fillMaxWidth()
            .height(IntrinsicSize.Min)
            .background(palette.surfaceRecessed),
      ) {
        table.headers.forEachIndexed { colIdx, header ->
          val annotated =
            remember(header, baseColor, palette) {
              buildInlineAnnotatedString(header, baseColor, palette)
            }
          Box(
            modifier =
              Modifier.widthIn(min = 76.dp, max = 180.dp)
                .padding(horizontal = 10.dp, vertical = 8.dp),
          ) {
            Text(
              text = annotated,
              fontSize = 12.sp,
              fontWeight = FontWeight.Bold,
              color = palette.lcdTextPrimary,
              lineHeight = 17.sp,
            )
          }
          if (colIdx < colCount - 1) {
            Box(
              modifier =
                Modifier.width(1.dp)
                  .fillMaxHeight()
                  .background(palette.lcdDivider.copy(alpha = 0.7f)),
            )
          }
        }
      }

      // Data rows
      table.rows.forEachIndexed { rowIdx, row ->
        HorizontalDivider(color = palette.lcdDivider.copy(alpha = 0.8f), thickness = 1.dp)
        Row(
          modifier =
            Modifier.fillMaxWidth()
              .height(IntrinsicSize.Min)
              .background(
                if (rowIdx % 2 == 1) palette.surfaceRecessed.copy(alpha = 0.35f)
                else Color.Transparent
              ),
        ) {
          row.forEachIndexed { colIdx, cell ->
            val annotated =
              remember(cell, baseColor, palette) {
                buildInlineAnnotatedString(cell, baseColor, palette)
              }
            Box(
              modifier =
                Modifier.widthIn(min = 76.dp, max = 180.dp)
                  .padding(horizontal = 10.dp, vertical = 7.dp),
            ) {
              Text(
                text = annotated,
                fontSize = 12.sp,
                color = baseColor,
                lineHeight = 17.sp,
              )
            }
            if (colIdx < colCount - 1) {
              Box(
                modifier =
                  Modifier.width(1.dp)
                    .fillMaxHeight()
                    .background(palette.lcdDivider.copy(alpha = 0.45f)),
              )
            }
          }
        }
      }
    }
  }
}

private fun buildInlineAnnotatedString(
  text: String,
  baseColor: Color,
  palette: PodPalette,
): AnnotatedString {
  val tokens = parseInlineMarkdown(text)
  val codeBg =
    if (palette.isDarkLcd) Color(0xFF252F42)
    else palette.accentPrimary.copy(alpha = 0.10f)
  val codeFg =
    if (palette.isDarkLcd) Color(0xFF93C5FD)
    else palette.accentPrimary
  val linkColor =
    if (palette.isDarkLcd) Color(0xFF60A5FA)
    else palette.accentPrimary

  return buildAnnotatedString {
    appendInlineTokens(
      tokens = tokens,
      baseColor = baseColor,
      codeBg = codeBg,
      codeFg = codeFg,
      mutedColor = palette.lcdTextSecondary,
      linkColor = linkColor,
    )
  }
}

private fun AnnotatedString.Builder.appendInlineTokens(
  tokens: List<InlineToken>,
  baseColor: Color,
  codeBg: Color,
  codeFg: Color,
  mutedColor: Color,
  linkColor: Color,
) {
  tokens.forEach { token ->
    when (token) {
      is InlineToken.Plain -> append(token.text)
      is InlineToken.Bold -> {
        withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = baseColor)) {
          appendInlineTokens(token.children, baseColor, codeBg, codeFg, mutedColor, linkColor)
        }
      }
      is InlineToken.Italic -> {
        withStyle(SpanStyle(fontStyle = FontStyle.Italic)) {
          appendInlineTokens(token.children, baseColor, codeBg, codeFg, mutedColor, linkColor)
        }
      }
      is InlineToken.BoldItalic -> {
        withStyle(SpanStyle(fontWeight = FontWeight.Bold, fontStyle = FontStyle.Italic, color = baseColor)) {
          appendInlineTokens(token.children, baseColor, codeBg, codeFg, mutedColor, linkColor)
        }
      }
      is InlineToken.Strikethrough -> {
        withStyle(SpanStyle(textDecoration = TextDecoration.LineThrough, color = mutedColor)) {
          appendInlineTokens(token.children, mutedColor, codeBg, codeFg, mutedColor, linkColor)
        }
      }
      is InlineToken.Code -> {
        withStyle(
          SpanStyle(
            fontFamily = JetBrainsMonoFamily,
            fontSize = 12.sp,
            color = codeFg,
            background = codeBg,
          )
        ) {
          append(" ${token.text} ")
        }
      }
      is InlineToken.Link -> {
        withLink(
          LinkAnnotation.Url(
            url = token.url,
            styles =
              TextLinkStyles(
                style =
                  SpanStyle(
                    color = linkColor,
                    textDecoration = TextDecoration.Underline,
                    fontWeight = FontWeight.Medium,
                  ),
              ),
          )
        ) {
          append(token.label)
        }
      }
    }
  }
}
