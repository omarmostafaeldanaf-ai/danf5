package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.text.Layout
import android.text.SpannableString
import android.text.Spanned
import android.text.StaticLayout
import android.text.TextPaint
import android.text.style.ForegroundColorSpan
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.data.model.ShareCardPayload
import com.example.data.model.ShareCardTheme
import com.example.data.model.toArabicDigits
import java.io.File
import kotlin.math.cos
import kotlin.math.sin

object ShareCardRenderer {

    private const val CARD_WIDTH = 1080

    fun renderCardBitmap(
        context: Context,
        payload: ShareCardPayload,
        theme: ShareCardTheme,
        includeSecondaryNote: Boolean
    ): Bitmap {
        val uthmanicTf = loadFont(context, R.font.uthmanic_hafs)
        val hadithTf = loadFont(context, R.font.scheherazade_new)
        val amiriTf = loadFont(context, R.font.amiri)
        val cairoTf = loadFont(context, R.font.cairo)

        val accentColor = theme.accentHex.toInt()
        val textColor = theme.textHex.toInt()
        val mutedColor = theme.mutedHex.toInt()
        val cardColor = theme.cardHex.toInt()

        val mainCharSeq: CharSequence = when (payload) {
            is ShareCardPayload.AyahCard -> {
                val ayahBody = payload.ayahText.trim()
                val marker = " \uFD3F${payload.ayahNumber.toArabicDigits()}\uFD3E"
                SpannableString(ayahBody + marker).apply {
                    setSpan(
                        ForegroundColorSpan(accentColor),
                        ayahBody.length,
                        length,
                        Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
                    )
                }
            }
            is ShareCardPayload.HadithCard ->
                "«${payload.matnAr.trim()}»"
        }

        val mainLength = mainCharSeq.length
        val isQuran = payload is ShareCardPayload.AyahCard

        val mainFontSize = when {
            isQuran -> when {
                mainLength > 360 -> 44f
                mainLength > 180 -> 50f
                else -> 58f
            }
            else -> when {
                mainLength > 360 -> 46f
                mainLength > 180 -> 52f
                else -> 60f
            }
        }

        val secondaryRaw = if (!includeSecondaryNote) {
            null
        } else {
            when (payload) {
                is ShareCardPayload.AyahCard -> payload.tafsirText?.takeIf { it.isNotBlank() }?.let { txt ->
                    val prefix = payload.tafsirBookName?.let { "$it: " } ?: "التفسير: "
                    truncateSmart(prefix + txt, 360)
                }
                is ShareCardPayload.HadithCard -> payload.explanationAr?.takeIf { it.isNotBlank() }?.let { txt ->
                    truncateSmart("الشرح: $txt", 340)
                }
            }
        }

        val innerWidth = CARD_WIDTH - 208
        val mainTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textColor
            textSize = mainFontSize
            typeface = if (isQuran) uthmanicTf else hadithTf
        }

        val mainLayout = StaticLayout.Builder
            .obtain(mainCharSeq, 0, mainCharSeq.length, mainTextPaint, innerWidth)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setLineSpacing(if (isQuran) 16f else 12f, if (isQuran) 1.2f else 1.15f)
            .setIncludePad(true)
            .build()

