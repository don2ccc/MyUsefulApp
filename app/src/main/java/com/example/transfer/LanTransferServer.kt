package com.example.transfer

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.provider.OpenableColumns
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import java.net.URLDecoder
import java.net.URLEncoder
import java.util.UUID
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

private const val BUFFER_SIZE = 64 * 1024
private const val MAX_HEADER_BYTES = 16 * 1024
private const val MAX_UPLOAD_BYTES = 8L * 1024L * 1024L * 1024L // 8 GB guardrail
const val LAN_DISCOVERY_PORT = 45455

interface LanTransferCallbacks {
  fun onTransferUpdated(item: TransferLogItem)
  fun onStatus(message: String, isError: Boolean = false)
}

/**
 * Lightweight, zero-dependency, streaming HTTP/1.1 LAN transfer server.
 * Security: ephemeral random token & 6-digit pairing PIN verified in constant time,
 * strict filename sanitization, HTML escaping, zero heap buffering of large files.
 */
class LanTransferServer(
  private val context: Context,
  private val mode: LanTransferMode,
  private val sharedFilesProvider: () -> List<ShareableFile>,
  private val sessionToken: String,
  private val pairingCode: String,
  private val callbacks: LanTransferCallbacks,
) {
  private var serverSocket: ServerSocket? = null
  private val running = AtomicBoolean(false)
  private val pool = Executors.newFixedThreadPool(4)
  private var acceptThread: Thread? = null

  val port: Int
    get() = serverSocket?.localPort ?: 0

  fun start(): Int {
    if (running.get()) return port
    val server = ServerSocket(0)
    server.reuseAddress = true
    serverSocket = server
    running.set(true)

    acceptThread =
      Thread {
        while (running.get()) {
          val client =
            try {
              server.accept()
            } catch (_: Exception) {
              break
            }
          pool.execute { handleClient(client) }
        }
      }.apply {
        name = "MarmotLanAccept"
        isDaemon = true
        start()
      }
    return server.localPort
  }

  fun stop() {
    running.set(false)
    runCatching { serverSocket?.close() }
    serverSocket = null
    acceptThread?.interrupt()
    pool.shutdownNow()
  }

  private fun handleClient(socket: Socket) {
    socket.use { s ->
      s.soTimeout = 30_000
      s.tcpNoDelay = true
      val input = BufferedInputStream(s.getInputStream(), BUFFER_SIZE)
      val output = BufferedOutputStream(s.getOutputStream(), BUFFER_SIZE)

      val headerBytes = readHttpHeader(input) ?: return
      val headerText = String(headerBytes, Charsets.ISO_8859_1)
      val lines = headerText.split("\r\n")
      if (lines.isEmpty()) return
      val requestParts = lines[0].split(" ")
      if (requestParts.size < 2) return

      val method = requestParts[0].uppercase()
      val fullTarget = requestParts[1]
      val path = fullTarget.substringBefore('?')
      val query = parseQuery(fullTarget.substringAfter('?', ""))
      val headers = mutableMapOf<String, String>()
      for (i in 1 until lines.size) {
        val line = lines[i]
        val colon = line.indexOf(':')
        if (colon > 0) {
          headers[line.substring(0, colon).trim().lowercase()] = line.substring(colon + 1).trim()
        }
      }

      // Lightweight ping leaks zero tokens, filenames, or user data
      if (method == "GET" && path == "/api/ping") {
        val body =
          JSONObject()
            .put("app", "MarmotKit")
            .put("device", Build.MODEL.ifBlank { "Android" })
            .put("mode", mode.name)
            .toString()
            .toByteArray(Charsets.UTF_8)
        writeResponse(output, 200, "OK", "application/json; charset=utf-8", body)
        return
      }

      // All data endpoints require either valid session token OR valid 6-digit pairing PIN
      val token = query["t"] ?: headers["x-marmot-token"].orEmpty()
      val pin = headers["x-marmot-pin"] ?: query["pin"].orEmpty()
      val tokenOk = LanTransferUtils.constantTimeEquals(token, sessionToken)
      val pinOk = LanTransferUtils.constantTimeEquals(pin, pairingCode)
      if (!tokenOk && !pinOk) {
        writeSimpleError(output, 403, "Forbidden", "缺少有效的快传配对凭证，请重新扫码或核对 6 位配对码。")
        return
      }

      when {
        method == "GET" && path == "/" -> {
          val html =
            if (mode == LanTransferMode.SEND) {
              buildSendWebPage(sharedFilesProvider(), if (tokenOk) sessionToken else "")
            } else {
              buildReceiveWebPage(if (tokenOk) sessionToken else "")
            }
          writeResponse(output, 200, "OK", "text/html; charset=utf-8", html.toByteArray(Charsets.UTF_8))
        }
        method == "GET" && path == "/api/files" -> {
          val arr = JSONArray()
          sharedFilesProvider().forEach { f ->
            arr.put(
              JSONObject()
                .put("id", f.id)
                .put("name", f.name)
                .put("size", f.sizeBytes)
                .put("mime", f.mimeType)
            )
          }
          writeResponse(output, 200, "OK", "application/json; charset=utf-8", arr.toString().toByteArray(Charsets.UTF_8))
        }
        method == "GET" && path.startsWith("/api/download/") -> {
          val fileId = path.removePrefix("/api/download/")
          val target = sharedFilesProvider().firstOrNull { it.id == fileId }
          if (target == null) {
            writeSimpleError(output, 404, "Not Found", "文件不存在或已移除")
          } else {
            serveSharedFile(output, target, headers["range"])
          }
        }
        method == "POST" && path == "/api/upload" -> {
          val rawName = query["name"] ?: headers["x-file-name"] ?: "marmot_file.bin"
          val contentLength = headers["content-length"]?.toLongOrNull() ?: -1L
          if (contentLength <= 0L || contentLength > MAX_UPLOAD_BYTES) {
            writeSimpleError(output, 400, "Bad Request", "文件大小超出限制或为空")
          } else {
            receiveUploadedFile(input, output, rawName, headers["content-type"], contentLength)
          }
        }
        else -> {
          writeSimpleError(output, 404, "Not Found", "未知路径")
        }
      }
    }
  }

  private fun serveSharedFile(output: OutputStream, file: ShareableFile, rangeHeader: String?) {
    val total = file.sizeBytes.coerceAtLeast(0L)
    var start = 0L
    var end = if (total > 0L) total - 1L else 0L
    var isPartial = false

    if (!rangeHeader.isNullOrBlank() && rangeHeader.startsWith("bytes=") && total > 0L) {
      val spec = rangeHeader.removePrefix("bytes=").substringBefore(',').trim()
      val parts = spec.split('-')
      if (parts.size == 2) {
        val parsedStart = parts[0].toLongOrNull()
        val parsedEnd = parts[1].toLongOrNull()
        if (parsedStart != null && parsedStart in 0 until total) {
          start = parsedStart
          end = if (parsedEnd != null && parsedEnd in start until total) parsedEnd else total - 1L
          isPartial = true
        }
      }
    }

    val contentLength = if (total > 0L) (end - start + 1L) else 0L
    val safeName = LanTransferUtils.sanitizeFileName(file.name)
    val encodedName = URLEncoder.encode(safeName, "UTF-8").replace("+", "%20")

    val logId = UUID.randomUUID().toString()
    val startMs = System.currentTimeMillis()
    var lastReportMs = startMs
    var sent = 0L

    callbacks.onTransferUpdated(
      TransferLogItem(
        id = logId,
        direction = TransferDirection.OUTGOING,
        fileName = safeName,
        totalBytes = contentLength,
        transferredBytes = 0L,
        speedBytesPerSec = 0.0,
        status = TransferStatus.ACTIVE,
        detailNote = "正在发送到局域网设备…",
      )
    )

    try {
      val stream = context.contentResolver.openInputStream(file.uri)
        ?: throw IllegalStateException("无法打开源文件")
      stream.use { ins ->
        if (start > 0L) {
          var remainingSkip = start
          while (remainingSkip > 0L) {
            val skipped = ins.skip(remainingSkip)
            if (skipped <= 0L) break
            remainingSkip -= skipped
          }
        }

        val statusLine = if (isPartial) "HTTP/1.1 206 Partial Content\r\n" else "HTTP/1.1 200 OK\r\n"
        val hdr =
          buildString {
            append(statusLine)
            append("Content-Type: ").append(file.mimeType.ifBlank { "application/octet-stream" }).append("\r\n")
            append("Content-Length: ").append(contentLength).append("\r\n")
            append("Accept-Ranges: bytes\r\n")
            if (isPartial) {
              append("Content-Range: bytes ").append(start).append("-").append(end).append("/").append(total).append("\r\n")
            }
            append("Content-Disposition: attachment; filename=\"download\"; filename*=UTF-8''").append(encodedName).append("\r\n")
            append("Cache-Control: no-store\r\n")
            append("Connection: close\r\n\r\n")
          }
        output.write(hdr.toByteArray(Charsets.ISO_8859_1))

        val buf = ByteArray(BUFFER_SIZE)
        var left = contentLength
        while (left > 0L && running.get()) {
          val toRead = minOf(buf.size.toLong(), left).toInt()
          val read = ins.read(buf, 0, toRead)
          if (read <= 0) break
          output.write(buf, 0, read)
          sent += read
          left -= read

          val now = System.currentTimeMillis()
          if (now - lastReportMs >= 160L || left == 0L) {
            val elapsedSec = ((now - startMs).coerceAtLeast(1L)) / 1000.0
            val speed = sent.toDouble() / elapsedSec
            callbacks.onTransferUpdated(
              TransferLogItem(
                id = logId,
                direction = TransferDirection.OUTGOING,
                fileName = safeName,
                totalBytes = contentLength,
                transferredBytes = sent,
                speedBytesPerSec = speed,
                status = TransferStatus.ACTIVE,
                detailNote = "高速发送中",
              )
            )
            lastReportMs = now
          }
        }
        output.flush()
      }

      val elapsedSec = ((System.currentTimeMillis() - startMs).coerceAtLeast(1L)) / 1000.0
      callbacks.onTransferUpdated(
        TransferLogItem(
          id = logId,
          direction = TransferDirection.OUTGOING,
          fileName = safeName,
          totalBytes = contentLength,
          transferredBytes = sent,
          speedBytesPerSec = sent.toDouble() / elapsedSec,
          status = TransferStatus.COMPLETED,
          detailNote = "已完成发送",
        )
      )
    } catch (e: Exception) {
      callbacks.onTransferUpdated(
        TransferLogItem(
          id = logId,
          direction = TransferDirection.OUTGOING,
          fileName = safeName,
          totalBytes = contentLength,
          transferredBytes = sent,
          speedBytesPerSec = 0.0,
          status = TransferStatus.FAILED,
          detailNote = e.localizedMessage ?: "连接中断",
        )
      )
    }
  }

  private fun receiveUploadedFile(
    input: InputStream,
    output: OutputStream,
    rawName: String,
    contentType: String?,
    contentLength: Long,
  ) {
    val safeName = LanTransferUtils.sanitizeFileName(rawName, "received")
    val mime = contentType?.substringBefore(';')?.trim()?.ifBlank { "application/octet-stream" }
      ?: "application/octet-stream"

    val logId = UUID.randomUUID().toString()
    val startMs = System.currentTimeMillis()
    var lastReportMs = startMs
    var received = 0L

    callbacks.onTransferUpdated(
      TransferLogItem(
        id = logId,
        direction = TransferDirection.INCOMING,
        fileName = safeName,
        totalBytes = contentLength,
        transferredBytes = 0L,
        speedBytesPerSec = 0.0,
        status = TransferStatus.ACTIVE,
        detailNote = "正在接收…",
      )
    )

    try {
      val savedNote =
        streamToDownloads(context, safeName, mime, contentLength) { outStream ->
          val buf = ByteArray(BUFFER_SIZE)
          var left = contentLength
          while (left > 0L) {
            val toRead = minOf(buf.size.toLong(), left).toInt()
            val read = input.read(buf, 0, toRead)
            if (read <= 0) throw IllegalStateException("对方传输提前中断")
            outStream.write(buf, 0, read)
            received += read
            left -= read

            val now = System.currentTimeMillis()
            if (now - lastReportMs >= 160L || left == 0L) {
              val elapsedSec = ((now - startMs).coerceAtLeast(1L)) / 1000.0
              callbacks.onTransferUpdated(
                TransferLogItem(
                  id = logId,
                  direction = TransferDirection.INCOMING,
                  fileName = safeName,
                  totalBytes = contentLength,
                  transferredBytes = received,
                  speedBytesPerSec = received.toDouble() / elapsedSec,
                  status = TransferStatus.ACTIVE,
                  detailNote = "高速接收中",
                )
              )
              lastReportMs = now
            }
          }
        }

      val elapsedSec = ((System.currentTimeMillis() - startMs).coerceAtLeast(1L)) / 1000.0
      callbacks.onTransferUpdated(
        TransferLogItem(
          id = logId,
          direction = TransferDirection.INCOMING,
          fileName = safeName,
          totalBytes = contentLength,
          transferredBytes = received,
          speedBytesPerSec = received.toDouble() / elapsedSec,
          status = TransferStatus.COMPLETED,
          detailNote = savedNote,
        )
      )

      val okBody =
        JSONObject()
          .put("ok", true)
          .put("fileName", safeName)
          .put("bytes", received)
          .put("savedTo", savedNote)
          .toString()
          .toByteArray(Charsets.UTF_8)
      writeResponse(output, 200, "OK", "application/json; charset=utf-8", okBody)
    } catch (e: Exception) {
      callbacks.onTransferUpdated(
        TransferLogItem(
          id = logId,
          direction = TransferDirection.INCOMING,
          fileName = safeName,
          totalBytes = contentLength,
          transferredBytes = received,
          speedBytesPerSec = 0.0,
          status = TransferStatus.FAILED,
          detailNote = e.localizedMessage ?: "接收失败",
        )
      )
      writeSimpleError(output, 500, "Internal Server Error", "保存失败，请重试")
    }
  }

  private fun streamToDownloads(
    context: Context,
    fileName: String,
    mimeType: String,
    sizeBytes: Long,
    writer: (OutputStream) -> Unit,
  ): String {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
      val resolver = context.contentResolver
      val values =
        ContentValues().apply {
          put(MediaStore.Downloads.DISPLAY_NAME, fileName)
          put(MediaStore.Downloads.MIME_TYPE, mimeType)
          put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/MarmotKit")
          put(MediaStore.Downloads.IS_PENDING, 1)
          if (sizeBytes > 0L) put(MediaStore.Downloads.SIZE, sizeBytes)
        }
      val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
        ?: throw IllegalStateException("无法创建下载目录文件")
      try {
        resolver.openOutputStream(uri)?.buffered(BUFFER_SIZE)?.use { out ->
          writer(out)
          out.flush()
        } ?: throw IllegalStateException("无法写入文件流")
        values.clear()
        values.put(MediaStore.Downloads.IS_PENDING, 0)
        resolver.update(uri, values, null, null)
        return "已存至 下载/MarmotKit"
      } catch (e: Exception) {
        runCatching { resolver.delete(uri, null, null) }
        throw e
      }
    } else {
      val dir = File(context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS) ?: context.filesDir, "MarmotKit")
      dir.mkdirs()
      var target = File(dir, fileName)
      var idx = 1
      while (target.exists()) {
        val dot = fileName.lastIndexOf('.')
        val unique =
          if (dot > 0) "${fileName.substring(0, dot)}_$idx${fileName.substring(dot)}"
          else "${fileName}_$idx"
        target = File(dir, unique)
        idx++
      }
      FileOutputStream(target).buffered(BUFFER_SIZE).use { out ->
        writer(out)
        out.flush()
      }
      return "已存至 MarmotKit/${target.name}"
    }
  }

  private fun readHttpHeader(input: InputStream): ByteArray? {
    val out = ByteArrayOutputStream()
    var state = 0
    while (out.size() < MAX_HEADER_BYTES) {
      val b = input.read()
      if (b == -1) return null
      out.write(b)
      state =
        when {
          state == 0 && b == '\r'.code -> 1
          state == 1 && b == '\n'.code -> 2
          state == 2 && b == '\r'.code -> 3
          state == 3 && b == '\n'.code -> return out.toByteArray()
          b == '\r'.code -> 1
          else -> 0
        }
    }
    return null
  }

  private fun parseQuery(query: String): Map<String, String> {
    if (query.isBlank()) return emptyMap()
    val map = mutableMapOf<String, String>()
    query.split('&').forEach { pair ->
      val idx = pair.indexOf('=')
      if (idx > 0) {
        val k = runCatching { URLDecoder.decode(pair.substring(0, idx), "UTF-8") }.getOrDefault("")
        val v = runCatching { URLDecoder.decode(pair.substring(idx + 1), "UTF-8") }.getOrDefault("")
        if (k.isNotEmpty()) map[k] = v
      }
    }
    return map
  }

  private fun writeResponse(
    output: OutputStream,
    code: Int,
    reason: String,
    contentType: String,
    body: ByteArray,
  ) {
    val hdr =
      "HTTP/1.1 $code $reason\r\n" +
        "Content-Type: $contentType\r\n" +
        "Content-Length: ${body.size}\r\n" +
        "Cache-Control: no-store\r\n" +
        "Connection: close\r\n\r\n"
    output.write(hdr.toByteArray(Charsets.ISO_8859_1))
    output.write(body)
    output.flush()
  }

  private fun writeSimpleError(output: OutputStream, code: Int, reason: String, msg: String) {
    val body = msg.toByteArray(Charsets.UTF_8)
    writeResponse(output, code, reason, "text/plain; charset=utf-8", body)
  }

  private fun buildSendWebPage(files: List<ShareableFile>, token: String): String {
    val safeToken = LanTransferUtils.escapeHtml(token)
    val rows =
      if (files.isEmpty()) {
        "<div class='empty'>发送端暂未添加文件</div>"
      } else {
        files.joinToString("\n") { f ->
          val name = LanTransferUtils.escapeHtml(f.name)
          val size = LanTransferUtils.escapeHtml(LanTransferUtils.formatBytes(f.sizeBytes))
          val id = LanTransferUtils.escapeHtml(f.id)
          """
          <div class="item">
            <div class="meta">
              <div class="name">$name</div>
              <div class="size">$size</div>
            </div>
            <a class="btn" href="/api/download/$id?t=$safeToken">下载</a>
          </div>
          """.trimIndent()
        }
      }
    return """
      <!doctype html>
      <html lang="zh-CN">
      <head>
        <meta charset="utf-8" />
        <meta name="viewport" content="width=device-width,initial-scale=1" />
        <title>Marmot Kit · 口袋快传</title>
        <style>
          body{margin:0;padding:24px 16px;font-family:-apple-system,system-ui,sans-serif;background:#F1F4F8;color:#111622}
          .card{max-width:480px;margin:0 auto;background:#fff;border:1px solid #DDE3EE;border-radius:20px;padding:20px;box-shadow:0 12px 32px rgba(17,22,34,.08)}
          .badge{display:inline-block;background:#C4F135;color:#111622;font-weight:700;font-size:12px;padding:4px 10px;border-radius:999px}
          h1{font-size:20px;margin:10px 0 4px}
          .sub{font-size:13px;color:#646D82;margin-bottom:16px}
          .item{display:flex;align-items:center;gap:12px;padding:12px;border-radius:14px;background:#F6F8FC;margin-bottom:10px}
          .meta{flex:1;min-width:0}
          .name{font-weight:600;font-size:14px;word-break:break-all}
          .size{font-size:12px;color:#646D82;margin-top:2px;font-variant-numeric:tabular-nums}
          .btn{text-decoration:none;background:#0037B0;color:#fff;font-weight:700;font-size:13px;padding:10px 16px;border-radius:12px;flex-shrink:0}
          .empty{text-align:center;color:#646D82;padding:28px 0}
        </style>
      </head>
      <body>
        <div class="card">
          <span class="badge">零流量 · 局域网直连</span>
          <h1>Marmot Kit 口袋快传</h1>
          <div class="sub">共 ${files.size} 个文件，点击即可高速保存到本机</div>
          $rows
        </div>
      </body>
      </html>
    """.trimIndent()
  }

  private fun buildReceiveWebPage(token: String): String {
    val safeToken = LanTransferUtils.escapeHtml(token)
    return """
      <!doctype html>
      <html lang="zh-CN">
      <head>
        <meta charset="utf-8" />
        <meta name="viewport" content="width=device-width,initial-scale=1" />
        <title>Marmot Kit · 发送文件</title>
        <style>
          body{margin:0;padding:24px 16px;font-family:-apple-system,system-ui,sans-serif;background:#F1F4F8;color:#111622}
          .card{max-width:480px;margin:0 auto;background:#fff;border:1px solid #DDE3EE;border-radius:20px;padding:20px;box-shadow:0 12px 32px rgba(17,22,34,.08)}
          .badge{display:inline-block;background:#C4F135;color:#111622;font-weight:700;font-size:12px;padding:4px 10px;border-radius:999px}
          h1{font-size:20px;margin:10px 0 4px}
          .sub{font-size:13px;color:#646D82;margin-bottom:16px}
          .pick{display:block;text-align:center;background:#0037B0;color:#fff;font-weight:700;font-size:15px;padding:15px;border-radius:14px;cursor:pointer}
          input[type=file]{display:none}
          .log{margin-top:16px;display:flex;flex-direction:column;gap:10px}
          .row{background:#F6F8FC;border-radius:12px;padding:10px 12px;font-size:13px}
          .top{display:flex;justify-content:space-between;gap:8px;font-weight:600}
          .bar{height:6px;background:#DDE3EE;border-radius:99px;margin-top:6px;overflow:hidden}
          .fill{height:100%;width:0%;background:#006A63;transition:width .1s}
          .stat{font-size:11.5px;color:#646D82;margin-top:4px;font-variant-numeric:tabular-nums}
        </style>
      </head>
      <body>
        <div class="card">
          <span class="badge">零流量 · 局域网直连</span>
          <h1>发文件到这台手机</h1>
          <div class="sub">选择照片、视频或任意文件，直传到对方「下载/MarmotKit」</div>
          <label class="pick">
            选择文件并高速发送
            <input id="picker" type="file" multiple />
          </label>
          <div id="log" class="log"></div>
        </div>
        <script>
          const TOKEN = "$safeToken";
          const picker = document.getElementById('picker');
          const log = document.getElementById('log');
          function esc(s){return s.replace(/[&<>"']/g,c=>({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c]));}
          function fmt(b){return b<1048576?(b/1024).toFixed(1)+' KB':(b/1048576).toFixed(1)+' MB';}
          picker.addEventListener('change', async () => {
            for (const file of picker.files) {
              const row = document.createElement('div');
              row.className = 'row';
              row.innerHTML = '<div class="top"><span>'+esc(file.name)+'</span><span>'+fmt(file.size)+'</span></div><div class="bar"><div class="fill"></div></div><div class="stat">准备发送…</div>';
              log.prepend(row);
              const fill = row.querySelector('.fill');
              const stat = row.querySelector('.stat');
              await new Promise(resolve => {
                const xhr = new XMLHttpRequest();
                const t0 = Date.now();
                xhr.open('POST', '/api/upload?name='+encodeURIComponent(file.name)+'&t='+encodeURIComponent(TOKEN));
                xhr.setRequestHeader('Content-Type', file.type || 'application/octet-stream');
                xhr.upload.onprogress = e => {
                  if (e.lengthComputable) {
                    const pct = Math.min(100, (e.loaded/e.total*100));
                    fill.style.width = pct.toFixed(1)+'%';
                    const sp = e.loaded / Math.max(1, (Date.now()-t0)/1000);
                    stat.textContent = pct.toFixed(0)+'% · '+fmt(sp)+'/s';
                  }
                };
                xhr.onload = () => {
                  if (xhr.status >= 200 && xhr.status < 300) {
                    fill.style.width = '100%';
                    const sp = file.size / Math.max(1, (Date.now()-t0)/1000);
                    stat.textContent = '已完成 · 平均 '+fmt(sp)+'/s';
                  } else {
                    stat.textContent = '发送失败 ('+xhr.status+')';
                  }
                  resolve();
                };
                xhr.onerror = () => { stat.textContent = '网络中断'; resolve(); };
                xhr.send(file);
              });
            }
            picker.value = '';
          });
        </script>
      </body>
      </html>
    """.trimIndent()
  }
}

