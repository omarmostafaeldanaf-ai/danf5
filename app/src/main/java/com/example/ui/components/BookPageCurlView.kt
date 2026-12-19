package com.example.ui.components

import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

private val NaturalPaperEasing = CubicBezierEasing(0.18f, 0.72f, 0.28f, 1f)
private val QuickFlickEasing = CubicBezierEasing(0.12f, 0.85f, 0.22f, 1f)

/**
 * Physical Arabic (RTL) Mushaf page-curl pager engineered for smooth 60/120fps rendering:
 * - Synchronous 1:1 horizontal drag tracking with interruptible momentum & velocity-aware settling.
 * - Diagonal corner-peel curvature driven by where the user grabs the page vertically.
 * - Theme-aware cylindrical paper shading across both light parchment and dark AMOLED themes.
 * - Live mirrored back-of-page ink bleed-through recorded via Compose GraphicsLayer (zero fake lines).
 * - Curved Bezier drop shadows, right-spine crease depth, subtle revealed-page parallax,
 *   elastic edge resistance on pages 1 & 604, and light tactile tick on page commit.
 */
@Composable
fun BookPageCurlView(
    currentPage: Int,
    pageCount: Int,
    paperColor: Color,
    frameAccentColor: Color,
    onPageChanged: (Int) -> Unit,
    modifier: Modifier = Modifier,
    pageContent: @Composable (pageNumber: Int) -> Unit
) {
    val coroutineScope = rememberCoroutineScope()
    val density = LocalDensity.current
    val view = LocalView.current

    // curlOffsetPx > 0f: turning FORWARD (RTL: dragging left-to-right, peeling activePage to reveal activePage + 1)
    // curlOffsetPx < 0f: turning BACKWARD (RTL: dragging right-to-left, uncurling activePage - 1 back over activePage)
    val curlAnim = remember { Animatable(0f) }
    val touchYAnim = remember { Animatable(0.5f) }
    val edgeOverscrollAnim = remember { Animatable(0f) }

    var activePage by remember { mutableIntStateOf(currentPage.coerceIn(1, pageCount)) }
    var isDragging by remember { mutableStateOf(false) }
    var dragOffsetPx by remember { mutableFloatStateOf(0f) }
    var dragTouchYRatio by remember { mutableFloatStateOf(0.5f) }
    var dragEdgeOverscrollPx by remember { mutableFloatStateOf(0f) }
    var settleJob by remember { mutableStateOf<Job?>(null) }

    // Remembered Path instances reused across frames to eliminate GC allocations at 90/120Hz.
    val creaseClipPath = remember { Path() }
    val underShadowPath = remember { Path() }
    val flapPath = remember { Path() }
    val flapCreaseLinePath = remember { Path() }
    val flapOuterShadowPath = remember { Path() }
    val flapEdgeHighlightPath = remember { Path() }

    val topPageLayer = rememberGraphicsLayer()

    val latestPageCount by rememberUpdatedState(pageCount)
    val latestOnPageChanged by rememberUpdatedState(onPageChanged)

    val isDarkPaper = remember(paperColor) { paperColor.luminance() < 0.45f }
    val shadeValley = remember(paperColor, isDarkPaper) {
        if (isDarkPaper) lerp(paperColor, Color.Black, 0.48f)
        else lerp(paperColor, Color(0xFF8A795E), 0.26f)
    }
    val shadeMid = remember(paperColor, isDarkPaper) {
        if (isDarkPaper) lerp(paperColor, Color.White, 0.05f) else paperColor
    }
    val shadeHighlight = remember(paperColor, isDarkPaper) {
        if (isDarkPaper) lerp(paperColor, Color.White, 0.16f)
        else lerp(paperColor, Color.White, 0.42f)
    }
    val shadeOuterLip = remember(paperColor, isDarkPaper) {
        if (isDarkPaper) lerp(paperColor, Color.Black, 0.36f)
        else lerp(paperColor, Color(0xFF7A6A4F), 0.32f)
    }
    val flapBorderColor = remember(frameAccentColor, isDarkPaper) {
        if (isDarkPaper) lerp(frameAccentColor, Color.White, 0.22f).copy(alpha = 0.24f)
        else lerp(frameAccentColor, Color(0xFF5D4D36), 0.28f).copy(alpha = 0.28f)
    }

    LaunchedEffect(currentPage, pageCount) {
        val clamped = currentPage.coerceIn(1, pageCount)
        if (activePage != clamped && !isDragging && settleJob == null) {
            curlAnim.snapTo(0f)
            dragOffsetPx = 0f
            edgeOverscrollAnim.snapTo(0f)
            dragEdgeOverscrollPx = 0f
            activePage = clamped
        }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val widthPx = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
        val heightPx = with(density) { maxHeight.toPx() }.coerceAtLeast(1f)
        val maxOverscrollPx = with(density) { 38.dp.toPx() }
        val maxArchBendPx = with(density) { 42.dp.toPx() }
        val maxDiagonalTiltPx = with(density) { 26.dp.toPx() }
        val underShadowWidthPx = with(density) { 58.dp.toPx() }
        val outerShadowWidthPx = with(density) { 34.dp.toPx() }
        val spineShadowWidthPx = with(density) { 26.dp.toPx() }

        val offsetPx = if (isDragging) dragOffsetPx else curlAnim.value
        val touchYRatio = if (isDragging) dragTouchYRatio else touchYAnim.value
        val edgeOverscrollPx = if (isDragging) dragEdgeOverscrollPx else edgeOverscrollAnim.value

        val isTurningForward = offsetPx > 0.5f && activePage < pageCount
        val isTurningBackward = offsetPx < -0.5f && activePage > 1

        val forwardProgress = if (isTurningForward) (offsetPx / widthPx).coerceIn(0f, 1f) else 0f
        val backwardProgress = if (isTurningBackward) (1f - (-offsetPx / widthPx)).coerceIn(0f, 1f) else 1f

        val topPage = when {
            isTurningForward -> activePage
            isTurningBackward -> activePage - 1
            else -> activePage
        }
        val bottomPage = when {
            isTurningForward -> activePage + 1
            isTurningBackward -> activePage
            else -> null
        }
        val curlProgress = when {
            isTurningForward -> forwardProgress
            isTurningBackward -> backwardProgress
            else -> 0f
        }

        // Subtle curved Bezier geometry helper matching top clip, shadow, and flap pixel-for-pixel
        fun computeGeometry(progress: Float, w: Float, h: Float, yRatio: Float): CurlGeometry {
            val foldX = progress * w
            val bendSin = sin(progress * PI).toFloat()
            val archBend = bendSin * maxArchBendPx
            val tiltOffset = (0.5f - yRatio) * bendSin * maxDiagonalTiltPx
            val topFoldX = (foldX + tiltOffset).coerceIn(0f, w)
            val bottomFoldX = (foldX - tiltOffset).coerceIn(0f, w)
            val controlX = (foldX - archBend).coerceAtLeast(0f)
            val flapWidth = min(foldX * 0.88f, (w - foldX) * 0.94f) * (0.42f + 0.58f * bendSin)
            val topFlapRightX = (topFoldX + flapWidth).coerceAtMost(w)
            val bottomFlapRightX = (bottomFoldX + flapWidth).coerceAtMost(w)
            val rightControlX = (foldX + flapWidth - archBend * 0.58f).coerceAtLeast(foldX).coerceAtMost(w)
            return CurlGeometry(
                foldX = foldX,
                bendSin = bendSin,
                archBend = archBend,
                topFoldX = topFoldX,
                bottomFoldX = bottomFoldX,
                controlX = controlX,
                flapWidth = flapWidth,
                topFlapRightX = topFlapRightX,
                bottomFlapRightX = bottomFlapRightX,
                rightControlX = rightControlX
            )
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    if (abs(edgeOverscrollPx) > 0.1f) {
                        translationX = edgeOverscrollPx
                    }
                }
                .pointerInput(Unit) {
                    val velocityTracker = VelocityTracker()
                    detectHorizontalDragGestures(
                        onDragStart = { startOffset ->
                            // Gracefully interrupt any ongoing settle animation so rapid flipping feels instant.
                            val prevJob = settleJob
                            if (prevJob != null) {
                                prevJob.cancel()
                                settleJob = null
                                dragOffsetPx = curlAnim.value
                                dragTouchYRatio = touchYAnim.value
                                dragEdgeOverscrollPx = edgeOverscrollAnim.value
                            } else {
                                dragOffsetPx = curlAnim.value
                                dragEdgeOverscrollPx = edgeOverscrollAnim.value
                                dragTouchYRatio = (startOffset.y / heightPx).coerceIn(0.12f, 0.88f)
                            }
                            velocityTracker.resetTracking()
                            isDragging = true
                        },
                        onHorizontalDrag = { change, dragAmount ->
                            change.consume()
                            velocityTracker.addPosition(change.uptimeMillis, change.position)
                            dragTouchYRatio = (dragTouchYRatio * 0.82f + (change.position.y / heightPx).coerceIn(0.12f, 0.88f) * 0.18f)

                            val rawNext = dragOffsetPx + dragAmount
                            val count = latestPageCount
                            when {
                                rawNext > 0f && activePage >= count -> {
                                    dragOffsetPx = 0f
                                    dragEdgeOverscrollPx = (dragEdgeOverscrollPx + dragAmount * 0.18f)
                                        .coerceIn(0f, maxOverscrollPx)
                                }
                                rawNext < 0f && activePage <= 1 -> {
                                    dragOffsetPx = 0f
                                    dragEdgeOverscrollPx = (dragEdgeOverscrollPx + dragAmount * 0.18f)
                                        .coerceIn(-maxOverscrollPx, 0f)
                                }
                                else -> {
                                    dragEdgeOverscrollPx = 0f
                                    val minBound = if (activePage > 1) -widthPx else 0f
                                    val maxBound = if (activePage < count) widthPx else 0f
                                    dragOffsetPx = rawNext.coerceIn(minBound, maxBound)
                                }
                            }
                        },
                        onDragCancel = {
                            val startOffset = dragOffsetPx
                            val startOverscroll = dragEdgeOverscrollPx
                            val startY = dragTouchYRatio
                            isDragging = false
                            settleJob = coroutineScope.launch {
                                curlAnim.snapTo(startOffset)
                                touchYAnim.snapTo(startY)
                                edgeOverscrollAnim.snapTo(startOverscroll)
                                try {
                                    launch {
                                        touchYAnim.animateTo(0.5f, tween(280, easing = NaturalPaperEasing))
                                    }
                                    if (abs(startOverscroll) > 0.5f) {
                                        edgeOverscrollAnim.animateTo(
                                            0f,
                                            spring(dampingRatio = 0.75f, stiffness = Spring.StiffnessMedium)
                                        )
                                    }
                                    if (abs(startOffset) > 0.5f) {
                                        curlAnim.animateTo(0f, tween(300, easing = NaturalPaperEasing))
                                    }
                                } finally {
                                    dragOffsetPx = 0f
                                    dragEdgeOverscrollPx = 0f
                                    settleJob = null
                                }
                            }
                        },
                        onDragEnd = {
                            val cur = dragOffsetPx
                            val curOverscroll = dragEdgeOverscrollPx
                            val startY = dragTouchYRatio
                            val velocityX = velocityTracker.calculateVelocity().x
                            val count = latestPageCount
                            isDragging = false

                            settleJob = coroutineScope.launch {
                                curlAnim.snapTo(cur)
                                touchYAnim.snapTo(startY)
                                edgeOverscrollAnim.snapTo(curOverscroll)
                                try {
                                    if (abs(curOverscroll) > 0.5f) {
                                        edgeOverscrollAnim.animateTo(
                                            0f,
                                            spring(dampingRatio = 0.74f, stiffness = Spring.StiffnessMedium)
                                        )
                                    }

                                    // Smoothly straighten the diagonal crease as the page settles.
                                    launch {
                                        touchYAnim.animateTo(0.5f, tween(340, easing = NaturalPaperEasing))
                                    }

                                    when {
                                        cur > 0.5f && activePage < count -> {
                                            val progress = (cur / widthPx).coerceIn(0f, 1f)
                                            val isFlick = velocityX > 520f
                                            val shouldComplete = progress > 0.16f || isFlick
                                            if (shouldComplete) {
                                                val fastBoost = abs(velocityX) > 1600f
                                                val duration = computeSettleDuration(
                                                    remainingFraction = 1f - progress,
                                                    velocityPxPerSec = abs(velocityX),
                                                    isCommit = true
                                                )
                                                curlAnim.animateTo(
                                                    targetValue = widthPx,
                                                    animationSpec = tween(
                                                        durationMillis = duration,
                                                        easing = if (fastBoost) QuickFlickEasing else NaturalPaperEasing
                                                    )
                                                )
                                                val target = activePage + 1
                                                activePage = target
                                                curlAnim.snapTo(0f)
                                                dragOffsetPx = 0f
                                                runCatching {
                                                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                                }
                                                latestOnPageChanged(target)
                                            } else {
                                                val duration = computeSettleDuration(
                                                    remainingFraction = progress,
                                                    velocityPxPerSec = abs(velocityX),
                                                    isCommit = false
                                                )
                                                curlAnim.animateTo(
                                                    targetValue = 0f,
                                                    animationSpec = tween(duration, easing = NaturalPaperEasing)
                                                )
                                            }
                                        }
                                        cur < -0.5f && activePage > 1 -> {
                                            val pulledFraction = (-cur / widthPx).coerceIn(0f, 1f)
                                            val isFlick = velocityX < -520f
                                            val shouldComplete = pulledFraction > 0.16f || isFlick
                                            if (shouldComplete) {
                                                val fastBoost = abs(velocityX) > 1600f
                                                val duration = computeSettleDuration(
                                                    remainingFraction = 1f - pulledFraction,
                                                    velocityPxPerSec = abs(velocityX),
                                                    isCommit = true
                                                )
                                                curlAnim.animateTo(
                                                    targetValue = -widthPx,
                                                    animationSpec = tween(
                                                        durationMillis = duration,
                                                        easing = if (fastBoost) QuickFlickEasing else NaturalPaperEasing
                                                    )
                                                )
                                                val target = activePage - 1
                                                activePage = target
                                                curlAnim.snapTo(0f)
                                                dragOffsetPx = 0f
                                                runCatching {
                                                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                                }
                                                latestOnPageChanged(target)
                                            } else {
                                                val duration = computeSettleDuration(
                                                    remainingFraction = pulledFraction,
                                                    velocityPxPerSec = abs(velocityX),
                                                    isCommit = false
                                                )
                                                curlAnim.animateTo(
                                                    targetValue = 0f,
                                                    animationSpec = tween(duration, easing = NaturalPaperEasing)
                                                )
                                            }
                                        }
                                        else -> {
                                            curlAnim.snapTo(0f)
                                        }
                                    }
                                } finally {
                                    dragOffsetPx = 0f
                                    dragEdgeOverscrollPx = 0f
                                    settleJob = null
                                }
                            }
                        }
                    )
                }
        ) {
            // 1. Bottom page (subtle depth parallax as the lifted top page peels away)
            if (bottomPage != null) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            val settle = curlProgress
                            val s = 0.986f + 0.014f * settle
                            scaleX = s
                            scaleY = s
                            translationX = -with(density) { 10.dp.toPx() } * (1f - settle)
                        }
                ) {
                    key(bottomPage) {
                        pageContent(bottomPage)
                    }
                }

                // Curved ambient shadow cast by the lifted page onto the revealed page underneath
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    val g = computeGeometry(curlProgress, w, h, touchYRatio)
                    val baseAlpha = (if (isDarkPaper) 0.56f else 0.36f) * (1f - curlProgress * 0.58f)
                    val maxX = maxOf(g.topFoldX, g.bottomFoldX)

                    // Soft ambient dim over the exposed portion to the left of the fold
                    underShadowPath.reset()
                    underShadowPath.moveTo(0f, 0f)
                    underShadowPath.lineTo(g.topFoldX, 0f)
                    underShadowPath.quadraticTo(g.controlX, h * 0.5f, g.bottomFoldX, h)
                    underShadowPath.lineTo(0f, h)
                    underShadowPath.close()

                    drawPath(
                        path = underShadowPath,
                        color = Color.Black.copy(alpha = (baseAlpha * 0.24f).coerceIn(0f, 0.2f))
                    )

                    // Deep curved contact shadow tracking the exact Bezier fold edge
                    if (maxX > 2f) {
                        val gradStart = (minOf(g.controlX, g.topFoldX, g.bottomFoldX) - underShadowWidthPx)
                            .coerceAtLeast(0f)
                        drawPath(
                            path = underShadowPath,
                            brush = Brush.horizontalGradient(
                                colorStops = arrayOf(
                                    0f to Color.Transparent,
                                    0.55f to Color.Black.copy(alpha = baseAlpha * 0.32f),
                                    0.85f to Color.Black.copy(alpha = baseAlpha * 0.68f),
                                    1f to Color.Black.copy(alpha = baseAlpha)
                                ),
                                startX = gradStart,
                                endX = maxX.coerceAtLeast(gradStart + 1f)
                            )
                        )
                    }
                }
            }

            // 2. Top curling page: recorded once into a GPU GraphicsLayer during turns so both
            //    the clipped front page AND the mirrored back-of-page bleed-through stay 100% live at 120fps.
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawWithContent {
                        if (curlProgress <= 0.001f) {
                            drawContent()
                        } else {
                            val w = size.width
                            val h = size.height
                            val g = computeGeometry(curlProgress, w, h, touchYRatio)
                            topPageLayer.record {
                                this@drawWithContent.drawContent()
                            }
                            creaseClipPath.reset()
                            creaseClipPath.moveTo(g.topFoldX, 0f)
                            creaseClipPath.quadraticTo(g.controlX, h * 0.5f, g.bottomFoldX, h)
                            creaseClipPath.lineTo(w, h)
                            creaseClipPath.lineTo(w, 0f)
                            creaseClipPath.close()

                            clipPath(creaseClipPath) {
                                drawLayer(topPageLayer)
                            }
                        }
                    }
            ) {
                key(topPage) {
                    pageContent(topPage)
                }
            }

            // 3. Curled-back paper flap with live mirrored ink bleed-through, cylindrical 3D lighting,
            //    outer drop shadow, crisp paper thickness edge, and right-spine binding shadow.
            if (curlProgress > 0.003f && curlProgress < 0.997f) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    val g = computeGeometry(curlProgress, w, h, touchYRatio)
                    if (g.flapWidth <= 2f) return@Canvas

                    // Subtle right-spine binding shadow so the Mushaf feels anchored like an open book
                    val spineAlpha = (if (isDarkPaper) 0.42f else 0.16f) * g.bendSin
                    if (spineAlpha > 0.005f) {
                        drawRect(
                            brush = Brush.horizontalGradient(
                                colors = listOf(Color.Transparent, Color.Black.copy(alpha = spineAlpha)),
                                startX = (w - spineShadowWidthPx).coerceAtLeast(0f),
                                endX = w
                            ),
                            topLeft = Offset((w - spineShadowWidthPx).coerceAtLeast(0f), 0f),
                            size = Size(spineShadowWidthPx.coerceAtMost(w), h)
                        )
                    }

                    // Build exact flap polygon matching the top page's Bezier crease pixel-for-pixel
                    flapPath.reset()
                    flapPath.moveTo(g.topFoldX, 0f)
                    flapPath.quadraticTo(g.controlX, h * 0.5f, g.bottomFoldX, h)
                    flapPath.lineTo(g.bottomFlapRightX, h)
                    flapPath.quadraticTo(g.rightControlX, h * 0.5f, g.topFlapRightX, 0f)
                    flapPath.close()

                    // Soft curved drop shadow cast by the curled flap onto the remaining front page
                    val shadowRightTop = (g.topFlapRightX + outerShadowWidthPx).coerceAtMost(w)
                    val shadowRightBottom = (g.bottomFlapRightX + outerShadowWidthPx).coerceAtMost(w)
                    val shadowRightControl = (g.rightControlX + outerShadowWidthPx).coerceAtMost(w)
                    val flapMinRight = minOf(g.topFlapRightX, g.bottomFlapRightX, g.rightControlX)
                    val shadowMaxRight = maxOf(shadowRightTop, shadowRightBottom, shadowRightControl)
                    if (shadowMaxRight > flapMinRight + 1f) {
                        flapOuterShadowPath.reset()
                        flapOuterShadowPath.moveTo(g.topFlapRightX, 0f)
                        flapOuterShadowPath.quadraticTo(g.rightControlX, h * 0.5f, g.bottomFlapRightX, h)
                        flapOuterShadowPath.lineTo(shadowRightBottom, h)
                        flapOuterShadowPath.quadraticTo(shadowRightControl, h * 0.5f, shadowRightTop, 0f)
                        flapOuterShadowPath.close()

                        val outerShadowAlpha = (if (isDarkPaper) 0.52f else 0.30f) * g.bendSin
                        drawPath(
                            path = flapOuterShadowPath,
                            brush = Brush.horizontalGradient(
                                colorStops = arrayOf(
                                    0f to Color.Black.copy(alpha = outerShadowAlpha),
                                    0.45f to Color.Black.copy(alpha = outerShadowAlpha * 0.42f),
                                    1f to Color.Transparent
                                ),
                                startX = flapMinRight,
                                endX = shadowMaxRight.coerceAtLeast(flapMinRight + 1f)
                            )
                        )
                    }

                    // Solid base paper backing so the flat page below never peeks crudely through
                    drawPath(path = flapPath, color = paperColor)

                    // Live mirrored real Quran ink showing subtly through the back of the curled page
                    clipPath(flapPath) {
                        scale(
                            scaleX = -1f,
                            scaleY = 1f,
                            pivot = Offset(g.foldX, h * 0.5f)
                        ) {
                            drawLayer(topPageLayer)
                        }
                    }

                    // Translucent cylindrical 3D lighting gradient over the mirrored ink
                    // (yields authentic faint parchment bleed-through brightest at the curl crest)
                    val gradStart = minOf(g.controlX, g.topFoldX, g.bottomFoldX).coerceAtLeast(0f)
                    val gradEnd = maxOf(g.topFlapRightX, g.bottomFlapRightX, g.rightControlX)
                        .coerceAtLeast(gradStart + 1f)
                    val baseOpaque = if (isDarkPaper) 0.90f else 0.87f
                    val crestOpaque = if (isDarkPaper) 0.84f else 0.81f
                    drawPath(
                        path = flapPath,
                        brush = Brush.horizontalGradient(
                            colorStops = arrayOf(
                                0.00f to shadeValley.copy(alpha = (baseOpaque + 0.06f).coerceAtMost(0.97f)),
                                0.24f to shadeMid.copy(alpha = baseOpaque),
                                0.54f to shadeHighlight.copy(alpha = crestOpaque),
                                0.84f to shadeMid.copy(alpha = baseOpaque),
                                1.00f to shadeOuterLip.copy(alpha = (baseOpaque + 0.06f).coerceAtMost(0.96f))
                            ),
                            startX = gradStart,
                            endX = gradEnd
                        )
                    )

                    // Specular white highlight ribbon tracing the bending crease fold
                    flapCreaseLinePath.reset()
                    flapCreaseLinePath.moveTo(g.topFoldX, 0f)
                    flapCreaseLinePath.quadraticTo(g.controlX, h * 0.5f, g.bottomFoldX, h)
                    drawPath(
                        path = flapCreaseLinePath,
                        color = Color.White.copy(alpha = (if (isDarkPaper) 0.14f else 0.45f) * g.bendSin),
                        style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round)
                    )

                    // Crisp outer paper-thickness lip highlight + subtle border
                    flapEdgeHighlightPath.reset()
                    flapEdgeHighlightPath.moveTo(g.topFlapRightX, 0f)
                    flapEdgeHighlightPath.quadraticTo(g.rightControlX, h * 0.5f, g.bottomFlapRightX, h)
                    drawPath(
                        path = flapEdgeHighlightPath,
                        color = Color.White.copy(alpha = (if (isDarkPaper) 0.10f else 0.52f) * g.bendSin),
                        style = Stroke(width = 1.2.dp.toPx(), cap = StrokeCap.Round)
                    )
                    drawPath(
                        path = flapPath,
                        color = flapBorderColor,
                        style = Stroke(width = 0.8.dp.toPx())
                    )
                }
            }
        }
    }
}

private data class CurlGeometry(
    val foldX: Float,
    val bendSin: Float,
    val archBend: Float,
    val topFoldX: Float,
    val bottomFoldX: Float,
    val controlX: Float,
    val flapWidth: Float,
    val topFlapRightX: Float,
    val bottomFlapRightX: Float,
    val rightControlX: Float
)

private fun computeSettleDuration(
    remainingFraction: Float,
    velocityPxPerSec: Float,
    isCommit: Boolean
): Int {
    val speedFactor = (velocityPxPerSec / 2600f).coerceIn(0f, 1f)
    return if (isCommit) {
        val base = 260f + remainingFraction * 260f
        (base * (1f - speedFactor * 0.35f)).roundToInt().coerceIn(210, 520)
    } else {
        val base = 220f + remainingFraction * 220f
        (base * (1f - speedFactor * 0.25f)).roundToInt().coerceIn(180, 420)
    }
}
