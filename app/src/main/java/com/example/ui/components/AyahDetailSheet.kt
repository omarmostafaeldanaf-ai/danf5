package com.example.ui.components

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AYAH_RECITERS
import com.example.data.model.Ayah
import com.example.data.model.AyahReciter
import com.example.data.model.BookmarkSlot
import com.example.data.model.MultiBookmarksState
import com.example.data.model.TafsirBook
import com.example.data.model.formatJuzHizbRubSummary
import com.example.data.model.toArabicDigits
import com.example.ui.AyahAudioUiState
import com.example.ui.AyahTafsirUiState
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.LocalAlDanafColors
import com.example.ui.theme.UthmanicHafsFontFamily

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AyahDetailSheetContent(
    ayah: Ayah,
    isBookmarked: Boolean,
    multiBookmarks: MultiBookmarksState = MultiBookmarksState(),
    selectedTafsirBook: TafsirBook,
    tafsirUiState: AyahTafsirUiState,
    selectedReciter: AyahReciter,
    audioUiState: AyahAudioUiState,
    onSelectTafsirBook: (TafsirBook) -> Unit,
    onRetryTafsir: () -> Unit,
    onSelectReciter: (AyahReciter) -> Unit,
    onToggleAudio: () -> Unit,
    onBookmarkAyah: () -> Unit,
    onBookmarkSlot: (BookmarkSlot) -> Unit = { onBookmarkAyah() },
    onShareAsCard: () -> Unit = {},
    onCopiedFeedback: () -> Unit,
    onClose: () -> Unit
) {
    val extendedColors = LocalAlDanafColors.current
    val clipboard = LocalClipboardManager.current
    val isThisAyahPlaying =
        audioUiState.activeAyahGlobalNumber == ayah.globalNumber && audioUiState.isPlaying
    val isThisAyahBuffering =
        audioUiState.activeAyahGlobalNumber == ayah.globalNumber && audioUiState.isBuffering
    val fontScale = LocalDensity.current.fontScale

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .imePadding()
    ) {
        val stackActionRow = maxWidth < 300.dp || fontScale >= 1.4f
        val wrapSlots = fontScale >= 1.35f

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${ayah.surahName} • آية ${ayah.numberInSurah.toArabicDigits()}",
                        fontFamily = AmiriFontFamily,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${formatJuzHizbRubSummary(ayah.juz, ayah.hizbQuarter)} • ص ${ayah.page.toArabicDigits()}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onShareAsCard,
                        modifier = Modifier.testTag("ayah_sheet_share_card_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = "مشاركة الآية كبطاقة",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }

                    IconButton(
                        onClick = {
                            val copyText = buildString {
                                append("${ayah.text} \uFD3F${ayah.numberInSurah.toArabicDigits()}\uFD3E\n")
                                append("[${ayah.surahName} - ${ayah.numberInSurah.toArabicDigits()}]\n")
                                tafsirUiState.result?.let {
                                    append("\n${it.book.titleAr} (${it.book.scholarAr}):\n${it.text}")
                                }
                            }
                            clipboard.setText(AnnotatedString(copyText))
                            onCopiedFeedback()
                        },
                        modifier = Modifier.testTag("ayah_sheet_copy_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.ContentCopy,
                            contentDescription = "نسخ الآية والتفسير",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }

                    IconButton(
                        onClick = onClose,
                        modifier = Modifier.testTag("ayah_sheet_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "إغلاق"
                        )
                    }
                }
            }

            // Sacred Ayah Display Card
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = extendedColors.mushafPaper,
                border = BorderStroke(1.2.dp, extendedColors.mushafFrame.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "${ayah.text} \uFD3F${ayah.numberInSurah.toArabicDigits()}\uFD3E",
                    fontFamily = UthmanicHafsFontFamily,
                    fontSize = 23.sp,
                    lineHeight = 40.sp,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                )
            }

            // Bookmark + Listen Controls Card
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.22f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val audioPill: @Composable (Modifier) -> Unit = { mod ->
                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = if (isThisAyahPlaying || isThisAyahBuffering) {
                                MaterialTheme.colorScheme.errorContainer
                            } else {
                                MaterialTheme.colorScheme.primary
                            },
                            modifier = mod
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(24.dp))
                                .clickable(onClick = onToggleAudio)
                                .testTag("ayah_sheet_play_audio_button")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                            ) {
                                if (isThisAyahBuffering) {
                                    CircularProgressIndicator(
                                        strokeWidth = 2.dp,
                                        color = MaterialTheme.colorScheme.onErrorContainer,
                                        modifier = Modifier.size(18.dp)
                                    )
                                } else {
                                    Icon(
                                        imageVector = if (isThisAyahPlaying) Icons.Default.Stop else Icons.Default.PlayArrow,
                                        contentDescription = "سماع الآية",
                                        tint = if (isThisAyahPlaying) {
                                            MaterialTheme.colorScheme.onErrorContainer
                                        } else {
                                            MaterialTheme.colorScheme.onPrimary
                                        },
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = when {
                                        isThisAyahBuffering -> "جاري التحميل..."
                                        isThisAyahPlaying -> "إيقاف التلاوة"
                                        else -> "سماع الآية"
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center,
                                    maxLines = 2,
                                    color = if (isThisAyahPlaying || isThisAyahBuffering) {
                                        MaterialTheme.colorScheme.onErrorContainer
                                    } else {
                                        MaterialTheme.colorScheme.onPrimary
                                    }
                                )
                            }
                        }
                    }

                    val bookmarkPill: @Composable (Modifier) -> Unit = { mod ->
                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = if (isBookmarked) {
                                extendedColors.goldAccent.copy(alpha = 0.24f)
                            } else {
                                MaterialTheme.colorScheme.surface
                            },
                            border = BorderStroke(
                                1.2.dp,
                                if (isBookmarked) extendedColors.goldAccent else MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                            ),
                            modifier = mod
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(24.dp))
                                .clickable(onClick = onBookmarkAyah)
                                .testTag("ayah_sheet_bookmark_button")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                            ) {
                                Icon(
                                    imageVector = if (isBookmarked) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                                    contentDescription = "علامة آخر قراءة",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(19.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (isBookmarked) "محفوظة كعلامة" else "وضع علامة",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center,
                                    maxLines = 2,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }

                    // Play single Ayah & Bookmark Action Row
                    if (stackActionRow) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            audioPill(Modifier.fillMaxWidth())
                            bookmarkPill(Modifier.fillMaxWidth())
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            audioPill(Modifier.weight(1f))
                            bookmarkPill(Modifier.weight(1f))
                        }
                    }

                    // Multi-Bookmark Slot Quick Chips (Wird, Reading, Memorization)
                    val renderBookmarkSlotChip: @Composable (BookmarkSlot) -> Unit = { slot ->
                        val slotBm = multiBookmarks.get(slot)
                        val isSavedHere = slotBm != null &&
                            slotBm.surahId == ayah.surahId &&
                            slotBm.ayahNumberInSurah == ayah.numberInSurah
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = if (isSavedHere) {
                                extendedColors.goldAccent.copy(alpha = 0.22f)
                            } else {
                                MaterialTheme.colorScheme.surface
                            },
                            border = BorderStroke(
                                1.dp,
                                if (isSavedHere) extendedColors.goldAccent else MaterialTheme.colorScheme.outline.copy(alpha = 0.28f)
                            ),
                            modifier = Modifier
                                .heightIn(min = 38.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .clickable { onBookmarkSlot(slot) }
                                .testTag("ayah_slot_${slot.id}")
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = if (isSavedHere) "✓ ${slot.shortLabelAr}" else slot.labelAr,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (isSavedHere) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSavedHere) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    if (wrapSlots) {
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            BookmarkSlot.entries.forEach { renderBookmarkSlotChip(it) }
                        }
                    } else {
                        LazyRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            items(BookmarkSlot.entries, key = { it.id }) { slot ->
                                renderBookmarkSlotChip(slot)
                            }
                        }
                    }

                    // Reciter Chips
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        contentPadding = PaddingValues(vertical = 2.dp)
                    ) {
                        items(AYAH_RECITERS, key = { it.id }) { reciter ->
                            val selected = reciter.id == selectedReciter.id
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = if (selected) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surface
                                },
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                                ),
                                modifier = Modifier
                                    .heightIn(min = 40.dp)
                                    .clip(RoundedCornerShape(20.dp))
                                    .clickable { onSelectReciter(reciter) }
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                ) {
                                    Text(
                                        text = reciter.nameAr,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                        color = if (selected) {
                                            MaterialTheme.colorScheme.onPrimaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                    )
                                }
                            }
                        }
                    }

                    if (audioUiState.activeAyahGlobalNumber == ayah.globalNumber && audioUiState.errorMessage != null) {
                        Text(
                            text = audioUiState.errorMessage,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))

            // Trusted Tafsir Books Selector
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.MenuBook,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(19.dp)
                )
                Text(
                    text = "التفسير من أشهر وأصدق الكتب المعتمدة",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(TafsirBook.entries, key = { it.slug }) { book ->
                    val selected = book == selectedTafsirBook
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = if (selected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.surfaceContainer
                        },
                        border = if (selected) null else BorderStroke(
                            1.dp,
                            MaterialTheme.colorScheme.outline.copy(alpha = 0.28f)
                        ),
                        modifier = Modifier
                            .heightIn(min = 44.dp)
                            .clip(RoundedCornerShape(22.dp))
                            .clickable { onSelectTafsirBook(book) }
                            .testTag("tafsir_book_${book.slug}")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                        ) {
                            Text(
                                text = book.titleAr,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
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

        // Tafsir Content Panel
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 140.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "${selectedTafsirBook.subtitleAr} • ${selectedTafsirBook.scholarAr}",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )

                when {
                    tafsirUiState.isLoading -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(vertical = 18.dp)
                        ) {
                            CircularProgressIndicator(
                                strokeWidth = 2.5.dp,
                                modifier = Modifier.size(22.dp)
                            )
                            Text(
                                text = "جاري تحميل تفسير ${selectedTafsirBook.titleAr}...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    tafsirUiState.errorMessage != null -> {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(vertical = 8.dp)
                        ) {
                            Text(
                                text = tafsirUiState.errorMessage,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.error
                            )
                            OutlinedPillButton(
                                text = "إعادة المحاولة",
                                icon = Icons.Default.Refresh,
                                onClick = onRetryTafsir
                            )
                        }
                    }

                    tafsirUiState.result != null -> {
                        Text(
                            text = tafsirUiState.result.text,
                            fontFamily = AmiriFontFamily,
                            fontSize = 19.sp,
                            lineHeight = 33.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
        }
    }
}
