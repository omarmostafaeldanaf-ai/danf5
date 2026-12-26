package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.OfflinePin
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.formatAudioDurationAr
import com.example.data.model.OFFLINE_RECITERS
import com.example.data.model.OfflineReciter
import com.example.data.model.Surah
import com.example.data.model.SurahDownloadStatus
import com.example.data.model.normalizeArabicForSearch
import com.example.data.model.toArabicDigits
import com.example.ui.MainViewModel
import com.example.ui.components.floatingNavBottomPadding
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.LocalAlDanafColors
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OfflineDownloadsScreen(
    viewModel: MainViewModel,
    onOpenPlayer: () -> Unit,
    onBack: () -> Unit
) {
    val selectedReciterId by viewModel.selectedOfflineReciterId.collectAsStateWithLifecycle()
    val downloadStatuses by viewModel.downloadStatuses.collectAsStateWithLifecycle()
    val savedPositions by viewModel.savedOfflinePositions.collectAsStateWithLifecycle()
    val batchState by viewModel.fullMushafBatchState.collectAsStateWithLifecycle()
    val playbackState by viewModel.offlinePlaybackState.collectAsStateWithLifecycle()
    val isQuranLoaded by viewModel.isQuranLoaded.collectAsStateWithLifecycle()

    val selectedReciter = remember(selectedReciterId) {
        OFFLINE_RECITERS.firstOrNull { it.id == selectedReciterId } ?: OFFLINE_RECITERS.first()
    }
    val allSurahs = remember(isQuranLoaded) {
        if (isQuranLoaded) viewModel.getAllSurahs() else emptyList()
    }

    var searchQuery by remember { mutableStateOf("") }
    var filterMode by remember { mutableIntStateOf(0) } // 0 = All, 1 = Downloaded, 2 = Active
    var showDeleteAllDialog by remember { mutableStateOf(false) }

    val downloadedCountForReciter = remember(downloadStatuses, selectedReciter.id) {
        downloadStatuses.entries.count { (k, v) ->
            k.startsWith("${selectedReciter.id}:") && v is SurahDownloadStatus.Downloaded
        }
    }
    val totalMbUsed = remember(downloadStatuses) {
        val bytes = downloadStatuses.values
            .filterIsInstance<SurahDownloadStatus.Downloaded>()
            .sumOf { it.fileSizeBytes }
        (bytes / (1024.0 * 1024.0))
    }

    val filteredSurahs = remember(allSurahs, searchQuery, filterMode, downloadStatuses, selectedReciter.id) {
        val normQ = normalizeArabicForSearch(searchQuery.trim())
        allSurahs.filter { surah ->
            val matchesQuery = if (normQ.isBlank()) {
                true
            } else {
                normalizeArabicForSearch(surah.name).contains(normQ, ignoreCase = true) ||
                    surah.id.toString() == searchQuery.trim()
            }
            if (!matchesQuery) return@filter false
            val st = downloadStatuses[viewModel.offlineRecitationRepo.keyFor(selectedReciter.id, surah.id)]
            when (filterMode) {
                1 -> st is SurahDownloadStatus.Downloaded
                2 -> st is SurahDownloadStatus.Downloading
                else -> true
            }
        }
    }

    val bottomPad = floatingNavBottomPadding(108.dp)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onBack)
                        .testTag("offline_back_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "العودة"
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "تلاوات بدون إنترنت",
                        fontFamily = AmiriFontFamily,
                        fontSize = 27.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "حمّل السور بصوت قارئك المفضل للاستماع في أي وقت • ${String.format(Locale.US, "%.1f", totalMbUsed)} م.ب",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (downloadedCountForReciter > 0) {
                    IconButton(
                        onClick = { showDeleteAllDialog = true },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteOutline,
                            contentDescription = "حذف تلاوات القارئ",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

        // Reciter Selector
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(OFFLINE_RECITERS, key = { it.id }) { reciter ->
                val isSelected = reciter.id == selectedReciter.id
                val count = downloadStatuses.entries.count { (k, v) ->
                    k.startsWith("${reciter.id}:") && v is SurahDownloadStatus.Downloaded
                }
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        1.dp,
                        if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.28f)
                    ),
                    modifier = Modifier
                        .clip(RoundedCornerShape(18.dp))
                        .clickable { viewModel.selectOfflineReciter(reciter.id) }
                        .testTag("offline_reciter_${reciter.id}")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(start = 14.dp, end = 4.dp, top = 4.dp, bottom = 4.dp)
                    ) {
                        Column(modifier = Modifier.padding(vertical = 4.dp)) {
                            Text(
                                text = reciter.nameAr,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = when {
                                    count >= 114 -> "المصحف كامل ✓"
                                    batchState.isRunning && batchState.reciterId == reciter.id ->
                                        "جاري التحميل ${batchState.completedCount.toArabicDigits()}/١١٤"
                                    count > 0 -> "${count.toArabicDigits()} / ١١٤ سورة"
                                    else -> reciter.styleAr
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                        val isThisBatchRunning = batchState.isRunning && batchState.reciterId == reciter.id
                        IconButton(
                            onClick = {
                                viewModel.selectOfflineReciter(reciter.id)
                                when {
                                    isThisBatchRunning -> viewModel.cancelFullMushafDownload(reciter.id)
                                    count < 114 -> viewModel.downloadFullMushafForReciter(reciter)
                                }
                            },
                            enabled = count < 114 || isThisBatchRunning,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("offline_reciter_full_btn_${reciter.id}")
                        ) {
                            Icon(
                                imageVector = when {
                                    count >= 114 -> Icons.Default.CheckCircle
                                    isThisBatchRunning -> Icons.Default.Close
                                    else -> Icons.Default.CloudDownload
                                },
                                contentDescription = when {
                                    count >= 114 -> "تم تحميل المصحف كامل بصوت ${reciter.nameAr}"
                                    isThisBatchRunning -> "إيقاف تحميل المصحف بصوت ${reciter.nameAr}"
                                    else -> "تحميل المصحف كامل بصوت ${reciter.nameAr}"
                                },
                                tint = when {
                                    isSelected -> MaterialTheme.colorScheme.onPrimary
                                    count >= 114 -> MaterialTheme.colorScheme.primary
                                    isThisBatchRunning -> MaterialTheme.colorScheme.error
                                    else -> MaterialTheme.colorScheme.primary
                                },
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Full-Mushaf Download Card for the currently selected reciter
        val isBatchRunningForSelected = batchState.isRunning && batchState.reciterId == selectedReciter.id
        val isAllDownloaded = downloadedCountForReciter >= 114
        val batchProgress = if (batchState.totalCount > 0) {
            (batchState.completedCount.toFloat() / batchState.totalCount.toFloat()).coerceIn(0f, 1f)
        } else {
            0f
        }
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = if (isAllDownloaded) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
            } else {
                MaterialTheme.colorScheme.surfaceContainerLow
            },
            border = BorderStroke(
                1.dp,
                if (isAllDownloaded || isBatchRunningForSelected) {
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                } else {
                    MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                }
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .testTag("offline_full_mushaf_card")
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = if (isAllDownloaded) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.primaryContainer
                        },
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isAllDownloaded) {
                                    Icons.Default.CheckCircle
                                } else {
                                    Icons.Default.CloudDownload
                                },
                                contentDescription = null,
                                tint = if (isAllDownloaded) {
                                    MaterialTheme.colorScheme.onPrimary
                                } else {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                },
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isAllDownloaded) {
                                "تم تحميل المصحف كامل"
                            } else {
                                "تحميل المصحف كامل (١١٤ سورة)"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = when {
                                isBatchRunningForSelected -> {
                                    val failedNote = if (batchState.failedCount > 0) {
                                        " • تعذر ${batchState.failedCount.toArabicDigits()}"
                                    } else ""
                                    "جاري التحميل: ${batchState.completedCount.toArabicDigits()} / ١١٤ سورة$failedNote"
                                }
                                isAllDownloaded -> "بصوت ${selectedReciter.nameAr} • جاهز بدون إنترنت"
                                downloadedCountForReciter > 0 ->
                                    "${selectedReciter.nameAr} • محمّل ${downloadedCountForReciter.toArabicDigits()} من ١١٤"
                                else -> "بصوت ${selectedReciter.nameAr} مع تظليل الآيات"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    when {
                        isBatchRunningForSelected -> {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.errorContainer,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .clip(CircleShape)
                                    .clickable { viewModel.cancelFullMushafDownload(selectedReciter.id) }
                                    .testTag("offline_cancel_full_mushaf")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "إيقاف التحميل",
                                        tint = MaterialTheme.colorScheme.onErrorContainer,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "إيقاف",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onErrorContainer
                                    )
                                }
                            }
                        }
                        !isAllDownloaded -> {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .clip(CircleShape)
                                    .clickable { viewModel.downloadFullMushafForReciter(selectedReciter) }
                                    .testTag("offline_download_full_mushaf")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.CloudDownload,
                                        contentDescription = "تحميل المصحف كامل",
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = if (downloadedCountForReciter > 0) "إكمال" else "تحميل الكل",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimary
                                    )
                                }
                            }
                        }
                    }
                }

                if (isBatchRunningForSelected) {
                    LinearProgressIndicator(
                        progress = { batchProgress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(CircleShape)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Search Bar
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("ابحث باسم السورة أو رقمها...") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { searchQuery = "" }) {
                        Icon(Icons.Default.Close, contentDescription = "مسح")
                    }
                }
            },
            singleLine = true,
            shape = CircleShape,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .testTag("offline_search_input")
        )

        Spacer(modifier = Modifier.height(8.dp))

        // Filter Chips
        FlowRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(
                0 to "الكل (${allSurahs.size.toArabicDigits()})",
                1 to "المحملة (${downloadedCountForReciter.toArabicDigits()})",
                2 to "قيد التحميل"
            ).forEach { (idx, label) ->
                val selected = filterMode == idx
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier
                        .heightIn(min = 42.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .clickable { filterMode = idx }
                        .testTag("offline_filter_$idx")
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }

        // Active Playback Mini-Card (tap to open full player screen)
        if (playbackState.surahId != null) {
            Spacer(modifier = Modifier.height(8.dp))
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .clickable(onClick = onOpenPlayer)
                    .testTag("offline_mini_player_card")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${playbackState.surahName} • ${playbackState.reciterName}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = playbackState.errorMessage ?: buildString {
                                if (playbackState.durationMs > 0L) {
                                    append(formatAudioDurationAr(playbackState.positionMs))
                                    append(" / ")
                                    append(formatAudioDurationAr(playbackState.durationMs))
                                    append(" • ")
                                }
                                append(
                                    when {
                                        playbackState.isBuffering -> "جاري التحميل..."
                                        playbackState.isPlaying -> if (playbackState.isOfflineFile) "بدون إنترنت" else "يعمل الآن"
                                        playbackState.hasEnded -> "انتهت السورة"
                                        else -> "متوقف مؤقتاً"
                                    }
                                )
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (playbackState.errorMessage != null) {
                                MaterialTheme.colorScheme.error
                            } else {
                                MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                            }
                        )
                    }
                    IconButton(
                        onClick = { viewModel.togglePlayPauseOfflineSurah() },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = if (playbackState.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = if (playbackState.isPlaying) "إيقاف مؤقت" else "استئناف التلاوة",
                            tint = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                    IconButton(
                        onClick = { viewModel.stopOfflineSurahPlayback(saveProgress = true) },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Stop,
                            contentDescription = "إيقاف التلاوة",
                            tint = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        if (filteredSurahs.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (filterMode == 1) {
                        "لم تقم بتحميل أي سورة بصوت ${selectedReciter.nameAr} بعد."
                    } else {
                        "لا توجد سور مطابقة حالياً"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = bottomPad),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(filteredSurahs, key = { it.id }) { surah ->
                    val statusKey = viewModel.offlineRecitationRepo.keyFor(selectedReciter.id, surah.id)
                    val status = downloadStatuses[statusKey] ?: SurahDownloadStatus.NotDownloaded
                    val savedMs = savedPositions[statusKey] ?: 0L
                    val isCurrentSurah = playbackState.reciterId == selectedReciter.id &&
                        playbackState.surahId == surah.id
                    val isPlayingThis = isCurrentSurah && (playbackState.isPlaying || playbackState.isBuffering)

                    OfflineSurahRowCard(
                        surah = surah,
                        reciter = selectedReciter,
                        status = status,
                        savedPositionMs = savedMs,
                        isPlayingThis = isPlayingThis,
                        isBufferingThis = isPlayingThis && playbackState.isBuffering,
                        onOpenPlayer = {
                            viewModel.openAndPlayOfflineSurah(
                                reciter = selectedReciter,
                                surahId = surah.id,
                                surahName = surah.name,
                                revelationTypeAr = surah.revelationTypeAr,
                                ayahCount = surah.ayahs.size,
                                autoPlayIfLoaded = !isCurrentSurah || !playbackState.isPlaying
                            )
                            onOpenPlayer()
                        },
                        onDownload = { viewModel.downloadSurahForReciter(selectedReciter, surah.id) },
                        onCancel = { viewModel.cancelSurahDownload(selectedReciter.id, surah.id) },
                        onDelete = { viewModel.deleteDownloadedSurah(selectedReciter.id, surah.id) }
                    )
                }
            }
        }
        }
    }

    if (showDeleteAllDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteAllDialog = false },
            title = {
                Text("حذف تلاوات القارئ", fontFamily = AmiriFontFamily, fontWeight = FontWeight.Bold)
            },
            text = {
                Text("هل تريد حذف جميع السور المحملة بصوت ${selectedReciter.nameAr} لتوفير مساحة التخزين؟")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteAllDownloadedForReciter(selectedReciter.id)
                        showDeleteAllDialog = false
                    }
                ) {
                    Text("حذف الكل")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteAllDialog = false }) {
                    Text("إلغاء")
                }
            }
        )
    }
}