/**
 * Sends a file directly to a peer Marmot Kit device on a private RFC-1918 LAN IP using a raw streaming
 * socket (keeps strict HTTPS policy intact for internet APIs while enabling full-speed local HTTP push).
 */
object LanDirectSender {
  fun pushFile(
    context: Context,
    peerIp: String,
    peerPort: Int,
    pairingPin: String,
    file: ShareableFile,
    onProgress: (TransferLogItem) -> Unit,
  ): Result<TransferLogItem> {
    if (!LanTransferUtils.isPrivateLanIpv4(peerIp)) {
      return Result.failure(IllegalArgumentException("仅支持局域网私有 IP 地址直连"))
    }
    if (peerPort !in 1024..65535) {
      return Result.failure(IllegalArgumentException("端口超出有效范围"))
    }
    val logId = UUID.randomUUID().toString()
    val safeName = LanTransferUtils.sanitizeFileName(file.name)
    val startMs = System.currentTimeMillis()
    var lastReportMs = startMs
    var sent = 0L

    return runCatching {
      val ins = context.contentResolver.openInputStream(file.uri)
        ?: throw IllegalStateException("无法读取所选文件")
      ins.use { input ->
        Socket(peerIp, peerPort).use { socket ->
          socket.soTimeout = 30_000
          socket.tcpNoDelay = true
          val out = BufferedOutputStream(socket.getOutputStream(), BUFFER_SIZE)
          val encName = URLEncoder.encode(safeName, "UTF-8").replace("+", "%20")
          val safeMime = file.mimeType.replace("\r", "").replace("\n", "").ifBlank { "application/octet-stream" }
          val header =
            "POST /api/upload?name=$encName HTTP/1.1\r\n" +
              "Host: $peerIp:$peerPort\r\n" +
              "Content-Type: $safeMime\r\n" +
              "Content-Length: ${file.sizeBytes}\r\n" +
              "X-Marmot-Pin: $pairingPin\r\n" +
              "Connection: close\r\n\r\n"
          out.write(header.toByteArray(Charsets.ISO_8859_1))

          val buf = ByteArray(BUFFER_SIZE)
          while (true) {
            val read = input.read(buf)
            if (read <= 0) break
            out.write(buf, 0, read)
            sent += read
            val now = System.currentTimeMillis()
            if (now - lastReportMs >= 160L) {
              val speed = sent.toDouble() / ((now - startMs).coerceAtLeast(1L) / 1000.0)
              onProgress(
                TransferLogItem(
                  id = logId,
                  direction = TransferDirection.OUTGOING,
                  fileName = safeName,
                  totalBytes = file.sizeBytes,
                  transferredBytes = sent,
                  speedBytesPerSec = speed,
                  status = TransferStatus.ACTIVE,
                  detailNote = "正在直推到对方设备…",
                )
              )
              lastReportMs = now
            }
          }
          out.flush()

          val statusLine = BufferedInputStream(socket.getInputStream()).bufferedReader(Charsets.ISO_8859_1).readLine().orEmpty()
          if (!statusLine.contains(" 200 ")) {
            if (statusLine.contains(" 403 ")) throw IllegalStateException("配对码不正确，请核对对方屏幕上的 6 位配对码")
            throw IllegalStateException("接收端返回异常：$statusLine")
          }
        }
      }

      val elapsedSec = ((System.currentTimeMillis() - startMs).coerceAtLeast(1L)) / 1000.0
      val done =
        TransferLogItem(
          id = logId,
          direction = TransferDirection.OUTGOING,
          fileName = safeName,
          totalBytes = file.sizeBytes,
          transferredBytes = sent,
          speedBytesPerSec = sent.toDouble() / elapsedSec,
          status = TransferStatus.COMPLETED,
          detailNote = "已直推完成",
        )
      onProgress(done)
      done
    }.onFailure { err ->
      onProgress(
        TransferLogItem(
          id = logId,
          direction = TransferDirection.OUTGOING,
          fileName = safeName,
          totalBytes = file.sizeBytes,
          transferredBytes = sent,
          speedBytesPerSec = 0.0,
          status = TransferStatus.FAILED,
          detailNote = err.localizedMessage ?: "直推失败",
        )
      )
    }
  }
}

