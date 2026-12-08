package com.example.math

import java.math.BigDecimal
import kotlin.math.*

// 1. Interactive 2D Graphing Engine
data class GraphAnalysis(
    val roots: List<Double>,
    val extrema: List<Pair<Double, Double>>,
    val intersections: List<Pair<Double, Double>>
)

object GraphingEngine {
    fun evalAt(expr: String, x: Double, angleUnit: String): Double? {
        if (expr.isBlank() || x.isNaN() || x.isInfinite()) return null
        val xStr = if (x == 0.0) "0" else BigDecimal.valueOf(x).stripTrailingZeros().toPlainString()
        val substituted = expr.replace(Regex("(?<![a-zA-Z])[xX](?![a-zA-Z])"), "($xStr)")
        val v = ScientificMathEngine.evaluateDouble(substituted, angleUnit) ?: return null
        return if (v.isNaN() || v.isInfinite()) null else v
    }

    fun sample(expr: String, xMin: Double, xMax: Double, steps: Int = 220, angleUnit: String = "RAD"): List<Pair<Double, Double?>> {
        val dx = (xMax - xMin) / steps.coerceAtLeast(20)
        return (0..steps).map { i ->
            val x = xMin + i * dx
            x to evalAt(expr, x, angleUnit)
        }
    }

    fun analyze(expr1: String, expr2: String, xMin: Double, xMax: Double, angleUnit: String = "RAD"): GraphAnalysis {
        val steps = 160
        val dx = (xMax - xMin) / steps
        val roots = mutableListOf<Double>()
        val extrema = mutableListOf<Pair<Double, Double>>()
        val intersections = mutableListOf<Pair<Double, Double>>()

        var prevX = xMin
        var prevY = evalAt(expr1, prevX, angleUnit)
        var prevDiff = if (expr2.isNotBlank()) prevY?.let { y1 -> evalAt(expr2, prevX, angleUnit)?.let { y1 - it } } else null
        var prevSlope: Double? = null

        for (i in 1..steps) {
            val x = xMin + i * dx
            val y = evalAt(expr1, x, angleUnit)
            if (prevY != null && y != null && abs(y - prevY) < (xMax - xMin) * 10) {
                if (abs(y) < 1e-6) roots.add(x)
                else if (prevY * y < 0) {
                    val root = bisectRoot(expr1, prevX, x, angleUnit)
                    if (root != null) roots.add(root)
                }
                val slope = y - prevY
                if (prevSlope != null && prevSlope * slope < 0 && extrema.size < 6) {
                    val mx = (prevX + x) * 0.5
                    evalAt(expr1, mx, angleUnit)?.let { my -> extrema.add(mx to my) }
                }
                prevSlope = slope
            } else {
                prevSlope = null
            }

            if (expr2.isNotBlank()) {
                val y2 = evalAt(expr2, x, angleUnit)
                val diff = if (y != null && y2 != null) y - y2 else null
                if (prevDiff != null && diff != null && prevDiff * diff <= 0 && intersections.size < 6) {
                    val ix = (prevX + x) * 0.5
                    evalAt(expr1, ix, angleUnit)?.let { iy -> intersections.add(ix to iy) }
                }
                prevDiff = diff
            }

            prevX = x
            prevY = y
        }
        return GraphAnalysis(
            roots = roots.distinctBy { "%.3f".format(it) }.take(6),
            extrema = extrema.take(6),
            intersections = intersections.take(6)
        )
    }

    private fun bisectRoot(expr: String, aInit: Double, bInit: Double, angleUnit: String): Double? {
        var a = aInit
        var b = bInit
        var fa = evalAt(expr, a, angleUnit) ?: return null
        repeat(16) {
            val mid = (a + b) * 0.5
            val fm = evalAt(expr, mid, angleUnit) ?: return null
            if (abs(fm) < 1e-8) return mid
            if (fa * fm <= 0) b = mid else { a = mid; fa = fm }
        }
        return (a + b) * 0.5
    }
}

// 2. Advanced Statistics & Distributions Engine
data class OneVarStats(
    val n: Int,
    val sum: Double,
    val mean: Double,
    val popStdDev: Double,
    val sampleStdDev: Double,
    val variance: Double,
    val min: Double,
    val q1: Double,
    val median: Double,
    val q3: Double,
    val max: Double
)

