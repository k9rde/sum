package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.math.FinancialEngine
import com.example.math.ScienceCatalog
import com.example.math.ScientificMathEngine
import com.example.math.StatisticsEngine
import com.example.ui.components.GlassCard
import com.example.ui.components.GlowingGradientButton
import com.example.ui.theme.LocalGlassPalette
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun StatisticsPanel(
    glassOpacity: Float,
    decimalPlaces: Int,
    onResult: (String, String, String) -> Unit
) {
    val palette = LocalGlassPalette.current
    var subTab by remember { mutableStateOf("data") } // data, dist
    var xInput by remember { mutableStateOf("12, 15, 18, 22, 25, 29, 34") }
    var yInput by remember { mutableStateOf("24, 31, 35, 45, 49, 58, 67") }

    // Distributions
    var distType by remember { mutableStateOf("normal") } // normal, binomial, poisson
    var pX by remember { mutableStateOf("1.96") }
    var pMean by remember { mutableStateOf("0") }
    var pStd by remember { mutableStateOf("1") }
    var bN by remember { mutableStateOf("10") }
    var bK by remember { mutableStateOf("4") }
    var bP by remember { mutableStateOf("0.5") }
    var poiLambda by remember { mutableStateOf("3.5") }
    var distResult by remember { mutableStateOf("") }

    fun parseList(raw: String): List<Double> =
        raw.split(",", " ", ";", "\n").mapNotNull { it.trim().toDoubleOrNull() }

    GlassCard(modifier = Modifier.fillMaxWidth(), opacity = glassOpacity) {
        SegmentPillRow(
            items = listOf(
                "data" to "إحصاء والارتباط",
                "dist" to "التوزيعات الاحتمالية"
            ),
            selectedKey = subTab,
            onSelect = { subTab = it }
        )

        Spacer(modifier = Modifier.height(12.dp))

        if (subTab == "data") {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                GlassInputField(xInput, { xInput = it }, "بيانات X (مفصولة بفاصلة)", Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(8.dp))
                GlassInputField(yInput, { yInput = it }, "بيانات Y للانحدار (اختياري)", Modifier.fillMaxWidth())
            }

            val xs = remember(xInput) { parseList(xInput) }
            val ys = remember(yInput) { parseList(yInput) }
            val stats = remember(xs) { StatisticsEngine.analyzeOneVar(xs) }
            val reg = remember(xs, ys) { StatisticsEngine.linearRegression(xs, ys) }

            Spacer(modifier = Modifier.height(12.dp))
            if (stats != null) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.White.copy(alpha = 0.05f))
                        .border(1.dp, palette.primaryAccent.copy(alpha = 0.3f), RoundedCornerShape(14.dp))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text("تحليل المتغير الواحد (1-Var Stats):", color = palette.primaryAccent, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    fun fmt(v: Double) = ScientificMathEngine.formatResult(v, decimalPlaces)
                    StatLine("عدد القيم (n)", stats.n.toString(), "المجموع (Σx)", fmt(stats.sum))
                    StatLine("المتوسط (x̄)", fmt(stats.mean), "الوسيط (Med)", fmt(stats.median))
                    StatLine("الانحراف المعياري (sx)", fmt(stats.sampleStdDev), "انحراف المجتمع (σx)", fmt(stats.popStdDev))
                    StatLine("التباين (s²)", fmt(stats.variance), "الربيعي Q1 / Q3", "${fmt(stats.q1)} / ${fmt(stats.q3)}")
                    StatLine("الأدنى (min)", fmt(stats.min), "الأعلى (max)", fmt(stats.max))
                }
            }

            if (reg != null) {
                Spacer(modifier = Modifier.height(10.dp))
                fun fmt(v: Double) = ScientificMathEngine.formatResult(v, decimalPlaces)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(palette.secondaryAccent.copy(alpha = 0.08f))
                        .border(1.dp, palette.secondaryAccent.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text("الانحدار الخطي (2-Var Regression):", color = palette.secondaryAccent, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Text("y = ${fmt(reg.intercept)} + (${fmt(reg.slope)})x", color = TextPrimary, fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold)
                        Text("معامل الارتباط r = ${fmt(reg.r)}  |  r² = ${fmt(reg.r2)}", color = TextSecondary, fontFamily = MonoFontFamily, fontSize = 12.sp)
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            GlowingGradientButton(
                text = "حفظ ملخص الإحصاء بالسجل",
                icon = Icons.Filled.BarChart,
                enabled = stats != null,
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    stats?.let {
                        val res = "x̄=${ScientificMathEngine.formatResult(it.mean, 3)}, sx=${ScientificMathEngine.formatResult(it.sampleStdDev, 3)}"
                        onResult("STAT n=${it.n}", res, "الإحصاء")
                    }
                }
            )
        } else {
            SegmentPillRow(
                items = listOf(
                    "normal" to "طبيعي Normal",
                    "binomial" to "ثنائي Binomial",
                    "poisson" to "بواسون Poisson"
                ),
                selectedKey = distType,
                onSelect = { distType = it; distResult = "" }
            )
            Spacer(modifier = Modifier.height(10.dp))
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                when (distType) {
                    "normal" -> Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        GlassInputField(pX, { pX = it }, "x", Modifier.weight(1f), KeyboardType.Decimal)
                        GlassInputField(pMean, { pMean = it }, "μ", Modifier.weight(1f), KeyboardType.Decimal)
                        GlassInputField(pStd, { pStd = it }, "σ", Modifier.weight(1f), KeyboardType.Decimal)
                    }
                    "binomial" -> Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        GlassInputField(bK, { bK = it }, "k (نجاح)", Modifier.weight(1f), KeyboardType.Number)
                        GlassInputField(bN, { bN = it }, "n (محاولات)", Modifier.weight(1f), KeyboardType.Number)
                        GlassInputField(bP, { bP = it }, "p (احتمال)", Modifier.weight(1f), KeyboardType.Decimal)
                    }
                    else -> Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        GlassInputField(bK, { bK = it }, "k", Modifier.weight(1f), KeyboardType.Number)
                        GlassInputField(poiLambda, { poiLambda = it }, "λ (المعدل)", Modifier.weight(1f), KeyboardType.Decimal)
                    }
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            GlowingGradientButton(
                text = "حساب الاحتمال",
                icon = Icons.Filled.Functions,
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    distResult = when (distType) {
                        "normal" -> {
                            val x = pX.toDoubleOrNull() ?: 0.0
                            val m = pMean.toDoubleOrNull() ?: 0.0
                            val s = pStd.toDoubleOrNull() ?: 1.0
                            val pdf = StatisticsEngine.normalPdf(x, m, s)
                            val cdf = StatisticsEngine.normalCdf(x, m, s)
                            val res = "PDF=${ScientificMathEngine.formatResult(pdf, decimalPlaces)} | CDF=${ScientificMathEngine.formatResult(cdf, decimalPlaces)}"
                            onResult("Normal(x=$x, μ=$m, σ=$s)", res, "الإحصاء")
                            "P(X ≤ $x) [CDF] = ${ScientificMathEngine.formatResult(cdf, decimalPlaces)}\nالكثافة PDF = ${ScientificMathEngine.formatResult(pdf, decimalPlaces)}"
                        }
                        "binomial" -> {
                            val k = bK.toIntOrNull() ?: 0
                            val n = bN.toIntOrNull() ?: 1
                            val p = bP.toDoubleOrNull() ?: 0.5
                            val pmf = StatisticsEngine.binomialPmf(k, n, p)
                            val s = ScientificMathEngine.formatResult(pmf, decimalPlaces)
                            onResult("Binomial(k=$k, n=$n, p=$p)", s, "الإحصاء")
                            "P(X = $k) = $s"
                        }
                        else -> {
                            val k = bK.toIntOrNull() ?: 0
                            val lam = poiLambda.toDoubleOrNull() ?: 1.0
                            val pmf = StatisticsEngine.poissonPmf(k, lam)
                            val s = ScientificMathEngine.formatResult(pmf, decimalPlaces)
                            onResult("Poisson(k=$k, λ=$lam)", s, "الإحصاء")
                            "P(X = $k) = $s"
                        }
                    }
                }
            )
            if (distResult.isNotEmpty()) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = distResult,
                    color = palette.primaryAccent,
                    fontFamily = MonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(palette.primaryAccent.copy(alpha = 0.09f))
                        .border(1.dp, palette.primaryAccent.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                        .padding(12.dp)
                )
            }
        }
    }
}

