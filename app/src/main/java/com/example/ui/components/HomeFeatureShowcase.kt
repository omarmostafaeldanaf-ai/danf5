package com.example.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.toArabicDigits
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.LocalAlDanafColors

@Composable
fun HomeFeatureShowcaseSection(
    downloadedSurahsCount: Int,
    muezzinName: String,
    cityName: String,
    onOpenTasmee: () -> Unit,
    onOpenOfflineDownloads: () -> Unit,
    onOpenAdhan: () -> Unit,
    onPinWidget: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = LocalAlDanafColors.current.isDark

    // Distinct, theme-adaptive accents for each showcase card
    val tasmeeAccent = if (isDark) Color(0xFF7BE0AD) else Color(0xFF1F6A4A)
    val tasmeeSurface = if (isDark) Color(0xFF0E1D17) else Color(0xFFEEF8F3)
    val tasmeeBadgeBg = Color(0xD90A1F16)

    val offlineAccent = if (isDark) Color(0xFFE7B866) else Color(0xFF9A6820)
    val offlineSurface = if (isDark) Color(0xFF1A140E) else Color(0xFFFFF8EC)
    val offlineBadgeBg = Color(0xD920140A)

    val adhanAccent = if (isDark) Color(0xFF8CC4F7) else Color(0xFF1F5D93)
    val adhanSurface = if (isDark) Color(0xFF0E1826) else Color(0xFFF0F6FC)
    val adhanBadgeBg = Color(0xD90A192D)

    val widgetAccent = if (isDark) Color(0xFF6FE0B8) else Color(0xFF116D54)
    val widgetSurface = if (isDark) Color(0xFF0E1D19) else Color(0xFFEEF9F5)
    val widgetBadgeBg = Color(0xD9092019)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Section header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(24.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "خدمات وتخصيص متقدمة",
                    fontFamily = AmiriFontFamily,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "مزايا أساسية للاستماع بلا إنترنت وضبط الآذان وتخصيص شاشتك",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // 0. Smart Quran Recitation (Tasmee with Whisper) Showcase Card
        HomeEditorialFeatureCard(
            imageResId = R.drawable.img_home_banner_forest,
            imageContentDescription = "التسميع القرآني الذكي",
            badgeText = "Whisper • تلقائي ومحدد",
            title = "التسميع القرآني الذكي",
            subtitle = "افتح صفحة مصحف بيضاء وتعرّف تلقائي على السورة والآية مع المتشابهات وتنبيه الأخطاء",
            actionText = "ابدأ التسميع",
            icon = Icons.Default.Mic,
            accentColor = tasmeeAccent,
            bodyContainerColor = tasmeeSurface,
            badgeBgColor = tasmeeBadgeBg,
            badgeTextColor = Color(0xFFB7F4D4),
            isDark = isDark,
            onClick = onOpenTasmee,
            testTag = "home_tasmee_showcase_card"
        )

        // 1. Offline Quran Recitations Showcase Card
        HomeEditorialFeatureCard(
            imageResId = R.drawable.img_feature_offline,
            imageContentDescription = "تلاوات القرآن بدون إنترنت",
            badgeText = if (downloadedSurahsCount > 0) {
                "${downloadedSurahsCount.toArabicDigits()} سورة جاهزة أوفلاين"
            } else {
                "استماع بدون إنترنت"
            },
            title = "تلاوات القرآن بدون إنترنت",
            subtitle = if (downloadedSurahsCount > 0) {
                "تلاواتك المحمّلة جاهزة الآن للتشغيل السريع في أي مكان دون استهلاك الباقة"
            } else {
                "حمّل السور بصوت قارئك المفضل واستمع بخشوع في السفر أو بدون شبكة"
            },
            actionText = "إدارة التحميلات",
            icon = Icons.Default.CloudDownload,
            accentColor = offlineAccent,
            bodyContainerColor = offlineSurface,
            badgeBgColor = offlineBadgeBg,
            badgeTextColor = Color(0xFFF6D99C),
            isDark = isDark,
            onClick = onOpenOfflineDownloads,
            testTag = "home_offline_downloads_card"
        )

        // 2. Prayer Times & Adhan Settings Showcase Card
        HomeEditorialFeatureCard(
            imageResId = R.drawable.img_feature_adhan,
            imageContentDescription = "إعدادات الصلاة والآذان",
            badgeText = cityName,
            title = "إعدادات الصلاة والآذان",
            subtitle = "المؤذن الحالي: $muezzinName • تحكّم في أصوات الآذان والتنبيهات والموقع بدقة",
            actionText = "ضبط الآذان",
            icon = Icons.Default.NotificationsActive,
            accentColor = adhanAccent,
            bodyContainerColor = adhanSurface,
            badgeBgColor = adhanBadgeBg,
            badgeTextColor = Color(0xFFC5E3FD),
            isDark = isDark,
            onClick = onOpenAdhan,
            testTag = "home_adhan_card"
        )

        // 3. Prayer Times Home Widget Showcase Card
        HomeEditorialFeatureCard(
            imageResId = R.drawable.img_feature_widget,
            imageContentDescription = "إضافة ويدجت مواعيد الصلاة",
            badgeText = "يدعم الشاشة الرئيسية",
            title = "ويدجت مواعيد الصلاة",
            subtitle = "أضف لوحة فخمة لمواقيت الصلاة والتاريخ الهجري تتحدث تلقائياً على شاشة هاتفك",
            actionText = "إضافة للشاشة",
            icon = Icons.Default.Widgets,
            accentColor = widgetAccent,
            bodyContainerColor = widgetSurface,
            badgeBgColor = widgetBadgeBg,
            badgeTextColor = Color(0xFFB3F4DC),
            isDark = isDark,
            onClick = onPinWidget,
            testTag = "home_pin_widget_card"
        )
    }
}

