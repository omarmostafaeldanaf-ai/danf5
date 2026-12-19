package com.example.adhan

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.FAMOUS_SHEIKHS
import com.example.ui.theme.AlDanafTheme
import com.example.ui.theme.AmiriFontFamily

class AdhanAlertActivity : ComponentActivity() {

    private var prayerNameState by mutableStateOf("الفجر")
    private var prayerTimeState by mutableStateOf("")
    private var sheikhIdState by mutableStateOf("mulla")
    private var isTestState by mutableStateOf(false)
    private var hasMutedAlert by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        configureLockScreenWindow()
        AdhanWakeLock.acquireScreenWake(this, timeoutMs = 60_000L)
        readFromIntent(intent)
        ensureAudioStarted()

        setContent {
            val sheikh = FAMOUS_SHEIKHS.firstOrNull { it.id == sheikhIdState } ?: FAMOUS_SHEIKHS.first()
            AlDanafTheme(darkTheme = true) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    AdhanFullScreenContent(
                        prayerName = prayerNameState,
                        prayerTime = prayerTimeState,
                        sheikhName = sheikh.nameAr,
                        isTest = isTestState,
                        isMuted = hasMutedAlert,
                        onStop = {
                            hasMutedAlert = true
                            AdhanPlaybackService.stopAdhan(this)
                            AdhanWakeLock.releaseScreenWake()
                            runCatching { finishAndRemoveTask() }.onFailure { finish() }
                        },
                        onMuteOnly = {
                            hasMutedAlert = true
                            AdhanPlaybackService.stopAdhan(this)
                        }
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        hasMutedAlert = false
        configureLockScreenWindow()
        AdhanWakeLock.acquireScreenWake(this, timeoutMs = 60_000L)
        readFromIntent(intent)
        ensureAudioStarted()
    }

    private fun ensureAudioStarted() {
        if (!hasMutedAlert && !AdhanAudioEngine.isSessionActive) {
            AdhanPlaybackService.playDirect(this, sheikhIdState)
        }
    }

    private fun readFromIntent(source: Intent?) {
        prayerNameState = source?.getStringExtra(EXTRA_PRAYER_NAME) ?: "الفجر"
        prayerTimeState = source?.getStringExtra(EXTRA_PRAYER_TIME) ?: ""
        sheikhIdState = source?.getStringExtra(EXTRA_SHEIKH_ID) ?: "mulla"
        isTestState = source?.getBooleanExtra(EXTRA_IS_TEST, false) ?: false
    }

    private fun configureLockScreenWindow() {
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
                setShowWhenLocked(true)
                setTurnScreenOn(true)
            }
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
                    WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON or
                    WindowManager.LayoutParams.FLAG_ALLOW_LOCK_WHILE_SCREEN_ON
            )
        }
    }

    override fun onDestroy() {
        AdhanWakeLock.releaseScreenWake()
        super.onDestroy()
    }

    companion object {
        const val EXTRA_PRAYER_NAME = "extra_prayer_name"
        const val EXTRA_PRAYER_TIME = "extra_prayer_time"
        const val EXTRA_SHEIKH_ID = "extra_sheikh_id"
        const val EXTRA_IS_TEST = "extra_is_test"
    }
}

