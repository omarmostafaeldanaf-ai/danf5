package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Surah
import com.example.data.model.toArabicDigits
import com.example.tasmee.TasmeeEngineMode
import com.example.tasmee.TasmeeMode
import com.example.tasmee.TasmeeSessionState
import com.example.ui.theme.AmiriFontFamily

@Composable
fun TasmeeSetupContent(
    state: TasmeeSessionState,
    selectedSurah: Surah?,
    maxAyahInSurah: Int,
    anyModelDownloaded: Boolean,
    smallestModelSizeMb: String,
    hasOnlineApiKey: Boolean,
    onSelectMode: (TasmeeMode) -> Unit,
    onSelectEngine: (TasmeeEngineMode) -> Unit,
    onOpenSurahPicker: () -> Unit,
    onRangeChange: (fromAyah: Int, toAyah: Int) -> Unit,
    onOpenOfflineModels: () -> Unit,
    onStartReciting: () -> Unit,
    onBack: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .testTag("tasmee_setup_screen")
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("tasmee_setup_back_button")) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "رجوع",
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }
                Spacer(modifier = Modifier.width(4.dp))
                Column {
                    Text(
                        text = "التسميع القرآني",
                        fontFamily = AmiriFontFamily,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "اختر طريقة التسميع ومحرّك الصوت قبل فتح صفحة المصحف",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            IconButton(
                onClick = onOpenOfflineModels,
                modifier = Modifier.testTag("tasmee_setup_models_button")
            ) {
                Icon(
                    imageVector = Icons.Default.CloudDownload,
                    contentDescription = "إدارة نماذج أوفلاين",
                    tint = if (anyModelDownloaded) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Step 1: Recitation Mode (Auto vs Range)
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "١. اختر طريقة التسميع",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )

                    TasmeeOptionCard(
                        icon = Icons.Default.AutoAwesome,
                        title = "تلقائي (صفحة مصحف فاضية)",
                        subtitle = "تفتح صفحة مصحف بيضاء، وبمجرد أن تبدأ التلاوة يتعرف التطبيق على السورة والصفحة والآية ويملأ البيانات تلقائياً.",
                        selected = state.mode == TasmeeMode.AUTO_BLANK,
                        onClick = { onSelectMode(TasmeeMode.AUTO_BLANK) },
                        testTag = "tasmee_setup_mode_auto"
                    )

                    TasmeeOptionCard(
                        icon = Icons.Default.Tune,
                        title = "محدد (سورة وآيات)",
                        subtitle = "اختر السورة والآيات مسبقاً لتفتح صفحة المصحف ببيانات السورة والجزء والصفحة جاهزة، بينما يظل موضع النص فارغاً حتى تقرأ.",
                        selected = state.mode == TasmeeMode.RANGE,
                        onClick = { onSelectMode(TasmeeMode.RANGE) },
                        testTag = "tasmee_setup_mode_range"
                    )

                    AnimatedVisibility(visible = state.mode == TasmeeMode.RANGE) {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable { onOpenSurahPicker() }
                                        .testTag("tasmee_surah_picker_button")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                Icons.Default.MenuBook,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = selectedSurah?.name ?: "اختر السورة",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                        Text(
                                            text = "تغيير",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    SetupAyahStepper(
                                        label = "من آية",
                                        value = state.selectedFromAyah,
                                        onDecrement = {
                                            onRangeChange(
                                                (state.selectedFromAyah - 1).coerceAtLeast(1),
                                                state.selectedToAyah
                                            )
                                        },
                                        onIncrement = {
                                            val nextFrom = (state.selectedFromAyah + 1).coerceAtMost(maxAyahInSurah)
                                            onRangeChange(nextFrom, state.selectedToAyah.coerceAtLeast(nextFrom))
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                    SetupAyahStepper(
                                        label = "إلى آية",
                                        value = state.selectedToAyah,
                                        onDecrement = {
                                            onRangeChange(
                                                state.selectedFromAyah,
                                                (state.selectedToAyah - 1).coerceAtLeast(state.selectedFromAyah)
                                            )
                                        },
                                        onIncrement = {
                                            onRangeChange(
                                                state.selectedFromAyah,
                                                (state.selectedToAyah + 1).coerceAtMost(maxAyahInSurah)
                                            )
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }

                // Step 2: Engine Mode (Online vs Offline Whisper)
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "٢. اختر وضع الصوت (Whisper)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )

                    TasmeeOptionCard(
                        icon = Icons.Default.Wifi,
                        title = "أونلاين (Whisper عبر الإنترنت)",
                        subtitle = if (hasOnlineApiKey) {
                            "متصل وجاهز بأعلى دقة ممكنة للتسميع الفوري."
                        } else {
                            "أعلى دقة فورية — يحتاج إضافة WHISPER_API_KEY المجاني من Groq في لوحة الأسرار."
                        },
                        selected = state.engineMode == TasmeeEngineMode.ONLINE_WHISPER,
                        onClick = { onSelectEngine(TasmeeEngineMode.ONLINE_WHISPER) },
                        testTag = "tasmee_setup_engine_online"
                    )

                    TasmeeOptionCard(
                        icon = Icons.Default.WifiOff,
                        title = if (anyModelDownloaded) {
                            "أوفلاين (النموذج محمَّل)"
                        } else {
                            "أوفلاين (تحميل النموذج • يبدأ من $smallestModelSizeMb م.ب)"
                        },
                        subtitle = "حمّل نموذج Tarteel القرآني المضغوط (٥٥.٣ م.ب أو ٥٩.٧ م.ب) لحفظه على جهازك.",
                        selected = state.engineMode == TasmeeEngineMode.OFFLINE_WHISPER,
                        onClick = { onSelectEngine(TasmeeEngineMode.OFFLINE_WHISPER) },
                        testTag = "tasmee_setup_engine_offline"
                    )

                    AnimatedVisibility(visible = state.engineMode == TasmeeEngineMode.OFFLINE_WHISPER) {
                        OutlinedButton(
                            onClick = onOpenOfflineModels,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("tasmee_setup_download_models_button")
                        ) {
                            Icon(Icons.Default.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                if (anyModelDownloaded) "إدارة النماذج المحمَّلة" else "عرض وتحميل النماذج (توضيح المساحة)"
                            )
                        }
                    }

                    if (state.engineMode == TasmeeEngineMode.OFFLINE_WHISPER) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Icon(
                                    Icons.Default.Info,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "ملف النموذج يتحمل محلياً بحجمه الكامل، وتشغيل الاستدلال الأوفلاين الفعلي يتطلب ربط محرك whisper.cpp الأصلي في إصدار الإنتاج.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
            }
        }

        // Fixed bottom CTA
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 4.dp,
            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                contentAlignment = Alignment.Center
            ) {
                Button(
                    onClick = onStartReciting,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 640.dp)
                        .heightIn(min = 54.dp)
                        .testTag("tasmee_begin_session_button")
                ) {
                    Icon(Icons.Default.Mic, contentDescription = null, modifier = Modifier.size(22.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (state.mode == TasmeeMode.RANGE && selectedSurah != null) {
                            "فتح صفحة ${selectedSurah.name} للتسميع"
                        } else {
                            "فتح صفحة المصحف البيضاء للتسميع"
                        },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun TasmeeOptionCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
        } else {
            MaterialTheme.colorScheme.surface
        },
        border = BorderStroke(
            width = if (selected) 1.6.dp else 1.dp,
            color = if (selected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.outline.copy(alpha = 0.24f)
            }
        ),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 76.dp)
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.size(44.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (selected) {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = "مُختار",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

@Composable
private fun SetupAyahStepper(
    label: String,
    value: Int,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onDecrement) {
                Icon(Icons.Default.Remove, contentDescription = "إنقاص $label")
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = value.toArabicDigits(),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            IconButton(onClick = onIncrement) {
                Icon(Icons.Default.Add, contentDescription = "زيادة $label")
            }
        }
    }
}
