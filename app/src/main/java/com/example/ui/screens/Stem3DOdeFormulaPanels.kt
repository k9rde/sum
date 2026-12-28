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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sqrt

private data class QuadFace(
    val p0: Offset,
    val p1: Offset,
    val p2: Offset,
    val p3: Offset,
    val depth: Float,
    val color: Color,
    val edgeColor: Color
)

@Composable
fun Graph3DPanel(
    glassOpacity: Float,
    angleUnit: String,
    onResult: (String, String, String) -> Unit
) {
    val palette = LocalGlassPalette.current
    var expr by remember { mutableStateOf("sin(x)*cos(y)") }
    var rangeVal by remember { mutableFloatStateOf(4f) }
    var zoom by remember { mutableFloatStateOf(1.0f) }
    var shadedMode by remember { mutableStateOf(true) }
    var isInteracting by remember { mutableStateOf(false) }

    val defaultOrientation = remember {
        (Quaternion.fromAxisAngle(1f, 0f, 0f, -1.0f) * Quaternion.fromAxisAngle(0f, 0f, 1f, 0.65f)).normalized()
    }
    var orientation by remember { mutableStateOf(defaultOrientation) }

    // Adaptive LOD: lower density while actively dragging/zooming for locked 120Hz mobile smoothness
    val lodGridN = if (isInteracting) 14 else 20

    // Debounced background sampling with LRU cache lookup
    val grid by produceState<SurfaceGrid?>(
        initialValue = null,
        key1 = expr,
        key2 = rangeVal,
        key3 = "$angleUnit|$lodGridN"
    ) {
        if (!isInteracting) delay(160L)
        value = withContext(Dispatchers.Default) {
            Graph3DEngine.sampleSurface(
                expr = expr,
                xMin = -rangeVal.toDouble(),
                xMax = rangeVal.toDouble(),
                yMin = -rangeVal.toDouble(),
                yMax = rangeVal.toDouble(),
                gridN = lodGridN,
                angleUnit = if (angleUnit == "GRAD") "GRAD" else "RAD"
            )
        }
    }

    GlassCard(modifier = Modifier.fillMaxWidth(), opacity = glassOpacity) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "الراسم الثلاثي الأبعاد z = f(x, y)",
                    color = palette.primaryAccent,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    "تدوير Quaternion 360° • إضاءة ACES • LOD تلقائي",
                    color = TextSecondary,
                    style = MaterialTheme.typography.bodySmall
                )
            }
            IconButton(
                onClick = {
                    orientation = defaultOrientation
                    zoom = 1.0f
                },
                modifier = Modifier.semantics { contentDescription = "إعادة ضبط زاوية العرض 3D" }
            ) {
                Icon(
                    imageVector = Icons.Filled.Refresh,
                    contentDescription = "إعادة ضبط المنظور",
                    tint = palette.primaryAccent
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (shadedMode) palette.primaryAccent.copy(alpha = 0.25f) else Color.White.copy(alpha = 0.06f),
                border = BorderStroke(1.dp, if (shadedMode) palette.primaryAccent else Color.White.copy(alpha = 0.14f)),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clickable { shadedMode = true }
            ) {
                Text(
                    "مضاء PBR",
                    color = if (shadedMode) palette.primaryAccent else TextPrimary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (!shadedMode) palette.secondaryAccent.copy(alpha = 0.25f) else Color.White.copy(alpha = 0.06f),
                border = BorderStroke(1.dp, if (!shadedMode) palette.secondaryAccent else Color.White.copy(alpha = 0.14f)),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clickable { shadedMode = false }
            ) {
                Text(
                    "شبكة 3D",
                    color = if (!shadedMode) palette.secondaryAccent else TextPrimary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
            Spacer(modifier = Modifier.width(4.dp))
            listOf(
                "sin(x)*cos(y)",
                "sin(sqrt(x^2+y^2))",
                "(x^2 - y^2)/4",
                "cos(x)+sin(y)",
                "exp(-(x^2+y^2)/4)*2"
            ).forEach { p ->
                val sel = expr == p
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (sel) palette.secondaryAccent.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.06f),
                    border = BorderStroke(1.dp, if (sel) palette.secondaryAccent.copy(alpha = 0.6f) else Color.White.copy(alpha = 0.14f)),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clickable { expr = p }
                ) {
                    Text(
                        p,
                        color = KeyTealText,
                        fontFamily = MonoFontFamily,
                        fontSize = 11.sp,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            GlassInputField(expr, { expr = it }, "z = f(x, y)", Modifier.fillMaxWidth())
        }

        Spacer(modifier = Modifier.height(10.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(270.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(palette.canvasStart.copy(alpha = 0.90f))
                .border(1.dp, palette.primaryAccent.copy(alpha = 0.4f), RoundedCornerShape(20.dp))
                .pointerInput(Unit) {
                    detectDragGestures(
                        onDragStart = { isInteracting = true },
                        onDragEnd = { isInteracting = false },
                        onDragCancel = { isInteracting = false }
                    ) { change, dragAmount ->
                        change.consume()
                        val rotY = Quaternion.fromAxisAngle(0f, 1f, 0f, dragAmount.x * 0.0085f)
                        val rotX = Quaternion.fromAxisAngle(1f, 0f, 0f, -dragAmount.y * 0.0085f)
                        orientation = (rotX * rotY * orientation).normalized()
                    }
                }
        ) {
            val activeGrid = grid
            if (activeGrid == null) {
                if (expr.isBlank()) {
                    Text("أدخل دالة z = f(x, y) للرسم", color = TextSecondary, modifier = Modifier.align(Alignment.Center))
                } else {
                    Text("تعذر تقييم الدالة 3D", color = KeyDangerText, modifier = Modifier.align(Alignment.Center))
                }
            } else {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    val cx = w * 0.5f
                    val cy = h * 0.52f
                    val scale = (minOf(w, h) * 0.36f) * zoom
                    val rows = activeGrid.rows
                    val cols = activeGrid.cols
                    val zSpan = (activeGrid.zMax - activeGrid.zMin).coerceAtLeast(1e-6)

                    // Pre-allocate rotated/projected vertices for zero per-quad trig
                    val rotX = Array(rows) { FloatArray(cols) }
                    val rotY = Array(rows) { FloatArray(cols) }
                    val rotZ = Array(rows) { FloatArray(cols) }
                    val proj = Array(rows) { Array(cols) { Offset.Zero } }
                    val normZ = Array(rows) { FloatArray(cols) }

                    val cameraDist = 4.2f
                    for (i in 0 until rows) {
                        val nx = (i.toFloat() / (rows - 1)) * 2f - 1f
                        for (j in 0 until cols) {
                            val ny = (j.toFloat() / (cols - 1)) * 2f - 1f
                            val zRaw = activeGrid.zValues[i][j]
                            val nzNorm = ((zRaw - activeGrid.zMin) / zSpan).toFloat().coerceIn(0f, 1f)
                            val nz = nzNorm * 1.15f - 0.575f

                            val (rx, ry, rz) = orientation.rotate(nx, ny, nz)
                            rotX[i][j] = rx
                            rotY[i][j] = ry
                            rotZ[i][j] = rz
                            normZ[i][j] = nzNorm

                            // Mild perspective projection for crisp depth cues
                            val persp = cameraDist / (cameraDist - rz * 0.85f).coerceAtLeast(1.2f)
                            proj[i][j] = Offset(cx + rx * scale * persp, cy - ry * scale * persp)
                        }
                    }

                    val lowColor = Color(0xFF0284C7)
                    val midColor = palette.secondaryAccent
                    val highColor = Color(0xFFFBBF24)
                    val cullMargin = 24f

                    if (!shadedMode) {
                        for (i in 0 until rows) {
                            for (j in 0 until cols) {
                                val hn = normZ[i][j]
                                val baseC = if (hn < 0.5f) lerp(lowColor, midColor, hn * 2f)
                                else lerp(midColor, highColor, (hn - 0.5f) * 2f)
                                val p = proj[i][j]
                                if (i + 1 < rows) {
                                    val p2 = proj[i + 1][j]
                                    // Frustum cull segment
                                    val inX = max(p.x, p2.x) >= -cullMargin && min(p.x, p2.x) <= w + cullMargin
                                    val inY = max(p.y, p2.y) >= -cullMargin && min(p.y, p2.y) <= h + cullMargin
                                    if (inX && inY) {
                                        drawLine(baseC.copy(alpha = 0.88f), p, p2, strokeWidth = 2.1f, cap = StrokeCap.Round)
                                    }
                                }
                                if (j + 1 < cols) {
                                    val p2 = proj[i][j + 1]
                                    val inX = max(p.x, p2.x) >= -cullMargin && min(p.x, p2.x) <= w + cullMargin
                                    val inY = max(p.y, p2.y) >= -cullMargin && min(p.y, p2.y) <= h + cullMargin
                                    if (inX && inY) {
                                        drawLine(baseC.copy(alpha = 0.88f), p, p2, strokeWidth = 2.1f, cap = StrokeCap.Round)
                                    }
                                }
                            }
                        }
                    } else {
                        // Light direction & half-vector for PBR-inspired Blinn-Phong + AO + Emission + ACES
                        val lx = -0.45f; val ly = 0.62f; val lz = 0.64f
                        val hx = -0.25f; val hy = 0.34f; val hz = 0.90f
                        val faces = ArrayList<QuadFace>((rows - 1) * (cols - 1))

                        for (i in 0 until rows - 1) {
                            for (j in 0 until cols - 1) {
                                val p0 = proj[i][j]
                                val p1 = proj[i + 1][j]
                                val p2 = proj[i + 1][j + 1]
                                val p3 = proj[i][j + 1]

                                // Frustum Culling: skip quads completely outside viewport bounds
                                val minPx = min(min(p0.x, p1.x), min(p2.x, p3.x))
                                val maxPx = max(max(p0.x, p1.x), max(p2.x, p3.x))
                                val minPy = min(min(p0.y, p1.y), min(p2.y, p3.y))
                                val maxPy = max(max(p0.y, p1.y), max(p2.y, p3.y))
                                if (maxPx < -cullMargin || minPx > w + cullMargin || maxPy < -cullMargin || minPy > h + cullMargin) {
                                    continue
                                }

                                // Compute surface normal from cross product of quad diagonals
                                val ux = rotX[i + 1][j + 1] - rotX[i][j]
                                val uy = rotY[i + 1][j + 1] - rotY[i][j]
                                val uz = rotZ[i + 1][j + 1] - rotZ[i][j]
                                val vx = rotX[i][j + 1] - rotX[i + 1][j]
                                val vy = rotY[i][j + 1] - rotY[i + 1][j]
                                val vz = rotZ[i][j + 1] - rotZ[i + 1][j]

                                var nx = uy * vz - uz * vy
                                var ny = uz * vx - ux * vz
                                var nz = ux * vy - uy * vx
                                val nLen = sqrt(nx * nx + ny * ny + nz * nz).coerceAtLeast(1e-5f)
                                nx /= nLen; ny /= nLen; nz /= nLen
                                // Two-sided normal so undersides remain lit cleanly
                                if (nz < 0f) { nx = -nx; ny = -ny; nz = -nz }

                                val avgH = (normZ[i][j] + normZ[i + 1][j] + normZ[i + 1][j + 1] + normZ[i][j + 1]) * 0.25f
                                val baseC = if (avgH < 0.5f) lerp(lowColor, midColor, avgH * 2f)
                                else lerp(midColor, highColor, (avgH - 0.5f) * 2f)

                                // Diffuse + Blinn-Phong metallic/gloss specular
                                val ndotl = (nx * lx + ny * ly + nz * lz).coerceAtLeast(0f)
                                val ndoth = (nx * hx + ny * hy + nz * hz).coerceAtLeast(0f)
                                val specular = ndoth.pow(18f) * 0.52f

                                // Height & slope-based crevice Ambient Occlusion
                                val ao = (0.45f + 0.42f * avgH + 0.13f * abs(nz)).coerceIn(0.38f, 1.0f)

                                // Subtle emissive glow on upper surface peaks
                                val emission = ((avgH - 0.72f) / 0.28f).coerceIn(0f, 1f) * 0.34f

                                val lightMix = (0.28f + 0.92f * ndotl) * ao + emission
                                val rLin = baseC.red * lightMix + specular
                                val gLin = baseC.green * lightMix + specular
                                val bLin = baseC.blue * lightMix + specular

                                val finalColor = Color(
                                    red = acesToneMapChannel(rLin),
                                    green = acesToneMapChannel(gLin),
                                    blue = acesToneMapChannel(bLin),
                                    alpha = 0.94f
                                )
                                val avgDepth = (rotZ[i][j] + rotZ[i + 1][j] + rotZ[i + 1][j + 1] + rotZ[i][j + 1]) * 0.25f
                                faces.add(
                                    QuadFace(
                                        p0 = p0,
                                        p1 = p1,
                                        p2 = p2,
                                        p3 = p3,
                                        depth = avgDepth,
                                        color = finalColor,
                                        edgeColor = Color.White.copy(alpha = 0.10f)
                                    )
                                )
                            }
                        }

                        // Painter's depth sort (back-to-front)
                        faces.sortBy { it.depth }
                        val quadPath = Path()
                        for (face in faces) {
                            quadPath.reset()
                            quadPath.moveTo(face.p0.x, face.p0.y)
                            quadPath.lineTo(face.p1.x, face.p1.y)
                            quadPath.lineTo(face.p2.x, face.p2.y)
                            quadPath.lineTo(face.p3.x, face.p3.y)
                            quadPath.close()
                            drawPath(quadPath, face.color)
                            drawPath(quadPath, face.edgeColor, style = Stroke(width = 0.8f))
                        }
                    }
                }
            }

            // Tiny LOD indicator badge in top corner
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = Color.Black.copy(alpha = 0.45f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp)
            ) {
                Text(
                    text = "${lodGridN}×${lodGridN} • ACES",
                    color = palette.primaryAccent,
                    fontFamily = MonoFontFamily,
                    fontSize = 9.5.sp,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("التكبير (Zoom)", color = TextSecondary, style = MaterialTheme.typography.labelSmall)
            Text("النطاق [-${rangeVal.roundToInt()}..${rangeVal.roundToInt()}]", color = palette.primaryAccent, fontFamily = MonoFontFamily, fontSize = 11.sp)
        }
        LiquidGlassSlider(
            value = zoom,
            onValueChange = {
                isInteracting = true
                zoom = it
            },
            onValueChangeFinished = { isInteracting = false },
            valueRange = 0.55f..2.2f
        )

        Spacer(modifier = Modifier.height(4.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("نطاق الرسم (x, y)", color = TextSecondary, style = MaterialTheme.typography.labelSmall)
            Text("±${rangeVal.roundToInt()}", color = palette.secondaryAccent, fontFamily = MonoFontFamily, fontSize = 11.sp)
        }
        LiquidGlassSlider(
            value = rangeVal,
            onValueChange = { rangeVal = it },
            valueRange = 2f..10f,
            steps = 7
        )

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
        val liveOdeValidationError = remember(expr, x0Str, y0Str, dy0Str, xEndStr, stepsStr, order) {
            when {
                expr.isBlank() -> "أدخل معادلة التفاضل أولاً"
                x0Str.toDoubleOrNull() == null -> "قيمة x₀ غير صالحة"
                y0Str.toDoubleOrNull() == null -> "قيمة y₀ غير صالحة"
                order == 2 && dy0Str.toDoubleOrNull() == null -> "قيمة y'₀ غير صالحة"
                xEndStr.toDoubleOrNull() == null -> "قيمة x النهاية غير صالحة"
                xEndStr.toDoubleOrNull() == x0Str.toDoubleOrNull() -> "يجب أن تختلف x النهاية عن x₀"
                stepsStr.toIntOrNull()?.let { it < 4 || it > 500 } != false -> "عدد الخطوات يجب أن يكون بين 4 و 500"
                else -> null
            }
        }
        liveOdeValidationError?.let { hint ->
            Text(hint, color = KeyDangerText.copy(alpha = 0.9f), style = MaterialTheme.typography.labelSmall)
            Spacer(modifier = Modifier.height(6.dp))
        }
        GlowingGradientButton(
            text = "حل المعادلة التفاضلية (RK4)",
            icon = Icons.Filled.Timeline,
            enabled = liveOdeValidationError == null,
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

    var debouncedQuery by remember { mutableStateOf("") }
    LaunchedEffect(searchQuery) {
        delay(140L)
        debouncedQuery = searchQuery
    }

    val filtered = remember(selectedCategory, debouncedQuery) {
        FormulaLibrary.formulas.filter { f ->
            (selectedCategory == "الكل" || f.categoryAr == selectedCategory) &&
                (debouncedQuery.isBlank() || f.titleAr.contains(debouncedQuery, ignoreCase = true) || f.equationText.contains(debouncedQuery, ignoreCase = true))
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
        if (filtered.isEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color.White.copy(alpha = 0.04f))
                    .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(14.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.SearchOff, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(20.dp))
                    Text("لا يوجد قانون مطابق للبحث", color = TextSecondary, style = MaterialTheme.typography.bodySmall)
                }
                TextButton(onClick = { searchQuery = ""; selectedCategory = "الكل" }) {
                    Text("عرض الكل", color = palette.primaryAccent, style = MaterialTheme.typography.labelMedium)
                }
            }
        } else {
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
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clickable { activeFormula = f }
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)) {
                            Text(f.titleAr, color = if (sel) palette.secondaryAccent else TextPrimary, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                            Text(f.equationText, color = TextSecondary, fontFamily = MonoFontFamily, fontSize = 10.sp)
                        }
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
