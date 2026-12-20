package com.aistudio.peelwall.rkvtzp.widgets

import android.app.Activity
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.view.WindowManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max

object BlurHelper {

    /**
     * Applies Android's native GPU window blur-behind effect so the Live Blur App Shortcut
     * blurs whatever app you were just using via the system compositor.
     */
    fun applyWindowBlurBehind(activity: Activity, blurRadiusPx: Int) {
        val window = activity.window ?: return
        val clamped = blurRadiusPx.coerceIn(0, 180)
        runCatching {
            window.addFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
            window.attributes = window.attributes.apply {
                blurBehindRadius = clamped
            }
            window.setBackgroundBlurRadius(clamped)
        }
    }

    /**
     * Copies a zero-permission Photo Picker URI into app-internal storage safely downsampled
     * so the backdrop stays crisp and survives process restarts.
     */
    suspend fun copyPhotoToInternalStorage(context: Context, uri: Uri): String? =
        withContext(Dispatchers.IO) {
            runCatching {
                val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, boundsOpts)
                }
                val maxDim = max(boundsOpts.outWidth, boundsOpts.outHeight)
                var sampleSize = 1
                while (maxDim / sampleSize > 1600) {
                    sampleSize *= 2
                }
                val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
                val bitmap = context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, decodeOpts)
                } ?: return@runCatching null

                val targetFile = File(context.filesDir, "peelwall_backdrop.jpg")
                FileOutputStream(targetFile).use { out ->
                    bitmap.compress(Bitmap.CompressFormat.JPEG, 90, out)
                }
                bitmap.recycle()
                targetFile.absolutePath
            }.getOrNull()
        }

    fun decodeFileSafely(path: String?): Bitmap? {
        if (path.isNullOrBlank()) return null
        val file = File(path)
        if (!file.exists()) return null
        return runCatching { BitmapFactory.decodeFile(file.absolutePath) }.getOrNull()
    }
}
