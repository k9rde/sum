package com.example.math

import kotlin.math.abs
import kotlin.math.roundToLong

sealed class SymExpr {
    data class Num(val value: Double) : SymExpr()
    data class Var(val name: String) : SymExpr()
    data class Neg(val inner: SymExpr) : SymExpr()
    data class Add(val left: SymExpr, val right: SymExpr) : SymExpr()
    data class Sub(val left: SymExpr, val right: SymExpr) : SymExpr()
    data class Mul(val left: SymExpr, val right: SymExpr) : SymExpr()
    data class Div(val left: SymExpr, val right: SymExpr) : SymExpr()
    data class Pow(val base: SymExpr, val exp: SymExpr) : SymExpr()
    data class Fn(val name: String, val arg: SymExpr) : SymExpr()
}

data class CasResult(val output: String, val steps: List<String>)

object SymbolicCasEngine {

    fun symbolicDerivative(expression: String, variable: String = "x"): CasResult {
        return try {
            val ast = parse(expression)
            val deriv = differentiate(ast, variable)
            val simplified = simplify(deriv)
            val formatted = format(simplified)
            CasResult(
                output = formatted,
                steps = listOf(
                    "الدالة الأصلية: f($variable) = ${format(simplify(ast))}",
                    "تطبيق قواعد التفاضل (القوة، السلسلة، الضرب/القسمة)",
                    "المشتقة المبسطة: f'($variable) = $formatted"
                )
            )
        } catch (e: Exception) {
            CasResult("خطأ في الصيغة الرمزية", listOf(e.message ?: "تعذر تحليل التعبير"))
        }
    }

    fun expandAndSimplify(expression: String): CasResult {
        return try {
            val ast = parse(expression)
            val expanded = expand(ast)
            val collected = collectPolynomial(expanded, "x") ?: simplify(expanded)
            val formatted = format(collected)
            CasResult(
                output = formatted,
                steps = listOf(
                    "التعبير الأصلي: $expression",
                    "فك الأقواس وتوزيع الضرب والأسس",
                    "تجميع الحدود المتشابهة: $formatted"
                )
            )
        } catch (e: Exception) {
            CasResult("خطأ في التبسيط", listOf(e.message ?: "تأكد من الأقواس والمتغيرات"))
        }
    }

    fun factorExpression(expression: String): CasResult {
        return try {
            val ast = parse(expression)
            val poly = extractPolynomialCoeffs(expand(ast), "x")
                ?: return CasResult(
                    output = format(simplify(ast)),
                    steps = listOf("التحليل إلى عوامل يدعم كثيرات الحدود من الدرجة 2 و 3 بمتغير x")
                )
            val degree = poly.keys.maxOrNull() ?: 0
            val a = poly[2] ?: 0.0
            val b = poly[1] ?: 0.0
            val c = poly[0] ?: 0.0
            if (degree == 2 && abs(a) > 1e-12) {
                val disc = b * b - 4 * a * c
                if (disc < -1e-12) {
                    return CasResult(
                        output = "${format(collectPolynomial(expand(ast), "x") ?: ast)} (غير قابلة للتحليل الحقيقي)",
                        steps = listOf("المميز Δ = ${fmt(disc)} < 0، لا توجد جذور حقيقية")
                    )
                }
                val r1 = (-b + kotlin.math.sqrt(maxOf(0.0, disc))) / (2 * a)
                val r2 = (-b - kotlin.math.sqrt(maxOf(0.0, disc))) / (2 * a)
                val lead = if (abs(a - 1.0) < 1e-9) "" else if (abs(a + 1.0) < 1e-9) "-" else "${fmt(a)}"
                val factored = "$lead${factorLinear(r1)}${factorLinear(r2)}"
                return CasResult(
                    output = factored,
                    steps = listOf(
                        "الصيغة القياسية: ${fmt(a)}x² + ${fmt(b)}x + ${fmt(c)}",
                        "الجذور: r₁ = ${fmt(r1)} ، r₂ = ${fmt(r2)}",
                        "التحليل: $factored"
                    )
                )
            }
            if (degree == 3) {
                val c3 = poly[3] ?: 0.0
                if (abs(c3) > 1e-12) {
                    // Search integer root candidate in -50..50
                    val intRoot = (-50..50).firstOrNull { r ->
                        val v = c3 * r * r * r + a * r * r + b * r + c
                        abs(v) < 1e-9
                    }
                    if (intRoot != null) {
                        val r = intRoot.toDouble()
                        // Synthetic division by (x - r)
                        val qa = c3
                        val qb = a + qa * r
                        val qc = b + qb * r
                        val innerDisc = qb * qb - 4 * qa * qc
                        val lead = if (abs(qa - 1.0) < 1e-9) "" else fmt(qa)
                        val factored = if (innerDisc >= -1e-12) {
                            val r2 = (-qb + kotlin.math.sqrt(maxOf(0.0, innerDisc))) / (2 * qa)
                            val r3 = (-qb - kotlin.math.sqrt(maxOf(0.0, innerDisc))) / (2 * qa)
                            "$lead${factorLinear(r)}${factorLinear(r2)}${factorLinear(r3)}"
                        } else {
                            "${factorLinear(r)}(${fmt(qa)}x² + ${fmt(qb)}x + ${fmt(qc)})"
                        }
                        return CasResult(
                            output = factored,
                            steps = listOf(
                                "إيجاد جذر صحيح بالتجريب: x = $intRoot",
                                "القسمة التركيبية على ${factorLinear(r)}",
                                "الناتج المحلل: $factored"
                            )
                        )
                    }
                }
            }
            val simplified = format(collectPolynomial(expand(ast), "x") ?: simplify(ast))
            CasResult(simplified, listOf("أبسط صورة جبرية: $simplified"))
        } catch (e: Exception) {
            CasResult("خطأ في التحليل", listOf(e.message ?: "تعذر تحليل المقدار"))
        }
    }

