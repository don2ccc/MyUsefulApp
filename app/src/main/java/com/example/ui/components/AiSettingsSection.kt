package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ai.AiChatUiState
import com.example.ai.AiProviderType
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalPodPalette
import com.example.ui.theme.TabularSmallStyle

/**
 * Compact single-row entry inside Settings so the page stays uncluttered until
 * the user explicitly taps to configure AI credentials.
 */
@Composable
fun AiSettingsEntryRow(
  selected: Boolean,
  aiState: AiChatUiState,
  onClick: () -> Unit,
) {
  val palette = LocalPodPalette.current
  val vault = aiState.vault
  val statusLabel =
    if (vault.hasApiKey) "${vault.provider.label} · 已加密"
    else "未配置"

  Row(
    modifier =
      Modifier.fillMaxWidth()
        .clip(RoundedCornerShape(12.dp))
        .background(if (selected) palette.accentPrimary.copy(alpha = 0.16f) else palette.lcdSurface)
        .border(
          1.dp,
          if (selected) palette.accentPrimary else palette.lcdDivider,
          RoundedCornerShape(12.dp),
        )
        .clickable(onClick = onClick)
        .padding(horizontal = 12.dp, vertical = 12.dp)
        .testTag("ai_settings_entry_row"),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Icon(
      imageVector = Icons.Rounded.Key,
      contentDescription = null,
      tint = if (vault.hasApiKey || selected) palette.accentPrimary else palette.lcdTextSecondary,
      modifier = Modifier.size(18.dp),
    )
    Spacer(modifier = Modifier.width(10.dp))
    Text(
      text = "AI 助手与密钥",
      style = MaterialTheme.typography.titleMedium.copy(fontSize = 13.5.sp),
      color = palette.lcdTextPrimary,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
      modifier = Modifier.weight(1f),
    )
    Text(
      text = statusLabel,
      style = TabularSmallStyle.copy(fontWeight = FontWeight.SemiBold),
      color = if (vault.hasApiKey) palette.accentPositive else palette.lcdTextSecondary,
      maxLines = 1,
    )
  }
}

/**
 * Modal popup dialog (matching the Waypoint save dialog pattern) for configuring
 * AI provider, model ID, HTTPS endpoint, and encrypted API key storage.
 */
