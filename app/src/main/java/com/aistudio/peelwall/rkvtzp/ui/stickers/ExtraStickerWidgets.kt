package com.aistudio.peelwall.rkvtzp.ui.stickers

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aistudio.peelwall.rkvtzp.data.StickerRecord
import com.aistudio.peelwall.rkvtzp.services.AiConfig
import com.aistudio.peelwall.rkvtzp.services.LiveSystemState
import com.aistudio.peelwall.rkvtzp.ui.theme.BricolageDisplay
import kotlinx.coroutines.delay
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun CdStickerWidget(
    modifier: Modifier = Modifier
) {
    val media by LiveSystemState.media.collectAsStateWithLifecycle()
    val infinite = rememberInfiniteTransition(label = "cd_spin")
    val spin by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "cd_angle"
    )
    val coverBitmap = remember(media.albumArt) { media.albumArt?.asImageBitmap() }
    val primaryBg = Color(media.primaryColor)
    val accent = Color(media.accentColor)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(
                    colors = listOf(primaryBg.copy(alpha = 0.95f), Color(0xFF141322))
                )
            )
            .clickable { LiveSystemState.togglePlayPause() }
            .padding(10.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .rotate(if (media.isPlaying || !media.hasLiveSession) spin else 0f),
            contentAlignment = Alignment.Center
        ) {
            // Disc base with real album art wrapped across surface
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
                    .background(Color(0xFFDDE3F2))
            ) {
                if (coverBitmap != null) {
                    Image(
                        bitmap = coverBitmap,
                        contentDescription = media.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                // Iridescent holographic CD rainbow sheen overlay
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawCircle(
                        brush = Brush.sweepGradient(
                            colors = listOf(
                                Color(0x55FFFFFF),
                                Color(0x4400F5D4),
                                Color(0x44B388FF),
                                Color(0x44FF80AB),
                                Color(0x55FFE57F),
                                Color(0x55FFFFFF)
                            )
                        )
                    )
                    drawCircle(
                        color = Color.White.copy(alpha = 0.35f),
                        style = Stroke(width = 2.dp.toPx())
                    )
                    // CD center ring & transparent hub hole
                    drawCircle(
                        color = accent.copy(alpha = 0.72f),
                        radius = size.minDimension * 0.21f
                    )
                    drawCircle(
                        color = Color.White.copy(alpha = 0.85f),
                        radius = size.minDimension * 0.16f
                    )
                    drawCircle(
                        color = Color(0xFF141322),
                        radius = size.minDimension * 0.085f
                    )
                }
            }
        }
    }
}

