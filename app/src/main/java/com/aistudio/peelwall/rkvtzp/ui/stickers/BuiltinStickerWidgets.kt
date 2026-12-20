package com.aistudio.peelwall.rkvtzp.ui.stickers

import android.content.Intent
import android.content.IntentFilter
import android.net.Uri
import android.os.BatteryManager
import android.util.Patterns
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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aistudio.peelwall.rkvtzp.R
import com.aistudio.peelwall.rkvtzp.data.BuiltinWidgetType
import com.aistudio.peelwall.rkvtzp.data.StickerRecord
import com.aistudio.peelwall.rkvtzp.services.AiConfig
import com.aistudio.peelwall.rkvtzp.services.LiveSystemState
import com.aistudio.peelwall.rkvtzp.ui.theme.BricolageDisplay
import com.aistudio.peelwall.rkvtzp.ui.theme.ClockIndigo
import com.aistudio.peelwall.rkvtzp.ui.theme.FocusLime
import com.aistudio.peelwall.rkvtzp.ui.theme.FocusLimeInk
import com.aistudio.peelwall.rkvtzp.ui.theme.NoteYellow
import com.aistudio.peelwall.rkvtzp.ui.theme.NoteYellowInk
import com.aistudio.peelwall.rkvtzp.ui.theme.SkyInk
import com.aistudio.peelwall.rkvtzp.ui.theme.SkyTint
import com.aistudio.peelwall.rkvtzp.ui.theme.VinylBlack
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun BuiltinStickerContent(
    record: StickerRecord,
    aiConfig: AiConfig,
    isGeneratingResume: Boolean,
    isSegmentingPhoto: Boolean,
    onEditNote: () -> Unit,
    onCycleWeather: () -> Unit,
    onCycleTrack: () -> Unit,
    onPickStickerPhoto: (String, Uri) -> Unit,
    onTogglePhotoCutout: (String) -> Unit,
    onVoiceSaved: (String, String?, Long) -> Unit,
    onRefreshResume: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenTutorial: () -> Unit,
    modifier: Modifier = Modifier
) {
    when (record.widgetType) {
        BuiltinWidgetType.CLOCK -> ClockStickerWidget(modifier)
        BuiltinWidgetType.WEATHER -> WeatherStickerWidget(record.weatherIndex, onCycleWeather, modifier)
        BuiltinWidgetType.VINYL -> VinylStickerWidget(record.trackIndex, onCycleTrack, modifier)
        BuiltinWidgetType.CD -> CdStickerWidget(modifier)
        BuiltinWidgetType.NOTE -> NoteStickerWidget(record.noteText, onEditNote, modifier)
        BuiltinWidgetType.BATTERY -> BatteryStickerWidget(modifier)
        BuiltinWidgetType.POLAROID -> PolaroidStickerWidget(modifier)
        BuiltinWidgetType.PHOTO_CUTOUT -> PhotoCutoutStickerWidget(
            record = record,
            isSegmenting = isSegmentingPhoto,
            onPickPhoto = onPickStickerPhoto,
            onToggleCutout = onTogglePhotoCutout,
            modifier = modifier
        )
        BuiltinWidgetType.FOCUS -> FocusStickerWidget(modifier)
        BuiltinWidgetType.VOICE -> VoiceStickerWidget(record, onVoiceSaved, modifier)
        BuiltinWidgetType.NOTIFICATIONS -> NotificationsStickerWidget(modifier)
        BuiltinWidgetType.DAILY_RESUME -> DailyResumeStickerWidget(
            aiConfig = aiConfig,
            isGenerating = isGeneratingResume,
            onRefreshResume = onRefreshResume,
            onOpenSettings = onOpenSettings,
            modifier = modifier
        )
        BuiltinWidgetType.TUTORIAL -> TutorialGlowStickerWidget(onOpenTutorial, modifier)
    }
}

