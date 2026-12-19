package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.data.model.AppSettings
import com.example.data.model.toArabicDigits
import com.example.domain.CompassState
import com.example.ui.MainViewModel
import com.example.ui.PrayerUiState
import com.example.ui.components.PillButton
import com.example.ui.components.floatingNavBottomPadding
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.LocalAlDanafColors
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun QiblaScreen(
    viewModel: MainViewModel,
    settings: AppSettings,
    prayerUiState: PrayerUiState,
    compassState: CompassState
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current

    DisposableEffect(Unit) {
        viewModel.startQiblaCompass()
        onDispose { viewModel.stopQiblaCompass() }
    }

    val locationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
        onResult = { res ->
            if (res.values.any { it }) viewModel.refreshLocationFromGps()
        }
    )

    val qiblaBearing = prayerUiState.qiblaBearing.toFloat()
    val rawDiff = ((qiblaBearing - compassState.azimuthDegrees + 540f) % 360f) - 180f
    val isAligned = abs(rawDiff) <= 4f && compassState.hasCompassSensor

    var wasAligned by remember { mutableStateOf(false) }
    LaunchedEffect(isAligned) {
        if (isAligned && !wasAligned) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        }
        wasAligned = isAligned
    }

    val dialRotation by animateFloatAsState(
        targetValue = -compassState.azimuthDegrees,
        animationSpec = spring(stiffness = 220f),
        label = "compassDialRotation"
    )

    val primaryColor = MaterialTheme.colorScheme.primary
    val goldColor = LocalAlDanafColors.current.goldAccent
    val onSurface = MaterialTheme.colorScheme.onSurface
    val outlineColor = MaterialTheme.colorScheme.outline

    val bottomPad = floatingNavBottomPadding(108.dp)
    val density = LocalDensity.current

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        val stackCards = maxWidth < 340.dp || density.fontScale >= 1.55f

        Column(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxSize()
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(top = 12.dp, bottom = bottomPad),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "اتجاه القبلة",
                fontFamily = AmiriFontFamily,
                fontSize = 30.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.fillMaxWidth()
            )

            // Status Pill
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = if (isAligned) primaryColor else MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, if (isAligned) primaryColor else outlineColor.copy(alpha = 0.35f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("qibla_status_pill")
            ) {
                Text(
                    text = when {
                        !compassState.hasCompassSensor -> "مستشعر البوصلة غير متوفر على هذا الجهاز — اتجه نحو ${qiblaBearing.toInt().toArabicDigits()} درجة"
                        isAligned -> "أنت الآن باتجاه القبلة تماماً"
                        else -> "أدر الهاتف حتى يتطابق مؤشر الكعبة مع أعلى الشاشة"
                    },
                    style = MaterialTheme.typography.labelLarge,
                    color = if (isAligned) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
                )
            }

            // Ornate Qibla Compass Canvas
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.86f)
                    .widthIn(max = 340.dp)
                    .aspectRatio(1f),
                contentAlignment = Alignment.Center
            ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val radius = size.minDimension * 0.45f

                // Fixed top alignment notch
                drawLine(
                    color = if (isAligned) primaryColor else goldColor,
                    start = Offset(center.x, center.y - radius - 18.dp.toPx()),
                    end = Offset(center.x, center.y - radius - 2.dp.toPx()),
                    strokeWidth = 4.dp.toPx(),
                    cap = StrokeCap.Round
                )

                // Outer decorative ring
                drawCircle(
                    color = if (isAligned) primaryColor else goldColor.copy(alpha = 0.65f),
                    radius = radius,
                    center = center,
                    style = Stroke(width = 3.dp.toPx())
                )
                drawCircle(
                    color = outlineColor.copy(alpha = 0.25f),
                    radius = radius * 0.86f,
                    center = center,
                    style = Stroke(width = 1.2.dp.toPx())
                )

                rotate(degrees = dialRotation, pivot = center) {
                    // Degree ticks
                    for (deg in 0 until 360 step 15) {
                        val rad = Math.toRadians((deg - 90).toDouble())
                        val inner = if (deg % 90 == 0) radius * 0.84f else radius * 0.90f
                        val start = Offset(
                            center.x + (inner * cos(rad)).toFloat(),
                            center.y + (inner * sin(rad)).toFloat()
                        )
                        val end = Offset(
                            center.x + (radius * 0.97f * cos(rad)).toFloat(),
                            center.y + (radius * 0.97f * sin(rad)).toFloat()
                        )
                        drawLine(
                            color = if (deg == 0) primaryColor else onSurface.copy(alpha = 0.5f),
                            start = start,
                            end = end,
                            strokeWidth = if (deg % 90 == 0) 3.dp.toPx() else 1.5.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }

                    // Qibla Arrow Pointer rotated to qiblaBearing relative to North
                    rotate(degrees = qiblaBearing, pivot = center) {
                        val arrowTip = Offset(center.x, center.y - radius * 0.78f)
                        val leftWing = Offset(center.x - 14.dp.toPx(), center.y - radius * 0.45f)
                        val rightWing = Offset(center.x + 14.dp.toPx(), center.y - radius * 0.45f)
                        val tail = Offset(center.x, center.y + radius * 0.35f)

                        val arrowPath = Path().apply {
                            moveTo(arrowTip.x, arrowTip.y)
                            lineTo(rightWing.x, rightWing.y)
                            lineTo(center.x, center.y - radius * 0.52f)
                            lineTo(leftWing.x, leftWing.y)
                            close()
                        }
                        drawPath(arrowPath, color = if (isAligned) primaryColor else goldColor)
                        drawLine(
                            color = if (isAligned) primaryColor else goldColor,
                            start = Offset(center.x, center.y - radius * 0.55f),
                            end = tail,
                            strokeWidth = 4.dp.toPx(),
                            cap = StrokeCap.Round
                        )

                        // Kaaba square symbol at tip of Qibla needle
                        val kaabaSize = 20.dp.toPx()
                        drawRect(
                            color = Color(0xFF1A1A1A),
                            topLeft = Offset(center.x - kaabaSize / 2f, center.y - radius * 0.78f - kaabaSize - 4.dp.toPx()),
                            size = androidx.compose.ui.geometry.Size(kaabaSize, kaabaSize)
                        )
                        drawLine(
                            color = Color(0xFFD4AF37),
                            start = Offset(center.x - kaabaSize / 2f, center.y - radius * 0.78f - kaabaSize * 0.65f - 4.dp.toPx()),
                            end = Offset(center.x + kaabaSize / 2f, center.y - radius * 0.78f - kaabaSize * 0.65f - 4.dp.toPx()),
                            strokeWidth = 2.5.dp.toPx()
                        )
                    }
                }

                // Center Pivot
                drawCircle(color = primaryColor, radius = 9.dp.toPx(), center = center)
                drawCircle(color = Color.White, radius = 4.dp.toPx(), center = center)
            }
        }

        // Info Cards
        if (stackCards) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                QiblaStatCard(
                    label = "زاوية القبلة",
                    value = "${qiblaBearing.toInt().toArabicDigits()}°",
                    valueColor = MaterialTheme.colorScheme.primary,
                    outlineColor = outlineColor,
                    modifier = Modifier.fillMaxWidth()
                )
                QiblaStatCard(
                    label = "المسافة للكعبة",
                    value = "${prayerUiState.distanceToKaabaKm.toArabicDigits()} كم",
                    valueColor = MaterialTheme.colorScheme.onSurface,
                    outlineColor = outlineColor,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Max),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                QiblaStatCard(
                    label = "زاوية القبلة",
                    value = "${qiblaBearing.toInt().toArabicDigits()}°",
                    valueColor = MaterialTheme.colorScheme.primary,
                    outlineColor = outlineColor,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                )
                QiblaStatCard(
                    label = "المسافة للكعبة",
                    value = "${prayerUiState.distanceToKaabaKm.toArabicDigits()} كم",
                    valueColor = MaterialTheme.colorScheme.onSurface,
                    outlineColor = outlineColor,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                )
            }
        }

        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, outlineColor.copy(alpha = 0.25f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.LocationOn,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "الموقع المستخدم: ${settings.location.cityName}",
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.weight(1f)
                    )
                }

                if (compassState.lowAccuracy) {
                    Text(
                        text = "يرجى تحريك الهاتف بشكل رقم ٨ لمعايرة البوصلة بدقة أعلى.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                PillButton(
                    text = "تحديث الموقع عبر GPS",
                    icon = Icons.Default.MyLocation,
                    onClick = {
                        val fine = ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.ACCESS_FINE_LOCATION
                        ) == PackageManager.PERMISSION_GRANTED
                        val coarse = ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.ACCESS_COARSE_LOCATION
                        ) == PackageManager.PERMISSION_GRANTED
                        if (fine || coarse) {
                            viewModel.refreshLocationFromGps()
                        } else {
                            locationLauncher.launch(
                                arrayOf(
                                    Manifest.permission.ACCESS_COARSE_LOCATION,
                                    Manifest.permission.ACCESS_FINE_LOCATION
                                )
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
        }
    }
}

@Composable
private fun QiblaStatCard(
    label: String,
    value: String,
    valueColor: Color,
    outlineColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, outlineColor.copy(alpha = 0.25f)),
        modifier = modifier
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                color = valueColor,
                textAlign = TextAlign.Center
            )
        }
    }
}
