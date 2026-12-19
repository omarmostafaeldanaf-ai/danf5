package com.example.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.ImageProvider
import androidx.glance.LocalSize
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.background
import androidx.glance.currentState
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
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
import com.example.data.model.PrayerTimeEntry
import com.example.data.model.toArabicDigits
import com.example.domain.PrayerTimesCalculator
import java.util.Calendar

private data class PrayerWidgetPalette(
    val bgRes: Int,
    val normalCardRes: Int,
    val nextCardRes: Int,
    val pillPrimaryRes: Int,
    val pillHijriRes: Int,
    val titlePrimary: Color,
    val textMain: Color,
    val textSub: Color,
    val accentGold: Color,
    val onPrimaryPill: Color,
    val nextCardTitle: Color,
    val nextCardTime: Color,
    val nextCardSub: Color,
    val dividerColor: Color
)

private val LightWidgetPalette = PrayerWidgetPalette(
    bgRes = R.drawable.widget_bg_light,
    normalCardRes = R.drawable.widget_card_prayer_normal_light,
    nextCardRes = R.drawable.widget_card_prayer_next_light,
    pillPrimaryRes = R.drawable.widget_pill_primary_light,
    pillHijriRes = R.drawable.widget_pill_hijri_light,
    titlePrimary = Color(0xFF4B5E26),
    textMain = Color(0xFF1F2316),
    textSub = Color(0xFF565B46),
    accentGold = Color(0xFF8C7335),
    onPrimaryPill = Color(0xFFFFFFFF),
    nextCardTitle = Color(0xFFF6DE96),
    nextCardTime = Color(0xFFFFFFFF),
    nextCardSub = Color(0xFFE7F0D3),
    dividerColor = Color(0x4D8C7335)
)

private val DarkWidgetPalette = PrayerWidgetPalette(
    bgRes = R.drawable.widget_bg_dark,
    normalCardRes = R.drawable.widget_card_prayer_normal_dark,
    nextCardRes = R.drawable.widget_card_prayer_next_dark,
    pillPrimaryRes = R.drawable.widget_pill_primary_dark,
    pillHijriRes = R.drawable.widget_pill_hijri_dark,
    titlePrimary = Color(0xFFD4AF37),
    textMain = Color(0xFFEBF5EE),
    textSub = Color(0xFF9AB2A1),
    accentGold = Color(0xFFD4AF37),
    onPrimaryPill = Color(0xFF03210E),
    nextCardTitle = Color(0xFFF6DE96),
    nextCardTime = Color(0xFF4ADE80),
    nextCardSub = Color(0xFFA7F3C0),
    dividerColor = Color(0x4DD4AF37)
)

class PrayerTimesWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = PrayerTimesWidget()

    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        PrayerWidgetUpdater.scheduleDailyUpdates(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == Intent.ACTION_DATE_CHANGED ||
            intent.action == Intent.ACTION_TIME_CHANGED ||
            intent.action == Intent.ACTION_TIMEZONE_CHANGED
        ) {
            PrayerWidgetUpdater.enqueueImmediateUpdate(context)
        }
    }
}

class PrayerTimesWidget : GlanceAppWidget() {

    override val stateDefinition: GlanceStateDefinition<*> = PreferencesGlanceStateDefinition
    override val sizeMode: SizeMode = SizeMode.Responsive(RESPONSIVE_BUCKETS)

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val settings = runCatching {
            SettingsRepository(context).getSettingsSnapshot()
        }.getOrNull() ?: AppSettings()

        val now = System.currentTimeMillis()
        val cityTz = PrayerTimesCalculator.resolveTimeZone(settings.location)
        val cal = Calendar.getInstance(cityTz).apply { timeInMillis = now }
        val prayers = PrayerTimesCalculator.calculateDayPrayers(
            latitude = settings.location.latitude,
            longitude = settings.location.longitude,
            method = settings.calculationMethod,
            madhab = settings.madhab,
            calendar = cal,
            nowMillis = now
        )

