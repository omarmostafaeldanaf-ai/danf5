package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.toArabicDigits
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.LocalAlDanafColors
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin

enum class SabhaMaterialStyle(
    val id: String,
    val labelAr: String,
    val highlightColor: Color,
    val bodyColor: Color,
    val shadowColor: Color,
    val rimColor: Color,
    val cordColor: Color
) {
    EMERALD_JADE(
        id = "emerald",
        labelAr = "عقيق زمردي",
        highlightColor = Color(0xFF7BE0A4),
        bodyColor = Color(0xFF1B5E3A),
        shadowColor = Color(0xFF0A2918),
        rimColor = Color(0xFFD6B25E),
        cordColor = Color(0xFFC59B43)
    ),
    OLIVE_WOOD(
        id = "wood",
        labelAr = "خشب الزيتون",
        highlightColor = Color(0xFFE0B37C),
        bodyColor = Color(0xFF7C4D25),
        shadowColor = Color(0xFF3E220C),
        rimColor = Color(0xFFD7B66E),
        cordColor = Color(0xFFAA843C)
    ),
    PEARL_AMBER(
        id = "pearl",
        labelAr = "لؤلؤ وكهرمان",
        highlightColor = Color(0xFFFFF8E8),
        bodyColor = Color(0xFFD9B87A),
        shadowColor = Color(0xFF7D5C25),
        rimColor = Color(0xFF285838),
        cordColor = Color(0xFF9C7B3B)
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RealisticMovingBeadsSabha(
    currentCount: Int,
    targetPerCycle: Int,
    materialStyle: SabhaMaterialStyle,
    onSelectMaterial: (SabhaMaterialStyle) -> Unit,
    onAdvanceBead: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val extendedColors = LocalAlDanafColors.current
    val safeTarget = targetPerCycle.coerceAtLeast(1)

    // Continuous animated bead index: whenever currentCount increments by 1,
    // the active bead glides out to the counted side and the next bead slides into the center!
    val animatedBeadPosition by animateFloatAsState(
        targetValue = currentCount.toFloat(),
        animationSpec = spring(
            dampingRatio = 0.70f,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "sabhaBeadPosition"
    )

    val cycleStep = currentCount % safeTarget
    val completedCycles = currentCount / safeTarget
    var dragAccumulatedPx by remember { mutableFloatStateOf(0f) }

    val triggerTasbeeh = {
        val nextCount = currentCount + 1
        if (nextCount % safeTarget == 0) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        } else {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
        onAdvanceBead()
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Material / bead finish picker
        FlowRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SabhaMaterialStyle.entries.forEach { style ->
                val selected = style == materialStyle
                Surface(
                    shape = CircleShape,
                    color = if (selected) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surface
                    },
                    border = BorderStroke(
                        width = if (selected) 1.4.dp else 1.dp,
                        color = if (selected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.outline.copy(alpha = 0.28f)
                        }
                    ),
                    modifier = Modifier
                        .heightIn(min = 42.dp)
                        .clip(CircleShape)
                        .clickable { onSelectMaterial(style) }
                        .testTag("sabha_material_${style.id}")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.radialGradient(
                                        colors = listOf(style.highlightColor, style.bodyColor, style.shadowColor)
                                    )
                                )
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = style.labelAr,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        // Tactile Sabha Arena (Canvas loop + real sliding 3D beads + tassel + center readout)
        Surface(
            shape = RoundedCornerShape(30.dp),
            color = extendedColors.mushafPaper,
            border = BorderStroke(1.2.dp, extendedColors.mushafFrame.copy(alpha = 0.42f)),
            shadowElevation = 4.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
                .heightIn(min = 276.dp)
                .clip(RoundedCornerShape(30.dp))
                .pointerInput(currentCount) {
                    detectTapGestures {
                        triggerTasbeeh()
                    }
                }
                .pointerInput(currentCount) {
                    detectHorizontalDragGestures(
                        onDragStart = { dragAccumulatedPx = 0f },
                        onDragEnd = { dragAccumulatedPx = 0f },
                        onDragCancel = { dragAccumulatedPx = 0f },
                        onHorizontalDrag = { _, dragAmount ->
                            dragAccumulatedPx += dragAmount
                            if (abs(dragAccumulatedPx) >= 48f) {
                                dragAccumulatedPx = 0f
                                triggerTasbeeh()
                            }
                        }
                    )
                }
                .testTag("tasbeeh_tap_circle")
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                val primaryColor = MaterialTheme.colorScheme.primary
                val goldAccent = extendedColors.goldAccent
                val trackGlow = primaryColor.copy(alpha = 0.14f)

                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    val centerX = w * 0.5f

                    // Subtle geometric medallion watermark behind the Sabha strand
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(trackGlow, Color.Transparent),
                            center = Offset(centerX, h * 0.36f),
                            radius = w * 0.45f
                        ),
                        radius = w * 0.45f,
                        center = Offset(centerX, h * 0.36f)
                    )

                    // Curved Sabha loop cord:
                    // Front active track dips smoothly in a catenary/circular arc near upper-mid screen;
                    // Back return strand arches gently underneath to complete the closed Misbaha ring.
                    val arcWidth = w * 0.92f
                    val frontCenterY = h * 0.35f
                    val arcDip = h * 0.14f

                    fun strandPoint(u: Float): Offset {
                        // u in [-4.8 .. +4.8], u = 0 is dead-center focal bead
                        val norm = (u / 4.4f).coerceIn(-1.25f, 1.25f)
                        val x = centerX + norm * (arcWidth * 0.5f)
                        val y = frontCenterY - arcDip * (1f - norm * norm * 0.85f) + arcDip * 0.65f
                        return Offset(x, y)
                    }

                    fun strandAngleDeg(u: Float): Float {
                        val p1 = strandPoint(u - 0.08f)
                        val p2 = strandPoint(u + 0.08f)
                        return (atan2((p2.y - p1.y).toDouble(), (p2.x - p1.x).toDouble()) * 180.0 / PI).toFloat()
                    }

                    // Draw back loop + lower decorative Imam bead & silk tassel (Karkousha)
                    val leftEdge = strandPoint(-4.6f)
                    val rightEdge = strandPoint(4.6f)
                    val imamPos = Offset(centerX, h * 0.83f)

                    val backCordPath = Path().apply {
                        moveTo(leftEdge.x, leftEdge.y)
                        quadraticTo(w * 0.10f, h * 0.78f, imamPos.x, imamPos.y)
                        quadraticTo(w * 0.90f, h * 0.78f, rightEdge.x, rightEdge.y)
                    }
                    drawPath(
                        path = backCordPath,
                        color = materialStyle.cordColor.copy(alpha = 0.42f),
                        style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                    )

                    // Draw subtle smaller background beads along the lower return loop
                    val loopPreviewFractions = listOf(0.16f, 0.28f, 0.40f, 0.60f, 0.72f, 0.84f)
                    loopPreviewFractions.forEach { t ->
                        val bx = if (t < 0.5f) {
                            val lt = t * 2f
                            (1 - lt) * (1 - lt) * leftEdge.x + 2 * (1 - lt) * lt * (w * 0.10f) + lt * lt * imamPos.x
                        } else {
                            val rt = (t - 0.5f) * 2f
                            (1 - rt) * (1 - rt) * imamPos.x + 2 * (1 - rt) * rt * (w * 0.90f) + rt * rt * rightEdge.x
                        }
                        val by = if (t < 0.5f) {
                            val lt = t * 2f
                            (1 - lt) * (1 - lt) * leftEdge.y + 2 * (1 - lt) * lt * (h * 0.78f) + lt * lt * imamPos.y
                        } else {
                            val rt = (t - 0.5f) * 2f
                            (1 - rt) * (1 - rt) * imamPos.y + 2 * (1 - rt) * rt * (h * 0.78f) + rt * rt * rightEdge.y
                        }
                        drawSabhaBead(
                            center = Offset(bx, by),
                            radius = 9.5.dp.toPx(),
                            alpha = 0.55f,
                            isFocused = false,
                            isDivider = false,
                            angleDeg = 0f,
                            style = materialStyle
                        )
                    }

                    // Ornate Imam / Shahid minaret divider + golden tassel at bottom of loop
                    drawImamAndTassel(
                        topAnchor = imamPos,
                        goldColor = goldAccent,
                        style = materialStyle
                    )

                    // Front braided cord spanning the active beads
                    val frontCordPath = Path().apply {
                        val steps = 40
                        for (i in 0..steps) {
                            val u = -4.6f + (9.2f * i / steps)
                            val pt = strandPoint(u)
                            if (i == 0) moveTo(pt.x, pt.y) else lineTo(pt.x, pt.y)
                        }
                    }
                    drawPath(
                        path = frontCordPath,
                        color = materialStyle.cordColor,
                        style = Stroke(width = 3.8.dp.toPx(), cap = StrokeCap.Round)
                    )

                    // Focal marker ring at center (u = 0) showing where each bead settles
                    val focalCenter = strandPoint(0f)
                    drawCircle(
                        color = goldAccent.copy(alpha = 0.35f),
                        radius = 27.dp.toPx(),
                        center = focalCenter,
                        style = Stroke(width = 1.6.dp.toPx())
                    )

                    // Draw individual moving beads indexed cleanly by integer k
                    val minK = floor(animatedBeadPosition).toInt() - 5
                    val maxK = ceil(animatedBeadPosition).toInt() + 5

                    // Draw outer beads first, center-most bead last so layering looks crisp & physical
                    val orderedBeads = (minK..maxK).sortedByDescending { abs(it - animatedBeadPosition) }
                    orderedBeads.forEach { k ->
                        val rel = k - animatedBeadPosition
                        if (abs(rel) <= 4.7f) {
                            val pos = strandPoint(rel)
                            val proximity = (1f - abs(rel) / 4.7f).coerceIn(0f, 1f)
                            val focusBoost = (1f - abs(rel).coerceIn(0f, 1f))
                            val isDivider = k > 0 && k % safeTarget == 0
                            val baseRadius = if (isDivider) 19.5.dp.toPx() else 16.5.dp.toPx()
                            val radius = baseRadius * (0.72f + 0.28f * proximity + 0.16f * focusBoost)
                            val alpha = (0.18f + 0.82f * proximity).coerceIn(0f, 1f)
                            val angle = strandAngleDeg(rel)

                            drawSabhaBead(
                                center = pos,
                                radius = radius,
                                alpha = alpha,
                                isFocused = focusBoost > 0.65f,
                                isDivider = isDivider,
                                angleDeg = angle,
                                style = materialStyle
                            )
                        }
                    }
                }

                // Counter badge centered cleanly between the top active strand and bottom Imam tassel
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(top = 48.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary,
                        shadowElevation = 6.dp,
                        border = BorderStroke(1.6.dp, extendedColors.goldAccent.copy(alpha = 0.8f))
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(horizontal = 28.dp, vertical = 10.dp)
                        ) {
                            Text(
                                text = currentCount.toArabicDigits(),
                                fontSize = 36.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                            Text(
                                text = "الخرزة ${(if (cycleStep == 0 && currentCount > 0) safeTarget else cycleStep).toArabicDigits()} من ${safeTarget.toArabicDigits()} • الدورة ${(completedCycles + 1).toArabicDigits()}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.92f)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "اضغط أو اسحب لتحريك الخرزة",
                        fontFamily = AmiriFontFamily,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

private fun DrawScope.drawSabhaBead(
    center: Offset,
    radius: Float,
    alpha: Float,
    isFocused: Boolean,
    isDivider: Boolean,
    angleDeg: Float,
    style: SabhaMaterialStyle
) {
    // Contact shadow below each bead
    drawCircle(
        color = Color.Black.copy(alpha = (0.18f * alpha).coerceIn(0f, 0.35f)),
        radius = radius * 0.95f,
        center = Offset(center.x, center.y + radius * 0.24f)
    )

    rotate(degrees = angleDeg, pivot = center) {
        if (isDivider) {
            // Elongated gold-trimmed divider bead ("الشاهد / الفاصلة") at every 33rd count
            val ovalW = radius * 2.2f
            val ovalH = radius * 1.45f
            val topLeft = Offset(center.x - ovalW * 0.5f, center.y - ovalH * 0.5f)
            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFFFFF2C2).copy(alpha = alpha),
                        style.rimColor.copy(alpha = alpha),
                        Color(0xFF7B5A1B).copy(alpha = alpha)
                    ),
                    center = Offset(center.x - radius * 0.25f, center.y - radius * 0.25f),
                    radius = radius * 1.6f
                ),
                topLeft = topLeft,
                size = androidx.compose.ui.geometry.Size(ovalW, ovalH)
            )
            drawOval(
                color = style.shadowColor.copy(alpha = 0.38f * alpha),
                topLeft = topLeft,
                size = androidx.compose.ui.geometry.Size(ovalW, ovalH),
                style = Stroke(width = 1.2.dp.toPx())
            )
        } else {
            // Main 3D sculpted spherical bead
            val specularCenter = Offset(center.x - radius * 0.32f, center.y - radius * 0.34f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        style.highlightColor.copy(alpha = alpha),
                        style.bodyColor.copy(alpha = alpha),
                        style.shadowColor.copy(alpha = alpha)
                    ),
                    center = specularCenter,
                    radius = radius * 1.42f
                ),
                radius = radius,
                center = center
            )

            // Crisp specular gleam dot
            drawCircle(
                color = Color.White.copy(alpha = (if (isFocused) 0.58f else 0.42f) * alpha),
                radius = radius * 0.20f,
                center = specularCenter
            )

            // Subtle gold/brass bead caps at the left & right cord holes
            val capOffset = radius * 0.86f
            drawLine(
                color = style.rimColor.copy(alpha = 0.9f * alpha),
                start = Offset(center.x - capOffset, center.y - radius * 0.32f),
                end = Offset(center.x - capOffset, center.y + radius * 0.32f),
                strokeWidth = 2.1.dp.toPx(),
                cap = StrokeCap.Round
            )
            drawLine(
                color = style.rimColor.copy(alpha = 0.9f * alpha),
                start = Offset(center.x + capOffset, center.y - radius * 0.32f),
                end = Offset(center.x + capOffset, center.y + radius * 0.32f),
                strokeWidth = 2.1.dp.toPx(),
                cap = StrokeCap.Round
            )

            if (isFocused) {
                drawCircle(
                    color = style.rimColor.copy(alpha = 0.75f * alpha),
                    radius = radius,
                    center = center,
                    style = Stroke(width = 1.6.dp.toPx())
                )
            }
        }
    }
}

