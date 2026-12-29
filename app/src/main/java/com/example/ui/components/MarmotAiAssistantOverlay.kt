package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ai.AiChatMessage
import com.example.ai.AiChatRole
import com.example.ai.AiChatUiState
import com.example.ai.AiDraftPayload
import com.example.ai.AiToolActionBadge
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalPodPalette
import com.example.viewmodel.PodScreen

private val STARTER_PROMPTS =
  listOf(
    "买了两斤西红柿、一盒鸡蛋和鲜牛奶放冰箱",
    "看看冰箱里什么快过期了，推荐今晚吃什么",
    "今天保养汽车换了机油，花了 700 元",
    "帮我看看今天的用药和关爱打卡情况",
    "帮我记一道家常菜：番茄炒蛋",
    "打开 120 BPM 节拍器",
  )

@Composable
fun MarmotAiFloatingButton(
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val palette = LocalPodPalette.current
  Box(
    modifier =
      modifier
        .size(60.dp)
        .shadow(12.dp, CircleShape, ambientColor = Color.Black.copy(alpha = 0.20f))
        .clip(CircleShape)
        .background(palette.limeLip)
        .padding(bottom = 3.dp)
        .clickable(onClick = onClick)
        .testTag("marmot_ai_fab"),
    contentAlignment = Alignment.Center,
  ) {
    Box(
      modifier =
        Modifier.fillMaxSize()
          .clip(CircleShape)
          .background(palette.limeAccent)
          .border(1.5.dp, Color.White.copy(alpha = 0.72f), CircleShape)
          .padding(3.5.dp),
      contentAlignment = Alignment.Center,
    ) {
      Image(
        painter = painterResource(id = R.drawable.ic_marmot_foreground),
        contentDescription = "打开土拨鼠 AI 助手",
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxSize().clip(CircleShape).background(Color(0xFF242C24)),
      )

      // Tiny discreet Cobalt AI spark badge on top-right rim
      Box(
        modifier =
          Modifier.align(Alignment.TopEnd)
            .size(16.dp)
            .clip(CircleShape)
            .background(palette.accentPrimary)
            .border(1.2.dp, Color.White, CircleShape),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = Icons.Rounded.AutoAwesome,
          contentDescription = null,
          tint = Color.White,
          modifier = Modifier.size(9.5.dp),
        )
      }
    }
  }
}