        val nextToday = prayers.firstOrNull { it.isNext }
        val (nextPrayer, countdownText) = if (nextToday != null) {
            nextToday to formatWidgetCountdown(nextToday.epochMillis - now)
        } else {
            val tomorrow = Calendar.getInstance(cityTz).apply {
                timeInMillis = now
                add(Calendar.DAY_OF_YEAR, 1)
            }
            val tomorrowFajr = PrayerTimesCalculator.calculateDayPrayers(
                latitude = settings.location.latitude,
                longitude = settings.location.longitude,
                method = settings.calculationMethod,
                madhab = settings.madhab,
                calendar = tomorrow,
                nowMillis = now
            ).first()
            tomorrowFajr to formatWidgetCountdown(tomorrowFajr.epochMillis - now)
        }

        val hijriDate = PrayerTimesCalculator.formatArabicHijriDate(cal, settings.hijriDayOffset)
        val gregorianDate = PrayerTimesCalculator.formatArabicGregorianDate(cal)
        val cityShort = settings.location.cityName.substringBefore("،")

        provideContent {
            val prefs = currentState<Preferences>()
            val _revision = prefs[KEY_REVISION] ?: 0
            val size = LocalSize.current
            val palette = if (settings.isDarkMode) DarkWidgetPalette else LightWidgetPalette

            GlanceTheme {
                PrayerTimesWidgetContent(
                    palette = palette,
                    cityShort = cityShort,
                    hijriDate = hijriDate,
                    gregorianDate = gregorianDate,
                    prayers = prayers,
                    nextPrayer = nextPrayer,
                    countdownText = countdownText,
                    useTwoRows = size.height >= 165.dp || size.width < 340.dp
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
            setTextViewText(android.R.id.text1, "الدنف - مواعيد الصلاة")
        }
        AppWidgetManager.getInstance(context).updateAppWidget(appWidgetId, fallback)
    }

    companion object {
        val KEY_REVISION = intPreferencesKey("prayer_widget_revision")
        private val RESPONSIVE_BUCKETS = setOf(
            DpSize(250.dp, 140.dp),
            DpSize(320.dp, 190.dp),
            DpSize(360.dp, 240.dp)
        )
    }
}

class RefreshPrayerWidgetAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val widget = PrayerTimesWidget()
        val ids = GlanceAppWidgetManager(context).getGlanceIds(PrayerTimesWidget::class.java)
        for (id in ids) {
            updateAppWidgetState(context, id) { prefs ->
                prefs[PrayerTimesWidget.KEY_REVISION] =
                    (prefs[PrayerTimesWidget.KEY_REVISION] ?: 0) + 1
            }
            widget.update(context, id)
        }
    }
}

