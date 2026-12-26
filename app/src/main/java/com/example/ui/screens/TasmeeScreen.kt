package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CompareArrows
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.model.formatHizbAndRub
import com.example.data.model.formatJuzOrdinalAr
import com.example.data.model.formatSurahHeaderCornerName
import com.example.data.model.toArabicDigits
import com.example.tasmee.AVAILABLE_WHISPER_OFFLINE_MODELS
import com.example.tasmee.TasmeeEngineMode
import com.example.tasmee.TasmeeMode
import com.example.tasmee.TasmeeStep
import com.example.tasmee.TasmeeViewModel
import com.example.tasmee.TasmeeWord
import com.example.tasmee.TasmeeWordStatus
import com.example.tasmee.WhisperModelDownloadStatus
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.LocalAlDanafColors
import com.example.ui.theme.UthmanicHafsFontFamily

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TasmeeScreen(
    onOpenQuranPage: (Int) -> Unit,
    onBack: () -> Unit,
    tasmeeViewModel: TasmeeViewModel = viewModel()
) {
    val context = LocalContext.current
    val extendedColors = LocalAlDanafColors.current
    val state by tasmeeViewModel.state.collectAsStateWithLifecycle()
    val surahs by tasmeeViewModel.surahs.collectAsStateWithLifecycle()
    val modelStatuses by tasmeeViewModel.whisperModelStatuses.collectAsStateWithLifecycle()

    var showOfflineModelsSheet by remember { mutableStateOf(false) }
    var showSurahPicker by remember { mutableStateOf(false) }
    var permissionDeniedBanner by remember { mutableStateOf(false) }

    val anyModelDownloaded = remember(modelStatuses) {
        modelStatuses.values.any { it is WhisperModelDownloadStatus.Downloaded }
    }
    val smallestModelSizeMb = remember {
        AVAILABLE_WHISPER_OFFLINE_MODELS.minByOrNull { it.expectedSizeBytes }?.sizeMbFormatted ?: "55.3"
    }
    val selectedSurah = remember(surahs, state.selectedSurahId) {
        surahs.firstOrNull { it.id == state.selectedSurahId }
    }
    val maxAyahInSurah = (selectedSurah?.ayahs?.size ?: 7).coerceAtLeast(1)

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            permissionDeniedBanner = false
            tasmeeViewModel.startOrResumeListening()
        } else {
            permissionDeniedBanner = true
        }
    }

    val triggerMicAction: () -> Unit = {
        if (state.listening.isListening) {
            tasmeeViewModel.stopListening()
        } else {
            val hasMic = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
            if (hasMic) {
                permissionDeniedBanner = false
                tasmeeViewModel.startOrResumeListening()
            } else {
                micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
        }
    }

    BackHandler {
        if (state.step == TasmeeStep.RECITING) {
            tasmeeViewModel.backToSetup()
        } else {
            tasmeeViewModel.stopListening()
            onBack()
        }
    }

    DisposableEffect(Unit) {
        onDispose { tasmeeViewModel.stopListening() }
    }

    if (state.step == TasmeeStep.SETUP) {
        TasmeeSetupContent(
            state = state,
            selectedSurah = selectedSurah,
            maxAyahInSurah = maxAyahInSurah,
            anyModelDownloaded = anyModelDownloaded,
            smallestModelSizeMb = smallestModelSizeMb,
            hasOnlineApiKey = tasmeeViewModel.hasOnlineApiKey(),
            onSelectMode = { tasmeeViewModel.setMode(it) },
            onSelectEngine = { tasmeeViewModel.setEngineMode(it) },
            onOpenSurahPicker = { showSurahPicker = true },
            onRangeChange = { from, to -> tasmeeViewModel.selectRange(state.selectedSurahId, from, to) },
            onOpenOfflineModels = { showOfflineModelsSheet = true },
            onStartReciting = { tasmeeViewModel.beginRecitationSession() },
            onBack = {
                tasmeeViewModel.stopListening()
                onBack()
            }
        )
    } else {
        // STEP 2: Full-screen Madinah Mushaf-style blank recitation page
        val frameColor = extendedColors.mushafFrame
        val textColor = MaterialTheme.colorScheme.onBackground
        val hasMetadata = state.detectedSurahName != null && state.detectedSurahId != null
        val visibleWords = remember(state.words) {
            state.words.filter { it.status != TasmeeWordStatus.HIDDEN }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(extendedColors.mushafPaper)
                .statusBarsPadding()
                .testTag("tasmee_mushaf_screen")
        ) {
            // Minimal Mushaf-mode translucent top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { tasmeeViewModel.backToSetup() },
                        modifier = Modifier.testTag("tasmee_back_to_setup_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "العودة لإعدادات التسميع",
                            tint = textColor.copy(alpha = 0.85f)
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = frameColor.copy(alpha = 0.14f)
                    ) {
                        Text(
                            text = buildString {
                                append(if (state.mode == TasmeeMode.RANGE) "محدد" else "تلقائي")
                                append(" • ")
                                append(if (state.engineMode == TasmeeEngineMode.ONLINE_WHISPER) "أونلاين" else "أوفلاين")
                            },
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (state.totalMatchedWords > 0 || state.totalMistakes > 0) {
                        Text(
                            text = "✓ ${state.totalMatchedWords.toArabicDigits()} • ✗ ${state.totalMistakes.toArabicDigits()}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = textColor.copy(alpha = 0.72f),
                            modifier = Modifier.padding(end = 4.dp)
                        )
                    }
                    IconButton(
                        onClick = { tasmeeViewModel.resetSession() },
                        modifier = Modifier.testTag("tasmee_reset_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "مسح الصفحة والبدء من جديد",
                            tint = textColor.copy(alpha = 0.8f)
                        )
                    }
                }
            }

            // Optional concise inline alert strip for mic denial / missing key / errors
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (permissionDeniedBanner) {
                    CompactStatusStrip(
                        text = "اسمح بإذن الميكروفون لبدء التسميع الصوتي.",
                        isError = true,
                        onDismiss = { permissionDeniedBanner = false }
                    )
                }
                if (state.listening.isMissingApiKey && state.engineMode == TasmeeEngineMode.ONLINE_WHISPER) {
                    CompactStatusStrip(
                        text = "أضف مفتاح WHISPER_API_KEY في لوحة الأسرار (Secrets) في AI Studio لتفعيل Whisper أونلاين.",
                        isError = false,
                        onDismiss = null
                    )
                }
                val errMsg = state.listening.errorMessage
                if (!errMsg.isNullOrBlank() && !state.listening.isMissingApiKey) {
                    CompactStatusStrip(
                        text = errMsg,
                        isError = true,
                        onDismiss = { tasmeeViewModel.clearError() }
                    )
                }
            }

            // Full-page Mushaf canvas matching QuranScreen styling exactly
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                val isLandscape = maxWidth > maxHeight
                val minPageHeight = (maxHeight - 8.dp).coerceAtLeast(300.dp)
                val horizontalPad = if (isLandscape) 24.dp else 16.dp

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = minPageHeight)
                            .padding(horizontal = horizontalPad, vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        // Top Mushaf inner block: Corner Header + Banner + Basmalah + Recited Words
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            // Top corner header (Juz on right, Surah name on left) — identical to MushafPageView
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 24.dp)
                                        .padding(bottom = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = state.activeJuz?.let { formatJuzOrdinalAr(it) } ?: "",
                                        fontFamily = AmiriFontFamily,
                                        fontSize = if (isLandscape) 18.sp else 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = textColor.copy(alpha = 0.85f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.testTag("tasmee_mushaf_juz_header")
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = state.detectedSurahName?.let { formatSurahHeaderCornerName(it) } ?: "",
                                        fontFamily = AmiriFontFamily,
                                        fontSize = if (isLandscape) 18.sp else 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = textColor.copy(alpha = 0.85f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.End,
                                        modifier = Modifier.testTag("tasmee_mushaf_surah_header")
                                    )
                                }
                            }

                            HorizontalDivider(
                                color = frameColor.copy(alpha = 0.22f),
                                thickness = 0.7.dp,
                                modifier = Modifier.padding(bottom = 10.dp)
                            )

                            // Ornate Surah Banner Cartouche (shown immediately in RANGE mode, or once detected in AUTO_BLANK mode)
                            AnimatedVisibility(visible = hasMetadata, enter = fadeIn()) {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    val sId = state.detectedSurahId ?: 1
                                    val sName = state.detectedSurahName ?: ""
                                    SurahBannerCartouche(
                                        surahId = sId,
                                        surahName = sName,
                                        frameColor = frameColor,
                                        accentColor = MaterialTheme.colorScheme.primary,
                                        isLandscape = isLandscape
                                    )
                                    if (state.showBasmalahBeforeFirstAyah) {
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = "بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ",
                                            fontFamily = UthmanicHafsFontFamily,
                                            fontSize = if (isLandscape) 26.sp else 23.sp,
                                            lineHeight = if (isLandscape) 44.sp else 38.sp,
                                            color = textColor,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.padding(vertical = 4.dp)
                                        )
                                    }
                                    if (state.mode == TasmeeMode.RANGE) {
                                        Text(
                                            text = "من آية ${state.selectedFromAyah.toArabicDigits()} إلى آية ${state.selectedToAyah.toArabicDigits()}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = frameColor.copy(alpha = 0.85f),
                                            modifier = Modifier.padding(top = 2.dp, bottom = 6.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                }
                            }

                            // Pure blank Mushaf writing area — fills organically in Madinah Mushaf font as you recite
                            if (visibleWords.isEmpty() || (visibleWords.size == 1 && visibleWords.first().status == TasmeeWordStatus.CURRENT && state.totalMatchedWords == 0)) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = if (hasMetadata) 64.dp else 120.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    if (state.listening.isListening) {
                                        Icon(
                                            imageVector = Icons.Default.GraphicEq,
                                            contentDescription = null,
                                            tint = frameColor.copy(alpha = 0.5f),
                                            modifier = Modifier.size(34.dp)
                                        )
                                    }
                                    Text(
                                        text = when {
                                            state.listening.isListening && state.mode == TasmeeMode.AUTO_BLANK ->
                                                "ابدأ التلاوة وسأتعرف على السورة والآية تلقائياً..."
                                            state.listening.isListening ->
                                                "جارٍ الاستماع... ابدأ القراءة"
                                            state.mode == TasmeeMode.AUTO_BLANK ->
                                                "صفحة مصحف فارغة — اضغط الميكروفون وابدأ من أي موضع"
                                            else ->
                                                "صفحة جاهزة للتسميع — اضغط الميكروفون وابدأ القراءة"
                                        },
                                        fontFamily = AmiriFontFamily,
                                        fontSize = 16.sp,
                                        color = textColor.copy(alpha = 0.42f),
                                        textAlign = TextAlign.Center
                                    )
                                }
                            } else {
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                    FlowRow(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 4.dp, vertical = 6.dp)
                                            .testTag("tasmee_mushaf_words_flow"),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        visibleWords.forEach { word ->
                                            if (word.status == TasmeeWordStatus.CURRENT) return@forEach
                                            TasmeeMushafWord(
                                                word = word,
                                                onMistakeTap = { tasmeeViewModel.openMutashabihatForMistake() }
                                            )
                                            if (word.isLastWordOfAyah) {
                                                Text(
                                                    text = "\uFD3F${word.ayahNumber.toArabicDigits()}\uFD3E",
                                                    fontFamily = UthmanicHafsFontFamily,
                                                    fontSize = 22.sp,
                                                    color = extendedColors.goldAccent,
                                                    modifier = Modifier.align(Alignment.CenterVertically)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Bottom Mushaf footer (Hizb/Rub on right, ornate WahyPageNumberOrnament on left)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 16.dp)
                        ) {
                            if (state.activeHizbQuarter != null && state.detectedPage != null) {
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        val (hizb, rubLabel) = formatHizbAndRub(state.activeHizbQuarter!!)
                                        Text(
                                            text = "الحزب ${hizb.toArabicDigits()} • $rubLabel",
                                            style = if (isLandscape) MaterialTheme.typography.labelLarge else MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 2,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        WahyPageNumberOrnament(
                                            pageNumber = state.detectedPage!!,
                                            isDark = extendedColors.isDark,
                                            isLandscape = isLandscape
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Mistake pause action card (only when stopped on a mistake)
            val activeMistake = state.mistake
            if (state.isPausedOnMistake && activeMistake != null) {
                Surface(
                    shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.9f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("tasmee_mistake_card")
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "خطأ في ${activeMistake.surahName} • آية ${activeMistake.ayahNumber.toArabicDigits()} (سمعت: «${activeMistake.heardWord}»)",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            maxLines = 2
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    val hasMic = ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.RECORD_AUDIO
                                    ) == PackageManager.PERMISSION_GRANTED
                                    if (hasMic) tasmeeViewModel.retryFromMistake()
                                    else micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.error,
                                    contentColor = MaterialTheme.colorScheme.onError
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("tasmee_retry_button")
                            ) {
                                Text("إعادة", maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = { tasmeeViewModel.revealCurrentMistakeWordAndContinue() },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("tasmee_reveal_word_button")
                            ) {
                                Icon(Icons.Default.Visibility, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("كشف", maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = { tasmeeViewModel.openMutashabihatForMistake() },
                                modifier = Modifier
                                    .weight(1.3f)
                                    .heightIn(min = 48.dp)
                                    .testTag("tasmee_open_mutashabihat_button")
                            ) {
                                Icon(Icons.Default.CompareArrows, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    if (activeMistake.mutashabihatCount >= 2) "المتشابهات (${activeMistake.mutashabihatCount.toArabicDigits()})" else "المتشابهات",
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            // Completion celebration bar
            if (state.isSessionCompleted) {
                val total = (state.totalMatchedWords + state.totalMistakes).coerceAtLeast(1)
                val accuracy = ((state.totalMatchedWords * 100f) / total).toInt().coerceIn(0, 100)
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("tasmee_completed_card")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Column {
                                Text("أتممت التسميع بنجاح!", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text("الدقة: ${accuracy.toArabicDigits()}% • أخطاء: ${state.totalMistakes.toArabicDigits()}", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                        OutlinedButton(
                            onClick = { onOpenQuranPage(state.detectedPage ?: 1) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text("المصحف")
                        }
                    }
                }
            }

            // Compact bottom microphone dock
            Surface(
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                tonalElevation = 4.dp,
                border = BorderStroke(0.5.dp, frameColor.copy(alpha = 0.25f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = when {
                            state.listening.isProcessingChunk -> "جارٍ التحليل عبر Whisper..."
                            state.listening.isListening -> "جارٍ الاستماع... اضغط للإيقاف"
                            state.isPausedOnMistake -> "اضغط على الأحمر للمتشابهات"
                            else -> "اضغط الميكروفون وابدأ القراءة"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    val pulseScale by animateFloatAsState(
                        targetValue = if (state.listening.isListening) 1f + (state.listening.audioLevel * 0.22f) else 1f,
                        animationSpec = tween(120),
                        label = "micPulse"
                    )
                    Box(contentAlignment = Alignment.Center) {
                        if (state.listening.isListening) {
                            Box(
                                modifier = Modifier
                                    .size(68.dp)
                                    .scale(pulseScale)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f))
                            )
                        }
                        Surface(
                            shape = CircleShape,
                            color = if (state.listening.isListening) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                            shadowElevation = 3.dp,
                            modifier = Modifier
                                .size(58.dp)
                                .clip(CircleShape)
                                .clickable { triggerMicAction() }
                                .testTag("tasmee_mic_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                if (state.listening.isProcessingChunk) {
                                    CircularProgressIndicator(
                                        strokeWidth = 2.5.dp,
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(24.dp)
                                    )
                                } else {
                                    Icon(
                                        imageVector = if (state.listening.isListening) Icons.Default.Stop else Icons.Default.Mic,
                                        contentDescription = if (state.listening.isListening) "إيقاف" else "بدء التسميع",
                                        tint = if (state.listening.isListening) MaterialTheme.colorScheme.onError else MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(26.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Mutashabihat Bottom Sheet
    if (state.activeMutashabihat.isNotEmpty()) {
        ModalBottomSheet(
            onDismissRequest = { tasmeeViewModel.dismissMutashabihat() },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            MutashabihatSheetContent(
                entries = state.activeMutashabihat,
                onClose = { tasmeeViewModel.dismissMutashabihat() }
            )
        }
    }

    // Offline Whisper Models Bottom Sheet
    if (showOfflineModelsSheet) {
        ModalBottomSheet(
            onDismissRequest = { showOfflineModelsSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            WhisperOfflineModelsSheetContent(
                statuses = modelStatuses,
                onDownload = { tasmeeViewModel.downloadOfflineModel(it) },
                onCancel = { tasmeeViewModel.cancelOfflineModelDownload(it) },
                onDelete = { tasmeeViewModel.deleteOfflineModel(it) },
                onClose = { showOfflineModelsSheet = false }
            )
        }
    }

    // Surah Picker Bottom Sheet
    if (showSurahPicker) {
        ModalBottomSheet(
            onDismissRequest = { showSurahPicker = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            SurahPickerSheetContent(
                surahs = surahs,
                selectedSurahId = state.selectedSurahId,
                onSelect = { surah ->
                    tasmeeViewModel.selectRange(
                        surahId = surah.id,
                        fromAyah = 1,
                        toAyah = surah.ayahs.size.coerceAtMost(10).coerceAtLeast(1)
                    )
                    showSurahPicker = false
                },
                onClose = { showSurahPicker = false }
            )
        }
    }
}

@Composable
private fun TasmeeMushafWord(
    word: TasmeeWord,
    onMistakeTap: () -> Unit
) {
    val extendedColors = LocalAlDanafColors.current
    when (word.status) {
        TasmeeWordStatus.MATCHED -> {
            Text(
                text = word.displayText,
                fontFamily = UthmanicHafsFontFamily,
                fontSize = 25.sp,
                lineHeight = 42.sp,
                color = MaterialTheme.colorScheme.onBackground
            )
        }
        TasmeeWordStatus.REVEALED_BY_HINT -> {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = extendedColors.goldAccent.copy(alpha = 0.22f)
            ) {
                Text(
                    text = word.displayText,
                    fontFamily = UthmanicHafsFontFamily,
                    fontSize = 25.sp,
                    lineHeight = 42.sp,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                )
            }
        }
        TasmeeWordStatus.MISTAKE -> {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.errorContainer,
                border = BorderStroke(1.4.dp, MaterialTheme.colorScheme.error),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { onMistakeTap() }
                    .testTag("tasmee_mistake_word_${word.globalWordIndex}")
            ) {
                Text(
                    text = word.displayText,
                    fontFamily = UthmanicHafsFontFamily,
                    fontSize = 25.sp,
                    lineHeight = 42.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                )
            }
        }
        else -> Unit
    }
}

@Composable
private fun CompactStatusStrip(
    text: String,
    isError: Boolean,
    onDismiss: (() -> Unit)?
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (isError) MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f) else MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                Icons.Default.Info,
                contentDescription = null,
                tint = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            if (onDismiss != null) {
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "إغلاق", modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}