data class RegressionResult(
    val slope: Double,
    val intercept: Double,
    val r: Double,
    val r2: Double
)

object StatisticsEngine {
    fun analyzeOneVar(values: List<Double>): OneVarStats? {
        if (values.isEmpty()) return null
        val sorted = values.sorted()
        val n = sorted.size
        val sum = sorted.sum()
        val mean = sum / n
        val sqSum = sorted.sumOf { (it - mean) * (it - mean) }
        val popStd = sqrt(sqSum / n)
        val sampleVar = if (n > 1) sqSum / (n - 1) else 0.0
        val sampleStd = sqrt(sampleVar)
        return OneVarStats(
            n = n,
            sum = sum,
            mean = mean,
            popStdDev = popStd,
            sampleStdDev = sampleStd,
            variance = sampleVar,
            min = sorted.first(),
            q1 = percentile(sorted, 0.25),
            median = percentile(sorted, 0.50),
            q3 = percentile(sorted, 0.75),
            max = sorted.last()
        )
    }

    private fun percentile(sorted: List<Double>, p: Double): Double {
        if (sorted.size == 1) return sorted[0]
        val idx = p * (sorted.size - 1)
        val lo = floor(idx).toInt()
        val hi = ceil(idx).toInt()
        val frac = idx - lo
        return sorted[lo] * (1 - frac) + sorted[hi] * frac
    }

    fun linearRegression(xs: List<Double>, ys: List<Double>): RegressionResult? {
        val n = minOf(xs.size, ys.size)
        if (n < 2) return null
        val xMean = xs.take(n).average()
        val yMean = ys.take(n).average()
        var sxx = 0.0; var syy = 0.0; var sxy = 0.0
        for (i in 0 until n) {
            val dx = xs[i] - xMean
            val dy = ys[i] - yMean
            sxx += dx * dx
            syy += dy * dy
            sxy += dx * dy
        }
        if (abs(sxx) < 1e-14) return null
        val slope = sxy / sxx
        val intercept = yMean - slope * xMean
        val r = if (syy > 1e-14) sxy / sqrt(sxx * syy) else 0.0
        return RegressionResult(slope, intercept, r, r * r)
    }

    fun normalPdf(x: Double, mean: Double, stdDev: Double): Double {
        if (stdDev <= 0) return Double.NaN
        val z = (x - mean) / stdDev
        return exp(-0.5 * z * z) / (stdDev * sqrt(2 * PI))
    }

    fun normalCdf(x: Double, mean: Double, stdDev: Double): Double {
        if (stdDev <= 0) return Double.NaN
        val z = (x - mean) / (stdDev * sqrt(2.0))
        return 0.5 * (1.0 + erf(z))
    }

    private fun erf(x: Double): Double {
        val sign = if (x < 0) -1 else 1
        val ax = abs(x)
        val t = 1.0 / (1.0 + 0.3275911 * ax)
        val y = 1.0 - (((((1.061405429 * t - 1.453152027) * t) + 1.421413741) * t - 0.284496736) * t + 0.254829592) * t * exp(-ax * ax)
        return sign * y
    }

    fun binomialPmf(k: Int, n: Int, p: Double): Double {
        if (n < 0 || k < 0 || k > n || p < 0 || p > 1) return Double.NaN
        var comb = 1.0
        for (i in 1..k) comb = comb * (n - i + 1) / i
        return comb * p.pow(k) * (1.0 - p).pow(n - k)
    }

    fun poissonPmf(k: Int, lambda: Double): Double {
        if (k < 0 || lambda < 0) return Double.NaN
        var res = exp(-lambda)
        for (i in 1..k) res *= lambda / i
        return res
    }
}

// 3. Financial & Investment Engine (TVM / Loan / NPV / IRR)
data class LoanSummary(val monthlyPayment: Double, val totalPayment: Double, val totalInterest: Double)
data class CompoundSummary(val futureValue: Double, val totalContributed: Double, val totalInterest: Double, val roiPct: Double)

object FinancialEngine {
    fun calculateLoan(principal: Double, annualRatePct: Double, months: Int): LoanSummary? {
        if (principal <= 0 || months <= 0 || annualRatePct < 0) return null
        val r = (annualRatePct / 100.0) / 12.0
        val pmt = if (r < 1e-12) principal / months else principal * (r * (1 + r).pow(months)) / ((1 + r).pow(months) - 1)
        val total = pmt * months
        return LoanSummary(pmt, total, total - principal)
    }

