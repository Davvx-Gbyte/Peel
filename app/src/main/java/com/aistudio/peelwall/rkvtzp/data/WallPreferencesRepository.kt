package com.aistudio.peelwall.rkvtzp.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.aistudio.peelwall.rkvtzp.services.AiConfig
import com.aistudio.peelwall.rkvtzp.services.AiProvider
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.wallDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "peelwall_settings"
)

class WallPreferencesRepository(private val context: Context) {

    private object Keys {
        val ORIGIN_X = floatPreferencesKey("ripple_origin_x")
        val ORIGIN_Y = floatPreferencesKey("ripple_origin_y")
        val RADIUS = floatPreferencesKey("ripple_radius")
        val HEIGHT = floatPreferencesKey("ripple_height")
        val CHROMATIC = floatPreferencesKey("ripple_chromatic")
        val GLOW = floatPreferencesKey("ripple_glow")
        val AUTO_PLAY = booleanPreferencesKey("ripple_auto_play")

        val BACKDROP_SOURCE = stringPreferencesKey("backdrop_source")
        val BACKDROP_PRESET = stringPreferencesKey("backdrop_preset")
        val BACKDROP_IMAGE_PATH = stringPreferencesKey("backdrop_image_path")
        val BACKDROP_BLUR_DP = floatPreferencesKey("backdrop_blur_dp")
        val HAS_SEEDED_WALL = booleanPreferencesKey("has_seeded_wall")
        val TUTORIAL_DISMISSED = booleanPreferencesKey("tutorial_dismissed")
        val TUTORIAL_SEEDED_V2 = booleanPreferencesKey("tutorial_seeded_v2")

        // AI & Daily Resume Preferences
        val AI_PROVIDER = stringPreferencesKey("ai_provider")
        val AI_API_KEY = stringPreferencesKey("ai_api_key")
        val AI_BASE_URL = stringPreferencesKey("ai_base_url")
        val AI_MODEL = stringPreferencesKey("ai_model")
        val AI_USER_NAME = stringPreferencesKey("ai_user_name")
        val AI_USER_ROLE = stringPreferencesKey("ai_user_role")
        val AI_USER_INTERESTS = stringPreferencesKey("ai_user_interests")
        val AI_TONE = stringPreferencesKey("ai_tone")
        val AI_CUSTOM_PROMPT = stringPreferencesKey("ai_custom_prompt")
        val AI_SCHED_ENABLED = booleanPreferencesKey("ai_sched_enabled")
        val AI_SCHED_HOUR = intPreferencesKey("ai_sched_hour")
        val AI_SCHED_MINUTE = intPreferencesKey("ai_sched_minute")
        val AI_LAST_RESUME = stringPreferencesKey("ai_last_resume")
        val AI_LAST_RESUME_TIME = longPreferencesKey("ai_last_resume_time")
    }

    val rippleConfig: Flow<RippleConfig> = context.wallDataStore.data.map { prefs ->
        RippleConfig(
            originX = (prefs[Keys.ORIGIN_X] ?: 0.5f).coerceIn(0.05f, 0.95f),
            originY = (prefs[Keys.ORIGIN_Y] ?: 0.46f).coerceIn(0.05f, 0.95f),
            radius = (prefs[Keys.RADIUS] ?: 0.88f).coerceIn(0.35f, 1.35f),
            height = (prefs[Keys.HEIGHT] ?: 0.65f).coerceIn(0.15f, 1.0f),
            chromaticAberration = (prefs[Keys.CHROMATIC] ?: 0.72f).coerceIn(0.0f, 1.0f),
            glowIntensity = (prefs[Keys.GLOW] ?: 0.82f).coerceIn(0.0f, 1.0f),
            autoPlayOnOpen = prefs[Keys.AUTO_PLAY] ?: true
        )
    }

    val backdropConfig: Flow<BackdropConfig> = context.wallDataStore.data.map { prefs ->
        val srcName = prefs[Keys.BACKDROP_SOURCE] ?: BackdropSource.PRESET.name
        val source = runCatching { BackdropSource.valueOf(srcName) }.getOrDefault(BackdropSource.PRESET)
        val preset = WallPreset.fromId(prefs[Keys.BACKDROP_PRESET] ?: WallPreset.AURORA.id)
        BackdropConfig(
            source = source,
            preset = preset,
            localImagePath = prefs[Keys.BACKDROP_IMAGE_PATH],
            blurRadiusDp = (prefs[Keys.BACKDROP_BLUR_DP] ?: 24f).coerceIn(0f, 48f)
        )
    }