private fun DrawScope.drawImamAndTassel(
    topAnchor: Offset,
    goldColor: Color,
    style: SabhaMaterialStyle
) {
    // Minaret/cone Al-Imam bead
    val coneW = 13.dp.toPx()
    val coneH = 20.dp.toPx()
    val imamPath = Path().apply {
        moveTo(topAnchor.x, topAnchor.y - 6.dp.toPx())
        lineTo(topAnchor.x + coneW * 0.45f, topAnchor.y + coneH * 0.5f)
        lineTo(topAnchor.x + coneW * 0.28f, topAnchor.y + coneH)
        lineTo(topAnchor.x - coneW * 0.28f, topAnchor.y + coneH)
        lineTo(topAnchor.x - coneW * 0.45f, topAnchor.y + coneH * 0.5f)
        close()
    }
    drawPath(
        path = imamPath,
        brush = Brush.verticalGradient(
            colors = listOf(style.highlightColor, style.bodyColor, style.shadowColor),
            startY = topAnchor.y - 6.dp.toPx(),
            endY = topAnchor.y + coneH
        )
    )
    // Gold collar + silk tassel threads hanging downward
    val tasselStartY = topAnchor.y + coneH + 2.dp.toPx()
    drawCircle(
        color = goldColor,
        radius = 4.dp.toPx(),
        center = Offset(topAnchor.x, tasselStartY)
    )
    val fanAngles = listOf(-14f, -7f, 0f, 7f, 14f)
    fanAngles.forEach { dx ->
        drawLine(
            color = goldColor.copy(alpha = 0.72f),
            start = Offset(topAnchor.x, tasselStartY + 2.dp.toPx()),
            end = Offset(topAnchor.x + dx.dp.toPx() * 0.55f, tasselStartY + 18.dp.toPx()),
            strokeWidth = 1.8.dp.toPx(),
            cap = StrokeCap.Round
        )
    }
}