    private fun factorLinear(root: Double): String {
        val clean = if (abs(root) < 1e-10) 0.0 else root
        return when {
            clean == 0.0 -> "x"
            clean > 0 -> "(x - ${fmt(clean)})"
            else -> "(x + ${fmt(-clean)})"
        }
    }

    fun differentiate(expr: SymExpr, v: String): SymExpr = when (expr) {
        is SymExpr.Num -> SymExpr.Num(0.0)
        is SymExpr.Var -> SymExpr.Num(if (expr.name.equals(v, ignoreCase = true)) 1.0 else 0.0)
        is SymExpr.Neg -> SymExpr.Neg(differentiate(expr.inner, v))
        is SymExpr.Add -> SymExpr.Add(differentiate(expr.left, v), differentiate(expr.right, v))
        is SymExpr.Sub -> SymExpr.Sub(differentiate(expr.left, v), differentiate(expr.right, v))
        is SymExpr.Mul -> SymExpr.Add(
            SymExpr.Mul(differentiate(expr.left, v), expr.right),
            SymExpr.Mul(expr.left, differentiate(expr.right, v))
        )
        is SymExpr.Div -> SymExpr.Div(
            SymExpr.Sub(
                SymExpr.Mul(differentiate(expr.left, v), expr.right),
                SymExpr.Mul(expr.left, differentiate(expr.right, v))
            ),
            SymExpr.Pow(expr.right, SymExpr.Num(2.0))
        )
        is SymExpr.Pow -> {
            val du = differentiate(expr.base, v)
            val dv = differentiate(expr.exp, v)
            if (expr.exp is SymExpr.Num || !containsVar(expr.exp, v)) {
                SymExpr.Mul(
                    SymExpr.Mul(expr.exp, SymExpr.Pow(expr.base, SymExpr.Sub(expr.exp, SymExpr.Num(1.0)))),
                    du
                )
            } else if (!containsVar(expr.base, v)) {
                SymExpr.Mul(SymExpr.Mul(expr, SymExpr.Fn("ln", expr.base)), dv)
            } else {
                SymExpr.Mul(
                    expr,
                    SymExpr.Add(
                        SymExpr.Mul(dv, SymExpr.Fn("ln", expr.base)),
                        SymExpr.Mul(expr.exp, SymExpr.Div(du, expr.base))
                    )
                )
            }
        }
        is SymExpr.Fn -> {
            val du = differentiate(expr.arg, v)
            val outer = when (expr.name.lowercase()) {
                "sin" -> SymExpr.Fn("cos", expr.arg)
                "cos" -> SymExpr.Neg(SymExpr.Fn("sin", expr.arg))
                "tan" -> SymExpr.Div(SymExpr.Num(1.0), SymExpr.Pow(SymExpr.Fn("cos", expr.arg), SymExpr.Num(2.0)))
                "exp" -> SymExpr.Fn("exp", expr.arg)
                "ln" -> SymExpr.Div(SymExpr.Num(1.0), expr.arg)
                "log" -> SymExpr.Div(SymExpr.Num(1.0), SymExpr.Mul(expr.arg, SymExpr.Fn("ln", SymExpr.Num(10.0))))
                "sqrt" -> SymExpr.Div(SymExpr.Num(1.0), SymExpr.Mul(SymExpr.Num(2.0), SymExpr.Fn("sqrt", expr.arg)))
                "sinh" -> SymExpr.Fn("cosh", expr.arg)
                "cosh" -> SymExpr.Fn("sinh", expr.arg)
                else -> SymExpr.Num(0.0)
            }
            SymExpr.Mul(outer, du)
        }
    }

