package com.example.math

import java.util.Locale
import kotlin.math.*

object ScientificMathEngine {

    fun evaluate(
        expression: String,
        angleUnit: String = "DEG",
        decimalPlaces: Int = 6,
        ans: Double = 0.0,
        vars: Map<String, Double> = emptyMap()
    ): String {
        val value = evaluateDouble(expression, angleUnit, ans, vars) ?: return "خطأ"
        if (value.isNaN() || value.isInfinite()) return "خطأ رياضي"
        return formatResult(value, decimalPlaces)
    }

    fun evaluateDouble(
        expression: String,
        angleUnit: String = "DEG",
        ans: Double = 0.0,
        vars: Map<String, Double> = emptyMap()
    ): Double? {
        if (expression.isBlank()) return null
        return try {
            var sanitized = expression
                .replace("×10^(", "*10^(")
                .replace("×10^", "*10^")
                .replace("×", "*")
                .replace("÷", "/")
                .replace("−", "-")
                .replace("π", "PI")
                .replace("φ", "PHI")
                .replace("√(", "sqrt(")
                .replace("∛(", "cbrt(")
                .replace("sin⁻¹(", "asin(")
                .replace("cos⁻¹(", "acos(")
                .replace("tan⁻¹(", "atan(")
                .replace("sinh⁻¹(", "asinh(")
                .replace("cosh⁻¹(", "acosh(")
                .replace("tanh⁻¹(", "atanh(")
                .replace("Ans", "($ans)")
                .replace("ANS", "($ans)")

            vars.forEach { (k, v) ->
                sanitized = sanitized.replace(Regex("\\b$k\\b"), "($v)")
            }
            evaluateExpression(sanitized, angleUnit)
        } catch (_: Exception) {
            null
        }
    }

    fun formatResult(value: Double, places: Int): String {
        if (value.isNaN() || value.isInfinite()) return "خطأ رياضي"
        val clean = if (abs(value) < 1e-12) 0.0 else value
        if (abs(clean - clean.roundToLong()) < 1e-10 && abs(clean) < 1e15) {
            return clean.roundToLong().toString()
        }
        val safePlaces = places.coerceIn(1, 12)
        val formatted = String.format(Locale.US, "%.${safePlaces}f", clean)
        return if (formatted.contains(".")) {
            formatted.trimEnd('0').trimEnd('.')
        } else {
            formatted
        }
    }

    fun toFractionString(value: Double, mixed: Boolean = false, maxDenominator: Int = 10000): String? {
        if (value.isNaN() || value.isInfinite()) return null
        if (abs(value - value.roundToLong()) < 1e-9) return "${value.roundToLong()}"
        val sign = if (value < 0) "-" else ""
        val x = abs(value)
        var h1 = 1L; var h2 = 0L
        var k1 = 0L; var k2 = 1L
        var b = x
        for (i in 0 until 24) {
            val a = floor(b).toLong()
            val auxH = h1; h1 = a * h1 + h2; h2 = auxH
            val auxK = k1; k1 = a * k1 + k2; k2 = auxK
            if (k1 > maxDenominator) {
                h1 = h2; k1 = k2
                break
            }
            val frac = b - a
            if (frac < 1e-10) break
            b = 1.0 / frac
        }
        if (k1 <= 1L) return null
        if (abs(x - h1.toDouble() / k1.toDouble()) >= 1e-6) return null
        if (mixed && h1 > k1) {
            val whole = h1 / k1
            val rem = h1 % k1
            return "$sign$whole $rem/$k1"
        }
        return "$sign$h1/$k1"
    }

    fun toDmsString(value: Double): String {
        val sign = if (value < 0) "-" else ""
        val absVal = abs(value)
        val deg = floor(absVal).toInt()
        val minFloat = (absVal - deg) * 60.0
        val min = floor(minFloat).toInt()
        val sec = ((minFloat - min) * 60.0)
        return String.format(Locale.US, "%s%d° %02d' %.2f\"", sign, deg, min, sec)
    }

