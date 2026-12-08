package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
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
    val palette = LocalGlassPalette.current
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
            focusedBorderColor = palette.primaryAccent,
            unfocusedBorderColor = Color.White.copy(alpha = 0.16f),
            focusedLabelColor = palette.primaryAccent,
            unfocusedLabelColor = TextSecondary,
            focusedContainerColor = Color.White.copy(alpha = 0.05f),
            unfocusedContainerColor = Color.White.copy(alpha = 0.03f),
            cursorColor = palette.primaryAccent
        ),
        modifier = modifier
    )
}

@Composable
fun SegmentPillRow(
    items: List<Pair<String, String>>,
    selectedKey: String,
    onSelect: (String) -> Unit
) {
    val palette = LocalGlassPalette.current
    val useScroll = items.size > 4
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(Color.White.copy(alpha = 0.05f))
            .border(1.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(18.dp))
            .then(if (useScroll) Modifier.horizontalScroll(rememberScrollState()) else Modifier)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        items.forEach { (key, label) ->
            val selected = key == selectedKey
            Box(
                modifier = Modifier
                    .then(if (useScroll) Modifier else Modifier.weight(1f))
                    .heightIn(min = 40.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (selected) palette.primaryAccent.copy(alpha = 0.22f) else Color.Transparent)
                    .border(
                        1.dp,
                        if (selected) palette.primaryAccent.copy(alpha = 0.65f) else Color.Transparent,
                        RoundedCornerShape(14.dp)
                    )
                    .clickable { onSelect(key) }
                    .padding(horizontal = if (useScroll) 12.dp else 6.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    color = if (selected) palette.primaryAccent else TextSecondary,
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
    var inputError by remember { mutableStateOf<String?>(null) }

    GlassCard(modifier = Modifier.fillMaxWidth(), opacity = glassOpacity) {
        SegmentPillRow(
            items = listOf(
                "integral" to "التكامل ∫",
                "derivative" to "المشتقة d/dx",
                "sum" to "المجموع Σ"
            ),
            selectedKey = subMode,
            onSelect = {
                subMode = it
                inputError = null
            }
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
                    modifier = Modifier.clickable {
                        funcStr = preset
                        inputError = null
                    }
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
                onValueChange = {
                    funcStr = it
                    inputError = null
                },
                label = "f(x)",
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(10.dp))

            when (subMode) {
                "integral" -> {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        GlassInputField(
                            value = lowerA,
                            onValueChange = { lowerA = it; inputError = null },
                            label = "الحد السفلي a",
                            modifier = Modifier.weight(1f)
                        )
                        GlassInputField(
                            value = upperB,
                            onValueChange = { upperB = it; inputError = null },
                            label = "الحد العلوي b",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                "derivative" -> {
                    GlassInputField(
                        value = pointX,
                        onValueChange = { pointX = it; inputError = null },
                        label = "قيمة x",
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                else -> {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        GlassInputField(
                            value = sumStart,
                            onValueChange = { sumStart = it; inputError = null },
                            label = "البداية (n₁)",
                            keyboardType = KeyboardType.Number,
                            modifier = Modifier.weight(1f)
                        )
                        GlassInputField(
                            value = sumEnd,
                            onValueChange = { sumEnd = it; inputError = null },
                            label = "النهاية (n₂)",
                            keyboardType = KeyboardType.Number,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        if (inputError != null) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = inputError ?: "",
                color = KeyDangerText,
                style = MaterialTheme.typography.labelMedium
            )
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
                inputError = null
                when (subMode) {
                    "integral" -> {
                        val a = ScientificMathEngine.evaluateDouble(lowerA, angleUnit)
                        val b = ScientificMathEngine.evaluateDouble(upperB, angleUnit)
                        if (funcStr.isBlank() || a == null || b == null || a.isNaN() || b.isNaN()) {
                            inputError = "تأكد من صحة الدالة والحدود (يدعم π و e)"
                            return@GlowingGradientButton
                        }
                        val v = CalculusEngine.definiteIntegral(funcStr, a, b, 1000, angleUnit)
                        if (v.isNaN() || v.isInfinite()) {
                            inputError = "صيغة الدالة غير صالحة أو غير معرفة في الفترة"
                            return@GlowingGradientButton
                        }
                        val res = ScientificMathEngine.formatResult(v, decimalPlaces)
                        onResult("∫($funcStr)dx [$lowerA..$upperB]", res, "التكامل")
                    }
                    "derivative" -> {
                        val x = ScientificMathEngine.evaluateDouble(pointX, angleUnit)
                        if (funcStr.isBlank() || x == null || x.isNaN()) {
                            inputError = "تأكد من صحة الدالة وقيمة x"
                            return@GlowingGradientButton
                        }
                        val v = CalculusEngine.numericalDerivative(funcStr, x, 1e-5, angleUnit)
                        if (v.isNaN() || v.isInfinite()) {
                            inputError = "صيغة الدالة غير صالحة عند x = $pointX"
                            return@GlowingGradientButton
                        }
                        val res = ScientificMathEngine.formatResult(v, decimalPlaces)
                        onResult("d/dx($funcStr) | x=$pointX", res, "التفاضل")
                    }
                    else -> {
                        val s = sumStart.trim().toIntOrNull()
                        val e = sumEnd.trim().toIntOrNull()
                        if (funcStr.isBlank() || s == null || e == null || e < s || (e - s) > 100_000) {
                            inputError = "تأكد من قيم n₁ ≤ n₂ الصحيحة (بحد أقصى 100,000)"
                            return@GlowingGradientButton
                        }
                        val v = CalculusEngine.summation(funcStr, s, e, angleUnit)
                        if (v.isNaN() || v.isInfinite()) {
                            inputError = "صيغة الدالة غير صالحة للمجموع"
                            return@GlowingGradientButton
                        }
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
    val palette = LocalGlassPalette.current
    var eqType by remember { mutableStateOf("quad") } // quad, cubic, 2x2, 3x3, 4x4, ineq
    var a by remember { mutableStateOf("1") }
    var b by remember { mutableStateOf("-3") }
    var c by remember { mutableStateOf("2") }
    var d by remember { mutableStateOf("0") }
    var ineqOp by remember { mutableStateOf(">") }

    val sys2 = remember { mutableStateListOf("2", "1", "5", "1", "-1", "1") }
    val sys3 = remember {
        mutableStateListOf(
            "2", "1", "-1", "8",
            "-3", "-1", "2", "-11",
            "-2", "1", "2", "-3"
        )
    }
    val sys4 = remember {
        mutableStateListOf(
            "1", "1", "1", "1", "10",
            "2", "-1", "1", "0", "3",
            "0", "3", "-1", "1", "7",
            "1", "0", "1", "-2", "-4"
        )
    }
    var solutionResult by remember { mutableStateOf<EquationSolution?>(null) }
    var showSteps by remember { mutableStateOf(true) }

    GlassCard(modifier = Modifier.fillMaxWidth(), opacity = glassOpacity) {
        SegmentPillRow(
            items = listOf(
                "quad" to "تربيعية",
                "cubic" to "تكعيبية",
                "2x2" to "نظام 2×2",
                "3x3" to "نظام 3×3",
                "4x4" to "نظام 4×4",
                "ineq" to "متباينات"
            ),
            selectedKey = eqType,
            onSelect = {
                eqType = it
                solutionResult = null
            }
        )

        Spacer(modifier = Modifier.height(14.dp))

        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            when (eqType) {
                "quad" -> {
                    Text(
                        text = "ax² + bx + c = 0",
                        color = palette.secondaryAccent,
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        GlassInputField(a, { a = it }, "a", Modifier.weight(1f), KeyboardType.Decimal)
                        GlassInputField(b, { b = it }, "b", Modifier.weight(1f), KeyboardType.Decimal)
                        GlassInputField(c, { c = it }, "c", Modifier.weight(1f), KeyboardType.Decimal)
                    }
                }
                "ineq" -> {
                    Text(
                        text = "ax² + bx + c $ineqOp 0",
                        color = palette.secondaryAccent,
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(">", ">=", "<", "<=").forEach { op ->
                            val sel = ineqOp == op
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (sel) palette.primaryAccent.copy(alpha = 0.25f) else Color.White.copy(alpha = 0.06f),
                                border = BorderStroke(1.dp, if (sel) palette.primaryAccent else Color.White.copy(alpha = 0.16f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { ineqOp = op }
                            ) {
                                Text(
                                    text = op,
                                    color = if (sel) palette.primaryAccent else TextPrimary,
                                    fontFamily = MonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(vertical = 8.dp)
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        GlassInputField(a, { a = it }, "a", Modifier.weight(1f), KeyboardType.Decimal)
                        GlassInputField(b, { b = it }, "b", Modifier.weight(1f), KeyboardType.Decimal)
                        GlassInputField(c, { c = it }, "c", Modifier.weight(1f), KeyboardType.Decimal)
                    }
                }
                "cubic" -> {
                    Text(
                        text = "ax³ + bx² + cx + d = 0",
                        color = palette.secondaryAccent,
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
                        color = palette.secondaryAccent,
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
                        color = palette.secondaryAccent,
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
                else -> {
                    Text(
                        text = "a₁x₁ + b₁x₂ + c₁x₃ + d₁x₄ = e₁",
                        color = palette.secondaryAccent,
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                    for (r in 0..3) {
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            val labels = listOf("a", "b", "c", "d", "=")
                            for (col in 0..4) {
                                val idx = r * 5 + col
                                GlassMatrixCell(
                                    value = sys4[idx],
                                    onValueChange = { sys4[idx] = it },
                                    coordLabel = "${labels[col]}${r + 1}",
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                        if (r < 3) Spacer(modifier = Modifier.height(6.dp))
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        GlowingGradientButton(
            text = if (eqType == "ineq") "حل المتباينة مع الخطوات" else "حل المعادلة مع الخطوات",
            icon = Icons.Filled.ShowChart,
            modifier = Modifier.fillMaxWidth(),
            onClick = {
                val solved = when (eqType) {
                    "quad" -> EquationSolver.solveQuadraticDetailed(
                        a.toDoubleOrNull() ?: 0.0,
                        b.toDoubleOrNull() ?: 0.0,
                        c.toDoubleOrNull() ?: 0.0,
                        decimalPlaces
                    )
                    "ineq" -> EquationSolver.solveQuadraticInequality(
                        a.toDoubleOrNull() ?: 0.0,
                        b.toDoubleOrNull() ?: 0.0,
                        c.toDoubleOrNull() ?: 0.0,
                        ineqOp,
                        decimalPlaces
                    )
                    "cubic" -> EquationSolver.solveCubicDetailed(
                        a.toDoubleOrNull() ?: 0.0,
                        b.toDoubleOrNull() ?: 0.0,
                        c.toDoubleOrNull() ?: 0.0,
                        d.toDoubleOrNull() ?: 0.0,
                        decimalPlaces
                    )
                    "2x2" -> EquationSolver.solve2x2Detailed(
                        sys2[0].toDoubleOrNull() ?: 0.0,
                        sys2[1].toDoubleOrNull() ?: 0.0,
                        sys2[2].toDoubleOrNull() ?: 0.0,
                        sys2[3].toDoubleOrNull() ?: 0.0,
                        sys2[4].toDoubleOrNull() ?: 0.0,
                        sys2[5].toDoubleOrNull() ?: 0.0,
                        decimalPlaces
                    )
                    "3x3" -> {
                        val m = Array(3) { r -> DoubleArray(4) { col -> sys3[r * 4 + col].toDoubleOrNull() ?: 0.0 } }
                        EquationSolver.solve3x3Detailed(m, decimalPlaces)
                    }
                    else -> {
                        val m = Array(4) { r -> DoubleArray(5) { col -> sys4[r * 5 + col].toDoubleOrNull() ?: 0.0 } }
                        EquationSolver.solve4x4Detailed(m, decimalPlaces)
                    }
                }
                solutionResult = solved
                onResult("حل ($eqType)", solved.solutions.joinToString(" ، "), "المعادلات")
            }
        )

        solutionResult?.let { solObj ->
            Spacer(modifier = Modifier.height(12.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(palette.primaryAccent.copy(alpha = 0.08f))
                    .border(1.dp, palette.primaryAccent.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                solObj.solutions.forEach { sol ->
                    Text(
                        text = sol,
                        color = TextPrimary,
                        fontFamily = MonoFontFamily,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            if (solObj.steps.isNotEmpty()) {
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.White.copy(alpha = 0.05f))
                        .clickable { showSteps = !showSteps }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (showSteps) "إخفاء خطوات الحل التفصيلية" else "عرض خطوات الحل التفصيلية (${solObj.steps.size})",
                        color = palette.secondaryAccent,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Icon(
                        imageVector = if (showSteps) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                        contentDescription = null,
                        tint = palette.secondaryAccent
                    )
                }
                if (showSteps) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.White.copy(alpha = 0.04f))
                            .border(1.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(14.dp))
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        solObj.steps.forEachIndexed { idx, step ->
                            Text(
                                text = "${idx + 1}. $step",
                                color = TextSecondary,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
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
                        GlassMatrixCell(
                            value = cellsA[idx],
                            onValueChange = { cellsA[idx] = it },
                            coordLabel = "${r + 1},${c + 1}",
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
                            GlassMatrixCell(
                                value = cellsB[idx],
                                onValueChange = { cellsB[idx] = it },
                                coordLabel = "${r + 1},${c + 1}",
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
private fun GlassMatrixCell(
    value: String,
    onValueChange: (String) -> Unit,
    coordLabel: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .heightIn(min = 44.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(Color.White.copy(alpha = 0.05f))
            .border(1.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(12.dp))
            .padding(horizontal = 6.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = coordLabel,
            color = TextMuted,
            fontFamily = MonoFontFamily,
            fontSize = 9.sp
        )
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            cursorBrush = SolidColor(CyanAccent),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            textStyle = MaterialTheme.typography.bodyMedium.copy(
                fontFamily = MonoFontFamily,
                color = TextPrimary,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            ),
            modifier = Modifier.fillMaxWidth()
        )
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
    onResult: (String, String, String) -> Unit,
    onOpenDigitalConverter: () -> Unit = {}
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
                            fontSize = if (base == 2) 12.sp else 14.sp,
                            lineHeight = 16.sp,
                            maxLines = 2,
                            textAlign = TextAlign.End,
                            modifier = Modifier.weight(1f).padding(start = 10.dp)
                        )
                    }
                }
            }

            // BIN -> HEX 4-bit nibble breakdown + shortcut to comprehensive Digital/K-Map panel
            val rawBin = java.lang.Long.toBinaryString(currentVal)
            val nibbles = DigitalRadixEngine.binaryToHexNibbles(rawBin)
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        nibbles.takeLast(6).forEach { grp ->
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = CyanAccent.copy(alpha = 0.12f),
                                border = BorderStroke(1.dp, CyanAccent.copy(alpha = 0.3f))
                            ) {
                                Text(
                                    text = "${grp.bits}→${grp.digit}",
                                    color = CyanAccent,
                                    fontFamily = MonoFontFamily,
                                    fontSize = 10.5.sp,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.width(6.dp))
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = TealAccent.copy(alpha = 0.2f),
                    border = BorderStroke(1.dp, TealAccent.copy(alpha = 0.55f)),
                    modifier = Modifier.clickable(onClick = onOpenDigitalConverter)
                ) {
                    Text(
                        text = "تحويل شامل / K-Map",
                        color = TealAccent,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                    )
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
