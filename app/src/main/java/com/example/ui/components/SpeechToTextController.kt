package com.example.ui.components

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import java.util.Locale

@Stable
class SpeechToTextController internal constructor(
  val isListening: Boolean,
  val rmsLevel: Float,
  val statusMessage: String?,
  val isError: Boolean,
  private val onToggle: () -> Unit,
  private val onStop: () -> Unit,
  private val onDismissStatus: () -> Unit,
) {
  fun toggle() = onToggle()
  fun stop() = onStop()
  fun dismissStatus() = onDismissStatus()
}

/**
 * Integrates Android's built-in speech recognition (`SpeechRecognizer`) with runtime
 * `RECORD_AUDIO` permission handling and an automatic fallback to the system
 * `ACTION_RECOGNIZE_SPEECH` dialog when inline recognition is unavailable.
 */
@Composable
fun rememberSpeechToTextController(
  onPartialResult: (String) -> Unit,
  onFinalResult: (String) -> Unit,
): SpeechToTextController {
  val context = LocalContext.current
  val latestOnPartial by rememberUpdatedState(onPartialResult)
  val latestOnFinal by rememberUpdatedState(onFinalResult)

  var isListening by remember { mutableStateOf(false) }
  var rmsLevel by remember { mutableFloatStateOf(0f) }
  var statusMessage by remember { mutableStateOf<String?>(null) }
  var isError by remember { mutableStateOf(false) }
  var recognizerRef by remember { mutableStateOf<SpeechRecognizer?>(null) }

  fun releaseRecognizer() {
    runCatching {
      recognizerRef?.cancel()
      recognizerRef?.destroy()
    }
    recognizerRef = null
    isListening = false
    rmsLevel = 0f
  }

  fun buildRecognizerIntent(): Intent {
    val languageTag = Locale.getDefault().toLanguageTag().ifBlank { "zh-CN" }
    return Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
      putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
      putExtra(RecognizerIntent.EXTRA_LANGUAGE, languageTag)
      putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
      putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
      putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, context.packageName)
      putExtra(RecognizerIntent.EXTRA_PROMPT, "请说话，正在为您转成文字…")
    }
  }

  val fallbackLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
      isListening = false
      rmsLevel = 0f
      if (result.resultCode == Activity.RESULT_OK) {
        val spoken =
          result.data
            ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            ?.firstOrNull()
            ?.trim()
        if (!spoken.isNullOrEmpty()) {
          latestOnFinal(spoken)
          statusMessage = null
          isError = false
        } else {
          statusMessage = "没有听清，请再试一次"
          isError = true
        }
      }
    }

  fun launchSystemSpeechDialog() {
    val intent = buildRecognizerIntent()
    val canResolve = intent.resolveActivity(context.packageManager) != null
    if (!canResolve) {
      isListening = false
      rmsLevel = 0f
      statusMessage = "当前设备暂未安装系统语音识别服务，可直接点击键盘右上角麦克风使用"
      isError = true
      return
    }
    statusMessage = null
    isError = false
    runCatching {
      fallbackLauncher.launch(intent)
    }.onFailure {
      isListening = false
      rmsLevel = 0f
      statusMessage = "无法拉起系统语音输入，可直接使用键盘自带麦克风"
      isError = true
    }
  }

  fun startInlineListening() {
    statusMessage = null
    isError = false

    if (!SpeechRecognizer.isRecognitionAvailable(context)) {
      launchSystemSpeechDialog()
      return
    }

    releaseRecognizer()

    val recognizer =
      runCatching { SpeechRecognizer.createSpeechRecognizer(context) }.getOrNull()
    if (recognizer == null) {
      launchSystemSpeechDialog()
      return
    }

    recognizer.setRecognitionListener(
      object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) {
          isListening = true
          isError = false
          statusMessage = null
        }

        override fun onBeginningOfSpeech() {
          isListening = true
        }

        override fun onRmsChanged(rmsdB: Float) {
          // Typical speech RMS ranges from roughly -2f..10f dB.
          rmsLevel = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
        }

        override fun onBufferReceived(buffer: ByteArray?) = Unit

        override fun onEndOfSpeech() {
          rmsLevel = 0f
        }

        override fun onError(error: Int) {
          releaseRecognizer()
          when (error) {
            SpeechRecognizer.ERROR_NO_MATCH -> {
              statusMessage = "没有听清，请靠近麦克风再试一次"
              isError = true
            }
            SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> {
              statusMessage = "未检测到说话内容"
              isError = true
            }
            SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> {
              statusMessage = "需要麦克风权限才能使用语音转文字"
              isError = true
            }
            SpeechRecognizer.ERROR_NETWORK,
            SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> {
              statusMessage = "语音识别网络波动，请稍后重试或使用键盘麦克风"
              isError = true
            }
            SpeechRecognizer.ERROR_AUDIO -> {
              statusMessage = "麦克风采集异常，请检查是否被其他应用占用"
              isError = true
            }
            SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> {
              statusMessage = "语音服务正忙，请稍等片刻再试"
              isError = true
            }
            else -> {
              // Fall back to system speech activity if inline service refuses or is unsupported.
              launchSystemSpeechDialog()
            }
          }
        }

        override fun onResults(results: Bundle?) {
          val text =
            results
              ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
              ?.firstOrNull()
              ?.trim()
          releaseRecognizer()
          if (!text.isNullOrEmpty()) {
            latestOnFinal(text)
            statusMessage = null
            isError = false
          }
        }

        override fun onPartialResults(partialResults: Bundle?) {
          val partial =
            partialResults
              ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
              ?.firstOrNull()
              ?.trim()
          if (!partial.isNullOrEmpty()) {
            latestOnPartial(partial)
          }
        }

        override fun onEvent(eventType: Int, params: Bundle?) = Unit
      }
    )

    recognizerRef = recognizer
    isListening = true
    runCatching {
      recognizer.startListening(buildRecognizerIntent())
    }.onFailure {
      releaseRecognizer()
      launchSystemSpeechDialog()
    }
  }

  val permissionLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
      if (granted) {
        startInlineListening()
      } else {
        statusMessage = "未授予麦克风权限，你也可以直接点击键盘右上角的麦克风输入语音"
        isError = true
      }
    }

  DisposableEffect(Unit) {
    onDispose {
      releaseRecognizer()
    }
  }

  return SpeechToTextController(
    isListening = isListening,
    rmsLevel = rmsLevel,
    statusMessage = statusMessage,
    isError = isError,
    onToggle = {
      if (isListening) {
        runCatching { recognizerRef?.stopListening() }
        rmsLevel = 0f
      } else {
        val hasPermission =
          ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        if (hasPermission) {
          startInlineListening()
        } else {
          permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
      }
    },
    onStop = {
      releaseRecognizer()
    },
    onDismissStatus = {
      statusMessage = null
      isError = false
    },
  )
}

/**
 * Joins an existing draft prefix with newly recognized speech text cleanly.
 */
internal fun mergeSpeechDraft(prefix: String, spoken: String, maxLength: Int = 500): String {
  val trimmedSpoken = spoken.trim()
  if (trimmedSpoken.isEmpty()) return prefix.take(maxLength)
  if (prefix.isBlank()) return trimmedSpoken.take(maxLength)
  val lastChar = prefix.last()
  val firstChar = trimmedSpoken.first()
  val needsSpace =
    !lastChar.isWhitespace() &&
      lastChar.code < 128 &&
      firstChar.code < 128
  val combined = if (needsSpace) "$prefix $trimmedSpoken" else "$prefix$trimmedSpoken"
  return combined.take(maxLength)
}