@Composable
private fun ClockStickerWidget(modifier: Modifier = Modifier) {
    var nowMillis by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            nowMillis = System.currentTimeMillis()
            delay(1000L)
        }
    }
    val timeStr = remember(nowMillis / 1000L) {
        SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(nowMillis))
    }
    val dateStr = remember(nowMillis / 60000L) {
        SimpleDateFormat("EEE, MMM d", Locale.getDefault()).format(Date(nowMillis))
    }
    val seconds = remember(nowMillis / 1000L) { ((nowMillis / 1000L) % 60L).toFloat() }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.linearGradient(listOf(ClockIndigo, Color(0xFF392B68))))
            .padding(14.dp)
    ) {
        Canvas(
            modifier = Modifier
                .size(64.dp)
                .align(Alignment.TopEnd)
        ) {
            drawCircle(
                color = Color.White.copy(alpha = 0.08f),
                style = Stroke(width = 5.dp.toPx())
            )
            drawArc(
                color = Color(0xFF56F5D9),
                startAngle = -90f,
                sweepAngle = (seconds / 60f) * 360f,
                useCenter = false,
                style = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round)
            )
        }

        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = dateStr.uppercase(Locale.getDefault()),
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFF9DF7E6)
            )
            Text(
                text = timeStr,
                style = MaterialTheme.typography.displayMedium.copy(
                    fontFamily = BricolageDisplay,
                    fontSize = 40.sp,
                    letterSpacing = (-1.5).sp
                ),
                color = Color.White,
                maxLines = 1
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF56F5D9))
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Local Time",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.68f)
                )
            }
        }
    }
}

private data class WeatherMood(
    val temp: String,
    val condition: String,
    val bgTop: Color,
    val bgBottom: Color,
    val iconTint: Color
)

private val weatherMoods = listOf(
    WeatherMood("72°", "Sunburst", SkyTint, Color(0xFFA7DCFF), Color(0xFFFF9800)),
    WeatherMood("64°", "Mist Glow", Color(0xFFE7E2FF), Color(0xFFCBBFFF), Color(0xFF5E35B1)),
    WeatherMood("59°", "Soft Rain", Color(0xFFD2F5F0), Color(0xFF9EE4DB), Color(0xFF00796B)),
    WeatherMood("68°", "Breeze", Color(0xFFFFE6DA), Color(0xFFFFC5AF), Color(0xFFE64A19))
)

@Composable
private fun WeatherStickerWidget(
    weatherIndex: Int,
    onCycleWeather: () -> Unit,
    modifier: Modifier = Modifier
) {
    val mood = weatherMoods[weatherIndex.coerceIn(0, weatherMoods.lastIndex)]
    val icon = when (weatherIndex % 4) {
        0 -> Icons.Rounded.WbSunny
        1 -> Icons.Rounded.Cloud
        2 -> Icons.Rounded.WaterDrop
        else -> Icons.Rounded.Air
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(mood.bgTop, mood.bgBottom)))
            .clickable(onClick = onCycleWeather)
            .testTag("weather_sticker_widget")
            .padding(14.dp)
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
                    color = Color.White.copy(alpha = 0.72f)
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = stringResource(R.string.cd_cycle_weather),
                        tint = mood.iconTint,
                        modifier = Modifier
                            .padding(7.dp)
                            .size(22.dp)
                    )
                }
                Text(
                    text = "Tap",
                    style = MaterialTheme.typography.labelSmall,
                    color = SkyInk.copy(alpha = 0.55f)
                )
            }

            Column {
                Text(
                    text = mood.temp,
                    style = MaterialTheme.typography.displayMedium.copy(fontSize = 36.sp),
                    color = SkyInk
                )
                Text(
                    text = mood.condition,
                    style = MaterialTheme.typography.titleSmall,
                    color = SkyInk.copy(alpha = 0.82f)
                )
            }
        }
    }
}

private val vinylTracks = listOf(
    "Neon Drift" to "Lo-Fi Club",
    "Sunlit Tape" to "Daydream",
    "Velvet Sky" to "Momo",
    "Paper Moon" to "Kite"
)