    fun calculateCompound(pv: Double, monthlyPmt: Double, annualRatePct: Double, years: Double, compoundsPerYear: Int = 12): CompoundSummary? {
        if (years <= 0 || compoundsPerYear <= 0) return null
        val n = compoundsPerYear.toDouble()
        val r = annualRatePct / 100.0
        val periods = n * years
        val ratePerPeriod = r / n
        val pmtPerPeriod = monthlyPmt * (12.0 / n)
        val fvPrincipal = pv * (1 + ratePerPeriod).pow(periods)
        val fvPmt = if (abs(ratePerPeriod) < 1e-12) pmtPerPeriod * periods
        else pmtPerPeriod * (((1 + ratePerPeriod).pow(periods) - 1) / ratePerPeriod)
        val fv = fvPrincipal + fvPmt
        val contributed = pv + monthlyPmt * 12.0 * years
        val interest = fv - contributed
        val roi = if (contributed > 1e-9) (interest / contributed) * 100.0 else 0.0
        return CompoundSummary(fv, contributed, interest, roi)
    }

    fun calculateNpv(ratePct: Double, cashFlows: List<Double>): Double {
        val r = ratePct / 100.0
        return cashFlows.mapIndexed { t, cf -> cf / (1.0 + r).pow(t) }.sum()
    }

    fun calculateIrr(cashFlows: List<Double>): Double? {
        if (cashFlows.size < 2 || cashFlows.none { it < 0 } || cashFlows.none { it > 0 }) return null
        var r = 0.1
        repeat(60) {
            var npv = 0.0
            var dNpv = 0.0
            for (t in cashFlows.indices) {
                val denom = (1.0 + r).pow(t)
                if (abs(denom) < 1e-12) return null
                npv += cashFlows[t] / denom
                if (t > 0) dNpv -= t * cashFlows[t] / (1.0 + r).pow(t + 1)
            }
            if (abs(npv) < 1e-8) return r * 100.0
            if (abs(dNpv) < 1e-12) return null
            val next = (r - npv / dNpv).coerceIn(-0.99, 10.0)
            if (abs(next - r) < 1e-9) return next * 100.0
            r = next
        }
        return null
    }
}

// 4. 42 CODATA Scientific Constants & Engineering Unit Converter
data class ScienceConstant(
    val symbol: String,
    val nameAr: String,
    val valueExpr: String,
    val unit: String
)

data class UnitOption(val labelAr: String, val symbol: String, val factorToBase: Double)
data class UnitCategory(val nameAr: String, val units: List<UnitOption>, val isTemperature: Boolean = false)