@Composable
fun MarmotAiGlassChatOverlay(
  visible: Boolean,
  aiState: AiChatUiState,
  onClose: () -> Unit,
  onOpenSettings: () -> Unit,
  onSendMessage: (String) -> Unit,
  onClearHistory: () -> Unit,
  onJumpToScreen: (PodScreen) -> Unit,
  onConfirmDraft: (messageId: String, actionId: String, overridePayload: AiDraftPayload?) -> Unit,
  onCancelDraft: (messageId: String, actionId: String) -> Unit,
  onUpdateDraft: (messageId: String, actionId: String, updatedPayload: AiDraftPayload) -> Unit,
) {
  val palette = LocalPodPalette.current
  val density = LocalDensity.current
  val isImeVisible = WindowInsets.ime.getBottom(density) > 0
  val cardHeightFraction by animateFloatAsState(
    targetValue = if (isImeVisible) 0.98f else 0.80f,
    animationSpec = tween(180),
    label = "aiChatCardHeight",
  )
  var lastHandledVoiceToken by remember { mutableLongStateOf(0L) }
  BackHandler(enabled = visible) { onClose() }

  AnimatedVisibility(
    visible = visible,
    enter = fadeIn(tween(220)),
    exit = fadeOut(tween(180)),
  ) {
    Box(
      modifier =
        Modifier.fillMaxSize()
          .background(
            if (palette.isDarkLcd) Color(0x9906080D)
            else Color(0x660F172A)
          )
          .clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            onClick = onClose,
          )
          // WindowInsets.safeDrawing already includes WindowInsets.ime; do not stack .imePadding().
          .windowInsetsPadding(WindowInsets.safeDrawing)
          .padding(horizontal = 14.dp, vertical = if (isImeVisible) 8.dp else 16.dp),
      contentAlignment = if (isImeVisible) Alignment.BottomCenter else Alignment.Center,
    ) {
      val cardColor =
        if (palette.isDarkLcd) Color(0xEB141821)
        else Color(0xF2F8FAFC)
      val cardBorder =
        if (palette.isDarkLcd) Color.White.copy(alpha = 0.16f)
        else Color.White.copy(alpha = 0.85f)

      Surface(
        color = cardColor,
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.2.dp, cardBorder),
        shadowElevation = 24.dp,
        modifier =
          Modifier.fillMaxWidth()
            .widthIn(max = 520.dp)
            .fillMaxHeight(cardHeightFraction)
            .clickable(
              interactionSource = remember { MutableInteractionSource() },
              indication = null,
              onClick = {}, // Prevent backdrop tap dismissal when tapping inside card
            )
            .testTag("marmot_ai_chat_dialog"),
      ) {
        Column(modifier = Modifier.fillMaxSize()) {
          // Top Header with Marmot Mascot, Key Status, Settings Shortcut, Clear & Close
          Row(
            modifier =
              Modifier.fillMaxWidth()
                .background(
                  if (palette.isDarkLcd) Color(0xFF1B202C)
                  else Color(0xFFFFFFFF).copy(alpha = 0.72f)
                )
                .padding(start = 14.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Box(
              modifier =
                Modifier.size(40.dp)
                  .clip(CircleShape)
                  .background(Color(0xFF242C24))
                  .border(1.dp, palette.accentPrimary.copy(alpha = 0.45f), CircleShape),
              contentAlignment = Alignment.Center,
            ) {
              Image(
                painter = painterResource(id = R.drawable.ic_marmot_foreground),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().padding(2.dp).clip(CircleShape),
              )
            }

            Spacer(Modifier.width(10.dp))

            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "土拨鼠特工 AI 助手",
                style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.5.sp, fontWeight = FontWeight.Bold),
                color = palette.lcdTextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
              ) {
                Box(
                  modifier =
                    Modifier.size(6.dp)
                      .clip(CircleShape)
                      .background(if (aiState.vault.hasApiKey) palette.accentPositive else palette.accentWarning)
                )
                Text(
                  text =
                    if (aiState.vault.hasApiKey) "${aiState.vault.provider.label} · ${aiState.vault.modelId}"
                    else "待配置 API Key · 仅本地加密存储",
                  fontFamily = JetBrainsMonoFamily,
                  fontSize = 10.sp,
                  color = palette.lcdTextSecondary,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }

            IconButton(
              onClick = onOpenSettings,
              modifier = Modifier.testTag("ai_chat_settings_button"),
            ) {
              Icon(
                imageVector = Icons.Rounded.Key,
                contentDescription = "配置 API Key",
                tint = palette.accentPrimary,
                modifier = Modifier.size(20.dp),
              )
            }

            if (aiState.messages.isNotEmpty()) {
              IconButton(
                onClick = onClearHistory,
                modifier = Modifier.testTag("ai_chat_clear_button"),
              ) {
                Icon(
                  imageVector = Icons.Rounded.DeleteOutline,
                  contentDescription = "清空对话",
                  tint = palette.lcdTextSecondary,
                  modifier = Modifier.size(20.dp),
                )
              }
            }

            IconButton(
              onClick = onClose,
              modifier = Modifier.testTag("ai_chat_close_button"),
            ) {
              Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = "关闭聊天框",
                tint = palette.lcdTextPrimary,
                modifier = Modifier.size(22.dp),
              )
            }
          }

          HorizontalDivider(color = palette.lcdDivider.copy(alpha = 0.7f))

          // Conversation List
          val listState = rememberLazyListState()
          LaunchedEffect(aiState.messages.size, aiState.isSending) {
            if (aiState.messages.isNotEmpty()) {
              listState.animateScrollToItem(aiState.messages.lastIndex)
            }
          }

          LazyColumn(
            state = listState,
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f).fillMaxWidth(),
          ) {
            if (!aiState.vault.hasApiKey) {
              item {
                NoKeyOnboardingCard(onOpenSettings = onOpenSettings)
              }
            }

            if (aiState.messages.isEmpty()) {
              item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                  Text(
                    text = "我可以帮你操作工具箱里的所有功能，试试这样问：",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.lcdTextSecondary,
                  )
                  STARTER_PROMPTS.forEach { prompt ->
                    Surface(
                      color = palette.lcdSurface.copy(alpha = 0.85f),
                      shape = RoundedCornerShape(12.dp),
                      border = BorderStroke(1.dp, palette.lcdDivider),
                      modifier =
                        Modifier.fillMaxWidth()
                          .clip(RoundedCornerShape(12.dp))
                          .clickable(enabled = !aiState.isSending) { onSendMessage(prompt) },
                    ) {
                      Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                      ) {
                        Icon(
                          imageVector = Icons.Rounded.AutoAwesome,
                          contentDescription = null,
                          tint = palette.accentPrimary,
                          modifier = Modifier.size(16.dp),
                        )
                        Text(
                          text = prompt,
                          style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                          color = palette.lcdTextPrimary,
                        )
                      }
                    }
                  }
                }
              }
            } else {
              items(aiState.messages, key = { it.id }) { msg ->
                AiMessageBubble(
                  message = msg,
                  onToolChipClick = onJumpToScreen,
                  onConfirmDraft = { actionId, override -> onConfirmDraft(msg.id, actionId, override) },
                  onCancelDraft = { actionId -> onCancelDraft(msg.id, actionId) },
                  onUpdateDraft = { actionId, updated -> onUpdateDraft(msg.id, actionId, updated) },
                )
              }
            }

            if (aiState.isSending) {
              item {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                  modifier = Modifier.padding(vertical = 4.dp),
                ) {
                  CircularProgressIndicator(
                    strokeWidth = 2.dp,
                    color = palette.accentPrimary,
                    modifier = Modifier.size(16.dp),
                  )
                  Text(
                    text = aiState.activeToolStatus ?: "土拨鼠特工正在思考…",
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.lcdTextSecondary,
                  )
                }
              }
            }
          }

          HorizontalDivider(color = palette.lcdDivider.copy(alpha = 0.7f))

          // Bottom Input Bar with Voice-to-Text
          var inputDraft by remember { mutableStateOf("") }
          var dictationPrefix by remember { mutableStateOf("") }
          val speechController =
            rememberSpeechToTextController(
              onPartialResult = { partial ->
                inputDraft = mergeSpeechDraft(dictationPrefix, partial)
              },
              onFinalResult = { spoken ->
                inputDraft = mergeSpeechDraft(dictationPrefix, spoken)
                dictationPrefix = ""
              },
            )

          LaunchedEffect(visible) {
            if (!visible) {
              speechController.stop()
            }
          }

          LaunchedEffect(visible, aiState.autoStartVoiceToken) {
            if (visible && aiState.autoStartVoiceToken > 0L && aiState.autoStartVoiceToken != lastHandledVoiceToken) {
              lastHandledVoiceToken = aiState.autoStartVoiceToken
              if (!speechController.isListening) {
                dictationPrefix = inputDraft
                speechController.toggle()
              }
            }
          }

          AnimatedVisibility(
            visible = speechController.isListening || speechController.statusMessage != null,
          ) {
            VoiceStatusStrip(
              isListening = speechController.isListening,
              rmsLevel = speechController.rmsLevel,
              statusMessage = speechController.statusMessage,
              isError = speechController.isError,
              onStopListening = { speechController.toggle() },
              onDismiss = { speechController.dismissStatus() },
            )
          }

          Row(
            modifier =
              Modifier.fillMaxWidth()
                .background(
                  if (palette.isDarkLcd) Color(0xFF1B202C)
                  else Color(0xFFFFFFFF).copy(alpha = 0.78f)
                )
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            val micPulseScale by animateFloatAsState(
              targetValue =
                if (speechController.isListening) 1f + (speechController.rmsLevel * 0.22f) else 1f,
              animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
              label = "micPulse",
            )

            OutlinedTextField(
              value = inputDraft,
              onValueChange = {
                if (speechController.isListening) speechController.stop()
                if (it.length <= 500) inputDraft = it
              },
              placeholder = {
                Text(
                  text =
                    when {
                      speechController.isListening -> "请开始说话…"
                      aiState.vault.hasApiKey -> "说点什么，或点右侧语音输入…"
                      else -> "请先在设置页配置 API Key"
                    },
                  fontSize = 13.sp,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              },
              trailingIcon = {
                IconButton(
                  onClick = {
                    if (!speechController.isListening) {
                      dictationPrefix = inputDraft
                    }
                    speechController.toggle()
                  },
                  modifier = Modifier.testTag("ai_chat_mic_button"),
                ) {
                  Box(
                    contentAlignment = Alignment.Center,
                    modifier =
                      Modifier.size((32f * micPulseScale).dp)
                        .clip(CircleShape)
                        .background(
                          if (speechController.isListening) {
                            palette.accentDanger.copy(alpha = 0.16f)
                          } else {
                            Color.Transparent
                          }
                        ),
                  ) {
                    Icon(
                      imageVector =
                        if (speechController.isListening) Icons.Rounded.Stop else Icons.Rounded.Mic,
                      contentDescription =
                        if (speechController.isListening) "停止语音输入" else "开始语音输入",
                      tint =
                        if (speechController.isListening) palette.accentDanger
                        else palette.accentPrimary,
                      modifier = Modifier.size(21.dp),
                    )
                  }
                }
              },
              maxLines = 3,
              keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
              keyboardActions =
                KeyboardActions(
                  onSend = {
                    if (speechController.isListening) speechController.stop()
                    val trimmed = inputDraft.trim()
                    if (trimmed.isNotEmpty() && !aiState.isSending) {
                      inputDraft = ""
                      dictationPrefix = ""
                      onSendMessage(trimmed)
                    }
                  }
                ),
              colors =
                OutlinedTextFieldDefaults.colors(
                  focusedBorderColor = palette.accentPrimary,
                  unfocusedBorderColor = palette.lcdDivider,
                  focusedTextColor = palette.lcdTextPrimary,
                  unfocusedTextColor = palette.lcdTextPrimary,
                ),
              shape = RoundedCornerShape(16.dp),
              modifier = Modifier.weight(1f).testTag("ai_chat_input"),
            )

            Surface(
              onClick = {
                if (speechController.isListening) speechController.stop()
                val trimmed = inputDraft.trim()
                if (trimmed.isNotEmpty() && !aiState.isSending) {
                  inputDraft = ""
                  dictationPrefix = ""
                  onSendMessage(trimmed)
                }
              },
              enabled = inputDraft.isNotBlank() && !aiState.isSending,
              shape = CircleShape,
              color =
                if (inputDraft.isNotBlank() && !aiState.isSending) palette.accentPrimary
                else palette.lcdDivider,
              modifier = Modifier.size(48.dp).testTag("ai_chat_send_button"),
            ) {
              Box(contentAlignment = Alignment.Center) {
                Icon(
                  imageVector = Icons.AutoMirrored.Rounded.Send,
                  contentDescription = "发送消息",
                  tint = Color.White,
                  modifier = Modifier.size(20.dp),
                )
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun VoiceStatusStrip(
  isListening: Boolean,
  rmsLevel: Float,
  statusMessage: String?,
  isError: Boolean,
  onStopListening: () -> Unit,
  onDismiss: () -> Unit,
) {
  val palette = LocalPodPalette.current
  val tintColor = if (isListening) palette.accentPrimary else if (isError) palette.accentWarning else palette.accentSecondary

  Row(
    modifier =
      Modifier.fillMaxWidth()
        .background(tintColor.copy(alpha = 0.10f))
        .padding(start = 14.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    if (isListening) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        modifier = Modifier.height(18.dp),
      ) {
        val barFactors = listOf(0.55f, 1.0f, 0.7f)
        barFactors.forEachIndexed { idx, factor ->
          val animatedHeight by animateFloatAsState(
            targetValue = 5f + (rmsLevel * 12f * factor) + (if (idx == 1) 2f else 0f),
            animationSpec = spring(stiffness = Spring.StiffnessMedium),
            label = "voiceBar$idx",
          )
          Box(
            modifier =
              Modifier.width(3.dp)
                .height(animatedHeight.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(palette.accentDanger)
          )
        }
      }
      Text(
        text = "正在聆听… 说话会自动转为文字",
        style = MaterialTheme.typography.labelMedium,
        color = palette.lcdTextPrimary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.weight(1f),
      )
      Box(
        contentAlignment = Alignment.Center,
        modifier =
          Modifier.height(48.dp)
            .clip(RoundedCornerShape(999.dp))
            .clickable(onClick = onStopListening)
            .padding(horizontal = 4.dp)
            .testTag("ai_chat_voice_done_button"),
      ) {
        Surface(
          shape = RoundedCornerShape(999.dp),
          color = palette.accentDanger.copy(alpha = 0.16f),
        ) {
          Text(
            text = "完成",
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = palette.accentDanger,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
          )
        }
      }
    } else if (!statusMessage.isNullOrBlank()) {
      Text(
        text = statusMessage,
        style = MaterialTheme.typography.labelSmall,
        color = palette.lcdTextSecondary,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.weight(1f).padding(vertical = 6.dp),
      )
      IconButton(
        onClick = onDismiss,
        modifier = Modifier.testTag("ai_chat_voice_status_close"),
      ) {
        Icon(
          imageVector = Icons.Rounded.Close,
          contentDescription = "关闭提示",
          tint = palette.lcdTextSecondary,
          modifier = Modifier.size(16.dp),
        )
      }
    }
  }
}

@Composable
private fun NoKeyOnboardingCard(onOpenSettings: () -> Unit) {
  val palette = LocalPodPalette.current
  Surface(
    color = palette.accentWarning.copy(alpha = 0.12f),
    shape = RoundedCornerShape(14.dp),
    border = BorderStroke(1.dp, palette.accentWarning.copy(alpha = 0.38f)),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier.padding(12.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Icon(
          imageVector = Icons.Rounded.Lock,
          contentDescription = null,
          tint = palette.accentWarning,
          modifier = Modifier.size(16.dp),
        )
        Text(
          text = "尚未配置 AI API Key",
          style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
          color = palette.lcdTextPrimary,
        )
      }
      Text(
        text = "密钥将使用 Android Keystore AES-256 硬件级加密仅保存于本机，不上传服务器、不写入云备份。",
        style = MaterialTheme.typography.bodySmall,
        color = palette.lcdTextSecondary,
      )
      Button(
        onClick = onOpenSettings,
        colors = ButtonDefaults.buttonColors(containerColor = palette.accentPrimary),
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("ai_go_settings_button"),
      ) {
        Icon(Icons.Rounded.Settings, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(6.dp))
        Text("前往「机身设置」配置密钥", fontWeight = FontWeight.Bold)
      }
    }
  }
}

@Composable
private fun AiMessageBubble(
  message: AiChatMessage,
  onToolChipClick: (PodScreen) -> Unit,
  onConfirmDraft: (actionId: String, overridePayload: AiDraftPayload?) -> Unit,
  onCancelDraft: (actionId: String) -> Unit,
  onUpdateDraft: (actionId: String, updatedPayload: AiDraftPayload) -> Unit,
) {
  val palette = LocalPodPalette.current
  val isUser = message.role == AiChatRole.USER

  Column(
    modifier = Modifier.fillMaxWidth(),
    horizontalAlignment = if (isUser) Alignment.End else Alignment.Start,
    verticalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    if (!isUser && message.toolActions.isNotEmpty()) {
      LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        items(message.toolActions) { badge ->
          AiToolChip(badge = badge, onClick = { badge.targetScreen?.let(onToolChipClick) })
        }
      }
    }

    val prefersWideBubble =
      remember(isUser, message.text) {
        !isUser && (
          message.text.length > 28 ||
            message.text.contains('\n') ||
            message.text.contains("```") ||
            message.text.contains('|')
          )
      }

    Surface(
      color =
        when {
          isUser -> palette.accentPrimary
          message.isError -> palette.accentDanger.copy(alpha = 0.14f)
          else -> palette.lcdSurface
        },
      shape =
        RoundedCornerShape(
          topStart = 16.dp,
          topEnd = 16.dp,
          bottomStart = if (isUser) 16.dp else 4.dp,
          bottomEnd = if (isUser) 4.dp else 16.dp,
        ),
      border =
        when {
          isUser -> null
          message.isError -> BorderStroke(1.dp, palette.accentDanger.copy(alpha = 0.4f))
          else -> BorderStroke(1.dp, palette.lcdDivider)
        },
      modifier =
        when {
          isUser -> Modifier.widthIn(max = 300.dp)
          prefersWideBubble -> Modifier.fillMaxWidth(0.95f).widthIn(max = 440.dp)
          else -> Modifier.widthIn(max = 300.dp)
        },
    ) {
      if (isUser) {
        Text(
          text = message.text,
          style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 20.sp),
          color = Color.White,
          modifier = Modifier.padding(horizontal = 13.dp, vertical = 10.dp),
        )
      } else {
        MarmotMarkdownText(
          markdown = message.text,
          baseColor = if (message.isError) palette.accentDanger else palette.lcdTextPrimary,
          expandWidth = prefersWideBubble,
          modifier = Modifier.padding(horizontal = 13.dp, vertical = 11.dp),
        )
      }
    }

    if (!isUser && message.pendingActions.isNotEmpty()) {
      message.pendingActions.forEach { action ->
        AiDraftReviewCard(
          action = action,
          onConfirm = { onConfirmDraft(action.id, null) },
          onCancel = { onCancelDraft(action.id) },
          onUpdateAndConfirm = { updated -> onConfirmDraft(action.id, updated) },
          onUpdateOnly = { updated -> onUpdateDraft(action.id, updated) },
          onJumpToScreen = onToolChipClick,
        )
      }
    }
  }
}

@Composable
private fun AiToolChip(
  badge: AiToolActionBadge,
  onClick: () -> Unit,
) {
  val palette = LocalPodPalette.current
  Surface(
    color = palette.accentSecondary.copy(alpha = 0.16f),
    shape = RoundedCornerShape(999.dp),
    border = BorderStroke(1.dp, palette.accentSecondary.copy(alpha = 0.4f)),
    modifier =
      Modifier.height(48.dp)
        .clip(RoundedCornerShape(999.dp))
        .clickable(enabled = badge.targetScreen != null, onClick = onClick),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
      Icon(
        imageVector = Icons.Rounded.Bolt,
        contentDescription = null,
        tint = palette.accentSecondary,
        modifier = Modifier.size(15.dp),
      )
      Text(
        text = badge.summaryLabel,
        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
        color = palette.accentSecondary,
      )
    }
  }
}
