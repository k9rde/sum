package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.math.CasResult
import com.example.math.GraphingEngine
import com.example.math.ScientificMathEngine
import com.example.math.SymbolicCasEngine
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassKeySurface
import com.example.ui.components.GlowingGradientButton
import com.example.ui.components.LiquidGlassSlider
import com.example.ui.theme.LocalGlassPalette
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.abs

@Composable
fun GraphingPanel(
    glassOpacity: Float,
    angleUnit: String,
    decimalPlaces: Int,
    initialExpr: String,
    onResult: (String, String, String) -> Unit
) {
    val palette = LocalGlassPalette.current
    var expr1 by remember(initialExpr) { mutableStateOf(initialExpr.ifBlank { "x^2 - 4" }) }
    var expr2 by remember { mutableStateOf("x + 1") }
    var centerX by remember { mutableDoubleStateOf(0.0) }
    var centerY by remember { mutableDoubleStateOf(0.0) }
    var spanX by remember { mutableDoubleStateOf(10.0) } // half-width
    var traceX by remember { mutableStateOf<Double?>(null) }

    val xMin = centerX - spanX
    val xMax = centerX + spanX
    val yMin = centerY - spanX * 0.72
    val yMax = centerY + spanX * 0.72

    val samples1 = remember(expr1, xMin, xMax, angleUnit) {
        GraphingEngine.sample(expr1, xMin, xMax, 200, angleUnit)
    }
    val samples2 = remember(expr2, xMin, xMax, angleUnit) {
        if (expr2.isBlank()) emptyList() else GraphingEngine.sample(expr2, xMin, xMax, 200, angleUnit)
    }
    val analysis = remember(expr1, expr2, xMin, xMax, angleUnit) {
        GraphingEngine.analyze(expr1, expr2, xMin, xMax, angleUnit)
    }

    val traceY1 = traceX?.let { GraphingEngine.evalAt(expr1, it, angleUnit) }
    val traceY2 = if (expr2.isNotBlank()) traceX?.let { GraphingEngine.evalAt(expr2, it, angleUnit) } else null

    GlassCard(modifier = Modifier.fillMaxWidth(), opacity = glassOpacity) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("x^2 - 4", "sin(x)", "x^3 - 3*x", "exp(-0.3*x)*cos(2*x)", "1/x").forEach { preset ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color.White.copy(alpha = 0.06f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                    modifier = Modifier.clickable {
                        expr1 = preset
                        traceX = null
                    }
                ) {
                    Text(
                        text = preset,
                        color = palette.secondaryAccent,
                        fontFamily = MonoFontFamily,
                        fontSize = 11.sp,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GlassInputField(expr1, { expr1 = it }, "f(x)", Modifier.weight(1f))
                GlassInputField(expr2, { expr2 = it }, "g(x) (اختياري)", Modifier.weight(1f))
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Interactive 120Hz Glass Canvas with Touch Pan & Tap Trace Crosshair
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(235.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(palette.canvasStart.copy(alpha = 0.85f))
                .border(1.dp, palette.primaryAccent.copy(alpha = 0.4f), RoundedCornerShape(18.dp))
                .pointerInput(spanX) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        val dxWorld = (dragAmount.x / size.width.toFloat()) * (spanX * 2.0)
                        val dyWorld = (dragAmount.y / size.height.toFloat()) * (spanX * 1.44)
                        centerX -= dxWorld
                        centerY += dyWorld
                    }
                }
                .pointerInput(xMin, xMax) {
                    detectTapGestures { offset ->
                        val frac = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                        traceX = xMin + frac * (xMax - xMin)
                    }
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                fun toPxX(x: Double) = (((x - xMin) / (xMax - xMin)) * w).toFloat()
                fun toPxY(y: Double) = (h - ((y - yMin) / (yMax - yMin)) * h).toFloat()

                // Subtle grid lines
                val gridStep = when {
                    spanX <= 3 -> 0.5
                    spanX <= 12 -> 1.0
                    spanX <= 30 -> 5.0
                    else -> 10.0
                }
                var gx = kotlin.math.ceil(xMin / gridStep) * gridStep
                while (gx <= xMax) {
                    val px = toPxX(gx)
                    drawLine(
                        color = Color.White.copy(alpha = 0.08f),
                        start = Offset(px, 0f),
                        end = Offset(px, h),
                        strokeWidth = 1f
                    )
                    gx += gridStep
                }
                var gy = kotlin.math.ceil(yMin / gridStep) * gridStep
                while (gy <= yMax) {
                    val py = toPxY(gy)
                    drawLine(
                        color = Color.White.copy(alpha = 0.08f),
                        start = Offset(0f, py),
                        end = Offset(w, py),
                        strokeWidth = 1f
                    )
                    gy += gridStep
                }

                // Axes
                val axisX = toPxY(0.0)
                if (axisX in 0f..h) {
                    drawLine(Color.White.copy(alpha = 0.35f), Offset(0f, axisX), Offset(w, axisX), strokeWidth = 2f)
                }
                val axisY = toPxX(0.0)
                if (axisY in 0f..w) {
                    drawLine(Color.White.copy(alpha = 0.35f), Offset(axisY, 0f), Offset(axisY, h), strokeWidth = 2f)
                }

                // Secondary Curve g(x)
                if (samples2.isNotEmpty()) {
                    val path2 = Path()
                    var started = false
                    var lastPy = 0f
                    samples2.forEach { (wx, wy) ->
                        if (wy == null) {
                            started = false
                        } else {
                            val px = toPxX(wx)
                            val py = toPxY(wy)
                            if (py < -h || py > 2 * h || (started && abs(py - lastPy) > h * 0.9f)) {
                                started = false
                            } else {
                                if (!started) {
                                    path2.moveTo(px, py)
                                    started = true
                                } else {
                                    path2.lineTo(px, py)
                                }
                                lastPy = py
                            }
                        }
                    }
                    drawPath(
                        path = path2,
                        color = palette.secondaryAccent,
                        style = Stroke(width = 4f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                }

                // Primary Curve f(x)
                val path1 = Path()
                var started1 = false
                var lastPy1 = 0f
                samples1.forEach { (wx, wy) ->
                    if (wy == null) {
                        started1 = false
                    } else {
                        val px = toPxX(wx)
                        val py = toPxY(wy)
                        if (py < -h || py > 2 * h || (started1 && abs(py - lastPy1) > h * 0.9f)) {
                            started1 = false
                        } else {
                            if (!started1) {
                                path1.moveTo(px, py)
                                started1 = true
                            } else {
                                path1.lineTo(px, py)
                            }
                            lastPy1 = py
                        }
                    }
                }
                drawPath(
                    path = path1,
                    color = palette.primaryAccent,
                    style = Stroke(width = 5f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )

                // Key feature dots (roots & intersections)
                analysis.roots.forEach { rx ->
                    drawCircle(Color(0xFFFBBF24), radius = 7f, center = Offset(toPxX(rx), toPxY(0.0)))
                }
                analysis.intersections.forEach { (ix, iy) ->
                    drawCircle(Color(0xFFF472B6), radius = 8f, center = Offset(toPxX(ix), toPxY(iy)))
                }

                // Trace crosshair
                traceX?.let { tx ->
                    val cx = toPxX(tx)
                    drawLine(
                        color = Color.White.copy(alpha = 0.6f),
                        start = Offset(cx, 0f),
                        end = Offset(cx, h),
                        strokeWidth = 2f,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))
                    )
                    traceY1?.let { ty ->
                        val cy = toPxY(ty)
                        if (cy in -20f..(h + 20f)) {
                            drawCircle(Color.White, radius = 9f, center = Offset(cx, cy))
                            drawCircle(palette.primaryAccent, radius = 5f, center = Offset(cx, cy))
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Zoom + Trace Controls
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            GlassKeySurface(
                onClick = { spanX = (spanX * 0.65).coerceAtLeast(0.5) },
                opacity = glassOpacity,
                cornerRadius = 12.dp,
                modifier = Modifier.weight(1f).height(40.dp)
            ) { Text("تكبير +", color = palette.primaryAccent, fontSize = 12.sp, fontWeight = FontWeight.Bold) }

            GlassKeySurface(
                onClick = { spanX = (spanX * 1.45).coerceAtMost(200.0) },
                opacity = glassOpacity,
                cornerRadius = 12.dp,
                modifier = Modifier.weight(1f).height(40.dp)
            ) { Text("تصغير −", color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold) }

            GlassKeySurface(
                onClick = {
                    centerX = 0.0; centerY = 0.0; spanX = 10.0; traceX = null
                },
                opacity = glassOpacity,
                cornerRadius = 12.dp,
                modifier = Modifier.weight(1f).height(40.dp)
            ) { Text("إعادة ضبط", color = palette.secondaryAccent, fontSize = 12.sp, fontWeight = FontWeight.Bold) }
        }

        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = if (traceX == null) "انقر على الرسم لتتبع الإحداثيات أو اسحب للتحريك"
            else "تتبع: x = ${ScientificMathEngine.formatResult(traceX!!, 3)} | f(x) = ${traceY1?.let { ScientificMathEngine.formatResult(it, decimalPlaces) } ?: "—"}" +
                (traceY2?.let { " | g(x) = ${ScientificMathEngine.formatResult(it, decimalPlaces)}" } ?: ""),
            color = palette.primaryAccent,
            fontFamily = MonoFontFamily,
            fontSize = 11.5.sp
        )

        Spacer(modifier = Modifier.height(10.dp))

        // Auto Analysis (Roots, Extrema, Intersections)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(Color.White.copy(alpha = 0.05f))
                .border(1.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(14.dp))
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = "تحليل النقاط الحرجة التلقائي:",
                color = palette.secondaryAccent,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold
            )
            val rootsStr = if (analysis.roots.isEmpty()) "لا توجد في النطاق"
            else analysis.roots.joinToString(" ، ") { ScientificMathEngine.formatResult(it, 3) }
            Text("الجذور (f(x)=0): $rootsStr", color = TextPrimary, style = MaterialTheme.typography.bodySmall)

            val extStr = if (analysis.extrema.isEmpty()) "لا توجد في النطاق"
            else analysis.extrema.joinToString(" ، ") {
                "(${ScientificMathEngine.formatResult(it.first, 2)}, ${ScientificMathEngine.formatResult(it.second, 2)})"
            }
            Text("نقاط الانقلاب/الذروة: $extStr", color = TextSecondary, style = MaterialTheme.typography.bodySmall)

            if (expr2.isNotBlank()) {
                val intStr = if (analysis.intersections.isEmpty()) "لا توجد في النطاق"
                else analysis.intersections.joinToString(" ، ") {
                    "(${ScientificMathEngine.formatResult(it.first, 2)}, ${ScientificMathEngine.formatResult(it.second, 2)})"
                }
                Text("تقاطع f(x) و g(x): $intStr", color = palette.primaryAccent, style = MaterialTheme.typography.bodySmall)
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        GlowingGradientButton(
            text = "حفظ تحليل الدالة بالسجل",
            icon = Icons.Filled.BookmarkAdd,
            modifier = Modifier.fillMaxWidth(),
            onClick = {
                val summary = "جذور: ${analysis.roots.joinToString(",") { ScientificMathEngine.formatResult(it, 3) }.ifBlank { "—" }}"
                onResult("Graph: $expr1", summary, "الرسم البياني")
            }
        )
    }
}

@Composable
fun CasPanel(
    glassOpacity: Float,
    onOpenInGraph: (String) -> Unit,
    onResult: (String, String, String) -> Unit
) {
    val palette = LocalGlassPalette.current
    var expr by remember { mutableStateOf("(x + 2)^2 - 9") }
    var casResult by remember { mutableStateOf<CasResult?>(null) }
    var activeOp by remember { mutableStateOf("تفاضل") }

    GlassCard(modifier = Modifier.fillMaxWidth(), opacity = glassOpacity) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("(x+2)^2 - 9", "x^3 - 6*x^2 + 11*x - 6", "sin(x^2)*exp(x)", "x^2 - 5*x + 6").forEach { preset ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color.White.copy(alpha = 0.06f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                    modifier = Modifier.clickable { expr = preset }
                ) {
                    Text(
                        text = preset,
                        color = palette.secondaryAccent,
                        fontFamily = MonoFontFamily,
                        fontSize = 11.sp,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            GlassInputField(
                value = expr,
                onValueChange = { expr = it },
                label = "التعبير الجبري f(x)",
                modifier = Modifier.fillMaxWidth()
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            GlassKeySurface(
                onClick = {
                    activeOp = "d/dx"
                    val res = SymbolicCasEngine.symbolicDerivative(expr, "x")
                    casResult = res
                    onResult("CAS d/dx($expr)", res.output, "الجبر الرمزي")
                },
                opacity = glassOpacity,
                isAccent = true,
                cornerRadius = 14.dp,
                modifier = Modifier.weight(1f).height(46.dp)
            ) {
                Text("مشتقة d/dx", color = palette.canvasStart, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }

            GlassKeySurface(
                onClick = {
                    activeOp = "تبسيط"
                    val res = SymbolicCasEngine.expandAndSimplify(expr)
                    casResult = res
                    onResult("CAS Simplify($expr)", res.output, "الجبر الرمزي")
                },
                opacity = glassOpacity,
                tint = palette.primaryAccent,
                borderColor = palette.primaryAccent.copy(alpha = 0.5f),
                cornerRadius = 14.dp,
                modifier = Modifier.weight(1f).height(46.dp)
            ) {
                Text("فك وتبسيط", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }

            GlassKeySurface(
                onClick = {
                    activeOp = "تحليل"
                    val res = SymbolicCasEngine.factorExpression(expr)
                    casResult = res
                    onResult("CAS Factor($expr)", res.output, "الجبر الرمزي")
                },
                opacity = glassOpacity,
                tint = palette.secondaryAccent,
                borderColor = palette.secondaryAccent.copy(alpha = 0.5f),
                cornerRadius = 14.dp,
                modifier = Modifier.weight(1f).height(46.dp)
            ) {
                Text("تحليل عوامل", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }
        }

        casResult?.let { res ->
            Spacer(modifier = Modifier.height(14.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(palette.primaryAccent.copy(alpha = 0.10f))
                    .border(1.dp, palette.primaryAccent.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text("الناتج ($activeOp):", color = palette.secondaryAccent, style = MaterialTheme.typography.labelMedium)
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Text(
                        text = res.output,
                        color = TextPrimary,
                        fontFamily = MonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                }
                HorizontalDivider(color = Color.White.copy(alpha = 0.1f))
                res.steps.forEachIndexed { idx, step ->
                    Text(
                        text = "${idx + 1}. $step",
                        color = TextSecondary,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            OutlinedButton(
                onClick = { onOpenInGraph(res.output) },
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, palette.secondaryAccent.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Filled.ShowChart, contentDescription = null, tint = palette.secondaryAccent, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("رسم الناتج بيانياً في وضع GRAPH", color = palette.secondaryAccent, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun TablePanel(
    glassOpacity: Float,
    angleUnit: String,
    decimalPlaces: Int,
    onResult: (String, String, String) -> Unit
) {
    val context = LocalContext.current
    val palette = LocalGlassPalette.current
    var expr1 by remember { mutableStateOf("x^2 + 1") }
    var expr2 by remember { mutableStateOf("2*x + 1") }
    var startStr by remember { mutableStateOf("-3") }
    var endStr by remember { mutableStateOf("3") }
    var stepStr by remember { mutableStateOf("1") }
    var filterQuery by remember { mutableStateOf("") }

    data class TableRow(val x: Double, val fx: Double?, val gx: Double?)

    val rows = remember(expr1, expr2, startStr, endStr, stepStr, angleUnit) {
        val s = startStr.toDoubleOrNull() ?: -3.0
        val e = endStr.toDoubleOrNull() ?: 3.0
        val step = (stepStr.toDoubleOrNull() ?: 1.0).coerceAtLeast(0.01)
        val out = mutableListOf<TableRow>()
        var cur = s
        var count = 0
        while (cur <= e + 1e-9 && count < 250) {
            out.add(
                TableRow(
                    x = cur,
                    fx = GraphingEngine.evalAt(expr1, cur, angleUnit),
                    gx = if (expr2.isNotBlank()) GraphingEngine.evalAt(expr2, cur, angleUnit) else null
                )
            )
            cur += step
            count++
        }
        out
    }

    val filtered = remember(rows, filterQuery, decimalPlaces) {
        if (filterQuery.isBlank()) rows
        else rows.filter {
            ScientificMathEngine.formatResult(it.x, 3).contains(filterQuery.trim(), ignoreCase = true)
        }
    }

    GlassCard(modifier = Modifier.fillMaxWidth(), opacity = glassOpacity) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GlassInputField(expr1, { expr1 = it }, "f(x)", Modifier.weight(1f))
                GlassInputField(expr2, { expr2 = it }, "g(x)", Modifier.weight(1f))
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GlassInputField(startStr, { startStr = it }, "البداية", Modifier.weight(1f), KeyboardType.Decimal)
                GlassInputField(endStr, { endStr = it }, "النهاية", Modifier.weight(1f), KeyboardType.Decimal)
                GlassInputField(stepStr, { stepStr = it }, "الخطوة", Modifier.weight(1f), KeyboardType.Decimal)
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        GlassInputField(filterQuery, { filterQuery = it }, "بحث بقيمة x...", Modifier.fillMaxWidth(), KeyboardType.Decimal)

        Spacer(modifier = Modifier.height(10.dp))

        // Table Header + Rows
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color.White.copy(alpha = 0.04f))
                    .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(14.dp))
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth()) {
                    Text("x", color = palette.primaryAccent, fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold, modifier = Modifier.weight(0.8f))
                    Text("f(x)", color = palette.primaryAccent, fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1.1f))
                    if (expr2.isNotBlank()) {
                        Text("g(x)", color = palette.secondaryAccent, fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1.1f))
                    }
                }
                HorizontalDivider(color = Color.White.copy(alpha = 0.12f))
                filtered.take(60).forEach { row ->
                    Row(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            ScientificMathEngine.formatResult(row.x, 3),
                            color = TextSecondary,
                            fontFamily = MonoFontFamily,
                            fontSize = 12.sp,
                            maxLines = 1,
                            modifier = Modifier.weight(0.8f)
                        )
                        Text(
                            row.fx?.let { ScientificMathEngine.formatResult(it, decimalPlaces.coerceAtMost(6)) } ?: "ERR",
                            color = TextPrimary,
                            fontFamily = MonoFontFamily,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1.1f)
                        )
                        if (expr2.isNotBlank()) {
                            Text(
                                row.gx?.let { ScientificMathEngine.formatResult(it, decimalPlaces.coerceAtMost(6)) } ?: "ERR",
                                color = palette.secondaryAccent,
                                fontFamily = MonoFontFamily,
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1.1f)
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            GlowingGradientButton(
                text = "تصدير CSV",
                icon = Icons.Filled.Share,
                modifier = Modifier.weight(1f),
                onClick = {
                    val sb = StringBuilder("x,f(x),g(x)\n")
                    rows.forEach { r ->
                        sb.append("${r.x},${r.fx ?: ""},${r.gx ?: ""}\n")
                    }
                    runCatching {
                        val send = Intent(Intent.ACTION_SEND).apply {
                            type = "text/csv"
                            putExtra(Intent.EXTRA_TEXT, sb.toString())
                        }
                        context.startActivity(Intent.createChooser(send, "مشاركة جدول القيم CSV"))
                    }
                    onResult("TABLE $expr1 [$startStr..$endStr]", "${rows.size} نقطة", "جدول القيم")
                }
            )
        }
    }
}
