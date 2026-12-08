package com.example.ai

import android.graphics.Bitmap
import com.example.math.CalculusEngine
import com.example.math.EquationSolver
import com.example.math.GraphingEngine
import com.example.math.HighPrecisionEngine
import com.example.math.ScientificMathEngine
import com.example.math.SymbolicCasEngine
import com.google.android.gms.tasks.Task
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.math.abs

data class PhotoMathSolution(
    val expression: String,
    val finalAnswer: String,
    val explanation: String,
    val steps: List<String>,
    val detectedLines: List<String> = emptyList()
)

sealed interface PhotoMathUiState {
    data object Idle : PhotoMathUiState
    data object Loading : PhotoMathUiState
    data class Success(val solution: PhotoMathSolution) : PhotoMathUiState
    data class Error(val message: String) : PhotoMathUiState
}

object PhotoMathSolver {

    private suspend fun <T> Task<T>.awaitResult(): T = suspendCancellableCoroutine { cont ->
        addOnSuccessListener { result ->
            if (cont.isActive) cont.resume(result)
        }
        addOnFailureListener { err ->
            if (cont.isActive) cont.resumeWithException(err)
        }
        addOnCanceledListener {
            if (cont.isActive) cont.cancel()
        }
    }

    suspend fun scanAndSolveFromImage(
        bitmap: Bitmap,
        angleUnit: String = "DEG",
        decimalPlaces: Int = 6
    ): PhotoMathSolution {
        val rawText = withContext(Dispatchers.IO) {
            val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
            try {
                val inputImage = InputImage.fromBitmap(bitmap, 0)
                val visionText = recognizer.process(inputImage).awaitResult()
                visionText.text
            } finally {
                recognizer.close()
            }
        }

        val candidates = extractCandidateEquations(rawText)
        val bestExpr = candidates.firstOrNull()
            ?: throw IllegalStateException("لم يتم العثور على معادلة واضحة في الصورة. التقط صورة أوضح أو اكتب الصيغة يدوياً للتعديل.")

        return solveLocalMath(
            rawInput = bestExpr,
            angleUnit = angleUnit,
            decimalPlaces = decimalPlaces,
            detectedLines = candidates
        )
    }

    fun extractCandidateEquations(rawText: String): List<String> {
        if (rawText.isBlank()) return emptyList()
        val rawLines = rawText
            .lines()
            .map { normalizeOcrMath(it) }
            .filter { line ->
                line.isNotBlank() &&
                    (line.any { it.isDigit() } || Regex("(?i)(sin|cos|tan|log|ln|sqrt|pi)").containsMatchIn(line)) &&
                    (line.any { it in "+-*/=^()" } ||
                        Regex("(?i)(sin|cos|tan|log|ln|sqrt|\\bd/dx\\b)").containsMatchIn(line) ||
                        line.any { it == 'x' || it == 'X' })
            }
            .distinct()

        // Prefer lines with '=' or multiple operators/functions over lone numbers
        return rawLines.sortedByDescending { scoreMathLine(it) }.take(8)
    }

    private fun scoreMathLine(line: String): Int {
        var score = 0
        if ('=' in line) score += 10
        if ('x' in line || 'X' in line) score += 6
        if (Regex("[+\\-*/^]").containsMatchIn(line)) score += 5
        if (Regex("(?i)(sin|cos|tan|log|ln|sqrt)").containsMatchIn(line)) score += 4
        if (line.length in 3..64) score += 2
        return score
    }

