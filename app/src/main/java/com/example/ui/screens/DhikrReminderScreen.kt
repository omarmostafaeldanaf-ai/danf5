package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.DHIKR_INTERVAL_PRESETS
import com.example.data.model.DhikrReminderCategory
import com.example.data.model.DhikrReminderConfig
import com.example.data.model.DhikrReminderEngine
import com.example.data.model.DhikrReminderMode
import com.example.data.model.DhikrReminderPhrase
import com.example.data.model.toArabicDigits
import android.speech.tts.TextToSpeech
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.VoiceOverOff
import com.example.dhikr.DhikrReminderScheduler
import com.example.dhikr.DhikrVoiceSpeaker
import com.example.ui.MainViewModel
import com.example.ui.components.OutlinedPillButton
import com.example.ui.components.PillButton
import com.example.ui.components.floatingNavBottomPadding
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.AmiriQuranFontFamily
import com.example.ui.theme.LocalAlDanafColors
import kotlinx.coroutines.delay

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DhikrReminderScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val config by viewModel.dhikrReminderConfig.collectAsStateWithLifecycle()
    val cachedAudioIds by viewModel.cachedDhikrAudioIds.collectAsStateWithLifecycle()
    val downloadProgress by viewModel.dhikrAudioDownloadProgress.collectAsStateWithLifecycle()
    val colors = LocalAlDanafColors.current
    val bottomPadding = floatingNavBottomPadding(108.dp)
    val fontScale = LocalDensity.current.fontScale

    var selectedCategory by remember { mutableStateOf(DhikrReminderCategory.ALL) }
    var searchQuery by remember { mutableStateOf("") }
    var customMinutesInput by remember(config.intervalMinutes) {
        mutableStateOf(config.safeIntervalMinutes.toString())
    }
    var showAddCustomDialog by remember { mutableStateOf(false) }
    var statusFeedback by remember { mutableStateOf<String?>(null) }
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var arabicTtsAvailable by remember { mutableStateOf<Boolean?>(DhikrVoiceSpeaker.arabicTtsSupported) }

    LaunchedEffect(Unit) {
        DhikrVoiceSpeaker.checkArabicTtsAvailability(context) { available ->
            arabicTtsAvailable = available
        }
    }

    LaunchedEffect(config.isEnabled, config.nextTriggerAtMillis) {
        while (true) {
            nowMillis = System.currentTimeMillis()
            delay(15_000L)
        }
    }

    var notificationsGranted by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                    PackageManager.PERMISSION_GRANTED
            } else {
                true
            }
        )
    }

    var pendingActionAfterNotif by remember { mutableStateOf<(() -> Unit)?>(null) }
    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        notificationsGranted = granted
        val action = pendingActionAfterNotif
        pendingActionAfterNotif = null
        if (granted) {
            action?.invoke()
        } else {
            statusFeedback = "يرجى السماح بالإشعارات من إعدادات الجهاز ليصلك تذكير الذكر"
        }
    }

    fun runWithNotificationPermission(action: () -> Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !notificationsGranted) {
            pendingActionAfterNotif = action
            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            action()
        }
    }

    val exactAlarmAllowed = remember(config.isEnabled) {
        DhikrReminderScheduler.canScheduleExact(context)
    }

    val allPhrases = remember(config.customPhrases) {
        config.allAvailablePhrases()
    }
    val filteredPhrases = remember(allPhrases, selectedCategory, searchQuery) {
        val q = searchQuery.trim()
        allPhrases.filter { item ->
            val catOk = selectedCategory == DhikrReminderCategory.ALL || item.category == selectedCategory
            val queryOk = q.isEmpty() ||
                item.shortTitleAr.contains(q) ||
                item.textAr.contains(q) ||
                item.virtueAr.contains(q)
            catOk && queryOk
        }
    }

    val dueStepPair = remember(config) { config.currentDueStepAndPhrase() }
    val sequencePhrases = remember(config) { config.resolvedSequencePhrases() }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        val isCramped = maxWidth < 360.dp || fontScale >= 1.35f
        val stackModes = maxWidth < 340.dp || fontScale >= 1.5f

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 680.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("dhikr_reminder_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "رجوع",
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "تذكير الأذكار الدوري",
                            fontFamily = AmiriFontFamily,
                            fontSize = if (isCramped) 24.sp else 28.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "اختر ذكرك ومدتك، أو فعّل التناوب المتسلسل بين الأذكار",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2
                        )
                    }
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("dhikr_reminder_lazy_list"),
                    contentPadding = PaddingValues(
                        start = if (isCramped) 12.dp else 16.dp,
                        end = if (isCramped) 12.dp else 16.dp,
                        top = 4.dp,
                        bottom = bottomPadding
                    ),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // 1. Active Status & Live Next Dhikr Card
                    item(key = "status_card") {
                        Surface(
                            shape = RoundedCornerShape(26.dp),
                            color = if (config.isEnabled) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                            } else {
                                MaterialTheme.colorScheme.surface
                            },
                            border = BorderStroke(
                                width = if (config.isEnabled) 1.5.dp else 1.dp,
                                color = if (config.isEnabled) {
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
                                } else {
                                    colors.mushafFrame.copy(alpha = 0.3f)
                                }
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Surface(
                                            shape = CircleShape,
                                            color = if (config.isEnabled) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.surfaceContainerHigh
                                            },
                                            modifier = Modifier.size(44.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = if (config.isEnabled) {
                                                        Icons.Default.NotificationsActive
                                                    } else {
                                                        Icons.Default.NotificationsOff
                                                    },
                                                    contentDescription = "حالة تذكير الأذكار",
                                                    tint = if (config.isEnabled) {
                                                        MaterialTheme.colorScheme.onPrimary
                                                    } else {
                                                        MaterialTheme.colorScheme.onSurfaceVariant
                                                    },
                                                    modifier = Modifier.size(22.dp)
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column {
                                            Text(
                                                text = if (config.isEnabled) "التذكير الدوري مفعّل" else "تفعيل التذكير الدوري",
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            val countdownText = if (config.isEnabled && config.nextTriggerAtMillis > nowMillis) {
                                                " • القادم ${DhikrReminderEngine.formatRelativeCountdownAr(config.nextTriggerAtMillis, nowMillis)}"
                                            } else {
                                                ""
                                            }
                                            Text(
                                                text = "${DhikrReminderEngine.formatIntervalAr(config.safeIntervalMinutes)} • ${config.mode.labelAr}$countdownText",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.width(8.dp))

                                    Switch(
                                        checked = config.isEnabled,
                                        onCheckedChange = { enable ->
                                            if (enable) {
                                                viewModel.setDhikrReminderEnabled(true)
                                                statusFeedback = "تم تفعيل التذكير الدوري (${DhikrReminderEngine.formatIntervalAr(config.safeIntervalMinutes)})"
                                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !notificationsGranted) {
                                                    runWithNotificationPermission {}
                                                }
                                            } else {
                                                viewModel.setDhikrReminderEnabled(false)
                                                statusFeedback = "تم إيقاف التذكير الدوري"
                                            }
                                        },
                                        modifier = Modifier.testTag("dhikr_reminder_enable_switch")
                                    )
                                }

                                // Preview of upcoming Dhikr
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = colors.mushafPaper,
                                    border = BorderStroke(1.dp, colors.mushafFrame.copy(alpha = 0.25f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(
                                                modifier = Modifier.weight(1f),
                                                verticalArrangement = Arrangement.spacedBy(3.dp)
                                            ) {
                                                Text(
                                                    text = if (config.mode == DhikrReminderMode.SEQUENCE) {
                                                        "الذكر القادم (${(dueStepPair.first + 1).toArabicDigits()} من ${sequencePhrases.size.toArabicDigits()}):"
                                                    } else {
                                                        "الذكر المختار للتذكير:"
                                                    },
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                                Text(
                                                    text = dueStepPair.second.shortTitleAr,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                                val duePhrase = dueStepPair.second
                                                val dueOffline = duePhrase.bundledRawName != null || duePhrase.id in cachedAudioIds
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = if (duePhrase.hasSheikhAudio) {
                                                            Icons.Default.GraphicEq
                                                        } else {
                                                            Icons.Default.RecordVoiceOver
                                                        },
                                                        contentDescription = null,
                                                        tint = MaterialTheme.colorScheme.primary,
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                    Text(
                                                        text = if (duePhrase.hasSheikhAudio) {
                                                            val suffix = if (dueOffline) " • أوفلاين ✓" else " • يُحفظ تلقائياً"
                                                            "بصوت ${duePhrase.audioReciterAr}$suffix"
                                                        } else {
                                                            "نطق صوتي تلقائي"
                                                        },
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.primary,
                                                        fontWeight = FontWeight.Medium
                                                    )
                                                }
                                            }
                                            IconButton(
                                                onClick = {
                                                    viewModel.previewCurrentDhikrVoice()
                                                    statusFeedback = if (dueStepPair.second.hasSheikhAudio) {
                                                        "جاري تشغيل الذكر بصوت ${dueStepPair.second.audioReciterAr}..."
                                                    } else {
                                                        "جاري نطق الذكر بالصوت..."
                                                    }
                                                },
                                                modifier = Modifier.testTag("dhikr_preview_voice_button")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                                    contentDescription = "سماع الذكر بالصوت",
                                                    tint = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                        }
                                        Text(
                                            text = dueStepPair.second.textAr,
                                            fontFamily = AmiriQuranFontFamily,
                                            fontSize = 19.sp,
                                            lineHeight = 32.sp,
                                            color = MaterialTheme.colorScheme.onBackground,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                }

                                // Voice Speech, Notification Chime & Quiet Hours Row
                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = if (config.voiceEnabled) {
                                            MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                                        } else {
                                            MaterialTheme.colorScheme.surfaceContainerHigh
                                        },
                                        border = BorderStroke(
                                            1.dp,
                                            if (config.voiceEnabled) {
                                                MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                                            } else {
                                                MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                                            }
                                        ),
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .clip(CircleShape)
                                            .clickable { viewModel.setDhikrReminderVoiceEnabled(!config.voiceEnabled) }
                                            .testTag("dhikr_voice_toggle")
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (config.voiceEnabled) Icons.Default.RecordVoiceOver else Icons.Default.VoiceOverOff,
                                                contentDescription = "نطق الذكر بالصوت",
                                                tint = if (config.voiceEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = if (config.voiceEnabled) "نطق الذكر بالصوت: مفعّل" else "نطق الذكر بالصوت: متوقف",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                    Surface(
                                        shape = CircleShape,
                                        color = if (config.soundEnabled) {
                                            MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                                        } else {
                                            MaterialTheme.colorScheme.surfaceContainerHigh
                                        },
                                        border = BorderStroke(
                                            1.dp,
                                            if (config.soundEnabled) {
                                                MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                                            } else {
                                                MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                                            }
                                        ),
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .clip(CircleShape)
                                            .clickable { viewModel.setDhikrReminderSoundEnabled(!config.soundEnabled) }
                                            .testTag("dhikr_sound_toggle")
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (config.soundEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                                                contentDescription = "صوت الإشعار",
                                                tint = if (config.soundEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = if (config.soundEnabled) "الإشعار بصوت" else "إشعار صامت",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }

                                    Surface(
                                        shape = CircleShape,
                                        color = if (config.quietHoursEnabled) {
                                            MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                                        } else {
                                            MaterialTheme.colorScheme.surfaceContainerHigh
                                        },
                                        border = BorderStroke(
                                            1.dp,
                                            if (config.quietHoursEnabled) {
                                                MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                                            } else {
                                                MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                                            }
                                        ),
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .clip(CircleShape)
                                            .clickable { viewModel.setDhikrReminderQuietHours(!config.quietHoursEnabled) }
                                            .testTag("dhikr_quiet_hours_toggle")
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.NightsStay,
                                                contentDescription = "هدوء الليل",
                                                tint = if (config.quietHoursEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = if (config.quietHoursEnabled) "هدوء الليل (١١م-٥ص) مفعّل" else "هدوء الليل: متوقف",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                }

                                PillButton(
                                    text = if (config.mode == DhikrReminderMode.SEQUENCE) {
                                        "تجربة الإشعار وصوت الذكر التالي الآن"
                                    } else {
                                        "تجربة الإشعار وصوت الذكر الآن"
                                    },
                                    icon = Icons.Default.PlayArrow,
                                    onClick = {
                                        runWithNotificationPermission {
                                            viewModel.sendTestDhikrReminderNow()
                                            statusFeedback = if (config.mode == DhikrReminderMode.SEQUENCE) {
                                                "تم إرسال الإشعار وتشغيل الذكر وتقديم الدور للتالي"
                                            } else {
                                                "تم إرسال الإشعار وتشغيل الذكر الآن"
                                            }
                                        }
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("dhikr_reminder_test_button")
                                )

                                val uncachedSheikhCount = remember(allPhrases, cachedAudioIds) {
                                    allPhrases.count {
                                        it.audioUrls.isNotEmpty() && it.bundledRawName == null && it.id !in cachedAudioIds
                                    }
                                }

                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    border = BorderStroke(1.dp, colors.mushafFrame.copy(alpha = 0.25f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = if (uncachedSheikhCount == 0) {
                                                Icons.Default.CloudDone
                                            } else {
                                                Icons.Default.CloudDownload
                                            },
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = downloadProgress ?: if (uncachedSheikhCount == 0) {
                                                    "جميع تسجيلات الشيوخ محفوظة للعمل بدون إنترنت ✓"
                                                } else {
                                                    "تسجيلات حقيقية بصوت الشيخ حمد الدريهم ومشاري العفاسي"
                                                },
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            if (uncachedSheikhCount > 0 && downloadProgress == null) {
                                                Text(
                                                    text = "٨ أذكار رئيسية مدمجة، وتبقّى ${uncachedSheikhCount.toArabicDigits()} للتحميل أوفلاين",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                        if (uncachedSheikhCount > 0) {
                                            Spacer(modifier = Modifier.width(8.dp))
                                            OutlinedPillButton(
                                                text = "تحميل الكل",
                                                onClick = { viewModel.downloadAllSheikhDhikrAudio() },
                                                modifier = Modifier.testTag("dhikr_prefetch_audio_button")
                                            )
                                        }
                                    }
                                }

                                val needsTtsOnCurrent = !dueStepPair.second.hasSheikhAudio ||
                                    config.customPhrases.isNotEmpty()
                                if (config.voiceEnabled && arabicTtsAvailable == false && needsTtsOnCurrent) {
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = colors.goldAccent.copy(alpha = 0.16f),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.WarningAmber,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = "حزمة النطق العربي غير مثبتة للأذكار الخاصة. ثبّتها ليقرأها الهاتف بالصوت.",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            OutlinedPillButton(
                                                text = "تثبيت",
                                                onClick = {
                                                    runCatching {
                                                        context.startActivity(
                                                            Intent(TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA)
                                                        )
                                                    }.onFailure {
                                                        runCatching {
                                                            context.startActivity(Intent("com.android.settings.TTS_SETTINGS"))
                                                        }
                                                    }
                                                }
                                            )
                                        }
                                    }
                                }

                                statusFeedback?.let { msg ->
                                    Text(
                                        text = msg,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }

                                if (!notificationsGranted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = "فعّل إذن الإشعارات ليظهر لك التذكير على الشاشة",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onErrorContainer,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            OutlinedPillButton(
                                                text = "السماح",
                                                onClick = {
                                                    notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                                }
                                            )
                                        }
                                    }
                                }

                                if (config.isEnabled && !exactAlarmAllowed && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = colors.goldAccent.copy(alpha = 0.16f),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.WarningAmber,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = "لضمان دقة التوقيت في الدقيقة المحددة، اسمح للتطبيق بضبط المنبهات الدقيقة.",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            OutlinedPillButton(
                                                text = "تفعيل",
                                                onClick = {
                                                    runCatching {
                                                        val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                                                            data = Uri.parse("package:${context.packageName}")
                                                        }
                                                        context.startActivity(intent)
                                                    }
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 2. Interval Picker Card (Presets + Any Custom Duration)
                    item(key = "interval_card") {
                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Schedule,
                                            contentDescription = "مدة التذكير",
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "مدة التكرار",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.primaryContainer
                                    ) {
                                        Text(
                                            text = DhikrReminderEngine.formatIntervalAr(config.safeIntervalMinutes),
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier
                                                .padding(horizontal = 12.dp, vertical = 6.dp)
                                                .testTag("dhikr_interval_badge")
                                        )
                                    }
                                }

                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    DHIKR_INTERVAL_PRESETS.forEach { preset ->
                                        val selected = config.safeIntervalMinutes == preset.minutes
                                        Surface(
                                            shape = CircleShape,
                                            color = if (selected) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.surfaceContainerHigh
                                            },
                                            border = if (selected) null else BorderStroke(
                                                1.dp,
                                                MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                                            ),
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .clip(CircleShape)
                                                .clickable {
                                                    viewModel.setDhikrReminderInterval(preset.minutes)
                                                    customMinutesInput = preset.minutes.toString()
                                                }
                                                .testTag("dhikr_preset_${preset.minutes}")
                                        ) {
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                                            ) {
                                                Text(
                                                    text = preset.labelAr,
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                    color = if (selected) {
                                                        MaterialTheme.colorScheme.onPrimary
                                                    } else {
                                                        MaterialTheme.colorScheme.onSurface
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }

                                // Custom minutes stepper + direct custom entry
                                Text(
                                    text = "أو حدد أي مدة مخصصة بالدقائق (من دقيقة إلى ١٢ ساعة):",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(CircleShape)
                                            .clickable {
                                                val next = (config.safeIntervalMinutes - 1).coerceAtLeast(DhikrReminderConfig.MIN_INTERVAL_MINUTES)
                                                viewModel.setDhikrReminderInterval(next)
                                                customMinutesInput = next.toString()
                                            }
                                            .testTag("dhikr_interval_minus")
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(Icons.Default.Remove, contentDescription = "إنقاص دقيقة")
                                        }
                                    }

                                    OutlinedTextField(
                                        value = customMinutesInput,
                                        onValueChange = { raw ->
                                            val digitsOnly = raw.filter { it.isDigit() }.take(3)
                                            customMinutesInput = digitsOnly
                                            val parsed = digitsOnly.toIntOrNull()
                                            if (parsed != null && parsed >= DhikrReminderConfig.MIN_INTERVAL_MINUTES) {
                                                viewModel.setDhikrReminderInterval(parsed)
                                            }
                                        },
                                        singleLine = true,
                                        label = { Text("بالدقائق") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("dhikr_custom_minutes_input")
                                    )

                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(CircleShape)
                                            .clickable {
                                                val next = (config.safeIntervalMinutes + 1).coerceAtMost(DhikrReminderConfig.MAX_INTERVAL_MINUTES)
                                                viewModel.setDhikrReminderInterval(next)
                                                customMinutesInput = next.toString()
                                            }
                                            .testTag("dhikr_interval_plus")
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(Icons.Default.Add, contentDescription = "زيادة دقيقة")
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 3. Mode Switcher Card (Single Fixed vs Sequential Rotation)
                    item(key = "mode_card") {
                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.Repeat,
                                        contentDescription = "طريقة التذكير",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "نظام الأذكار في التذكير",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                val modePill: @Composable (DhikrReminderMode, Modifier) -> Unit = { modeOption, mod ->
                                    val selected = config.mode == modeOption
                                    Surface(
                                        shape = RoundedCornerShape(20.dp),
                                        color = if (selected) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.surfaceContainerHigh
                                        },
                                        modifier = mod
                                            .heightIn(min = 48.dp)
                                            .clip(RoundedCornerShape(20.dp))
                                            .clickable { viewModel.setDhikrReminderMode(modeOption) }
                                            .testTag("dhikr_mode_${modeOption.id}")
                                    ) {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.Center,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                        ) {
                                            Text(
                                                text = modeOption.labelAr,
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold,
                                                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                                textAlign = TextAlign.Center
                                            )
                                        }
                                    }
                                }

                                if (stackModes) {
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        DhikrReminderMode.entries.forEach { m ->
                                            modePill(m, Modifier.fillMaxWidth())
                                        }
                                    }
                                } else {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        DhikrReminderMode.entries.forEach { m ->
                                            modePill(m, Modifier.weight(1f))
                                        }
                                    }
                                }

                                Text(
                                    text = config.mode.descriptionAr,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    // 4. Sequential Rotation Queue Card (only in SEQUENCE mode)
                    if (config.mode == DhikrReminderMode.SEQUENCE) {
                        item(key = "sequence_header") {
                            Surface(
                                shape = RoundedCornerShape(24.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.2.dp, colors.goldAccent.copy(alpha = 0.45f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("dhikr_sequence_queue_card")
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "ترتيب الأذكار المتتالية (${sequencePhrases.size.toArabicDigits()})",
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = "في كل مدة (${DhikrReminderEngine.formatIntervalAr(config.safeIntervalMinutes).removePrefix("كل ")}) ينتقل التذكير تلقائياً للذكر التالي ثم يعود من البداية",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }

                                    sequencePhrases.forEachIndexed { idx, phrase ->
                                        val isNextUp = idx == dueStepPair.first
                                        val intervalOffsetMinutes = (idx + 1) * config.safeIntervalMinutes
                                        val stepLabel = when (idx) {
                                            0 -> "أول مدة"
                                            1 -> "المدة الثانية"
                                            2 -> "المدة الثالثة"
                                            else -> "الخطوة ${(idx + 1).toArabicDigits()}"
                                        }

                                        Surface(
                                            shape = RoundedCornerShape(18.dp),
                                            color = if (isNextUp) {
                                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                                            } else {
                                                MaterialTheme.colorScheme.surfaceContainerLow
                                            },
                                            border = BorderStroke(
                                                width = if (isNextUp) 1.5.dp else 1.dp,
                                                color = if (isNextUp) {
                                                    MaterialTheme.colorScheme.primary
                                                } else {
                                                    MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                                                }
                                            ),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("dhikr_seq_item_$idx")
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(12.dp),
                                                verticalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.SpaceBetween
                                                ) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        modifier = Modifier.weight(1f)
                                                    ) {
                                                        Surface(
                                                            shape = CircleShape,
                                                            color = if (isNextUp) MaterialTheme.colorScheme.primary else colors.goldAccent.copy(alpha = 0.22f),
                                                            modifier = Modifier.size(30.dp)
                                                        ) {
                                                            Box(contentAlignment = Alignment.Center) {
                                                                Text(
                                                                    text = (idx + 1).toArabicDigits(),
                                                                    style = MaterialTheme.typography.labelLarge,
                                                                    fontWeight = FontWeight.Bold,
                                                                    color = if (isNextUp) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                                                )
                                                            }
                                                        }
                                                        Spacer(modifier = Modifier.width(8.dp))
                                                        Column(modifier = Modifier.weight(1f)) {
                                                            Text(
                                                                text = if (isNextUp) "$stepLabel • القادم الآن" else "$stepLabel • ${DhikrReminderEngine.formatIntervalAr(intervalOffsetMinutes).replace("كل ", "بعد ")}",
                                                                style = MaterialTheme.typography.labelSmall,
                                                                color = if (isNextUp) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                                fontWeight = if (isNextUp) FontWeight.Bold else FontWeight.Normal
                                                            )
                                                            Text(
                                                                text = phrase.shortTitleAr,
                                                                style = MaterialTheme.typography.titleSmall,
                                                                fontWeight = FontWeight.Bold,
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis
                                                            )
                                                        }
                                                    }

                                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                                        IconButton(
                                                            onClick = { viewModel.moveDhikrInSequence(idx, idx - 1) },
                                                            enabled = idx > 0,
                                                            modifier = Modifier.testTag("dhikr_seq_up_$idx")
                                                        ) {
                                                            Icon(
                                                                imageVector = Icons.Default.ArrowUpward,
                                                                contentDescription = "تقديم للأعلى",
                                                                modifier = Modifier.size(18.dp)
                                                            )
                                                        }
                                                        IconButton(
                                                            onClick = { viewModel.moveDhikrInSequence(idx, idx + 1) },
                                                            enabled = idx < sequencePhrases.lastIndex,
                                                            modifier = Modifier.testTag("dhikr_seq_down_$idx")
                                                        ) {
                                                            Icon(
                                                                imageVector = Icons.Default.ArrowDownward,
                                                                contentDescription = "تأخير للأسفل",
                                                                modifier = Modifier.size(18.dp)
                                                            )
                                                        }
                                                        if (sequencePhrases.size > 1) {
                                                            IconButton(
                                                                onClick = { viewModel.removeDhikrFromSequenceAt(idx) },
                                                                modifier = Modifier.testTag("dhikr_seq_remove_$idx")
                                                            ) {
                                                                Icon(
                                                                    imageVector = Icons.Default.Close,
                                                                    contentDescription = "إزالة من القائمة",
                                                                    tint = MaterialTheme.colorScheme.error,
                                                                    modifier = Modifier.size(18.dp)
                                                                )
                                                            }
                                                        }
                                                    }
                                                }

                                                Text(
                                                    text = phrase.textAr,
                                                    fontFamily = AmiriQuranFontFamily,
                                                    fontSize = 16.sp,
                                                    lineHeight = 26.sp,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis
                                                )

                                                if (!isNextUp) {
                                                    TextButton(
                                                        onClick = { viewModel.setDhikrSequenceNextStep(idx) },
                                                        modifier = Modifier.heightIn(min = 48.dp)
                                                    ) {
                                                        Text("ابدأ الدور من هذا الذكر")
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 5. Catalog Search, Category Filters & Custom Dhikr Button
                    item(key = "catalog_controls") {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (config.mode == DhikrReminderMode.SEQUENCE) {
                                            "أضف أذكاراً إلى سلسلة التناوب"
                                        } else {
                                            "اختر الذكر المراد التذكير به"
                                        },
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "مكتبة شاملة (${allPhrases.size.toArabicDigits()} ذكراً) مع إمكانية إضافة ذكر خاص بك",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                OutlinedPillButton(
                                    text = "إضافة ذكر خاص",
                                    icon = Icons.Default.Add,
                                    onClick = { showAddCustomDialog = true },
                                    modifier = Modifier.testTag("dhikr_add_custom_button")
                                )
                            }

                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                placeholder = { Text("ابحث: الصلاة على النبي، استغفار، حوقلة...") },
                                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                                trailingIcon = {
                                    if (searchQuery.isNotEmpty()) {
                                        IconButton(onClick = { searchQuery = "" }) {
                                            Icon(Icons.Default.Close, contentDescription = "مسح البحث")
                                        }
                                    }
                                },
                                singleLine = true,
                                shape = CircleShape,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("dhikr_catalog_search")
                            )

                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(DhikrReminderCategory.entries) { category ->
                                    val selected = selectedCategory == category
                                    Surface(
                                        shape = CircleShape,
                                        color = if (selected) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.surface
                                        },
                                        border = if (selected) null else BorderStroke(
                                            1.dp,
                                            MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                                        ),
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .clip(CircleShape)
                                            .clickable { selectedCategory = category }
                                            .testTag("dhikr_cat_${category.id}")
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                                        ) {
                                            Text(
                                                text = category.labelAr,
                                                style = MaterialTheme.typography.labelLarge,
                                                color = if (selected) {
                                                    MaterialTheme.colorScheme.onPrimary
                                                } else {
                                                    MaterialTheme.colorScheme.onSurface
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 6. Phrase List Cards
                    if (filteredPhrases.isEmpty()) {
                        item(key = "empty_catalog") {
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = MaterialTheme.colorScheme.surface,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = if (selectedCategory == DhikrReminderCategory.CUSTOM) {
                                            "لم تضف أذكاراً خاصة بعد — اضغط \"إضافة ذكر خاص\""
                                        } else {
                                            "لا توجد نتائج مطابقة للبحث"
                                        },
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    } else {
                        itemsIndexed(
                            items = filteredPhrases,
                            key = { _, item -> item.id }
                        ) { _, phrase ->
                            val isSelectedSingle = config.mode == DhikrReminderMode.SINGLE &&
                                config.singleDhikrId == phrase.id
                            val sequencePositions = config.sequenceDhikrIds.mapIndexedNotNull { idx, id ->
                                if (id == phrase.id) idx + 1 else null
                            }
                            val isInSequence = config.mode == DhikrReminderMode.SEQUENCE && sequencePositions.isNotEmpty()
                            val highlighted = isSelectedSingle || isInSequence

                            Surface(
                                shape = RoundedCornerShape(22.dp),
                                color = if (highlighted) {
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                } else {
                                    MaterialTheme.colorScheme.surface
                                },
                                border = BorderStroke(
                                    width = if (highlighted) 1.5.dp else 1.dp,
                                    color = if (highlighted) {
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.75f)
                                    } else {
                                        colors.mushafFrame.copy(alpha = 0.28f)
                                    }
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(22.dp))
                                    .clickable {
                                        if (config.mode == DhikrReminderMode.SINGLE) {
                                            viewModel.selectSingleDhikrReminder(phrase.id)
                                        } else {
                                            viewModel.toggleDhikrInSequence(phrase.id)
                                        }
                                    }
                                    .testTag("dhikr_phrase_card_${phrase.id}")
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Surface(
                                                shape = CircleShape,
                                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                                            ) {
                                                Text(
                                                    text = phrase.category.labelAr,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                                )
                                            }
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = phrase.shortTitleAr,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }

                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            if (phrase.isCustom) {
                                                IconButton(
                                                    onClick = { viewModel.deleteCustomDhikrReminderPhrase(phrase.id) },
                                                    modifier = Modifier.testTag("dhikr_delete_custom_${phrase.id}")
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.DeleteOutline,
                                                        contentDescription = "حذف الذكر المخصص",
                                                        tint = MaterialTheme.colorScheme.error,
                                                        modifier = Modifier.size(20.dp)
                                                    )
                                                }
                                            }

                                            if (isSelectedSingle) {
                                                Surface(
                                                    shape = CircleShape,
                                                    color = MaterialTheme.colorScheme.primary
                                                ) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Default.Check,
                                                            contentDescription = "مُختار",
                                                            tint = MaterialTheme.colorScheme.onPrimary,
                                                            modifier = Modifier.size(15.dp)
                                                        )
                                                        Spacer(modifier = Modifier.width(4.dp))
                                                        Text(
                                                            text = "مُختار",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = MaterialTheme.colorScheme.onPrimary
                                                        )
                                                    }
                                                }
                                            } else if (config.mode == DhikrReminderMode.SEQUENCE) {
                                                if (isInSequence) {
                                                    Surface(
                                                        shape = CircleShape,
                                                        color = MaterialTheme.colorScheme.primary
                                                    ) {
                                                        Text(
                                                            text = "في السلسلة (${sequencePositions.joinToString("،") { it.toArabicDigits() }})",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            fontWeight = FontWeight.Bold,
                                                            color = MaterialTheme.colorScheme.onPrimary,
                                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                                        )
                                                    }
                                                } else {
                                                    Surface(
                                                        shape = CircleShape,
                                                        color = MaterialTheme.colorScheme.surfaceContainerHigh
                                                    ) {
                                                        Text(
                                                            text = "+ أضف للدور",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = MaterialTheme.colorScheme.primary,
                                                            fontWeight = FontWeight.Bold,
                                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    Text(
                                        text = phrase.textAr,
                                        fontFamily = AmiriQuranFontFamily,
                                        fontSize = 18.sp,
                                        lineHeight = 30.sp,
                                        color = MaterialTheme.colorScheme.onBackground
                                    )

                                    val isOfflineReady = phrase.bundledRawName != null || phrase.id in cachedAudioIds
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(
                                                imageVector = if (phrase.hasSheikhAudio) {
                                                    Icons.Default.GraphicEq
                                                } else {
                                                    Icons.Default.RecordVoiceOver
                                                },
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Text(
                                                text = if (phrase.hasSheikhAudio) {
                                                    val tag = if (isOfflineReady) " • أوفلاين" else ""
                                                    "بصوت ${phrase.audioReciterAr}$tag"
                                                } else {
                                                    "نطق صوتي تلقائي"
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        IconButton(
                                            onClick = {
                                                viewModel.previewDhikrPhraseVoice(phrase)
                                                statusFeedback = if (phrase.hasSheikhAudio) {
                                                    "جاري تشغيل ${phrase.shortTitleAr} بصوت ${phrase.audioReciterAr}..."
                                                } else {
                                                    "جاري نطق ${phrase.shortTitleAr}..."
                                                }
                                            },
                                            modifier = Modifier.testTag("dhikr_phrase_play_${phrase.id}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                                contentDescription = "سماع ${phrase.shortTitleAr}",
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        if (phrase.virtueAr.isNotBlank()) {
                                            Text(
                                                text = phrase.virtueAr,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.weight(1f)
                                            )
                                        } else {
                                            Spacer(modifier = Modifier.weight(1f))
                                        }

                                        if (config.mode == DhikrReminderMode.SEQUENCE && isInSequence) {
                                            Spacer(modifier = Modifier.width(8.dp))
                                            TextButton(
                                                onClick = { viewModel.appendDhikrToSequence(phrase.id) },
                                                modifier = Modifier.heightIn(min = 48.dp)
                                            ) {
                                                Text("+ تكرار في السلسلة")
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

    if (showAddCustomDialog) {
        AddCustomDhikrDialog(
            onDismiss = { showAddCustomDialog = false },
            onSave = { title, text, virtue ->
                viewModel.addCustomDhikrReminderPhrase(title, text, virtue)
                showAddCustomDialog = false
                statusFeedback = "تمت إضافة الذكر المخصص بنجاح"
            }
        )
    }
}

@Composable
private fun AddCustomDhikrDialog(
    onDismiss: () -> Unit,
    onSave: (title: String, text: String, virtue: String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var text by remember { mutableStateOf("") }
    var virtue by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.AutoAwesome,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "إضافة ذكر خاص للتذكير",
                    fontFamily = AmiriFontFamily,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("اسم مختصر (مثال: دعاء قضاء الحاجة)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dhikr_custom_title_input")
                )
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = { Text("نص الذكر أو الدعاء *") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dhikr_custom_text_input")
                )
                OutlinedTextField(
                    value = virtue,
                    onValueChange = { virtue = it },
                    label = { Text("فضل أو ملاحظة (اختياري)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(title, text, virtue) },
                enabled = text.isNotBlank(),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("dhikr_custom_save_button")
            ) {
                Text("حفظ وإضافة")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("إلغاء")
            }
        }
    )
}
