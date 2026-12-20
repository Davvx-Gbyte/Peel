package com.aistudio.peelwall.rkvtzp.services

import android.content.Context
import android.content.pm.PackageManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

data class RootStatus(
    val hasRoot: Boolean,
    val shizukuInstalled: Boolean
)

data class PowerCommandResult(
    val success: Boolean,
    val message: String
)

/**
 * Root (su) & Shizuku power tools tailored specifically for PeelWall.
 * Safely degrades on non-rooted devices and provides one-tap copyable ADB commands.
 */
object PowerToolsBridge {

    private const val SHIZUKU_PACKAGE = "moe.shizuku.privileged.api"

    suspend fun detectCapabilities(context: Context): RootStatus = withContext(Dispatchers.IO) {
        val shizukuInstalled = runCatching {
            context.packageManager.getPackageInfo(SHIZUKU_PACKAGE, PackageManager.PackageInfoFlags.of(0))
            true
        }.getOrDefault(false)

        val hasRoot = checkSuBinaryAvailable()
        RootStatus(hasRoot = hasRoot, shizukuInstalled = shizukuInstalled)
    }

    private fun checkSuBinaryAvailable(): Boolean {
        val paths = listOf(
            "/system/bin/su",
            "/system/xbin/su",
            "/sbin/su",
            "/data/local/bin/su",
            "/data/local/xbin/su"
        )
        if (paths.any { File(it).exists() }) return true
        return runCatching {
            val proc = Runtime.getRuntime().exec(arrayOf("which", "su"))
            proc.waitFor() == 0
        }.getOrDefault(false)
    }

    suspend fun runRootCommand(command: String): PowerCommandResult = withContext(Dispatchers.IO) {
        runCatching {
            val process = Runtime.getRuntime().exec(arrayOf("su", "-c", command))
            val out = process.inputStream.bufferedReader().readText().trim()
            val err = process.errorStream.bufferedReader().readText().trim()
            val exit = process.waitFor()
            if (exit == 0) {
                PowerCommandResult(true, out.ifBlank { "Applied successfully" })
            } else {
                PowerCommandResult(false, err.ifBlank { "Command exited with code $exit" })
            }
        }.getOrElse { ex ->
            PowerCommandResult(false, ex.localizedMessage ?: "Root unavailable")
        }
    }

    fun listenerComponent(context: Context): String {
        return "${context.packageName}/com.aistudio.peelwall.rkvtzp.services.PeelNotificationListener"
    }

    fun assistComponent(context: Context): String {
        return "${context.packageName}/com.aistudio.peelwall.rkvtzp.BlurOverlayActivity"
    }

    suspend fun grantNotificationListener(context: Context): PowerCommandResult {
        val comp = listenerComponent(context)
        return runRootCommand("cmd notification allow_listener $comp")
    }

    suspend fun grantWriteSecureSettings(context: Context): PowerCommandResult {
        return runRootCommand("pm grant ${context.packageName} android.permission.WRITE_SECURE_SETTINGS")
    }

    suspend fun setAsPowerButtonAssistant(context: Context): PowerCommandResult {
        val comp = assistComponent(context)
        return runRootCommand("settings put secure assistant $comp && settings put secure voice_interaction_service $comp")
    }

    suspend fun forceEnableWindowBlurs(): PowerCommandResult {
        return runRootCommand("settings put global disable_window_blurs 0 && setprop persist.sys.sf.disable_blurs 0")
    }

    suspend fun captureLiveScreenshotToWall(context: Context): PowerCommandResult = withContext(Dispatchers.IO) {
        val dest = File(context.filesDir, "peelwall_backdrop.jpg")
        val tmpPng = File(context.cacheDir, "peelwall_cap.png")
        val res = runRootCommand("screencap -p ${tmpPng.absolutePath} && chmod 644 ${tmpPng.absolutePath}")
        if (!res.success || !tmpPng.exists()) return@withContext res
        return@withContext runCatching {
            val bmp = android.graphics.BitmapFactory.decodeFile(tmpPng.absolutePath)
                ?: return@runCatching PowerCommandResult(false, "Screenshot decode failed")
            java.io.FileOutputStream(dest).use { out ->
                bmp.compress(android.graphics.Bitmap.CompressFormat.JPEG, 88, out)
            }
            bmp.recycle()
            tmpPng.delete()
            PowerCommandResult(true, dest.absolutePath)
        }.getOrElse {
            PowerCommandResult(false, it.localizedMessage ?: "Screenshot save failed")
        }
    }

    fun buildAdbHelperCommands(context: Context): String {
        val pkg = context.packageName
        return buildString {
            appendLine("# PeelWall ADB / Shizuku Commands")
            appendLine("adb shell cmd notification allow_listener ${listenerComponent(context)}")
            appendLine("adb shell pm grant $pkg android.permission.WRITE_SECURE_SETTINGS")
            appendLine("adb shell settings put secure assistant ${assistComponent(context)}")
            appendLine("adb shell settings put global disable_window_blurs 0")
            appendLine("adb shell appwidget grantbind --package $pkg --user 0")
        }
    }
}