@Composable
fun PhotoCutoutStickerWidget(
    record: StickerRecord,
    isSegmenting: Boolean,
    onPickPhoto: (String, android.net.Uri) -> Unit,
    onToggleCutout: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) onPickPhoto(record.id, uri)
    }

    val activePath = if (record.useCutout && !record.cutoutPhotoPath.isNullOrBlank()) {
        record.cutoutPhotoPath
    } else {
        record.photoPath
    }

    val bitmap = remember(activePath) {
        if (!activePath.isNullOrBlank() && File(activePath).exists()) {
            runCatching { BitmapFactory.decodeFile(activePath)?.asImageBitmap() }.getOrNull()
        } else null
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                if (record.useCutout && record.cutoutPhotoPath != null) {
                    Brush.linearGradient(
                        listOf(Color(0xFF28263D), Color(0xFF1C1B2C))
                    )
                } else {
                    Brush.linearGradient(
                        listOf(Color(0xFF1E1D31), Color(0xFF171626))
                    )
                }
            )
            .clickable {
                picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            }
            .testTag("photo_cutout_sticker")
    ) {
        when {
            isSegmenting -> {
                Column(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(28.dp), strokeWidth = 3.dp)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Removing bg...",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White
                    )
                }
            }
            bitmap != null -> {
                Image(
                    bitmap = bitmap,
                    contentDescription = "Photo sticker",
                    contentScale = if (record.useCutout && record.cutoutPhotoPath != null) {
                        ContentScale.Fit
                    } else {
                        ContentScale.Crop
                    },
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(if (record.useCutout && record.cutoutPhotoPath != null) 8.dp else 0.dp)
                )
                if (record.cutoutPhotoPath != null) {
                    Surface(
                        onClick = { onToggleCutout(record.id) },
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.58f),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp)
                            .minimumInteractiveComponentSize()
                            .size(30.dp)
                            .testTag("toggle_cutout_btn")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.ContentCut,
                                contentDescription = "Toggle background cutout",
                                tint = if (record.useCutout) Color(0xFF64FFDA) else Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
            else -> {
                Column(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PhotoLibrary,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(30.dp)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Tap for Photo",
                        style = MaterialTheme.typography.titleSmall,
                        color = Color.White
                    )
                    Text(
                        text = "ML Kit cutout",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.65f)
                    )
                }
            }
        }
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun VoiceStickerWidget(
    record: StickerRecord,
    onVoiceSaved: (String, String?, Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var isRecording by remember { mutableStateOf(false) }
    var isPlaying by remember { mutableStateOf(false) }
    var elapsedMs by remember { mutableLongStateOf(0L) }
    var recorder by remember { mutableStateOf<MediaRecorder?>(null) }
    var player by remember { mutableStateOf<MediaPlayer?>(null) }
    var activeFile by remember { mutableStateOf<File?>(null) }

    val startRecordingAction: () -> Unit = {
        runCatching {
            player?.release()
            player = null
            isPlaying = false
            val outFile = File(context.filesDir, "voice_${record.id}.m4a")
            val mr = MediaRecorder(context).apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setOutputFile(outFile.absolutePath)
                prepare()
                start()
            }
            activeFile = outFile
            recorder = mr
            elapsedMs = 0L
            isRecording = true
        }
    }

    val stopRecordingAction: () -> Unit = {
        val dur = elapsedMs
        val out = activeFile
        runCatching {
            recorder?.stop()
            recorder?.release()
        }
        recorder = null
        isRecording = false
        if (out != null && out.exists()) {
            onVoiceSaved(record.id, out.absolutePath, dur)
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) startRecordingAction()
    }

    LaunchedEffect(isRecording) {
        while (isRecording) {
            delay(100L)
            elapsedMs += 100L
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            runCatching { recorder?.release() }
            runCatching { player?.release() }
        }
    }

    val hasAudio = !record.voicePath.isNullOrBlank() && File(record.voicePath).exists()
    val durationSec = ((if (isRecording) elapsedMs else record.voiceDurationMs) / 1000L)
    val timerLabel = String.format(Locale.getDefault(), "%02d:%02d", durationSec / 60, durationSec % 60)

    val bgBrush = when {
        isRecording -> Brush.linearGradient(listOf(Color(0xFFFF3D57), Color(0xFFC62828)))
        hasAudio -> Brush.linearGradient(listOf(Color(0xFF282043), Color(0xFF1A1630)))
        else -> Brush.linearGradient(listOf(Color(0xFF2A263C), Color(0xFF1E1A2D)))
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(bgBrush)
            .combinedClickable(
                onClick = {
                    if (isRecording) {
                        stopRecordingAction()
                    } else if (hasAudio) {
                        if (isPlaying) {
                            runCatching { player?.pause() }
                            isPlaying = false
                        } else {
                            runCatching {
                                player?.release()
                                player = MediaPlayer().apply {
                                    setDataSource(record.voicePath)
                                    setOnCompletionListener { isPlaying = false }
                                    prepare()
                                    start()
                                }
                                isPlaying = true
                            }
                        }
                    }
                },
                onDoubleClick = {
                    if (isRecording) {
                        stopRecordingAction()
                    } else {
                        val granted = ContextCompat.checkSelfPermission(
                            context, Manifest.permission.RECORD_AUDIO
                        ) == PackageManager.PERMISSION_GRANTED
                        if (granted) startRecordingAction()
                        else micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    }
                },
                onLongClick = {
                    if (isRecording) stopRecordingAction()
                    runCatching {
                        player?.release()
                        player = null
                        isPlaying = false
                        record.voicePath?.let { File(it).delete() }
                    }
                    onVoiceSaved(record.id, null, 0L)
                }
            )
            .padding(14.dp)
            .testTag("voice_sticker_widget")
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.2f)
                ) {
                    Icon(
                        imageVector = when {
                            isRecording -> Icons.Rounded.Stop
                            isPlaying -> Icons.Rounded.Pause
                            hasAudio -> Icons.Rounded.PlayArrow
                            else -> Icons.Rounded.Mic
                        },
                        contentDescription = "Voice memo control",
                        tint = Color.White,
                        modifier = Modifier
                            .padding(7.dp)
                            .size(18.dp)
                    )
                }
                Icon(
                    imageVector = Icons.Rounded.GraphicEq,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = if (isRecording || isPlaying) 1f else 0.45f),
                    modifier = Modifier.size(20.dp)
                )
            }
            Column {
                Text(
                    text = timerLabel,
                    style = MaterialTheme.typography.headlineSmall.copy(fontFamily = BricolageDisplay),
                    color = Color.White
                )
                Text(
                    text = when {
                        isRecording -> "Recording..."
                        hasAudio -> "Tap play · Hold del"
                        else -> "2× tap to record"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.78f),
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
fun NotificationsStickerWidget(
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val notifications by LiveSystemState.notifications.collectAsStateWithLifecycle()
    val hasAccess = remember { LiveSystemState.isNotificationAccessGranted(context) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(
                    colors = listOf(Color(0xFF132C2E), Color(0xFF141E2B))
                )
            )
            .clickable {
                if (!hasAccess) {
                    runCatching {
                        context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
                    }
                } else {
                    notifications.firstOrNull()?.contentIntent?.let { pi ->
                        runCatching { pi.send() }
                    }
                }
            }
            .padding(12.dp)
            .testTag("notifications_sticker_widget")
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.NotificationsActive,
                        contentDescription = null,
                        tint = Color(0xFF69F0AE),
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "ALERTS",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color(0xFF69F0AE)
                    )
                }
                if (notifications.isNotEmpty()) {
                    Surface(shape = CircleShape, color = Color(0xFF69F0AE)) {
                        Text(
                            text = "${notifications.size}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF002116),
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                        )
                    }
                }
            }

            if (!hasAccess) {
                Text(
                    text = "Tap to grant Notification Access (or use Root/Shizuku in Settings)",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White.copy(alpha = 0.82f),
                    maxLines = 3
                )
            } else if (notifications.isEmpty()) {
                Text(
                    text = "All caught up",
                    style = MaterialTheme.typography.titleSmall,
                    color = Color.White.copy(alpha = 0.72f)
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    notifications.take(2).forEach { item ->
                        Column {
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = item.text.ifBlank { item.appName },
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.65f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DailyResumeStickerWidget(
    aiConfig: AiConfig,
    isGenerating: Boolean,
    onRefreshResume: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val timeText = remember(aiConfig.lastResumeTimeMillis) {
        if (aiConfig.lastResumeTimeMillis > 0L) {
            SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(aiConfig.lastResumeTimeMillis))
        } else ""
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        Color(0xFF6A1B9A),
                        Color(0xFF3949AB),
                        Color(0xFF00897B)
                    )
                )
            )
            .clickable {
                if (aiConfig.apiKey.isBlank()) onOpenSettings() else onRefreshResume()
            }
            .padding(14.dp)
            .testTag("daily_resume_sticker_widget")
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = Color(0xFFFFE57F),
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "DAILY RESUME",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color.White.copy(alpha = 0.90f)
                    )
                }
                if (isGenerating) {
                    CircularProgressIndicator(
                        color = Color.White,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(16.dp)
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Refresh Daily Resume",
                        tint = Color.White.copy(alpha = 0.85f),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Text(
                text = when {
                    aiConfig.lastResumeText.isNotBlank() -> aiConfig.lastResumeText
                    aiConfig.apiKey.isBlank() -> "Tap to add API key (Groq, Grok, ChatGPT, Gemini)"
                    else -> "Tap to generate your personalized Daily Resume"
                },
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontFamily = BricolageDisplay,
                    lineHeight = 16.sp
                ),
                color = Color.White,
                maxLines = 4,
                overflow = TextOverflow.Ellipsis
            )

            Text(
                text = if (timeText.isNotBlank()) "${aiConfig.provider.displayName} · $timeText"
                else aiConfig.provider.displayName,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.72f),
                maxLines = 1
            )
        }
    }
}

@Composable
fun TutorialGlowStickerWidget(
    onOpenTutorial: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pulse = rememberInfiniteTransition(label = "tut_glow")
    val alpha by pulse.animateFloat(
        initialValue = 0.72f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
        label = "tut_alpha"
    )
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        Color(0xFF00E5FF).copy(alpha = alpha),
                        Color(0xFFAA00FF).copy(alpha = alpha),
                        Color(0xFFFF6E6E).copy(alpha = alpha)
                    )
                )
            )
            .clickable(onClick = onOpenTutorial)
            .padding(14.dp)
            .testTag("tutorial_glow_sticker"),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.TouchApp,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(24.dp)
            )
            Column {
                Text(
                    text = "Tutorial",
                    style = MaterialTheme.typography.headlineSmall.copy(fontFamily = BricolageDisplay),
                    color = Color.White
                )
                Text(
                    text = "Tap to open",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.88f)
                )
            }
        }
    }
}
