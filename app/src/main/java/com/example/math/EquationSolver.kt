package com.example.math

import kotlin.math.*

object EquationSolver {

    fun solveQuadratic(a: Double, b: Double, c: Double, places: Int = 6): List<String> {
        if (abs(a) < 1e-12) {
            if (abs(b) < 1e-12) return listOf("لا توجد حلول صالحة")
            return listOf("x = ${ScientificMathEngine.formatResult(-c / b, places)}")
        }
        val delta = b * b - 4.0 * a * c
        return when {
            delta > 1e-12 -> {
                val x1 = (-b + sqrt(delta)) / (2.0 * a)
                val x2 = (-b - sqrt(delta)) / (2.0 * a)
                listOf(
                    "x₁ = ${ScientificMathEngine.formatResult(x1, places)}",
                    "x₂ = ${ScientificMathEngine.formatResult(x2, places)}"
                )
            }
            abs(delta) <= 1e-12 -> {
                val x = -b / (2.0 * a)
                listOf("جذر مكرر: x = ${ScientificMathEngine.formatResult(x, places)}")
            }
            else -> {
                val real = -b / (2.0 * a)
                val imag = sqrt(-delta) / abs(2.0 * a)
                val rStr = ScientificMathEngine.formatResult(real, places)
                val iStr = ScientificMathEngine.formatResult(imag, places)
                listOf("x₁ = $rStr + ${iStr}i", "x₂ = $rStr - ${iStr}i")
            }
        }
    }

    // Solve Cubic: ax^3 + bx^2 + cx + d = 0
    fun solveCubic(a: Double, b: Double, c: Double, d: Double, places: Int = 6): List<String> {
        if (abs(a) < 1e-12) return solveQuadratic(b, c, d, places)
        val A = b / a
        val B = c / a
        val C = d / a
        val p = B - A * A / 3.0
        val q = (2.0 * A * A * A) / 27.0 - (A * B) / 3.0 + C
        val disc = (q * q) / 4.0 + (p * p * p) / 27.0
        val shift = -A / 3.0

        return when {
            disc > 1e-12 -> {
                val sqrtDisc = sqrt(disc)
                val u = cbrt(-q / 2.0 + sqrtDisc)
                val v = cbrt(-q / 2.0 - sqrtDisc)
                val x1 = u + v + shift
                val realPart = -(u + v) / 2.0 + shift
                val imagPart = abs(u - v) * sqrt(3.0) / 2.0
                val rStr = ScientificMathEngine.formatResult(realPart, places)
                val iStr = ScientificMathEngine.formatResult(imagPart, places)
                listOf(
                    "x₁ = ${ScientificMathEngine.formatResult(x1, places)}",
                    "x₂ = $rStr + ${iStr}i",
                    "x₃ = $rStr - ${iStr}i"
                )
            }
            abs(disc) <= 1e-12 -> {
                if (abs(q) < 1e-12) {
                    listOf("جذر ثلاثي: x = ${ScientificMathEngine.formatResult(shift, places)}")
                } else {
                    val u = cbrt(-q / 2.0)
                    val x1 = 2.0 * u + shift
                    val x2 = -u + shift
                    listOf(
                        "x₁ = ${ScientificMathEngine.formatResult(x1, places)}",
                        "x₂ = x₃ = ${ScientificMathEngine.formatResult(x2, places)}"
                    )
                }
            }
            else -> {
                val r = sqrt(-p * p * p / 27.0)
                val phi = acos((-q / 2.0 / r).coerceIn(-1.0, 1.0))
                val t = 2.0 * sqrt(-p / 3.0)
                val x1 = t * cos(phi / 3.0) + shift
                val x2 = t * cos((phi + 2.0 * PI) / 3.0) + shift
                val x3 = t * cos((phi + 4.0 * PI) / 3.0) + shift
                listOf(
                    "x₁ = ${ScientificMathEngine.formatResult(x1, places)}",
                    "x₂ = ${ScientificMathEngine.formatResult(x2, places)}",
                    "x₃ = ${ScientificMathEngine.formatResult(x3, places)}"
                )
            }
        }
    }

    fun solve2x2(a1: Double, b1: Double, c1: Double, a2: Double, b2: Double, c2: Double, places: Int = 6): List<String> {
        val det = a1 * b2 - a2 * b1
        if (abs(det) < 1e-12) return listOf("النظام ليس له حل فريد (المحدد = 0)")
        val x = (c1 * b2 - c2 * b1) / det
        val y = (a1 * c2 - a2 * c1) / det
        return listOf(
            "x = ${ScientificMathEngine.formatResult(x, places)}",
            "y = ${ScientificMathEngine.formatResult(y, places)}"
        )
    }

    fun solve3x3(matrix: Array<DoubleArray>, places: Int = 6): List<String> {
        val n = 3
        val a = Array(n) { r -> DoubleArray(n + 1) { c -> matrix[r][c] } }
        for (i in 0 until n) {
            var maxEl = abs(a[i][i])
            var maxRow = i
            for (k in i + 1 until n) {
                if (abs(a[k][i]) > maxEl) {
                    maxEl = abs(a[k][i])
                    maxRow = k
                }
            }
            val temp = a[i]; a[i] = a[maxRow]; a[maxRow] = temp
            if (abs(a[i][i]) < 1e-12) return listOf("النظام ليس له حل فريد (مصفوفة مفردة)")
            for (k in i + 1 until n) {
                val factor = -a[k][i] / a[i][i]
                for (j in i..n) {
                    a[k][j] = if (i == j) 0.0 else a[k][j] + factor * a[i][j]
                }
            }
        }
        val x = DoubleArray(n)
        for (i in n - 1 downTo 0) {
            x[i] = a[i][n]
            for (j in i + 1 until n) x[i] -= a[i][j] * x[j]
            x[i] /= a[i][i]
        }
        return listOf(
            "x = ${ScientificMathEngine.formatResult(x[0], places)}",
            "y = ${ScientificMathEngine.formatResult(x[1], places)}",
            "z = ${ScientificMathEngine.formatResult(x[2], places)}"
        )
    }
}
