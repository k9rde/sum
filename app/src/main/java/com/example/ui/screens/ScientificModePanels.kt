package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.math.*
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassKeySurface
import com.example.ui.components.GlowingGradientButton
import com.example.ui.theme.*

@Composable
fun GlassInputField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    keyboardType: KeyboardType = KeyboardType.Text
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label, style = MaterialTheme.typography.labelMedium, maxLines = 1) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        shape = RoundedCornerShape(16.dp),
        textStyle = MaterialTheme.typography.bodyLarge.copy(
            fontFamily = MonoFontFamily,
            color = TextPrimary
        ),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = CyanAccent,
            unfocusedBorderColor = Color.White.copy(alpha = 0.16f),
            focusedLabelColor = CyanAccent,
            unfocusedLabelColor = TextSecondary,
            focusedContainerColor = Color.White.copy(alpha = 0.05f),
            unfocusedContainerColor = Color.White.copy(alpha = 0.03f),
            cursorColor = CyanAccent
        ),
        modifier = modifier
    )
}

@Composable
private fun SegmentPillRow(
    items: List<Pair<String, String>>,
    selectedKey: String,
    onSelect: (String) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(Color.White.copy(alpha = 0.05f))
            .border(1.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(18.dp))
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        items.forEach { (key, label) ->
            val selected = key == selectedKey
            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 40.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (selected) CyanAccent.copy(alpha = 0.22f) else Color.Transparent)
                    .border(
                        1.dp,
                        if (selected) CyanAccent.copy(alpha = 0.65f) else Color.Transparent,
                        RoundedCornerShape(14.dp)
                    )
                    .clickable { onSelect(key) }
                    .padding(horizontal = 6.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    color = if (selected) CyanAccent else TextSecondary,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
fun CalculusPanel(
    glassOpacity: Float,
    angleUnit: String,
    decimalPlaces: Int,
    onResult: (String, String, String) -> Unit
) {
    var subMode by remember { mutableStateOf("integral") } // integral, derivative, sum
    var funcStr by remember { mutableStateOf("x^2 + sin(x)") }
    var lowerA by remember { mutableStateOf("0") }
    var upperB by remember { mutableStateOf("3.14159") }
    var pointX by remember { mutableStateOf("1") }
    var sumStart by remember { mutableStateOf("1") }
    var sumEnd by remember { mutableStateOf("10") }

    GlassCard(modifier = Modifier.fillMaxWidth(), opacity = glassOpacity) {
        SegmentPillRow(
            items = listOf(
                "integral" to "التكامل ∫",
                "derivative" to "المشتقة d/dx",
                "sum" to "المجموع Σ"
            ),
            selectedKey = subMode,
            onSelect = { subMode = it }
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Quick preset function chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("x^2", "x^3 - 2*x", "sin(x)", "cos(x)", "exp(x)", "1/x").forEach { preset ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color.White.copy(alpha = 0.06f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                    modifier = Modifier.clickable { funcStr = preset }
                ) {
                    Text(
                        text = preset,
                        color = KeyTealText,
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            GlassInputField(
                value = funcStr,
                onValueChange = { funcStr = it },
                label = "f(x)",
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(10.dp))

            when (subMode) {
                "integral" -> {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        GlassInputField(
                            value = lowerA,
                            onValueChange = { lowerA = it },
                            label = "الحد السفلي a",
                            keyboardType = KeyboardType.Decimal,
                            modifier = Modifier.weight(1f)
                        )
                        GlassInputField(
                            value = upperB,
                            onValueChange = { upperB = it },
                            label = "الحد العلوي b",
                            keyboardType = KeyboardType.Decimal,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                "derivative" -> {
                    GlassInputField(
                        value = pointX,
                        onValueChange = { pointX = it },
                        label = "قيمة x",
                        keyboardType = KeyboardType.Decimal,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                else -> {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        GlassInputField(
                            value = sumStart,
                            onValueChange = { sumStart = it },
                            label = "البداية (n₁)",
                            keyboardType = KeyboardType.Number,
                            modifier = Modifier.weight(1f)
                        )
                        GlassInputField(
                            value = sumEnd,
                            onValueChange = { sumEnd = it },
                            label = "النهاية (n₂)",
                            keyboardType = KeyboardType.Number,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        GlowingGradientButton(
            text = when (subMode) {
                "integral" -> "احسب التكامل المحدود"
                "derivative" -> "احسب المشتقة العددية"
                else -> "احسب المجموع Σ"
            },
            icon = Icons.Filled.Functions,
            modifier = Modifier.fillMaxWidth(),
            onClick = {
                when (subMode) {
                    "integral" -> {
                        val a = lowerA.toDoubleOrNull() ?: 0.0
                        val b = upperB.toDoubleOrNull() ?: 1.0
                        val v = CalculusEngine.definiteIntegral(funcStr, a, b, 1000, angleUnit)
                        val res = ScientificMathEngine.formatResult(v, decimalPlaces)
                        onResult("∫($funcStr)dx [$a..$b]", res, "التكامل")
                    }
                    "derivative" -> {
                        val x = pointX.toDoubleOrNull() ?: 0.0
                        val v = CalculusEngine.numericalDerivative(funcStr, x, 1e-5, angleUnit)
                        val res = ScientificMathEngine.formatResult(v, decimalPlaces)
                        onResult("d/dx($funcStr) | x=$x", res, "التفاضل")
                    }
                    else -> {
                        val s = sumStart.toIntOrNull() ?: 1
                        val e = sumEnd.toIntOrNull() ?: 10
                        val v = CalculusEngine.summation(funcStr, s, e, angleUnit)
                        val res = ScientificMathEngine.formatResult(v, decimalPlaces)
                        onResult("Σ($funcStr) [$s..$e]", res, "المجموع")
                    }
                }
            }
        )
    }
}

@Composable
fun EquationsPanel(
    glassOpacity: Float,
    decimalPlaces: Int,
    onResult: (String, String, String) -> Unit
) {
    var eqType by remember { mutableStateOf("quad") } // quad, cubic, 2x2, 3x3
    // Quad & Cubic
    var a by remember { mutableStateOf("1") }
    var b by remember { mutableStateOf("-3") }
    var c by remember { mutableStateOf("2") }
    var d by remember { mutableStateOf("0") }

    // 2x2
    val sys2 = remember { mutableStateListOf("2", "1", "5", "1", "-1", "1") }
    // 3x3
    val sys3 = remember {
        mutableStateListOf(
            "2", "1", "-1", "8",
            "-3", "-1", "2", "-11",
            "-2", "1", "2", "-3"
        )
    }
    var solutions by remember { mutableStateOf<List<String>>(emptyList()) }

    GlassCard(modifier = Modifier.fillMaxWidth(), opacity = glassOpacity) {
        SegmentPillRow(
            items = listOf(
                "quad" to "تربيعية",
                "cubic" to "تكعيبية",
                "2x2" to "نظام 2×2",
                "3x3" to "نظام 3×3"
            ),
            selectedKey = eqType,
            onSelect = {
                eqType = it
                solutions = emptyList()
            }
        )

        Spacer(modifier = Modifier.height(14.dp))

        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            when (eqType) {
                "quad" -> {
                    Text(
                        text = "ax² + bx + c = 0",
                        color = TealAccent,
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        GlassInputField(a, { a = it }, "a", Modifier.weight(1f), KeyboardType.Decimal)
                        GlassInputField(b, { b = it }, "b", Modifier.weight(1f), KeyboardType.Decimal)
                        GlassInputField(c, { c = it }, "c", Modifier.weight(1f), KeyboardType.Decimal)
                    }
                }
                "cubic" -> {
                    Text(
                        text = "ax³ + bx² + cx + d = 0",
                        color = TealAccent,
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        GlassInputField(a, { a = it }, "a", Modifier.weight(1f), KeyboardType.Decimal)
                        GlassInputField(b, { b = it }, "b", Modifier.weight(1f), KeyboardType.Decimal)
                        GlassInputField(c, { c = it }, "c", Modifier.weight(1f), KeyboardType.Decimal)
                        GlassInputField(d, { d = it }, "d", Modifier.weight(1f), KeyboardType.Decimal)
                    }
                }
                "2x2" -> {
                    Text(
                        text = "a₁x + b₁y = c₁  |  a₂x + b₂y = c₂",
                        color = TealAccent,
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                    for (r in 0..1) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            GlassInputField(sys2[r * 3], { sys2[r * 3] = it }, "a${r + 1}", Modifier.weight(1f), KeyboardType.Decimal)
                            GlassInputField(sys2[r * 3 + 1], { sys2[r * 3 + 1] = it }, "b${r + 1}", Modifier.weight(1f), KeyboardType.Decimal)
                            GlassInputField(sys2[r * 3 + 2], { sys2[r * 3 + 2] = it }, "c${r + 1}", Modifier.weight(1f), KeyboardType.Decimal)
                        }
                        if (r == 0) Spacer(modifier = Modifier.height(8.dp))
                    }
                }
                "3x3" -> {
                    Text(
                        text = "ax + by + cz = d",
                        color = TealAccent,
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                    for (r in 0..2) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            GlassInputField(sys3[r * 4], { sys3[r * 4] = it }, "a${r + 1}", Modifier.weight(1f), KeyboardType.Decimal)
                            GlassInputField(sys3[r * 4 + 1], { sys3[r * 4 + 1] = it }, "b${r + 1}", Modifier.weight(1f), KeyboardType.Decimal)
                            GlassInputField(sys3[r * 4 + 2], { sys3[r * 4 + 2] = it }, "c${r + 1}", Modifier.weight(1f), KeyboardType.Decimal)
                            GlassInputField(sys3[r * 4 + 3], { sys3[r * 4 + 3] = it }, "d${r + 1}", Modifier.weight(1f), KeyboardType.Decimal)
                        }
                        if (r < 2) Spacer(modifier = Modifier.height(6.dp))
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        GlowingGradientButton(
            text = "حل المعادلة",
            icon = Icons.Filled.ShowChart,
            modifier = Modifier.fillMaxWidth(),
            onClick = {
                val resList = when (eqType) {
                    "quad" -> EquationSolver.solveQuadratic(
                        a.toDoubleOrNull() ?: 0.0,
                        b.toDoubleOrNull() ?: 0.0,
                        c.toDoubleOrNull() ?: 0.0,
                        decimalPlaces
                    )
                    "cubic" -> EquationSolver.solveCubic(
                        a.toDoubleOrNull() ?: 0.0,
                        b.toDoubleOrNull() ?: 0.0,
                        c.toDoubleOrNull() ?: 0.0,
                        d.toDoubleOrNull() ?: 0.0,
                        decimalPlaces
                    )
                    "2x2" -> EquationSolver.solve2x2(
                        sys2[0].toDoubleOrNull() ?: 0.0,
                        sys2[1].toDoubleOrNull() ?: 0.0,
                        sys2[2].toDoubleOrNull() ?: 0.0,
                        sys2[3].toDoubleOrNull() ?: 0.0,
                        sys2[4].toDoubleOrNull() ?: 0.0,
                        sys2[5].toDoubleOrNull() ?: 0.0,
                        decimalPlaces
                    )
                    else -> {
                        val m = Array(3) { r -> DoubleArray(4) { col -> sys3[r * 4 + col].toDoubleOrNull() ?: 0.0 } }
                        EquationSolver.solve3x3(m, decimalPlaces)
                    }
                }
                solutions = resList
                onResult("حل معادلة ($eqType)", resList.joinToString(" ، "), "المعادلات")
            }
        )

        if (solutions.isNotEmpty()) {
            Spacer(modifier = Modifier.height(12.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(CyanAccent.copy(alpha = 0.08f))
                    .border(1.dp, CyanAccent.copy(alpha = 0.3f), RoundedCornerShape(16.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                solutions.forEach { sol ->
                    Text(
                        text = sol,
                        color = TextPrimary,
                        fontFamily = MonoFontFamily,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
fun MatricesPanel(
    glassOpacity: Float,
    decimalPlaces: Int,
    onResult: (String, String, String) -> Unit
) {
    var size by remember { mutableIntStateOf(2) } // 2, 3, 4
    var showMatrixB by remember { mutableStateOf(true) }
    val cellsA = remember { mutableStateListOf(*Array(16) { if (it % 5 == 0) "1" else "0" }) }
    val cellsB = remember { mutableStateListOf(*Array(16) { if (it % 5 == 0) "2" else "1" }) }
    var matrixOutput by remember { mutableStateOf("") }

    fun readMatrix(cells: List<String>): Array<DoubleArray> {
        return Array(size) { r ->
            DoubleArray(size) { c ->
                cells[r * 4 + c].toDoubleOrNull() ?: 0.0
            }
        }
    }

    GlassCard(modifier = Modifier.fillMaxWidth(), opacity = glassOpacity) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("حجم المصفوفة:", color = TextSecondary, style = MaterialTheme.typography.bodyMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(2, 3, 4).forEach { n ->
                    val sel = size == n
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (sel) CyanAccent else Color.White.copy(alpha = 0.06f),
                        border = BorderStroke(1.dp, if (sel) CyanAccent else Color.White.copy(alpha = 0.14f)),
                        modifier = Modifier.clickable { size = n }
                    ) {
                        Text(
                            text = "${n}×${n}",
                            color = if (sel) DarkCanvasStart else TextPrimary,
                            fontFamily = MonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        Text("المصفوفة A", color = CyanAccent, style = MaterialTheme.typography.labelMedium)
        Spacer(modifier = Modifier.height(6.dp))

        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            for (r in 0 until size) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (c in 0 until size) {
                        val idx = r * 4 + c
                        GlassInputField(
                            value = cellsA[idx],
                            onValueChange = { cellsA[idx] = it },
                            label = "${r + 1},${c + 1}",
                            keyboardType = KeyboardType.Decimal,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                if (r < size - 1) Spacer(modifier = Modifier.height(6.dp))
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { showMatrixB = !showMatrixB },
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("المصفوفة B (للجمع والضرب)", color = TealAccent, style = MaterialTheme.typography.labelMedium)
            Icon(
                imageVector = if (showMatrixB) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                contentDescription = null,
                tint = TealAccent
            )
        }

        if (showMatrixB) {
            Spacer(modifier = Modifier.height(6.dp))
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                for (r in 0 until size) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        for (c in 0 until size) {
                            val idx = r * 4 + c
                            GlassInputField(
                                value = cellsB[idx],
                                onValueChange = { cellsB[idx] = it },
                                label = "${r + 1},${c + 1}",
                                keyboardType = KeyboardType.Decimal,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    if (r < size - 1) Spacer(modifier = Modifier.height(6.dp))
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MatrixOpButton("A + B", Modifier.weight(1f), glassOpacity) {
                val res = MatrixEngine.add(readMatrix(cellsA), readMatrix(cellsB))
                matrixOutput = MatrixEngine.formatMatrix(res, decimalPlaces)
                onResult("A + B (${size}×$size)", matrixOutput.replace("\n", " "), "المصفوفات")
            }
            MatrixOpButton("A × B", Modifier.weight(1f), glassOpacity) {
                val res = MatrixEngine.multiply(readMatrix(cellsA), readMatrix(cellsB))
                matrixOutput = MatrixEngine.formatMatrix(res, decimalPlaces)
                onResult("A × B (${size}×$size)", matrixOutput.replace("\n", " "), "المصفوفات")
            }
            MatrixOpButton("det(A)", Modifier.weight(1f), glassOpacity) {
                val det = MatrixEngine.determinant(readMatrix(cellsA))
                val formatted = ScientificMathEngine.formatResult(det, decimalPlaces)
                matrixOutput = "det(A) = $formatted"
                onResult("det(A)", formatted, "المصفوفات")
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MatrixOpButton("A⁻¹ (المعكوس)", Modifier.weight(1f), glassOpacity) {
                try {
                    val inv = MatrixEngine.inverse(readMatrix(cellsA))
                    matrixOutput = MatrixEngine.formatMatrix(inv, decimalPlaces)
                    onResult("A⁻¹ (${size}×$size)", matrixOutput.replace("\n", " "), "المصفوفات")
                } catch (e: Exception) {
                    matrixOutput = e.message ?: "لا يوجد معكوس"
                }
            }
            MatrixOpButton("Aᵀ (المنقول)", Modifier.weight(1f), glassOpacity) {
                val tr = MatrixEngine.transpose(readMatrix(cellsA))
                matrixOutput = MatrixEngine.formatMatrix(tr, decimalPlaces)
                onResult("Aᵀ (${size}×$size)", matrixOutput.replace("\n", " "), "المصفوفات")
            }
        }

        if (matrixOutput.isNotEmpty()) {
            Spacer(modifier = Modifier.height(12.dp))
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Text(
                    text = matrixOutput,
                    color = TextPrimary,
                    fontFamily = MonoFontFamily,
                    fontSize = 13.sp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.White.copy(alpha = 0.06f))
                        .border(1.dp, CyanAccent.copy(alpha = 0.3f), RoundedCornerShape(14.dp))
                        .padding(12.dp)
                )
            }
        }
    }
}

@Composable
private fun MatrixOpButton(
    label: String,
    modifier: Modifier,
    glassOpacity: Float,
    onClick: () -> Unit
) {
    GlassKeySurface(
        onClick = onClick,
        opacity = glassOpacity,
        tint = CyanAccent,
        borderColor = CyanAccent.copy(alpha = 0.4f),
        cornerRadius = 14.dp,
        modifier = modifier.heightIn(min = 44.dp)
    ) {
        Text(
            text = label,
            color = TextPrimary,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun ComplexPanel(
    glassOpacity: Float,
    decimalPlaces: Int,
    onResult: (String, String, String) -> Unit
) {
    var r1 by remember { mutableStateOf("3") }
    var i1 by remember { mutableStateOf("4") }
    var r2 by remember { mutableStateOf("1") }
    var i2 by remember { mutableStateOf("-2") }
    var polarOut by remember { mutableStateOf("5 ∠ 53.1301°") }

    fun z1() = ComplexNumber(r1.toDoubleOrNull() ?: 0.0, i1.toDoubleOrNull() ?: 0.0)
    fun z2() = ComplexNumber(r2.toDoubleOrNull() ?: 0.0, i2.toDoubleOrNull() ?: 0.0)

    GlassCard(modifier = Modifier.fillMaxWidth(), opacity = glassOpacity) {
        Text("العدد المركب الأول (Z₁ = a + bi)", color = CyanAccent, style = MaterialTheme.typography.labelMedium)
        Spacer(modifier = Modifier.height(6.dp))
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GlassInputField(r1, { r1 = it }, "الحقيقي (a)", Modifier.weight(1f), KeyboardType.Decimal)
                GlassInputField(i1, { i1 = it }, "التخيلي (b)", Modifier.weight(1f), KeyboardType.Decimal)
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text("العدد المركب الثاني (Z₂ = c + di)", color = TealAccent, style = MaterialTheme.typography.labelMedium)
            Spacer(modifier = Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GlassInputField(r2, { r2 = it }, "الحقيقي (c)", Modifier.weight(1f), KeyboardType.Decimal)
                GlassInputField(i2, { i2 = it }, "التخيلي (d)", Modifier.weight(1f), KeyboardType.Decimal)
            }
        }

        Spacer(modifier = Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MatrixOpButton("Z₁ + Z₂", Modifier.weight(1f), glassOpacity) {
                val res = ComplexEngine.add(z1(), z2())
                polarOut = ComplexEngine.toPolarString(res, decimalPlaces)
                onResult("(${z1()}) + (${z2()})", res.format(decimalPlaces), "الأعداد المركبة")
            }
            MatrixOpButton("Z₁ − Z₂", Modifier.weight(1f), glassOpacity) {
                val res = ComplexEngine.subtract(z1(), z2())
                polarOut = ComplexEngine.toPolarString(res, decimalPlaces)
                onResult("(${z1()}) − (${z2()})", res.format(decimalPlaces), "الأعداد المركبة")
            }
            MatrixOpButton("Z₁ × Z₂", Modifier.weight(1f), glassOpacity) {
                val res = ComplexEngine.multiply(z1(), z2())
                polarOut = ComplexEngine.toPolarString(res, decimalPlaces)
                onResult("(${z1()}) × (${z2()})", res.format(decimalPlaces), "الأعداد المركبة")
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MatrixOpButton("Z₁ ÷ Z₂", Modifier.weight(1f), glassOpacity) {
                try {
                    val res = ComplexEngine.divide(z1(), z2())
                    polarOut = ComplexEngine.toPolarString(res, decimalPlaces)
                    onResult("(${z1()}) ÷ (${z2()})", res.format(decimalPlaces), "الأعداد المركبة")
                } catch (e: Exception) {
                    polarOut = e.message ?: "خطأ"
                }
            }
            MatrixOpButton("قطبي (r∠θ)", Modifier.weight(1f), glassOpacity) {
                val polar = ComplexEngine.toPolarString(z1(), decimalPlaces)
                polarOut = polar
                onResult("Polar(${z1()})", polar, "الأعداد المركبة")
            }
            MatrixOpButton("المرافق Z̄₁", Modifier.weight(1f), glassOpacity) {
                val conj = ComplexEngine.conjugate(z1())
                polarOut = ComplexEngine.toPolarString(conj, decimalPlaces)
                onResult("Conj(${z1()})", conj.format(decimalPlaces), "الأعداد المركبة")
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(Color.White.copy(alpha = 0.05f))
                .border(1.dp, TealAccent.copy(alpha = 0.3f), RoundedCornerShape(14.dp))
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("الصيغة القطبية:", color = TextSecondary, style = MaterialTheme.typography.labelMedium)
            Text(polarOut, color = TealAccent, fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun ProgrammerPanel(
    glassOpacity: Float,
    hapticEnabled: Boolean,
    onResult: (String, String, String) -> Unit
) {
    val haptics = LocalHapticFeedback.current
    var activeBase by remember { mutableIntStateOf(10) } // 10, 16, 8, 2
    var inputText by remember { mutableStateOf("255") }
    var pendingOp by remember { mutableStateOf<String?>(null) }
    var storedVal by remember { mutableLongStateOf(0L) }

    val currentVal = BaseNEngine.parse(inputText, activeBase) ?: 0L

    fun tapKey(ch: String) {
        if (hapticEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        val base = if (inputText == "0") "" else inputText
        val next = base + ch
        if (BaseNEngine.parse(next, activeBase) != null) {
            inputText = next
        }
    }

    fun applyBitwiseOp(op: String) {
        if (hapticEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        when (op) {
            "NOT" -> {
                val res = BaseNEngine.bitwiseNot(currentVal)
                inputText = BaseNEngine.format(res, activeBase).replace(" ", "")
                onResult("NOT $currentVal", inputText, "المبرمج")
            }
            "<<" -> {
                val res = BaseNEngine.shiftLeft(currentVal, 1)
                inputText = BaseNEngine.format(res, activeBase).replace(" ", "")
            }
            ">>" -> {
                val res = BaseNEngine.shiftRight(currentVal, 1)
                inputText = BaseNEngine.format(res, activeBase).replace(" ", "")
            }
            "=" -> {
                val opCode = pendingOp ?: return
                val res = when (opCode) {
                    "AND" -> BaseNEngine.bitwiseAnd(storedVal, currentVal)
                    "OR" -> BaseNEngine.bitwiseOr(storedVal, currentVal)
                    "XOR" -> BaseNEngine.bitwiseXor(storedVal, currentVal)
                    else -> currentVal
                }
                val formatted = BaseNEngine.format(res, activeBase).replace(" ", "")
                onResult("$storedVal $opCode $currentVal", formatted, "المبرمج")
                inputText = formatted
                pendingOp = null
            }
            else -> {
                storedVal = currentVal
                pendingOp = op
                inputText = "0"
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // Multi-base live display card
        GlassCard(modifier = Modifier.fillMaxWidth(), opacity = glassOpacity) {
            listOf(
                16 to "HEX",
                10 to "DEC",
                8 to "OCT",
                2 to "BIN"
            ).forEach { (base, label) ->
                val isSelected = activeBase == base
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (isSelected) CyanAccent.copy(alpha = 0.16f) else Color.Transparent)
                        .clickable {
                            val v = currentVal
                            activeBase = base
                            inputText = BaseNEngine.format(v, base).replace(" ", "")
                        }
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = label,
                        color = if (isSelected) CyanAccent else TextSecondary,
                        fontFamily = MonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Text(
                            text = BaseNEngine.format(currentVal, base),
                            color = if (isSelected) TextPrimary else TextSecondary,
                            fontFamily = MonoFontFamily,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                            fontSize = 14.sp,
                            textAlign = TextAlign.End
                        )
                    }
                }
            }
        }

        // Bitwise Logic Row
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("AND", "OR", "XOR", "NOT", "<<", ">>").forEach { op ->
                    val isPending = pendingOp == op
                    GlassKeySurface(
                        onClick = { applyBitwiseOp(op) },
                        opacity = glassOpacity,
                        tint = if (isPending) TealAccent else CyanAccent,
                        borderColor = if (isPending) TealAccent else CyanAccent.copy(alpha = 0.35f),
                        cornerRadius = 14.dp,
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp)
                    ) {
                        Text(op, color = TextPrimary, fontFamily = MonoFontFamily, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Programmer Keypad (Hex A-F + 0-9 + C/⌫/=)
            val rows = listOf(
                listOf("A", "B", "C", "⌫", "AC"),
                listOf("D", "E", "F", "7", "8"),
                listOf("9", "4", "5", "6", "1"),
                listOf("2", "3", "0", "=")
            )
            rows.forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { key ->
                        val enabled = when (key) {
                            "AC", "⌫", "=" -> true
                            "A", "B", "C", "D", "E", "F" -> activeBase == 16
                            "8", "9" -> activeBase >= 10
                            "2", "3", "4", "5", "6", "7" -> activeBase >= 8
                            else -> true
                        }
                        val weight = if (key == "=") 2f else 1f
                        GlassKeySurface(
                            onClick = {
                                if (!enabled) return@GlassKeySurface
                                when (key) {
                                    "AC" -> { inputText = "0"; pendingOp = null }
                                    "⌫" -> inputText = if (inputText.length <= 1) "0" else inputText.dropLast(1)
                                    "=" -> applyBitwiseOp("=")
                                    else -> tapKey(key)
                                }
                            },
                            opacity = glassOpacity,
                            isAccent = key == "=",
                            tint = when {
                                key == "AC" -> KeyDangerText
                                !enabled -> Color.Transparent
                                else -> Color.Transparent
                            },
                            modifier = Modifier
                                .weight(weight)
                                .height(48.dp)
                        ) {
                            Text(
                                text = key,
                                color = when {
                                    key == "=" -> DarkCanvasStart
                                    key == "AC" -> KeyDangerText
                                    !enabled -> TextMuted.copy(alpha = 0.35f)
                                    else -> TextPrimary
                                },
                                fontFamily = MonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp
                            )
                        }
                    }
                }
            }
        }
    }
}
