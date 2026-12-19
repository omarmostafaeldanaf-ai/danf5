package com.example.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.widget.RemoteViews
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.action.ActionParameters
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.background
import androidx.glance.currentState
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.state.GlanceStateDefinition
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.example.MainActivity
import com.example.R
import com.example.data.local.SettingsRepository
import com.example.data.model.AppSettings
import com.example.data.model.BUILTIN_RADIO_STATIONS
import com.example.radio.RadioController
import com.example.radio.RadioPlaybackService
import com.example.radio.RadioPlayerState
import com.example.ui.components.AppRoutes
import java.util.Locale
import kotlin.math.abs

class RadioWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = RadioWidget()
}

class RadioWidget : GlanceAppWidget() {

    override val stateDefinition: GlanceStateDefinition<*> = PreferencesGlanceStateDefinition
    override val sizeMode: SizeMode = SizeMode.Responsive(RESPONSIVE_BUCKETS)

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val settings = runCatching {
            SettingsRepository(context).getSettingsSnapshot()
        }.getOrNull() ?: AppSettings()

        val radioState = RadioController.state.value
        val isFavorite = radioState.currentStation.id in settings.favoriteRadioIds
        val isDark = settings.isDarkMode

        val dialFraction = computeStationDialFraction(radioState.currentStation.id)
        val displayFreq = if (radioState.currentStation.id == "cairo_quran") {
            "98.2 FM"
        } else {
            val mhz = 88.0f + dialFraction * 20.0f
            String.format(Locale.US, "%.1f FM", mhz)
        }

        val lampBitmap = renderLampDotBitmap(
            isPlaying = radioState.isPlaying,
            isBuffering = radioState.isBuffering,
            isDark = isDark
        )
        val speakerBitmap = renderSpeakerGrilleBitmap(
            isDark = isDark,
            isPlaying = radioState.isPlaying
        )
        val fmScaleBitmap = renderAnalogFmScaleBitmap(
            dialFraction = dialFraction,
            isCairo = radioState.currentStation.id == "cairo_quran",
            isPlaying = radioState.isPlaying,
            isBuffering = radioState.isBuffering,
            isDark = isDark
        )
        val equalizerBitmap = renderEqualizerBitmap(
            isPlaying = radioState.isPlaying,
            isBuffering = radioState.isBuffering,
            isDark = isDark
        )

        val openRadioIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(MainActivity.EXTRA_OPEN_ROUTE, AppRoutes.RADIO)
        }

        provideContent {
            val prefs = currentState<Preferences>()
            val _revision = prefs[KEY_REVISION] ?: 0

            GlanceTheme {
                RadioWidgetContent(
                    isDark = isDark,
                    playerState = radioState,
                    isFavorite = isFavorite,
                    displayFreq = displayFreq,
                    lampBitmap = lampBitmap,
                    speakerBitmap = speakerBitmap,
                    fmScaleBitmap = fmScaleBitmap,
                    equalizerBitmap = equalizerBitmap,
                    openRadioIntent = openRadioIntent
                )
            }
        }
    }

    override fun onCompositionError(
        context: Context,
        glanceId: GlanceId,
        appWidgetId: Int,
        throwable: Throwable
    ) {
        val fallback = RemoteViews(context.packageName, android.R.layout.simple_list_item_1).apply {
            setTextViewText(android.R.id.text1, "الدنف - راديو القرآن الكريم")
        }
        AppWidgetManager.getInstance(context).updateAppWidget(appWidgetId, fallback)
    }

    companion object {
        val KEY_REVISION = intPreferencesKey("radio_widget_revision")
        private val RESPONSIVE_BUCKETS = setOf(
            DpSize(250.dp, 150.dp),
            DpSize(320.dp, 195.dp),
            DpSize(360.dp, 240.dp)
        )
    }
}

class RadioWidgetPlayPauseAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val current = RadioController.state.value
        val started = runCatching {
            if (current.isPlaying || current.isBuffering) {
                RadioPlaybackService.togglePauseResume(context, currentlyPlaying = true)
            } else {
                RadioPlaybackService.playStation(context, current.currentStation)
            }
            true
        }.getOrDefault(false)

        if (!started) {
            launchRadioActivityFallback(context, autoPlay = true, stationId = current.currentStation.id)
        }
        PrayerWidgetUpdater.updateRadioWidgets(context)
    }
}

class RadioWidgetPrevAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        stepStationFromWidget(context, forward = false)
    }
}

class RadioWidgetNextAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        stepStationFromWidget(context, forward = true)
    }
}

class RadioWidgetStopAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        RadioPlaybackService.stopRadio(context)
        RadioController.updateState {
            it.copy(isPlaying = false, isBuffering = false, errorMessage = null, sleepMinutesRemaining = null)
        }
        PrayerWidgetUpdater.updateRadioWidgets(context)
    }
}

class RadioWidgetFavoriteAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val currentId = RadioController.state.value.currentStation.id
        SettingsRepository(context).toggleFavoriteRadio(currentId)
        PrayerWidgetUpdater.updateRadioWidgets(context)
    }
}

private suspend fun stepStationFromWidget(context: Context, forward: Boolean) {
    val list = BUILTIN_RADIO_STATIONS
    if (list.isEmpty()) return
    val currentId = RadioController.state.value.currentStation.id
    val idx = list.indexOfFirst { it.id == currentId }.takeIf { it >= 0 } ?: 0
    val nextIdx = if (forward) (idx + 1) % list.size else (idx - 1 + list.size) % list.size
    val target = list[nextIdx]
    RadioController.selectStationWithoutPlaying(target)
    val started = runCatching {
        RadioPlaybackService.playStation(context, target)
        true
    }.getOrDefault(false)

    if (!started) {
        launchRadioActivityFallback(context, autoPlay = true, stationId = target.id)
    }
    PrayerWidgetUpdater.updateRadioWidgets(context)
}

private fun launchRadioActivityFallback(
    context: Context,
    autoPlay: Boolean,
    stationId: String
) {
    val intent = Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        putExtra(MainActivity.EXTRA_OPEN_ROUTE, AppRoutes.RADIO)
        putExtra(MainActivity.EXTRA_AUTO_PLAY_RADIO, autoPlay)
        putExtra(MainActivity.EXTRA_RADIO_STATION_ID, stationId)
    }
    runCatching { context.startActivity(intent) }
}

