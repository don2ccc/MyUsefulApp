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
 * Persists user-selected vehicle photos inside app-private storage so they survive
 * app restarts and Photo Picker URI grant expirations without needing storage permissions.
 */
object CarPhotoStorage {
  private const val PHOTO_DIR_NAME = "car_photos"
  private const val MAX_EDGE_PX = 1280
  private const val JPEG_QUALITY = 85

  private fun photoDir(context: Context): File =
    File(context.applicationContext.filesDir, PHOTO_DIR_NAME).apply {
      if (!exists()) mkdirs()
    }

  suspend fun saveVehiclePhoto(
    context: Context,
    vehicleId: Long,
    sourceUri: Uri,
    oldPhotoPath: String? = null,
  ): String? =
    withContext(Dispatchers.IO) {
      runCatching {
        val appContext = context.applicationContext
        val resolver = appContext.contentResolver

        // 1. Read dimensions only to compute safe sub-sampling ratio.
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

        // 2. Respect EXIF orientation so portrait/sideways gallery photos render upright.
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

        // 3. Final exact clamp if still larger than MAX_EDGE_PX.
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

        val dir = photoDir(appContext)
        val outFile = File(dir, "vehicle_${vehicleId}_${System.currentTimeMillis()}.jpg")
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

        // Clean up the replaced file only after the new copy is safely written.
        deleteVehiclePhotoFile(appContext, oldPhotoPath)
        outFile.absolutePath
      }.getOrNull()
    }

  fun deleteVehiclePhotoFile(context: Context, photoPath: String?) {
    if (photoPath.isNullOrBlank()) return
    runCatching {
      val dirCanonical = photoDir(context).canonicalFile
      val target = File(photoPath).canonicalFile
      if (target.parentFile == dirCanonical && target.exists()) {
        target.delete()
      }
    }
  }

  suspend fun decodeVehicleBitmap(photoPath: String?): Bitmap? =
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
