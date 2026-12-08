package com.example.math

import java.math.BigDecimal
import java.math.BigInteger
import java.math.MathContext
import java.math.RoundingMode

/**
 * High-Precision Arbitrary-Precision Calculator Engine (20–100 digits)
 * using BigDecimal/BigInteger without IEEE-754 15-digit rounding loss.
 */
object HighPrecisionEngine {

    private const val PI_105 =
        "3.1415926535897932384626433832795028841971693993751058209749445923078164062862089986280348253421170679821480865"
    private const val E_105 =
        "2.7182818284590452353602874713526624977572470936999595749669676277240766303535475945713821785251664274274663919"
    private const val PHI_105 =
        "1.6180339887498948482045868343656381177203091798057628621354486227052604628189024497072072041893911374847540881"

    fun evaluate(
        expression: String,
        digits: Int = 50,
        ansText: String = "0",
        vars: Map<String, Double> = emptyMap()
    ): String? {
        if (expression.isBlank()) return null
        val targetDigits = digits.coerceIn(20, 100)
        val mc = MathContext(targetDigits + 10, RoundingMode.HALF_UP)
        val displayMc = MathContext(targetDigits, RoundingMode.HALF_UP)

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
                .replace("Ans", "($ansText)")
                .replace("ANS", "($ansText)")

            vars.forEach { (k, v) ->
                val vStr = if (v == 0.0) "0" else BigDecimal.valueOf(v).stripTrailingZeros().toPlainString()
                sanitized = sanitized.replace(Regex("\\b$k\\b"), "($vStr)")
            }

            val rawTokens = tokenize(sanitized)
            val tokens = insertImplicitMultiplication(rawTokens)
            val rpn = toRPN(tokens)
            val result = evalRPN(rpn, mc) ?: return null
            formatBigDecimal(result.round(displayMc), targetDigits)
        } catch (_: Exception) {
            null
        }
    }

    private fun formatBigDecimal(bd: BigDecimal, maxDigits: Int): String {
        val stripped = bd.stripTrailingZeros()
        val s = stripped.toPlainString()
        // If clean integer/decimal fits cleanly, return plain string, else engineering/scientific
        return if (s.length <= maxDigits + 6) s else stripped.toString()
    }

    private fun tokenize(expr: String): List<String> {
        val tokens = mutableListOf<String>()
        val sb = StringBuilder()
        var i = 0
        while (i < expr.length) {
            val c = expr[i]
            if (c.isWhitespace()) { i++; continue }
            if (c.isDigit() || c == '.') {
                sb.clear()
                while (i < expr.length && (expr[i].isDigit() || expr[i] == '.')) {
                    sb.append(expr[i]); i++
                }
                tokens.add(sb.toString())
                continue
            }
            if (c.isLetter()) {
                sb.clear()
                while (i < expr.length && expr[i].isLetterOrDigit()) {
                    sb.append(expr[i]); i++
                }
                tokens.add(sb.toString())
                continue
            }
            if (c == '-' && (tokens.isEmpty() || tokens.last() in listOf("+", "-", "*", "/", "^", "(", ",", "u-"))) {
                tokens.add("u-")
                i++
                continue
            }
            tokens.add(c.toString())
            i++
        }
        return tokens
    }

    private fun insertImplicitMultiplication(tokens: List<String>): List<String> {
        val out = mutableListOf<String>()
        for (i in tokens.indices) {
            val cur = tokens[i]
            if (i > 0) {
                val prev = tokens[i - 1]
                val prevVal = prev.toBigDecimalOrNull() != null || prev in listOf("PI", "E", "e", "PHI", ")", "!")
                val curFnOrOpen = cur == "(" || cur in listOf("PI", "E", "e", "PHI") ||
                    (cur.isNotEmpty() && cur[0].isLetter() && cur != "u-")
                val curNumAfterClose = cur.toBigDecimalOrNull() != null && prev in listOf(")", "!", "PI", "E", "e", "PHI")
                if (prevVal && (curFnOrOpen || curNumAfterClose)) out.add("*")
            }
            out.add(cur)
        }
        return out
    }

    private fun isFunction(token: String): Boolean {
        return token !in listOf("PI", "E", "e", "PHI", "u-", "+", "-", "*", "/", "^", "%", "!", "(", ")", ",") &&
            token.toBigDecimalOrNull() == null &&
            token.isNotEmpty() && token[0].isLetter()
    }

    private fun precedence(op: String): Int = when (op) {
        "+", "-" -> 1
        "*", "/", "%" -> 2
        "u-" -> 3
        "^" -> 4
        "!" -> 5
        else -> if (isFunction(op)) 6 else 0
    }

    private fun toRPN(tokens: List<String>): List<String> {
        val output = mutableListOf<String>()
        val stack = mutableListOf<String>()
        for (token in tokens) {
            when {
                token.toBigDecimalOrNull() != null || token in listOf("PI", "E", "e", "PHI") -> output.add(token)
                isFunction(token) -> stack.add(token)
                token == "u-" -> stack.add("u-")
                token == "," -> while (stack.isNotEmpty() && stack.last() != "(") output.add(stack.removeAt(stack.lastIndex))
                token == "(" -> stack.add(token)
                token == ")" -> {
                    while (stack.isNotEmpty() && stack.last() != "(") output.add(stack.removeAt(stack.lastIndex))
                    if (stack.isNotEmpty() && stack.last() == "(") stack.removeAt(stack.lastIndex)
                    if (stack.isNotEmpty() && isFunction(stack.last())) output.add(stack.removeAt(stack.lastIndex))
                }
                token == "!" -> output.add("!")
                precedence(token) > 0 -> {
                    while (stack.isNotEmpty() && stack.last() != "(" &&
                        (precedence(stack.last()) > precedence(token) ||
                            (precedence(stack.last()) == precedence(token) && token != "^"))
                    ) {
                        output.add(stack.removeAt(stack.lastIndex))
                    }
                    stack.add(token)
                }
            }
        }
        while (stack.isNotEmpty()) {
            val top = stack.removeAt(stack.lastIndex)
            if (top != "(" && top != ")") output.add(top)
        }
        return output
    }

    private fun evalRPN(rpn: List<String>, mc: MathContext): BigDecimal? {
        val stack = mutableListOf<BigDecimal>()
        for (token in rpn) {
            when {
                token.toBigDecimalOrNull() != null -> stack.add(BigDecimal(token, mc))
                token == "PI" -> stack.add(BigDecimal(PI_105, mc))
                token == "E" || token == "e" -> stack.add(BigDecimal(E_105, mc))
                token == "PHI" -> stack.add(BigDecimal(PHI_105, mc))
                token == "u-" -> stack.add(stack.removeAt(stack.lastIndex).negate(mc))
                token == "!" -> {
                    val v = stack.removeAt(stack.lastIndex)
                    val n = v.toInt()
                    if (v.compareTo(BigDecimal(n)) != 0 || n < 0 || n > 500) return null
                    var fact = BigInteger.ONE
                    for (k in 2..n) fact = fact.multiply(BigInteger.valueOf(k.toLong()))
                    stack.add(BigDecimal(fact, mc))
                }
                token in listOf("+", "-", "*", "/", "^", "%") -> {
                    val b = stack.removeAt(stack.lastIndex)
                    val a = stack.removeAt(stack.lastIndex)
                    val res = when (token) {
                        "+" -> a.add(b, mc)
                        "-" -> a.subtract(b, mc)
                        "*" -> a.multiply(b, mc)
                        "/" -> if (b.compareTo(BigDecimal.ZERO) == 0) return null else a.divide(b, mc)
                        "%" -> if (b.compareTo(BigDecimal.ZERO) == 0) return null else a.remainder(b, mc)
                        "^" -> bigPow(a, b, mc) ?: return null
                        else -> BigDecimal.ZERO
                    }
                    stack.add(res)
                }
                else -> {
                    // For trig/transcendental in arbitrary precision, delegate sqrt/cbrt/exp/abs natively; fall back to null for Double-only ops
                    when (token.lowercase()) {
                        "sqrt" -> stack.add(bigSqrt(stack.removeAt(stack.lastIndex), mc) ?: return null)
                        "abs" -> stack.add(stack.removeAt(stack.lastIndex).abs(mc))
                        "exp" -> stack.add(bigExp(stack.removeAt(stack.lastIndex), mc) ?: return null)
                        else -> return null
                    }
                }
            }
        }
        return if (stack.size == 1) stack[0] else null
    }

    private fun bigSqrt(x: BigDecimal, mc: MathContext): BigDecimal? {
        if (x < BigDecimal.ZERO) return null
        if (x.compareTo(BigDecimal.ZERO) == 0) return BigDecimal.ZERO
        val two = BigDecimal(2)
        var guess = BigDecimal(kotlin.math.sqrt(x.toDouble().coerceAtLeast(1e-300)), mc)
        if (guess.compareTo(BigDecimal.ZERO) == 0) guess = BigDecimal.ONE
        repeat(12) {
            val next = guess.add(x.divide(guess, mc), mc).divide(two, mc)
            if (next.compareTo(guess) == 0) return next
            guess = next
        }
        return guess
    }

    private fun bigExp(x: BigDecimal, mc: MathContext): BigDecimal? {
        if (x.abs() > BigDecimal(500)) return null
        var sum = BigDecimal.ONE
        var term = BigDecimal.ONE
        val eps = BigDecimal.ONE.movePointLeft(mc.precision)
        for (n in 1..400) {
            term = term.multiply(x, mc).divide(BigDecimal(n), mc)
            sum = sum.add(term, mc)
            if (term.abs() < eps) break
        }
        return sum
    }

    private fun bigPow(a: BigDecimal, b: BigDecimal, mc: MathContext): BigDecimal? {
        val intB = b.toInt()
        if (b.compareTo(BigDecimal(intB)) == 0 && kotlin.math.abs(intB) <= 5000) {
            return if (intB >= 0) {
                a.pow(intB, mc)
            } else {
                if (a.compareTo(BigDecimal.ZERO) == 0) null
                else BigDecimal.ONE.divide(a.pow(-intB, mc), mc)
            }
        }
        return null
    }
}