@Composable
private fun RadioWidgetContent(
    isDark: Boolean,
    playerState: RadioPlayerState,
    isFavorite: Boolean,
    displayFreq: String,
    lampBitmap: Bitmap,
    speakerBitmap: Bitmap,
    fmScaleBitmap: Bitmap,
    equalizerBitmap: Bitmap,
    openRadioIntent: Intent
) {
    val cabinetRes = if (isDark) R.drawable.widget_radio_cabinet_dark else R.drawable.widget_radio_cabinet_light
    val dialRes = if (isDark) R.drawable.widget_radio_dial_dark else R.drawable.widget_radio_dial_light
    val badgeRes = if (isDark) R.drawable.widget_radio_badge_dark else R.drawable.widget_radio_badge_light
    val knobRes = if (isDark) R.drawable.widget_radio_knob_dark else R.drawable.widget_radio_knob_light
    val playPillRes = if (isDark) R.drawable.widget_pill_primary_dark else R.drawable.widget_pill_primary_light

    val badgeTextColor = if (isDark) Color(0xFFD5E8DA) else Color(0xFF243012)
    val knobIconColor = if (isDark) Color(0xFFFFF8E6) else Color(0xFF4B5E26)
    val onPrimary = if (isDark) Color(0xFF03210E) else Color(0xFFFFFFFF)
    val bezelGold = if (isDark) Color(0xFFD4AF37) else Color(0xFF8C7335)
    val dialTextMain = Color(0xFFFFF8E6)
    val dialTextSub = Color(0xFFD9D4BE)
    val dialGold = if (isDark) Color(0xFFE6C25A) else Color(0xFFE8CA72)

    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(ImageProvider(cabinetRes))
            .clickable(actionStartActivity(openRadioIntent))
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Top Row: Favorite Heart + Acoustic Speaker Grille + Live Status Lamp Pill
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = GlanceModifier
                    .size(40.dp)
                    .background(ImageProvider(knobRes))
                    .clickable(actionRunCallback<RadioWidgetFavoriteAction>()),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    provider = ImageProvider(
                        if (isFavorite) R.drawable.ic_widget_heart_filled else R.drawable.ic_widget_heart_outline
                    ),
                    contentDescription = "المفضلين",
                    modifier = GlanceModifier.size(20.dp),
                    colorFilter = if (isFavorite) null else ColorFilter.tint(ColorProvider(bezelGold))
                )
            }

            Spacer(modifier = GlanceModifier.width(8.dp))

            Image(
                provider = ImageProvider(speakerBitmap),
                contentDescription = "سماعة الراديو",
                modifier = GlanceModifier
                    .width(84.dp)
                    .height(30.dp),
                contentScale = ContentScale.Fit
            )

            Spacer(modifier = GlanceModifier.defaultWeight())

            Row(
                modifier = GlanceModifier
                    .background(ImageProvider(badgeRes))
                    .padding(horizontal = 11.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = when {
                        playerState.isBuffering -> "جاري توليف البث..."
                        playerState.isPlaying -> "على الهواء مباشرة"
                        else -> "جاهز للتشغيل"
                    },
                    style = TextStyle(
                        color = ColorProvider(badgeTextColor),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    maxLines = 1
                )
                Spacer(modifier = GlanceModifier.width(6.dp))
                Image(
                    provider = ImageProvider(lampBitmap),
                    contentDescription = null,
                    modifier = GlanceModifier.size(10.dp)
                )
            }
        }

        Spacer(modifier = GlanceModifier.height(10.dp))

        // Backlit Illuminated Glass Dial Window
        Column(
            modifier = GlanceModifier
                .fillMaxWidth()
                .background(ImageProvider(dialRes))
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Image(
                provider = ImageProvider(fmScaleBitmap),
                contentDescription = "مؤشر التردد",
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .height(42.dp),
                contentScale = ContentScale.FillBounds
            )

            Spacer(modifier = GlanceModifier.height(6.dp))

            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(horizontalAlignment = Alignment.Start) {
                    Text(
                        text = displayFreq,
                        style = TextStyle(
                            color = ColorProvider(dialGold),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        maxLines = 1
                    )
                    Spacer(modifier = GlanceModifier.height(4.dp))
                    Image(
                        provider = ImageProvider(equalizerBitmap),
                        contentDescription = null,
                        modifier = GlanceModifier
                            .width(50.dp)
                            .height(18.dp),
                        contentScale = ContentScale.Fit
                    )
                }

                Spacer(modifier = GlanceModifier.width(10.dp))

                Column(
                    modifier = GlanceModifier.defaultWeight(),
                    horizontalAlignment = Alignment.End
                ) {
                    Text(
                        text = playerState.currentStation.nameAr,
                        style = TextStyle(
                            color = ColorProvider(dialTextMain),
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.End
                        ),
                        maxLines = 2
                    )
                    Text(
                        text = playerState.currentStation.subtitleAr,
                        style = TextStyle(
                            color = ColorProvider(dialTextSub),
                            fontSize = 11.sp,
                            textAlign = TextAlign.End
                        ),
                        maxLines = 1
                    )
                }
            }
        }

        Spacer(modifier = GlanceModifier.height(10.dp))

        // Tactile Radio Dials & Main Central Play/Pause Button (matches VintageRadioConsoleCard order)
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = GlanceModifier
                    .size(48.dp)
                    .background(ImageProvider(knobRes))
                    .clickable(actionRunCallback<RadioWidgetPrevAction>()),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    provider = ImageProvider(R.drawable.ic_widget_prev),
                    contentDescription = "المحطة السابقة",
                    modifier = GlanceModifier.size(22.dp),
                    colorFilter = ColorFilter.tint(ColorProvider(knobIconColor))
                )
            }

            Spacer(modifier = GlanceModifier.width(12.dp))

            Row(
                modifier = GlanceModifier
                    .background(ImageProvider(playPillRes))
                    .clickable(actionRunCallback<RadioWidgetPlayPauseAction>())
                    .padding(horizontal = 22.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = when {
                        playerState.isBuffering -> "جاري الاتصال..."
                        playerState.isPlaying -> "إيقاف مؤقت"
                        else -> "استماع الآن"
                    },
                    style = TextStyle(
                        color = ColorProvider(onPrimary),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    maxLines = 1
                )
                Spacer(modifier = GlanceModifier.width(7.dp))
                Image(
                    provider = ImageProvider(
                        if (playerState.isPlaying) R.drawable.ic_widget_pause else R.drawable.ic_widget_play
                    ),
                    contentDescription = if (playerState.isPlaying) "إيقاف مؤقت" else "استماع الآن",
                    modifier = GlanceModifier.size(22.dp),
                    colorFilter = ColorFilter.tint(ColorProvider(onPrimary))
                )
            }

            if (playerState.isPlaying || playerState.isBuffering) {
                Spacer(modifier = GlanceModifier.width(10.dp))
                Box(
                    modifier = GlanceModifier
                        .size(48.dp)
                        .background(ImageProvider(R.drawable.widget_radio_stop_circle))
                        .clickable(actionRunCallback<RadioWidgetStopAction>()),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        provider = ImageProvider(R.drawable.ic_widget_stop),
                        contentDescription = "إيقاف الراديو",
                        modifier = GlanceModifier.size(20.dp),
                        colorFilter = ColorFilter.tint(ColorProvider(Color(0xFFFFCDD2)))
                    )
                }
            }

            Spacer(modifier = GlanceModifier.width(12.dp))

            Box(
                modifier = GlanceModifier
                    .size(48.dp)
                    .background(ImageProvider(knobRes))
                    .clickable(actionRunCallback<RadioWidgetNextAction>()),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    provider = ImageProvider(R.drawable.ic_widget_next),
                    contentDescription = "المحطة التالية",
                    modifier = GlanceModifier.size(22.dp),
                    colorFilter = ColorFilter.tint(ColorProvider(knobIconColor))
                )
            }
        }
    }
}