@Composable
private fun PrayerTimesWidgetContent(
    palette: PrayerWidgetPalette,
    cityShort: String,
    hijriDate: String,
    gregorianDate: String,
    prayers: List<PrayerTimeEntry>,
    nextPrayer: PrayerTimeEntry,
    countdownText: String,
    useTwoRows: Boolean
) {
    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(ImageProvider(palette.bgRes))
            .clickable(actionStartActivity<MainActivity>())
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Row 1: Refresh Action + Brand & City
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = GlanceModifier
                    .background(ImageProvider(palette.pillPrimaryRes))
                    .clickable(actionRunCallback<RefreshPrayerWidgetAction>())
                    .padding(horizontal = 12.dp, vertical = 5.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "تحديث",
                    style = TextStyle(
                        color = ColorProvider(palette.onPrimaryPill),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    maxLines = 1
                )
            }

            Spacer(modifier = GlanceModifier.defaultWeight())

            Text(
                text = "$cityShort • الدنف",
                style = TextStyle(
                    color = ColorProvider(palette.titlePrimary),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.End
                ),
                maxLines = 1
            )
        }

        Spacer(modifier = GlanceModifier.height(6.dp))

        // Row 2: Prominent Hijri Date Pill + Gregorian Date
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = gregorianDate,
                style = TextStyle(
                    color = ColorProvider(palette.textSub),
                    fontSize = 11.sp
                ),
                maxLines = 1
            )
            Spacer(modifier = GlanceModifier.defaultWeight())
            Box(
                modifier = GlanceModifier
                    .background(ImageProvider(palette.pillHijriRes))
                    .padding(horizontal = 11.dp, vertical = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = hijriDate,
                    style = TextStyle(
                        color = ColorProvider(palette.accentGold),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.End
                    ),
                    maxLines = 1
                )
            }
        }

        Spacer(modifier = GlanceModifier.height(8.dp))

        // Row 3: Next Prayer Hero Card matching App Home Theme
        Row(
            modifier = GlanceModifier
                .fillMaxWidth()
                .background(ImageProvider(palette.nextCardRes))
                .padding(horizontal = 14.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = nextPrayer.formatted12h(),
                style = TextStyle(
                    color = ColorProvider(palette.nextCardTime),
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold
                ),
                maxLines = 1
            )
            Spacer(modifier = GlanceModifier.defaultWeight())
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "الصلاة القادمة: ${nextPrayer.type.nameAr}",
                    style = TextStyle(
                        color = ColorProvider(palette.nextCardTitle),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.End
                    ),
                    maxLines = 1
                )
                Text(
                    text = countdownText,
                    style = TextStyle(
                        color = ColorProvider(palette.nextCardSub),
                        fontSize = 11.sp,
                        textAlign = TextAlign.End
                    ),
                    maxLines = 1
                )
            }
        }

        Spacer(modifier = GlanceModifier.height(8.dp))

        Box(
            modifier = GlanceModifier
                .fillMaxWidth()
                .height(1.dp)
                .background(ColorProvider(palette.dividerColor))
        ) {}

        Spacer(modifier = GlanceModifier.height(8.dp))

        // Daily 6 Prayers: spacious 2x3 grid in standard large size, or 1x6 strip if very wide/short
        if (useTwoRows) {
            val firstRow = prayers.take(3).reversed()
            val secondRow = prayers.drop(3).reversed()
            PrayerRowStrip(firstRow, palette, isCompact = false)
            Spacer(modifier = GlanceModifier.height(7.dp))
            PrayerRowStrip(secondRow, palette, isCompact = false)
        } else {
            PrayerRowStrip(prayers.reversed(), palette, isCompact = true)
        }
    }
}

@Composable
private fun PrayerRowStrip(
    items: List<PrayerTimeEntry>,
    palette: PrayerWidgetPalette,
    isCompact: Boolean
) {
    Row(
        modifier = GlanceModifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        items.forEachIndexed { index, entry ->
            val bgRes = if (entry.isNext) palette.nextCardRes else palette.normalCardRes
            Column(
                modifier = GlanceModifier
                    .defaultWeight()
                    .background(ImageProvider(bgRes))
                    .padding(horizontal = 4.dp, vertical = if (isCompact) 6.dp else 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = entry.type.nameAr,
                    style = TextStyle(
                        color = ColorProvider(if (entry.isNext) palette.nextCardTitle else palette.textSub),
                        fontSize = if (isCompact) 11.sp else 12.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    ),
                    maxLines = 1
                )
                Spacer(modifier = GlanceModifier.height(2.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = if (entry.hour < 12) "ص" else "م",
                        style = TextStyle(
                            color = ColorProvider(if (entry.isNext) palette.nextCardSub else palette.textSub),
                            fontSize = 10.sp
                        ),
                        maxLines = 1
                    )
                    Spacer(modifier = GlanceModifier.width(3.dp))
                    Text(
                        text = entry.formatted12h().replace(" ص", "").replace(" م", ""),
                        style = TextStyle(
                            color = ColorProvider(if (entry.isNext) palette.nextCardTime else palette.textMain),
                            fontSize = if (isCompact) 13.sp else 15.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        maxLines = 1
                    )
                }
            }
            if (index < items.lastIndex) {
                Spacer(modifier = GlanceModifier.width(5.dp))
            }
        }
    }
}

private fun formatWidgetCountdown(diffMillis: Long): String {
    val totalMinutes = (diffMillis.coerceAtLeast(0L) / 60_000L).toInt()
    val hours = totalMinutes / 60
    val mins = totalMinutes % 60
    return when {
        hours > 0 -> "بعد ${hours.toArabicDigits()} س و ${mins.toArabicDigits()} د"
        mins > 0 -> "بعد ${mins.toArabicDigits()} د"
        else -> "الآن"
    }
}
