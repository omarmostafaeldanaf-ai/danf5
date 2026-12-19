package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Typeface
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import com.example.data.model.QuranFontWeight
import kotlin.math.ceil
import kotlin.math.roundToInt

/**
 * Software-rasterized QCF v2 glyph bitmap paired with its exact pixel dimensions.
 *
 * Rendering QCF v2 glyphs via a CPU software Canvas (Skia + FreeType with HINTING_OFF)
 * completely eliminates the hardware GPU path-tessellation bug on Samsung/Adreno/Mali GPUs
 * that turns complex overlapping KFGQPC contours into black blotches and horizontal spikes,
 * while preserving the exact same page layout, fonts, themes, and zoom behavior.
 */
internal data class RenderedQcfGlyph(
    val bitmap: ImageBitmap,
    val widthPx: Int,
    val heightPx: Int
)

internal object QcfGlyphBitmapCache {
    private const val MAX_CACHE_BYTES = 28 * 1024 * 1024 // 28 MB

    // Split بِسْمِ (\uFC41) and ٱللَّهِ (\uFC42) into separate drawTextRun calls so Android HarfBuzz
    // cannot apply p1.ttf's GPOS PairPos (gid 308 -> 309: -616 units) which jams بِسْمِ into ٱللَّهِ,
    // while keeping ٱلرَّحْمَٰنِ ٱلرَّحِيمِ (\uFC43\uFC44) joined so the sweeping tail flows naturally.
    private const val BASMALAH_BISM = "\uFC41"
    private const val BASMALAH_ALLAH = "\uFC42"
    private const val BASMALAH_RAHMAN_RAHIM = "\uFC43\uFC44"
    private const val BASMALAH_BISM_ALLAH_GAP_EM = 0.08f
    private const val BASMALAH_ALLAH_RAHMAN_GAP_EM = 0.02f

    private val cache = object : LruCache<String, RenderedQcfGlyph>(MAX_CACHE_BYTES) {
        override fun sizeOf(key: String, value: RenderedQcfGlyph): Int {
            return (value.widthPx * value.heightPx * 4).coerceAtLeast(1)
        }
    }

