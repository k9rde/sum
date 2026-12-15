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
import androidx.compose.ui.layout.onSizeChanged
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

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        val density = LocalDensity.current
        val maxW = with(density) { maxWidth.toPx() }
        val maxH = with(density) { maxHeight.toPx() }
        val edgePad = with(density) { 8.dp.toPx() }
        val cardWidthPx = with(density) { (if (minimized) 196.dp else 284.dp).toPx() }
        var measuredHeightPx by remember { mutableFloatStateOf(with(density) { 410.dp.toPx() }) }
        val cardHeightPx = if (minimized) with(density) { 52.dp.toPx() } else measuredHeightPx

        var offsetX by remember { mutableFloatStateOf(((maxW - cardWidthPx) * 0.5f).coerceAtLeast(edgePad)) }
        var offsetY by remember { mutableFloatStateOf(with(density) { 56.dp.toPx() }) }

        val minX = edgePad
        val maxX = (maxW - cardWidthPx - edgePad).coerceAtLeast(minX)
        val minY = edgePad
        val maxY = (maxH - cardHeightPx - edgePad).coerceAtLeast(minY)

        val clampedX = offsetX.coerceIn(minX, maxX)
        val clampedY = offsetY.coerceIn(minY, maxY)

        Box(
            modifier = Modifier
                .offset { IntOffset(clampedX.roundToInt(), clampedY.roundToInt()) }
                .width(if (minimized) 196.dp else 284.dp)
                .onSizeChanged {
                    if (!minimized && it.height > 0) {
                        measuredHeightPx = it.height.toFloat()
                    }
                }
                .shadow(28.dp, RoundedCornerShape(24.dp), ambientColor = palette.primaryAccent, spotColor = palette.secondaryAccent)
                .clip(RoundedCornerShape(24.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0xFF09182A),
                            Color(0xFF040A14)
                        )
                    )
                )
                .border(1.5.dp, palette.primaryAccent.copy(alpha = 0.85f), RoundedCornerShape(24.dp))
                .padding(11.dp)
                .testTag("floating_mini_calc")
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                // Dedicated Top Drag Header Bar (completely isolated above LCD and keypad)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF10243C))
                        .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(12.dp))
                        .pointerInput(minimized, maxW, maxH, cardHeightPx) {
                            detectDragGestures { change, dragAmount ->
                                change.consume()
                                offsetX = (offsetX + dragAmount.x).coerceIn(minX, maxX)
                                offsetY = (offsetY + dragAmount.y).coerceIn(minY, maxY)
                            }
                        }
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (minimized) "🧮 $miniRes" else "⋮⋮ الحاسبة العائمة",
                        color = if (minimized) Color.White else palette.primaryAccent,
                        fontFamily = MonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        IconButton(
                            onClick = {
                                onTapFeedback()
                                minimized = !minimized
                            },
                            modifier = Modifier
                                .size(30.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color.White.copy(alpha = 0.08f))
                        ) {
                            Icon(
                                imageVector = if (minimized) Icons.Filled.OpenInFull else Icons.Filled.Remove,
                                contentDescription = "تصغير/توسيع",
                                tint = TextPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        IconButton(
                            onClick = {
                                onTapFeedback()
                                onClose()
                            },
                            modifier = Modifier
                                .size(30.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0x22FB7185))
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
                    // Crisp Solid Dark LCD Box cleanly placed between Top Header and Keypad
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color(0xFF0E2138))
                                .border(1.dp, palette.primaryAccent.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                                .padding(horizontal = 11.dp, vertical = 9.dp)
                        ) {
                            Text(
                                text = miniExpr.ifEmpty { "0" },
                                color = Color(0xFFCBD5E1),
                                fontFamily = MonoFontFamily,
                                fontSize = 12.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.fillMaxWidth(),
                                textAlign = TextAlign.Start
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(palette.secondaryAccent.copy(alpha = 0.18f))
                                        .border(1.dp, palette.secondaryAccent.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
                                        .clickable {
                                            onTapFeedback()
                                            clipboard.setText(AnnotatedString(miniRes))
                                            onInsertToMain(miniRes)
                                            copiedBanner = true
                                        }
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.ContentCopy,
                                            contentDescription = "نسخ وإدراج",
                                            tint = palette.secondaryAccent,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Text(
                                            text = if (copiedBanner) "نُسخ ✓" else "نسخ",
                                            color = palette.secondaryAccent,
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = miniRes,
                                    color = Color.White,
                                    fontFamily = MonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 20.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.End,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        // Clean 5-row keypad inside its own grouped Column
                        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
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
                                                    else Brush.verticalGradient(listOf(Color(0xFF172D47), Color(0xFF0E1D30)))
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

                    // System Overlay activation CTA cleanly placed at the bottom (never crowding the top)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(11.dp))
                            .background(palette.secondaryAccent.copy(alpha = 0.16f))
                            .border(1.dp, palette.secondaryAccent.copy(alpha = 0.55f), RoundedCornerShape(11.dp))
                            .clickable {
                                onTapFeedback()
                                onEnableSystemOverlay()
                            }
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.OpenInNew,
                            contentDescription = null,
                            tint = palette.secondaryAccent,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "تشغيل فوق جميع التطبيقات",
                            color = Color.White,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}