private fun computeStationDialFraction(stationId: String): Float = when (stationId) {
    "cairo_quran" -> 0.51f
    "saudi_quran" -> 0.34f
    "tarateel_live" -> 0.68f
    "radio_hassan_saleh" -> 0.24f
    "radio_hatem_farid" -> 0.78f
    else -> {
        val hash = abs(stationId.hashCode()) % 100
        0.14f + (hash / 100f) * 0.74f
    }
}

private fun renderLampDotBitmap(isPlaying: Boolean, isBuffering: Boolean, isDark: Boolean): Bitmap {
    val bmp = Bitmap.createBitmap(28, 28, Bitmap.Config.ARGB_8888)
    val c = Canvas(bmp)
    val p = Paint(Paint.ANTI_ALIAS_FLAG)
    val mainColor = when {
        isPlaying -> if (isDark) 0xFF22C55E.toInt() else 0xFF4B5E26.toInt()
        isBuffering -> if (isDark) 0xFFD4AF37.toInt() else 0xFF8C7335.toInt()
        else -> if (isDark) 0xFF4A5F50.toInt() else 0xFFA09986.toInt()
    }
    if (isPlaying || isBuffering) {
        p.color = (mainColor and 0x00FFFFFF) or 0x55000000
        c.drawCircle(14f, 14f, 13f, p)
    }
    p.color = mainColor
    c.drawCircle(14f, 14f, 9f, p)
    return bmp
}

private fun renderSpeakerGrilleBitmap(isDark: Boolean, isPlaying: Boolean): Bitmap {
    val w = 220
    val h = 76
    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val c = Canvas(bmp)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)

    val rect = RectF(2f, 2f, w - 2f, h - 2f)
    paint.style = Paint.Style.FILL
    paint.color = if (isDark) 0xFF080E0A.toInt() else 0xFF283416.toInt()
    c.drawRoundRect(rect, 20f, 20f, paint)

    paint.style = Paint.Style.STROKE
    paint.strokeWidth = 2.5f
    paint.color = if (isDark) 0x80D4AF37.toInt() else 0x808C7335.toInt()
    c.drawRoundRect(rect, 20f, 20f, paint)

    paint.style = Paint.Style.FILL
    paint.color = if (isPlaying) {
        if (isDark) 0xCBE6C25A.toInt() else 0xCBE8CA72.toInt()
    } else {
        if (isDark) 0xBF334E3B.toInt() else 0xBF6B7B47.toInt()
    }
    val cols = 8
    val rows = 3
    val padX = 22f
    val padY = 16f
    val dx = (w - padX * 2f) / (cols - 1)
    val dy = (h - padY * 2f) / (rows - 1)
    for (r in 0 until rows) {
        for (col in 0 until cols) {
            c.drawCircle(padX + col * dx, padY + r * dy, 4.2f, paint)
        }
    }
    return bmp
}

