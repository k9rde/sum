package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.BuildConfig
import com.example.audio.KeySoundType
import com.example.service.FloatingCalculatorService
import com.example.ui.CalculatorViewModel
import com.example.ui.components.DeveloperContactCard
import com.example.ui.components.GlassCard
import com.example.ui.components.GlowingGradientButton
import com.example.ui.components.GlowingIconCircle
import com.example.ui.components.LiquidGlassSlider
import com.example.ui.components.LiquidGlassSwitch
import com.example.ui.components.UpdateModal
import com.example.ui.theme.*
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    viewModel: CalculatorViewModel
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val palette = LocalGlassPalette.current
    val glassOpacity by viewModel.glassOpacity.collectAsState()
    val angleUnit by viewModel.angleUnit.collectAsState()
    val decimalPlaces by viewModel.decimalPlaces.collectAsState()
    val hapticEnabled by viewModel.hapticEnabled.collectAsState()
    val hapticIntensity by viewModel.hapticIntensity.collectAsState()
    val soundEnabled by viewModel.soundEnabled.collectAsState()
    val soundTypeId by viewModel.soundTypeId.collectAsState()
    val soundVolume by viewModel.soundVolume.collectAsState()
    val autoUpdateCheck by viewModel.autoUpdateCheck.collectAsState()
    val themePreset by viewModel.themePreset.collectAsState()
    val highPrecisionEnabled by viewModel.highPrecisionEnabled.collectAsState()
    val highPrecisionDigits by viewModel.highPrecisionDigits.collectAsState()
    val customMacros by viewModel.customMacros.collectAsState()
    val history by viewModel.history.collectAsState()
    val showFloatingMiniCalc by viewModel.showFloatingMiniCalc.collectAsState()
    val systemFloatingActive by FloatingCalculatorService.isRunning.collectAsState()
    var hasOverlayPermission by remember { mutableStateOf(FloatingCalculatorService.canDrawOverlays(context)) }
    var pendingOverlayFromSettings by remember { mutableStateOf(false) }
    var backupBanner by remember { mutableStateOf<String?>(null) }

    val settingsImportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            }.getOrNull()?.let { content ->
                val count = viewModel.importHistory(content)
                backupBanner = if (count > 0) "تم استيراد $count عملية بنجاح" else "تنسيق الملف غير صالح"
            }
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val granted = FloatingCalculatorService.canDrawOverlays(context)
                hasOverlayPermission = granted
                if (pendingOverlayFromSettings && granted) {
                    pendingOverlayFromSettings = false
                    viewModel.toggleFloatingMiniCalc(false)
                    FloatingCalculatorService.start(context)
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    var showUpdateModal by remember { mutableStateOf(false) }
    var showResetConfirm by remember { mutableStateOf(false) }
    var newMacroLabel by remember { mutableStateOf("") }
    var newMacroExpr by remember { mutableStateOf("") }

    if (showUpdateModal) {
        UpdateModal(onDismiss = { showUpdateModal = false })
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            containerColor = palette.cardDark,
            titleContentColor = KeyDangerText,
            textContentColor = TextPrimary,
            title = { Text("إعادة ضبط البيانات", fontWeight = FontWeight.Bold) },
            text = { Text("سيتم مسح سجل العمليات وإعادة جميع الإعدادات إلى الوضع الافتراضي. هل أنت متأكد؟") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.resetAll()
                        showResetConfirm = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = KeyDangerText)
                ) {
                    Text("نعم، إعادة الضبط", color = palette.canvasStart, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) {
                    Text("إلغاء", color = TextSecondary)
                }
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .imePadding()
            .padding(horizontal = 16.dp)
            .padding(top = 10.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header with crisp high-contrast circular back button
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(palette.keyBg)
                    .border(1.5.dp, palette.primaryAccent, CircleShape)
                    .clickable { viewModel.selectTab("calculator") }
                    .testTag("settings_back_button"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "العودة للحاسبة",
                    tint = Color.White,
                    modifier = Modifier.size(25.dp)
                )
            }
            Spacer(modifier = Modifier.width(14.dp))
            Text(
                text = "الإعدادات",
                color = TextPrimary,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )
        }

        // History & Quick JSON/CSV Backup Card Inside Settings
        GlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("settings_open_history_card"),
            opacity = glassOpacity
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { viewModel.selectTab("history") },
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    GlowingIconCircle(
                        icon = Icons.Filled.History,
                        contentDescription = "سجل العمليات",
                        color = palette.secondaryAccent
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Column {
                        Text(
                            text = "سجل العمليات والنسخ الاحتياطي",
                            color = TextPrimary,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${history.size} عملية محفوظة • بحث، استيراد وتصدير JSON/CSV/PDF",
                            color = TextSecondary,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
                Icon(
                    imageVector = Icons.Filled.ChevronLeft,
                    contentDescription = "فتح السجل",
                    tint = Color.White,
                    modifier = Modifier.size(26.dp)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        val sendIntent = Intent(Intent.ACTION_SEND).apply {
                            putExtra(Intent.EXTRA_TEXT, viewModel.exportJson())
                            type = "application/json"
                        }
                        runCatching { context.startActivity(Intent.createChooser(sendIntent, "تصدير السجل JSON")) }
                    },
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, palette.primaryAccent.copy(alpha = 0.45f)),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 40.dp)
                ) {
                    Text("تصدير JSON", color = palette.primaryAccent, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = {
                        val sendIntent = Intent(Intent.ACTION_SEND).apply {
                            putExtra(Intent.EXTRA_TEXT, viewModel.exportCsv())
                            type = "text/csv"
                        }
                        runCatching { context.startActivity(Intent.createChooser(sendIntent, "تصدير السجل CSV")) }
                    },
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, palette.secondaryAccent.copy(alpha = 0.45f)),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 40.dp)
                ) {
                    Text("تصدير CSV", color = palette.secondaryAccent, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = { settingsImportLauncher.launch(arrayOf("application/json", "text/csv", "text/*")) },
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 40.dp)
                ) {
                    Text("استيراد", color = TextPrimary, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                }
            }
            backupBanner?.let { msg ->
                Spacer(modifier = Modifier.height(6.dp))
                Text(msg, color = palette.secondaryAccent, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            }
        }

        // Pro Liquid Glass Themes Selector (5 Presets)
        GlassCard(modifier = Modifier.fillMaxWidth(), opacity = glassOpacity) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                GlowingIconCircle(
                    icon = Icons.Filled.Palette,
                    contentDescription = "المظاهر الاحترافية",
                    color = palette.primaryAccent
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = "مظاهر الزجاج الاحترافية",
                        color = palette.primaryAccent,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "تغيير لون وإضاءة الحاسبة بالكامل فورياً",
                        color = TextSecondary,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                GlassThemePreset.entries.forEach { preset ->
                    val selected = preset == themePreset
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (selected) preset.primaryAccent.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.04f))
                            .border(
                                1.5.dp,
                                if (selected) preset.primaryAccent else Color.White.copy(alpha = 0.14f),
                                RoundedCornerShape(16.dp)
                            )
                            .clickable { viewModel.setThemePreset(preset) }
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .shadow(if (selected) 10.dp else 0.dp, CircleShape, ambientColor = preset.primaryAccent, spotColor = preset.secondaryAccent)
                                .clip(CircleShape)
                                .background(Brush.linearGradient(listOf(preset.primaryAccent, preset.secondaryAccent)))
                                .border(2.dp, if (selected) Color.White else Color.White.copy(alpha = 0.35f), CircleShape)
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = preset.titleAr,
                            color = if (selected) preset.primaryAccent else TextPrimary,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                }
            }
        }

        // Live Glass Opacity Slider Card
        GlassCard(modifier = Modifier.fillMaxWidth(), opacity = glassOpacity) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    GlowingIconCircle(
                        icon = Icons.Filled.Opacity,
                        contentDescription = "الشفافية",
                        color = palette.primaryAccent
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "شفافية الزجاج (Glass Opacity)",
                            color = palette.primaryAccent,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "تعديل فوري لشفافية البطاقات والأزرار",
                            color = TextSecondary,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = palette.primaryAccent.copy(alpha = 0.2f),
                    border = BorderStroke(1.dp, palette.primaryAccent.copy(alpha = 0.5f))
                ) {
                    Text(
                        text = "${(glassOpacity * 100).roundToInt()}%",
                        color = Color.White,
                        fontFamily = MonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            LiquidGlassSlider(
                value = glassOpacity,
                onValueChange = { viewModel.setGlassOpacity(it) },
                valueRange = 0.05f..0.48f,
                modifier = Modifier.testTag("glass_opacity_slider")
            )
        }

        // High-Precision 20-100 Digit Engine + Angle + Decimal Places
        GlassCard(modifier = Modifier.fillMaxWidth(), opacity = glassOpacity) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                GlowingIconCircle(
                    icon = Icons.Filled.Tune,
                    contentDescription = "إعدادات الحساب",
                    color = palette.secondaryAccent
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = "إعدادات الحساب والدقة",
                    color = palette.secondaryAccent,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "الدقة الفائقة (حتى 100 خانة)",
                        color = TextPrimary,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "حسابات لا نهائية الدقة للضرب والقوى والمضروب بدون تقريب",
                        color = TextSecondary,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                LiquidGlassSwitch(
                    checked = highPrecisionEnabled,
                    onCheckedChange = { viewModel.setHighPrecisionEnabled(it) }
                )
            }

            if (highPrecisionEnabled) {
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("عدد الخانات الدقيق (HP)", color = TextPrimary, style = MaterialTheme.typography.bodyMedium)
                    Text("$highPrecisionDigits خانة", color = palette.primaryAccent, fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold)
                }
                LiquidGlassSlider(
                    value = highPrecisionDigits.toFloat(),
                    onValueChange = { viewModel.setHighPrecisionDigits((it / 10f).roundToInt() * 10) },
                    valueRange = 20f..100f,
                    steps = 7
                )
            }

            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "وحدة الزوايا الافتراضية",
                color = TextPrimary,
                style = MaterialTheme.typography.bodyLarge
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("DEG" to "درجات DEG", "RAD" to "راديان RAD", "GRAD" to "غراد GRAD").forEach { (unit, label) ->
                    val selected = angleUnit == unit
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 46.dp)
                            .then(
                                if (selected) Modifier.shadow(10.dp, RoundedCornerShape(16.dp), ambientColor = palette.primaryAccent, spotColor = palette.secondaryAccent)
                                else Modifier
                            )
                            .clip(RoundedCornerShape(16.dp))
                            .background(
                                if (selected) Brush.horizontalGradient(listOf(palette.primaryAccent, palette.secondaryAccent))
                                else Brush.horizontalGradient(listOf(Color.White.copy(alpha = 0.08f), Color.White.copy(alpha = 0.04f)))
                            )
                            .border(
                                1.dp,
                                if (selected) Color.White.copy(alpha = 0.5f) else Color.White.copy(alpha = 0.16f),
                                RoundedCornerShape(16.dp)
                            )
                            .clickable { viewModel.setAngleUnit(unit) }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            color = if (selected) palette.canvasStart else TextPrimary,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "عدد الخانات العشرية",
                    color = TextPrimary,
                    style = MaterialTheme.typography.bodyLarge
                )
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = palette.secondaryAccent.copy(alpha = 0.2f),
                    border = BorderStroke(1.dp, palette.secondaryAccent.copy(alpha = 0.5f))
                ) {
                    Text(
                        text = "$decimalPlaces خانة",
                        color = Color.White,
                        fontFamily = MonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            LiquidGlassSlider(
                value = decimalPlaces.toFloat(),
                onValueChange = { viewModel.setDecimalPlaces(it.roundToInt()) },
                valueRange = 2f..12f,
                steps = 9,
                modifier = Modifier.testTag("decimal_places_slider")
            )
        }

        // Custom Shortcut Macros Card
        GlassCard(modifier = Modifier.fillMaxWidth(), opacity = glassOpacity) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                GlowingIconCircle(
                    icon = Icons.Filled.Bolt,
                    contentDescription = "الاختصارات المخصصة",
                    color = palette.primaryAccent
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = "اختصارات الدوال المخصصة (Macros)",
                        color = palette.primaryAccent,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "أضف صيغك الجاهزة لتظهر في زر OPTN / VAR",
                        color = TextSecondary,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            customMacros.forEach { macro ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 3.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.White.copy(alpha = 0.05f))
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(macro.label, color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        Text(macro.expression, color = palette.secondaryAccent, fontFamily = MonoFontFamily, fontSize = 11.5.sp)
                    }
                    IconButton(onClick = { viewModel.deleteMacro(macro.id) }) {
                        Icon(Icons.Filled.DeleteOutline, contentDescription = "حذف الاختصار", tint = KeyDangerText)
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GlassInputField(newMacroLabel, { newMacroLabel = it }, "الاسم (مثل Area)", Modifier.weight(0.9f))
                    GlassInputField(newMacroExpr, { newMacroExpr = it }, "الدالة (مثل π×()^2)", Modifier.weight(1.3f))
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            GlowingGradientButton(
                text = "إضافة اختصار",
                icon = Icons.Filled.Add,
                enabled = newMacroLabel.isNotBlank() && newMacroExpr.isNotBlank(),
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    viewModel.addMacro(newMacroLabel, newMacroExpr)
                    newMacroLabel = ""
                    newMacroExpr = ""
                }
            )
        }

        // Updates & Version Control Card
        GlassCard(modifier = Modifier.fillMaxWidth(), opacity = glassOpacity) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                GlowingIconCircle(
                    icon = Icons.Filled.SystemUpdate,
                    contentDescription = "التحديثات",
                    color = palette.primaryAccent
                )
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "تحديثات التطبيق",
                        color = palette.primaryAccent,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "الإصدار الحالي: v${BuildConfig.VERSION_NAME}",
                        color = TextSecondary,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "التحقق التلقائي من التحديثات",
                        color = TextPrimary,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "تنبيهك داخل التطبيق فور صدور نسخة أحدث",
                        color = TextSecondary,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                LiquidGlassSwitch(
                    checked = autoUpdateCheck,
                    onCheckedChange = { viewModel.setAutoUpdateCheck(it) },
                    modifier = Modifier.testTag("auto_update_switch")
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            GlowingGradientButton(
                text = "التحقق من التحديثات",
                icon = Icons.Filled.CloudDownload,
                onClick = { showUpdateModal = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("check_updates_button")
            )
        }

        // Key Click Sounds Card (8 Famous & Most-Requested Sounds incl. iPhone Tock)
        GlassCard(modifier = Modifier.fillMaxWidth(), opacity = glassOpacity) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    GlowingIconCircle(
                        icon = Icons.Filled.VolumeUp,
                        contentDescription = "أصوات النقر",
                        color = palette.secondaryAccent
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "أصوات النقر والمفاتيح (8 أصوات)",
                            color = palette.secondaryAccent,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "يشمل صوت نقر الآيفون الأصلي وأصوات كيبورد شهيرة",
                            color = TextSecondary,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
                LiquidGlassSwitch(
                    checked = soundEnabled,
                    onCheckedChange = { viewModel.setSoundEnabled(it) },
                    modifier = Modifier.testTag("sound_enabled_switch")
                )
            }

            if (soundEnabled) {
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "مستوى صوت النقر",
                        color = TextPrimary,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium
                    )
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = palette.secondaryAccent.copy(alpha = 0.2f),
                        border = BorderStroke(1.dp, palette.secondaryAccent.copy(alpha = 0.5f))
                    ) {
                        Text(
                            text = "${(soundVolume * 100).roundToInt()}%",
                            color = Color.White,
                            fontFamily = MonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                LiquidGlassSlider(
                    value = soundVolume,
                    onValueChange = { viewModel.setSoundVolume(it) },
                    onValueChangeFinished = { viewModel.previewCurrentSound() },
                    valueRange = 0.10f..1.0f,
                    modifier = Modifier.testTag("sound_volume_slider")
                )

                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "اختر نغمة النقر (اضغط للاستماع والمعاينة الفورية):",
                    color = TextSecondary,
                    style = MaterialTheme.typography.labelMedium
                )
                Spacer(modifier = Modifier.height(8.dp))

                val soundRows = KeySoundType.entries.chunked(2)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    soundRows.forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            pair.forEach { soundType ->
                                val selected = soundType.id == soundTypeId
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(
                                            if (selected) palette.primaryAccent.copy(alpha = 0.18f)
                                            else Color.White.copy(alpha = 0.05f)
                                        )
                                        .border(
                                            1.2.dp,
                                            if (selected) palette.primaryAccent else Color.White.copy(alpha = 0.14f),
                                            RoundedCornerShape(14.dp)
                                        )
                                        .clickable { viewModel.setSoundType(soundType) }
                                        .padding(horizontal = 10.dp, vertical = 9.dp)
                                        .testTag("sound_option_${soundType.id}")
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = soundType.titleAr,
                                            color = if (selected) palette.primaryAccent else TextPrimary,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                                            fontSize = 12.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (selected) {
                                            Icon(
                                                imageVector = Icons.Filled.CheckCircle,
                                                contentDescription = null,
                                                tint = palette.primaryAccent,
                                                modifier = Modifier.size(15.dp)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = soundType.subtitleAr,
                                        color = TextSecondary,
                                        fontSize = 10.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Interaction (Real Vibrator + Intensity Slider + System Floating Overlay) & Data Reset Card
        GlassCard(modifier = Modifier.fillMaxWidth(), opacity = glassOpacity) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    GlowingIconCircle(
                        icon = Icons.Filled.Vibration,
                        contentDescription = "الاهتزاز",
                        color = palette.primaryAccent
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "الاهتزاز عند الضغط",
                            color = TextPrimary,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "محرك اهتزاز فعلي متدرج الشدة للأزرار",
                            color = TextSecondary,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
                LiquidGlassSwitch(
                    checked = hapticEnabled,
                    onCheckedChange = { viewModel.setHapticEnabled(it) },
                    modifier = Modifier.testTag("haptic_switch")
                )
            }

            if (hapticEnabled) {
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "شدة الاهتزاز",
                        color = TextPrimary,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium
                    )
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = palette.primaryAccent.copy(alpha = 0.2f),
                        border = BorderStroke(1.dp, palette.primaryAccent.copy(alpha = 0.5f))
                    ) {
                        Text(
                            text = "${(hapticIntensity * 100).roundToInt()}%",
                            color = Color.White,
                            fontFamily = MonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                LiquidGlassSlider(
                    value = hapticIntensity,
                    onValueChange = { viewModel.setHapticIntensity(it) },
                    onValueChangeFinished = { viewModel.previewHaptic() },
                    valueRange = 0.15f..1.0f,
                    modifier = Modifier.testTag("haptic_intensity_slider")
                )
            }

            Spacer(modifier = Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    GlowingIconCircle(
                        icon = Icons.Filled.PictureInPictureAlt,
                        contentDescription = "الحاسبة المصغرة العائمة",
                        color = palette.secondaryAccent
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "الحاسبة العائمة فوق التطبيقات",
                            color = TextPrimary,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = when {
                                systemFloatingActive -> "نشطة الآن وتبقى ظاهرة حتى بعد الخروج من التطبيق"
                                hasOverlayPermission -> "الإذن مُفعّل • تعمل فوق كل التطبيقات"
                                else -> "اضغط لتفعيل إذن الظهور فوق التطبيقات الأخرى"
                            },
                            color = if (systemFloatingActive) palette.secondaryAccent else TextSecondary,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
                LiquidGlassSwitch(
                    checked = systemFloatingActive || showFloatingMiniCalc,
                    onCheckedChange = { enabled ->
                        if (!enabled) {
                            FloatingCalculatorService.stop(context)
                            viewModel.toggleFloatingMiniCalc(false)
                        } else if (hasOverlayPermission) {
                            viewModel.toggleFloatingMiniCalc(false)
                            FloatingCalculatorService.start(context)
                        } else {
                            pendingOverlayFromSettings = true
                            FloatingCalculatorService.openOverlayPermissionSettings(context)
                        }
                    },
                    modifier = Modifier.testTag("floating_mini_switch")
                )
            }

            if (!hasOverlayPermission) {
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedButton(
                    onClick = {
                        pendingOverlayFromSettings = true
                        FloatingCalculatorService.openOverlayPermissionSettings(context)
                    },
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, palette.secondaryAccent.copy(alpha = 0.6f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = palette.secondaryAccent.copy(alpha = 0.12f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 44.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.OpenInNew,
                        contentDescription = null,
                        tint = palette.secondaryAccent,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "منح إذن الظهور فوق التطبيقات الأخرى",
                        color = palette.secondaryAccent,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            OutlinedButton(
                onClick = { showResetConfirm = true },
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, KeyDangerText.copy(alpha = 0.5f)),
                colors = ButtonDefaults.outlinedButtonColors(containerColor = KeyDangerBg),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("reset_data_button")
            ) {
                Icon(Icons.Filled.RestartAlt, contentDescription = null, tint = KeyDangerText, modifier = Modifier.size(22.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "إعادة ضبط البيانات والإعدادات",
                    color = KeyDangerText,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // Developer Contact Card at the VERY BOTTOM of Settings
        DeveloperContactCard(glassOpacity = glassOpacity)
    }
}
