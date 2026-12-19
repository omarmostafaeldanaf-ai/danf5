package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.toArabicDigits
import com.example.radio.RadioPlayerState
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.LocalAlDanafColors
import kotlin.math.abs

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VintageRadioConsoleCard(
    playerState: RadioPlayerState,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onStop: () -> Unit,
    onPreviousStation: () -> Unit,
    onNextStation: () -> Unit,
    onSelectSleepMinutes: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val extendedColors = LocalAlDanafColors.current
    val isDark = extendedColors.isDark
    val goldAccent = extendedColors.goldAccent
    val primaryColor = MaterialTheme.colorScheme.primary

    // Harmonized palette matching Al-Danaf's Light (Beige/Olive/Gold) & Dark (Black/Emerald/Gold) themes
    val cabinetTop = if (isDark) Color(0xFF152319) else Color(0xFFEEE6D2)
    val cabinetMid = if (isDark) Color(0xFF0E1711) else Color(0xFFE5DAC0)
    val cabinetBot = if (isDark) Color(0xFF09100B) else Color(0xFFDACCA9)
    val grainColor = if (isDark) Color(0xFF233A29) else Color(0xFFB5A47D)

    val bezelAccent = if (isDark) goldAccent else Color(0xFF8C7335)
    val badgeBg = if (isDark) Color(0xFF09110B) else Color(0xFFF6F1E2)
    val badgeText = if (isDark) Color(0xFFD5E8DA) else Color(0xFF243012)
    val grilleBg = if (isDark) Color(0xFF080E0A) else Color(0xFF283416)
    val grilleDotIdle = if (isDark) Color(0xFF334E3B) else Color(0xFF6B7B47)

    // Backlit emerald-olive glass tuning window (iconic Islamic radio warmth in both themes)
    val dialGlassDark = if (isDark) Color(0xFF09160E) else Color(0xFF1A2811)
    val dialGlowGreen = if (isDark) Color(0xFF143C24) else Color(0xFF2D451B)
    val dialTextMain = Color(0xFFFFF8E6)
    val dialTextSub = Color(0xFFD9D4BE)
    val dialGold = if (isDark) Color(0xFFE6C25A) else Color(0xFFE8CA72)
    val liveGreen = if (isDark) Color(0xFF22C55E) else Color(0xFF6AD46B)
    val needleColor = if (isDark) Color(0xFFFF7052) else Color(0xFFFF7A59)

    val dialFraction = remember(playerState.currentStation.id) {
        when (playerState.currentStation.id) {
            "cairo_quran" -> 0.51f // 98.2 FM
            "saudi_quran" -> 0.34f
            "tarateel_live" -> 0.68f
            "radio_hassan_saleh" -> 0.24f
            "radio_hatem_farid" -> 0.78f
            else -> {
                val hash = abs(playerState.currentStation.id.hashCode()) % 100
                0.14f + (hash / 100f) * 0.74f
            }
        }
    }
    val animatedNeedle by animateFloatAsState(
        targetValue = dialFraction,
        animationSpec = spring(dampingRatio = 0.75f, stiffness = 220f),
        label = "radioNeedle"
    )
    val displayFreq = remember(dialFraction, playerState.currentStation.id) {
        if (playerState.currentStation.id == "cairo_quran") {
            "98.2 FM"
        } else {
            val mhz = 88.0f + dialFraction * 20.0f
            String.format(java.util.Locale.US, "%.1f FM", mhz)
        }
    }

    val pulseTransition = rememberInfiniteTransition(label = "vintageRadioAnim")
    val lampPulse by pulseTransition.animateFloat(
        initialValue = 0.74f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(950, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "lampPulse"
    )
    val wavePhase by pulseTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wavePhase"
    )

    Surface(
        shape = RoundedCornerShape(28.dp),
        color = cabinetMid,
        border = BorderStroke(
            width = 1.6.dp,
            brush = Brush.linearGradient(
                colors = listOf(
                    bezelAccent.copy(alpha = 0.85f),
                    primaryColor.copy(alpha = 0.55f),
                    bezelAccent.copy(alpha = 0.85f)
                )
            )
        ),
        shadowElevation = 6.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("radio_player_card")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(cabinetTop, cabinetMid, cabinetBot)
                    )
                )
        ) {
            // Subtle brushed horizontal lines + antique brass corner rivets
            Canvas(modifier = Modifier.matchParentSize()) {
                val w = size.width
                val h = size.height
                val grainStep = 14.dp.toPx()
                var y = grainStep
                while (y < h) {
                    drawLine(
                        color = grainColor.copy(alpha = 0.13f),
                        start = Offset(0f, y),
                        end = Offset(w, y),
                        strokeWidth = 1.dp.toPx()
                    )
                    y += grainStep
                }
                val rivetInset = 14.dp.toPx()
                val rivetRadius = 2.6.dp.toPx()
                listOf(
                    Offset(rivetInset, rivetInset),
                    Offset(w - rivetInset, rivetInset),
                    Offset(rivetInset, h - rivetInset),
                    Offset(w - rivetInset, h - rivetInset)
                ).forEach { center ->
                    drawCircle(color = bezelAccent.copy(alpha = 0.55f), radius = rivetRadius, center = center)
                }
            }

            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val density = LocalDensity.current
                val isCramped = maxWidth < 340.dp || density.fontScale >= 1.38f

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Top Acoustic Grille + Live Lamp + Favorite Button
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = badgeBg.copy(alpha = 0.88f),
                            border = BorderStroke(1.dp, bezelAccent.copy(alpha = 0.4f))
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                            ) {
                                val lampColor = when {
                                    playerState.isPlaying -> primaryColor
                                    playerState.isBuffering -> bezelAccent
                                    else -> if (isDark) Color(0xFF4A5F50) else Color(0xFFA09986)
                                }
                                Box(
                                    modifier = Modifier
                                        .size(9.dp)
                                        .scale(if (playerState.isPlaying || playerState.isBuffering) lampPulse else 1f)
                                        .background(lampColor, CircleShape)
                                )
                                Spacer(modifier = Modifier.width(7.dp))
                                Text(
                                    text = when {
                                        playerState.isBuffering -> "جاري توليف البث..."
                                        playerState.isPlaying -> "على الهواء مباشرة"
                                        else -> "جاهز للتشغيل"
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = badgeText
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            // Mini Acoustic Speaker Grille
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = grilleBg,
                                border = BorderStroke(1.dp, bezelAccent.copy(alpha = 0.45f)),
                                modifier = Modifier
                                    .width(66.dp)
                                    .height(28.dp)
                            ) {
                                Canvas(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 6.dp, vertical = 5.dp)
                                ) {
                                    val cols = 8
                                    val rows = 3
                                    val dx = size.width / (cols - 1).coerceAtLeast(1)
                                    val dy = size.height / (rows - 1).coerceAtLeast(1)
                                    val dotColor = if (playerState.isPlaying) {
                                        dialGold.copy(alpha = 0.72f)
                                    } else {
                                        grilleDotIdle.copy(alpha = 0.75f)
                                    }
                                    for (r in 0 until rows) {
                                        for (c in 0 until cols) {
                                            drawCircle(
                                                color = dotColor,
                                                radius = 1.5.dp.toPx(),
                                                center = Offset(c * dx, r * dy)
                                            )
                                        }
                                    }
                                }
                            }

                            // Console Favorite Heart Toggle
                            Surface(
                                shape = CircleShape,
                                color = badgeBg.copy(alpha = 0.9f),
                                border = BorderStroke(1.dp, bezelAccent.copy(alpha = 0.45f)),
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .clickable(onClick = onToggleFavorite)
                                    .testTag("radio_console_favorite_button")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                                        contentDescription = if (isFavorite) "إزالة من المفضلين" else "إضافة إلى المفضلين",
                                        tint = if (isFavorite) Color(0xFFD94350) else bezelAccent,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }

                // Illuminated Backlit Glass Dial Window
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = dialGlassDark,
                    border = BorderStroke(1.2.dp, bezelAccent.copy(alpha = 0.65f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.verticalGradient(
                                    colors = if (playerState.isPlaying || playerState.isBuffering) {
                                        listOf(
                                            dialGlowGreen.copy(alpha = 0.95f),
                                            dialGlassDark,
                                            dialGlowGreen.copy(alpha = 0.45f)
                                        )
                                    } else {
                                        listOf(dialGlowGreen.copy(alpha = 0.45f), dialGlassDark)
                                    }
                                )
                            )
                            .padding(horizontal = 14.dp, vertical = 12.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            // Analog Tuning Scale & Sliding Needle
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        listOf("88", "92", "96", "98.2", "102", "106").forEach { mark ->
                                            Text(
                                                text = mark,
                                                fontSize = 10.sp,
                                                fontWeight = if (mark == "98.2" && playerState.currentStation.id == "cairo_quran") {
                                                    FontWeight.Bold
                                                } else {
                                                    FontWeight.Normal
                                                },
                                                color = if (mark == "98.2" && playerState.currentStation.id == "cairo_quran") {
                                                    dialGold
                                                } else {
                                                    Color(0xFFB5BFA9)
                                                }
                                            )
                                        }
                                    }

                                    Canvas(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(22.dp)
                                    ) {
                                        val w = size.width
                                        val h = size.height
                                        val baselineY = h * 0.62f

                                        drawLine(
                                            color = dialGold.copy(alpha = 0.38f),
                                            start = Offset(0f, baselineY),
                                            end = Offset(w, baselineY),
                                            strokeWidth = 1.4.dp.toPx()
                                        )

                                        val totalTicks = 30
                                        for (i in 0..totalTicks) {
                                            val x = (i.toFloat() / totalTicks) * w
                                            val isMajor = i % 5 == 0
                                            val tickTop = if (isMajor) baselineY - 7.dp.toPx() else baselineY - 4.dp.toPx()
                                            drawLine(
                                                color = if (isMajor) dialGold.copy(alpha = 0.75f) else Color(0xFF7D8E78),
                                                start = Offset(x, tickTop),
                                                end = Offset(x, baselineY),
                                                strokeWidth = if (isMajor) 1.4.dp.toPx() else 1.dp.toPx()
                                            )
                                        }

                                        val needleX = (animatedNeedle * w).coerceIn(4f, w - 4f)
                                        val activeNeedle = if (playerState.isPlaying || playerState.isBuffering) {
                                            needleColor
                                        } else {
                                            dialGold
                                        }
                                        drawLine(
                                            color = activeNeedle.copy(alpha = 0.35f),
                                            start = Offset(needleX, 0f),
                                            end = Offset(needleX, h),
                                            strokeWidth = 6.dp.toPx(),
                                            cap = StrokeCap.Round
                                        )
                                        drawLine(
                                            color = activeNeedle,
                                            start = Offset(needleX, 1.dp.toPx()),
                                            end = Offset(needleX, h - 1.dp.toPx()),
                                            strokeWidth = 2.2.dp.toPx(),
                                            cap = StrokeCap.Round
                                        )
                                    }
                                }
                            }

                            // Station Title, Frequency & Equalizer Bars
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = playerState.currentStation.nameAr,
                                        fontFamily = AmiriFontFamily,
                                        fontSize = 22.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = dialTextMain,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = playerState.currentStation.subtitleAr,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = dialTextSub,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                Spacer(modifier = Modifier.width(10.dp))

                                Column(
                                    horizontalAlignment = Alignment.End,
                                    verticalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Text(
                                        text = displayFreq,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = dialGold
                                    )
                                    Canvas(
                                        modifier = Modifier
                                            .width(46.dp)
                                            .height(18.dp)
                                    ) {
                                        val barCount = 7
                                        val barW = size.width / (barCount * 1.7f)
                                        val gap = (size.width - barW * barCount) / (barCount - 1)
                                        for (i in 0 until barCount) {
                                            val x = i * (barW + gap)
                                            val factor = if (playerState.isPlaying) {
                                                val s = kotlin.math.sin(
                                                    (wavePhase * 2.0 * Math.PI) + i * 0.95
                                                ).toFloat()
                                                0.28f + 0.72f * ((s + 1f) * 0.5f)
                                            } else if (playerState.isBuffering) {
                                                0.35f
                                            } else {
                                                0.16f
                                            }
                                            val barH = size.height * factor
                                            drawLine(
                                                color = if (playerState.isPlaying) liveGreen else dialGold.copy(alpha = 0.55f),
                                                start = Offset(x + barW / 2f, size.height),
                                                end = Offset(x + barW / 2f, size.height - barH),
                                                strokeWidth = barW,
                                                cap = StrokeCap.Round
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (!playerState.errorMessage.isNullOrBlank()) {
                    Text(
                        text = playerState.errorMessage.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // Tactile Radio Dials & Controls Row matching app primary colors
                val knobColor = if (isDark) Color(0xFF1A2A1F) else MaterialTheme.colorScheme.surface
                val knobIconTint = if (isDark) dialTextMain else primaryColor

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterVertically)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = knobColor,
                        border = BorderStroke(1.2.dp, bezelAccent.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onPreviousStation)
                            .testTag("radio_prev_station_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.SkipPrevious,
                                contentDescription = "المحطة السابقة",
                                tint = knobIconTint,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }

                    // Main Central Play/Pause Button in App Primary Color
                    Surface(
                        shape = RoundedCornerShape(28.dp),
                        color = primaryColor,
                        border = BorderStroke(1.6.dp, bezelAccent.copy(alpha = 0.8f)),
                        shadowElevation = 4.dp,
                        modifier = Modifier
                            .heightIn(min = 52.dp)
                            .clip(RoundedCornerShape(28.dp))
                            .clickable(onClick = onTogglePlayPause)
                            .testTag("radio_play_pause_button")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)
                        ) {
                            val onPrimary = MaterialTheme.colorScheme.onPrimary
                            if (playerState.isBuffering) {
                                CircularProgressIndicator(
                                    color = onPrimary,
                                    strokeWidth = 2.4.dp,
                                    modifier = Modifier.size(20.dp)
                                )
                            } else {
                                Icon(
                                    imageVector = if (playerState.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                    contentDescription = if (playerState.isPlaying) "إيقاف مؤقت" else "استماع الآن",
                                    tint = onPrimary,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = when {
                                    playerState.isBuffering -> "جاري الاتصال..."
                                    playerState.isPlaying -> "إيقاف مؤقت"
                                    else -> "استماع الآن"
                                },
                                fontWeight = FontWeight.Bold,
                                color = onPrimary,
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 2
                            )
                        }
                    }

                    if (playerState.isPlaying || playerState.isBuffering) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.errorContainer,
                            border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                            modifier = Modifier
                                .size(48.dp)
                            .clip(CircleShape)
                                .clickable(onClick = onStop)
                                .testTag("radio_stop_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Stop,
                                    contentDescription = "إيقاف الراديو",
                                    tint = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }

                    Surface(
                        shape = CircleShape,
                        color = knobColor,
                        border = BorderStroke(1.2.dp, bezelAccent.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onNextStation)
                            .testTag("radio_next_station_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.SkipNext,
                                contentDescription = "المحطة التالية",
                                tint = knobIconTint,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }

                // Integrated Sleep Timer Strip
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (isDark) Color(0xFF0A130D) else Color(0xFFF6F1E2).copy(alpha = 0.8f),
                    border = BorderStroke(0.8.dp, bezelAccent.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Bedtime,
                                contentDescription = null,
                                tint = primaryColor,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (playerState.sleepMinutesRemaining != null) {
                                    "مؤقت الإيقاف التلقائي: متبقي ${(playerState.sleepMinutesRemaining ?: 0).toArabicDigits()} دقيقة"
                                } else {
                                    "مؤقت النوم (إيقاف البث تلقائياً):"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = badgeText
                            )
                        }
                        val sleepOptions = listOf(0 to "بدون", 15 to "١٥ د", 30 to "٣٠ د", 60 to "٦٠ د")
                        if (isCramped) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                sleepOptions.chunked(2).forEach { pair ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        pair.forEach { (mins, label) ->
                                            val remaining = playerState.sleepMinutesRemaining
                                            val selected = (mins == 0 && remaining == null) ||
                                                (mins > 0 && remaining != null &&
                                                    remaining <= mins &&
                                                    (mins == 15 || (mins == 30 && remaining > 15) ||
                                                        (mins == 60 && remaining > 30)))
                                            Surface(
                                                shape = RoundedCornerShape(20.dp),
                                                color = if (selected) {
                                                    primaryColor
                                                } else if (isDark) {
                                                    Color(0xFF18261D)
                                                } else {
                                                    Color(0xFFE3D9C0)
                                                },
                                                border = if (selected) null else BorderStroke(
                                                    0.8.dp,
                                                    bezelAccent.copy(alpha = 0.35f)
                                                ),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .heightIn(min = 44.dp)
                                                    .clip(RoundedCornerShape(20.dp))
                                                    .clickable { onSelectSleepMinutes(mins) }
                                            ) {
                                                Box(
                                                    contentAlignment = Alignment.Center,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                                                ) {
                                                    Text(
                                                        text = label,
                                                        style = MaterialTheme.typography.labelMedium,
                                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                                        color = if (selected) MaterialTheme.colorScheme.onPrimary else badgeText
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                sleepOptions.forEach { (mins, label) ->
                                    val remaining = playerState.sleepMinutesRemaining
                                    val selected = (mins == 0 && remaining == null) ||
                                        (mins > 0 && remaining != null &&
                                            remaining <= mins &&
                                            (mins == 15 || (mins == 30 && remaining > 15) ||
                                                (mins == 60 && remaining > 30)))
                                    Surface(
                                        shape = RoundedCornerShape(20.dp),
                                        color = if (selected) {
                                            primaryColor
                                        } else if (isDark) {
                                            Color(0xFF18261D)
                                        } else {
                                            Color(0xFFE3D9C0)
                                        },
                                        border = if (selected) null else BorderStroke(
                                            0.8.dp,
                                            bezelAccent.copy(alpha = 0.35f)
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 42.dp)
                                            .clip(RoundedCornerShape(20.dp))
                                            .clickable { onSelectSleepMinutes(mins) }
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                                        ) {
                                            Text(
                                                text = label,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                                color = if (selected) {
                                                    MaterialTheme.colorScheme.onPrimary
                                                } else {
                                                    badgeText
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            }
        }
    }
}
