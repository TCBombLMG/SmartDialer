package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import android.provider.MediaStore
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object PhoneFormatUtils {
  fun normalizePhoneNumber(raw: String): String {
    val trimmed = raw.trim()
    if (trimmed.isEmpty()) return ""
    val sb = StringBuilder()
    trimmed.forEachIndexed { index, ch ->
      when {
        ch.isDigit() -> sb.append(ch)
        ch == '+' && index == 0 -> sb.append(ch)
      }
    }
    return sb.toString()
  }

  fun digitsOnly(raw: String): String = raw.filter { it.isDigit() }

  /**
   * Formats phone digits in a crisp iOS-style display format while preserving
   * international prefixes and dialer codes (*, #).
   */
  fun formatForDisplay(raw: String): String {
    if (raw.isEmpty()) return ""
    if (raw.contains('*') || raw.contains('#')) return raw
    if (raw.startsWith("+")) {
      val digits = raw.drop(1).filter { it.isDigit() }
      return when {
        raw.startsWith("+1") && digits.length in 2..11 -> {
          val national = digits.drop(1)
          "+1 " + formatUsNational(national)
        }
        else -> "+$digits"
      }
    }
    val digits = raw.filter { it.isDigit() }
    if (digits.length > 10) {
      return if (digits.startsWith("1") && digits.length == 11) {
        "1 " + formatUsNational(digits.drop(1))
      } else {
        digits
      }
    }
    return formatUsNational(digits)
  }

  private fun formatUsNational(digits: String): String {
    return when {
      digits.length <= 3 -> digits
      digits.length <= 6 -> "(${digits.substring(0, 3)}) ${digits.substring(3)}"
      digits.length <= 7 -> "${digits.substring(0, 3)}-${digits.substring(3)}"
      else -> "(${digits.substring(0, 3)}) ${digits.substring(3, 6)}-${digits.substring(6)}"
    }
  }

  fun formatDurationShort(durationSeconds: Long): String {
    val safe = durationSeconds.coerceAtLeast(0L)
    if (safe == 0L) return "0s"
    val hours = safe / 3600L
    val minutes = (safe % 3600L) / 60L
    val seconds = safe % 60L
    return when {
      hours > 0 -> "${hours}h ${minutes.toString().padStart(2, '0')}m ${seconds.toString().padStart(2, '0')}s"
      minutes > 0 -> "${minutes}m ${seconds.toString().padStart(2, '0')}s"
      else -> "${seconds}s"
    }
  }

  fun formatDurationVerbose(durationSeconds: Long): String {
    val safe = durationSeconds.coerceAtLeast(0L)
    if (safe == 0L) return "0 seconds"
    val hours = safe / 3600L
    val minutes = (safe % 3600L) / 60L
    val seconds = safe % 60L
    val parts = buildList {
      if (hours > 0) add(if (hours == 1L) "1 hour" else "$hours hours")
      if (minutes > 0) add(if (minutes == 1L) "1 min" else "$minutes mins")
      if (seconds > 0 || isEmpty()) add(if (seconds == 1L) "1 sec" else "$seconds secs")
    }
    return parts.joinToString(" ")
  }
}

object PhotoStorageHelper {
  private const val PHOTOS_DIR = "contact_photos"
  private const val MAX_DIM_PX = 1024

  suspend fun savePickedPhoto(context: Context, sourceUri: Uri): String? =
    withContext(Dispatchers.IO) {
      runCatching {
        val dir = File(context.filesDir, PHOTOS_DIR).apply { if (!exists()) mkdirs() }
        val decoded =
          context.contentResolver.openInputStream(sourceUri)?.use { input ->
            BitmapFactory.decodeStream(input)
          } ?: return@withContext null

        val scaled = scaleDownIfNeeded(decoded, MAX_DIM_PX)
        val rotated = applyExifRotationIfAvailable(context, sourceUri, scaled)
        if (scaled !== decoded) decoded.recycle()
        if (rotated !== scaled) scaled.recycle()

        val outFile = File(dir, "contact_${UUID.randomUUID()}.jpg")
        FileOutputStream(outFile).use { fos ->
          rotated.compress(Bitmap.CompressFormat.JPEG, 88, fos)
        }
        rotated.recycle()
        outFile.absolutePath
      }.getOrNull()
    }

  suspend fun deletePhotoIfOwned(context: Context, path: String?) {
    if (path.isNullOrBlank()) return
    withContext(Dispatchers.IO) {
      runCatching {
        val photosDir = File(context.filesDir, PHOTOS_DIR).canonicalPath
        val file = File(path)
        if (file.canonicalPath.startsWith(photosDir) && file.exists()) {
          file.delete()
        }
      }
    }
  }

  private fun scaleDownIfNeeded(bitmap: Bitmap, maxDim: Int): Bitmap {
    val width = bitmap.width
    val height = bitmap.height
    if (width <= maxDim && height <= maxDim) return bitmap
    val ratio = maxDim.toFloat() / maxOf(width, height).toFloat()
    val targetW = (width * ratio).toInt().coerceAtLeast(1)
    val targetH = (height * ratio).toInt().coerceAtLeast(1)
    return Bitmap.createScaledBitmap(bitmap, targetW, targetH, true)
  }

  private fun applyExifRotationIfAvailable(
    context: Context,
    uri: Uri,
    bitmap: Bitmap,
  ): Bitmap {
    return runCatching {
      val orientationColumn = arrayOf(MediaStore.Images.Media.ORIENTATION)
      var orientation = 0
      context.contentResolver.query(uri, orientationColumn, null, null, null)?.use { cursor ->
        if (cursor.moveToFirst()) {
          val idx = cursor.getColumnIndex(orientationColumn[0])
          if (idx >= 0) orientation = cursor.getInt(idx)
        }
      }
      if (orientation == 0) return bitmap
      val matrix = Matrix().apply { postRotate(orientation.toFloat()) }
      Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }.getOrDefault(bitmap)
  }
}
