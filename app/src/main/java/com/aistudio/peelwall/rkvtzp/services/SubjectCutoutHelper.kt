package com.aistudio.peelwall.rkvtzp.services

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.segmentation.subject.SubjectSegmentation
import com.google.mlkit.vision.segmentation.subject.SubjectSegmenterOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import kotlin.coroutines.resume
import kotlin.math.max

data class PhotoCutoutResult(
    val originalPath: String,
    val cutoutPath: String?,
    val cutoutError: String? = null
)

/**
 * Uses on-device ML Kit Subject Segmentation to lift the foreground subject out of a photo
 * as a crisp transparent-background vinyl sticker cutout!
 */
object SubjectCutoutHelper {

    suspend fun importAndSegmentPhoto(context: Context, uri: Uri): PhotoCutoutResult? =
        withContext(Dispatchers.IO) {
            val id = UUID.randomUUID().toString().take(8)
            val originalBitmap = decodeScaledBitmap(context, uri, maxSize = 1024)
                ?: return@withContext null

            val originalFile = File(context.filesDir, "sticker_photo_${id}.jpg")
            FileOutputStream(originalFile).use { out ->
                originalBitmap.compress(Bitmap.CompressFormat.JPEG, 90, out)
            }

            val cutoutBitmap = runCatching { segmentSubject(originalBitmap) }.getOrNull()
            val cutoutFile = if (cutoutBitmap != null) {
                File(context.filesDir, "sticker_cutout_${id}.png").also { f ->
                    FileOutputStream(f).use { out ->
                        cutoutBitmap.compress(Bitmap.CompressFormat.PNG, 95, out)
                    }
                    cutoutBitmap.recycle()
                }
            } else null

            originalBitmap.recycle()
            PhotoCutoutResult(
                originalPath = originalFile.absolutePath,
                cutoutPath = cutoutFile?.absolutePath,
                cutoutError = if (cutoutFile == null) "ML Kit cutout unavailable, keeping original photo" else null
            )
        }

    private suspend fun segmentSubject(bitmap: Bitmap): Bitmap? =
        suspendCancellableCoroutine { cont ->
            val options = SubjectSegmenterOptions.Builder()
                .enableForegroundBitmap()
                .build()
            val segmenter = SubjectSegmentation.getClient(options)
            val input = InputImage.fromBitmap(bitmap, 0)
            segmenter.process(input)
                .addOnSuccessListener { result ->
                    segmenter.close()
                    if (cont.isActive) cont.resume(result.foregroundBitmap)
                }
                .addOnFailureListener {
                    segmenter.close()
                    if (cont.isActive) cont.resume(null)
                }
        }

    private fun decodeScaledBitmap(context: Context, uri: Uri, maxSize: Int): Bitmap? {
        return runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, bounds)
            }
            var sample = 1
            val maxDim = max(bounds.outWidth, bounds.outHeight)
            while (maxDim / sample > maxSize) sample *= 2
            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, opts)
            }
        }.getOrNull()
    }
}
