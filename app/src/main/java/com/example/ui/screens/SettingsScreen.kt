package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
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
    val glassOpacity by viewModel.glassOpacity.collectAsState()
    val angleUnit by viewModel.angleUnit.collectAsState()
    val decimalPlaces by viewModel.decimalPlaces.collectAsState()
    val hapticEnabled by viewModel.hapticEnabled.collectAsState()
    val history by viewModel.history.collectAsState()

    var showUpdateModal by remember { mutableStateOf(false) }
    var showResetConfirm by remember { mutableStateOf(false) }

    if (showUpdateModal) {
        UpdateModal(onDismiss = { showUpdateModal = false })
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            containerColor = Color(0xFF0B1C2E),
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
                    Text("نعم، إعادة الضبط", color = DarkCanvasStart, fontWeight = FontWeight.Bold)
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
                    .background(Color(0xFF0D243A))
                    .border(1.5.dp, CyanAccent, CircleShape)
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

        // History Card Inside Settings
        GlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { viewModel.selectTab("history") }
                .testTag("settings_open_history_card"),
            opacity = glassOpacity
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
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
                        color = TealAccent
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Column {
                        Text(
                            text = "سجل العمليات الحسابية",
                            color = TextPrimary,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${history.size} عملية محفوظة • بحث، استيراد وتصدير JSON/CSV",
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
        }

        // Updates & Version Control Card
        GlassCard(modifier = Modifier.fillMaxWidth(), opacity = glassOpacity) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    GlowingIconCircle(
                        icon = Icons.Filled.SystemUpdate,
                        contentDescription = "التحديثات",
                        color = CyanAccent
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Column {
                        Text(
                            text = "تحديثات التطبيق",
                            color = CyanAccent,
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
                GlowingGradientButton(
                    text = "التحقق من التحديثات",
                    icon = Icons.Filled.CloudDownload,
                    onClick = { showUpdateModal = true },
                    modifier = Modifier.testTag("check_updates_button")
                )
            }
        }

        // Live Glass Opacity Slider Card with Translucent Glass Thumb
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
                        color = CyanAccent
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "شفافية الزجاج (Glass Opacity)",
                            color = CyanAccent,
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
                    color = CyanAccent.copy(alpha = 0.2f),
                    border = BorderStroke(1.dp, CyanAccent.copy(alpha = 0.5f))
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

        // Math Engine Settings (Angle Unit + Decimal Places)
        GlassCard(modifier = Modifier.fillMaxWidth(), opacity = glassOpacity) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                GlowingIconCircle(
                    icon = Icons.Filled.Tune,
                    contentDescription = "إعدادات الحساب",
                    color = TealAccent
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = "إعدادات الحساب والدقة",
                    color = TealAccent,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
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
                                if (selected) Modifier.shadow(10.dp, RoundedCornerShape(16.dp), ambientColor = CyanAccent, spotColor = TealAccent)
                                else Modifier
                            )
                            .clip(RoundedCornerShape(16.dp))
                            .background(
                                if (selected) Brush.horizontalGradient(listOf(CyanAccent, TealAccent))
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
                            color = if (selected) DarkCanvasStart else TextPrimary,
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
                    color = TealAccent.copy(alpha = 0.2f),
                    border = BorderStroke(1.dp, TealAccent.copy(alpha = 0.5f))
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

        // Interaction & Data Reset Card with Glowing Cyan-Teal Switch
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
                        color = CyanAccent
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "الاهتزاز عند الضغط",
                            color = TextPrimary,
                            style = MaterialTheme.typography.bodyLarge
                        )
                        Text(
                            text = "استجابة لمسية فورية للأزرار",
                            color = TextSecondary,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
                LiquidGlassSwitch(
                    checked = hapticEnabled,
                    onCheckedChange = { viewModel.setHapticEnabled(it) },
                    modifier = Modifier.testTag("haptic_switch")
                )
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
