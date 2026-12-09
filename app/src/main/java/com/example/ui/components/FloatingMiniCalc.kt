package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.math.ScientificMathEngine
import com.example.ui.theme.LocalGlassPalette
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.roundToInt

@Composable
fun FloatingMiniCalcOverlay(
    glassOpacity: Float,
    angleUnit: String,
    decimalPlaces: Int,
    onTapFeedback: () -> Unit,
    onEnableSystemOverlay: () -> Unit,
    onInsertToMain: (String) -> Unit,
    onClose: () -> Unit
) {
    val palette = LocalGlassPalette.current
    val clipboard = LocalClipboardManager.current
    var miniExpr by remember { mutableStateOf("") }
    var miniRes by remember { mutableStateOf("0") }
    var miniAns by remember { mutableDoubleStateOf(0.0) }
    var minimized by remember { mutableStateOf(false) }
    var copiedBanner by remember { mutableStateOf(false) }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val density = LocalDensity.current
        val maxW = with(density) { maxWidth.toPx() }
        val maxH = with(density) { maxHeight.toPx() }
        val cardWidthPx = with(density) { (if (minimized) 186.dp else 274.dp).toPx() }
        val cardHeightPx = with(density) { (if (minimized) 56.dp else 362.dp).toPx() }

        var offsetX by remember { mutableFloatStateOf((maxW - cardWidthPx) * 0.5f) }
        var offsetY by remember { mutableFloatStateOf(180f) }

        val clampedX = offsetX.coerceIn(10f, (maxW - cardWidthPx - 10f).coerceAtLeast(10f))
        val clampedY = offsetY.coerceIn(72f, (maxH - cardHeightPx - 24f).coerceAtLeast(72f))

        Box(
            modifier = Modifier
                .offset { IntOffset(clampedX.roundToInt(), clampedY.roundToInt()) }
                .width(if (minimized) 186.dp else 274.dp)
                .shadow(26.dp, RoundedCornerShape(24.dp), ambientColor = palette.primaryAccent, spotColor = palette.secondaryAccent)
                .clip(RoundedCornerShape(24.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0xFA091829),
                            Color(0xFC050B16)
                        )
                    )
                )
                .border(1.5.dp, palette.primaryAccent.copy(alpha = 0.78f), RoundedCornerShape(24.dp))
                .padding(11.dp)
                .testTag("floating_mini_calc")
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                // Dedicated Drag Handle Bar (so drag never blocks button clicks)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.White.copy(alpha = 0.05f))
                        .pointerInput(minimized, maxW, maxH) {
                            detectDragGestures { change, dragAmount ->
                                change.consume()
                                offsetX = (offsetX + dragAmount.x).coerceIn(10f, (maxW - cardWidthPx - 10f).coerceAtLeast(10f))
                                offsetY = (offsetY + dragAmount.y).coerceIn(72f, (maxH - cardHeightPx - 24f).coerceAtLeast(72f))
                            }
                        }
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (minimized) miniRes else "⋮⋮ حاسبة عائمة",
                        color = palette.primaryAccent,
                        fontFamily = MonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = {
                                onTapFeedback()
                                onEnableSystemOverlay()
                            },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.OpenInNew,
                                contentDescription = "تشغيل فوق جميع التطبيقات",
                                tint = palette.secondaryAccent,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        IconButton(
                            onClick = {
                                onTapFeedback()
                                minimized = !minimized
                            },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(
                                imageVector = if (minimized) Icons.Filled.OpenInFull else Icons.Filled.Remove,
                                contentDescription = "تصغير/توسيع",
                                tint = TextSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        IconButton(
                            onClick = {
                                onTapFeedback()
                                onClose()
                            },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "إغلاق العائمة",
                                tint = Color(0xFFFB7185),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                if (!minimized) {
                    // System Overlay CTA Pill
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(palette.secondaryAccent.copy(alpha = 0.14f))
                            .border(1.dp, palette.secondaryAccent.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                            .clickable {
                                onTapFeedback()
                                onEnableSystemOverlay()
                            }
                            .padding(horizontal = 8.dp, vertical = 5.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "تفعيل الظهور فوق التطبيقات الأخرى ↗",
                            color = palette.secondaryAccent,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        // Crisp Solid Dark LCD Box
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color(0xFF0E2036))
                                .border(1.dp, palette.primaryAccent.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                                .padding(horizontal = 10.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = miniExpr.ifEmpty { "0" },
                                color = TextSecondary,
                                fontFamily = MonoFontFamily,
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.fillMaxWidth(),
                                textAlign = TextAlign.Start
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(palette.secondaryAccent.copy(alpha = 0.16f))
                                            .clickable {
                                                onTapFeedback()
                                                clipboard.setText(AnnotatedString(miniRes))
                                                onInsertToMain(miniRes)
                                                copiedBanner = true
                                            }
                                            .padding(horizontal = 7.dp, vertical = 3.dp)
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                            Icon(
                                                imageVector = Icons.Filled.ContentCopy,
                                                contentDescription = "نسخ وإدراج",
                                                tint = palette.secondaryAccent,
                                                modifier = Modifier.size(13.dp)
                                            )
                                            Text(
                                                text = if (copiedBanner) "نُسخ" else "نسخ",
                                                color = palette.secondaryAccent,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = miniRes,
                                    color = Color.White,
                                    fontFamily = MonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 19.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        val keyRows = listOf(
                            listOf("C", "⌫", "(", ")", "÷"),
                            listOf("7", "8", "9", "√", "×"),
                            listOf("4", "5", "6", "^", "−"),
                            listOf("1", "2", "3", ".", "+"),
                            listOf("0", "π", "Ans", "=")
                        )
                        keyRows.forEach { row ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                row.forEach { key ->
                                    val w = if (key == "=" || key == "0") 1.25f else 1f
                                    val isEq = key == "="
                                    val isClear = key == "C" || key == "⌫"
                                    val isOp = key in listOf("÷", "×", "−", "+", "^", "√", "(", ")")
                                    Box(
                                        modifier = Modifier
                                            .weight(w)
                                            .height(36.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(
                                                if (isEq) Brush.horizontalGradient(listOf(palette.primaryAccent, palette.secondaryAccent))
                                                else Brush.verticalGradient(listOf(Color(0xFF172C45), Color(0xFF0E1D30)))
                                            )
                                            .border(
                                                1.dp,
                                                if (isEq) Color.White.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.22f),
                                                RoundedCornerShape(10.dp)
                                            )
                                            .clickable {
                                                onTapFeedback()
                                                copiedBanner = false
                                                when (key) {
                                                    "C" -> { miniExpr = ""; miniRes = "0" }
                                                    "⌫" -> {
                                                        miniExpr = miniExpr.dropLast(1)
                                                        if (miniExpr.isEmpty()) {
                                                            miniRes = "0"
                                                        } else {
                                                            ScientificMathEngine.evaluateDouble(miniExpr, angleUnit, miniAns)?.let { v ->
                                                                if (v.isFinite()) miniRes = ScientificMathEngine.formatResult(v, decimalPlaces)
                                                            }
                                                        }
                                                    }
                                                    "=" -> {
                                                        val v = ScientificMathEngine.evaluateDouble(miniExpr, angleUnit, miniAns)
                                                        if (v == null || v.isNaN() || v.isInfinite()) {
                                                            miniRes = "خطأ"
                                                        } else {
                                                            miniAns = v
                                                            miniRes = ScientificMathEngine.formatResult(v, decimalPlaces)
                                                        }
                                                    }
                                                    "√" -> miniExpr += "√("
                                                    "÷" -> miniExpr += "/"
                                                    "×" -> miniExpr += "*"
                                                    "−" -> miniExpr += "-"
                                                    else -> {
                                                        miniExpr += key
                                                        ScientificMathEngine.evaluateDouble(miniExpr, angleUnit, miniAns)?.let { v ->
                                                            if (v.isFinite()) miniRes = ScientificMathEngine.formatResult(v, decimalPlaces)
                                                        }
                                                    }
                                                }
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = key,
                                            color = when {
                                                isEq -> palette.canvasStart
                                                isClear -> Color(0xFFFB7185)
                                                isOp -> palette.primaryAccent
                                                else -> TextPrimary
                                            },
                                            fontFamily = MonoFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = if (key == "Ans") 11.sp else 13.5.sp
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
}