object ScienceCatalog {
    val constants: List<ScienceConstant> = listOf(
        ScienceConstant("c", "سرعة الضوء في الفراغ", "299792458", "m/s"),
        ScienceConstant("h", "ثابت بلانك", "6.62607015×10^-34", "J·s"),
        ScienceConstant("ħ", "ثابت بلانك المختزل", "1.054571817×10^-34", "J·s"),
        ScienceConstant("G", "ثابت الجذب العام", "6.67430×10^-11", "m³/(kg·s²)"),
        ScienceConstant("g", "تسارع الجاذبية الأرضية", "9.80665", "m/s²"),
        ScienceConstant("e₀", "الشحنة الأولية", "1.602176634×10^-19", "C"),
        ScienceConstant("Nₐ", "عدد أفوجادرو", "6.02214076×10^23", "mol⁻¹"),
        ScienceConstant("k", "ثابت بولتزمان", "1.380649×10^-23", "J/K"),
        ScienceConstant("R", "ثابت الغازات العام", "8.314462618", "J/(mol·K)"),
        ScienceConstant("F", "ثابت فاراداي", "96485.33212", "C/mol"),
        ScienceConstant("σ", "ثابت ستيفان-بولتزمان", "5.670374419×10^-8", "W/(m²·K⁴)"),
        ScienceConstant("ε₀", "سماحية الفراغ", "8.8541878128×10^-12", "F/m"),
        ScienceConstant("μ₀", "نفاذية الفراغ", "1.25663706212×10^-6", "N/A²"),
        ScienceConstant("mₑ", "كتلة الإلكترون", "9.1093837015×10^-31", "kg"),
        ScienceConstant("mₚ", "كتلة البروتون", "1.67262192369×10^-27", "kg"),
        ScienceConstant("mₙ", "كتلة النيوترون", "1.67492749804×10^-27", "kg"),
        ScienceConstant("mμ", "كتلة الميون", "1.883531627×10^-28", "kg"),
        ScienceConstant("u", "وحدة الكتلة الذرية", "1.66053906660×10^-27", "kg"),
        ScienceConstant("a₀", "نصف قطر بور", "5.29177210903×10^-11", "m"),
        ScienceConstant("R∞", "ثابت ريدبيرغ", "10973731.568160", "m⁻¹"),
        ScienceConstant("α", "ثابت البنية الدقيقة", "7.2973525693×10^-3", "1"),
        ScienceConstant("μB", "مغناطون بور", "9.2740100783×10^-24", "J/T"),
        ScienceConstant("μN", "المغناطون النووي", "5.0507837461×10^-27", "J/T"),
        ScienceConstant("Φ₀", "كمّ الفيض المغناطيسي", "2.067833848×10^-15", "Wb"),
        ScienceConstant("G₀", "كمّ التوصيل", "7.748091729×10^-5", "S"),
        ScienceConstant("Z₀", "معاوقة الفراغ", "376.730313668", "Ω"),
        ScienceConstant("λC", "طول موجة كومبتون", "2.42631023867×10^-12", "m"),
        ScienceConstant("eV", "إلكترون فولت بالجول", "1.602176634×10^-19", "J"),
        ScienceConstant("atm", "الضغط الجوي القياسي", "101325", "Pa"),
        ScienceConstant("Vₘ", "الحجم المولي للغاز المثالي", "0.02241396954", "m³/mol"),
        ScienceConstant("c₁", "ثابت الإشعاع الأول", "3.741771852×10^-16", "W·m²"),
        ScienceConstant("c₂", "ثابت الإشعاع الثاني", "0.01438776877", "m·K"),
        ScienceConstant("b", "ثابت إزاحة فين", "2.897771955×10^-3", "m·K"),
        ScienceConstant("lₚ", "طول بلانك", "1.616255×10^-35", "m"),
        ScienceConstant("mₚₗ", "كتلة بلانك", "2.176434×10^-8", "kg"),
        ScienceConstant("tₚ", "زمن بلانك", "5.391247×10^-44", "s"),
        ScienceConstant("Tₚ", "حرارة بلانك", "1.416784×10^32", "K"),
        ScienceConstant("M☉", "كتلة الشمس", "1.98847×10^30", "kg"),
        ScienceConstant("M⊕", "كتلة الأرض", "5.9722×10^24", "kg"),
        ScienceConstant("AU", "الوحدة الفلكية", "149597870700", "m"),
        ScienceConstant("ly", "السنة الضوئية", "9.4607304725808×10^15", "m"),
        ScienceConstant("pc", "الفرسخ الفلكي", "3.08567758149137×10^16", "m")
    )