    private fun containsVar(e: SymExpr, v: String): Boolean = when (e) {
        is SymExpr.Num -> false
        is SymExpr.Var -> e.name.equals(v, ignoreCase = true)
        is SymExpr.Neg -> containsVar(e.inner, v)
        is SymExpr.Add -> containsVar(e.left, v) || containsVar(e.right, v)
        is SymExpr.Sub -> containsVar(e.left, v) || containsVar(e.right, v)
        is SymExpr.Mul -> containsVar(e.left, v) || containsVar(e.right, v)
        is SymExpr.Div -> containsVar(e.left, v) || containsVar(e.right, v)
        is SymExpr.Pow -> containsVar(e.base, v) || containsVar(e.exp, v)
        is SymExpr.Fn -> containsVar(e.arg, v)
    }

    fun expand(expr: SymExpr): SymExpr {
        val e = simplify(expr)
        return when (e) {
            is SymExpr.Add -> simplify(SymExpr.Add(expand(e.left), expand(e.right)))
            is SymExpr.Sub -> simplify(SymExpr.Sub(expand(e.left), expand(e.right)))
            is SymExpr.Neg -> simplify(SymExpr.Neg(expand(e.inner)))
            is SymExpr.Mul -> {
                val l = expand(e.left)
                val r = expand(e.right)
                when {
                    l is SymExpr.Add -> expand(SymExpr.Add(SymExpr.Mul(l.left, r), SymExpr.Mul(l.right, r)))
                    l is SymExpr.Sub -> expand(SymExpr.Sub(SymExpr.Mul(l.left, r), SymExpr.Mul(l.right, r)))
                    r is SymExpr.Add -> expand(SymExpr.Add(SymExpr.Mul(l, r.left), SymExpr.Mul(l, r.right)))
                    r is SymExpr.Sub -> expand(SymExpr.Sub(SymExpr.Mul(l, r.left), SymExpr.Mul(l, r.right)))
                    else -> simplify(SymExpr.Mul(l, r))
                }
            }
            is SymExpr.Pow -> {
                val base = expand(e.base)
                if (e.exp is SymExpr.Num && abs(e.exp.value - e.exp.value.roundToLong()) < 1e-9) {
                    val n = e.exp.value.toInt()
                    if (n in 2..6) {
                        var acc: SymExpr = base
                        repeat(n - 1) { acc = expand(SymExpr.Mul(acc, base)) }
                        return acc
                    }
                }
                simplify(SymExpr.Pow(base, expand(e.exp)))
            }
            else -> e
        }
    }

