package com.example.ui.theme

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.drawable.BitmapDrawable
import android.util.LruCache
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.core.graphics.ColorUtils
import coil.Coil
import coil.request.ImageRequest
import coil.request.SuccessResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Immutable
data class ArtworkPaletteColors(
    val vibrant: Color,
    val dominant: Color,
    val deepBackdrop: Color,
    val surfaceTint: Color,
    val onAccent: Color
) {
    companion object {
        fun default(accent: Color = BitChordCrimson): ArtworkPaletteColors {
            val darkDom = Color(
                red = (accent.red * 0.36f).coerceIn(0.05f, 0.28f),
                green = (accent.green * 0.32f).coerceIn(0.04f, 0.24f),
                blue = (accent.blue * 0.38f).coerceIn(0.06f, 0.30f),
                alpha = 1f
            )
            val deep = Color(
                red = (accent.red * 0.14f).coerceIn(0.03f, 0.12f),
                green = (accent.green * 0.12f).coerceIn(0.03f, 0.10f),
                blue = (accent.blue * 0.16f).coerceIn(0.04f, 0.14f),
                alpha = 1f
            )
            return ArtworkPaletteColors(
                vibrant = accent,
                dominant = darkDom,
                deepBackdrop = deep,
                surfaceTint = accent.copy(alpha = 0.16f),
                onAccent = if (accent.luminance() > 0.52f) Color(0xFF111114) else Color.White
            )
        }
    }
}

private object ArtworkPaletteCache {
    private val cache = LruCache<String, ArtworkPaletteColors>(64)

    fun get(key: String): ArtworkPaletteColors? = cache.get(key)
    fun put(key: String, value: ArtworkPaletteColors) {
        cache.put(key, value)
    }
}

/**
 * Extracts vibrant and dominant swatches from the active track's artwork asynchronously on
 * [Dispatchers.Default] and smoothly animates color transitions across Now Playing & Mini-Player.
 */
@Composable
fun rememberArtworkPalette(
    artworkUri: String?,
    artworkResId: Int?,
    fallbackAccent: Color = BitChordCrimson
): ArtworkPaletteColors {
    val context = LocalContext.current
    val cacheKey = remember(artworkUri, artworkResId) {
        when {
            !artworkUri.isNullOrBlank() -> "uri:$artworkUri"
            artworkResId != null && artworkResId != 0 -> "res:$artworkResId"
            else -> ""
        }
    }

    var targetPalette by remember(fallbackAccent) {
        mutableStateOf(
            if (cacheKey.isNotEmpty()) {
                ArtworkPaletteCache.get(cacheKey) ?: ArtworkPaletteColors.default(fallbackAccent)
            } else {
                ArtworkPaletteColors.default(fallbackAccent)
            }
        )
    }

    LaunchedEffect(cacheKey, fallbackAccent) {
        if (cacheKey.isEmpty()) {
            targetPalette = ArtworkPaletteColors.default(fallbackAccent)
            return@LaunchedEffect
        }
        ArtworkPaletteCache.get(cacheKey)?.let { cached ->
            targetPalette = cached
            return@LaunchedEffect
        }
        val extracted = extractPaletteForArtwork(
            context = context,
            artworkUri = artworkUri,
            artworkResId = artworkResId,
            fallbackAccent = fallbackAccent
        )
        ArtworkPaletteCache.put(cacheKey, extracted)
        targetPalette = extracted
    }

    val animSpec = remember { tween<Color>(durationMillis = 450) }
    val vibrant by animateColorAsState(targetPalette.vibrant, animSpec, label = "palette_vibrant")
    val dominant by animateColorAsState(targetPalette.dominant, animSpec, label = "palette_dominant")
    val deepBackdrop by animateColorAsState(targetPalette.deepBackdrop, animSpec, label = "palette_deep")
    val surfaceTint by animateColorAsState(targetPalette.surfaceTint, animSpec, label = "palette_tint")
    val onAccent by animateColorAsState(targetPalette.onAccent, animSpec, label = "palette_on_accent")

    return ArtworkPaletteColors(
        vibrant = vibrant,
        dominant = dominant,
        deepBackdrop = deepBackdrop,
        surfaceTint = surfaceTint,
        onAccent = onAccent
    )
}

private suspend fun extractPaletteForArtwork(
    context: Context,
    artworkUri: String?,
    artworkResId: Int?,
    fallbackAccent: Color
): ArtworkPaletteColors = withContext(Dispatchers.Default) {
    val bitmap = loadTinyBitmap(context, artworkUri, artworkResId)
        ?: return@withContext ArtworkPaletteColors.default(fallbackAccent)

    try {
        computePaletteFromBitmap(bitmap, fallbackAccent)
    } catch (_: Throwable) {
        ArtworkPaletteColors.default(fallbackAccent)
    }
}

private suspend fun loadTinyBitmap(
    context: Context,
    artworkUri: String?,
    artworkResId: Int?
): Bitmap? {
    if (!artworkUri.isNullOrBlank()) {
        val request = ImageRequest.Builder(context)
            .data(artworkUri)
            .size(32, 32)
            .allowHardware(false)
            .build()
        val result = runCatching { Coil.imageLoader(context).execute(request) }.getOrNull()
        val drawable = (result as? SuccessResult)?.drawable
        if (drawable is BitmapDrawable && drawable.bitmap != null) {
            return drawable.bitmap
        }
    }
    if (artworkResId != null && artworkResId != 0) {
        val opts = BitmapFactory.Options().apply {
            inSampleSize = 8
            inPreferredConfig = Bitmap.Config.RGB_565
        }
        return runCatching {
            BitmapFactory.decodeResource(context.resources, artworkResId, opts)
        }.getOrNull()
    }
    return null
}