    fun normalizeOcrMath(raw: String): String {
        var s = raw.trim()
        // Convert Arabic-Indic / Eastern Arabic digits to Western digits
        val arabicDigits = "٠١٢٣٤٥٦٧٨٩"
        val persianDigits = "۰۱۲۳۴۵۶۷۸۹"
        val sb = StringBuilder(s.length)
        for (ch in s) {
            val aIdx = arabicDigits.indexOf(ch)
            val pIdx = persianDigits.indexOf(ch)
            when {
                aIdx >= 0 -> sb.append(('0'.code + aIdx).toChar())
                pIdx >= 0 -> sb.append(('0'.code + pIdx).toChar())
                ch == '×' || ch == '✕' || ch == '•' || ch == '·' -> sb.append('*')
                ch == '÷' -> sb.append('/')
                ch == '−' || ch == '–' || ch == '—' -> sb.append('-')
                ch == '＝' -> sb.append('=')
                ch == '،' -> sb.append(',')
                ch == '²' -> sb.append("^2")
                ch == '³' -> sb.append("^3")
                ch == '⁴' -> sb.append("^4")
                ch == '⁵' -> sb.append("^5")
                ch == '⁶' -> sb.append("^6")
                ch == '⁷' -> sb.append("^7")
                ch == '⁸' -> sb.append("^8")
                ch == '⁹' -> sb.append("^9")
                ch == '⁰' -> sb.append("^0")
                ch == '√' -> sb.append("sqrt")
                ch == 'π' -> sb.append("pi")
                else -> sb.append(ch)
            }
        }
        s = sb.toString()
            .replace(Regex("\\s+"), " ")
            .trim()
        // Convert isolated multiplication "12 x 5" into "12 * 5" without touching "2x + 3" or "x + 5"
        s = s.replace(Regex("(\\d)\\s+[xX]\\s+(\\d)"), "$1 * $2")
        // Strip trailing question mark or dangling trailing '=' like "25 * 4 = ?"
        s = s.replace(Regex("\\s*=\\s*\\??\\s*$"), "").trim()
        return s
    }