    private fun buildQcfPaint(
        typeface: Typeface,
        fontSizePx: Float,
        fontWeight: QuranFontWeight
    ): Paint {
        return Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = typeface
            this.textSize = fontSizePx
            this.color = AndroidColor.WHITE
            // Disable broken TrueType bytecode instructions (fpgm/prep/glyf hints) in QCF v2 TTFs.
            this.hinting = Paint.HINTING_OFF
            this.isLinearText = true
            // Use pure grayscale alpha coverage so ColorFilter.tint stays razor-clean on all themes.
            this.isSubpixelText = false
            // Never allow synthetic OS bolding on top of QCF v2 glyphs.
            this.isFakeBoldText = false
            this.textAlign = Paint.Align.LEFT
            if (fontWeight.strokeWidthRatio > 0f) {
                this.style = Paint.Style.FILL_AND_STROKE
                this.strokeWidth = fontSizePx * fontWeight.strokeWidthRatio
                this.strokeJoin = Paint.Join.ROUND
                this.strokeCap = Paint.Cap.ROUND
            } else {
                this.style = Paint.Style.FILL
            }
        }
    }

    private fun strokeMarginPx(fontSizePx: Float, fontWeight: QuranFontWeight): Int {
        if (fontWeight.strokeWidthRatio <= 0f) return 0
        return ceil(fontSizePx * fontWeight.strokeWidthRatio * 0.6f).toInt().coerceAtLeast(1)
    }

    private fun horizontalPadPx(fontSizePx: Float, fontWeight: QuranFontWeight): Int {
        return ceil(fontSizePx * 0.015f).toInt().coerceIn(1, 3) + strokeMarginPx(fontSizePx, fontWeight)
    }

    private fun verticalPadPx(fontSizePx: Float, fontWeight: QuranFontWeight): Int {
        return ceil(fontSizePx * 0.025f).toInt().coerceIn(1, 4) + strokeMarginPx(fontSizePx, fontWeight)
    }

    /**
     * Exact pixel width matching [renderToSoftwareBitmap] for a single glyph or joined run
     * (such as the connected Basmalah string).
     */
    fun measureQcfWordWidthPx(
        typeface: Typeface,
        text: String,
        fontSizePx: Float,
        fontWeight: QuranFontWeight = QuranFontWeight.NORMAL
    ): Float {
        if (text.isEmpty()) return 0f
        val sizePxInt = fontSizePx.roundToInt().coerceIn(8, 320)
        val scale = (fontSizePx / sizePxInt.toFloat()).coerceAtLeast(0.5f)
        val paint = buildQcfPaint(typeface, sizePxInt.toFloat(), fontWeight)
        val bounds = Rect()
        paint.getTextBounds(text, 0, text.length, bounds)
        val advance = paint.measureText(text)
        val padX = horizontalPadPx(sizePxInt.toFloat(), fontWeight)
        val drawLeft = minOf(0f, bounds.left.toFloat()) - padX
        val drawRight = maxOf(advance, bounds.right.toFloat()) + padX
        return ceil(drawRight - drawLeft).coerceIn(1f, 2048f) * scale
    }

    /**
     * Exact pixel width of a full Mushaf line using the identical Paint, getTextBounds,
     * and padding formula as [SoftwareQcfGlyphImage], preventing premature wraps across all 604 pages.
     */
    fun measureQcfLineWidthPx(
        typeface: Typeface,
        words: List<String>,
        fontSizePx: Float,
        gapPx: Float,
        fontWeight: QuranFontWeight = QuranFontWeight.NORMAL
    ): Float {
        if (words.isEmpty()) return 0f
        val sizePxInt = fontSizePx.roundToInt().coerceIn(8, 320)
        val scale = (fontSizePx / sizePxInt.toFloat()).coerceAtLeast(0.5f)
        val paint = buildQcfPaint(typeface, sizePxInt.toFloat(), fontWeight)
        val bounds = Rect()
        val padX = horizontalPadPx(sizePxInt.toFloat(), fontWeight)
        var total = 0f
        for (word in words) {
            if (word.isEmpty()) continue
            paint.getTextBounds(word, 0, word.length, bounds)
            val advance = paint.measureText(word)
            val drawLeft = minOf(0f, bounds.left.toFloat()) - padX
            val drawRight = maxOf(advance, bounds.right.toFloat()) + padX
            total += ceil(drawRight - drawLeft).coerceIn(1f, 2048f) * scale
        }
        if (words.size > 1) {
            total += (words.size - 1) * gapPx
        }
        return total
    }

    private data class BasmalahLayout(
        val xRahmanRahim: Float,
        val xAllah: Float,
        val xBism: Float,
        val drawLeft: Float,
        val drawTop: Float,
        val widthPx: Int,
        val heightPx: Int
    )

    private fun computeBasmalahLayout(
        paint: Paint,
        fontSizePx: Float,
        fontWeight: QuranFontWeight
    ): BasmalahLayout {
        val strokeMargin = strokeMarginPx(fontSizePx, fontWeight)
        val padX = horizontalPadPx(fontSizePx, fontWeight)
        val padY = verticalPadPx(fontSizePx, fontWeight)
        val fm = paint.fontMetrics

        val b3 = Rect()
        val b2 = Rect()
        val b1 = Rect()
        paint.getTextBounds(BASMALAH_RAHMAN_RAHIM, 0, BASMALAH_RAHMAN_RAHIM.length, b3)
        paint.getTextBounds(BASMALAH_ALLAH, 0, BASMALAH_ALLAH.length, b2)
        paint.getTextBounds(BASMALAH_BISM, 0, BASMALAH_BISM.length, b1)

        val adv3 = paint.measureText(BASMALAH_RAHMAN_RAHIM)
        val adv2 = paint.measureText(BASMALAH_ALLAH)
        val adv1 = paint.measureText(BASMALAH_BISM)

        val gapAllahRahman = fontSizePx * BASMALAH_ALLAH_RAHMAN_GAP_EM + strokeMargin
        val gapBismAllah = fontSizePx * BASMALAH_BISM_ALLAH_GAP_EM + strokeMargin * 2f

        val x3 = 0f
        val x2 = x3 + adv3 + gapAllahRahman
        val x1 = x2 + adv2 + gapBismAllah

        val minLeft = minOf(x3 + b3.left, x2 + b2.left, x1 + b1.left)
        val maxRight = maxOf(
            x3 + maxOf(adv3, b3.right.toFloat()),
            x2 + maxOf(adv2, b2.right.toFloat()),
            x1 + maxOf(adv1, b1.right.toFloat())
        )
        val drawLeft = minLeft - padX
        val drawRight = maxRight + padX

        val minTop = minOf(fm.top, fm.ascent, b3.top.toFloat(), b2.top.toFloat(), b1.top.toFloat())
        val maxBottom = maxOf(fm.bottom, fm.descent, b3.bottom.toFloat(), b2.bottom.toFloat(), b1.bottom.toFloat())
        val drawTop = minTop - padY
        val drawBottom = maxBottom + padY

        return BasmalahLayout(
            xRahmanRahim = x3,
            xAllah = x2,
            xBism = x1,
            drawLeft = drawLeft,
            drawTop = drawTop,
            widthPx = ceil(drawRight - drawLeft).toInt().coerceIn(1, 2048),
            heightPx = ceil(drawBottom - drawTop).toInt().coerceIn(1, 1024)
        )
    }

    fun measureBasmalahWidthPx(
        typeface: Typeface,
        fontSizePx: Float,
        fontWeight: QuranFontWeight = QuranFontWeight.NORMAL
    ): Float {
        val sizePxInt = fontSizePx.roundToInt().coerceIn(8, 320)
        val scale = (fontSizePx / sizePxInt.toFloat()).coerceAtLeast(0.5f)
        val paint = buildQcfPaint(typeface, sizePxInt.toFloat(), fontWeight)
        return computeBasmalahLayout(paint, sizePxInt.toFloat(), fontWeight).widthPx * scale
    }

    fun getOrRenderBasmalah(
        typeface: Typeface,
        fontSizePx: Float,
        fontWeight: QuranFontWeight = QuranFontWeight.NORMAL
    ): RenderedQcfGlyph? {
        val sizePxInt = fontSizePx.roundToInt().coerceIn(8, 320)
        val key = "basmalah_v2|$sizePxInt|${fontWeight.id}"
        cache.get(key)?.let { return it }

        val rendered = renderBasmalahToSoftwareBitmap(typeface, sizePxInt.toFloat(), fontWeight) ?: return null
        cache.put(key, rendered)
        return rendered
    }

    private fun renderBasmalahToSoftwareBitmap(
        typeface: Typeface,
        fontSizePx: Float,
        fontWeight: QuranFontWeight
    ): RenderedQcfGlyph? {
        return runCatching {
            val paint = buildQcfPaint(typeface, fontSizePx, fontWeight)
            val layout = computeBasmalahLayout(paint, fontSizePx, fontWeight)

            val bitmap = Bitmap.createBitmap(layout.widthPx, layout.heightPx, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            val baselineY = -layout.drawTop

            canvas.drawTextRun(
                BASMALAH_RAHMAN_RAHIM, 0, BASMALAH_RAHMAN_RAHIM.length,
                0, BASMALAH_RAHMAN_RAHIM.length,
                layout.xRahmanRahim - layout.drawLeft, baselineY, true, paint
            )
            canvas.drawTextRun(
                BASMALAH_ALLAH, 0, BASMALAH_ALLAH.length,
                0, BASMALAH_ALLAH.length,
                layout.xAllah - layout.drawLeft, baselineY, true, paint
            )
            canvas.drawTextRun(
                BASMALAH_BISM, 0, BASMALAH_BISM.length,
                0, BASMALAH_BISM.length,
                layout.xBism - layout.drawLeft, baselineY, true, paint
            )

            RenderedQcfGlyph(
                bitmap = bitmap.asImageBitmap(),
                widthPx = layout.widthPx,
                heightPx = layout.heightPx
            )
        }.getOrNull()
    }

    fun getOrRender(
        pageNumber: Int,
        typeface: Typeface,
        text: String,
        fontSizePx: Float,
        fontWeight: QuranFontWeight = QuranFontWeight.NORMAL
    ): RenderedQcfGlyph? {
        if (text.isEmpty()) return null
        val sizePxInt = fontSizePx.roundToInt().coerceIn(8, 320)
        val key = "$pageNumber|$sizePxInt|${fontWeight.id}|$text"
        cache.get(key)?.let { return it }

        val rendered = renderToSoftwareBitmap(typeface, text, sizePxInt.toFloat(), fontWeight) ?: return null
        cache.put(key, rendered)
        return rendered
    }

    private fun renderToSoftwareBitmap(
        typeface: Typeface,
        text: String,
        fontSizePx: Float,
        fontWeight: QuranFontWeight
    ): RenderedQcfGlyph? {
        return runCatching {
            val paint = buildQcfPaint(typeface, fontSizePx, fontWeight)

            val bounds = Rect()
            paint.getTextBounds(text, 0, text.length, bounds)
            val fm = paint.fontMetrics
            val advance = paint.measureText(text)

            val padX = horizontalPadPx(fontSizePx, fontWeight)
            val padY = verticalPadPx(fontSizePx, fontWeight)

            // Horizontal bounds capture negative LSB overhangs and trailing calligraphic strokes.
            val drawLeft = minOf(0f, bounds.left.toFloat()) - padX
            val drawRight = maxOf(advance, bounds.right.toFloat()) + padX

            // Uniform font-level vertical frame locks every word on a line to the exact same baseline
            // while expanding safely if any glyph exceeds fontMetrics.top/bottom.
            val drawTop = minOf(fm.top, fm.ascent, bounds.top.toFloat()) - padY
            val drawBottom = maxOf(fm.bottom, fm.descent, bounds.bottom.toFloat()) + padY

            val width = ceil(drawRight - drawLeft).toInt().coerceIn(1, 2048)
            val height = ceil(drawBottom - drawTop).toInt().coerceIn(1, 1024)

            val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            // Software Canvas uses CPU Skia + FreeType (never GPU GrPathRenderer / Slug tessellation).
            // drawTextRun(..., isRtl = true) guarantees exact RTL order for multi-char QCF runs (e.g. Basmalah).
            canvas.drawTextRun(
                text,
                0,
                text.length,
                0,
                text.length,
                -drawLeft,
                -drawTop,
                true,
                paint
            )

            RenderedQcfGlyph(
                bitmap = bitmap.asImageBitmap(),
                widthPx = width,
                heightPx = height
            )
        }.getOrNull()
    }
}