    val unitCategories: List<UnitCategory> = listOf(
        UnitCategory(
            "الطول",
            listOf(
                UnitOption("متر", "m", 1.0),
                UnitOption("كيلومتر", "km", 1000.0),
                UnitOption("سنتيمتر", "cm", 0.01),
                UnitOption("ملليمتر", "mm", 0.001),
                UnitOption("مايكرومتر", "μm", 1e-6),
                UnitOption("نانومتر", "nm", 1e-9),
                UnitOption("إنش", "in", 0.0254),
                UnitOption("قدم", "ft", 0.3048),
                UnitOption("ميل", "mi", 1609.344)
            )
        ),
        UnitCategory(
            "الكتلة",
            listOf(
                UnitOption("كيلوغرام", "kg", 1.0),
                UnitOption("غرام", "g", 0.001),
                UnitOption("ملليغرام", "mg", 1e-6),
                UnitOption("طن متري", "t", 1000.0),
                UnitOption("باوند", "lb", 0.45359237),
                UnitOption("أونصة", "oz", 0.0283495231)
            )
        ),
        UnitCategory(
            "الحرارة",
            listOf(
                UnitOption("سيليزي", "°C", 1.0),
                UnitOption("فهرنهايت", "°F", 1.0),
                UnitOption("كلفن", "K", 1.0)
            ),
            isTemperature = true
        ),
        UnitCategory(
            "الضغط",
            listOf(
                UnitOption("باسكال", "Pa", 1.0),
                UnitOption("كيلوباسكال", "kPa", 1000.0),
                UnitOption("بار", "bar", 100000.0),
                UnitOption("ضغط جوي", "atm", 101325.0),
                UnitOption("رطل/إنش²", "psi", 6894.75729),
                UnitOption("ملم زئبق", "mmHg", 133.322387)
            )
        ),
        UnitCategory(
            "الطاقة",
            listOf(
                UnitOption("جول", "J", 1.0),
                UnitOption("كيلوجول", "kJ", 1000.0),
                UnitOption("سعرة حرارية", "cal", 4.184),
                UnitOption("كيلوواط·ساعة", "kWh", 3_600_000.0),
                UnitOption("إلكترون فولت", "eV", 1.602176634e-19),
                UnitOption("وحدة حرارية", "BTU", 1055.05585)
            )
        ),
        UnitCategory(
            "القدرة",
            listOf(
                UnitOption("واط", "W", 1.0),
                UnitOption("كيلوواط", "kW", 1000.0),
                UnitOption("ميغاواط", "MW", 1_000_000.0),
                UnitOption("حصان ميكانيكي", "hp", 745.699872)
            )
        ),
        UnitCategory(
            "السرعة",
            listOf(
                UnitOption("متر/ثانية", "m/s", 1.0),
                UnitOption("كم/ساعة", "km/h", 1.0 / 3.6),
                UnitOption("ميل/ساعة", "mph", 0.44704),
                UnitOption("عقدة", "kn", 0.514444),
                UnitOption("ماخ", "Mach", 343.0)
            )
        ),
        UnitCategory(
            "المساحة",
            listOf(
                UnitOption("متر مربع", "m²", 1.0),
                UnitOption("كيلومتر مربع", "km²", 1_000_000.0),
                UnitOption("هكتار", "ha", 10_000.0),
                UnitOption("دونم", "dunam", 1000.0),
                UnitOption("قدم مربع", "ft²", 0.09290304)
            )
        ),
        UnitCategory(
            "الحجم",
            listOf(
                UnitOption("لتر", "L", 1.0),
                UnitOption("ملليلتر", "mL", 0.001),
                UnitOption("متر مكعب", "m³", 1000.0),
                UnitOption("غالون أمريكي", "gal", 3.785411784)
            )
        ),
        UnitCategory(
            "الزمن",
            listOf(
                UnitOption("ثانية", "s", 1.0),
                UnitOption("دقيقة", "min", 60.0),
                UnitOption("ساعة", "h", 3600.0),
                UnitOption("يوم", "d", 86400.0),
                UnitOption("أسبوع", "wk", 604800.0)
            )
        ),
        UnitCategory(
            "البيانات",
            listOf(
                UnitOption("بايت", "B", 1.0),
                UnitOption("كيلوبايت", "KB", 1024.0),
                UnitOption("ميغابايت", "MB", 1048576.0),
                UnitOption("غيغابايت", "GB", 1073741824.0),
                UnitOption("تيرابايت", "TB", 1099511627776.0)
            )
        ),
        UnitCategory(
            "الزاوية",
            listOf(
                UnitOption("درجة", "°", 1.0),
                UnitOption("راديان", "rad", 180.0 / PI),
                UnitOption("غراد", "grad", 0.9)
            )
        )
    )

    fun convert(value: Double, category: UnitCategory, fromIdx: Int, toIdx: Int): Double {
        val from = category.units.getOrNull(fromIdx) ?: return Double.NaN
        val to = category.units.getOrNull(toIdx) ?: return Double.NaN
        if (category.isTemperature) {
            val celsius = when (from.symbol) {
                "°C" -> value
                "°F" -> (value - 32.0) * 5.0 / 9.0
                "K" -> value - 273.15
                else -> value
            }
            return when (to.symbol) {
                "°C" -> celsius
                "°F" -> celsius * 9.0 / 5.0 + 32.0
                "K" -> celsius + 273.15
                else -> celsius
            }
        }
        return value * from.factorToBase / to.factorToBase
    }
}
