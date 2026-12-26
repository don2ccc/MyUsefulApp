package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Private-storage helper for Love Care check-in photos taken with the camera or picked
 * via the zero-permission Android Photo Picker.
 */
object CarePhotoStorage {
  private const val PHOTO_DIR_NAME = "care_photos"
  private const val CAMERA_CACHE_DIR_NAME = "camera_captures"
  private const val MAX_EDGE_PX = 1280
  private const val JPEG_QUALITY = 85

  private fun photoDir(context: Context): File =
    File(context.applicationContext.filesDir, PHOTO_DIR_NAME).apply {
      if (!exists()) mkdirs()
    }

  fun cameraCacheDir(context: Context): File =
    File(context.applicationContext.cacheDir, CAMERA_CACHE_DIR_NAME).apply {
      if (!exists()) mkdirs()
    }

  fun createTempCameraCaptureFile(context: Context): File =
    File(cameraCacheDir(context), "care_capture_${System.currentTimeMillis()}.jpg")

  suspend fun saveCarePhoto(
    context: Context,
    itemId: Long,
    sourceUri: Uri,
  ): String? =
    withContext(Dispatchers.IO) {
      runCatching {
        val appContext = context.applicationContext
        val resolver = appContext.contentResolver

        val boundsOptions = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(sourceUri)?.use { stream ->
          BitmapFactory.decodeStream(stream, null, boundsOptions)
        }
        val rawWidth = boundsOptions.outWidth
        val rawHeight = boundsOptions.outHeight
        if (rawWidth <= 0 || rawHeight <= 0) return@withContext null

        val sampleSize = computeInSampleSize(rawWidth, rawHeight, MAX_EDGE_PX)
        val decodeOptions = BitmapFactory.Options().apply { inSampleSize = sampleSize }

        val decoded =
          resolver.openInputStream(sourceUri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOptions)
          } ?: return@withContext null

        val orientation =
          runCatching {
            resolver.openInputStream(sourceUri)?.use { stream ->
              ExifInterface(stream).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL,
              )
            } ?: ExifInterface.ORIENTATION_NORMAL
          }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)

        val oriented = applyExifTransform(decoded, orientation)
        if (oriented !== decoded) {
          decoded.recycle()
        }

        val maxDim = max(oriented.width, oriented.height)
        val finalBitmap =
          if (maxDim > MAX_EDGE_PX) {
            val scale = MAX_EDGE_PX.toFloat() / maxDim.toFloat()
            val targetW = (oriented.width * scale).roundToInt().coerceAtLeast(1)
            val targetH = (oriented.height * scale).roundToInt().coerceAtLeast(1)
            Bitmap.createScaledBitmap(oriented, targetW, targetH, true).also { scaled ->
              if (scaled !== oriented) oriented.recycle()
            }
          } else {
            oriented
          }

        val outFile = File(photoDir(appContext), "care_${itemId}_${System.currentTimeMillis()}.jpg")
        try {
          FileOutputStream(outFile).use { out ->
            val ok = finalBitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out)
            if (!ok) {
              outFile.delete()
              return@withContext null
            }
          }
        } finally {
          finalBitmap.recycle()
        }

        outFile.absolutePath
      }.getOrNull()
    }

  fun deleteCarePhotoFile(context: Context, photoPath: String?) {
    if (photoPath.isNullOrBlank()) return
    runCatching {
      val dirCanonical = photoDir(context).canonicalFile
      val target = File(photoPath).canonicalFile
      if (target.parentFile == dirCanonical && target.exists()) {
        target.delete()
      }
    }
  }

  fun deleteTempFileIfCache(context: Context, file: File?) {
    if (file == null) return
    runCatching {
      val cacheCanonical = cameraCacheDir(context).canonicalFile
      val target = file.canonicalFile
      if (target.parentFile == cacheCanonical && target.exists()) {
        target.delete()
      }
    }
  }

  suspend fun decodeCareBitmap(photoPath: String?): Bitmap? =
    withContext(Dispatchers.IO) {
      if (photoPath.isNullOrBlank()) return@withContext null
      runCatching {
        val file = File(photoPath)
        if (!file.exists() || !file.canRead()) return@withContext null
        BitmapFactory.decodeFile(file.absolutePath)
      }.getOrNull()
    }

  private fun computeInSampleSize(width: Int, height: Int, maxEdge: Int): Int {
    var sample = 1
    var halfW = width
    var halfH = height
    while (max(halfW, halfH) / 2 >= maxEdge) {
      halfW /= 2
      halfH /= 2
      sample *= 2
    }
    return sample.coerceAtLeast(1)
  }

  private fun applyExifTransform(bitmap: Bitmap, orientation: Int): Bitmap {
    val matrix = Matrix()
    when (orientation) {
      ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
      ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
      ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
      ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
      ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
      ExifInterface.ORIENTATION_TRANSPOSE -> {
        matrix.postRotate(90f)
        matrix.postScale(-1f, 1f)
      }
      ExifInterface.ORIENTATION_TRANSVERSE -> {
        matrix.postRotate(270f)
        matrix.postScale(-1f, 1f)
      }
      else -> return bitmap
    }
    return runCatching {
      Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }.getOrDefault(bitmap)
  }
}