    private fun extractPolynomialCoeffs(expr: SymExpr, v: String): Map<Int, Double>? {
        return when (expr) {
            is SymExpr.Num -> mapOf(0 to expr.value)
            is SymExpr.Var -> if (expr.name.equals(v, ignoreCase = true)) mapOf(1 to 1.0) else null
            is SymExpr.Neg -> extractPolynomialCoeffs(expr.inner, v)?.mapValues { -it.value }
            is SymExpr.Add -> {
                val l = extractPolynomialCoeffs(expr.left, v) ?: return null
                val r = extractPolynomialCoeffs(expr.right, v) ?: return null
                mergePoly(l, r, 1.0)
            }
            is SymExpr.Sub -> {
                val l = extractPolynomialCoeffs(expr.left, v) ?: return null
                val r = extractPolynomialCoeffs(expr.right, v) ?: return null
                mergePoly(l, r, -1.0)
            }
            is SymExpr.Mul -> {
                val l = extractPolynomialCoeffs(expr.left, v) ?: return null
                val r = extractPolynomialCoeffs(expr.right, v) ?: return null
                val out = mutableMapOf<Int, Double>()
                for ((d1, c1) in l) {
                    for ((d2, c2) in r) {
                        out[d1 + d2] = (out[d1 + d2] ?: 0.0) + c1 * c2
                    }
                }
                out.filterValues { abs(it) > 1e-12 }
            }
            is SymExpr.Pow -> {
                val base = extractPolynomialCoeffs(expr.base, v) ?: return null
                val exp = (expr.exp as? SymExpr.Num)?.value ?: return null
                val n = exp.toInt()
                if (abs(exp - n) > 1e-9 || n < 0 || n > 10) return null
                if (n == 0) return mapOf(0 to 1.0)
                var acc = base
                repeat(n - 1) {
                    val next = mutableMapOf<Int, Double>()
                    for ((d1, c1) in acc) for ((d2, c2) in base) {
                        next[d1 + d2] = (next[d1 + d2] ?: 0.0) + c1 * c2
                    }
                    acc = next
                }
                acc.filterValues { abs(it) > 1e-12 }
            }
            else -> null
        }
    }

    private fun mergePoly(a: Map<Int, Double>, b: Map<Int, Double>, sign: Double): Map<Int, Double> {
        val out = a.toMutableMap()
        for ((d, c) in b) out[d] = (out[d] ?: 0.0) + sign * c
        return out.filterValues { abs(it) > 1e-12 }
    }

    private fun collectPolynomial(expr: SymExpr, v: String): SymExpr? {
        val poly = extractPolynomialCoeffs(expr, v) ?: return null
        if (poly.isEmpty()) return SymExpr.Num(0.0)
        val terms = poly.entries.sortedByDescending { it.key }.map { (deg, coeff) ->
            when (deg) {
                0 -> SymExpr.Num(coeff)
                1 -> if (abs(coeff - 1.0) < 1e-12) SymExpr.Var(v)
                else if (abs(coeff + 1.0) < 1e-12) SymExpr.Neg(SymExpr.Var(v))
                else SymExpr.Mul(SymExpr.Num(coeff), SymExpr.Var(v))
                else -> {
                    val p = SymExpr.Pow(SymExpr.Var(v), SymExpr.Num(deg.toDouble()))
                    if (abs(coeff - 1.0) < 1e-12) p
                    else if (abs(coeff + 1.0) < 1e-12) SymExpr.Neg(p)
                    else SymExpr.Mul(SymExpr.Num(coeff), p)
                }
            }
        }
        var acc = terms.first()
        for (i in 1 until terms.size) {
            val t = terms[i]
            acc = if (t is SymExpr.Num && t.value < 0) SymExpr.Sub(acc, SymExpr.Num(-t.value))
            else if (t is SymExpr.Neg) SymExpr.Sub(acc, t.inner)
            else if (t is SymExpr.Mul && t.left is SymExpr.Num && t.left.value < 0) {
                SymExpr.Sub(acc, SymExpr.Mul(SymExpr.Num(-t.left.value), t.right))
            } else SymExpr.Add(acc, t)
        }
        return simplify(acc)
    }