    fun toEngineeringString(value: Double, places: Int = 4): String {
        if (value == 0.0) return "0 × 10⁰"
        val exp3 = (floor(log10(abs(value)) / 3.0) * 3.0).toInt()
        val mantissa = value / 10.0.pow(exp3)
        return "${formatResult(mantissa, places)}×10^$exp3"
    }

    private fun evaluateExpression(expr: String, angleUnit: String): Double {
        val rawTokens = tokenize(expr)
        val tokens = insertImplicitMultiplication(rawTokens)
        val rpn = toRPN(tokens)
        return evalRPN(rpn, angleUnit)
    }

    private fun tokenize(expr: String): List<String> {
        val tokens = mutableListOf<String>()
        val sb = StringBuilder()
        var i = 0
        while (i < expr.length) {
            val c = expr[i]
            if (c.isWhitespace()) {
                i++
                continue
            }
            if (c.isDigit() || c == '.') {
                sb.clear()
                while (i < expr.length && (expr[i].isDigit() || expr[i] == '.')) {
                    sb.append(expr[i])
                    i++
                }
                tokens.add(sb.toString())
                continue
            }
            if (c.isLetter()) {
                sb.clear()
                while (i < expr.length && expr[i].isLetterOrDigit()) {
                    sb.append(expr[i])
                    i++
                }
                tokens.add(sb.toString())
                continue
            }
            if (c == '-' && (tokens.isEmpty() || tokens.last() in listOf("+", "-", "*", "/", "^", "(", ","))) {
                tokens.add("u-")
                i++
                continue
            }
            tokens.add(c.toString())
            i++
        }
        return tokens
    }

    private fun isValueToken(token: String): Boolean {
        return token.toDoubleOrNull() != null ||
            token == "PI" || token == "E" || token == "e" || token == "PHI" ||
            token == ")" || token == "!"
    }

    private fun isFunctionOrOpenOrConst(token: String): Boolean {
        return token == "(" || token == "PI" || token == "E" || token == "e" || token == "PHI" ||
            (token.isNotEmpty() && token[0].isLetter() && token != "u-")
    }

    private fun insertImplicitMultiplication(tokens: List<String>): List<String> {
        if (tokens.isEmpty()) return tokens
        val out = mutableListOf<String>()
        for (i in tokens.indices) {
            val cur = tokens[i]
            if (i > 0) {
                val prev = tokens[i - 1]
                if (isValueToken(prev) && (isFunctionOrOpenOrConst(cur) || (prev == ")" && cur.toDoubleOrNull() != null))) {
                    out.add("*")
                }
            }
            out.add(cur)
        }
        return out
    }

    private fun isFunction(token: String): Boolean {
        return token !in listOf("PI", "E", "e", "PHI", "u-", "+", "-", "*", "/", "^", "%", "!", "(", ")", ",") &&
            token.toDoubleOrNull() == null &&
            token.isNotEmpty() &&
            token[0].isLetter()
    }

    private fun precedence(op: String): Int {
        return when (op) {
            "+", "-" -> 1
            "*", "/", "%" -> 2
            "^" -> 3
            "u-" -> 4
            "!" -> 5
            else -> if (isFunction(op)) 6 else 0
        }
    }

    private fun toRPN(tokens: List<String>): List<String> {
        val output = mutableListOf<String>()
        val stack = mutableListOf<String>()
        for (token in tokens) {
            when {
                token.toDoubleOrNull() != null || token == "PI" || token == "E" || token == "e" || token == "PHI" -> {
                    output.add(token)
                }
                isFunction(token) -> stack.add(token)
                token == "," -> {
                    while (stack.isNotEmpty() && stack.last() != "(") {
                        output.add(stack.removeAt(stack.size - 1))
                    }
                }
                token == "(" -> stack.add(token)
                token == ")" -> {
                    while (stack.isNotEmpty() && stack.last() != "(") {
                        output.add(stack.removeAt(stack.size - 1))
                    }
                    if (stack.isNotEmpty() && stack.last() == "(") stack.removeAt(stack.size - 1)
                    if (stack.isNotEmpty() && isFunction(stack.last())) output.add(stack.removeAt(stack.size - 1))
                }
                token == "!" -> output.add("!")
                precedence(token) > 0 -> {
                    while (stack.isNotEmpty() && stack.last() != "(" &&
                        (precedence(stack.last()) > precedence(token) ||
                            (precedence(stack.last()) == precedence(token) && token != "^" && token != "u-"))
                    ) {
                        output.add(stack.removeAt(stack.size - 1))
                    }
                    stack.add(token)
                }
            }
        }
        while (stack.isNotEmpty()) {
            val top = stack.removeAt(stack.size - 1)
            if (top != "(" && top != ")") output.add(top)
        }
        return output
    }

