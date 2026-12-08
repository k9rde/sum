package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.math.*
import com.example.ui.components.GlassCard
import com.example.ui.components.GlowingGradientButton
import com.example.ui.components.LiquidGlassSlider
import com.example.ui.theme.*
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun Graph3DPanel(
    glassOpacity: Float,
    angleUnit: String,
    onResult: (String, String, String) -> Unit
) {
    val palette = LocalGlassPalette.current
    var expr by remember { mutableStateOf("sin(x)*cos(y)") }
    var rangeVal by remember { mutableFloatStateOf(4f) }
    var yaw by remember { mutableFloatStateOf(0.65f) }
    var pitch by remember { mutableFloatStateOf(0.55f) }
    var zoom by remember { mutableFloatStateOf(1.0f) }

    val grid = remember(expr, rangeVal, angleUnit) {
        Graph3DEngine.sampleSurface(
            expr = expr,
            xMin = -rangeVal.toDouble(),
            xMax = rangeVal.toDouble(),
            yMin = -rangeVal.toDouble(),
            yMax = rangeVal.toDouble(),
            gridN = 18,
            angleUnit = if (angleUnit == "GRAD") "GRAD" else "RAD"
        )
    }

    GlassCard(modifier = Modifier.fillMaxWidth(), opacity = glassOpacity) {
        Text("الراسم الثلاثي الأبعاد z = f(x, y)", color = palette.primaryAccent, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Text("اسحب الشاشة لتدوير السطح 360° بمعدل 120Hz", color = TextSecondary, style = MaterialTheme.typography.bodySmall)
        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf(
                "sin(x)*cos(y)",
                "sin(sqrt(x^2+y^2))",
                "(x^2 - y^2)/4",
                "cos(x)+sin(y)",
                "exp(-(x^2+y^2)/4)*2"
            ).forEach { p ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color.White.copy(alpha = 0.06f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                    modifier = Modifier.clickable { expr = p }
                ) {
                    Text(p, color = KeyTealText, fontFamily = MonoFontFamily, fontSize = 11.sp, modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp))
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            GlassInputField(expr, { expr = it }, "z = f(x, y)", Modifier.fillMaxWidth())
        }

        Spacer(modifier = Modifier.height(10.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(265.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(palette.canvasStart.copy(alpha = 0.85f))
                .border(1.dp, palette.primaryAccent.copy(alpha = 0.4f), RoundedCornerShape(20.dp))
                .pointerInput(Unit) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        yaw += dragAmount.x * 0.008f
                        pitch = (pitch + dragAmount.y * 0.008f).coerceIn(-1.4f, 1.4f)
                    }
                }
        ) {
            if (grid == null) {
                Text("تعذر تقييم الدالة 3D", color = KeyDangerText, modifier = Modifier.align(Alignment.Center))
            } else {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val cx = size.width * 0.5f
                    val cy = size.height * 0.54f
                    val scale = (minOf(size.width, size.height) * 0.36f) * zoom

                    val cosY = cos(yaw); val sinY = sin(yaw)
                    val cosP = cos(pitch); val sinP = sin(pitch)

                    val zSpan = (grid.zMax - grid.zMin).coerceAtLeast(1e-6)
                    val proj = Array(grid.rows) { Array(grid.cols) { Offset.Zero } }
                    val normZ = Array(grid.rows) { FloatArray(grid.cols) }

                    for (i in 0 until grid.rows) {
                        val nx = (i.toFloat() / (grid.rows - 1)) * 2f - 1f
                        for (j in 0 until grid.cols) {
                            val ny = (j.toFloat() / (grid.cols - 1)) * 2f - 1f
                            val zRaw = grid.zValues[i][j]
                            val nzNorm = ((zRaw - grid.zMin) / zSpan).toFloat().coerceIn(0f, 1f)
                            val nz = nzNorm * 1.1f - 0.55f

                            // Rotate around Y/Z then X
                            val rx = nx * cosY - ny * sinY
                            val ry = nx * sinY + ny * cosY
                            val rz = nz

                            val sx = rx
                            val sy = ry * sinP - rz * cosP
                            proj[i][j] = Offset(cx + sx * scale, cy + sy * scale)
                            normZ[i][j] = nzNorm
                        }
                    }

                    val lowColor = Color(0xFF0EA5E9)
                    val midColor = palette.secondaryAccent
                    val highColor = Color(0xFFFBBF24)

                    for (i in 0 until grid.rows) {
                        for (j in 0 until grid.cols) {
                            val h = normZ[i][j]
                            val c = if (h < 0.5f) lerp(lowColor, midColor, h * 2f) else lerp(midColor, highColor, (h - 0.5f) * 2f)
                            val p = proj[i][j]
                            if (i + 1 < grid.rows) {
                                drawLine(c.copy(alpha = 0.85f), p, proj[i + 1][j], strokeWidth = 2.2f, cap = StrokeCap.Round)
                            }
                            if (j + 1 < grid.cols) {
                                drawLine(c.copy(alpha = 0.85f), p, proj[i][j + 1], strokeWidth = 2.2f, cap = StrokeCap.Round)
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("التكبير (Zoom)", color = TextSecondary, style = MaterialTheme.typography.labelSmall)
            Text("النطاق [-${rangeVal.roundToInt()}..${rangeVal.roundToInt()}]", color = palette.primaryAccent, fontFamily = MonoFontFamily, fontSize = 11.sp)
        }
        LiquidGlassSlider(value = zoom, onValueChange = { zoom = it }, valueRange = 0.5f..1.8f)

        Spacer(modifier = Modifier.height(6.dp))
        GlowingGradientButton(
            text = "حفظ معادلة السطح 3D",
            icon = Icons.Filled.ViewInAr,
            modifier = Modifier.fillMaxWidth(),
            onClick = {
                val zBounds = grid?.let {
                    "z∈[${ScientificMathEngine.formatResult(it.zMin, 2)}..${ScientificMathEngine.formatResult(it.zMax, 2)}]"
                } ?: "-"
                onResult("3D: z = $expr", zBounds, "رسم 3D")
            }
        )
    }
}

@Composable
fun Vectors3DPanel(
    glassOpacity: Float,
    decimalPlaces: Int,
    onResult: (String, String, String) -> Unit
) {
    val palette = LocalGlassPalette.current
    var ux by remember { mutableStateOf("3") }
    var uy by remember { mutableStateOf("4") }
    var uz by remember { mutableStateOf("0") }
    var vx by remember { mutableStateOf("1") }
    var vy by remember { mutableStateOf("2") }
    var vz by remember { mutableStateOf("2") }

    val u = Vec3(ux.toDoubleOrNull() ?: 0.0, uy.toDoubleOrNull() ?: 0.0, uz.toDoubleOrNull() ?: 0.0)
    val v = Vec3(vx.toDoubleOrNull() ?: 0.0, vy.toDoubleOrNull() ?: 0.0, vz.toDoubleOrNull() ?: 0.0)
    val analysis = remember(u, v) { Vector3DEngine.analyze(u, v) }

    GlassCard(modifier = Modifier.fillMaxWidth(), opacity = glassOpacity) {
        Text("متجهات الفضاء الثلاثي (3D Vectors)", color = palette.primaryAccent, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(10.dp))

        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Text("المتجه u = (x, y, z)", color = palette.primaryAccent, style = MaterialTheme.typography.labelMedium)
            Spacer(modifier = Modifier.height(4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                GlassInputField(ux, { ux = it }, "ux", Modifier.weight(1f), KeyboardType.Decimal)
                GlassInputField(uy, { uy = it }, "uy", Modifier.weight(1f), KeyboardType.Decimal)
                GlassInputField(uz, { uz = it }, "uz", Modifier.weight(1f), KeyboardType.Decimal)
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text("المتجه v = (x, y, z)", color = palette.secondaryAccent, style = MaterialTheme.typography.labelMedium)
            Spacer(modifier = Modifier.height(4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                GlassInputField(vx, { vx = it }, "vx", Modifier.weight(1f), KeyboardType.Decimal)
                GlassInputField(vy, { vy = it }, "vy", Modifier.weight(1f), KeyboardType.Decimal)
                GlassInputField(vz, { vz = it }, "vz", Modifier.weight(1f), KeyboardType.Decimal)
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(Color.White.copy(alpha = 0.05f))
                .border(1.dp, palette.primaryAccent.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            VecStatRow("|u| الطول", ScientificMathEngine.formatResult(analysis.magU, decimalPlaces), palette.primaryAccent)
            VecStatRow("|v| الطول", ScientificMathEngine.formatResult(analysis.magV, decimalPlaces), palette.secondaryAccent)
            VecStatRow("u · v (الضرب النقطي)", ScientificMathEngine.formatResult(analysis.dot, decimalPlaces), Color(0xFFFBBF24))
            VecStatRow("u × v (الاتجاهي)", analysis.cross.format(decimalPlaces), KeyTealText)
            VecStatRow("الزاوية θ", "${ScientificMathEngine.formatResult(analysis.angleDeg, decimalPlaces)}°", TextPrimary)
            VecStatRow("u + v", analysis.sum.format(decimalPlaces), TextSecondary)
            VecStatRow("إسقاط u على v", analysis.vectorProjUOnV.format(decimalPlaces), TextSecondary)
            VecStatRow("متجه الوحدة û", analysis.unitU.format(3), TextSecondary)
        }

        Spacer(modifier = Modifier.height(10.dp))
        GlowingGradientButton(
            text = "حفظ نتائج المتجهات في السجل",
            icon = Icons.Filled.NorthEast,
            modifier = Modifier.fillMaxWidth(),
            onClick = {
                onResult(
                    "u=${u.format(2)}, v=${v.format(2)}",
                    "u·v=${ScientificMathEngine.formatResult(analysis.dot, 3)} | u×v=${analysis.cross.format(2)}",
                    "المتجهات 3D"
                )
            }
        )
    }
}

@Composable
private fun VecStatRow(label: String, value: String, color: Color) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = color, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Text(value, color = TextPrimary, fontFamily = MonoFontFamily, fontSize = 12.5.sp)
        }
    }
}

@Composable
fun OdeSolverPanel(
    glassOpacity: Float,
    angleUnit: String,
    decimalPlaces: Int,
    onResult: (String, String, String) -> Unit
) {
    val palette = LocalGlassPalette.current
    var order by remember { mutableIntStateOf(1) }
    var expr by remember { mutableStateOf("y") }
    var x0Str by remember { mutableStateOf("0") }
    var y0Str by remember { mutableStateOf("1") }
    var dy0Str by remember { mutableStateOf("0") }
    var xEndStr by remember { mutableStateOf("1") }
    var stepsStr by remember { mutableStateOf("20") }
    var points by remember { mutableStateOf<List<OdePoint>?>(null) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    GlassCard(modifier = Modifier.fillMaxWidth(), opacity = glassOpacity) {
        SegmentPillRow(
            items = listOf("1" to "رتبة أولى y' = f(x,y)", "2" to "رتبة ثانية y'' = f(x,y,z)"),
            selectedKey = order.toString(),
            onSelect = {
                order = it.toInt()
                expr = if (order == 1) "y" else "-y"
                points = null
                errorMsg = null
            }
        )
        Spacer(modifier = Modifier.height(10.dp))

        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            GlassInputField(
                value = expr,
                onValueChange = { expr = it },
                label = if (order == 1) "y' = f(x, y)" else "y'' = f(x, y, z) حيث z = y'",
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GlassInputField(x0Str, { x0Str = it }, "x₀", Modifier.weight(1f), KeyboardType.Decimal)
                GlassInputField(y0Str, { y0Str = it }, "y₀", Modifier.weight(1f), KeyboardType.Decimal)
                if (order == 2) {
                    GlassInputField(dy0Str, { dy0Str = it }, "y'₀", Modifier.weight(1f), KeyboardType.Decimal)
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GlassInputField(xEndStr, { xEndStr = it }, "x النهاية", Modifier.weight(1f), KeyboardType.Decimal)
                GlassInputField(stepsStr, { stepsStr = it }, "الخطوات n", Modifier.weight(1f), KeyboardType.Number)
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        GlowingGradientButton(
            text = "حل المعادلة التفاضلية (RK4)",
            icon = Icons.Filled.Timeline,
            modifier = Modifier.fillMaxWidth(),
            onClick = {
                val x0 = x0Str.toDoubleOrNull()
                val y0 = y0Str.toDoubleOrNull()
                val dy0 = dy0Str.toDoubleOrNull() ?: 0.0
                val xEnd = xEndStr.toDoubleOrNull()
                val n = stepsStr.toIntOrNull()?.coerceIn(4, 500)
                if (x0 == null || y0 == null || xEnd == null || n == null || xEnd == x0) {
                    errorMsg = "تأكد من صحة القيم الابتدائية والنهائية"
                    return@GlowingGradientButton
                }
                val unit = if (angleUnit == "GRAD") "GRAD" else "RAD"
                val solved = if (order == 1) {
                    OdeSolverEngine.solveFirstOrder(expr, x0, y0, xEnd, n, unit)
                } else {
                    OdeSolverEngine.solveSecondOrder(expr, x0, y0, dy0, xEnd, n, unit)
                }
                if (solved == null) {
                    errorMsg = "تعذر حل المعادلة في هذه الفترة"
                } else {
                    errorMsg = null
                    points = solved
                    val last = solved.last()
                    onResult(
                        "ODE(RK4): $expr [$x0..$xEnd]",
                        "y(${ScientificMathEngine.formatResult(last.x, 3)}) = ${ScientificMathEngine.formatResult(last.y, decimalPlaces)}",
                        "معادلات تفاضلية"
                    )
                }
            }
        )

        errorMsg?.let {
            Spacer(modifier = Modifier.height(8.dp))
            Text(it, color = KeyDangerText, style = MaterialTheme.typography.bodySmall)
        }

        points?.let { pts ->
            Spacer(modifier = Modifier.height(12.dp))
            val last = pts.last()
            Text(
                text = "y(${ScientificMathEngine.formatResult(last.x, 4)}) = ${ScientificMathEngine.formatResult(last.y, decimalPlaces)}",
                color = palette.secondaryAccent,
                fontFamily = MonoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp
            )
            Spacer(modifier = Modifier.height(8.dp))
            // RK4 Curve Canvas
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(145.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(palette.canvasStart.copy(alpha = 0.85f))
                    .border(1.dp, palette.primaryAccent.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
            ) {
                val minX = pts.minOf { it.x }
                val maxX = pts.maxOf { it.x }.coerceAtLeast(minX + 1e-6)
                val minY = pts.minOf { it.y }
                val maxY = pts.maxOf { it.y }.let { if (it - minY < 1e-6) minY + 1.0 else it }
                val pad = 18f
                val w = size.width - 2 * pad
                val h = size.height - 2 * pad

                val path = Path()
                pts.forEachIndexed { idx, p ->
                    val px = pad + ((p.x - minX) / (maxX - minX)).toFloat() * w
                    val py = pad + h - ((p.y - minY) / (maxY - minY)).toFloat() * h
                    if (idx == 0) path.moveTo(px, py) else path.lineTo(px, py)
                }
                drawPath(path, palette.primaryAccent, style = Stroke(width = 3.5f, cap = StrokeCap.Round))
            }

            Spacer(modifier = Modifier.height(8.dp))
            val stride = (pts.size / 6).coerceAtLeast(1)
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.White.copy(alpha = 0.04f))
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    pts.filterIndexed { i, _ -> i % stride == 0 || i == pts.lastIndex }.forEach { pt ->
                        Text(
                            text = "x = ${ScientificMathEngine.formatResult(pt.x, 3)}   →   y = ${ScientificMathEngine.formatResult(pt.y, decimalPlaces)}",
                            color = TextSecondary,
                            fontFamily = MonoFontFamily,
                            fontSize = 11.5.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun FormulasPanel(
    glassOpacity: Float,
    decimalPlaces: Int,
    onResult: (String, String, String) -> Unit
) {
    val palette = LocalGlassPalette.current
    var selectedCategory by remember { mutableStateOf("الكل") }
    var searchQuery by remember { mutableStateOf("") }
    var activeFormula by remember { mutableStateOf(FormulaLibrary.formulas.first()) }
    var targetKey by remember(activeFormula.id) { mutableStateOf(activeFormula.variables.first().key) }
    val fieldValues = remember(activeFormula.id) {
        mutableStateMapOf<String, String>().apply {
            activeFormula.variables.forEach { put(it.key, it.defaultVal.toString()) }
        }
    }
    var solvedOutput by remember(activeFormula.id) { mutableStateOf<String?>(null) }

    val filtered = remember(selectedCategory, searchQuery) {
        FormulaLibrary.formulas.filter { f ->
            (selectedCategory == "الكل" || f.categoryAr == selectedCategory) &&
                (searchQuery.isBlank() || f.titleAr.contains(searchQuery, ignoreCase = true) || f.equationText.contains(searchQuery, ignoreCase = true))
        }
    }

    GlassCard(modifier = Modifier.fillMaxWidth(), opacity = glassOpacity) {
        Text("مكتبة القوانين التفاعلية (${FormulaLibrary.formulas.size} قانوناً)", color = palette.primaryAccent, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(8.dp))

        GlassInputField(searchQuery, { searchQuery = it }, "ابحث عن قانون (أوم، الغاز، نيوتن، الطاقة...)", Modifier.fillMaxWidth())
        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            FormulaLibrary.categories.forEach { cat ->
                val sel = selectedCategory == cat
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (sel) palette.primaryAccent.copy(alpha = 0.25f) else Color.White.copy(alpha = 0.05f),
                    border = BorderStroke(1.dp, if (sel) palette.primaryAccent else Color.White.copy(alpha = 0.14f)),
                    modifier = Modifier.clickable { selectedCategory = cat }
                ) {
                    Text(cat, color = if (sel) palette.primaryAccent else TextPrimary, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            filtered.forEach { f ->
                val sel = f.id == activeFormula.id
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (sel) palette.secondaryAccent.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.05f),
                    border = BorderStroke(1.dp, if (sel) palette.secondaryAccent else Color.White.copy(alpha = 0.12f)),
                    modifier = Modifier.clickable { activeFormula = f }
                ) {
                    Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)) {
                        Text(f.titleAr, color = if (sel) palette.secondaryAccent else TextPrimary, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        Text(f.equationText, color = TextSecondary, fontFamily = MonoFontFamily, fontSize = 10.sp)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(Color.White.copy(alpha = 0.04f))
                .border(1.dp, palette.primaryAccent.copy(alpha = 0.3f), RoundedCornerShape(16.dp))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(activeFormula.titleAr, color = TextPrimary, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text(activeFormula.equationText, color = palette.primaryAccent, fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold)
            }
            Text("اختر المتغير المجهول بالضغط على (? مطلوب):", color = TextSecondary, style = MaterialTheme.typography.labelSmall)

            activeFormula.variables.forEach { v ->
                val isUnknown = v.key == targetKey
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (isUnknown) palette.secondaryAccent.copy(alpha = 0.28f) else Color.White.copy(alpha = 0.06f),
                        border = BorderStroke(1.dp, if (isUnknown) palette.secondaryAccent else Color.White.copy(alpha = 0.15f)),
                        modifier = Modifier.clickable { targetKey = v.key }
                    ) {
                        Text(
                            text = if (isUnknown) "? مطلوب" else "تعيين ?",
                            color = if (isUnknown) palette.secondaryAccent else TextSecondary,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp)
                        )
                    }
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        GlassInputField(
                            value = if (isUnknown) "?" else (fieldValues[v.key] ?: ""),
                            onValueChange = { if (!isUnknown) fieldValues[v.key] = it },
                            label = "${v.labelAr} (${v.unit})",
                            keyboardType = KeyboardType.Decimal,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            GlowingGradientButton(
                text = "احسب المجهول ($targetKey)",
                icon = Icons.Filled.AutoAwesome,
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    val known = mutableMapOf<String, Double>()
                    for (v in activeFormula.variables) {
                        if (v.key != targetKey) {
                            val d = fieldValues[v.key]?.toDoubleOrNull()
                            if (d == null) {
                                solvedOutput = "أدخل قيمة صحيحة للمتغير ${v.labelAr}"
                                return@GlowingGradientButton
                            }
                            known[v.key] = d
                        }
                    }
                    val solved = activeFormula.solveFor(targetKey, known)
                    if (solved == null || solved.isNaN() || solved.isInfinite()) {
                        solvedOutput = "تعذر إيجاد حل رقمي لهذه المعطيات"
                    } else {
                        val unit = activeFormula.variables.firstOrNull { it.key == targetKey }?.unit.orEmpty()
                        val formatted = ScientificMathEngine.formatResult(solved, decimalPlaces)
                        solvedOutput = "$targetKey = $formatted $unit"
                        fieldValues[targetKey] = formatted
                        onResult(activeFormula.titleAr, "$targetKey = $formatted $unit", "القوانين")
                    }
                }
            )

            solvedOutput?.let {
                Text(it, color = palette.primaryAccent, fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            }
        }
    }
}