    fun solveLocalMath(
        rawInput: String,
        angleUnit: String = "DEG",
        decimalPlaces: Int = 6,
        detectedLines: List<String> = emptyList()
    ): PhotoMathSolution {
        val expr = normalizeOcrMath(rawInput)
        if (expr.isBlank()) {
            return PhotoMathSolution(
                expression = rawInput,
                finalAnswer = "صيغة فارغة",
                explanation = "يرجى كتابة أو مسح معادلة رياضية واضحة.",
                steps = emptyList(),
                detectedLines = detectedLines
            )
        }

        // 1. Symbolic Derivative: d/dx(...)
        val derivMatch = Regex("^d/dx\\((.+)\\)$", RegexOption.IGNORE_CASE).matchEntire(expr)
        if (derivMatch != null) {
            val inner = derivMatch.groupValues[1]
            val cas = SymbolicCasEngine.symbolicDerivative(inner, "x")
            return PhotoMathSolution(
                expression = expr,
                finalAnswer = cas.output,
                explanation = "تم حساب المشتقة الرمزية محلياً بدقة بدون إنترنت",
                steps = cas.steps,
                detectedLines = detectedLines
            )
        }

        // 2. Definite Integral: int(expr, a, b)
        val intMatch = Regex("^int\\((.+),([^,]+),([^,]+)\\)$", RegexOption.IGNORE_CASE).matchEntire(expr)
        if (intMatch != null) {
            val fnExpr = intMatch.groupValues[1].trim()
            val aVal = ScientificMathEngine.evaluateDouble(intMatch.groupValues[2].trim(), angleUnit)
            val bVal = ScientificMathEngine.evaluateDouble(intMatch.groupValues[3].trim(), angleUnit)
            if (aVal != null && bVal != null) {
                val area = CalculusEngine.definiteIntegral(fnExpr, aVal, bVal, 1000, angleUnit)
                val formatted = ScientificMathEngine.formatResult(area, decimalPlaces)
                return PhotoMathSolution(
                    expression = expr,
                    finalAnswer = formatted,
                    explanation = "تم حساب التكامل المحدود عددياً بقاعدة سمبسون محلياً",
                    steps = listOf(
                        "الدالة: f(x) = $fnExpr",
                        "حدود التكامل: من ${ScientificMathEngine.formatResult(aVal, 4)} إلى ${ScientificMathEngine.formatResult(bVal, 4)}",
                        "الناتج العددي = $formatted"
                    ),
                    detectedLines = detectedLines
                )
            }
        }

        // 3. Equation with '='
        if ('=' in expr) {
            val parts = expr.split('=')
            if (parts.size == 2 && parts[0].isNotBlank() && parts[1].isNotBlank()) {
                val lhs = parts[0].trim()
                val rhs = parts[1].trim()
                val hasVarX = Regex("(?<![a-zA-Z])[xX](?![a-zA-Z])").containsMatchIn(expr)
                if (hasVarX) {
                    return solveEquationForX(expr, lhs, rhs, angleUnit, decimalPlaces, detectedLines)
                } else {
                    val lVal = ScientificMathEngine.evaluateDouble(lhs, angleUnit)
                    val rVal = ScientificMathEngine.evaluateDouble(rhs, angleUnit)
                    if (lVal != null && rVal != null && lVal.isFinite() && rVal.isFinite()) {
                        val isTrue = abs(lVal - rVal) < 1e-7
                        val lStr = ScientificMathEngine.formatResult(lVal, decimalPlaces)
                        val rStr = ScientificMathEngine.formatResult(rVal, decimalPlaces)
                        return PhotoMathSolution(
                            expression = expr,
                            finalAnswer = if (isTrue) "معادلة صحيحة ($lStr = $rStr)" else "غير متساوية ($lStr ≠ $rStr)",
                            explanation = if (isTrue) "تم التحقق من تساوي الطرفين محلياً" else "الطرفان غير متساويين بعد الحساب",
                            steps = listOf(
                                "الطرف الأيسر ($lhs) = $lStr",
                                "الطرف الأيمن ($rhs) = $rStr"
                            ),
                            detectedLines = detectedLines
                        )
                    }
                }
            }
        }

        // 4. Algebraic expression containing x (Simplify, Factor, Derivative)
        val hasVarX = Regex("(?<![a-zA-Z])[xX](?![a-zA-Z])").containsMatchIn(expr)
        if (hasVarX) {
            val normalizedCas = expr.replace('X', 'x')
            val simplified = SymbolicCasEngine.expandAndSimplify(normalizedCas)
            val factored = SymbolicCasEngine.factorExpression(normalizedCas)
            val deriv = SymbolicCasEngine.symbolicDerivative(normalizedCas, "x")
            val steps = mutableListOf<String>()
            steps.add("التبسيط الجبري: ${simplified.output}")
            if (!factored.output.contains("غير قابلة") && factored.output != simplified.output) {
                steps.add("التحليل إلى عوامل: ${factored.output}")
            }
            steps.add("المشتقة الأولى f'(x): ${deriv.output}")
            return PhotoMathSolution(
                expression = expr,
                finalAnswer = simplified.output,
                explanation = "تحليل وتبسيط جبري محلي للمتغير x",
                steps = steps,
                detectedLines = detectedLines
            )
        }

        // 5. Standard Arithmetic / Scientific Expression
        val hpResult = HighPrecisionEngine.evaluate(expr, 30)
        val dblVal = ScientificMathEngine.evaluateDouble(expr, angleUnit)
        if (dblVal != null && dblVal.isFinite()) {
            val formatted = hpResult?.takeIf { it.length <= 26 }
                ?: ScientificMathEngine.formatResult(dblVal, decimalPlaces)
            val frac = ScientificMathEngine.toFractionString(dblVal, mixed = false)
            val steps = mutableListOf("تقييم التعبير الرياضي: $expr = $formatted")
            if (frac != null && frac != formatted) {
                steps.add("بصيغة كسر اعتيادي: $frac")
            }
            return PhotoMathSolution(
                expression = expr,
                finalAnswer = formatted,
                explanation = "تم الحساب بدقة عالية محلياً على جهازك (أوفلاين)",
                steps = steps,
                detectedLines = detectedLines
            )
        }

        return PhotoMathSolution(
            expression = expr,
            finalAnswer = "تعذر تحليل الصيغة تلقائياً",
            explanation = "يمكنك تعديل الصيغة في حقل التصحيح أعلاه ثم الضغط على حل.",
            steps = listOf("الصيغة المقروءة: $expr"),
            detectedLines = detectedLines
        )
    }