@Composable
fun AiConfigDialog(
  aiState: AiChatUiState,
  onDismiss: () -> Unit,
  onSaveAiConfig: (provider: AiProviderType, modelId: String, baseUrl: String, newKeyOrNull: String?) -> Unit,
  onClearApiKey: () -> Unit,
  onTestConnection: () -> Unit,
) {
  val palette = LocalPodPalette.current
  val vault = aiState.vault

  var selectedProvider by remember(vault.provider) { mutableStateOf(vault.provider) }
  var modelDraft by remember(vault.provider, vault.modelId) { mutableStateOf(vault.modelId) }
  var baseUrlDraft by remember(vault.provider, vault.baseUrl) { mutableStateOf(vault.baseUrl) }
  var apiKeyDraft by remember { mutableStateOf("") }
  var showRawKey by remember { mutableStateOf(false) }

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = palette.lcdSurfaceElevated,
    shape = RoundedCornerShape(20.dp),
    title = {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(
          imageVector = Icons.Rounded.Key,
          contentDescription = null,
          tint = palette.accentPrimary,
          modifier = Modifier.size(20.dp),
        )
        Text(
          text = "AI 助手与安全密钥",
          style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
          color = palette.lcdTextPrimary,
        )
      }
    },
    text = {
      Column(
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        // Security badge
        Row(
          modifier =
            Modifier.fillMaxWidth()
              .clip(RoundedCornerShape(10.dp))
              .background(palette.accentPositive.copy(alpha = 0.12f))
              .padding(horizontal = 10.dp, vertical = 8.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.Lock,
            contentDescription = null,
            tint = palette.accentPositive,
            modifier = Modifier.size(16.dp),
          )
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text =
                if (vault.hasApiKey) "已加密存储 · ${vault.maskedKey}"
                else "未保存 API Key",
              fontFamily = JetBrainsMonoFamily,
              fontSize = 11.sp,
              fontWeight = FontWeight.Bold,
              color = palette.lcdTextPrimary,
            )
            Text(
              text = "Keystore AES-256-GCM 本机加密 · 禁云备份",
              style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
              color = palette.lcdTextSecondary,
            )
          }
        }

        // Provider Switcher
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          AiProviderType.entries.forEach { provider ->
            val selected = selectedProvider == provider
            Surface(
              color = if (selected) palette.accentPrimary else palette.lcdSurface,
              shape = RoundedCornerShape(10.dp),
              border = BorderStroke(1.dp, if (selected) palette.accentPrimary else palette.lcdDivider),
              modifier =
                Modifier.weight(1f)
                  .height(48.dp)
                  .clip(RoundedCornerShape(10.dp))
                  .clickable {
                    if (selectedProvider != provider) {
                      selectedProvider = provider
                      modelDraft = provider.defaultModel
                      baseUrlDraft = provider.defaultBaseUrl
                    }
                  }
                  .testTag("ai_provider_${provider.name.lowercase()}"),
            ) {
              Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 4.dp)) {
                Text(
                  text = provider.label,
                  style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                  color = if (selected) Color.White else palette.lcdTextPrimary,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
          }
        }

        // Quick Gemini presets or HTTPS Base URL
        if (selectedProvider == AiProviderType.GEMINI) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            listOf("gemini-3.5-flash-lite", "gemini-4-hydrogen").forEach { modelPreset ->
              val active = modelDraft == modelPreset
              Surface(
                color = if (active) palette.accentSecondary.copy(alpha = 0.2f) else palette.lcdSurface,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, if (active) palette.accentSecondary else palette.lcdDivider),
                modifier =
                  Modifier.weight(1f)
                    .height(48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { modelDraft = modelPreset },
              ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 4.dp)) {
                  Text(
                    text = modelPreset,
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 10.sp,
                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                    color = if (active) palette.accentSecondary else palette.lcdTextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
              }
            }
          }
        } else {
          OutlinedTextField(
            value = baseUrlDraft,
            onValueChange = { baseUrlDraft = it },
            singleLine = true,
            label = { Text("HTTPS 接口基地址") },
            placeholder = { Text("https://api.openai.com/v1") },
            colors =
              OutlinedTextFieldDefaults.colors(
                focusedBorderColor = palette.accentPrimary,
                unfocusedBorderColor = palette.lcdDivider,
              ),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().testTag("ai_base_url_input"),
          )
        }

        OutlinedTextField(
          value = modelDraft,
          onValueChange = { modelDraft = it },
          singleLine = true,
          label = { Text("模型 ID") },
          colors =
            OutlinedTextFieldDefaults.colors(
              focusedBorderColor = palette.accentPrimary,
              unfocusedBorderColor = palette.lcdDivider,
            ),
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth().testTag("ai_model_id_input"),
        )

        OutlinedTextField(
          value = apiKeyDraft,
          onValueChange = { apiKeyDraft = it },
          singleLine = true,
          label = {
            Text(
              if (vault.hasApiKey) "更新 API Key（留空保留当前）"
              else "输入 API Key",
            )
          },
          placeholder = {
            Text(if (selectedProvider == AiProviderType.GEMINI) "AIza..." else "sk-...")
          },
          visualTransformation = if (showRawKey) VisualTransformation.None else PasswordVisualTransformation(),
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
          trailingIcon = {
            IconButton(
              onClick = { showRawKey = !showRawKey },
              modifier = Modifier.testTag("ai_toggle_key_visibility"),
            ) {
              Icon(
                imageVector = if (showRawKey) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                contentDescription = if (showRawKey) "隐藏密钥" else "显示密钥",
                modifier = Modifier.size(18.dp),
              )
            }
          },
          colors =
            OutlinedTextFieldDefaults.colors(
              focusedBorderColor = palette.accentPrimary,
              unfocusedBorderColor = palette.lcdDivider,
            ),
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth().testTag("ai_api_key_input"),
        )

        // Test & Clear inline row
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          OutlinedButton(
            onClick = onTestConnection,
            enabled = vault.hasApiKey && !aiState.isTestingConnection,
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.weight(1f).height(48.dp).testTag("ai_test_connection_button"),
          ) {
            if (aiState.isTestingConnection) {
              CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
            } else {
              Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
            }
            Spacer(Modifier.width(6.dp))
            Text("测试连通性")
          }

          if (vault.hasApiKey) {
            IconButton(
              onClick = {
                apiKeyDraft = ""
                onClearApiKey()
              },
              modifier =
                Modifier.height(48.dp)
                  .clip(RoundedCornerShape(10.dp))
                  .border(1.dp, palette.accentDanger.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
                  .testTag("ai_clear_key_button"),
            ) {
              Icon(
                imageVector = Icons.Rounded.DeleteOutline,
                contentDescription = "清除已保存的 API Key",
                tint = palette.accentDanger,
                modifier = Modifier.size(18.dp),
              )
            }
          }
        }

        if (!aiState.testStatusMessage.isNullOrBlank()) {
          Text(
            text = aiState.testStatusMessage,
            style = MaterialTheme.typography.labelSmall,
            color = palette.accentPrimary,
            modifier = Modifier.testTag("ai_config_status_text"),
          )
        }
      }
    },
    confirmButton = {
      TextButton(
        onClick = {
          val keyToSave = apiKeyDraft.takeIf { it.isNotBlank() }
          onSaveAiConfig(selectedProvider, modelDraft, baseUrlDraft, keyToSave)
          apiKeyDraft = ""
          showRawKey = false
        },
        modifier = Modifier.testTag("ai_save_config_button"),
      ) {
        Text("加密保存", fontWeight = FontWeight.Bold, color = palette.accentPrimary)
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text("关闭", color = palette.lcdTextSecondary)
      }
    },
  )
}
