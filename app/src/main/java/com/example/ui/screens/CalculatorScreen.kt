package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.math.ScientificMathEngine
import com.example.service.FloatingCalculatorService
import com.example.ui.CalcMode
import com.example.ui.CalculatorViewModel
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassKeySurface
import com.example.ui.theme.*
import kotlin.random.Random

private val CasioShiftGold = Color(0xFFFBBF24)
private val CasioAlphaPink = Color(0xFFF472B6)
private val CasioDelAmber = Color(0xFFFB923C)
private val CasioAcCoral = Color(0xFFF43F5E)

@Composable
fun CalculatorScreen(
    viewModel: CalculatorViewModel
) {
    val palette = LocalGlassPalette.current
    val glassOpacity by viewModel.glassOpacity.collectAsState()
    val angleUnit by viewModel.angleUnit.collectAsState()
    val decimalPlaces by viewModel.decimalPlaces.collectAsState()
    val hapticEnabled by viewModel.hapticEnabled.collectAsState()
    val highPrecisionEnabled by viewModel.highPrecisionEnabled.collectAsState()
    val highPrecisionDigits by viewModel.highPrecisionDigits.collectAsState()
    val customMacros by viewModel.customMacros.collectAsState()
    val graphInitExpr by viewModel.graphInitExpr.collectAsState()
    val calcMode by viewModel.calcMode.collectAsState()
    val expression by viewModel.expression.collectAsState()
    val cursorIndex by viewModel.cursorIndex.collectAsState()
    val result by viewModel.result.collectAsState()
    val memoryM by viewModel.memoryM.collectAsState()
    val isShift by viewModel.isShift.collectAsState()
    val isAlpha by viewModel.isAlpha.collectAsState()
    val isHyp by viewModel.isHyp.collectAsState()
    val isStoreMode by viewModel.isStoreMode.collectAsState()
    val fractionState by viewModel.fractionState.collectAsState()
    val showFloatingMiniCalc by viewModel.showFloatingMiniCalc.collectAsState()
    val systemFloatingActive by FloatingCalculatorService.isRunning.collectAsState()
    val context = LocalContext.current

    var showMenuGrid by remember { mutableStateOf(false) }
    var showVarsSheet by remember { mutableStateOf(false) }
    val variables by viewModel.variables.collectAsState()

    fun tap() {
        viewModel.triggerKeyFeedback()
    }

    BackHandler(enabled = showMenuGrid || calcMode != CalcMode.STANDARD) {
        if (showMenuGrid) {
            showMenuGrid = false
        } else if (calcMode != CalcMode.STANDARD) {
            viewModel.selectMode(CalcMode.STANDARD)
        }
    }

    if (showVarsSheet) {
        AlertDialog(
            onDismissRequest = { showVarsSheet = false },
            containerColor = palette.cardDark,
            titleContentColor = palette.primaryAccent,
            textContentColor = TextPrimary,
            title = { Text("المتغيرات والاختصارات (OPTN / VAR)", fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("الاختصارات المخصصة:", color = palette.secondaryAccent, style = MaterialTheme.typography.labelMedium)
                    if (customMacros.isEmpty()) {
                        Text("يمكنك إضافة اختصارات من الإعدادات", color = TextSecondary, style = MaterialTheme.typography.bodySmall)
                    } else {
                        customMacros.forEach { macro ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(palette.primaryAccent.copy(alpha = 0.12f))
                                    .clickable {
                                        viewModel.insertAtCursor(macro.expression)
                                        showVarsSheet = false
                                    }
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(macro.label, color = palette.primaryAccent, fontWeight = FontWeight.Bold)
                                Text(macro.expression, color = TextPrimary, fontFamily = MonoFontFamily, fontSize = 12.sp)
                            }
                        }
                    }

                    HorizontalDivider(color = Color.White.copy(alpha = 0.12f), modifier = Modifier.padding(vertical = 4.dp))
                    Text("ذاكرة المتغيرات (CASIO RCL):", color = CasioAlphaPink, style = MaterialTheme.typography.labelMedium)
                    (variables + ("M" to memoryM)).forEach { (k, v) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color.White.copy(alpha = 0.06f))
                                .clickable {
                                    viewModel.insertAtCursor(k)
                                    showVarsSheet = false
                                }
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(k, color = CasioAlphaPink, fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold)
                            Text(
                                text = ScientificMathEngine.formatResult(v, decimalPlaces),
                                color = TextPrimary,
                                fontFamily = MonoFontFamily
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showVarsSheet = false }) {
                    Text("إغلاق", color = palette.primaryAccent)
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    showVarsSheet = false
                    viewModel.selectTab("settings")
                }) {
                    Text("إدارة الاختصارات", color = palette.secondaryAccent)
                }
            }
        )
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 12.dp)
            .padding(top = 4.dp, bottom = 8.dp)
    ) {
        val isCompactH = maxHeight < 730.dp
        val sectionGap = if (isCompactH) 5.dp else 7.dp

        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(sectionGap)
        ) {
            // 1. Casio ClassWiz Top Brand Bezel + Solar Strip + Icon-Only Settings Button
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "حاسبتي",
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "fx-991EX",
                                color = palette.primaryAccent,
                                fontFamily = MonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                        }
                        Text(
                            text = "CLASSWIZ  •  PRO SCIENTIFIC",
                            color = TextMuted,
                            fontFamily = MonoFontFamily,
                            fontSize = 9.sp,
                            letterSpacing = 0.8.sp
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(palette.canvasStart)
                                .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(8.dp))
                                .padding(horizontal = 3.dp, vertical = 3.dp),
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            repeat(4) {
                                Box(
                                    modifier = Modifier
                                        .width(9.dp)
                                        .height(14.dp)
                                        .background(
                                            Brush.verticalGradient(
                                                listOf(Color(0xFF1E293B), Color(0xFF0F172A))
                                            ),
                                            RoundedCornerShape(2.dp)
                                        )
                                )
                            }
                        }

                        val isFloatingOn = showFloatingMiniCalc || systemFloatingActive
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(if (isFloatingOn) palette.secondaryAccent.copy(alpha = 0.25f) else palette.keyBg)
                                .border(1.5.dp, if (isFloatingOn) palette.secondaryAccent else Color.White.copy(alpha = 0.28f), CircleShape)
                                .clickable {
                                    tap()
                                    if (systemFloatingActive) {
                                        FloatingCalculatorService.stop(context)
                                    } else if (FloatingCalculatorService.canDrawOverlays(context)) {
                                        viewModel.toggleFloatingMiniCalc(false)
                                        FloatingCalculatorService.start(context)
                                    } else {
                                        viewModel.toggleFloatingMiniCalc()
                                    }
                                }
                                .testTag("top_floating_mini_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PictureInPictureAlt,
                                contentDescription = "حاسبة مصغرة عائمة",
                                tint = if (isFloatingOn) palette.secondaryAccent else Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }

                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(palette.keyBg)
                                .border(1.5.dp, palette.primaryAccent, CircleShape)
                                .clickable {
                                    tap()
                                    viewModel.selectTab("settings")
                                }
                                .testTag("top_settings_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Settings,
                                contentDescription = "الإعدادات",
                                tint = Color.White,
                                modifier = Modifier.size(25.dp)
                            )
                        }
                    }
                }
            }

            if (calcMode != CalcMode.PROGRAMMER) {
                CasioLcdDisplay(
                    glassOpacity = glassOpacity,
                    calcMode = calcMode,
                    angleUnit = angleUnit,
                    isShift = isShift,
                    isAlpha = isAlpha,
                    isHyp = isHyp,
                    isStore = isStoreMode,
                    hasMemory = memoryM != 0.0,
                    highPrecisionEnabled = highPrecisionEnabled,
                    highPrecisionDigits = highPrecisionDigits,
                    fractionState = fractionState,
                    expression = expression,
                    cursorIndex = cursorIndex,
                    result = result,
                    isCompact = isCompactH,
                    onCycleAngle = {
                        tap()
                        viewModel.cycleAngleUnit()
                    }
                )
            }

            // 3. Casio Control Cluster: SHIFT / ALPHA / 4-Way D-PAD / MENU / ON
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Left Control Pair: SHIFT + ALPHA
                    Column(
                        modifier = Modifier.weight(1.1f),
                        verticalArrangement = Arrangement.spacedBy(if (isCompactH) 4.dp else 5.dp)
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            CasioPillControlKey(
                                label = "SHIFT",
                                active = isShift,
                                activeColor = CasioShiftGold,
                                glassOpacity = glassOpacity,
                                isCompact = isCompactH,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("key_shift"),
                                onClick = { tap(); viewModel.toggleShift() }
                            )
                            CasioPillControlKey(
                                label = "ALPHA",
                                active = isAlpha,
                                activeColor = CasioAlphaPink,
                                glassOpacity = glassOpacity,
                                isCompact = isCompactH,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("key_alpha"),
                                onClick = { tap(); viewModel.toggleAlpha() }
                            )
                        }
                        CasioPillControlKey(
                            label = if (showMenuGrid) "CLOSE MENU" else "OPTN / VAR",
                            active = showVarsSheet,
                            activeColor = palette.secondaryAccent,
                            glassOpacity = glassOpacity,
                            isCompact = isCompactH,
                            modifier = Modifier.fillMaxWidth(),
                            onClick = {
                                tap()
                                if (showMenuGrid) showMenuGrid = false else showVarsSheet = true
                            }
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    // Center Iconic Casio 4-Way D-Pad
                    CasioDPad(
                        glassOpacity = glassOpacity,
                        isCompact = isCompactH,
                        onLeft = { tap(); viewModel.moveCursorLeft() },
                        onRight = { tap(); viewModel.moveCursorRight() },
                        onUp = { tap(); viewModel.historyUp() },
                        onDown = { tap(); viewModel.historyDown() }
                    )

                    Spacer(modifier = Modifier.width(8.dp))

                    // Right Control Pair: MENU + ON
                    Column(
                        modifier = Modifier.weight(1.1f),
                        verticalArrangement = Arrangement.spacedBy(if (isCompactH) 4.dp else 5.dp)
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            CasioPillControlKey(
                                label = "MENU",
                                active = showMenuGrid,
                                activeColor = palette.primaryAccent,
                                glassOpacity = glassOpacity,
                                isCompact = isCompactH,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("key_menu"),
                                onClick = { tap(); showMenuGrid = !showMenuGrid }
                            )
                            CasioPillControlKey(
                                label = "ON",
                                active = false,
                                activeColor = palette.secondaryAccent,
                                glassOpacity = glassOpacity,
                                isCompact = isCompactH,
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    tap()
                                    showMenuGrid = false
                                    viewModel.selectMode(CalcMode.STANDARD)
                                    viewModel.clear()
                                }
                            )
                        }
                        CasioPillControlKey(
                            label = "MODE: ${calcMode.code}",
                            active = calcMode != CalcMode.STANDARD,
                            activeColor = palette.primaryAccent,
                            glassOpacity = glassOpacity,
                            isCompact = isCompactH,
                            modifier = Modifier.fillMaxWidth(),
                            onClick = { tap(); showMenuGrid = !showMenuGrid }
                        )
                    }
                }
            }

            // 4. Fixed Mode Body Slot (fits screen without page scrolling; secondary input modes scroll internally)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                AnimatedContent(
                    targetState = if (showMenuGrid) null else calcMode,
                    transitionSpec = {
                        fadeIn(spring(stiffness = Spring.StiffnessMediumLow)) togetherWith
                            fadeOut(spring(stiffness = Spring.StiffnessMedium))
                    },
                    label = "casio_mode_content"
                ) { mode ->
                    when (mode) {
                        null -> Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                        ) {
                            CasioMenuGrid(
                                glassOpacity = glassOpacity,
                                activeMode = calcMode,
                                onSelectMode = { selectedMode ->
                                    tap()
                                    viewModel.selectMode(selectedMode)
                                    showMenuGrid = false
                                }
                            )
                        }
                        CalcMode.STANDARD -> CasioStandardDeck(
                            viewModel = viewModel,
                            glassOpacity = glassOpacity,
                            isShift = isShift,
                            isAlpha = isAlpha,
                            isHyp = isHyp,
                            isStoreMode = isStoreMode,
                            isCompact = isCompactH,
                            onTap = ::tap,
                            onOpenMode = { targetMode ->
                                tap()
                                viewModel.selectMode(targetMode)
                            },
                            onOpenVars = {
                                tap()
                                showVarsSheet = true
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                        CalcMode.CALCULUS -> Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            BackToCompBanner { tap(); viewModel.selectMode(CalcMode.STANDARD) }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .verticalScroll(rememberScrollState())
                                    .imePadding()
                            ) {
                                CalculusPanel(
                                    glassOpacity = glassOpacity,
                                    angleUnit = angleUnit,
                                    decimalPlaces = decimalPlaces,
                                    onResult = { expr, res, label -> viewModel.updateResultAndSave(expr, res, label) }
                                )
                            }
                        }
                        CalcMode.EQUATIONS -> Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            BackToCompBanner { tap(); viewModel.selectMode(CalcMode.STANDARD) }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .verticalScroll(rememberScrollState())
                                    .imePadding()
                            ) {
                                EquationsPanel(
                                    glassOpacity = glassOpacity,
                                    decimalPlaces = decimalPlaces,
                                    onResult = { expr, res, label -> viewModel.updateResultAndSave(expr, res, label) }
                                )
                            }
                        }
                        CalcMode.MATRICES -> Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            BackToCompBanner { tap(); viewModel.selectMode(CalcMode.STANDARD) }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .verticalScroll(rememberScrollState())
                                    .imePadding()
                            ) {
                                MatricesPanel(
                                    glassOpacity = glassOpacity,
                                    decimalPlaces = decimalPlaces,
                                    onResult = { expr, res, label -> viewModel.updateResultAndSave(expr, res, label) }
                                )
                            }
                        }
                        CalcMode.COMPLEX -> Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            BackToCompBanner { tap(); viewModel.selectMode(CalcMode.STANDARD) }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .verticalScroll(rememberScrollState())
                                    .imePadding()
                            ) {
                                ComplexPanel(
                                    glassOpacity = glassOpacity,
                                    decimalPlaces = decimalPlaces,
                                    onResult = { expr, res, label -> viewModel.updateResultAndSave(expr, res, label) }
                                )
                            }
                        }
                        CalcMode.PROGRAMMER -> Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            BackToCompBanner { tap(); viewModel.selectMode(CalcMode.STANDARD) }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .verticalScroll(rememberScrollState())
                                    .imePadding()
                            ) {
                                ProgrammerPanel(
                                    glassOpacity = glassOpacity,
                                    hapticEnabled = hapticEnabled,
                                    onTapFeedback = { tap() },
                                    onResult = { expr, res, label -> viewModel.updateResultAndSave(expr, res, label) },
                                    onOpenDigitalConverter = {
                                        tap()
                                        viewModel.selectMode(CalcMode.DIGITAL)
                                    }
                                )
                            }
                        }
                        CalcMode.GRAPH -> Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            BackToCompBanner { tap(); viewModel.selectMode(CalcMode.STANDARD) }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .verticalScroll(rememberScrollState())
                                    .imePadding()
                            ) {
                                GraphingPanel(
                                    glassOpacity = glassOpacity,
                                    angleUnit = angleUnit,
                                    decimalPlaces = decimalPlaces,
                                    initialExpr = graphInitExpr,
                                    onResult = { expr, res, label -> viewModel.updateResultAndSave(expr, res, label) }
                                )
                            }
                        }
                        CalcMode.CAS -> Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            BackToCompBanner { tap(); viewModel.selectMode(CalcMode.STANDARD) }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .verticalScroll(rememberScrollState())
                                    .imePadding()
                            ) {
                                CasPanel(
                                    glassOpacity = glassOpacity,
                                    onOpenInGraph = { expr -> viewModel.openInGraph(expr) },
                                    onResult = { expr, res, label -> viewModel.updateResultAndSave(expr, res, label) }
                                )
                            }
                        }
                        CalcMode.STAT -> Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            BackToCompBanner { tap(); viewModel.selectMode(CalcMode.STANDARD) }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .verticalScroll(rememberScrollState())
                                    .imePadding()
                            ) {
                                StatisticsPanel(
                                    glassOpacity = glassOpacity,
                                    decimalPlaces = decimalPlaces,
                                    onResult = { expr, res, label -> viewModel.updateResultAndSave(expr, res, label) }
                                )
                            }
                        }
                        CalcMode.TABLE -> Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            BackToCompBanner { tap(); viewModel.selectMode(CalcMode.STANDARD) }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .verticalScroll(rememberScrollState())
                                    .imePadding()
                            ) {
                                TablePanel(
                                    glassOpacity = glassOpacity,
                                    angleUnit = angleUnit,
                                    decimalPlaces = decimalPlaces,
                                    onResult = { expr, res, label -> viewModel.updateResultAndSave(expr, res, label) }
                                )
                            }
                        }
                        CalcMode.CONVERT -> Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            BackToCompBanner { tap(); viewModel.selectMode(CalcMode.STANDARD) }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .verticalScroll(rememberScrollState())
                                    .imePadding()
                            ) {
                                ConverterPanel(
                                    glassOpacity = glassOpacity,
                                    decimalPlaces = decimalPlaces,
                                    onInsertConstant = { valExpr -> viewModel.insertConstant(valExpr) },
                                    onResult = { expr, res, label -> viewModel.updateResultAndSave(expr, res, label) }
                                )
                            }
                        }
                        CalcMode.FINANCIAL -> Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            BackToCompBanner { tap(); viewModel.selectMode(CalcMode.STANDARD) }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .verticalScroll(rememberScrollState())
                                    .imePadding()
                            ) {
                                FinancialPanel(
                                    glassOpacity = glassOpacity,
                                    decimalPlaces = decimalPlaces,
                                    onResult = { expr, res, label -> viewModel.updateResultAndSave(expr, res, label) }
                                )
                            }
                        }
                        CalcMode.PHOTO_SOLVE -> Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            BackToCompBanner { tap(); viewModel.selectMode(CalcMode.STANDARD) }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .verticalScroll(rememberScrollState())
                                    .imePadding()
                            ) {
                                PhotoSolvePanel(
                                    viewModel = viewModel,
                                    glassOpacity = glassOpacity
                                )
                            }
                        }
                        CalcMode.GRAPH_3D -> Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            BackToCompBanner { tap(); viewModel.selectMode(CalcMode.STANDARD) }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .verticalScroll(rememberScrollState())
                                    .imePadding()
                            ) {
                                Graph3DPanel(
                                    glassOpacity = glassOpacity,
                                    angleUnit = angleUnit,
                                    onResult = { expr, res, label -> viewModel.updateResultAndSave(expr, res, label) }
                                )
                            }
                        }
                        CalcMode.VECTORS -> Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            BackToCompBanner { tap(); viewModel.selectMode(CalcMode.STANDARD) }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .verticalScroll(rememberScrollState())
                                    .imePadding()
                            ) {
                                Vectors3DPanel(
                                    glassOpacity = glassOpacity,
                                    decimalPlaces = decimalPlaces,
                                    onResult = { expr, res, label -> viewModel.updateResultAndSave(expr, res, label) }
                                )
                            }
                        }
                        CalcMode.DIGITAL -> Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            BackToCompBanner { tap(); viewModel.selectMode(CalcMode.STANDARD) }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .verticalScroll(rememberScrollState())
                                    .imePadding()
                            ) {
                                DigitalLogicPanel(
                                    glassOpacity = glassOpacity,
                                    onResult = { expr, res, label -> viewModel.updateResultAndSave(expr, res, label) }
                                )
                            }
                        }
                        CalcMode.NUMBER_THEORY -> Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            BackToCompBanner { tap(); viewModel.selectMode(CalcMode.STANDARD) }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .verticalScroll(rememberScrollState())
                                    .imePadding()
                            ) {
                                NumberTheoryPanel(
                                    glassOpacity = glassOpacity,
                                    onResult = { expr, res, label -> viewModel.updateResultAndSave(expr, res, label) }
                                )
                            }
                        }
                        CalcMode.ODE -> Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            BackToCompBanner { tap(); viewModel.selectMode(CalcMode.STANDARD) }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .verticalScroll(rememberScrollState())
                                    .imePadding()
                            ) {
                                OdeSolverPanel(
                                    glassOpacity = glassOpacity,
                                    angleUnit = angleUnit,
                                    decimalPlaces = decimalPlaces,
                                    onResult = { expr, res, label -> viewModel.updateResultAndSave(expr, res, label) }
                                )
                            }
                        }
                        CalcMode.FORMULAS -> Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            BackToCompBanner { tap(); viewModel.selectMode(CalcMode.STANDARD) }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .verticalScroll(rememberScrollState())
                                    .imePadding()
                            ) {
                                FormulasPanel(
                                    glassOpacity = glassOpacity,
                                    decimalPlaces = decimalPlaces,
                                    onResult = { expr, res, label -> viewModel.updateResultAndSave(expr, res, label) }
                                )
                            }
                        }
                        CalcMode.PDF_EXPORT -> Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            BackToCompBanner { tap(); viewModel.selectMode(CalcMode.STANDARD) }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .verticalScroll(rememberScrollState())
                                    .imePadding()
                            ) {
                                PdfExportPanel(
                                    viewModel = viewModel,
                                    glassOpacity = glassOpacity
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CasioLcdDisplay(
    glassOpacity: Float,
    calcMode: CalcMode,
    angleUnit: String,
    isShift: Boolean,
    isAlpha: Boolean,
    isHyp: Boolean,
    isStore: Boolean,
    hasMemory: Boolean,
    highPrecisionEnabled: Boolean,
    highPrecisionDigits: Int,
    fractionState: Int,
    expression: String,
    cursorIndex: Int,
    result: String,
    isCompact: Boolean = false,
    onCycleAngle: () -> Unit
) {
    val palette = LocalGlassPalette.current
    val infiniteTransition = rememberInfiniteTransition(label = "cursor_blink")
    val cursorAlpha by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 0.15f,
        animationSpec = infiniteRepeatable(animation = tween(550), repeatMode = androidx.compose.animation.core.RepeatMode.Reverse),
        label = "cursor_alpha"
    )

    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        opacity = (glassOpacity + 0.04f).coerceAtMost(0.55f),
        cornerRadius = 20.dp,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = if (isCompact) 7.dp else 9.dp),
        borderHighlight = palette.secondaryAccent
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                    LcdBadge("S", isShift, CasioShiftGold)
                    LcdBadge("A", isAlpha, CasioAlphaPink)
                    LcdBadge("STO", isStore, palette.primaryAccent)
                    LcdBadge("HYP", isHyp, palette.secondaryAccent)
                    LcdBadge("M", hasMemory, TextPrimary)
                    LcdBadge(
                        text = when (angleUnit) {
                            "DEG" -> "D"
                            "RAD" -> "R"
                            else -> "G"
                        },
                        active = true,
                        color = palette.primaryAccent,
                        onClick = onCycleAngle
                    )
                    if (highPrecisionEnabled) {
                        LcdBadge("HP$highPrecisionDigits", true, palette.secondaryAccent)
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (fractionState > 0) {
                        LcdBadge(if (fractionState == 2) "a b/c" else "d/c", true, palette.secondaryAccent)
                    }
                    Text(
                        text = "Math ▲▼ ${calcMode.code}",
                        color = TextSecondary,
                        fontFamily = MonoFontFamily,
                        fontSize = 10.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(if (isCompact) 4.dp else 6.dp))

            val safeCursor = cursorIndex.coerceIn(0, expression.length)
            val annotatedExpr = buildAnnotatedString {
                if (expression.isEmpty()) {
                    withStyle(SpanStyle(color = palette.primaryAccent.copy(alpha = cursorAlpha), fontWeight = FontWeight.Bold)) {
                        append("|")
                    }
                } else {
                    append(expression.substring(0, safeCursor))
                    withStyle(SpanStyle(color = palette.primaryAccent.copy(alpha = cursorAlpha), fontWeight = FontWeight.Bold)) {
                        append("|")
                    }
                    append(expression.substring(safeCursor))
                }
            }
            val exprScroll = rememberScrollState()
            LaunchedEffect(expression.length, safeCursor) {
                if (safeCursor >= expression.length - 1) {
                    exprScroll.scrollTo(exprScroll.maxValue)
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (isCompact) 40.dp else 46.dp)
                    .verticalScroll(exprScroll)
            ) {
                Text(
                    text = annotatedExpr,
                    color = TextPrimary.copy(alpha = 0.9f),
                    fontFamily = MonoFontFamily,
                    fontSize = if (isCompact) 15.sp else 17.sp,
                    lineHeight = if (isCompact) 19.sp else 22.sp,
                    textAlign = TextAlign.Start,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("display_expression")
                )
            }

            Spacer(modifier = Modifier.height(2.dp))

            val isLongHp = result.length > 16
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (isLongHp) Modifier.horizontalScroll(rememberScrollState()) else Modifier),
                contentAlignment = Alignment.CenterEnd
            ) {
                Text(
                    text = result,
                    color = palette.secondaryAccent,
                    fontFamily = MonoFontFamily,
                    fontSize = when {
                        result.length > 24 -> if (isCompact) 18.sp else 20.sp
                        isCompact -> 26.sp
                        else -> 30.sp
                    },
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = if (isLongHp) TextOverflow.Visible else TextOverflow.Ellipsis,
                    textAlign = TextAlign.End,
                    modifier = Modifier.testTag("display_result")
                )
            }
        }
    }
}