@Composable
private fun VinylStickerWidget(
    trackIndex: Int,
    onCycleTrack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val liveMedia by LiveSystemState.media.collectAsStateWithLifecycle()
    var localPlaying by remember { mutableStateOf(true) }
    val fallbackTrack = vinylTracks[trackIndex.coerceIn(0, vinylTracks.lastIndex)]
    val title = if (liveMedia.hasLiveSession) liveMedia.title else fallbackTrack.first
    val artist = if (liveMedia.hasLiveSession) liveMedia.artist else fallbackTrack.second
    val isPlaying = if (liveMedia.hasLiveSession) liveMedia.isPlaying else localPlaying
    val coverBitmap = remember(liveMedia.albumArt) { liveMedia.albumArt?.asImageBitmap() }
    val bgTop = if (liveMedia.hasLiveSession) Color(liveMedia.primaryColor) else Color(0xFF1F1C2C)
    val labelAccent = if (liveMedia.hasLiveSession) Color(liveMedia.accentColor) else Color(0xFFFF7A66)

    val infinite = rememberInfiniteTransition(label = "vinyl_spin")
    val spin by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "vinyl_angle"
    )

    Row(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.linearGradient(listOf(bgTop, Color(0xFF171321))))
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Spinning Vinyl Disc adapting dynamically to live song cover art & color palette!
        Box(
            modifier = Modifier
                .size(72.dp)
                .rotate(if (isPlaying) spin else 0f),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawCircle(color = VinylBlack)
                drawCircle(
                    color = Color.White.copy(alpha = 0.09f),
                    radius = size.minDimension * 0.42f,
                    style = Stroke(width = 1.5.dp.toPx())
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.08f),
                    radius = size.minDimension * 0.32f,
                    style = Stroke(width = 1.2.dp.toPx())
                )
                drawArc(
                    color = Color.White.copy(alpha = 0.16f),
                    startAngle = -35f,
                    sweepAngle = 55f,
                    useCenter = true
                )
                drawCircle(color = labelAccent, radius = size.minDimension * 0.24f)
            }
            if (coverBitmap != null) {
                Image(
                    bitmap = coverBitmap,
                    contentDescription = title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                )
            }
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF14131D))
            )
        }

        Spacer(modifier = Modifier.width(10.dp))

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = artist,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.72f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    onClick = {
                        if (!LiveSystemState.togglePlayPause()) {
                            localPlaying = !localPlaying
                        }
                    },
                    shape = CircleShape,
                    color = labelAccent,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(34.dp)
                        .testTag("vinyl_play_toggle")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = stringResource(R.string.cd_play_pause),
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(2.dp))
                IconButton(
                    onClick = {
                        if (!LiveSystemState.skipNext()) {
                            onCycleTrack()
                        }
                    },
                    modifier = Modifier.testTag("vinyl_next_track")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SkipNext,
                        contentDescription = stringResource(R.string.cd_next_track),
                        tint = Color.White.copy(alpha = 0.88f),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun NoteStickerWidget(
    noteText: String,
    onEditNote: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val firstUrl = remember(noteText) {
        val matcher = Patterns.WEB_URL.matcher(noteText)
        if (matcher.find()) {
            val found = matcher.group().orEmpty()
            if (found.startsWith("http://") || found.startsWith("https://")) found else "https://$found"
        } else null
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.linearGradient(listOf(Color(0xFFFFEE9C), NoteYellow)))
            .clickable(onClick = onEditNote)
            .testTag("note_sticker_widget")
            .padding(horizontal = 14.dp, vertical = 10.dp)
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
                Text(
                    text = "NOTE",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = NoteYellowInk.copy(alpha = 0.55f)
                )
                Icon(
                    imageVector = Icons.Rounded.Edit,
                    contentDescription = stringResource(R.string.cd_edit_note),
                    tint = NoteYellowInk.copy(alpha = 0.55f),
                    modifier = Modifier.size(15.dp)
                )
            }
            Text(
                text = noteText,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontFamily = BricolageDisplay,
                    lineHeight = 17.sp
                ),
                color = NoteYellowInk,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(end = 14.dp)
            )
            if (firstUrl != null) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(NoteYellowInk.copy(alpha = 0.12f))
                        .clickable {
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(firstUrl)))
                            }
                        }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                        .testTag("note_open_link"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.OpenInBrowser,
                        contentDescription = "Open website link",
                        tint = Color(0xFF0B57D0),
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = firstUrl.removePrefix("https://").removePrefix("http://").take(18),
                        style = MaterialTheme.typography.labelSmall.copy(
                            textDecoration = TextDecoration.Underline
                        ),
                        color = Color(0xFF0B57D0),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            } else {
                Spacer(modifier = Modifier.height(2.dp))
            }
        }
    }
}

