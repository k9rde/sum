package com.example.math

import kotlin.math.*

data class EquationSolution(
    val solutions: List<String>,
    val steps: List<String>
)

object EquationSolver {

    private fun f(v: Double, places: Int) = ScientificMathEngine.formatResult(v, places)

    fun solveQuadratic(a: Double, b: Double, c: Double, places: Int = 6): List<String> =
        solveQuadraticDetailed(a, b, c, places).solutions

    fun solveQuadraticDetailed(a: Double, b: Double, c: Double, places: Int = 6): EquationSolution {
        if (abs(a) < 1e-12) {
            if (abs(b) < 1e-12) {
                val msg = if (abs(c) < 1e-12) "عدد لا نهائي من الحلول (0 = 0)" else "لا توجد حلول صالحة"
                return EquationSolution(listOf(msg), listOf("المعاملات a = 0 و b = 0"))
            }
            val x = -c / b
            return EquationSolution(
                solutions = listOf("x = ${f(x, places)}"),
                steps = listOf(
                    "بما أن a = 0 فالمعادلة خطية: ${f(b, places)}x + ${f(c, places)} = 0",
                    "x = -(${f(c, places)}) / (${f(b, places)}) = ${f(x, places)}"
                )
            )
        }
        val delta = b * b - 4.0 * a * c
        val steps = mutableListOf(
            "المعادلة: ${f(a, places)}x² + ${f(b, places)}x + ${f(c, places)} = 0",
            "حساب المميز: Δ = b² - 4ac = (${f(b, places)})² - 4(${f(a, places)})(${f(c, places)}) = ${f(delta, places)}"
        )
        return when {
            delta > 1e-12 -> {
                val sqrtD = sqrt(delta)
                val x1 = (-b + sqrtD) / (2.0 * a)
                val x2 = (-b - sqrtD) / (2.0 * a)
                steps.add("بما أن Δ > 0 يوجد جذران حقيقيان مختلفان:")
                steps.add("x₁ = (-b + √Δ) / 2a = ${f(x1, places)}")
                steps.add("x₂ = (-b - √Δ) / 2a = ${f(x2, places)}")
                EquationSolution(listOf("x₁ = ${f(x1, places)}", "x₂ = ${f(x2, places)}"), steps)
            }
            abs(delta) <= 1e-12 -> {
                val x = -b / (2.0 * a)
                steps.add("بما أن Δ = 0 يوجد جذر حقيقي مكرر: x = -b / 2a = ${f(x, places)}")
                EquationSolution(listOf("جذر مكرر: x = ${f(x, places)}"), steps)
            }
            else -> {
                val real = -b / (2.0 * a)
                val imag = sqrt(-delta) / abs(2.0 * a)
                val rStr = f(real, places)
                val iStr = f(imag, places)
                steps.add("بما أن Δ < 0 فالجذور مركبة مترافقة:")
                steps.add("الجزء الحقيقي = -b / 2a = $rStr")
                steps.add("الجزء التخيلي = √|Δ| / |2a| = $iStr")
                EquationSolution(listOf("x₁ = $rStr + ${iStr}i", "x₂ = $rStr - ${iStr}i"), steps)
            }
        }
    }

    fun solveCubic(a: Double, b: Double, c: Double, d: Double, places: Int = 6): List<String> =
        solveCubicDetailed(a, b, c, d, places).solutions