@Composable
private fun HomeEditorialFeatureCard(
    @DrawableRes imageResId: Int,
    imageContentDescription: String,
    badgeText: String,
    title: String,
    subtitle: String,
    actionText: String,
    icon: ImageVector,
    accentColor: Color,
    bodyContainerColor: Color,
    badgeBgColor: Color,
    badgeTextColor: Color,
    isDark: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    val shape = RoundedCornerShape(26.dp)
    Surface(
        shape = shape,
        color = bodyContainerColor,
        shadowElevation = 5.dp,
        border = BorderStroke(1.2.dp, accentColor.copy(alpha = if (isDark) 0.42f else 0.36f)),
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Top unobstructed visual artwork banner with soft bottom blend & floating badge
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(142.dp)
            ) {
                Image(
                    painter = painterResource(id = imageResId),
                    contentDescription = imageContentDescription,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )

                // Soft bottom feather melting artwork naturally into card body
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0f to Color(0x28000000),
                                0.55f to Color.Transparent,
                                0.88f to bodyContainerColor.copy(alpha = 0.55f),
                                1f to bodyContainerColor
                            )
                        )
                )

                // Top-end status badge pill over artwork
                Surface(
                    shape = CircleShape,
                    color = badgeBgColor,
                    border = BorderStroke(0.9.dp, badgeTextColor.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(12.dp)
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = badgeTextColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp)
                    )
                }

                // Subtle ornamental star corner accent on top-start
                IslamicEightPointStar(
                    color = Color(0x38FFFFFF),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp)
                        .size(34.dp)
                )

                // Overlapping circular emblem bridging artwork and card content
                Surface(
                    shape = CircleShape,
                    color = accentColor,
                    shadowElevation = 6.dp,
                    border = BorderStroke(3.dp, bodyContainerColor),
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = 16.dp)
                        .offset(y = 18.dp)
                        .size(48.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = if (isDark) Color(0xFF101312) else Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }

            // Crisp high-contrast text & action footer
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 18.dp, end = 18.dp, top = 24.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = title,
                    fontFamily = AmiriFontFamily,
                    fontSize = 22.sp,
                    lineHeight = 28.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    lineHeight = 20.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(2.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = CircleShape,
                        color = accentColor.copy(alpha = if (isDark) 0.2f else 0.14f),
                        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.55f)),
                        modifier = Modifier.heightIn(min = 38.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                        ) {
                            Text(
                                text = actionText,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = accentColor,
                                maxLines = 1
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = null,
                                tint = accentColor,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