        val titleText = (payload as? ShareCardPayload.HadithCard)
            ?.titleAr
            ?.takeIf { it.isNotBlank() }
        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            textSize = 32f
            typeface = Typeface.create(amiriTf, Typeface.BOLD)
        }
        val titleLayout = titleText?.let {
            StaticLayout.Builder
                .obtain(it, 0, it.length, titlePaint, innerWidth)
                .setAlignment(Layout.Alignment.ALIGN_CENTER)
                .setLineSpacing(6f, 1.1f)
                .setIncludePad(true)
                .build()
        }

        val secPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = mutedColor
            textSize = 31f
            typeface = cairoTf
        }
        val secTextWidth = innerWidth - 68
        val secLayout = secondaryRaw?.let { text ->
            StaticLayout.Builder
                .obtain(text, 0, text.length, secPaint, secTextWidth)
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setLineSpacing(10f, 1.16f)
                .setIncludePad(true)
                .build()
        }

        val topSectionHeight = 256
        val titleHeight = titleLayout?.let { it.height + 24 } ?: 0
        val secHeight = secLayout?.let { it.height + 76 } ?: 0
        val footerHeight = 236
        val computedHeight = (topSectionHeight + titleHeight + mainLayout.height + 56 + secHeight + footerHeight)
            .coerceIn(1140, 2320)

        val bitmap = Bitmap.createBitmap(CARD_WIDTH, computedHeight, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // 1. Calm gradient canvas backdrop
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, 0f, computedHeight.toFloat(),
                theme.bgTopHex.toInt(),
                theme.bgBottomHex.toInt(),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, CARD_WIDTH.toFloat(), computedHeight.toFloat(), bgPaint)

        // 2. Main surface card with delicate double hairline frame
        val cardRect = RectF(50f, 50f, CARD_WIDTH - 50f, computedHeight - 50f)
        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = cardColor }
        canvas.drawRoundRect(cardRect, 42f, 42f, cardPaint)

        // Quiet radial glow behind the sacred quote area
        val glowCenterY = (topSectionHeight + titleHeight + mainLayout.height / 2f).coerceIn(300f, computedHeight - 300f)
        val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                CARD_WIDTH / 2f,
                glowCenterY,
                CARD_WIDTH * 0.48f,
                withAlpha(accentColor, 20),
                withAlpha(accentColor, 0),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRoundRect(cardRect, 42f, 42f, glowPaint)

        val outerBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = withAlpha(accentColor, 130)
            style = Paint.Style.STROKE
            strokeWidth = 3f
        }
        canvas.drawRoundRect(cardRect, 42f, 42f, outerBorderPaint)

        val innerRect = RectF(68f, 68f, CARD_WIDTH - 68f, computedHeight - 68f)
        val innerBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = withAlpha(accentColor, 55)
            style = Paint.Style.STROKE
            strokeWidth = 1.6f
        }
        canvas.drawRoundRect(innerRect, 30f, 30f, innerBorderPaint)

        // Minimalist corner L-bracket manuscript accents
        val cornerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = withAlpha(accentColor, 185)
            style = Paint.Style.STROKE
            strokeWidth = 3.5f
            strokeCap = Paint.Cap.ROUND
        }
        drawCornerBrackets(canvas, innerRect, 38f, 18f, cornerPaint)

        // 3. Minimalist centered header emblem & pill
        val emblemY = 126f
        val starPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = withAlpha(accentColor, 170)
            style = Paint.Style.STROKE
            strokeWidth = 2.2f
        }
        drawEightPointStar(canvas, CARD_WIDTH / 2f, emblemY, 20f, starPaint)
        val hairPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = withAlpha(accentColor, 85)
            strokeWidth = 1.8f
        }
        canvas.drawLine(CARD_WIDTH / 2f - 170f, emblemY, CARD_WIDTH / 2f - 36f, emblemY, hairPaint)
        canvas.drawLine(CARD_WIDTH / 2f + 36f, emblemY, CARD_WIDTH / 2f + 170f, emblemY, hairPaint)

        val headerTitle = if (isQuran) "القرآن الكريم" else "الحديث النبوي الشريف"
        val pillHalfW = if (isQuran) 165f else 220f
        val pillRect = RectF(CARD_WIDTH / 2f - pillHalfW, 162f, CARD_WIDTH / 2f + pillHalfW, 222f)
        canvas.drawRoundRect(
            pillRect,
            30f,
            30f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = withAlpha(accentColor, 26) }
        )
        canvas.drawRoundRect(
            pillRect,
            30f,
            30f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = withAlpha(accentColor, 95)
                style = Paint.Style.STROKE
                strokeWidth = 1.6f
            }
        )
        val badgeTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            textSize = 27f
            typeface = Typeface.create(cairoTf, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(headerTitle, CARD_WIDTH / 2f, 201f, badgeTextPaint)

        // 4. Optional subtle Hadith title
        var currentY = topSectionHeight.toFloat() + 18f
        if (titleLayout != null) {
            canvas.save()
            canvas.translate((CARD_WIDTH - innerWidth) / 2f, currentY)
            titleLayout.draw(canvas)
            canvas.restore()
            currentY += titleLayout.height + 24f
        }

        // 5. Main Sacred Quote Body
        val remainingSpace = (computedHeight - footerHeight - secHeight - currentY - 24f - mainLayout.height)
            .coerceAtLeast(0f)
        val bodyTopY = currentY + remainingSpace * 0.42f
        canvas.save()
        canvas.translate((CARD_WIDTH - innerWidth) / 2f, bodyTopY)
        mainLayout.draw(canvas)
        canvas.restore()

        var nextY = bodyTopY + mainLayout.height + 42f

        // 6. Optional Tafsir / Explanation editorial callout (right-side RTL accent bar)
        if (secLayout != null) {
            val boxLeft = 98f
            val boxRight = CARD_WIDTH - 98f
            val boxHeight = secLayout.height + 46f
            val secBoxRect = RectF(boxLeft, nextY, boxRight, nextY + boxHeight)
            canvas.drawRoundRect(
                secBoxRect,
                22f,
                22f,
                Paint(Paint.ANTI_ALIAS_FLAG).apply { color = withAlpha(accentColor, 18) }
            )
            // Right-edge RTL vertical accent bar
            val barRect = RectF(boxRight - 14f, nextY + 18f, boxRight - 8f, nextY + boxHeight - 18f)
            canvas.drawRoundRect(
                barRect,
                3f,
                3f,
                Paint(Paint.ANTI_ALIAS_FLAG).apply { color = withAlpha(accentColor, 185) }
            )
            canvas.save()
            canvas.translate(boxLeft + 26f, nextY + 23f)
            secLayout.draw(canvas)
            canvas.restore()
            nextY = secBoxRect.bottom + 30f
        }

        // 7. Footer Meta & Understated Brand Signature
        val footerTop = (computedHeight - footerHeight).toFloat().coerceAtLeast(nextY + 10f)
        canvas.drawLine(
            150f, footerTop,
            CARD_WIDTH - 150f, footerTop,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = withAlpha(accentColor, 75)
                strokeWidth = 1.6f
            }
        )

        val metaPrimary = when (payload) {
            is ShareCardPayload.AyahCard ->
                "${payload.surahName}  •  الآية ${payload.ayahNumber.toArabicDigits()}"
            is ShareCardPayload.HadithCard ->
                "${payload.bookAr}  •  ${payload.rulingAr}"
        }
        val metaSecondary = when (payload) {
            is ShareCardPayload.AyahCard ->
                "الجزء ${payload.juz.toArabicDigits()}  •  الصفحة ${payload.page.toArabicDigits()}"
            is ShareCardPayload.HadithCard ->
                if (payload.narratorAr.isNotBlank()) "عن: ${payload.narratorAr}" else ""
        }

        val metaPrimaryPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            textSize = 33f
            typeface = Typeface.create(amiriTf, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val metaSecondaryPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = mutedColor
            textSize = 26f
            typeface = cairoTf
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(metaPrimary, CARD_WIDTH / 2f, footerTop + 56f, metaPrimaryPaint)
        if (metaSecondary.isNotBlank()) {
            canvas.drawText(metaSecondary, CARD_WIDTH / 2f, footerTop + 98f, metaSecondaryPaint)
        }

        val brandY = footerTop + 148f
        val brandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = withAlpha(mutedColor, 190)
            textSize = 22f
            typeface = Typeface.create(cairoTf, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("تطبيق الدنف", CARD_WIDTH / 2f, brandY, brandPaint)
        canvas.drawLine(CARD_WIDTH / 2f - 140f, brandY - 7f, CARD_WIDTH / 2f - 78f, brandY - 7f, hairPaint)
        canvas.drawLine(CARD_WIDTH / 2f + 78f, brandY - 7f, CARD_WIDTH / 2f + 140f, brandY - 7f, hairPaint)

        return bitmap
    }

    fun shareBitmapCard(context: Context, bitmap: Bitmap, chooserTitle: String): Boolean {
        return runCatching {
            val dir = File(context.cacheDir, "shared_cards").apply { mkdirs() }
            val cutoff = System.currentTimeMillis() - 10 * 60 * 1000L
            dir.listFiles()?.forEach { old ->
                if (old.lastModified() < cutoff) old.delete()
            }

            val outFile = File(dir, "aldanaf_card_${System.currentTimeMillis()}.png")
            outFile.outputStream().use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 96, out)
            }

            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                outFile
            )
            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(sendIntent, chooserTitle).apply {
                if (context !is android.app.Activity) {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            }
            context.startActivity(chooser)
            true
        }.getOrDefault(false)
    }

    private fun loadFont(context: Context, resId: Int): Typeface {
        return runCatching {
            ResourcesCompat.getFont(context, resId) ?: Typeface.DEFAULT
        }.getOrDefault(Typeface.DEFAULT)
    }

    private fun drawCornerBrackets(
        canvas: Canvas,
        rect: RectF,
        len: Float,
        inset: Float,
        paint: Paint
    ) {
        val l = rect.left + inset
        val r = rect.right - inset
        val t = rect.top + inset
        val b = rect.bottom - inset
        // Top-left
        canvas.drawLine(l, t, l + len, t, paint)
        canvas.drawLine(l, t, l, t + len, paint)
        // Top-right
        canvas.drawLine(r - len, t, r, t, paint)
        canvas.drawLine(r, t, r, t + len, paint)
        // Bottom-left
        canvas.drawLine(l, b, l + len, b, paint)
        canvas.drawLine(l, b - len, l, b, paint)
        // Bottom-right
        canvas.drawLine(r - len, b, r, b, paint)
        canvas.drawLine(r, b - len, r, b, paint)
    }

    private fun drawEightPointStar(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        outerR: Float,
        paint: Paint
    ) {
        val innerR = outerR * 0.45f
        val path = Path()
        for (i in 0 until 16) {
            val angle = Math.toRadians(i * 22.5)
            val r = if (i % 2 == 0) outerR else innerR
            val x = cx + (r * cos(angle)).toFloat()
            val y = cy + (r * sin(angle)).toFloat()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        canvas.drawPath(path, paint)
    }

    private fun withAlpha(color: Int, alpha: Int): Int {
        return (color and 0x00FFFFFF) or ((alpha.coerceIn(0, 255)) shl 24)
    }

    private fun truncateSmart(text: String, maxChars: Int): String {
        val clean = text.replace(Regex("\\s+"), " ").trim()
        if (clean.length <= maxChars) return clean
        val cut = clean.substring(0, maxChars)
        val lastSpace = cut.lastIndexOf(' ')
        return (if (lastSpace > maxChars / 2) cut.substring(0, lastSpace) else cut) + "..."
    }
}