private fun computePaletteFromBitmap(
    source: Bitmap,
    fallbackAccent: Color
): ArtworkPaletteColors {
    val w = source.width.coerceAtLeast(1)
    val h = source.height.coerceAtLeast(1)
    val scaled = if (w > 28 || h > 28) {
        Bitmap.createScaledBitmap(source, 24, 24, true)
    } else {
        source
    }

    val pixels = IntArray(scaled.width * scaled.height)
    scaled.getPixels(pixels, 0, scaled.width, 0, 0, scaled.width, scaled.height)

    // Quantize into 12x12x12 color buckets to find dominant and vibrant swatches cleanly
    val bucketCounts = HashMap<Int, Int>(128)
    val bucketR = HashMap<Int, Long>(128)
    val bucketG = HashMap<Int, Long>(128)
    val bucketB = HashMap<Int, Long>(128)

    for (pixel in pixels) {
        val alpha = (pixel ushr 24) and 0xFF
        if (alpha < 128) continue
        val r = (pixel ushr 16) and 0xFF
        val g = (pixel ushr 8) and 0xFF
        val b = pixel and 0xFF
        val key = ((r shr 4) shl 8) or ((g shr 4) shl 4) or (b shr 4)
        bucketCounts[key] = (bucketCounts[key] ?: 0) + 1
        bucketR[key] = (bucketR[key] ?: 0L) + r
        bucketG[key] = (bucketG[key] ?: 0L) + g
        bucketB[key] = (bucketB[key] ?: 0L) + b
    }

    if (scaled !== source && !scaled.isRecycled) {
        scaled.recycle()
    }

    if (bucketCounts.isEmpty()) {
        return ArtworkPaletteColors.default(fallbackAccent)
    }

    var bestDominantColor = 0
    var bestDominantScore = -1f
    var bestVibrantColor = 0
    var bestVibrantScore = -1f
    val hsl = FloatArray(3)
    val totalPixels = pixels.size.coerceAtLeast(1).toFloat()

    for ((key, count) in bucketCounts) {
        val avgR = (bucketR[key]!! / count).toInt().coerceIn(0, 255)
        val avgG = (bucketG[key]!! / count).toInt().coerceIn(0, 255)
        val avgB = (bucketB[key]!! / count).toInt().coerceIn(0, 255)
        val argb = (0xFF shl 24) or (avgR shl 16) or (avgG shl 8) or avgB
        ColorUtils.colorToHSL(argb, hsl)
        val sat = hsl[1]
        val lum = hsl[2]
        val population = count / totalPixels

        // Dominant prefers high population without pure black/white extremes
        val lumPenalty = if (lum < 0.06f || lum > 0.94f) 0.25f else 1f
        val domScore = population * lumPenalty * (0.65f + sat * 0.55f)
        if (domScore > bestDominantScore) {
            bestDominantScore = domScore
            bestDominantColor = argb
        }

        // Vibrant favors rich mid-luminance saturated colors
        val lumFitness = 1f - kotlin.math.abs(lum - 0.52f) * 1.4f
        val vibScore = (sat * 1.6f) * lumFitness.coerceAtLeast(0.1f) * (0.35f + population * 2.2f)
        if (sat >= 0.22f && vibScore > bestVibrantScore) {
            bestVibrantScore = vibScore
            bestVibrantColor = argb
        }
    }

    val chosenVibrant = if (bestVibrantScore > 0f) {
        ColorUtils.colorToHSL(bestVibrantColor, hsl)
        hsl[1] = hsl[1].coerceIn(0.45f, 0.92f)
        hsl[2] = hsl[2].coerceIn(0.46f, 0.66f)
        Color(ColorUtils.HSLToColor(hsl))
    } else {
        fallbackAccent
    }

    val chosenDominant = if (bestDominantScore > 0f) {
        ColorUtils.colorToHSL(bestDominantColor, hsl)
        hsl[1] = hsl[1].coerceIn(0.24f, 0.72f)
        hsl[2] = hsl[2].coerceIn(0.14f, 0.28f)
        Color(ColorUtils.HSLToColor(hsl))
    } else {
        ArtworkPaletteColors.default(fallbackAccent).dominant
    }

    val deepBackdrop = if (bestDominantScore > 0f) {
        ColorUtils.colorToHSL(bestDominantColor, hsl)
        hsl[1] = hsl[1].coerceIn(0.18f, 0.58f)
        hsl[2] = hsl[2].coerceIn(0.05f, 0.11f)
        Color(ColorUtils.HSLToColor(hsl))
    } else {
        Color(0xFF0A0A0E)
    }

    val onAccent = if (chosenVibrant.luminance() > 0.52f) Color(0xFF101014) else Color.White

    return ArtworkPaletteColors(
        vibrant = chosenVibrant,
        dominant = chosenDominant,
        deepBackdrop = deepBackdrop,
        surfaceTint = chosenVibrant.copy(alpha = 0.18f),
        onAccent = onAccent
    )
}