    fun simplify(expr: SymExpr): SymExpr = when (expr) {
        is SymExpr.Neg -> when (val inner = simplify(expr.inner)) {
            is SymExpr.Num -> SymExpr.Num(-inner.value)
            is SymExpr.Neg -> inner.inner
            else -> SymExpr.Neg(inner)
        }
        is SymExpr.Add -> {
            val l = simplify(expr.left)
            val r = simplify(expr.right)
            when {
                l is SymExpr.Num && abs(l.value) < 1e-12 -> r
                r is SymExpr.Num && abs(r.value) < 1e-12 -> l
                l is SymExpr.Num && r is SymExpr.Num -> SymExpr.Num(l.value + r.value)
                r is SymExpr.Neg -> simplify(SymExpr.Sub(l, r.inner))
                r is SymExpr.Num && r.value < 0 -> SymExpr.Sub(l, SymExpr.Num(-r.value))
                else -> SymExpr.Add(l, r)
            }
        }
        is SymExpr.Sub -> {
            val l = simplify(expr.left)
            val r = simplify(expr.right)
            when {
                r is SymExpr.Num && abs(r.value) < 1e-12 -> l
                l is SymExpr.Num && abs(l.value) < 1e-12 -> simplify(SymExpr.Neg(r))
                l is SymExpr.Num && r is SymExpr.Num -> SymExpr.Num(l.value - r.value)
                r is SymExpr.Neg -> simplify(SymExpr.Add(l, r.inner))
                else -> SymExpr.Sub(l, r)
            }
        }
        is SymExpr.Mul -> {
            val l = simplify(expr.left)
            val r = simplify(expr.right)
            when {
                (l is SymExpr.Num && abs(l.value) < 1e-12) || (r is SymExpr.Num && abs(r.value) < 1e-12) -> SymExpr.Num(0.0)
                l is SymExpr.Num && abs(l.value - 1.0) < 1e-12 -> r
                r is SymExpr.Num && abs(r.value - 1.0) < 1e-12 -> l
                l is SymExpr.Num && abs(l.value + 1.0) < 1e-12 -> simplify(SymExpr.Neg(r))
                r is SymExpr.Num && abs(r.value + 1.0) < 1e-12 -> simplify(SymExpr.Neg(l))
                l is SymExpr.Num && r is SymExpr.Num -> SymExpr.Num(l.value * r.value)
                // Combine scalar coefficient in a*(b*x) -> (a*b)*x
                l is SymExpr.Num && r is SymExpr.Mul && r.left is SymExpr.Num ->
                    simplify(SymExpr.Mul(SymExpr.Num(l.value * r.left.value), r.right))
                r is SymExpr.Num && l !is SymExpr.Num -> simplify(SymExpr.Mul(r, l))
                else -> SymExpr.Mul(l, r)
            }
        }
        is SymExpr.Div -> {
            val l = simplify(expr.left)
            val r = simplify(expr.right)
            when {
                l is SymExpr.Num && abs(l.value) < 1e-12 -> SymExpr.Num(0.0)
                r is SymExpr.Num && abs(r.value - 1.0) < 1e-12 -> l
                l is SymExpr.Num && r is SymExpr.Num && abs(r.value) > 1e-12 -> SymExpr.Num(l.value / r.value)
                else -> SymExpr.Div(l, r)
            }
        }
        is SymExpr.Pow -> {
            val b = simplify(expr.base)
            val p = simplify(expr.exp)
            when {
                p is SymExpr.Num && abs(p.value) < 1e-12 -> SymExpr.Num(1.0)
                p is SymExpr.Num && abs(p.value - 1.0) < 1e-12 -> b
                b is SymExpr.Num && abs(b.value) < 1e-12 -> SymExpr.Num(0.0)
                b is SymExpr.Num && abs(b.value - 1.0) < 1e-12 -> SymExpr.Num(1.0)
                b is SymExpr.Num && p is SymExpr.Num -> SymExpr.Num(Math.pow(b.value, p.value))
                else -> SymExpr.Pow(b, p)
            }
        }
        is SymExpr.Fn -> SymExpr.Fn(expr.name, simplify(expr.arg))
        else -> expr
    }

    fun format(expr: SymExpr): String = when (expr) {
        is SymExpr.Num -> fmt(expr.value)
        is SymExpr.Var -> expr.name
        is SymExpr.Neg -> {
            val s = format(expr.inner)
            if (expr.inner is SymExpr.Add || expr.inner is SymExpr.Sub) "-($s)" else "-$s"
        }
        is SymExpr.Add -> "${format(expr.left)} + ${format(expr.right)}"
        is SymExpr.Sub -> {
            val r = format(expr.right)
            val rhs = if (expr.right is SymExpr.Add || expr.right is SymExpr.Sub) "($r)" else r
            "${format(expr.left)} - $rhs"
        }
        is SymExpr.Mul -> {
            val l = expr.left
            val r = expr.right
            val ls = if (l is SymExpr.Add || l is SymExpr.Sub) "(${format(l)})" else format(l)
            val rs = if (r is SymExpr.Add || r is SymExpr.Sub) "(${format(r)})" else format(r)
            if (l is SymExpr.Num && (r is SymExpr.Var || r is SymExpr.Pow || r is SymExpr.Fn)) "$ls*$rs"
            else "$ls*$rs"
        }
        is SymExpr.Div -> {
            val ls = if (expr.left is SymExpr.Add || expr.left is SymExpr.Sub) "(${format(expr.left)})" else format(expr.left)
            val rs = if (expr.right is SymExpr.Add || expr.right is SymExpr.Sub || expr.right is SymExpr.Mul || expr.right is SymExpr.Div) "(${format(expr.right)})" else format(expr.right)
            "$ls / $rs"
        }
        is SymExpr.Pow -> {
            val bs = if (expr.base is SymExpr.Add || expr.base is SymExpr.Sub || expr.base is SymExpr.Mul || expr.base is SymExpr.Div || expr.base is SymExpr.Neg) "(${format(expr.base)})" else format(expr.base)
            val es = if (expr.exp is SymExpr.Add || expr.exp is SymExpr.Sub || expr.exp is SymExpr.Mul || expr.exp is SymExpr.Div) "(${format(expr.exp)})" else format(expr.exp)
            "$bs^$es"
        }
        is SymExpr.Fn -> "${expr.name}(${format(expr.arg)})"
    }

