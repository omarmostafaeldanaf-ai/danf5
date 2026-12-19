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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.LibraryBooks
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.HadithAuthenticity
import com.example.data.model.HadithCluster
import com.example.data.model.HadithCollection
import com.example.data.model.HadithNarration
import com.example.data.model.ShareCardPayload
import com.example.data.model.toArabicDigits
import com.example.ui.MainViewModel
import com.example.ui.components.ShareCardPreviewSheetContent
import com.example.ui.components.floatingNavBottomPadding
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.AmiriQuranFontFamily
import com.example.ui.theme.LocalAlDanafColors

private val SUGGESTED_HADITH_TOPICS = listOf(
    "النيات",
    "بني الإسلام",
    "الحلال",
    "الرحمة",
    "الصدقة",
    "الصلاة",
    "الظلم",
    "التقوى",
    "العلم",
    "بر الوالدين"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HadithScreen(viewModel: MainViewModel) {
    val selectedCollection by viewModel.selectedHadithCollection.collectAsStateWithLifecycle()
    val query by viewModel.hadithQuery.collectAsStateWithLifecycle()
    val searchState by viewModel.hadithSearchState.collectAsStateWithLifecycle()
    val isLoading by viewModel.isLoadingHadiths.collectAsStateWithLifecycle()
    val selectedDetail by viewModel.selectedHadithDetail.collectAsStateWithLifecycle()
    val isLoadingDetail by viewModel.isLoadingHadithDetail.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()

    val keyboardController = LocalSoftwareKeyboardController.current
    val clipboard = LocalClipboardManager.current
    var copiedNotice by remember { mutableStateOf<String?>(null) }
    var sharePayload by remember { mutableStateOf<ShareCardPayload.HadithCard?>(null) }
    val bottomPadding = floatingNavBottomPadding(108.dp)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
        ) {
        // Header
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            Text(
                text = "موسوعة الحديث النبوي",
                fontFamily = AmiriFontFamily,
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = "جمع الروايات والأسانيد والكتب وأحكام المحدثين والشروح",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Search Input
        OutlinedTextField(
            value = query,
            onValueChange = { viewModel.updateHadithQuery(it) },
            placeholder = { Text("ابحث عن حديث أو راوٍ أو كتاب...") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            trailingIcon = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { viewModel.updateHadithQuery("") }) {
                            Icon(Icons.Default.Close, contentDescription = "مسح البحث")
                        }
                        IconButton(
                            onClick = {
                                keyboardController?.hide()
                                viewModel.submitHadithSearch(query)
                            },
                            modifier = Modifier.testTag("hadith_search_submit_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = "تنفيذ البحث",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            },
            singleLine = true,
            shape = CircleShape,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(
                onSearch = {
                    keyboardController?.hide()
                    viewModel.submitHadithSearch(query)
                }
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .testTag("hadith_search_input")
        )

        Spacer(modifier = Modifier.height(8.dp))

        // Quick Search Topic Chips
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            items(SUGGESTED_HADITH_TOPICS) { topic ->
                val isSelected = query.trim() == topic
                Surface(
                    shape = CircleShape,
                    color = if (isSelected) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerLow
                    },
                    border = BorderStroke(
                        1.dp,
                        if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
                    ),
                    modifier = Modifier
                        .heightIn(min = 38.dp)
                        .clip(CircleShape)
                        .clickable {
                            keyboardController?.hide()
                            viewModel.submitHadithSearch(topic)
                        }
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = topic,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Scholars & Collections Filter Row
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(HadithCollection.entries, key = { it.id }) { collection ->
                val selected = selectedCollection == collection
                Surface(
                    shape = CircleShape,
                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                    border = if (selected) null else BorderStroke(
                        1.dp,
                        MaterialTheme.colorScheme.outline.copy(alpha = 0.28f)
                    ),
                    modifier = Modifier
                        .heightIn(min = 44.dp)
                        .clip(CircleShape)
                        .clickable { viewModel.selectHadithCollection(collection) }
                        .testTag("hadith_collection_${collection.id}")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.LibraryBooks,
                            contentDescription = null,
                            tint = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = collection.titleAr,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        if (isLoading) {
            LinearProgressIndicator(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            )
            Spacer(modifier = Modifier.height(6.dp))
        }

        if (searchState.statusNoteAr.isNotBlank()) {
            Text(
                text = searchState.statusNoteAr,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 4.dp)
            )
        }

        if (copiedNotice != null) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier
                    .padding(horizontal = 16.dp, vertical = 4.dp)
            ) {
                Text(
                    text = copiedNotice.orEmpty(),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                )
            }
        }

        if (!isLoading && searchState.clusters.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.MenuBook,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
                        modifier = Modifier.size(48.dp)
                    )
                    Text(
                        text = "لم يتم العثور على أحاديث مطابقة",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "جرّب البحث بكلمة أخرى أو اختيار تبويب «الكل» للبحث الشامل في جميع كتب المحدثين.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 6.dp,
                    bottom = bottomPadding
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(
                    items = searchState.clusters,
                    key = { it.id },
                    contentType = { "hadith_cluster" }
                ) { cluster ->
                    HadithClusterCard(
                        cluster = cluster,
                        onOpenDetail = {
                            copiedNotice = null
                            viewModel.openHadithDetail(cluster)
                        }
                    )
                }
            }
        }
        }
    }

    val activeDetail = selectedDetail
    if (activeDetail != null) {
        ModalBottomSheet(
            onDismissRequest = { viewModel.closeHadithDetail() },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            HadithEncyclopediaDetailSheet(
                cluster = activeDetail,
                isLoadingDetail = isLoadingDetail,
                onShareCard = {
                    val primary = activeDetail.narrations.firstOrNull()
                    sharePayload = ShareCardPayload.HadithCard(
                        titleAr = activeDetail.titleAr,
                        matnAr = activeDetail.coreMatnAr,
                        narratorAr = primary?.companionNarratorAr.orEmpty(),
                        bookAr = primary?.bookNameAr ?: "موسوعة الحديث النبوي",
                        rulingAr = primary?.rulingAr ?: "مخرّج",
                        explanationAr = activeDetail.explanationAr
                    )
                },
                onCopyText = { text ->
                    clipboard.setText(AnnotatedString(text))
                    copiedNotice = "تم نسخ الحديث والأسانيد والشرح"
                },
                onClose = { viewModel.closeHadithDetail() }
            )
        }
    }

    val activeSharePayload = sharePayload
    if (activeSharePayload != null) {
        ModalBottomSheet(
            onDismissRequest = { sharePayload = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            ShareCardPreviewSheetContent(
                payload = activeSharePayload,
                initialDarkTheme = settings.isDarkMode,
                onShared = {
                    sharePayload = null
                    copiedNotice = "تم تجهيز بطاقة الحديث للمشاركة"
                },
                onClose = { sharePayload = null }
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HadithClusterCard(
    cluster: HadithCluster,
    onOpenDetail: () -> Unit
) {
    val extendedColors = LocalAlDanafColors.current
    val primaryNarration = cluster.narrations.firstOrNull()
    val booksSummary = remember(cluster.id, cluster.narrations.size) {
        val books = cluster.narrations.map { it.bookNameAr }.distinct()
        if (books.size <= 3) {
            books.joinToString(" • ")
        } else {
            "${books.take(3).joinToString(" • ")} +${(books.size - 3).toArabicDigits()}"
        }
    }
    val primaryRawi = remember(cluster.id, cluster.narrations.size) {
        cluster.narrations.firstOrNull { it.companionNarratorAr.isNotBlank() }?.companionNarratorAr.orEmpty()
    }

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, extendedColors.mushafFrame.copy(alpha = 0.34f)),
        tonalElevation = 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .clickable(onClick = onOpenDetail)
            .testTag("hadith_cluster_card_${cluster.id}")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Top badges: Topic & Narrations count
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                ) {
                    Text(
                        text = cluster.topicAr.ifBlank { "الحديث النبوي" },
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                    )
                }

                Surface(
                    shape = CircleShape,
                    color = extendedColors.goldAccent.copy(alpha = 0.22f)
                ) {
                    Text(
                        text = "${cluster.narrations.size.coerceAtLeast(1).toArabicDigits()} روايات وأسانيد",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            // Core Matn Preview Box
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = extendedColors.mushafPaper,
                border = BorderStroke(1.dp, extendedColors.mushafFrame.copy(alpha = 0.24f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = cluster.coreMatnAr,
                    fontFamily = AmiriQuranFontFamily,
                    fontSize = 19.sp,
                    lineHeight = 32.sp,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.padding(14.dp)
                )
            }

            if (booksSummary.isNotBlank()) {
                Text(
                    text = booksSummary,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (primaryNarration != null) {
                    AuthenticityBadge(
                        rulingText = primaryNarration.rulingAr,
                        authenticity = primaryNarration.authenticity
                    )
                }
                if (primaryRawi.isNotBlank()) {
                    Text(
                        text = "عن: $primaryRawi",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = "الأسانيد والشرح ←",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HadithEncyclopediaDetailSheet(
    cluster: HadithCluster,
    isLoadingDetail: Boolean,
    onShareCard: () -> Unit,
    onCopyText: (String) -> Unit,
    onClose: () -> Unit
) {
    val extendedColors = LocalAlDanafColors.current

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp)
            .padding(bottom = 30.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = cluster.titleAr,
                    fontFamily = AmiriFontFamily,
                    fontSize = 21.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "${cluster.topicAr} • ${cluster.narrations.size.coerceAtLeast(1).toArabicDigits()} رواية وأسانيدها",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onShareCard,
                    modifier = Modifier.testTag("hadith_detail_share_card_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Share,
                        contentDescription = "مشاركة الحديث كبطاقة",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                IconButton(
                    onClick = {
                        val fullDump = buildString {
                            append(cluster.coreMatnAr).append("\n\n")
                            append("التفسير والشرح:\n").append(cluster.explanationAr).append("\n\n")
                            append("الروايات والأسانيد:\n")
                            cluster.narrations.forEachIndexed { idx, n ->
                                append("${idx + 1}. ${n.bookNameAr} (${n.compilerAr})")
                                if (n.hadithNumber.isNotBlank()) append(" رقم ${n.hadithNumber}")
                                append("\nالحكم: ${n.rulingAr} (${n.rulingScholarAr})\n")
                                if (n.isnadChainAr.isNotBlank()) append("الإسناد: ${n.isnadChainAr}\n")
                                append("المتن: ${n.matnAr}\n\n")
                            }
                        }
                        onCopyText(fullDump)
                    },
                    modifier = Modifier.testTag("hadith_detail_copy_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.ContentCopy,
                        contentDescription = "نسخ الحديث كاملاً",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.testTag("hadith_detail_close_button")
                ) {
                    Icon(imageVector = Icons.Default.Close, contentDescription = "إغلاق")
                }
            }
        }

        // Core Matn
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = extendedColors.mushafPaper,
            border = BorderStroke(1.2.dp, extendedColors.mushafFrame.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = cluster.coreMatnAr,
                fontFamily = AmiriQuranFontFamily,
                fontSize = 22.sp,
                lineHeight = 38.sp,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(16.dp)
            )
        }

        if (isLoadingDetail) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                Text(
                    text = "جاري جلب الشرح المفصل والتخريج...",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Comprehensive Explanation & Tafsir of Hadith
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.22f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "تفسير الحديث وشرحه وفوائده",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Text(
                    text = cluster.explanationAr,
                    fontFamily = AmiriFontFamily,
                    fontSize = 19.sp,
                    lineHeight = 32.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )

                if (cluster.wordMeaningsAr.isNotEmpty()) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.16f))
                    Text(
                        text = "معاني الكلمات:",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    cluster.wordMeaningsAr.forEach { (word, meaning) ->
                        Text(
                            text = "• $word: $meaning",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (cluster.benefitsAr.isNotEmpty()) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.16f))
                    Text(
                        text = "من فوائد الحديث:",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    cluster.benefitsAr.forEach { benefit ->
                        Text(
                            text = "• $benefit",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // All Narrations with Isnad, Book, Scholar, Number & Ruling
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Default.AccountTree,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = "جميع الروايات والأسانيد والكتب والأحكام (${cluster.narrations.size.toArabicDigits()})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        cluster.narrations.forEachIndexed { idx, narration ->
            HadithNarrationDetailCard(
                index = idx + 1,
                narration = narration,
                onCopySingle = {
                    val txt = buildString {
                        append("${narration.bookNameAr} — ${narration.compilerAr}")
                        if (narration.hadithNumber.isNotBlank()) append(" (${narration.hadithNumber})")
                        append("\nالحكم: ${narration.rulingAr} (${narration.rulingScholarAr})\n")
                        if (narration.isnadChainAr.isNotBlank()) append("الإسناد: ${narration.isnadChainAr}\n")
                        append("المتن: ${narration.matnAr}")
                    }
                    onCopyText(txt)
                }
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HadithNarrationDetailCard(
    index: Int,
    narration: HadithNarration,
    onCopySingle: () -> Unit
) {
    val extendedColors = LocalAlDanafColors.current

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.28f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Book + Number + Copy Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${index.toArabicDigits()}. ${narration.bookNameAr}${if (narration.hadithNumber.isNotBlank()) " • رقم ${narration.hadithNumber}" else ""}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    if (narration.compilerAr.isNotBlank()) {
                        Text(
                            text = "جمع وتصنيف: ${narration.compilerAr}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (narration.chapterTitleAr.isNotBlank()) {
                        Text(
                            text = narration.chapterTitleAr,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                IconButton(onClick = onCopySingle) {
                    Icon(
                        imageVector = Icons.Default.ContentCopy,
                        contentDescription = "نسخ هذه الرواية",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            // Authenticity Ruling & Companion Narrator Row
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                AuthenticityBadge(
                    rulingText = narration.rulingAr,
                    authenticity = narration.authenticity
                )
                if (narration.rulingScholarAr.isNotBlank()) {
                    Text(
                        text = "حكم: ${narration.rulingScholarAr}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (narration.companionNarratorAr.isNotBlank()) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Person,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "الراوي: ${narration.companionNarratorAr}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }

            // Full Isnad Chain
            if (narration.isnadChainAr.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(0.8.dp, extendedColors.goldAccent.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            text = "سلسلة الإسناد:",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = narration.isnadChainAr,
                            fontFamily = AmiriFontFamily,
                            fontSize = 16.sp,
                            lineHeight = 26.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Matn of this narration
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = extendedColors.mushafPaper,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = narration.matnAr,
                    fontFamily = AmiriQuranFontFamily,
                    fontSize = 18.sp,
                    lineHeight = 31.sp,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.padding(12.dp)
                )
            }

            if (narration.explanationAr.isNotBlank()) {
                Text(
                    text = "تعليق وتخريج: ${narration.explanationAr}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun AuthenticityBadge(
    rulingText: String,
    authenticity: HadithAuthenticity
) {
    val (bg, fg) = when (authenticity) {
        HadithAuthenticity.SAHIH -> Color(0xFF1F6E3D) to Color.White
        HadithAuthenticity.HASAN -> Color(0xFF8C6214) to Color.White
        HadithAuthenticity.DAIF -> Color(0xFF9C2D2D) to Color.White
        HadithAuthenticity.UNKNOWN -> MaterialTheme.colorScheme.surfaceContainerHigh to MaterialTheme.colorScheme.onSurfaceVariant
    }
    Surface(
        shape = CircleShape,
        color = bg
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Verified,
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(13.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = rulingText.ifBlank { "مخرّج" },
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = fg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
