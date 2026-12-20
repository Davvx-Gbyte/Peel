package com.aistudio.peelwall.rkvtzp.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.util.UUID
import kotlin.random.Random

class StickerRepository(
    private val dao: StickerDao,
    private val prefs: WallPreferencesRepository
) {
    val stacksFlow: Flow<List<StickerStack>> = dao.observeAll().map { records ->
        records.groupBy { it.stackId }
            .map { (stackId, list) ->
                StickerStack(
                    stackId = stackId,
                    cards = list.sortedBy { it.stackOrder }
                )
            }
            .sortedBy { it.zIndex }
    }

    suspend fun seedDefaultStickersIfFirstLaunch() {
        dao.replaceLegacyDefaultNote("Iced matcha · 4pm")
        val alreadySeeded = prefs.hasSeededWall.first()
        val tutorialDismissed = prefs.tutorialDismissed.first()
        val tutorialSeeded = prefs.tutorialSeededV2.first()

        if (!alreadySeeded && dao.count() == 0) {
            val now = System.currentTimeMillis()
            val initialStickers = listOf(
                StickerRecord(
                    id = "seed_clock",
                    stackId = "seed_clock",
                    stackOrder = 0,
                    kind = StickerKind.BUILTIN.name,
                    builtinType = BuiltinWidgetType.CLOCK.name,
                    xFraction = 0.28f,
                    yFraction = 0.23f,
                    widthDp = 172,
                    heightDp = 148,
                    rotationDeg = -4.2f,
                    zIndex = 1,
                    createdAt = now
                ),
                StickerRecord(
                    id = "seed_polaroid",
                    stackId = "seed_polaroid",
                    stackOrder = 0,
                    kind = StickerKind.BUILTIN.name,
                    builtinType = BuiltinWidgetType.POLAROID.name,
                    xFraction = 0.73f,
                    yFraction = 0.26f,
                    widthDp = 156,
                    heightDp = 178,
                    rotationDeg = 5.4f,
                    zIndex = 2,
                    createdAt = now + 10
                ),
                // Pre-built 2-card media stack (Vinyl + Weather)
                StickerRecord(
                    id = "seed_vinyl",
                    stackId = "seed_stack_media",
                    stackOrder = 0,
                    kind = StickerKind.BUILTIN.name,
                    builtinType = BuiltinWidgetType.VINYL.name,
                    xFraction = 0.28f,
                    yFraction = 0.52f,
                    widthDp = 178,
                    heightDp = 144,
                    rotationDeg = -2.4f,
                    zIndex = 4,
                    createdAt = now + 20
                ),
                StickerRecord(
                    id = "seed_weather",
                    stackId = "seed_stack_media",
                    stackOrder = 1,
                    kind = StickerKind.BUILTIN.name,
                    builtinType = BuiltinWidgetType.WEATHER.name,
                    xFraction = 0.28f,
                    yFraction = 0.52f,
                    widthDp = 178,
                    heightDp = 144,
                    rotationDeg = 4.6f,
                    zIndex = 3,
                    createdAt = now + 25
                ),
                StickerRecord(
                    id = "seed_battery",
                    stackId = "seed_battery",
                    stackOrder = 0,
                    kind = StickerKind.BUILTIN.name,
                    builtinType = BuiltinWidgetType.BATTERY.name,
                    xFraction = 0.77f,
                    yFraction = 0.55f,
                    widthDp = 138,
                    heightDp = 138,
                    rotationDeg = 3.5f,
                    zIndex = 5,
                    createdAt = now + 30
                ),
                StickerRecord(
                    id = "seed_note",
                    stackId = "seed_note",
                    stackOrder = 0,
                    kind = StickerKind.BUILTIN.name,
                    builtinType = BuiltinWidgetType.NOTE.name,
                    xFraction = 0.50f,
                    yFraction = 0.75f,
                    widthDp = 188,
                    heightDp = 122,
                    rotationDeg = -1.8f,
                    zIndex = 6,
                    noteText = "Iced matcha · 4pm\nhttps://github.com",
                    createdAt = now + 40
                )
            )
            dao.insertAll(initialStickers)
            prefs.markSeeded()
        }

        // Seed the glowing TUTORIAL sticker once on first launch (disappears after clicking!)
        if (!tutorialDismissed && !tutorialSeeded) {
            val nextZ = (dao.maxZIndex() ?: 0) + 1
            dao.insert(
                StickerRecord(
                    id = "seed_tutorial_glow",
                    stackId = "seed_tutorial_glow",
                    stackOrder = 0,
                    kind = StickerKind.BUILTIN.name,
                    builtinType = BuiltinWidgetType.TUTORIAL.name,
                    xFraction = 0.50f,
                    yFraction = 0.39f,
                    widthDp = 178,
                    heightDp = 98,
                    rotationDeg = -3.0f,
                    zIndex = nextZ,
                    showPeelHint = false
                )
            )
            prefs.markTutorialSeededV2()
        }
    }

    suspend fun dismissTutorialSticker() {
        prefs.markTutorialDismissed()
        dao.deleteById("seed_tutorial_glow")
    }

    suspend fun addBuiltinSticker(
        type: BuiltinWidgetType,
        xFraction: Float,
        yFraction: Float,
        rotationDeg: Float? = null,
        photoPath: String? = null,
        cutoutPhotoPath: String? = null
    ): StickerRecord {
        val nextZ = (dao.maxZIndex() ?: 0) + 1
        val tilt = rotationDeg ?: (Random.nextFloat() * 10f - 5f)
        val record = StickerRecord(
            kind = StickerKind.BUILTIN.name,
            builtinType = type.name,
            xFraction = xFraction.coerceIn(0.14f, 0.86f),
            yFraction = yFraction.coerceIn(0.14f, 0.82f),
            widthDp = type.defaultWidthDp,
            heightDp = type.defaultHeightDp,
            rotationDeg = tilt,
            zIndex = nextZ,
            accentSeed = nextZ,
            photoPath = photoPath,
            cutoutPhotoPath = cutoutPhotoPath,
            useCutout = cutoutPhotoPath != null,
            showPeelHint = true
        )
        dao.insert(record)
        return record
    }

    suspend fun addAppShortcutSticker(
        packageName: String,
        label: String
    ): StickerRecord {
        val nextZ = (dao.maxZIndex() ?: 0) + 1
        val record = StickerRecord(
            kind = StickerKind.APP_SHORTCUT.name,
            builtinType = BuiltinWidgetType.NOTE.name,
            appPackage = packageName,
            widgetLabel = label,
            xFraction = (0.28f + Random.nextFloat() * 0.44f),
            yFraction = (0.26f + Random.nextFloat() * 0.42f),
            widthDp = 104,
            heightDp = 112,
            rotationDeg = (Random.nextFloat() * 8f - 4f),
            zIndex = nextZ,
            accentSeed = nextZ,
            showPeelHint = true
        )
        dao.insert(record)
        return record
    }

    suspend fun addAppWidgetSticker(
        appWidgetId: Int,
        label: String,
        minWidthDp: Int,
        minHeightDp: Int,
        xFraction: Float = 0.5f,
        yFraction: Float = 0.45f
    ): StickerRecord {
        val nextZ = (dao.maxZIndex() ?: 0) + 1
        val record = StickerRecord(
            kind = StickerKind.APP_WIDGET.name,
            builtinType = BuiltinWidgetType.NOTE.name,
            appWidgetId = appWidgetId,
            widgetLabel = label,
            xFraction = xFraction.coerceIn(0.18f, 0.82f),
            yFraction = yFraction.coerceIn(0.18f, 0.78f),
            widthDp = minWidthDp.coerceIn(150, 290),
            heightDp = minHeightDp.coerceIn(110, 240),
            rotationDeg = (Random.nextFloat() * 6f - 3f),
            zIndex = nextZ,
            accentSeed = nextZ,
            showPeelHint = true
        )
        dao.insert(record)
        return record
    }

    suspend fun pasteStickerCopy(template: StickerRecord): StickerRecord {
        val nextZ = (dao.maxZIndex() ?: 0) + 1
        val newId = UUID.randomUUID().toString()
        val copy = template.copy(
            id = newId,
            stackId = newId,
            stackOrder = 0,
            appWidgetId = null, // avoid duplicating bound OS widget IDs
            xFraction = (template.xFraction + 0.08f).coerceIn(0.14f, 0.86f),
            yFraction = (template.yFraction + 0.06f).coerceIn(0.14f, 0.82f),
            rotationDeg = template.rotationDeg + 3.5f,
            zIndex = nextZ,
            createdAt = System.currentTimeMillis()
        )
        dao.insert(copy)
        return copy
    }

    suspend fun updateStackTransform(stackId: String, scale: Float, rotationDeg: Float) {
        val cards = dao.getStackCards(stackId)
        if (cards.isEmpty()) return
        val clampedScale = scale.coerceIn(0.60f, 2.0f)
        dao.updateAll(cards.map { it.copy(scale = clampedScale, rotationDeg = rotationDeg) })
    }

    suspend fun bringStackToFront(stackId: String) {
        val cards = dao.getStackCards(stackId)
        if (cards.isEmpty()) return
        val nextZ = (dao.maxZIndex() ?: 0) + 1
        dao.updateAll(cards.map { it.copy(zIndex = nextZ) })
    }

    suspend fun moveStack(stackId: String, xFraction: Float, yFraction: Float) {
        val cards = dao.getStackCards(stackId)
        if (cards.isEmpty()) return
        val clampedX = xFraction.coerceIn(0.12f, 0.88f)
        val clampedY = yFraction.coerceIn(0.12f, 0.84f)
        val nextZ = (dao.maxZIndex() ?: 0) + 1
        dao.updateAll(cards.map { it.copy(xFraction = clampedX, yFraction = clampedY, zIndex = nextZ) })
    }

    suspend fun mergeIntoStack(sourceStackId: String, targetStackId: String): Boolean {
        if (sourceStackId == targetStackId) return false
        val sourceCards = dao.getStackCards(sourceStackId)
        val targetCards = dao.getStackCards(targetStackId)
        if (sourceCards.isEmpty() || targetCards.isEmpty()) return false
        if (sourceCards.size + targetCards.size > 5) return false

        val anchor = targetCards.first()
        val nextZ = (dao.maxZIndex() ?: 0) + 1
        val merged = (sourceCards + targetCards).mapIndexed { index, card ->
            card.copy(
                stackId = targetStackId,
                stackOrder = index,
                xFraction = anchor.xFraction,
                yFraction = anchor.yFraction,
                zIndex = nextZ
            )
        }
        dao.updateAll(merged)
        return true
    }

    suspend fun cycleStackForward(stackId: String) {
        val cards = dao.getStackCards(stackId)
        if (cards.size <= 1) return
        val rotated = cards.drop(1) + cards.first()
        val nextZ = (dao.maxZIndex() ?: 0) + 1
        dao.updateAll(rotated.mapIndexed { idx, card -> card.copy(stackOrder = idx, zIndex = nextZ) })
    }

    suspend fun cycleStackBackward(stackId: String) {
        val cards = dao.getStackCards(stackId)
        if (cards.size <= 1) return
        val rotated = listOf(cards.last()) + cards.dropLast(1)
        val nextZ = (dao.maxZIndex() ?: 0) + 1
        dao.updateAll(rotated.mapIndexed { idx, card -> card.copy(stackOrder = idx, zIndex = nextZ) })
    }

    suspend fun unstackTopCard(stackId: String) {
        val cards = dao.getStackCards(stackId)
        if (cards.size <= 1) return
        val top = cards.first()
        val rest = cards.drop(1)
        val nextZ = (dao.maxZIndex() ?: 0) + 1
        val updatedTop = top.copy(
            stackId = top.id,
            stackOrder = 0,
            xFraction = (top.xFraction + 0.14f).coerceIn(0.16f, 0.84f),
            yFraction = (top.yFraction - 0.08f).coerceIn(0.14f, 0.80f),
            zIndex = nextZ
        )
        val updatedRest = rest.mapIndexed { idx, card -> card.copy(stackOrder = idx) }
        dao.updateAll(listOf(updatedTop) + updatedRest)
    }

    suspend fun removeSticker(id: String): StickerRecord? {
        val existing = dao.getById(id) ?: return null
        dao.deleteById(id)
        val remaining = dao.getStackCards(existing.stackId)
        if (remaining.isNotEmpty()) {
            dao.updateAll(remaining.mapIndexed { idx, card -> card.copy(stackOrder = idx) })
        }
        return existing
    }

    suspend fun restoreSticker(record: StickerRecord) {
        val nextZ = (dao.maxZIndex() ?: 0) + 1
        dao.insert(record.copy(zIndex = nextZ))
    }

    suspend fun updateNoteText(id: String, text: String) {
        val existing = dao.getById(id) ?: return
        dao.update(existing.copy(noteText = text.trim().ifEmpty { "Sticker note" }))
    }

    suspend fun updatePhotoCutout(id: String, originalPath: String, cutoutPath: String?) {
        val existing = dao.getById(id) ?: return
        dao.update(
            existing.copy(
                photoPath = originalPath,
                cutoutPhotoPath = cutoutPath,
                useCutout = cutoutPath != null
            )
        )
    }

    suspend fun togglePhotoCutoutMode(id: String) {
        val existing = dao.getById(id) ?: return
        if (existing.cutoutPhotoPath == null) return
        dao.update(existing.copy(useCutout = !existing.useCutout))
    }

    suspend fun updateVoiceRecording(id: String, voicePath: String?, durationMs: Long) {
        val existing = dao.getById(id) ?: return
        dao.update(existing.copy(voicePath = voicePath, voiceDurationMs = durationMs))
    }

    suspend fun cycleWeather(id: String) {
        val existing = dao.getById(id) ?: return
        dao.update(existing.copy(weatherIndex = (existing.weatherIndex + 1) % 4))
    }

    suspend fun cycleTrack(id: String) {
        val existing = dao.getById(id) ?: return
        dao.update(existing.copy(trackIndex = (existing.trackIndex + 1) % 4))
    }
}