    private fun fmt(v: Double): String = ScientificMathEngine.formatResult(v, 4)

    private fun parse(raw: String): SymExpr {
        val cleaned = raw.replace("×", "*").replace("÷", "/").replace("−", "-").replace("√(", "sqrt(")
        val tokens = tokenize(cleaned)
        var idx = 0

        fun peek(): String? = tokens.getOrNull(idx)
        fun consume(): String = tokens[idx++]

        lateinit var parseExpr: () -> SymExpr
        fun parsePrimary(): SymExpr {
            val t = peek() ?: throw IllegalArgumentException("تعبير ناقص")
            if (t == "(") {
                consume()
                val e = parseExpr()
                if (peek() == ")") consume()
                return e
            }
            if (t == "-") {
                consume()
                return SymExpr.Neg(parsePrimary())
            }
            if (t.toDoubleOrNull() != null) {
                consume()
                return SymExpr.Num(t.toDouble())
            }
            if (t[0].isLetter()) {
                consume()
                if (peek() == "(") {
                    consume()
                    val arg = parseExpr()
                    if (peek() == ")") consume()
                    return SymExpr.Fn(t, arg)
                }
                return SymExpr.Var(t)
            }
            throw IllegalArgumentException("رمز غير متوقع: $t")
        }

        fun parsePower(): SymExpr {
            var base = parsePrimary()
            while (peek() == "^") {
                consume()
                val exp = parsePower()
                base = SymExpr.Pow(base, exp)
            }
            return base
        }

        fun parseMul(): SymExpr {
            var left = parsePower()
            while (true) {
                val t = peek()
                if (t == "*") {
                    consume()
                    left = SymExpr.Mul(left, parsePower())
                } else if (t == "/") {
                    consume()
                    left = SymExpr.Div(left, parsePower())
                } else break
            }
            return left
        }

        parseExpr = {
            var left = parseMul()
            while (peek() == "+" || peek() == "-") {
                val op = consume()
                val right = parseMul()
                left = if (op == "+") SymExpr.Add(left, right) else SymExpr.Sub(left, right)
            }
            left
        }

        val res = parseExpr()
        if (idx != tokens.size) throw IllegalArgumentException("تعبير غير مكتمل")
        return res
    }

    private fun tokenize(expr: String): List<String> {
        val raw = mutableListOf<String>()
        var i = 0
        while (i < expr.length) {
            val c = expr[i]
            if (c.isWhitespace()) { i++; continue }
            if (c.isDigit() || c == '.') {
                val start = i
                while (i < expr.length && (expr[i].isDigit() || expr[i] == '.')) i++
                raw.add(expr.substring(start, i))
            } else if (c.isLetter()) {
                val start = i
                while (i < expr.length && expr[i].isLetterOrDigit()) i++
                raw.add(expr.substring(start, i))
            } else {
                raw.add(c.toString())
                i++
            }
        }
        val out = mutableListOf<String>()
        for (k in raw.indices) {
            val cur = raw[k]
            if (k > 0) {
                val prev = raw[k - 1]
                val prevIsVal = prev.toDoubleOrNull() != null || prev == ")" ||
                    (prev[0].isLetter() && prev !in setOf("sin", "cos", "tan", "exp", "ln", "log", "sqrt", "sinh", "cosh"))
                val curIsStart = cur == "(" || cur[0].isLetter() || (cur.toDoubleOrNull() != null && prev == ")")
                if (prevIsVal && curIsStart) out.add("*")
            }
            out.add(cur)
        }
        return out
    }
}
