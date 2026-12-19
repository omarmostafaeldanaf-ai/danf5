package com.example.ui.screens

import android.Manifest
import android.app.Activity
import android.app.NotificationManager
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.app.ActivityCompat
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.adhan.AdhanAlarmScheduler
import com.example.data.model.AppSettings
import com.example.data.model.CalculationMethod
import com.example.data.model.FAMOUS_SHEIKHS
import com.example.data.model.Madhab
import com.example.data.model.PRESET_CITIES
import com.example.data.model.toArabicDigits
import kotlinx.coroutines.delay
import com.example.ui.MainViewModel
import com.example.ui.PrayerUiState
import com.example.ui.components.OutlinedPillButton
import com.example.ui.components.PillButton
import com.example.ui.components.floatingNavBottomPadding
import com.example.ui.theme.AmiriFontFamily

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdhanScreen(
    viewModel: MainViewModel,
    settings: AppSettings,
    prayerUiState: PrayerUiState,
    isRefreshingLocation: Boolean,
    previewingSheikhId: String?,
    bufferingSheikhId: String? = null
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var showCitySheet by remember { mutableStateOf(false) }
    var showFullScreenPermDialog by remember { mutableStateOf(false) }
    var delayedTestScheduledMsg by remember { mutableStateOf<String?>(null) }
    var delayedCountdownSec by remember { mutableIntStateOf(0) }
    var hasTriedNotifPrompt by remember { mutableStateOf(false) }
    var pendingDelayedTestAfterNotif by remember { mutableStateOf(false) }

    LaunchedEffect(delayedCountdownSec) {
        if (delayedCountdownSec > 0) {
            delay(1_000L)
            delayedCountdownSec -= 1
        }
    }

    fun readPermissionStatus(): AdhanPermissionStatus {
        val notifOk = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
        val fullScreenOk = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            runCatching {
                val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                nm.canUseFullScreenIntent()
            }.getOrDefault(true)
        } else {
            true
        }
        val exactAlarmOk = AdhanAlarmScheduler.canScheduleExact(context)
        val batteryOk = runCatching {
            val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
            pm.isIgnoringBatteryOptimizations(context.packageName)
        }.getOrDefault(true)
        return AdhanPermissionStatus(
            notificationsGranted = notifOk,
            fullScreenGranted = fullScreenOk,
            exactAlarmGranted = exactAlarmOk,
            batteryOptimizationIgnored = batteryOk
        )
    }

    var permStatus by remember { mutableStateOf(readPermissionStatus()) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                permStatus = readPermissionStatus()
                viewModel.rescheduleAdhanAlarms()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    fun startSettingsSafely(intent: Intent): Boolean {
        val hostActivity = context.findActivity()
        return runCatching {
            if (hostActivity != null) {
                hostActivity.startActivity(intent)
            } else {
                context.startActivity(intent.apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) })
            }
            true
        }.getOrDefault(false)
    }

    fun openNotificationSettings() {
        val opened = startSettingsSafely(
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            }
        )
        if (!opened) {
            startSettingsSafely(
                Intent(
                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.fromParts("package", context.packageName, null)
                )
            )
        }
    }

    fun openFullScreenIntentSettings() {
        val opened = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startSettingsSafely(
                Intent(
                    Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT,
                    Uri.fromParts("package", context.packageName, null)
                )
            )
        } else {
            false
        }
        if (!opened) {
            openNotificationSettings()
        }
    }

    fun openExactAlarmSettings() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val opened = startSettingsSafely(
                Intent(
                    Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                    Uri.fromParts("package", context.packageName, null)
                )
            )
            if (!opened) {
                startSettingsSafely(
                    Intent(
                        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.fromParts("package", context.packageName, null)
                    )
                )
            }
        }
    }

    fun openBatteryOptimizationSettings() {
        val started = startSettingsSafely(
            Intent(
                Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                Uri.fromParts("package", context.packageName, null)
            )
        )
        if (!started) {
            startSettingsSafely(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
        }
    }

    fun triggerDelayedTestAlarm() {
        val scheduled = viewModel.scheduleDelayedTestAdhan(10)
        if (scheduled) {
            delayedCountdownSec = 10
            delayedTestScheduledMsg = if (permStatus.exactAlarmGranted) {
                "تم ضبط منبه تجربة الآذان بعد ١٠ ثوانٍ. يمكنك إغلاق الشاشة الآن للتجربة."
            } else {
                "تم ضبط التجربة، ولضمان الرنين في الثانية المحددة يفضل تفعيل إذن التنبيه الدقيق أعلاه."
            }
        } else {
            delayedTestScheduledMsg = "تعذر ضبط المنبه، يرجى التأكد من تفعيل إذن الإشعارات والمنبه الدقيق."
        }
    }

    val notifLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { granted ->
            permStatus = readPermissionStatus()
            viewModel.rescheduleAdhanAlarms()
            if (pendingDelayedTestAfterNotif) {
                pendingDelayedTestAfterNotif = false
                if (!permStatus.fullScreenGranted) {
                    showFullScreenPermDialog = true
                } else {
                    triggerDelayedTestAlarm()
                }
            } else if (!granted && hasTriedNotifPrompt && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val activity = context.findActivity()
                val canShowRationale = activity != null && ActivityCompat.shouldShowRequestPermissionRationale(
                    activity,
                    Manifest.permission.POST_NOTIFICATIONS
                )
                if (!canShowRationale) {
                    openNotificationSettings()
                }
            }
        }
    )

    val locationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
        onResult = { result ->
            val granted = result.values.any { it }
            if (granted) {
                viewModel.refreshLocationFromGps()
            }
        }
    )

    val bottomPadding = floatingNavBottomPadding(108.dp)
    val fontScale = LocalDensity.current.fontScale

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        val isCramped = maxWidth < 360.dp || fontScale >= 1.35f
        val stackActionRow = maxWidth < 340.dp || fontScale >= 1.45f

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = if (isCramped) 12.dp else 16.dp)
                .padding(top = 12.dp, bottom = bottomPadding),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
        Text(
            text = "الآذان ومواقيت الصلاة",
            fontFamily = AmiriFontFamily,
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )

        // Location & Permissions Card
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.LocationOn,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = settings.location.cityName,
                            style = MaterialTheme.typography.titleMedium
                        )
                        val cityShort = settings.location.cityName.substringBefore("،")
                        val statusLabel = if (settings.location.isGpsResolved) {
                            "عبر GPS"
                        } else {
                            "حسب التوقيت المحلي للمدينة"
                        }
                        Text(
                            text = "الوقت الآن في $cityShort: ${prayerUiState.cityLocalTimeText} • $statusLabel",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                val onDetectLocationClick = {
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
                }

                if (stackActionRow) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PillButton(
                            text = if (isRefreshingLocation) "جاري التحديد..." else "تحديد موقعي",
                            icon = Icons.Default.MyLocation,
                            enabled = !isRefreshingLocation,
                            onClick = onDetectLocationClick,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("detect_location_button")
                        )
                        OutlinedPillButton(
                            text = "اختيار مدينة",
                            onClick = { showCitySheet = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("choose_city_button")
                        )
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PillButton(
                            text = if (isRefreshingLocation) "جاري التحديد..." else "تحديد موقعي",
                            icon = Icons.Default.MyLocation,
                            enabled = !isRefreshingLocation,
                            onClick = onDetectLocationClick,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("detect_location_button")
                        )

                        OutlinedPillButton(
                            text = "اختيار مدينة",
                            onClick = { showCitySheet = true },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("choose_city_button")
                        )
                    }
                }

            }
        }

        // Adhan Background & Lockscreen Permissions Panel
        AdhanPermissionsCard(
            status = permStatus,
            isCramped = isCramped,
            onRequestNotifications = {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    hasTriedNotifPrompt = true
                    notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                    openNotificationSettings()
                }
            },
            onOpenFullScreenSettings = { openFullScreenIntentSettings() },
            onOpenExactAlarmSettings = { openExactAlarmSettings() },
            onRequestIgnoreBattery = { openBatteryOptimizationSettings() },
            onActivateNextMissing = {
                when {
                    !permStatus.notificationsGranted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> {
                        hasTriedNotifPrompt = true
                        notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                    !permStatus.fullScreenGranted -> openFullScreenIntentSettings()
                    !permStatus.exactAlarmGranted -> openExactAlarmSettings()
                    !permStatus.batteryOptimizationIgnored -> openBatteryOptimizationSettings()
                }
            }
        )

        // Full-Screen Adhan Toggle + TEST ADHAN BUTTONS
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "شاشة الآذان بملء الشاشة",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "تظهر بخلفية إسلامية وتضيء الشاشة حتى عند قفل الهاتف",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Switch(
                        checked = settings.fullScreenAdhanEnabled,
                        onCheckedChange = { viewModel.setFullScreenAdhan(it) }
                    )
                }

                PillButton(
                    text = "تجربة الآذان الآن",
                    icon = Icons.Default.NotificationsActive,
                    onClick = {
                        viewModel.testFullScreenAdhan(context.findActivity() ?: context)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("test_adhan_button")
                )

                OutlinedPillButton(
                    text = if (delayedCountdownSec > 0) {
                        "سيبدأ الآذان خلال ${delayedCountdownSec.toArabicDigits()} ثوانٍ (اقفل الشاشة)"
                    } else {
                        "اختبار الآذان بعد ١٠ ثوانٍ (اقفل الشاشة)"
                    },
                    icon = Icons.Default.Alarm,
                    onClick = {
                        if (!permStatus.notificationsGranted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            pendingDelayedTestAfterNotif = true
                            hasTriedNotifPrompt = true
                            notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else if (!permStatus.fullScreenGranted) {
                            showFullScreenPermDialog = true
                        } else {
                            triggerDelayedTestAlarm()
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("test_delayed_adhan_button")
                )

                if (delayedTestScheduledMsg != null) {
                    Text(
                        text = delayedTestScheduledMsg.orEmpty(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        // Prayer Times & Per-Prayer Adhan Toggles
        Text(
            text = "مواقيت الصلاة اليوم",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground
        )

        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.22f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(vertical = 6.dp)) {
                prayerUiState.prayers.forEach { entry ->
                    val enabled = settings.enabledAdhanPrayers.contains(entry.type.id)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = entry.type.nameAr,
                                style = MaterialTheme.typography.titleMedium,
                                color = if (entry.isNext) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = entry.formatted12h(),
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Bold,
                                color = if (entry.isNext) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (entry.type.isAdhanPrayer) {
                            Switch(
                                checked = enabled,
                                onCheckedChange = { viewModel.togglePrayerAdhan(entry.type.id, it) }
                            )
                        } else {
                            Text(
                                text = "وقت الشروق",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // Famous Sheikhs Section
        Text(
            text = "اختيار صوت المؤذن (أشهر الشيوخ)",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground
        )

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            FAMOUS_SHEIKHS.forEach { sheikh ->
                val isSelected = settings.selectedSheikhId == sheikh.id
                val isPreviewing = previewingSheikhId == sheikh.id
                val isBuffering = bufferingSheikhId == sheikh.id

                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = if (isSelected) {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                    } else {
                        MaterialTheme.colorScheme.surface
                    },
                    border = BorderStroke(
                        width = if (isSelected) 1.5.dp else 1.dp,
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                        }
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .clickable { viewModel.selectSheikh(sheikh.id) }
                        .testTag("sheikh_${sheikh.id}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = "مختار",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                            }
                            Column {
                                Text(
                                    text = sheikh.nameAr,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (isBuffering) "جاري تحميل صوت المؤذن..." else sheikh.subtitleAr,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (isBuffering) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                            }
                        }

                        Surface(
                            shape = CircleShape,
                            color = if (isPreviewing) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .clickable { viewModel.toggleSheikhPreview(sheikh.id) }
                                .testTag("sheikh_preview_${sheikh.id}")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                if (isBuffering) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp),
                                        strokeWidth = 2.dp,
                                        color = MaterialTheme.colorScheme.onPrimary
                                    )
                                } else {
                                    Icon(
                                        imageVector = if (isPreviewing) Icons.Default.Stop else Icons.Default.PlayArrow,
                                        contentDescription = if (isPreviewing) "إيقاف الاستماع" else "استماع",
                                        tint = if (isPreviewing) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Calculation Method & Madhab
        Text(
            text = "طريقة الحساب والمذهب",
            style = MaterialTheme.typography.titleLarge
        )

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            CalculationMethod.entries.forEach { method ->
                val selected = settings.calculationMethod == method
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                    border = if (selected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .clickable { viewModel.setCalculationMethod(method) }
                ) {
                    Text(
                        text = method.nameAr,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            if (stackActionRow) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Madhab.entries.forEach { madhab ->
                        val selected = settings.madhab == madhab
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                            border = if (selected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(22.dp))
                                .clickable { viewModel.setMadhab(madhab) }
                        ) {
                            Text(
                                text = madhab.nameAr,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                            )
                        }
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Madhab.entries.forEach { madhab ->
                        val selected = settings.madhab == madhab
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                            border = if (selected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(22.dp))
                                .clickable { viewModel.setMadhab(madhab) }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = madhab.nameAr,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
            }
        }
    }

    if (showCitySheet) {
        ModalBottomSheet(
            onDismissRequest = { showCitySheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .heightIn(min = 280.dp, max = 520.dp)
                    .padding(horizontal = 16.dp)
            ) {
                Text(
                    text = "اختر المدينة",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(bottom = 12.dp)
                )
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    items(PRESET_CITIES) { city ->
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(22.dp))
                                .clickable {
                                    viewModel.selectPresetCity(city)
                                    showCitySheet = false
                                }
                        ) {
                            Text(
                                text = city.nameAr,
                                style = MaterialTheme.typography.titleMedium,
                                modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    if (showFullScreenPermDialog) {
        AlertDialog(
            onDismissRequest = { showFullScreenPermDialog = false },
            title = {
                Text(
                    text = "تفعيل صلاحيات ملء الشاشة",
                    style = MaterialTheme.typography.titleLarge
                )
            },
            text = {
                Text(
                    text = "حتى تظهر صورة وخلفية الآذان بملء الشاشة فوق شاشة القفل مع الصوت، فعّل إذن «إشعارات ملء الشاشة» (Full-screen intent) من إعدادات التطبيق.",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                PillButton(
                    text = "تفعيل ملء الشاشة",
                    onClick = {
                        showFullScreenPermDialog = false
                        openFullScreenIntentSettings()
                    }
                )
            },
            dismissButton = {
                OutlinedPillButton(
                    text = "تجربة الآن",
                    onClick = {
                        showFullScreenPermDialog = false
                        triggerDelayedTestAlarm()
                    }
                )
            }
        )
    }
}

private data class AdhanPermissionStatus(
    val notificationsGranted: Boolean,
    val fullScreenGranted: Boolean,
    val exactAlarmGranted: Boolean,
    val batteryOptimizationIgnored: Boolean
) {
    val allGranted: Boolean
        get() = notificationsGranted && fullScreenGranted && exactAlarmGranted && batteryOptimizationIgnored
}

@Composable
private fun AdhanPermissionsCard(
    status: AdhanPermissionStatus,
    isCramped: Boolean,
    onRequestNotifications: () -> Unit,
    onOpenFullScreenSettings: () -> Unit,
    onOpenExactAlarmSettings: () -> Unit,
    onRequestIgnoreBattery: () -> Unit,
    onActivateNextMissing: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = 1.dp,
            color = if (status.allGranted) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
            } else {
                MaterialTheme.colorScheme.error.copy(alpha = 0.55f)
            }
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = if (status.allGranted) Icons.Default.Security else Icons.Default.WarningAmber,
                    contentDescription = null,
                    tint = if (status.allGranted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (status.allGranted) {
                            "جميع صلاحيات الآذان وملء الشاشة مفعلة"
                        } else {
                            "صلاحيات مطلوبة لظهور الآذان بملء الشاشة"
                        },
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "لتشغيل صوت وشاشة الآذان الكاملة تلقائياً حتى عند قفل الهاتف",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (!status.allGranted) {
                PillButton(
                    text = "تفعيل الصلاحيات الناقصة الآن",
                    icon = Icons.Default.Security,
                    onClick = onActivateNextMissing,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("activate_all_adhan_permissions_button")
                )
            }

            PermissionStatusRow(
                title = "إذن الإشعارات",
                subtitle = "إلزامي لإطلاق تنبيه الآذان",
                icon = Icons.Default.NotificationsActive,
                granted = status.notificationsGranted,
                isCramped = isCramped,
                onFixClick = onRequestNotifications
            )

            PermissionStatusRow(
                title = "الظهور على شاشة القفل بملء الشاشة",
                subtitle = "يفتح شاشة الآذان تلقائياً والهاتف مقفل",
                icon = Icons.Default.Fullscreen,
                granted = status.fullScreenGranted,
                isCramped = isCramped,
                onFixClick = onOpenFullScreenSettings
            )

            PermissionStatusRow(
                title = "التنبيه في الموعد الدقيق",
                subtitle = "يمنع تأخير الأذان أثناء السكون",
                icon = Icons.Default.Alarm,
                granted = status.exactAlarmGranted,
                isCramped = isCramped,
                onFixClick = onOpenExactAlarmSettings
            )

            PermissionStatusRow(
                title = "استثناء من توفير البطارية",
                subtitle = "يضمن عدم إيقاف الآذان في الخلفية",
                icon = Icons.Default.BatteryChargingFull,
                granted = status.batteryOptimizationIgnored,
                isCramped = isCramped,
                onFixClick = onRequestIgnoreBattery
            )
        }
    }
}

@Composable
private fun PermissionStatusRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    granted: Boolean,
    isCramped: Boolean,
    onFixClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = if (granted) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
        } else {
            MaterialTheme.colorScheme.surfaceContainer
        },
        modifier = Modifier.fillMaxWidth()
    ) {
        val statusBadge: @Composable (Modifier) -> Unit = { mod ->
            if (granted) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                    modifier = mod
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = "مفعل",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "مفعل",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            } else {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = mod
                        .heightIn(min = 44.dp)
                        .clip(CircleShape)
                        .clickable { onFixClick() }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "تفعيل",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
                        )
                    }
                }
            }
        }

        if (isCramped) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (granted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                statusBadge(Modifier.align(Alignment.End))
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (granted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))
                statusBadge(Modifier)
            }
        }
    }
}