private fun renderAnalogFmScaleBitmap(
    dialFraction: Float,
    isCairo: Boolean,
    isPlaying: Boolean,
    isBuffering: Boolean,
    isDark: Boolean
): Bitmap {
    val w = 840
    val h = 112
    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val c = Canvas(bmp)

    val dialGold = if (isDark) 0xFFE6C25A.toInt() else 0xFFE8CA72.toInt()
    val needleColor = if (isPlaying || isBuffering) {
        if (isDark) 0xFFFF7052.toInt() else 0xFFFF7A59.toInt()
    } else {
        dialGold
    }

    val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = 25f
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }

    val marks = listOf("88", "92", "96", "98.2", "102", "106")
    val padX = 34f
    val usableW = w - padX * 2f
    marks.forEachIndexed { idx, mark ->
        val x = padX + (idx.toFloat() / (marks.size - 1)) * usableW
        val highlight = mark == "98.2" && isCairo
        textPaint.color = if (highlight) dialGold else 0xFFB5BFA9.toInt()
        textPaint.typeface = if (highlight) {
            Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        } else {
            Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        }
        c.drawText(mark, x, 30f, textPaint)
    }

    val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        strokeCap = Paint.Cap.ROUND
    }
    val baselineY = 86f

    linePaint.color = (dialGold and 0x00FFFFFF) or 0x66000000
    linePaint.strokeWidth = 3.5f
    c.drawLine(padX, baselineY, w - padX, baselineY, linePaint)

    val totalTicks = 30
    for (i in 0..totalTicks) {
        val x = padX + (i.toFloat() / totalTicks) * usableW
        val isMajor = i % 5 == 0
        val tickTop = if (isMajor) baselineY - 22f else baselineY - 12f
        linePaint.color = if (isMajor) {
            (dialGold and 0x00FFFFFF) or 0xCC000000.toInt()
        } else {
            0xFF7D8E78.toInt()
        }
        linePaint.strokeWidth = if (isMajor) 3.4f else 2.2f
        c.drawLine(x, tickTop, x, baselineY, linePaint)
    }

    val needleX = (padX + dialFraction * usableW).coerceIn(padX, w - padX)
    linePaint.color = (needleColor and 0x00FFFFFF) or 0x55000000
    linePaint.strokeWidth = 14f
    c.drawLine(needleX, 40f, needleX, h - 8f, linePaint)

    linePaint.color = needleColor
    linePaint.strokeWidth = 5.5f
    c.drawLine(needleX, 42f, needleX, h - 10f, linePaint)

    return bmp
}

private fun renderEqualizerBitmap(
    isPlaying: Boolean,
    isBuffering: Boolean,
    isDark: Boolean
): Bitmap {
    val w = 140
    val h = 50
    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val c = Canvas(bmp)
    val dialGold = if (isDark) 0xFFE6C25A.toInt() else 0xFFE8CA72.toInt()
    val liveGreen = if (isDark) 0xFF22C55E.toInt() else 0xFF6AD46B.toInt()

    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        strokeCap = Paint.Cap.ROUND
        color = if (isPlaying) liveGreen else ((dialGold and 0x00FFFFFF) or 0x8C000000.toInt())
    }

    val factors = when {
        isPlaying -> listOf(0.45f, 0.85f, 0.62f, 0.96f, 0.55f, 0.78f, 0.42f)
        isBuffering -> listOf(0.35f, 0.42f, 0.35f, 0.45f, 0.35f, 0.42f, 0.35f)
        else -> listOf(0.18f, 0.24f, 0.20f, 0.28f, 0.20f, 0.24f, 0.18f)
    }
    val barCount = factors.size
    val barW = 10f
    val gap = (w - barW * barCount) / (barCount - 1)
    paint.strokeWidth = barW
    factors.forEachIndexed { idx, f ->
        val x = idx * (barW + gap) + barW / 2f
        val barH = (h - 10f) * f
        c.drawLine(x, h - 5f, x, h - 5f - barH, paint)
    }
    return bmp
}