@Composable
internal fun AdhanFullScreenContent(
    prayerName: String,
    prayerTime: String,
    sheikhName: String,
    isTest: Boolean,
    isMuted: Boolean,
    onStop: () -> Unit,
    onMuteOnly: () -> Unit
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val backgroundBitmap = remember(context) {
        runCatching {
            val opts = BitmapFactory.Options().apply {
                inSampleSize = 2
                inPreferredConfig = Bitmap.Config.RGB_565
            }
            BitmapFactory.decodeResource(context.resources, R.drawable.img_adhan_background, opts)
                ?.asImageBitmap()
        }.getOrNull()
    }

    val pulseTransition = rememberInfiniteTransition(label = "adhanPulse")
    val pulseScale by pulseTransition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseScale"
    )

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF06110A))
    ) {
        val isCompactHeight = maxHeight < 640.dp || density.fontScale >= 1.35f
        val stackActionButtons = maxWidth < 350.dp || density.fontScale >= 1.45f

        if (backgroundBitmap != null) {
            Image(
                bitmap = backgroundBitmap,
                contentDescription = "خلفية إسلامية للآذان",
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize()
            )
        }

        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xBB050D08),
                            Color(0x6606120B),
                            Color(0xEE040906)
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .padding(
                    horizontal = if (stackActionButtons) 16.dp else 24.dp,
                    vertical = if (isCompactHeight) 14.dp else 24.dp
                ),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Surface(
                    shape = CircleShape,
                    color = Color(0x33D4AF37),
                    border = BorderStroke(1.dp, Color(0x88D4AF37))
                ) {
                    Text(
                        text = if (isTest) "تجربة شاشة الآذان الكاملة" else "نداء الصلاة",
                        color = Color(0xFFF6E3A6),
                        style = MaterialTheme.typography.labelLarge,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp)
                    )
                }

                Spacer(modifier = Modifier.height(if (isCompactHeight) 14.dp else 24.dp))

                val outerPulseSize = if (isCompactHeight) 84.dp else 112.dp
                val innerCircleSize = if (isCompactHeight) 62.dp else 82.dp
                val bellIconSize = if (isCompactHeight) 28.dp else 36.dp

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(outerPulseSize)
                ) {
                    Box(
                        modifier = Modifier
                            .size(outerPulseSize)
                            .scale(pulseScale)
                            .background(Color(0x2822C55E), CircleShape)
                    )
                    Surface(
                        shape = CircleShape,
                        color = Color(0xCC11301D),
                        border = BorderStroke(1.5.dp, Color(0xFFD4AF37)),
                        modifier = Modifier.size(innerCircleSize)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.NotificationsActive,
                                contentDescription = "تنبيه الآذان",
                                tint = Color(0xFFF6E3A6),
                                modifier = Modifier.size(bellIconSize)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(if (isCompactHeight) 14.dp else 24.dp))

                Text(
                    text = "الله أكبر • الله أكبر",
                    fontFamily = AmiriFontFamily,
                    fontSize = if (isCompactHeight) 22.sp else 26.sp,
                    color = Color(0xFFF3DC9B),
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "حان الآن موعد أذان $prayerName",
                    fontFamily = AmiriFontFamily,
                    fontSize = if (isCompactHeight) 26.sp else 33.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    textAlign = TextAlign.Center,
                    lineHeight = if (isCompactHeight) 35.sp else 44.sp
                )
                if (prayerTime.isNotBlank()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = prayerTime,
                        fontSize = if (isCompactHeight) 24.sp else 28.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF4ADE80),
                        textAlign = TextAlign.Center
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = Color(0x88101C14)
                ) {
                    Text(
                        text = if (isMuted) "تم كتم صوت الآذان" else "بصوت $sheikhName",
                        color = Color(0xFFE5EFE8),
                        style = MaterialTheme.typography.titleMedium,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            val actionContainerModifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 560.dp)

            if (stackActionButtons) {
                Column(
                    modifier = actionContainerModifier,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onStop,
                        shape = RoundedCornerShape(28.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF22C55E),
                            contentColor = Color(0xFF03210E)
                        ),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .testTag("adhan_alert_stop_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "إيقاف الآذان",
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "إيقاف الآذان",
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            maxLines = 2
                        )
                    }

                    OutlinedButton(
                        onClick = onMuteOnly,
                        shape = RoundedCornerShape(28.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                        border = BorderStroke(1.dp, Color(0x88FFFFFF)),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .testTag("adhan_alert_mute_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.VolumeOff,
                            contentDescription = "كتم الصوت",
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "كتم الصوت",
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center,
                            maxLines = 2
                        )
                    }
                }
            } else {
                Row(
                    modifier = actionContainerModifier,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = onMuteOnly,
                        shape = RoundedCornerShape(28.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                        border = BorderStroke(1.dp, Color(0x88FFFFFF)),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 52.dp)
                            .testTag("adhan_alert_mute_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.VolumeOff,
                            contentDescription = "كتم الصوت",
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "كتم الصوت",
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center,
                            maxLines = 2
                        )
                    }

                    Button(
                        onClick = onStop,
                        shape = RoundedCornerShape(28.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF22C55E),
                            contentColor = Color(0xFF03210E)
                        ),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                        modifier = Modifier
                            .weight(1.3f)
                            .heightIn(min = 52.dp)
                            .testTag("adhan_alert_stop_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "إيقاف الآذان",
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "إيقاف الآذان",
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            maxLines = 2
                        )
                    }
                }
            }
        }
    }
}