@Composable
private fun OfflineSurahRowCard(
    surah: Surah,
    reciter: OfflineReciter,
    status: SurahDownloadStatus,
    savedPositionMs: Long,
    isPlayingThis: Boolean,
    isBufferingThis: Boolean,
    onOpenPlayer: () -> Unit,
    onDownload: () -> Unit,
    onCancel: () -> Unit,
    onDelete: () -> Unit
) {
    val extendedColors = LocalAlDanafColors.current
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            1.dp,
            if (isPlayingThis) {
                MaterialTheme.colorScheme.primary
            } else if (status is SurahDownloadStatus.Downloaded) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
            } else {
                MaterialTheme.colorScheme.outline.copy(alpha = 0.22f)
            }
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onOpenPlayer)
            .testTag("offline_surah_card_${surah.id}")
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = surah.id.toArabicDigits(),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }

                Spacer(modifier = Modifier.width(10.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = surah.name,
                            fontFamily = AmiriFontFamily,
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (status is SurahDownloadStatus.Downloaded) {
                            Icon(
                                imageVector = Icons.Default.OfflinePin,
                                contentDescription = "محملة بدون إنترنت",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    Text(
                        text = when (status) {
                            is SurahDownloadStatus.Downloaded -> {
                                val mb = status.fileSizeBytes / (1024.0 * 1024.0)
                                "${surah.revelationTypeAr} • محملة (${String.format(Locale.US, "%.1f", mb)} م.ب)"
                            }
                            is SurahDownloadStatus.Downloading -> {
                                val pct = (status.progress * 100f).roundToInt()
                                "جاري التحميل... ${pct.toArabicDigits()}٪"
                            }
                            is SurahDownloadStatus.Error -> status.messageAr
                            SurahDownloadStatus.NotDownloaded ->
                                "${surah.revelationTypeAr} • ${surah.ayahs.size.toArabicDigits()} آية"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (status is SurahDownloadStatus.Error) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                    if (savedPositionMs >= 2_000L && status !is SurahDownloadStatus.Downloading) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "متابعة من ${formatAudioDurationAr(savedPositionMs)}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = extendedColors.goldAccent,
                            modifier = Modifier.testTag("offline_resume_hint_${surah.id}")
                        )
                    }
                }

                // Open Player / Play Button
                Surface(
                    shape = CircleShape,
                    color = if (isPlayingThis) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onOpenPlayer)
                        .testTag("offline_play_${surah.id}")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (isBufferingThis) {
                            CircularProgressIndicator(
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        } else {
                            Icon(
                                imageVector = if (isPlayingThis) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = if (isPlayingThis) "فتح المشغل (جاري التشغيل)" else "تشغيل وفتح المشغل",
                                tint = if (isPlayingThis) {
                                    MaterialTheme.colorScheme.onPrimary
                                } else {
                                    MaterialTheme.colorScheme.primary
                                }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(6.dp))

                // Download / Cancel / Delete Button
                when (status) {
                    is SurahDownloadStatus.Downloading -> {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f),
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .clickable(onClick = onCancel)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "إلغاء التحميل",
                                    tint = MaterialTheme.colorScheme.onErrorContainer
                                )
                            }
                        }
                    }

                    is SurahDownloadStatus.Downloaded -> {
                        Surface(
                            shape = CircleShape,
                            color = extendedColors.goldAccent.copy(alpha = 0.16f),
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .clickable(onClick = onDelete)
                                .testTag("offline_delete_${surah.id}")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.DownloadDone,
                                    contentDescription = "حذف السورة المحملة",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }

                    else -> {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .clickable(onClick = onDownload)
                                .testTag("offline_download_${surah.id}")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.CloudDownload,
                                    contentDescription = "تحميل السورة",
                                    tint = MaterialTheme.colorScheme.onPrimary
                                )
                            }
                        }
                    }
                }
            }

            if (status is SurahDownloadStatus.Downloading) {
                Spacer(modifier = Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { status.progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(CircleShape)
                )
            }
        }
    }
}
