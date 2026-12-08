package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.OpenInFull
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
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
    onInsertToMain: (String) -> Unit,
    onClose: () -> Unit
) {
    val palette = LocalGlassPalette.current
    var miniExpr by remember { mutableStateOf("") }
    var miniRes by remember { mutableStateOf("0") }
    var minimized by remember { mutableStateOf(false) }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val density = LocalDensity.current
        val maxW = with(density) { maxWidth.toPx() }
        val maxH = with(density) { maxHeight.toPx() }
        val cardWidthPx = with(density) { (if (minimized) 170.dp else 255.dp).toPx() }
        val cardHeightPx = with(density) { (if (minimized) 54.dp else 325.dp).toPx() }

        var offsetX by remember { mutableFloatStateOf((maxW - cardWidthPx - 36f).coerceAtLeast(16f)) }
        var offsetY by remember { mutableFloatStateOf(220f) }

        val clampedX = offsetX.coerceIn(12f, (maxW - cardWidthPx - 12f).coerceAtLeast(12f))
        val clampedY = offsetY.coerceIn(80f, (maxH - cardHeightPx - 24f).coerceAtLeast(80f))

        Box(
            modifier = Modifier
                .offset { IntOffset(clampedX.roundToInt(), clampedY.roundToInt()) }
                .width(if (minimized) 170.dp else 255.dp)
                .shadow(22.dp, RoundedCornerShape(22.dp), ambientColor = palette.primaryAccent, spotColor = palette.secondaryAccent)
                .clip(RoundedCornerShape(22.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(
                            palette.cardDark.copy(alpha = (0.82f + glassOpacity * 0.28f).coerceAtMost(0.96f)),
                            palette.canvasStart.copy(alpha = 0.94f)
                        )
                    )
                )
                .border(1.4.dp, palette.primaryAccent.copy(alpha = 0.65f), RoundedCornerShape(22.dp))
                .pointerInput(minimized, maxW, maxH) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        offsetX = (offsetX + dragAmount.x).coerceIn(12f, (maxW - cardWidthPx - 12f).coerceAtLeast(12f))
                        offsetY = (offsetY + dragAmount.y).coerceIn(80f, (maxH - cardHeightPx - 24f).coerceAtLeast(80f))
                    }
                }
                .padding(10.dp)
                .testTag("floating_mini_calc")
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                // Header / Drag Bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (minimized) miniRes else "حاسبة عائمة",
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
                            onClick = { minimized = !minimized },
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
                            onClick = onClose,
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
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color.White.copy(alpha = 0.06f))
                                .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(12.dp))
                                .padding(horizontal = 8.dp, vertical = 6.dp)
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
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.ContentCopy,
                                    contentDescription = "إدراج في الرئيسية",
                                    tint = palette.secondaryAccent,
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clickable { onInsertToMain(miniRes) }
                                )
                                Text(
                                    text = miniRes,
                                    color = palette.secondaryAccent,
                                    fontFamily = MonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 18.sp,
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
                            listOf("0", "π", "=")
                        )
                        keyRows.forEach { row ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                row.forEach { key ->
                                    val w = if (key == "=") 2f else if (key == "0" && row.size == 3) 2f else 1f
                                    val isEq = key == "="
                                    Box(
                                        modifier = Modifier
                                            .weight(w)
                                            .height(34.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(
                                                if (isEq) Brush.horizontalGradient(listOf(palette.primaryAccent, palette.secondaryAccent))
                                                else Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.12f), palette.keyBg))
                                            )
                                            .border(
                                                0.9.dp,
                                                if (isEq) Color.White.copy(alpha = 0.5f) else Color.White.copy(alpha = 0.18f),
                                                RoundedCornerShape(10.dp)
                                            )
                                            .clickable {
                                                when (key) {
                                                    "C" -> { miniExpr = ""; miniRes = "0" }
                                                    "⌫" -> {
                                                        miniExpr = miniExpr.dropLast(1)
                                                        val v = ScientificMathEngine.evaluateDouble(miniExpr, angleUnit)
                                                        miniRes = if (v != null && !v.isNaN()) ScientificMathEngine.formatResult(v, decimalPlaces) else if (miniExpr.isEmpty()) "0" else miniRes
                                                    }
                                                    "=" -> {
                                                        val v = ScientificMathEngine.evaluateDouble(miniExpr, angleUnit)
                                                        miniRes = if (v == null || v.isNaN() || v.isInfinite()) "Error" else ScientificMathEngine.formatResult(v, decimalPlaces)
                                                    }
                                                    "√" -> miniExpr += "√("
                                                    else -> {
                                                        miniExpr += key
                                                        val v = ScientificMathEngine.evaluateDouble(miniExpr, angleUnit)
                                                        if (v != null && !v.isNaN() && !v.isInfinite()) {
                                                            miniRes = ScientificMathEngine.formatResult(v, decimalPlaces)
                                                        }
                                                    }
                                                }
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = key,
                                            color = if (isEq) palette.canvasStart else if (key == "C") Color(0xFFFB7185) else TextPrimary,
                                            fontFamily = MonoFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp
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
