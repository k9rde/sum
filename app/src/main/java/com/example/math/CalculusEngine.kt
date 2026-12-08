package com.example.math

import java.math.BigDecimal

object CalculusEngine {

    fun definiteIntegral(funcStr: String, a: Double, b: Double, n: Int = 1000, angleUnit: String = "DEG"): Double {
        if (funcStr.isBlank() || a.isNaN() || b.isNaN() || n <= 0) return Double.NaN
        if (a == b) return 0.0
        val nEven = if (n % 2 == 0) n else n + 1
        val h = (b - a) / nEven
        var sum = evaluateAt(funcStr, a, angleUnit) + evaluateAt(funcStr, b, angleUnit)
        for (i in 1 until nEven) {
            val x = a + i * h
            val fx = evaluateAt(funcStr, x, angleUnit)
            sum += if (i % 2 == 0) 2.0 * fx else 4.0 * fx
        }
        return (h / 3.0) * sum
    }

    fun numericalDerivative(funcStr: String, x: Double, h: Double = 1e-5, angleUnit: String = "DEG"): Double {
        if (funcStr.isBlank() || x.isNaN() || h <= 0.0) return Double.NaN
        val f1 = evaluateAt(funcStr, x + h, angleUnit)
        val f2 = evaluateAt(funcStr, x - h, angleUnit)
        return (f1 - f2) / (2.0 * h)
    }

    fun summation(funcStr: String, start: Int, end: Int, angleUnit: String = "DEG"): Double {
        if (funcStr.isBlank() || end < start || (end - start) > 100_000) return Double.NaN
        var sum = 0.0
        for (x in start..end) {
            sum += evaluateAt(funcStr, x.toDouble(), angleUnit)
        }
        return sum
    }

    private fun evaluateAt(funcStr: String, x: Double, angleUnit: String): Double {
        val xStr = if (x == 0.0) "0" else BigDecimal.valueOf(x).stripTrailingZeros().toPlainString()
        val expr = funcStr.replace(Regex("(?<![a-zA-Z])[xX](?![a-zA-Z])"), "($xStr)")
        return ScientificMathEngine.evaluateDouble(expr, angleUnit) ?: Double.NaN
    }
}
