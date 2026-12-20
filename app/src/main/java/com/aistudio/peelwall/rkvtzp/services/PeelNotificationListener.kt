package com.aistudio.peelwall.rkvtzp.services

import android.app.Notification
import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.core.app.NotificationManagerCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.max

data class NotificationItem(
    val key: String,
    val appName: String,
    val packageName: String,
    val title: String,
    val text: String,
    val postTime: Long,
    val contentIntent: PendingIntent?
)

data class MediaSnapshot(
    val title: String = "Neon Drift",
    val artist: String = "Lo-Fi Club",
    val isPlaying: Boolean = false,
    val albumArt: Bitmap? = null,
    val primaryColor: Int = 0xFF332136.toInt(),
    val accentColor: Int = 0xFFFF7A66.toInt(),
    val hasLiveSession: Boolean = false
)

object LiveSystemState {
    private val _notifications = MutableStateFlow<List<NotificationItem>>(emptyList())
    val notifications: StateFlow<List<NotificationItem>> = _notifications.asStateFlow()

    private val _media = MutableStateFlow(MediaSnapshot())
    val media: StateFlow<MediaSnapshot> = _media.asStateFlow()

    private val _isListenerConnected = MutableStateFlow(false)
    val isListenerConnected: StateFlow<Boolean> = _isListenerConnected.asStateFlow()

    private var activeController: MediaController? = null

    fun setConnected(connected: Boolean) {
        _isListenerConnected.value = connected
    }

    fun updateNotifications(items: List<NotificationItem>) {
        _notifications.value = items
    }

    fun updateMedia(snapshot: MediaSnapshot, controller: MediaController?) {
        _media.value = snapshot
        activeController = controller
    }

    fun togglePlayPause(): Boolean {
        val controller = activeController ?: return false
        val state = controller.playbackState?.state
        return runCatching {
            if (state == PlaybackState.STATE_PLAYING) {
                controller.transportControls.pause()
            } else {
                controller.transportControls.play()
            }
            true
        }.getOrDefault(false)
    }

    fun skipNext(): Boolean {
        val controller = activeController ?: return false
        return runCatching {
            controller.transportControls.skipToNext()
            true
        }.getOrDefault(false)
    }

    fun isNotificationAccessGranted(context: Context): Boolean {
        return NotificationManagerCompat.getEnabledListenerPackages(context)
            .contains(context.packageName)
    }
}

class PeelNotificationListener : NotificationListenerService() {

    private var mediaSessionManager: MediaSessionManager? = null
    private val componentName by lazy { ComponentName(this, PeelNotificationListener::class.java) }

    override fun onListenerConnected() {
        super.onListenerConnected()
        LiveSystemState.setConnected(true)
        mediaSessionManager = getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager
        refreshNotifications()
        refreshMediaSession()
    }

    override fun onListenerDisconnected() {
        LiveSystemState.setConnected(false)
        super.onListenerDisconnected()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        refreshNotifications()
        refreshMediaSession()
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        refreshNotifications()
        refreshMediaSession()
    }

    private fun refreshNotifications() {
        val pm = packageManager
        val list = runCatching {
            activeNotifications
                ?.filter { !it.isOngoing && it.packageName != packageName }
                ?.mapNotNull { sbn ->
                    val extras = sbn.notification.extras
                    val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
                    val text = (extras.getCharSequence(Notification.EXTRA_BIG_TEXT)
                        ?: extras.getCharSequence(Notification.EXTRA_TEXT))?.toString()?.trim().orEmpty()
                    if (title.isBlank() && text.isBlank()) return@mapNotNull null
                    val appName = runCatching {
                        val info = pm.getApplicationInfo(sbn.packageName, 0)
                        pm.getApplicationLabel(info).toString()
                    }.getOrDefault(sbn.packageName)
                    NotificationItem(
                        key = sbn.key,
                        appName = appName,
                        packageName = sbn.packageName,
                        title = title.ifBlank { appName },
                        text = text,
                        postTime = sbn.postTime,
                        contentIntent = sbn.notification.contentIntent
                    )
                }
                ?.sortedByDescending { it.postTime }
                ?.take(12)
                .orEmpty()
        }.getOrDefault(emptyList())
        LiveSystemState.updateNotifications(list)
    }

    private fun refreshMediaSession() {
        val mgr = mediaSessionManager ?: return
        val controller = runCatching {
            val sessions = mgr.getActiveSessions(componentName)
            sessions.firstOrNull { it.playbackState?.state == PlaybackState.STATE_PLAYING }
                ?: sessions.firstOrNull()
        }.getOrNull()

        if (controller == null) {
            LiveSystemState.updateMedia(MediaSnapshot(hasLiveSession = false), null)
            return
        }

        val metadata = controller.metadata
        val title = metadata?.getString(MediaMetadata.METADATA_KEY_TITLE)
            ?: metadata?.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE)
            ?: "Now Playing"
        val artist = metadata?.getString(MediaMetadata.METADATA_KEY_ARTIST)
            ?: metadata?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)
            ?: "Unknown Artist"
        val art = metadata?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
            ?: metadata?.getBitmap(MediaMetadata.METADATA_KEY_ART)
            ?: metadata?.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON)
        val playing = controller.playbackState?.state == PlaybackState.STATE_PLAYING

        val (primary, accent) = extractPaletteFromBitmap(art)
        LiveSystemState.updateMedia(
            MediaSnapshot(
                title = title,
                artist = artist,
                isPlaying = playing,
                albumArt = art,
                primaryColor = primary,
                accentColor = accent,
                hasLiveSession = true
            ),
            controller
        )
    }

    private fun extractPaletteFromBitmap(bitmap: Bitmap?): Pair<Int, Int> {
        if (bitmap == null || bitmap.width <= 0 || bitmap.height <= 0) {
            return 0xFF332136.toInt() to 0xFFFF7A66.toInt()
        }
        return runCatching {
            val small = Bitmap.createScaledBitmap(bitmap, 16, 16, true)
            var rSum = 0L
            var gSum = 0L
            var bSum = 0L
            var count = 0L
            var bestSat = -1f
            var bestAccent = 0xFFFF7A66.toInt()
            val hsv = FloatArray(3)
            for (y in 0 until small.height) {
                for (x in 0 until small.width) {
                    val px = small.getPixel(x, y)
                    val r = (px shr 16) and 0xFF
                    val g = (px shr 8) and 0xFF
                    val b = px and 0xFF
                    rSum += r; gSum += g; bSum += b; count++
                    android.graphics.Color.colorToHSV(px, hsv)
                    val score = hsv[1] * max(hsv[2], 0.25f)
                    if (score > bestSat && hsv[2] > 0.3f) {
                        bestSat = score
                        bestAccent = px or (0xFF shl 24)
                    }
                }
            }
            val avgR = (rSum / max(count, 1L) * 0.62f).toInt().coerceIn(18, 220)
            val avgG = (gSum / max(count, 1L) * 0.62f).toInt().coerceIn(18, 220)
            val avgB = (bSum / max(count, 1L) * 0.62f).toInt().coerceIn(18, 220)
            val primary = (0xFF shl 24) or (avgR shl 16) or (avgG shl 8) or avgB
            primary to bestAccent
        }.getOrDefault(0xFF332136.toInt() to 0xFFFF7A66.toInt())
    }
}