    fun solveCubicDetailed(a: Double, b: Double, c: Double, d: Double, places: Int = 6): EquationSolution {
        if (abs(a) < 1e-12) return solveQuadraticDetailed(b, c, d, places)
        val A = b / a
        val B = c / a
        val C = d / a
        val p = B - A * A / 3.0
        val q = (2.0 * A * A * A) / 27.0 - (A * B) / 3.0 + C
        val disc = (q * q) / 4.0 + (p * p * p) / 27.0
        val shift = -A / 3.0

        val steps = mutableListOf(
            "القسمة على معامل x³ للحصول على: x³ + ${f(A, places)}x² + ${f(B, places)}x + ${f(C, places)} = 0",
            "التحويل للتكعيبية المختزلة (x = t - A/3): p = ${f(p, places)} ، q = ${f(q, places)}",
            "مميّز كاردانو: Δ = (q/2)² + (p/3)³ = ${f(disc, places)}"
        )

        return when {
            disc > 1e-12 -> {
                val sqrtDisc = sqrt(disc)
                val u = cbrt(-q / 2.0 + sqrtDisc)
                val v = cbrt(-q / 2.0 - sqrtDisc)
                val x1 = u + v + shift
                val realPart = -(u + v) / 2.0 + shift
                val imagPart = abs(u - v) * sqrt(3.0) / 2.0
                val rStr = f(realPart, places)
                val iStr = f(imagPart, places)
                steps.add("جذر حقيقي واحد وجذران مركبان مترافقان عبر صيغة كاردانو")
                EquationSolution(
                    listOf("x₁ = ${f(x1, places)}", "x₂ = $rStr + ${iStr}i", "x₃ = $rStr - ${iStr}i"),
                    steps
                )
            }
            abs(disc) <= 1e-12 -> {
                if (abs(q) < 1e-12) {
                    steps.add("p = 0 و q = 0 ← جذر ثلاثي مكرر")
                    EquationSolution(listOf("جذر ثلاثي: x = ${f(shift, places)}"), steps)
                } else {
                    val u = cbrt(-q / 2.0)
                    val x1 = 2.0 * u + shift
                    val x2 = -u + shift
                    steps.add("Δ = 0 ← جذر مفرد وجذر مكرر")
                    EquationSolution(
                        listOf("x₁ = ${f(x1, places)}", "x₂ = x₃ = ${f(x2, places)}"),
                        steps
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
                steps.add("Δ < 0 ← ثلاثة جذور حقيقية باستخدام الحل المثلثي (Viète)")
                EquationSolution(
                    listOf("x₁ = ${f(x1, places)}", "x₂ = ${f(x2, places)}", "x₃ = ${f(x3, places)}"),
                    steps
                )
            }
        }
    }

    fun solve2x2(a1: Double, b1: Double, c1: Double, a2: Double, b2: Double, c2: Double, places: Int = 6): List<String> =
        solve2x2Detailed(a1, b1, c1, a2, b2, c2, places).solutions

    fun solve2x2Detailed(a1: Double, b1: Double, c1: Double, a2: Double, b2: Double, c2: Double, places: Int = 6): EquationSolution {
        val det = a1 * b2 - a2 * b1
        val dx = c1 * b2 - c2 * b1
        val dy = a1 * c2 - a2 * c1
        val steps = mutableListOf(
            "قاعدة كرامر: المحدد العام D = (${f(a1, places)})(${f(b2, places)}) - (${f(a2, places)})(${f(b1, places)}) = ${f(det, places)}"
        )
        if (abs(det) < 1e-12) {
            steps.add("بما أن D = 0 فالنظام لا يملك حلاً وحيداً")
            return EquationSolution(listOf("النظام ليس له حل فريد (المحدد = 0)"), steps)
        }
        val x = dx / det
        val y = dy / det
        steps.add("Dx = ${f(dx, places)} ← x = Dx / D = ${f(x, places)}")
        steps.add("Dy = ${f(dy, places)} ← y = Dy / D = ${f(y, places)}")
        return EquationSolution(listOf("x = ${f(x, places)}", "y = ${f(y, places)}"), steps)
    }

    fun solve3x3(matrix: Array<DoubleArray>, places: Int = 6): List<String> =
        solveLinearSystemDetailed(matrix, listOf("x", "y", "z"), places).solutions

    fun solve3x3Detailed(matrix: Array<DoubleArray>, places: Int = 6): EquationSolution =
        solveLinearSystemDetailed(matrix, listOf("x", "y", "z"), places)

    fun solve4x4Detailed(matrix: Array<DoubleArray>, places: Int = 6): EquationSolution =
        solveLinearSystemDetailed(matrix, listOf("x₁", "x₂", "x₃", "x₄"), places)

    private fun solveLinearSystemDetailed(
        matrix: Array<DoubleArray>,
        varNames: List<String>,
        places: Int
    ): EquationSolution {
        val n = varNames.size
        val a = Array(n) { r -> DoubleArray(n + 1) { c -> matrix[r][c] } }
        val steps = mutableListOf("تطبيق الحذف الغاوسي مع التبديل الجزئي (${n}×$n):")

        for (i in 0 until n) {
            var maxEl = abs(a[i][i])
            var maxRow = i
            for (k in i + 1 until n) {
                if (abs(a[k][i]) > maxEl) {
                    maxEl = abs(a[k][i])
                    maxRow = k
                }
            }
            if (maxRow != i) {
                val temp = a[i]; a[i] = a[maxRow]; a[maxRow] = temp
                steps.add("تبديل الصف ${i + 1} بالصف ${maxRow + 1} لاختيار أكبر محور")
            }
            if (abs(a[i][i]) < 1e-12) {
                steps.add("المحور في العمود ${i + 1} يساوي صفراً ← مصفوفة مفردة")
                return EquationSolution(listOf("النظام ليس له حل فريد (مصفوفة مفردة)"), steps)
            }
            for (k in i + 1 until n) {
                val factor = -a[k][i] / a[i][i]
                for (j in i..n) {
                    a[k][j] = if (i == j) 0.0 else a[k][j] + factor * a[i][j]
                }
                if (abs(factor) > 1e-12) {
                    steps.add("تصفير العنصر (${k + 1},${i + 1}): الصف ${k + 1} ← الصف ${k + 1} + (${f(factor, 3)}) × الصف ${i + 1}")
                }
            }
        }
        val x = DoubleArray(n)
        for (i in n - 1 downTo 0) {
            x[i] = a[i][n]
            for (j in i + 1 until n) x[i] -= a[i][j] * x[j]
            x[i] /= a[i][i]
        }
        steps.add("التعويض الخلفي لإيجاد قيم المتغيرات:")
        val sols = varNames.indices.map { i -> "${varNames[i]} = ${f(x[i], places)}" }
        steps.addAll(sols)
        return EquationSolution(sols, steps)
    }

    // Solve Quadratic Inequality: ax^2 + bx + c [> | >= | < | <=] 0
    fun solveQuadraticInequality(a: Double, b: Double, c: Double, op: String, places: Int = 6): EquationSolution {
        if (abs(a) < 1e-12) {
            if (abs(b) < 1e-12) {
                val ok = when (op) {
                    ">" -> c > 0
                    ">=" -> c >= 0
                    "<" -> c < 0
                    else -> c <= 0
                }
                val res = if (ok) "x ∈ ℝ (جميع الأعداد الحقيقية)" else "∅ (مجموعة الحل فارغة)"
                return EquationSolution(listOf(res), listOf("المتباينة الثابتة: ${f(c, places)} $op 0"))
            }
            val root = -c / b
            val rStr = f(root, places)
            val greater = (b > 0 && (op == ">" || op == ">=")) || (b < 0 && (op == "<" || op == "<="))
            val closed = op == ">=" || op == "<="
            val interval = if (greater) {
                if (closed) "[$rStr, ∞)" else "($rStr, ∞)"
            } else {
                if (closed) "(-∞, $rStr]" else "(-∞, $rStr)"
            }
            return EquationSolution(listOf("x ∈ $interval"), listOf("الجذر الخطي: x = $rStr", "فحص إشارة (${f(b, places)}x + ${f(c, places)}) يعطي: $interval"))
        }

        val disc = b * b - 4.0 * a * c
        val wantPositive = op == ">" || op == ">="
        val inclusive = op == ">=" || op == "<="
        val openBr = if (inclusive) "[" else "("
        val closeBr = if (inclusive) "]" else ")"

        if (disc < -1e-12) {
            val allMatch = (a > 0 && wantPositive) || (a < 0 && !wantPositive)
            val ans = if (allMatch) "x ∈ ℝ" else "∅ (لا يوجد حل)"
            return EquationSolution(
                listOf(ans),
                listOf("المميز Δ = ${f(disc, places)} < 0، إشارة الدالة تطابق إشارة a = ${f(a, places)} دائماً")
            )
        }
        if (abs(disc) <= 1e-12) {
            val r = -b / (2.0 * a)
            val rs = f(r, places)
            val sameSign = (a > 0 && wantPositive) || (a < 0 && !wantPositive)
            val ans = when {
                sameSign && inclusive -> "x ∈ ℝ"
                sameSign && !inclusive -> "x ∈ ℝ \\ {$rs}"
                !sameSign && inclusive -> "x ∈ {$rs}"
                else -> "∅ (لا يوجد حل)"
            }
            return EquationSolution(
                listOf(ans),
                listOf("المميز Δ = 0 ← جذر مكرر عند x = $rs", "إشارة المقدار تتبع إشارة a = ${f(a, places)}")
            )
        }

        val sqrtD = sqrt(disc)
        val r1 = minOf((-b - sqrtD) / (2.0 * a), (-b + sqrtD) / (2.0 * a))
        val r2 = maxOf((-b - sqrtD) / (2.0 * a), (-b + sqrtD) / (2.0 * a))
        val s1 = f(r1, places)
        val s2 = f(r2, places)
        val outside = (a > 0 && wantPositive) || (a < 0 && !wantPositive)
        val interval = if (outside) {
            "(-∞, $s1$closeBr ∪ $openBr$s2, ∞)"
        } else {
            "$openBr$s1, $s2$closeBr"
        }
        return EquationSolution(
            listOf("x ∈ $interval"),
            listOf(
                "الجذران: r₁ = $s1 ، r₂ = $s2",
                "خارج الجذرين نفس إشارة a (${if (a > 0) "+" else "-"})، وبينهما عكس إشارة a",
                "فترة الحل: $interval"
            )
        )
    }
}
