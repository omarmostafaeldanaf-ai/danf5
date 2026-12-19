package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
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
        val amiriQuranTf = loadFont(context, R.font.amiri_quran)
        val amiriTf = loadFont(context, R.font.amiri)
        val cairoTf = loadFont(context, R.font.cairo)

        val mainText = when (payload) {
            is ShareCardPayload.AyahCard ->
                "${payload.ayahText} \uFD3F${payload.ayahNumber.toArabicDigits()}\uFD3E"
            is ShareCardPayload.HadithCard ->
                "«${payload.matnAr}»"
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

        val mainFontSize = when {
            mainText.length > 360 -> 44f
            mainText.length > 180 -> 50f
            else -> 58f
        }

        val innerWidth = CARD_WIDTH - 196
        val mainTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = theme.textHex.toInt()
            textSize = mainFontSize
            typeface = when (payload) {
                is ShareCardPayload.AyahCard -> uthmanicTf
                is ShareCardPayload.HadithCard -> amiriQuranTf
            }
        }

        val mainLayout = StaticLayout.Builder
            .obtain(mainText, 0, mainText.length, mainTextPaint, innerWidth)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setLineSpacing(14f, 1.18f)
            .setIncludePad(true)
            .build()

        val secPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = theme.mutedHex.toInt()
            textSize = 33f
            typeface = amiriTf
        }
        val secLayout = secondaryRaw?.let { text ->
            StaticLayout.Builder
                .obtain(text, 0, text.length, secPaint, innerWidth - 44)
                .setAlignment(Layout.Alignment.ALIGN_CENTER)
                .setLineSpacing(8f, 1.12f)
                .setIncludePad(true)
                .build()
        }

        val headerHeight = 160
        val footerHeight = 200
        val secHeight = secLayout?.let { it.height + 68 } ?: 0
        val computedHeight = (130 + headerHeight + mainLayout.height + secHeight + footerHeight + 110)
            .coerceIn(1120, 2200)

        val bitmap = Bitmap.createBitmap(CARD_WIDTH, computedHeight, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // 1. Background gradient
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, 0f, computedHeight.toFloat(),
                theme.bgTopHex.toInt(),
                theme.bgBottomHex.toInt(),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, CARD_WIDTH.toFloat(), computedHeight.toFloat(), bgPaint)

        // Subtle geometric corner watermarks
        val watermarkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = withAlpha(theme.accentHex.toInt(), 36)
            style = Paint.Style.STROKE
            strokeWidth = 3f
        }
        drawEightPointStar(canvas, 110f, 110f, 75f, watermarkPaint)
        drawEightPointStar(canvas, CARD_WIDTH - 110f, 110f, 75f, watermarkPaint)
        drawEightPointStar(canvas, 110f, computedHeight - 110f, 75f, watermarkPaint)
        drawEightPointStar(canvas, CARD_WIDTH - 110f, computedHeight - 110f, 75f, watermarkPaint)

        // 2. Main card container with double frame
        val cardRect = RectF(54f, 54f, CARD_WIDTH - 54f, computedHeight - 54f)
        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = theme.cardHex.toInt()
        }
        canvas.drawRoundRect(cardRect, 48f, 48f, cardPaint)

        val outerBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = withAlpha(theme.accentHex.toInt(), 165)
            style = Paint.Style.STROKE
            strokeWidth = 4f
        }
        canvas.drawRoundRect(cardRect, 48f, 48f, outerBorderPaint)

        val innerRect = RectF(72f, 72f, CARD_WIDTH - 72f, computedHeight - 72f)
        val innerBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = withAlpha(theme.accentHex.toInt(), 75)
            style = Paint.Style.STROKE
            strokeWidth = 2f
        }
        canvas.drawRoundRect(innerRect, 36f, 36f, innerBorderPaint)

        // 3. Top Header Badge
        val headerTitle = when (payload) {
            is ShareCardPayload.AyahCard -> "الدنف  •  القرآن الكريم"
            is ShareCardPayload.HadithCard -> "الدنف  •  موسوعة الحديث النبوي"
        }
        val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = withAlpha(theme.accentHex.toInt(), 34)
        }
        val pillRect = RectF(CARD_WIDTH / 2f - 245f, 118f, CARD_WIDTH / 2f + 245f, 186f)
        canvas.drawRoundRect(pillRect, 34f, 34f, pillPaint)
        canvas.drawRoundRect(
            pillRect,
            34f,
            34f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = withAlpha(theme.accentHex.toInt(), 120)
                style = Paint.Style.STROKE
                strokeWidth = 2f
            }
        )

        val badgeTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = theme.accentHex.toInt()
            textSize = 30f
            typeface = Typeface.create(cairoTf, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(headerTitle, CARD_WIDTH / 2f, 162f, badgeTextPaint)

        // Decorative divider under header
        val dividerY = 224f
        canvas.drawLine(
            CARD_WIDTH / 2f - 180f, dividerY,
            CARD_WIDTH / 2f + 180f, dividerY,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = withAlpha(theme.accentHex.toInt(), 110)
                strokeWidth = 2.5f
            }
        )

        // 4. Main Quote Body
        val bodyTopY = 266f
        canvas.save()
        canvas.translate((CARD_WIDTH - innerWidth) / 2f, bodyTopY)
        mainLayout.draw(canvas)
        canvas.restore()

        var nextY = bodyTopY + mainLayout.height + 36f

        // 5. Optional Secondary Tafsir / Explanation Box
        if (secLayout != null) {
            val secBoxRect = RectF(100f, nextY, CARD_WIDTH - 100f, nextY + secLayout.height + 44f)
            canvas.drawRoundRect(
                secBoxRect,
                26f,
                26f,
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = withAlpha(theme.accentHex.toInt(), 20)
                }
            )
            canvas.save()
            canvas.translate((CARD_WIDTH - (innerWidth - 44)) / 2f, nextY + 22f)
            secLayout.draw(canvas)
            canvas.restore()
            nextY = secBoxRect.bottom + 34f
        }

        // 6. Footer Meta
        val footerTop = (computedHeight - 210f).coerceAtLeast(nextY)
        canvas.drawLine(
            140f, footerTop,
            CARD_WIDTH - 140f, footerTop,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = withAlpha(theme.accentHex.toInt(), 90)
                strokeWidth = 2f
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
                if (payload.narratorAr.isNotBlank()) "عن: ${payload.narratorAr}" else payload.titleAr
        }

        val metaPrimaryPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = theme.accentHex.toInt()
            textSize = 34f
            typeface = Typeface.create(amiriTf, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val metaSecondaryPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = theme.mutedHex.toInt()
            textSize = 27f
            typeface = cairoTf
            textAlign = Paint.Align.CENTER
        }

        canvas.drawText(metaPrimary, CARD_WIDTH / 2f, footerTop + 56f, metaPrimaryPaint)
        canvas.drawText(metaSecondary, CARD_WIDTH / 2f, footerTop + 104f, metaSecondaryPaint)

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