    private fun solveEquationForX(
        fullExpr: String,
        lhs: String,
        rhs: String,
        angleUnit: String,
        decimalPlaces: Int,
        detectedLines: List<String>
    ): PhotoMathSolution {
        val fExpr = "($lhs)-($rhs)"
        val coeffs = extractCubicCoefficients(fExpr, angleUnit)
        if (coeffs != null) {
            val (a, b, c, d) = coeffs
            val steps = mutableListOf("نقل جميع الحدود إلى طرف واحد: $lhs - ($rhs) = 0")
            return when {
                abs(a) > 1e-7 -> {
                    val sol = EquationSolver.solveCubicDetailed(a, b, c, d, decimalPlaces)
                    PhotoMathSolution(
                        expression = fullExpr,
                        finalAnswer = sol.solutions.joinToString("  |  "),
                        explanation = "معادلة تكعيبية من الدرجة الثالثة تم حلها محلياً",
                        steps = steps + sol.steps,
                        detectedLines = detectedLines
                    )
                }
                abs(b) > 1e-7 -> {
                    val sol = EquationSolver.solveQuadraticDetailed(b, c, d, decimalPlaces)
                    PhotoMathSolution(
                        expression = fullExpr,
                        finalAnswer = sol.solutions.joinToString("  |  "),
                        explanation = "معادلة تربيعية من الدرجة الثانية تم حلها محلياً",
                        steps = steps + sol.steps,
                        detectedLines = detectedLines
                    )
                }
                abs(c) > 1e-7 -> {
                    val xVal = -d / c
                    val xStr = ScientificMathEngine.formatResult(xVal, decimalPlaces)
                    steps.add("المعادلة الخطية: ${ScientificMathEngine.formatResult(c, 4)}x + (${ScientificMathEngine.formatResult(d, 4)}) = 0")
                    steps.add("x = -(${ScientificMathEngine.formatResult(d, 4)}) / (${ScientificMathEngine.formatResult(c, 4)}) = $xStr")
                    PhotoMathSolution(
                        expression = fullExpr,
                        finalAnswer = "x = $xStr",
                        explanation = "معادلة خطية من الدرجة الأولى تم حلها محلياً",
                        steps = steps,
                        detectedLines = detectedLines
                    )
                }
                else -> {
                    val isId = abs(d) < 1e-7
                    PhotoMathSolution(
                        expression = fullExpr,
                        finalAnswer = if (isId) "عدد لا نهائي من الحلول (متطابقة)" else "لا يوجد حل حقيقي",
                        explanation = "تم تبسيط الطرفين واختفاء المتغير x",
                        steps = steps,
                        detectedLines = detectedLines
                    )
                }
            }
        }

        // Non-polynomial numerical root scan in [-25, 25]
        val roots = GraphingEngine.analyze(fExpr, "", -25.0, 25.0, angleUnit).roots
        if (roots.isNotEmpty()) {
            val ans = roots.joinToString(" , ") { "x ≈ ${ScientificMathEngine.formatResult(it, decimalPlaces)}" }
            return PhotoMathSolution(
                expression = fullExpr,
                finalAnswer = ans,
                explanation = "حل عددي محلي للمعادلة ضمن النطاق [-25, 25]",
                steps = listOf(
                    "تكوين دالة الفرق: f(x) = $lhs - ($rhs)",
                    "البحث العددي بالتنصيف عن أصفار f(x) = 0",
                    "الجذور التقريبية: $ans"
                ),
                detectedLines = detectedLines
            )
        }

        return PhotoMathSolution(
            expression = fullExpr,
            finalAnswer = "لم يُعثر على جذر حقيقي في [-25, 25]",
            explanation = "تحقق من الصيغة في مربع التعديل أو جرّب رسم الدالة بيانياً.",
            steps = listOf("الصيغة: $fullExpr"),
            detectedLines = detectedLines
        )
    }

    private data class CubicCoeffs(val a: Double, val b: Double, val c: Double, val d: Double)

    private fun extractCubicCoefficients(fExpr: String, angleUnit: String): CubicCoeffs? {
        val f0 = GraphingEngine.evalAt(fExpr, 0.0, angleUnit) ?: return null
        val f1 = GraphingEngine.evalAt(fExpr, 1.0, angleUnit) ?: return null
        val fm1 = GraphingEngine.evalAt(fExpr, -1.0, angleUnit) ?: return null
        val f2 = GraphingEngine.evalAt(fExpr, 2.0, angleUnit) ?: return null
        val f3 = GraphingEngine.evalAt(fExpr, 3.0, angleUnit) ?: return null
        val fm2 = GraphingEngine.evalAt(fExpr, -2.0, angleUnit) ?: return null

        val d = f0
        val twoB = f1 + fm1 - 2.0 * d
        val b = twoB * 0.5
        val a = (f2 - 2.0 * f1 + d - twoB) / 6.0
        val c = (f1 - fm1) * 0.5 - a

        fun poly(x: Double) = a * x * x * x + b * x * x + c * x + d
        if (abs(poly(3.0) - f3) > 1e-3 || abs(poly(-2.0) - fm2) > 1e-3) {
            return null
        }
        return CubicCoeffs(
            if (abs(a) < 1e-9) 0.0 else a,
            if (abs(b) < 1e-9) 0.0 else b,
            if (abs(c) < 1e-9) 0.0 else c,
            if (abs(d) < 1e-9) 0.0 else d
        )
    }
}