    private fun evalRPN(rpn: List<String>, angleUnit: String): Double {
        val stack = mutableListOf<Double>()
        for (token in rpn) {
            when {
                token.toDoubleOrNull() != null -> stack.add(token.toDouble())
                token == "PI" -> stack.add(PI)
                token == "E" || token == "e" -> stack.add(E)
                token == "PHI" -> stack.add(1.618033988749895)
                token == "u-" -> stack.add(-stack.removeAt(stack.lastIndex))
                token == "!" -> stack.add(gammaFactorial(stack.removeAt(stack.lastIndex)))
                token in listOf("+", "-", "*", "/", "^", "%") -> {
                    val b = stack.removeAt(stack.lastIndex)
                    val a = stack.removeAt(stack.lastIndex)
                    stack.add(
                        when (token) {
                            "+" -> a + b
                            "-" -> a - b
                            "*" -> a * b
                            "/" -> a / b
                            "%" -> a % b
                            "^" -> a.pow(b)
                            else -> 0.0
                        }
                    )
                }
                else -> {
                    when (token.lowercase()) {
                        "nthroot" -> {
                            val x = stack.removeAt(stack.lastIndex)
                            val n = stack.removeAt(stack.lastIndex)
                            stack.add(x.pow(1.0 / n))
                        }
                        "logbase" -> {
                            val x = stack.removeAt(stack.lastIndex)
                            val base = stack.removeAt(stack.lastIndex)
                            stack.add(ln(x) / ln(base))
                        }
                        else -> {
                            val a = stack.removeAt(stack.lastIndex)
                            val rad = when (angleUnit) {
                                "DEG" -> Math.toRadians(a)
                                "GRAD" -> a * PI / 200.0
                                else -> a
                            }
                            fun fromRad(v: Double): Double = when (angleUnit) {
                                "DEG" -> Math.toDegrees(v)
                                "GRAD" -> v * 200.0 / PI
                                else -> v
                            }
                            val res = when (token.lowercase()) {
                                "sin" -> sin(rad)
                                "cos" -> cos(rad)
                                "tan" -> tan(rad)
                                "asin" -> fromRad(asin(a))
                                "acos" -> fromRad(acos(a))
                                "atan" -> fromRad(atan(a))
                                "sinh" -> sinh(a)
                                "cosh" -> cosh(a)
                                "tanh" -> tanh(a)
                                "asinh" -> asinh(a)
                                "acosh" -> acosh(a)
                                "atanh" -> atanh(a)
                                "ln" -> ln(a)
                                "log" -> log10(a)
                                "sqrt" -> sqrt(a)
                                "cbrt" -> cbrt(a)
                                "exp" -> exp(a)
                                "abs" -> abs(a)
                                "fact" -> gammaFactorial(a)
                                else -> throw IllegalArgumentException("Unknown function $token")
                            }
                            stack.add(res)
                        }
                    }
                }
            }
        }
        return stack.last()
    }

    private fun gammaFactorial(x: Double): Double {
        if (x < 0 || x > 170) return Double.NaN
        val n = x.toInt()
        if (abs(x - n) < 1e-10) {
            var res = 1.0
            for (i in 2..n) res *= i
            return res
        }
        return Double.NaN
    }
}
