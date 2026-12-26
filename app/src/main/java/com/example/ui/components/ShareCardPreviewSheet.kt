package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ShareCardPayload
import com.example.data.model.ShareCardTheme
import com.example.ui.theme.AmiriFontFamily
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ShareCardPreviewSheetContent(
    payload: ShareCardPayload,
    initialDarkTheme: Boolean,
    onShared: () -> Unit,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    var selectedTheme by remember {
        mutableStateOf(if (initialDarkTheme) ShareCardTheme.ROYAL_EMERALD else ShareCardTheme.HERITAGE_BEIGE)
    }
    val hasSecondaryNote = remember(payload) {
        when (payload) {
            is ShareCardPayload.AyahCard -> !payload.tafsirText.isNullOrBlank()
            is ShareCardPayload.HadithCard -> !payload.explanationAr.isNullOrBlank()
        }
    }
    var includeSecondaryNote by remember(payload) { mutableStateOf(hasSecondaryNote) }

    val previewBitmap by produceState<Bitmap?>(
        initialValue = null,
        key1 = payload,
        key2 = selectedTheme,
        key3 = includeSecondaryNote
    ) {
        value = withContext(Dispatchers.Default) {
            ShareCardRenderer.renderCardBitmap(
                context = context,
                payload = payload,
                theme = selectedTheme,
                includeSecondaryNote = includeSecondaryNote
            )
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp)
            .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "مشاركة بطاقة مصممة",
                    fontFamily = AmiriFontFamily,
                    fontSize = 23.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = when (payload) {
                        is ShareCardPayload.AyahCard -> "بطاقة قرآنية بخط مصحف المدينة • اختر التصميم المناسب"
                        is ShareCardPayload.HadithCard -> "بطاقة حديث نبوي بخط نسخ مميز • اختر التصميم المناسب"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(
                onClick = onClose,
                modifier = Modifier.testTag("share_card_close_button")
            ) {
                Icon(imageVector = Icons.Default.Close, contentDescription = "إغلاق")
            }
        }

        // Theme selector pills
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ShareCardTheme.entries.forEach { cardTheme ->
                val isSelected = selectedTheme == cardTheme
                Surface(
                    shape = CircleShape,
                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(
                        1.2.dp,
                        if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.28f)
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(CircleShape)
                        .clickable { selectedTheme = cardTheme }
                        .testTag("share_card_theme_${cardTheme.id}")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = Color(cardTheme.bgBottomHex),
                            border = BorderStroke(1.dp, Color(cardTheme.accentHex)),
                            modifier = Modifier.size(16.dp)
                        ) {}
                        Spacer(modifier = Modifier.size(6.dp))
                        Text(
                            text = cardTheme.titleAr,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        if (hasSecondaryNote) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = when (payload) {
                            is ShareCardPayload.AyahCard -> "تضمين خلاصة التفسير في البطاقة"
                            is ShareCardPayload.HadithCard -> "تضمين خلاصة شرح الحديث في البطاقة"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Switch(
                        checked = includeSecondaryNote,
                        onCheckedChange = { includeSecondaryNote = it }
                    )
                }
            }
        }

        // Card Preview
        val bmp = previewBitmap
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 240.dp, max = 420.dp)
        ) {
            if (bmp != null) {
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = "معاينة بطاقة المشاركة",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(8.dp)
                        .clip(RoundedCornerShape(16.dp))
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(260.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "جاري تجهيز البطاقة...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        PillButton(
            text = "مشاركة البطاقة كصورة",
            icon = Icons.Default.Share,
            enabled = bmp != null,
            onClick = {
                val readyBmp = bmp ?: return@PillButton
                val ok = ShareCardRenderer.shareBitmapCard(
                    context = context,
                    bitmap = readyBmp,
                    chooserTitle = "مشاركة البطاقة عبر"
                )
                if (ok) {
                    onShared()
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("share_card_confirm_button")
        )
    }
}