/**
 * Zero-permission UDP LAN beacon to discover nearby Marmot Kit instances on the same Wi-Fi/hotspot.
 * Never broadcasts session tokens or pairing PINs.
 */
class LanDiscoveryBeacon(
  private val onPeerDiscovered: (LanPeerDevice) -> Unit,
) {
  private val instanceId = UUID.randomUUID().toString()
  private val running = AtomicBoolean(false)
  private var listenSocket: DatagramSocket? = null
  private var broadcastThread: Thread? = null
  private var listenThread: Thread? = null

  @Volatile
  var advertisePort: Int = 0
  @Volatile
  var advertiseMode: LanTransferMode = LanTransferMode.RECEIVE

  fun start() {
    if (running.getAndSet(true)) return
    listenThread =
      Thread {
        runCatching {
          val sock = DatagramSocket(LAN_DISCOVERY_PORT).apply {
            reuseAddress = true
            broadcast = true
            soTimeout = 1500
          }
          listenSocket = sock
          val buf = ByteArray(1024)
          while (running.get()) {
            try {
              val pkt = DatagramPacket(buf, buf.size)
              sock.receive(pkt)
              val text = String(pkt.data, 0, pkt.length, Charsets.UTF_8)
              val obj = JSONObject(text)
              if (obj.optString("app") != "MarmotKit") continue
              val peerId = obj.optString("id")
              if (peerId.isBlank() || peerId == instanceId) continue
              val ip = pkt.address?.hostAddress ?: continue
              if (!LanTransferUtils.isPrivateLanIpv4(ip)) continue
              val port = obj.optInt("port", 0)
              if (port !in 1024..65535) continue
              val mode =
                runCatching { LanTransferMode.valueOf(obj.optString("mode")) }
                  .getOrDefault(LanTransferMode.RECEIVE)
              onPeerDiscovered(
                LanPeerDevice(
                  id = peerId,
                  deviceName = obj.optString("device").ifBlank { "Marmot Kit 设备" },
                  ip = ip,
                  port = port,
                  mode = mode,
                  lastSeenMillis = System.currentTimeMillis(),
                )
              )
            } catch (_: Exception) {
              // Ignore socket timeout & malformed packets
            }
          }
        }
      }.apply {
        name = "MarmotLanDiscoveryRx"
        isDaemon = true
        start()
      }

    broadcastThread =
      Thread {
        while (running.get()) {
          val p = advertisePort
          if (p in 1024..65535) {
            runCatching {
              val payload =
                JSONObject()
                  .put("app", "MarmotKit")
                  .put("id", instanceId)
                  .put("device", Build.MODEL.ifBlank { "Android" })
                  .put("port", p)
                  .put("mode", advertiseMode.name)
                  .toString()
                  .toByteArray(Charsets.UTF_8)
              DatagramSocket().use { tx ->
                tx.broadcast = true
                val pkt =
                  DatagramPacket(
                    payload,
                    payload.size,
                    InetAddress.getByName("255.255.255.255"),
                    LAN_DISCOVERY_PORT,
                  )
                tx.send(pkt)
              }
            }
          }
          try {
            Thread.sleep(2200L)
          } catch (_: InterruptedException) {
            break
          }
        }
      }.apply {
        name = "MarmotLanDiscoveryTx"
        isDaemon = true
        start()
      }
  }

  fun stop() {
    running.set(false)
    runCatching { listenSocket?.close() }
    listenSocket = null
    listenThread?.interrupt()
    broadcastThread?.interrupt()
  }
}

fun resolveShareableFile(context: Context, uri: Uri): ShareableFile {
  var name = "file_${System.currentTimeMillis() % 100_000}"
  var size = 0L
  runCatching {
    context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)
      ?.use { c ->
        if (c.moveToFirst()) {
          val nameIdx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
          val sizeIdx = c.getColumnIndex(OpenableColumns.SIZE)
          if (nameIdx >= 0) c.getString(nameIdx)?.let { name = it }
          if (sizeIdx >= 0) size = c.getLong(sizeIdx)
        }
      }
  }
  val mime = context.contentResolver.getType(uri) ?: "application/octet-stream"
  return ShareableFile(
    id = UUID.randomUUID().toString().replace("-", "").take(10),
    uri = uri,
    name = LanTransferUtils.sanitizeFileName(name),
    sizeBytes = size.coerceAtLeast(0L),
    mimeType = mime,
  )
}
