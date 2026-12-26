package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.OfflinePin
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.formatAudioDurationAr
import com.example.data.model.toArabicDigits
import com.example.ui.MainViewModel
import com.example.ui.OfflineSurahPlaybackState
import com.example.ui.components.IslamicEightPointStar
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.LocalAlDanafColors

private const val SKIP_STEP_MS = 10_000L

@Composable
fun OfflineSurahPlayerScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit
) {
    val state by viewModel.offlinePlaybackState.collectAsStateWithLifecycle()

    BackHandler(onBack = onBack)

    OfflineSurahPlayerContent(
        state = state,
        onBack = onBack,
        onTogglePlayPause = { viewModel.togglePlayPauseOfflineSurah() },
        onSeekTo = { viewModel.seekOfflineSurahTo(it) },
        onSkipBack = { viewModel.skipOfflineSurahBy(-SKIP_STEP_MS) },
        onSkipForward = { viewModel.skipOfflineSurahBy(SKIP_STEP_MS) },
        onRestart = { viewModel.restartOfflineSurah() },
        onStop = {
            viewModel.stopOfflineSurahPlayback(saveProgress = true)
            onBack()
        }
    )
}

@Composable
fun OfflineSurahPlayerContent(
    state: OfflineSurahPlaybackState,
    onBack: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onSkipBack: () -> Unit,
    onSkipForward: () -> Unit,
    onRestart: () -> Unit,
    onStop: () -> Unit
) {
    val extendedColors = LocalAlDanafColors.current
    val primary = MaterialTheme.colorScheme.primary
    val goldAccent = extendedColors.goldAccent

    var isScrubbing by remember { mutableStateOf(false) }
    var scrubPositionMs by remember { mutableFloatStateOf(0f) }

    val durationMs = state.durationMs.coerceAtLeast(0L)
    val effectivePositionMs = if (isScrubbing) {
        scrubPositionMs.toLong()
    } else {
        state.positionMs.coerceAtLeast(0L)
    }
    val clampedDisplayMs = if (durationMs > 0L) {
        effectivePositionMs.coerceIn(0L, durationMs)
    } else {
        effectivePositionMs
    }
    val remainingMs = (durationMs - clampedDisplayMs).coerceAtLeast(0L)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.surfaceContainerLow,
                        MaterialTheme.colorScheme.background,
                        MaterialTheme.colorScheme.background
                    )
                )
            ),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onBack)
                        .testTag("offline_player_back_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "العودة",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.weight(1f).padding(horizontal = 8.dp)
                ) {
                    Text(
                        text = "مشغل التلاوة",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (state.isOfflineFile) "استماع بدون إنترنت" else "بث مباشر عبر الإنترنت",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Surface(
                    shape = CircleShape,
                    color = if (state.isOfflineFile) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    },
                    modifier = Modifier.size(48.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (state.isOfflineFile) Icons.Default.OfflinePin else Icons.Default.Wifi,
                            contentDescription = if (state.isOfflineFile) "ملف محمل بدون إنترنت" else "عبر الإنترنت",
                            tint = if (state.isOfflineFile) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(28.dp))

            // Ornate Medallion Card
            Surface(
                shape = RoundedCornerShape(32.dp),
                color = extendedColors.mushafPaper,
                border = BorderStroke(1.2.dp, goldAccent.copy(alpha = 0.4f)),
                shadowElevation = 4.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("offline_player_artwork_card")
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 36.dp, horizontal = 24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    IslamicEightPointStar(
                        color = goldAccent.copy(alpha = if (extendedColors.isDark) 0.14f else 0.18f),
                        modifier = Modifier.size(190.dp)
                    )
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = primary.copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, primary.copy(alpha = 0.35f)),
                            modifier = Modifier.size(56.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                if (state.surahId != null) {
                                    Text(
                                        text = state.surahId.toArabicDigits(),
                                        fontFamily = AmiriFontFamily,
                                        fontSize = 22.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = primary
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Default.GraphicEq,
                                        contentDescription = null,
                                        tint = primary
                                    )
                                }
                            }
                        }

                        Text(
                            text = state.surahName.ifBlank { "اختر سورة للاستماع" },
                            fontFamily = AmiriFontFamily,
                            fontSize = 36.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.testTag("offline_player_surah_name")
                        )

                        Text(
                            text = if (state.reciterName.isNotBlank()) {
                                "بصوت ${state.reciterName}"
                            } else {
                                ""
                            },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = primary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.testTag("offline_player_reciter_name")
                        )

                        val metaParts = buildList {
                            if (state.revelationTypeAr.isNotBlank()) add(state.revelationTypeAr)
                            if (state.ayahCount > 0) add("${state.ayahCount.toArabicDigits()} آية")
                        }
                        if (metaParts.isNotEmpty()) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.85f)
                            ) {
                                Text(
                                    text = metaParts.joinToString(" • "),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Resume / Status Chip
            if (state.isResumedFromSaved && state.positionMs >= 2_000L && state.errorMessage == null) {
                Surface(
                    shape = CircleShape,
                    color = goldAccent.copy(alpha = 0.16f),
                    border = BorderStroke(0.8.dp, goldAccent.copy(alpha = 0.45f)),
                    modifier = Modifier.testTag("offline_player_resumed_badge")
                ) {
                    Text(
                        text = "تمت المتابعة من ${formatAudioDurationAr(state.positionMs)}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = goldAccent,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                }
            } else if (state.hasEnded) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = "انتهت السورة • اضغط تشغيل للإعادة من البداية",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                }
            }

            if (state.errorMessage != null) {
                Spacer(modifier = Modifier.height(12.dp))
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("offline_player_error_card")
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = state.errorMessage,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            textAlign = TextAlign.Center
                        )
                        Button(onClick = onTogglePlayPause) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("إعادة المحاولة")
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Timeline / Seek Bar (LTR so audio moves naturally left-to-right)
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    val sliderMax = durationMs.toFloat().coerceAtLeast(1f)
                    val sliderValue = if (durationMs > 0L) {
                        clampedDisplayMs.toFloat().coerceIn(0f, sliderMax)
                    } else {
                        0f
                    }
                    Slider(
                        value = sliderValue,
                        onValueChange = { newVal ->
                            isScrubbing = true
                            scrubPositionMs = newVal
                        },
                        onValueChangeFinished = {
                            if (durationMs > 0L) {
                                onSeekTo(scrubPositionMs.toLong().coerceIn(0L, durationMs))
                            }
                            isScrubbing = false
                        },
                        valueRange = 0f..sliderMax,
                        enabled = durationMs > 0L && state.errorMessage == null,
                        colors = SliderDefaults.colors(
                            thumbColor = primary,
                            activeTrackColor = primary,
                            inactiveTrackColor = primary.copy(alpha = 0.22f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("offline_player_timeline")
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = formatAudioDurationAr(clampedDisplayMs),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.testTag("offline_player_elapsed_time")
                        )
                        Text(
                            text = if (durationMs > 0L) {
                                "-${formatAudioDurationAr(remainingMs)}"
                            } else {
                                "--:--"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = if (durationMs > 0L) {
                                formatAudioDurationAr(durationMs)
                            } else {
                                "--:--"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.testTag("offline_player_total_time")
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Transport Controls (LTR layout so rewind is left, forward is right)
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onRestart,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("offline_player_restart_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.RestartAlt,
                            contentDescription = "البدء من أول السورة",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(26.dp)
                        )
                    }

                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier
                            .size(54.dp)
                            .clip(CircleShape)
                            .clickable(enabled = state.surahId != null, onClick = onSkipBack)
                            .testTag("offline_player_replay_10")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Replay10,
                                contentDescription = "رجوع ١٠ ثوانٍ",
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }

                    Surface(
                        shape = CircleShape,
                        color = primary,
                        shadowElevation = 6.dp,
                        modifier = Modifier
                            .size(78.dp)
                            .clip(CircleShape)
                            .clickable(enabled = state.surahId != null, onClick = onTogglePlayPause)
                            .testTag("offline_player_play_pause")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (state.isBuffering && state.errorMessage == null) {
                                CircularProgressIndicator(
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    strokeWidth = 3.dp,
                                    modifier = Modifier.size(30.dp)
                                )
                            } else {
                                Icon(
                                    imageVector = if (state.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                    contentDescription = if (state.isPlaying) "إيقاف مؤقت" else "تشغيل",
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(40.dp)
                                )
                            }
                        }
                    }

                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier
                            .size(54.dp)
                            .clip(CircleShape)
                            .clickable(enabled = state.surahId != null, onClick = onSkipForward)
                            .testTag("offline_player_forward_10")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Forward10,
                                contentDescription = "تقديم ١٠ ثوانٍ",
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }

                    IconButton(
                        onClick = onStop,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("offline_player_stop_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Stop,
                            contentDescription = "حفظ الموضع وإيقاف المشغل",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            Text(
                text = "يتم حفظ موضع التوقف تلقائياً لتستكمل السورة من نفس المكان لاحقاً",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        }
    }
}