@Composable
private fun BatteryStickerWidget(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val batteryInfo = remember {
        val intent = runCatching {
            context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        }.getOrNull()
        val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
        val status = intent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val pct = if (level >= 0 && scale > 0) (level * 100f / scale).toInt().coerceIn(0, 100) else 86
        val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL
        pct to charging
    }
    val pct = batteryInfo.first
    val charging = batteryInfo.second
    val ringColor = when {
        charging -> Color(0xFF00E676)
        pct <= 20 -> Color(0xFFFF5252)
        else -> Color(0xFF38F2D0)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.radialGradient(listOf(Color(0xFF1A2838), Color(0xFF0F1824))))
            .padding(12.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(4.dp)) {
            val stroke = 10.dp.toPx()
            val inset = stroke / 2f
            val arcSize = Size(size.width - stroke, size.height - stroke)
            drawArc(
                color = Color.White.copy(alpha = 0.12f),
                startAngle = 135f,
                sweepAngle = 270f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
            drawArc(
                color = ringColor,
                startAngle = 135f,
                sweepAngle = 270f * (pct / 100f),
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = if (charging) Icons.Rounded.BatteryChargingFull else Icons.Rounded.BatteryStd,
                contentDescription = null,
                tint = ringColor,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = "$pct%",
                style = MaterialTheme.typography.headlineSmall.copy(fontFamily = BricolageDisplay),
                color = Color.White
            )
        }
    }
}

@Composable
private fun PolaroidStickerWidget(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFFFBF8F2))
            .padding(start = 8.dp, end = 8.dp, top = 8.dp, bottom = 10.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(10.dp))
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_polaroid_bloom),
                contentDescription = stringResource(R.string.cd_polaroid_photo),
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Morning Glow",
                style = MaterialTheme.typography.labelMedium.copy(
                    fontFamily = BricolageDisplay,
                    fontWeight = FontWeight.Medium
                ),
                color = Color(0xFF3E352F)
            )
            Icon(
                imageVector = Icons.Rounded.Bolt,
                contentDescription = null,
                tint = Color(0xFFE07A5F),
                modifier = Modifier.size(14.dp)
            )
        }
    }
}

@Composable
private fun FocusStickerWidget(modifier: Modifier = Modifier) {
    var secondsLeft by remember { mutableIntStateOf(25 * 60) }
    var running by remember { mutableStateOf(false) }

    LaunchedEffect(running) {
        while (running && secondsLeft > 0) {
            delay(1000L)
            secondsLeft -= 1
        }
        if (secondsLeft == 0) running = false
    }

    val formatted = String.format(Locale.getDefault(), "%02d:%02d", secondsLeft / 60, secondsLeft % 60)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.linearGradient(listOf(FocusLime, Color(0xFFC5F467))))
            .padding(14.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "FOCUS",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = FocusLimeInk.copy(alpha = 0.65f)
            )
            Text(
                text = formatted,
                style = MaterialTheme.typography.displayMedium.copy(fontSize = 32.sp),
                color = FocusLimeInk
            )
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Surface(
                    onClick = { running = !running },
                    shape = CircleShape,
                    color = FocusLimeInk,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(34.dp)
                        .testTag("focus_play_toggle")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (running) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = stringResource(R.string.cd_add_focus),
                            tint = FocusLime,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                Surface(
                    onClick = {
                        running = false
                        secondsLeft = 25 * 60
                    },
                    shape = CircleShape,
                    color = FocusLimeInk.copy(alpha = 0.14f),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(34.dp)
                        .testTag("focus_reset")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = null,
                            tint = FocusLimeInk,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}