    val aiConfig: Flow<AiConfig> = context.wallDataStore.data.map { prefs ->
        AiConfig(
            provider = AiProvider.fromName(prefs[Keys.AI_PROVIDER] ?: AiProvider.GROQ.name),
            apiKey = prefs[Keys.AI_API_KEY].orEmpty(),
            customBaseUrl = prefs[Keys.AI_BASE_URL].orEmpty(),
            model = prefs[Keys.AI_MODEL].orEmpty(),
            userName = prefs[Keys.AI_USER_NAME].orEmpty(),
            userRole = prefs[Keys.AI_USER_ROLE].orEmpty(),
            userInterests = prefs[Keys.AI_USER_INTERESTS].orEmpty(),
            preferredTone = prefs[Keys.AI_TONE] ?: "Warm & energetic",
            customPrompt = prefs[Keys.AI_CUSTOM_PROMPT]
                ?: "Write a crisp 2-3 sentence Daily Resume briefing tailored to me with one actionable spark for today.",
            scheduleEnabled = prefs[Keys.AI_SCHED_ENABLED] ?: false,
            scheduleHour = (prefs[Keys.AI_SCHED_HOUR] ?: 8).coerceIn(0, 23),
            scheduleMinute = (prefs[Keys.AI_SCHED_MINUTE] ?: 30).coerceIn(0, 59),
            lastResumeText = prefs[Keys.AI_LAST_RESUME].orEmpty(),
            lastResumeTimeMillis = prefs[Keys.AI_LAST_RESUME_TIME] ?: 0L
        )
    }

    val hasSeededWall: Flow<Boolean> = context.wallDataStore.data.map { it[Keys.HAS_SEEDED_WALL] ?: false }
    val tutorialDismissed: Flow<Boolean> = context.wallDataStore.data.map { it[Keys.TUTORIAL_DISMISSED] ?: false }
    val tutorialSeededV2: Flow<Boolean> = context.wallDataStore.data.map { it[Keys.TUTORIAL_SEEDED_V2] ?: false }

    suspend fun markSeeded() {
        context.wallDataStore.edit { it[Keys.HAS_SEEDED_WALL] = true }
    }

    suspend fun markTutorialSeededV2() {
        context.wallDataStore.edit { it[Keys.TUTORIAL_SEEDED_V2] = true }
    }

    suspend fun markTutorialDismissed() {
        context.wallDataStore.edit { it[Keys.TUTORIAL_DISMISSED] = true }
    }

    suspend fun saveRippleConfig(config: RippleConfig) {
        context.wallDataStore.edit { prefs ->
            prefs[Keys.ORIGIN_X] = config.originX.coerceIn(0.05f, 0.95f)
            prefs[Keys.ORIGIN_Y] = config.originY.coerceIn(0.05f, 0.95f)
            prefs[Keys.RADIUS] = config.radius.coerceIn(0.35f, 1.35f)
            prefs[Keys.HEIGHT] = config.height.coerceIn(0.15f, 1.0f)
            prefs[Keys.CHROMATIC] = config.chromaticAberration.coerceIn(0.0f, 1.0f)
            prefs[Keys.GLOW] = config.glowIntensity.coerceIn(0.0f, 1.0f)
            prefs[Keys.AUTO_PLAY] = config.autoPlayOnOpen
        }
    }

    suspend fun saveBackdropPreset(preset: WallPreset) {
        context.wallDataStore.edit { prefs ->
            prefs[Keys.BACKDROP_SOURCE] = BackdropSource.PRESET.name
            prefs[Keys.BACKDROP_PRESET] = preset.id
        }
    }

    suspend fun saveBackdropPhoto(localPath: String) {
        context.wallDataStore.edit { prefs ->
            prefs[Keys.BACKDROP_SOURCE] = BackdropSource.PHOTO_FILE.name
            prefs[Keys.BACKDROP_IMAGE_PATH] = localPath
        }
    }

    suspend fun saveBlurRadius(blurRadiusDp: Float) {
        context.wallDataStore.edit { prefs ->
            prefs[Keys.BACKDROP_BLUR_DP] = blurRadiusDp.coerceIn(0f, 48f)
        }
    }

    suspend fun saveAiConfig(config: AiConfig) {
        context.wallDataStore.edit { prefs ->
            prefs[Keys.AI_PROVIDER] = config.provider.name
            prefs[Keys.AI_API_KEY] = config.apiKey
            prefs[Keys.AI_BASE_URL] = config.customBaseUrl
            prefs[Keys.AI_MODEL] = config.model
            prefs[Keys.AI_USER_NAME] = config.userName
            prefs[Keys.AI_USER_ROLE] = config.userRole
            prefs[Keys.AI_USER_INTERESTS] = config.userInterests
            prefs[Keys.AI_TONE] = config.preferredTone
            prefs[Keys.AI_CUSTOM_PROMPT] = config.customPrompt
            prefs[Keys.AI_SCHED_ENABLED] = config.scheduleEnabled
            prefs[Keys.AI_SCHED_HOUR] = config.scheduleHour.coerceIn(0, 23)
            prefs[Keys.AI_SCHED_MINUTE] = config.scheduleMinute.coerceIn(0, 59)
        }
    }

    suspend fun saveLastResume(text: String, timeMillis: Long) {
        context.wallDataStore.edit { prefs ->
            prefs[Keys.AI_LAST_RESUME] = text
            prefs[Keys.AI_LAST_RESUME_TIME] = timeMillis
        }
    }
}
