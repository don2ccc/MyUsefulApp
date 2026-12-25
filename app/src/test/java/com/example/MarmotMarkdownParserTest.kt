package com.example

import com.example.ui.components.InlineToken
import com.example.ui.components.MarkdownBlock
import com.example.ui.components.isSafeWebUrl
import com.example.ui.components.parseInlineMarkdown
import com.example.ui.components.parseMarkdownBlocks
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MarmotMarkdownParserTest {

  @Test
  fun parseBlocks_handlesHeadingsListsQuotesRuleAndCode() {
    val md =
      """
      # 保养总结
      ## 建议项目
      这里有一段普通说明文字。

      - 更换全合成机油
        - 推荐 `5W-30`
      - [x] 检查刹车片厚度
      - [ ] 预约四轮定位
      1. 先记录里程
      2. 再核对门店

      > 注意：每次保养后记得保留小票。

      ---

      ```kotlin
      val cost = 700
      println(cost)
      ```
      """.trimIndent()

    val blocks = parseMarkdownBlocks(md)

    assertEquals(MarkdownBlock.Heading(1, "保养总结"), blocks[0])
    assertEquals(MarkdownBlock.Heading(2, "建议项目"), blocks[1])
    assertEquals(MarkdownBlock.Paragraph("这里有一段普通说明文字。"), blocks[2])
    assertEquals(MarkdownBlock.BulletItem("更换全合成机油", indentLevel = 0), blocks[3])
    assertEquals(MarkdownBlock.BulletItem("推荐 `5W-30`", indentLevel = 1), blocks[4])
    assertEquals(MarkdownBlock.TaskItem("检查刹车片厚度", checked = true, indentLevel = 0), blocks[5])
    assertEquals(MarkdownBlock.TaskItem("预约四轮定位", checked = false, indentLevel = 0), blocks[6])
    assertEquals(MarkdownBlock.OrderedItem("1.", "先记录里程", indentLevel = 0), blocks[7])
    assertEquals(MarkdownBlock.OrderedItem("2.", "再核对门店", indentLevel = 0), blocks[8])
    assertEquals(MarkdownBlock.Blockquote(listOf("注意：每次保养后记得保留小票。")), blocks[9])
    assertEquals(MarkdownBlock.HorizontalRule, blocks[10])
    assertEquals(
      MarkdownBlock.CodeBlock(language = "kotlin", code = "val cost = 700\nprintln(cost)"),
      blocks[11],
    )
  }

  @Test
  fun parseBlocks_handlesUnclosedCodeFenceAndTables() {
    val md =
      """
      | 项目 | 里程 | 费用 |
      | :--- | :---: | ---: |
      | 机油机滤 | 8000 km | 700 |
      | 空调滤芯 | 15000 km |

      ```json
      {"ok": true
      """.trimIndent()

    val blocks = parseMarkdownBlocks(md)
    assertEquals(2, blocks.size)

    val table = blocks[0] as MarkdownBlock.Table
    assertEquals(listOf("项目", "里程", "费用"), table.headers)
    assertEquals(listOf("机油机滤", "8000 km", "700"), table.rows[0])
    assertEquals(listOf("空调滤芯", "15000 km", ""), table.rows[1])

    val code = blocks[1] as MarkdownBlock.CodeBlock
    assertEquals("json", code.language)
    assertEquals("{\"ok\": true", code.code)
  }

  @Test
  fun parseInline_handlesStylesCodeLinksEscapesAndUnsafeSchemes() {
    val tokens =
      parseInlineMarkdown(
        "请看 **重要** 与 *斜体* 和 ~~旧方案~~，命令 `adb logcat`，" +
          "文档 [官网](https://example.com)，坏链接 [危险](javascript:alert(1))，计算 3 * 4，转义 \\*星号\\*。"
      )

    assertTrue(tokens.any { it is InlineToken.Bold })
    assertTrue(tokens.any { it is InlineToken.Italic })
    assertTrue(tokens.any { it is InlineToken.Strikethrough })
    assertTrue(tokens.contains(InlineToken.Code("adb logcat")))
    assertTrue(tokens.contains(InlineToken.Link("官网", "https://example.com")))
    // Unsafe javascript: scheme must be stripped to plain text
    assertFalse(tokens.any { it is InlineToken.Link && it.url.contains("javascript") })
    assertTrue(tokens.contains(InlineToken.Plain("危险")))
    // Math multiplication stays untouched
    assertTrue(tokens.any { it is InlineToken.Plain && it.text.contains("3 * 4") })
    assertTrue(tokens.any { it is InlineToken.Plain && it.text.contains("*星号*") })
  }

  @Test
  fun parseInline_validatesSafeUrlsOnly() {
    assertTrue(isSafeWebUrl("https://developer.android.com"))
    assertTrue(isSafeWebUrl("http://example.org/test"))
    assertFalse(isSafeWebUrl("javascript:alert(1)"))
    assertFalse(isSafeWebUrl("intent://foo#Intent;end"))
    assertFalse(isSafeWebUrl("file:///etc/passwd"))
  }

  @Test
  fun parseInline_preservesSnakeCaseWithoutItalicizing() {
    val tokens = parseInlineMarkdown("变量名 my_variable_name 应该保持原样")
    assertEquals(1, tokens.size)
    assertEquals(InlineToken.Plain("变量名 my_variable_name 应该保持原样"), tokens[0])
  }
}