@Composable
private fun LcdBadge(
    text: String,
    active: Boolean,
    color: Color,
    onClick: (() -> Unit)? = null
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(4.dp))
            .background(if (active) color.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.04f))
            .border(
                0.8.dp,
                if (active) color.copy(alpha = 0.7f) else Color.White.copy(alpha = 0.08f),
                RoundedCornerShape(4.dp)
            )
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 5.dp, vertical = 1.dp)
    ) {
        Text(
            text = text,
            color = if (active) color else TextMuted.copy(alpha = 0.4f),
            fontFamily = MonoFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 10.sp
        )
    }
}

@Composable
private fun CasioPillControlKey(
    label: String,
    active: Boolean,
    activeColor: Color,
    glassOpacity: Float,
    modifier: Modifier = Modifier,
    isCompact: Boolean = false,
    onClick: () -> Unit
) {
    val palette = LocalGlassPalette.current
    val bgBrush = if (active) {
        Brush.verticalGradient(listOf(activeColor.copy(alpha = 0.35f), activeColor.copy(alpha = 0.18f)))
    } else {
        val sheen = (0.14f + glassOpacity * 0.35f).coerceAtMost(0.45f)
        Brush.verticalGradient(listOf(Color.White.copy(alpha = sheen), palette.keyBg))
    }
    Box(
        modifier = modifier
            .height(if (isCompact) 33.dp else 36.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(bgBrush)
            .border(
                1.3.dp,
                if (active) activeColor else Color.White.copy(alpha = 0.28f),
                RoundedCornerShape(12.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (active) activeColor else Color.White,
            fontFamily = MonoFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = if (isCompact) 10.5.sp else 11.5.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun CasioDPad(
    glassOpacity: Float,
    isCompact: Boolean = false,
    onLeft: () -> Unit,
    onRight: () -> Unit,
    onUp: () -> Unit,
    onDown: () -> Unit
) {
    val palette = LocalGlassPalette.current
    val bgAlpha = (0.50f + glassOpacity * 0.5f).coerceAtMost(0.90f)
    val padSize = if (isCompact) 80.dp else 88.dp
    val btnSize = if (isCompact) 30.dp else 34.dp
    val iconSize = if (isCompact) 21.dp else 23.dp
    Box(
        modifier = Modifier
            .size(padSize)
            .shadow(14.dp, CircleShape, ambientColor = palette.primaryAccent, spotColor = palette.secondaryAccent)
            .clip(CircleShape)
            .background(
                Brush.radialGradient(
                    listOf(palette.keyBg.copy(alpha = bgAlpha), palette.canvasStart)
                )
            )
            .border(1.4.dp, palette.primaryAccent.copy(alpha = 0.65f), CircleShape)
    ) {
        IconButton(
            onClick = onUp,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .size(btnSize)
        ) {
            Icon(Icons.Filled.KeyboardArrowUp, contentDescription = "السابق", tint = palette.primaryAccent, modifier = Modifier.size(iconSize))
        }
        IconButton(
            onClick = onDown,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .size(btnSize)
        ) {
            Icon(Icons.Filled.KeyboardArrowDown, contentDescription = "التالي", tint = palette.primaryAccent, modifier = Modifier.size(iconSize))
        }
        IconButton(
            onClick = onLeft,
            modifier = Modifier
                .align(Alignment.CenterStart)
                .size(btnSize)
        ) {
            Icon(Icons.Filled.KeyboardArrowLeft, contentDescription = "يسار", tint = Color.White, modifier = Modifier.size(iconSize))
        }
        IconButton(
            onClick = onRight,
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .size(btnSize)
        ) {
            Icon(Icons.Filled.KeyboardArrowRight, contentDescription = "يمين", tint = Color.White, modifier = Modifier.size(iconSize))
        }
        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .size(if (isCompact) 14.dp else 16.dp)
                .shadow(8.dp, CircleShape, ambientColor = palette.secondaryAccent, spotColor = palette.secondaryAccent)
                .clip(CircleShape)
                .background(Brush.radialGradient(listOf(palette.secondaryAccent, palette.primaryAccent)))
        )
    }
}

@Composable
private fun CasioMenuGrid(
    glassOpacity: Float,
    activeMode: CalcMode,
    onSelectMode: (CalcMode) -> Unit
) {
    val palette = LocalGlassPalette.current
    GlassCard(modifier = Modifier.fillMaxWidth(), opacity = glassOpacity, cornerRadius = 24.dp) {
        Text(
            text = "قائمة أوضاع كاسيو الاحترافية (20 وضعاً)",
            color = palette.primaryAccent,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(10.dp))
        val pairs = CalcMode.entries.chunked(2)
        pairs.forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                row.forEach { mode ->
                    val selected = mode == activeMode
                    val icon = when (mode) {
                        CalcMode.STANDARD -> Icons.Filled.Calculate
                        CalcMode.COMPLEX -> Icons.Filled.AllInclusive
                        CalcMode.PROGRAMMER -> Icons.Filled.Code
                        CalcMode.MATRICES -> Icons.Filled.GridView
                        CalcMode.EQUATIONS -> Icons.Filled.Rule
                        CalcMode.CALCULUS -> Icons.Filled.Functions
                        CalcMode.GRAPH -> Icons.Filled.ShowChart
                        CalcMode.CAS -> Icons.Filled.AutoFixHigh
                        CalcMode.STAT -> Icons.Filled.BarChart
                        CalcMode.TABLE -> Icons.Filled.TableChart
                        CalcMode.CONVERT -> Icons.Filled.SwapHoriz
                        CalcMode.FINANCIAL -> Icons.Filled.AccountBalance
                        CalcMode.PHOTO_SOLVE -> Icons.Filled.CameraAlt
                        CalcMode.GRAPH_3D -> Icons.Filled.ViewInAr
                        CalcMode.VECTORS -> Icons.Filled.NorthEast
                        CalcMode.DIGITAL -> Icons.Filled.Memory
                        CalcMode.NUMBER_THEORY -> Icons.Filled.Pin
                        CalcMode.ODE -> Icons.Filled.Timeline
                        CalcMode.FORMULAS -> Icons.Filled.MenuBook
                        CalcMode.PDF_EXPORT -> Icons.Filled.PictureAsPdf
                    }
                    GlassKeySurface(
                        onClick = { onSelectMode(mode) },
                        opacity = glassOpacity,
                        tint = if (selected) palette.primaryAccent else palette.keyBg,
                        borderColor = if (selected) palette.primaryAccent else Color.White.copy(alpha = 0.22f),
                        cornerRadius = 18.dp,
                        modifier = Modifier
                            .weight(1f)
                            .height(66.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(if (selected) palette.primaryAccent else palette.cardDark)
                                    .border(1.5.dp, palette.primaryAccent, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    tint = if (selected) palette.canvasStart else Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = "${mode.casioIndex}: ${mode.code}",
                                    color = if (selected) palette.primaryAccent else TextSecondary,
                                    fontFamily = MonoFontFamily,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = mode.titleAr,
                                    color = TextPrimary,
                                    style = MaterialTheme.typography.labelMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@Composable
private fun BackToCompBanner(onBack: () -> Unit) {
    val palette = LocalGlassPalette.current
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = palette.primaryAccent.copy(alpha = 0.16f),
        border = BorderStroke(1.dp, palette.primaryAccent.copy(alpha = 0.5f)),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onBack)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "العودة إلى لوحة كاسيو العلمية (1: COMP)",
                color = palette.primaryAccent,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold
            )
            Icon(Icons.Filled.Apps, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
        }
    }
}

private data class CasioSciKeySpec(
    val primary: String,
    val shiftLabel: String = "",
    val alphaLabel: String = "",
    val id: String = primary
)

@Composable
private fun CasioStandardDeck(
    viewModel: CalculatorViewModel,
    glassOpacity: Float,
    isShift: Boolean,
    isAlpha: Boolean,
    isHyp: Boolean,
    isStoreMode: Boolean,
    isCompact: Boolean,
    onTap: () -> Unit,
    onOpenMode: (CalcMode) -> Unit,
    onOpenVars: () -> Unit,
    modifier: Modifier = Modifier
) {
    val sciRows = listOf(
        listOf(
            CasioSciKeySpec("∫dx", "d/dx", "", "INTEGRAL"),
            CasioSciKeySpec("x⁻¹", "x!", "", "RECIP"),
            CasioSciKeySpec("logₐ", "Σ", "", "LOGBASE"),
            CasioSciKeySpec("√x", "∛x", "", "SQRT"),
            CasioSciKeySpec("x²", "x³", "", "SQ")
        ),
        listOf(
            CasioSciKeySpec("xʸ", "ⁿ√", "", "POW"),
            CasioSciKeySpec("log", "10ˣ", "", "LOG"),
            CasioSciKeySpec("ln", "eˣ", "", "LN"),
            CasioSciKeySpec("(−)", "φ", "A", "NEG"),
            CasioSciKeySpec("° ' \"", "DMS", "B", "DMS")
        ),
        listOf(
            CasioSciKeySpec("hyp", "", "D", "HYP"),
            CasioSciKeySpec("sin", "sin⁻¹", "E", "SIN"),
            CasioSciKeySpec("cos", "cos⁻¹", "F", "COS"),
            CasioSciKeySpec("tan", "tan⁻¹", "C", "TAN"),
            CasioSciKeySpec("STO", "RCL", "X", "STO")
        ),
        listOf(
            CasioSciKeySpec("(", "%", "", "LPAREN"),
            CasioSciKeySpec(")", ",", "", "RPAREN"),
            CasioSciKeySpec("S⇔D", "a b/c", "", "SD"),
            CasioSciKeySpec("M+", "M−", "M", "MPLUS"),
            CasioSciKeySpec("ENG", "π", "Y", "ENG")
        )
    )

    val mainRows = listOf(
        listOf("7", "8", "9", "DEL", "AC"),
        listOf("4", "5", "6", "×", "÷"),
        listOf("1", "2", "3", "+", "−"),
        listOf("0", ".", "×10ˣ", "Ans", "=")
    )

    fun handleSciKey(spec: CasioSciKeySpec) {
        onTap()
        if (isStoreMode && spec.alphaLabel.isNotEmpty()) {
            viewModel.storeIntoVariable(spec.alphaLabel)
            return
        }
        if (isAlpha && spec.alphaLabel.isNotEmpty()) {
            viewModel.insertAtCursor(spec.alphaLabel)
            return
        }
        when (spec.id) {
            "INTEGRAL" -> onOpenMode(CalcMode.CALCULUS)
            "RECIP" -> viewModel.insertAtCursor(if (isShift) "!" else "^(-1)")
            "LOGBASE" -> if (isShift) onOpenMode(CalcMode.CALCULUS) else viewModel.insertAtCursor("logbase(")
            "SQRT" -> viewModel.insertAtCursor(if (isShift) "∛(" else "√(")
            "SQ" -> viewModel.insertAtCursor(if (isShift) "^3" else "^2")
            "POW" -> viewModel.insertAtCursor(if (isShift) "nthroot(" else "^")
            "LOG" -> viewModel.insertAtCursor(if (isShift) "10^(" else "log(")
            "LN" -> viewModel.insertAtCursor(if (isShift) "exp(" else "ln(")
            "NEG" -> viewModel.insertAtCursor(if (isShift) "φ" else "-")
            "DMS" -> viewModel.formatAsDms()
            "HYP" -> viewModel.toggleHyp()
            "SIN" -> {
                val fn = when {
                    isHyp && isShift -> "sinh⁻¹("
                    isHyp -> "sinh("
                    isShift -> "sin⁻¹("
                    else -> "sin("
                }
                viewModel.insertAtCursor(fn)
            }
            "COS" -> {
                val fn = when {
                    isHyp && isShift -> "cosh⁻¹("
                    isHyp -> "cosh("
                    isShift -> "cos⁻¹("
                    else -> "cos("
                }
                viewModel.insertAtCursor(fn)
            }
            "TAN" -> {
                val fn = when {
                    isHyp && isShift -> "tanh⁻¹("
                    isHyp -> "tanh("
                    isShift -> "tan⁻¹("
                    else -> "tan("
                }
                viewModel.insertAtCursor(fn)
            }
            "STO" -> if (isShift) onOpenVars() else viewModel.toggleStoreMode()
            "ENG" -> if (isShift) viewModel.insertAtCursor("π") else viewModel.formatAsEng()
            "LPAREN" -> viewModel.insertAtCursor(if (isShift) "%" else "(")
            "RPAREN" -> viewModel.insertAtCursor(if (isShift) "," else ")")
            "SD" -> viewModel.toggleFractionSD(forceMixed = isShift)
            "MPLUS" -> viewModel.memoryAdd(subtract = isShift)
        }
    }

    val palette = LocalGlassPalette.current
    val rowGap = if (isCompact) 4.dp else 5.dp
    val legendHeight = if (isCompact) 12.dp else 13.dp
    val legendFont = if (isCompact) 9.sp else 9.5.sp

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Column(
            modifier = modifier,
            verticalArrangement = Arrangement.spacedBy(rowGap)
        ) {
            sciRows.forEach { row ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(0.86f),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    row.forEach { spec ->
                        val isActiveToggle = (spec.id == "STO" && isStoreMode) || (spec.id == "HYP" && isHyp)
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(legendHeight)
                                    .padding(horizontal = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = spec.shiftLabel,
                                    color = CasioShiftGold,
                                    fontFamily = MonoFontFamily,
                                    fontSize = legendFont,
                                    lineHeight = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                                Text(
                                    text = spec.alphaLabel,
                                    color = CasioAlphaPink,
                                    fontFamily = MonoFontFamily,
                                    fontSize = legendFont,
                                    lineHeight = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                            }
                            GlassKeySurface(
                                onClick = { handleSciKey(spec) },
                                opacity = glassOpacity,
                                cornerRadius = 13.dp,
                                tint = when {
                                    spec.id == "STO" && isStoreMode -> palette.primaryAccent
                                    spec.id == "HYP" && isHyp -> palette.secondaryAccent
                                    else -> Color.Transparent
                                },
                                borderColor = when {
                                    isActiveToggle -> palette.primaryAccent
                                    isShift && spec.shiftLabel.isNotEmpty() -> CasioShiftGold.copy(alpha = 0.75f)
                                    (isAlpha || isStoreMode) && spec.alphaLabel.isNotEmpty() -> CasioAlphaPink.copy(alpha = 0.75f)
                                    else -> Color.White.copy(alpha = 0.28f)
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                                    .testTag("casio_${spec.id}")
                            ) {
                                Text(
                                    text = spec.primary,
                                    color = Color.White,
                                    fontFamily = MonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = if (isCompact) 12.5.sp else 14.sp,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(if (isCompact) 1.dp else 2.dp))

            mainRows.forEach { row ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    row.forEach { key ->
                        val shiftLegend = when (key) {
                            "0" -> "Rnd"
                            "." -> "Ran#"
                            "×10ˣ" -> "π  e"
                            "Ans" -> "%"
                            "AC" -> "CLR"
                            else -> ""
                        }
                        val isEqual = key == "="
                        val isDel = key == "DEL"
                        val isAc = key == "AC"
                        val isOp = key in listOf("×", "÷", "+", "−")

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(legendHeight),
                                contentAlignment = Alignment.Center
                            ) {
                                if (shiftLegend.isNotEmpty()) {
                                    Text(
                                        text = shiftLegend,
                                        color = CasioShiftGold,
                                        fontFamily = MonoFontFamily,
                                        fontSize = legendFont,
                                        lineHeight = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1
                                    )
                                }
                            }
                            GlassKeySurface(
                                onClick = {
                                    onTap()
                                    when (key) {
                                        "DEL" -> viewModel.backspace()
                                        "AC" -> viewModel.clear()
                                        "=" -> viewModel.evaluateStandard()
                                        "×10ˣ" -> {
                                            when {
                                                isAlpha -> viewModel.insertAtCursor("e")
                                                isShift -> viewModel.insertAtCursor("π")
                                                else -> viewModel.insertAtCursor("×10^")
                                            }
                                        }
                                        "." -> {
                                            if (isShift) {
                                                val r = String.format(java.util.Locale.US, "%.3f", Random.nextDouble())
                                                viewModel.insertAtCursor(r)
                                            } else {
                                                viewModel.insertAtCursor(".")
                                            }
                                        }
                                        "Ans" -> viewModel.insertAtCursor(if (isShift) "%" else "Ans")
                                        else -> viewModel.insertAtCursor(key)
                                    }
                                },
                                opacity = glassOpacity,
                                cornerRadius = 14.dp,
                                isAccent = isEqual,
                                tint = when {
                                    isDel -> CasioDelAmber
                                    isAc -> CasioAcCoral
                                    isOp -> palette.primaryAccent
                                    else -> Color.Transparent
                                },
                                borderColor = when {
                                    isDel -> CasioDelAmber.copy(alpha = 0.65f)
                                    isAc -> CasioAcCoral.copy(alpha = 0.65f)
                                    isOp -> palette.primaryAccent.copy(alpha = 0.55f)
                                    else -> Color.White.copy(alpha = 0.24f)
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                                    .testTag("key_$key")
                            ) {
                                Text(
                                    text = key,
                                    color = when {
                                        isEqual -> palette.canvasStart
                                        isDel -> CasioDelAmber
                                        isAc -> CasioAcCoral
                                        isOp -> palette.primaryAccent
                                        else -> Color.White
                                    },
                                    fontFamily = MonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = if (key == "×10ˣ" || key == "Ans" || isDel || isAc) {
                                        if (isCompact) 12.5.sp else 14.sp
                                    } else {
                                        if (isCompact) 18.sp else 20.sp
                                    },
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