@Composable
private fun StatLine(l1: String, v1: String, l2: String, v2: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Column(modifier = Modifier.weight(1f)) {
            Text(l1, color = TextMuted, fontSize = 10.sp)
            Text(v1, color = TextPrimary, fontFamily = MonoFontFamily, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(l2, color = TextMuted, fontSize = 10.sp)
            Text(v2, color = TextPrimary, fontFamily = MonoFontFamily, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
fun FinancialPanel(
    glassOpacity: Float,
    decimalPlaces: Int,
    onResult: (String, String, String) -> Unit
) {
    val palette = LocalGlassPalette.current
    var tab by remember { mutableStateOf("loan") } // loan, compound, npv

    var principal by remember { mutableStateOf("25000") }
    var ratePct by remember { mutableStateOf("6.5") }
    var months by remember { mutableStateOf("48") }

    var monthlyAdd by remember { mutableStateOf("500") }
    var years by remember { mutableStateOf("10") }

    var discountRate by remember { mutableStateOf("8") }
    var cashFlowsStr by remember { mutableStateOf("-10000, 3200, 4100, 4800, 3500") }
    var outputLines by remember { mutableStateOf<List<String>>(emptyList()) }

    GlassCard(modifier = Modifier.fillMaxWidth(), opacity = glassOpacity) {
        SegmentPillRow(
            items = listOf(
                "loan" to "القروض والأقساط",
                "compound" to "الفائدة المركبة",
                "npv" to "NPV & IRR"
            ),
            selectedKey = tab,
            onSelect = { tab = it; outputLines = emptyList() }
        )

        Spacer(modifier = Modifier.height(12.dp))

        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            when (tab) {
                "loan" -> {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        GlassInputField(principal, { principal = it }, "مبلغ القرض", Modifier.weight(1.2f), KeyboardType.Decimal)
                        GlassInputField(ratePct, { ratePct = it }, "الفائدة السنوية %", Modifier.weight(1f), KeyboardType.Decimal)
                        GlassInputField(months, { months = it }, "الأشهر", Modifier.weight(0.8f), KeyboardType.Number)
                    }
                }
                "compound" -> {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        GlassInputField(principal, { principal = it }, "المبلغ المبدئي", Modifier.weight(1f), KeyboardType.Decimal)
                        GlassInputField(monthlyAdd, { monthlyAdd = it }, "إيداع شهري", Modifier.weight(1f), KeyboardType.Decimal)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        GlassInputField(ratePct, { ratePct = it }, "العائد السنوي %", Modifier.weight(1f), KeyboardType.Decimal)
                        GlassInputField(years, { years = it }, "السنوات", Modifier.weight(1f), KeyboardType.Decimal)
                    }
                }
                else -> {
                    GlassInputField(discountRate, { discountRate = it }, "معدل الخصم %", Modifier.fillMaxWidth(), KeyboardType.Decimal)
                    Spacer(modifier = Modifier.height(8.dp))
                    GlassInputField(cashFlowsStr, { cashFlowsStr = it }, "التدفقات النقدية (t0, t1, ...)", Modifier.fillMaxWidth())
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))
        GlowingGradientButton(
            text = "حساب النتيجة المالية",
            icon = Icons.Filled.AccountBalance,
            modifier = Modifier.fillMaxWidth(),
            onClick = {
                fun f(v: Double) = ScientificMathEngine.formatResult(v, decimalPlaces.coerceAtMost(2))
                outputLines = when (tab) {
                    "loan" -> {
                        val p = principal.toDoubleOrNull() ?: 0.0
                        val r = ratePct.toDoubleOrNull() ?: 0.0
                        val m = months.toIntOrNull() ?: 12
                        val res = FinancialEngine.calculateLoan(p, r, m)
                        if (res == null) listOf("تأكد من صحة القيم المدخلة")
                        else {
                            val list = listOf(
                                "القسط الشهري (PMT) = ${f(res.monthlyPayment)}",
                                "إجمالي السداد = ${f(res.totalPayment)}",
                                "إجمالي الفوائد = ${f(res.totalInterest)}"
                            )
                            onResult("Loan P=$p, $r%, ${m}m", "PMT=${f(res.monthlyPayment)}", "المالية")
                            list
                        }
                    }
                    "compound" -> {
                        val pv = principal.toDoubleOrNull() ?: 0.0
                        val add = monthlyAdd.toDoubleOrNull() ?: 0.0
                        val r = ratePct.toDoubleOrNull() ?: 0.0
                        val y = years.toDoubleOrNull() ?: 1.0
                        val res = FinancialEngine.calculateCompound(pv, add, r, y)
                        if (res == null) listOf("تأكد من صحة السنوات والمعدل")
                        else {
                            val list = listOf(
                                "القيمة المستقبلية (FV) = ${f(res.futureValue)}",
                                "إجمالي الإيداعات = ${f(res.totalContributed)}",
                                "الأرباح المركبة = ${f(res.totalInterest)} (${f(res.roiPct)}%)"
                            )
                            onResult("Compound FV ($y yrs, $r%)", "FV=${f(res.futureValue)}", "المالية")
                            list
                        }
                    }
                    else -> {
                        val rate = discountRate.toDoubleOrNull() ?: 0.0
                        val flows = cashFlowsStr.split(",", " ").mapNotNull { it.trim().toDoubleOrNull() }
                        if (flows.isEmpty()) listOf("أدخل التدفقات النقدية مفصولة بفاصلة")
                        else {
                            val npv = FinancialEngine.calculateNpv(rate, flows)
                            val irr = FinancialEngine.calculateIrr(flows)
                            val irrStr = irr?.let { "${f(it)}%" } ?: "غير محدد"
                            onResult("NPV/IRR (${flows.size} flows)", "NPV=${f(npv)} | IRR=$irrStr", "المالية")
                            listOf(
                                "صافي القيمة الحالية (NPV) = ${f(npv)}",
                                "معدل العائد الداخلي (IRR) = $irrStr",
                                if (npv >= 0) "القرار الاستثماري: مربح (NPV ≥ 0)" else "القرار الاستثماري: خاسر (NPV < 0)"
                            )
                        }
                    }
                }
            }
        )

        if (outputLines.isNotEmpty()) {
            Spacer(modifier = Modifier.height(12.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(palette.primaryAccent.copy(alpha = 0.09f))
                    .border(1.dp, palette.primaryAccent.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                outputLines.forEach { line ->
                    Text(line, color = TextPrimary, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}

@Composable
fun ConverterPanel(
    glassOpacity: Float,
    decimalPlaces: Int,
    onInsertConstant: (String) -> Unit,
    onResult: (String, String, String) -> Unit
) {
    val palette = LocalGlassPalette.current
    var tab by remember { mutableStateOf("constants") } // constants, units
    var search by remember { mutableStateOf("") }

    var catIdx by remember { mutableIntStateOf(0) }
    var fromIdx by remember { mutableIntStateOf(0) }
    var toIdx by remember { mutableIntStateOf(1) }
    var inputVal by remember { mutableStateOf("100") }

    val category = ScienceCatalog.unitCategories[catIdx]
    val converted = remember(inputVal, catIdx, fromIdx, toIdx) {
        val v = inputVal.toDoubleOrNull() ?: return@remember Double.NaN
        ScienceCatalog.convert(v, category, fromIdx, toIdx)
    }

    GlassCard(modifier = Modifier.fillMaxWidth(), opacity = glassOpacity) {
        SegmentPillRow(
            items = listOf(
                "constants" to "42 ثابت علمي CODATA",
                "units" to "محول الوحدات (12 فئة)"
            ),
            selectedKey = tab,
            onSelect = { tab = it }
        )

        Spacer(modifier = Modifier.height(12.dp))

        if (tab == "constants") {
            GlassInputField(search, { search = it }, "ابحث بالاسم أو الرمز (مثل c, بلانك)...", Modifier.fillMaxWidth())
            Spacer(modifier = Modifier.height(10.dp))
            val list = remember(search) {
                val q = search.trim()
                if (q.isEmpty()) ScienceCatalog.constants
                else ScienceCatalog.constants.filter {
                    it.nameAr.contains(q, true) || it.symbol.contains(q, true) || it.unit.contains(q, true)
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                list.forEach { c ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.White.copy(alpha = 0.05f))
                            .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(14.dp))
                            .clickable { onInsertConstant(c.valueExpr) }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${c.symbol} — ${c.nameAr}", color = TextPrimary, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Text("${c.valueExpr}  ${c.unit}", color = palette.primaryAccent, fontFamily = MonoFontFamily, fontSize = 11.5.sp)
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = palette.primaryAccent.copy(alpha = 0.2f),
                            border = BorderStroke(1.dp, palette.primaryAccent.copy(alpha = 0.5f))
                        ) {
                            Text(
                                text = "إدراج",
                                color = palette.primaryAccent,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ScienceCatalog.unitCategories.forEachIndexed { idx, cat ->
                    val sel = idx == catIdx
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (sel) palette.primaryAccent.copy(alpha = 0.25f) else Color.White.copy(alpha = 0.05f),
                        border = BorderStroke(1.dp, if (sel) palette.primaryAccent else Color.White.copy(alpha = 0.14f)),
                        modifier = Modifier.clickable {
                            catIdx = idx
                            fromIdx = 0
                            toIdx = if (cat.units.size > 1) 1 else 0
                        }
                    ) {
                        Text(
                            text = cat.nameAr,
                            color = if (sel) palette.primaryAccent else TextSecondary,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (sel) FontWeight.Bold else FontWeight.Normal,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                GlassInputField(inputVal, { inputVal = it }, "القيمة المراد تحويلها", Modifier.fillMaxWidth(), KeyboardType.Decimal)
            }

            Spacer(modifier = Modifier.height(8.dp))
            Text("من وحدة:", color = TextSecondary, style = MaterialTheme.typography.labelMedium)
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                category.units.forEachIndexed { idx, u ->
                    val sel = idx == fromIdx
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (sel) palette.primaryAccent.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.05f),
                        border = BorderStroke(1.dp, if (sel) palette.primaryAccent else Color.White.copy(alpha = 0.12f)),
                        modifier = Modifier.clickable { fromIdx = idx }
                    ) {
                        Text(
                            text = "${u.labelAr} (${u.symbol})",
                            color = if (sel) palette.primaryAccent else TextPrimary,
                            fontSize = 11.5.sp,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Text("إلى وحدة:", color = TextSecondary, style = MaterialTheme.typography.labelMedium)
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                category.units.forEachIndexed { idx, u ->
                    val sel = idx == toIdx
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (sel) palette.secondaryAccent.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.05f),
                        border = BorderStroke(1.dp, if (sel) palette.secondaryAccent else Color.White.copy(alpha = 0.12f)),
                        modifier = Modifier.clickable { toIdx = idx }
                    ) {
                        Text(
                            text = "${u.labelAr} (${u.symbol})",
                            color = if (sel) palette.secondaryAccent else TextPrimary,
                            fontSize = 11.5.sp,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            val resText = if (converted.isNaN()) "قيمة غير صالحة"
            else "${ScientificMathEngine.formatResult(converted, decimalPlaces)} ${category.units[toIdx].symbol}"

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(palette.primaryAccent.copy(alpha = 0.10f))
                    .border(1.dp, palette.primaryAccent.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text("النتيجة:", color = palette.secondaryAccent, style = MaterialTheme.typography.labelMedium)
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Text(
                        text = resText,
                        color = TextPrimary,
                        fontFamily = MonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GlowingGradientButton(
                    text = "استخدام بالحاسبة",
                    icon = Icons.Filled.Calculate,
                    enabled = !converted.isNaN(),
                    modifier = Modifier.weight(1f),
                    onClick = {
                        val plain = ScientificMathEngine.formatResult(converted, decimalPlaces)
                        onResult("$inputVal ${category.units[fromIdx].symbol} → ${category.units[toIdx].symbol}", resText, "محول الوحدات")
                        onInsertConstant(plain)
                    }
                )
            }
        }
    }
}