@Composable
internal fun SoftwareQcfGlyphImage(
    pageNumber: Int,
    typeface: Typeface,
    text: String,
    fontSizeSp: Float,
    color: Color,
    fontWeight: QuranFontWeight = QuranFontWeight.NORMAL,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val requestedFontSizePx = fontSizeSp * density.fontScale * density.density
    val sizePxInt = requestedFontSizePx.roundToInt().coerceIn(8, 320)
    val displayScale = (requestedFontSizePx / sizePxInt.toFloat()).coerceAtLeast(0.5f)

    val rendered = remember(pageNumber, typeface, text, sizePxInt, fontWeight) {
        QcfGlyphBitmapCache.getOrRender(
            pageNumber = pageNumber,
            typeface = typeface,
            text = text,
            fontSizePx = sizePxInt.toFloat(),
            fontWeight = fontWeight
        )
    } ?: return

    val widthDp = with(density) { (rendered.widthPx * displayScale).toDp() }
    val heightDp = with(density) { (rendered.heightPx * displayScale).toDp() }

    Image(
        bitmap = rendered.bitmap,
        contentDescription = null,
        contentScale = ContentScale.FillBounds,
        filterQuality = FilterQuality.High,
        colorFilter = ColorFilter.tint(color),
        modifier = modifier.size(width = widthDp, height = heightDp)
    )
}

@Composable
internal fun SoftwareQcfBasmalahImage(
    typeface: Typeface,
    fontSizeSp: Float,
    color: Color,
    fontWeight: QuranFontWeight = QuranFontWeight.NORMAL,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val requestedFontSizePx = fontSizeSp * density.fontScale * density.density
    val sizePxInt = requestedFontSizePx.roundToInt().coerceIn(8, 320)
    val displayScale = (requestedFontSizePx / sizePxInt.toFloat()).coerceAtLeast(0.5f)

    val rendered = remember(typeface, sizePxInt, fontWeight) {
        QcfGlyphBitmapCache.getOrRenderBasmalah(
            typeface = typeface,
            fontSizePx = sizePxInt.toFloat(),
            fontWeight = fontWeight
        )
    } ?: return

    val widthDp = with(density) { (rendered.widthPx * displayScale).toDp() }
    val heightDp = with(density) { (rendered.heightPx * displayScale).toDp() }

    Image(
        bitmap = rendered.bitmap,
        contentDescription = "بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ",
        contentScale = ContentScale.FillBounds,
        filterQuality = FilterQuality.High,
        colorFilter = ColorFilter.tint(color),
        modifier = modifier.size(width = widthDp, height = heightDp)
    )
}
