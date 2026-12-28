package com.example.math

import kotlin.math.*

data class SurfaceGrid(
    val rows: Int,
    val cols: Int,
    val zValues: Array<DoubleArray>,
    val zMin: Double,
    val zMax: Double
)

data class Quaternion(val w: Float, val x: Float, val y: Float, val z: Float) {
    fun normalized(): Quaternion {
        val len = sqrt(w * w + x * x + y * y + z * z)
        return if (len > 1e-6f) Quaternion(w / len, x / len, y / len, z / len) else IDENTITY
    }

    operator fun times(o: Quaternion): Quaternion = Quaternion(
        w * o.w - x * o.x - y * o.y - z * o.z,
        w * o.x + x * o.w + y * o.z - z * o.y,
        w * o.y - x * o.z + y * o.w + z * o.x,
        w * o.z + x * o.y - y * o.x + z * o.w
    )

    fun rotate(vx: Float, vy: Float, vz: Float): Triple<Float, Float, Float> {
        val tx = 2f * (y * vz - z * vy)
        val ty = 2f * (z * vx - x * vz)
        val tz = 2f * (x * vy - y * vx)
        return Triple(
            vx + w * tx + (y * tz - z * ty),
            vy + w * ty + (z * tx - x * tz),
            vz + w * tz + (x * ty - y * tx)
        )
    }

    companion object {
        val IDENTITY = Quaternion(1f, 0f, 0f, 0f)

        fun fromAxisAngle(ax: Float, ay: Float, az: Float, angleRad: Float): Quaternion {
            val len = sqrt(ax * ax + ay * ay + az * az)
            if (len < 1e-6f) return IDENTITY
            val half = angleRad * 0.5f
            val s = sin(half) / len
            return Quaternion(cos(half), ax * s, ay * s, az * s).normalized()
        }
    }
}

/** ACES filmic tone mapping (Narkowicz 2015 fit) keeping bright specular highlights natural on dark canvases. */
fun acesToneMapChannel(x: Float): Float {
    val v = x.coerceAtLeast(0f)
    val a = 2.51f
    val b = 0.03f
    val c = 2.43f
    val d = 0.59f
    val e = 0.14f
    return ((v * (a * v + b)) / (v * (c * v + d) + e)).coerceIn(0f, 1f)
}

object Graph3DEngine {
    private const val MAX_CACHE_ENTRIES = 16
    private val cacheLock = Any()
    private val gridCache = object : LinkedHashMap<String, SurfaceGrid>(MAX_CACHE_ENTRIES, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, SurfaceGrid>?): Boolean {
            return size > MAX_CACHE_ENTRIES
        }
    }

    fun clearCache() {
        synchronized(cacheLock) { gridCache.clear() }
    }

    fun cacheSize(): Int = synchronized(cacheLock) { gridCache.size }

    fun sampleSurface(
        expr: String,
        xMin: Double = -4.0,
        xMax: Double = 4.0,
        yMin: Double = -4.0,
        yMax: Double = 4.0,
        gridN: Int = 18,
        angleUnit: String = "RAD"
    ): SurfaceGrid? {
        if (expr.isBlank() || gridN < 4 || xMax <= xMin || yMax <= yMin) return null
        val key = "${expr.trim()}|$xMin|$xMax|$yMin|$yMax|$gridN|$angleUnit"
        synchronized(cacheLock) {
            gridCache[key]?.let { return it }
        }

        val zGrid = Array(gridN) { DoubleArray(gridN) }
        var minZ = Double.POSITIVE_INFINITY
        var maxZ = Double.NEGATIVE_INFINITY
        var validCount = 0

        for (i in 0 until gridN) {
            val xv = xMin + (xMax - xMin) * i.toDouble() / (gridN - 1)
            for (j in 0 until gridN) {
                val yv = yMin + (yMax - yMin) * j.toDouble() / (gridN - 1)
                val v = ScientificMathEngine.evaluateDouble(
                    expr,
                    angleUnit,
                    vars = mapOf("x" to xv, "X" to xv, "y" to yv, "Y" to yv)
                )
                if (v != null && !v.isNaN() && !v.isInfinite()) {
                    val clamped = v.coerceIn(-100.0, 100.0)
                    zGrid[i][j] = clamped
                    if (clamped < minZ) minZ = clamped
                    if (clamped > maxZ) maxZ = clamped
                    validCount++
                } else {
                    zGrid[i][j] = 0.0
                }
            }
        }
        if (validCount == 0) return null
        if (abs(maxZ - minZ) < 1e-6) {
            minZ -= 1.0
            maxZ += 1.0
        }
        val result = SurfaceGrid(gridN, gridN, zGrid, minZ, maxZ)
        synchronized(cacheLock) {
            gridCache[key] = result
        }
        return result
    }
}

data class Vec3(val x: Double, val y: Double, val z: Double) {
    fun format(places: Int = 4): String =
        "(${ScientificMathEngine.formatResult(x, places)}, ${ScientificMathEngine.formatResult(y, places)}, ${ScientificMathEngine.formatResult(z, places)})"
}

data class Vector3DAnalysis(
    val magU: Double,
    val magV: Double,
    val unitU: Vec3,
    val unitV: Vec3,
    val sum: Vec3,
    val diff: Vec3,
    val dot: Double,
    val cross: Vec3,
    val angleDeg: Double,
    val scalarProjUOnV: Double,
    val vectorProjUOnV: Vec3
)

object Vector3DEngine {
    fun magnitude(u: Vec3): Double = sqrt(u.x * u.x + u.y * u.y + u.z * u.z)

    fun dot(u: Vec3, v: Vec3): Double = u.x * v.x + u.y * v.y + u.z * v.z

    fun cross(u: Vec3, v: Vec3): Vec3 = Vec3(
        u.y * v.z - u.z * v.y,
        u.z * v.x - u.x * v.z,
        u.x * v.y - u.y * v.x
    )

    fun analyze(u: Vec3, v: Vec3): Vector3DAnalysis {
        val mU = magnitude(u)
        val mV = magnitude(v)
        val unitU = if (mU > 1e-12) Vec3(u.x / mU, u.y / mU, u.z / mU) else Vec3(0.0, 0.0, 0.0)
        val unitV = if (mV > 1e-12) Vec3(v.x / mV, v.y / mV, v.z / mV) else Vec3(0.0, 0.0, 0.0)
        val d = dot(u, v)
        val c = cross(u, v)
        val angleDeg = if (mU > 1e-12 && mV > 1e-12) {
            val cosA = (d / (mU * mV)).coerceIn(-1.0, 1.0)
            Math.toDegrees(acos(cosA))
        } else 0.0
        val scalarProj = if (mV > 1e-12) d / mV else 0.0
        val scale = if (mV > 1e-12) d / (mV * mV) else 0.0
        val vecProj = Vec3(v.x * scale, v.y * scale, v.z * scale)
        return Vector3DAnalysis(
            magU = mU,
            magV = mV,
            unitU = unitU,
            unitV = unitV,
            sum = Vec3(u.x + v.x, u.y + v.y, u.z + v.z),
            diff = Vec3(u.x - v.x, u.y - v.y, u.z - v.z),
            dot = d,
            cross = c,
            angleDeg = angleDeg,
            scalarProjUOnV = scalarProj,
            vectorProjUOnV = vecProj
        )
    }
}

data class OdePoint(val x: Double, val y: Double, val dy: Double? = null)

object OdeSolverEngine {

    fun solveFirstOrder(
        expr: String,
        x0: Double,
        y0: Double,
        xEnd: Double,
        steps: Int = 50,
        angleUnit: String = "RAD"
    ): List<OdePoint>? {
        if (expr.isBlank() || steps < 1 || steps > 2000 || xEnd == x0) return null
        val h = (xEnd - x0) / steps
        var x = x0
        var y = y0
        val out = mutableListOf(OdePoint(x, y))

        fun f(xv: Double, yv: Double): Double? = ScientificMathEngine.evaluateDouble(
            expr,
            angleUnit,
            vars = mapOf("x" to xv, "X" to xv, "y" to yv, "Y" to yv)
        )

        for (i in 0 until steps) {
            val k1 = f(x, y) ?: return null
            val k2 = f(x + h / 2.0, y + h * k1 / 2.0) ?: return null
            val k3 = f(x + h / 2.0, y + h * k2 / 2.0) ?: return null
            val k4 = f(x + h, y + h * k3) ?: return null
            val dy = (k1 + 2.0 * k2 + 2.0 * k3 + k4) / 6.0
            if (dy.isNaN() || dy.isInfinite()) return null
            y += h * dy
            x += h
            out.add(OdePoint(x, y))
        }
        return out
    }

    fun solveSecondOrder(
        expr: String,
        x0: Double,
        y0: Double,
        dy0: Double,
        xEnd: Double,
        steps: Int = 50,
        angleUnit: String = "RAD"
    ): List<OdePoint>? {
        if (expr.isBlank() || steps < 1 || steps > 2000 || xEnd == x0) return null
        val h = (xEnd - x0) / steps
        var x = x0
        var y = y0
        var z = dy0 // z = y'
        val out = mutableListOf(OdePoint(x, y, z))

        fun g(xv: Double, yv: Double, zv: Double): Double? = ScientificMathEngine.evaluateDouble(
            expr,
            angleUnit,
            vars = mapOf("x" to xv, "X" to xv, "y" to yv, "Y" to yv, "z" to zv, "Z" to zv, "v" to zv, "V" to zv)
        )

        for (i in 0 until steps) {
            val k1y = z
            val k1z = g(x, y, z) ?: return null

            val k2y = z + h * k1z / 2.0
            val k2z = g(x + h / 2.0, y + h * k1y / 2.0, z + h * k1z / 2.0) ?: return null

            val k3y = z + h * k2z / 2.0
            val k3z = g(x + h / 2.0, y + h * k2y / 2.0, z + h * k2z / 2.0) ?: return null

            val k4y = z + h * k3z
            val k4z = g(x + h, y + h * k3y, z + h * k3z) ?: return null

            y += h * (k1y + 2.0 * k2y + 2.0 * k3y + k4y) / 6.0
            z += h * (k1z + 2.0 * k2z + 2.0 * k3z + k4z) / 6.0
            x += h
            if (y.isNaN() || y.isInfinite() || z.isNaN() || z.isInfinite()) return null
            out.add(OdePoint(x, y, z))
        }
        return out
    }
}

data class FormulaVar(
    val key: String,
    val labelAr: String,
    val unit: String,
    val defaultVal: Double
)

data class StemFormula(
    val id: String,
    val categoryAr: String,
    val titleAr: String,
    val equationText: String,
    val variables: List<FormulaVar>,
    val solveFor: (targetKey: String, known: Map<String, Double>) -> Double?
)

object FormulaLibrary {

    private fun simpleDirect(
        id: String,
        cat: String,
        title: String,
        eq: String,
        vars: List<FormulaVar>,
        residual: (Map<String, Double>) -> Double
    ): StemFormula = StemFormula(id, cat, title, eq, vars) { targetKey, known ->
        solveNumerically(targetKey, known, residual)
    }

    private fun solveNumerically(
        targetKey: String,
        known: Map<String, Double>,
        residual: (Map<String, Double>) -> Double
    ): Double? {
        fun evalAt(x: Double): Double {
            val map = known.toMutableMap()
            map[targetKey] = x
            return residual(map)
        }
        // 1. Try direct secant from multiple seeds (great for linear/power)
        val seeds = listOf(1.0 to 2.0, 10.0 to 12.0, 0.1 to 0.2, -5.0 to -4.0, 100.0 to 105.0)
        for ((s0, s1) in seeds) {
            var x0 = s0
            var x1 = s1
            var f0 = evalAt(x0)
            var f1 = evalAt(x1)
            if (f0.isNaN() || f1.isNaN()) continue
            for (iter in 0 until 60) {
                if (abs(f1) < 1e-9) return x1
                val denom = f1 - f0
                if (abs(denom) < 1e-15) break
                val next = x1 - f1 * (x1 - x0) / denom
                if (next.isNaN() || next.isInfinite()) break
                x0 = x1; f0 = f1
                x1 = next; f1 = evalAt(x1)
                if (f1.isNaN() || f1.isInfinite()) break
            }
            if (!f1.isNaN() && !f1.isInfinite() && abs(f1) < 1e-5) return x1
        }
        // 2. Bracket + Bisection sweep
        val probes = listOf(1e-6, 1e-4, 1e-2, 0.1, 0.5, 1.0, 2.0, 5.0, 10.0, 25.0, 50.0, 100.0, 500.0, 2000.0, 1e5, 1e7, -1.0, -10.0, -100.0)
        for (i in 0 until probes.size - 1) {
            var a = probes[i]
            var b = probes[i + 1]
            var fa = evalAt(a)
            var fb = evalAt(b)
            if (fa.isNaN() || fb.isNaN() || fa.isInfinite() || fb.isInfinite()) continue
            if (fa * fb <= 0.0) {
                for (step in 0 until 80) {
                    val mid = 0.5 * (a + b)
                    val fm = evalAt(mid)
                    if (abs(fm) < 1e-9) return mid
                    if (fa * fm <= 0.0) { b = mid; fb = fm } else { a = mid; fa = fm }
                }
                return 0.5 * (a + b)
            }
        }
        return null
    }

    val categories: List<String> = listOf(
        "الكل",
        "الميكانيكا",
        "الكهرباء",
        "الموجات والحرارة",
        "الكيمياء",
        "الهندسة والمساحة"
    )

    val formulas: List<StemFormula> = listOf(
        // --- 1. الميكانيكا (12) ---
        simpleDirect("newton2", "الميكانيكا", "قانون نيوتن الثاني", "F = m × a",
            listOf(FormulaVar("F", "القوة F", "N", 20.0), FormulaVar("m", "الكتلة m", "kg", 4.0), FormulaVar("a", "التسارع a", "m/s²", 5.0))
        ) { v -> v.getValue("F") - v.getValue("m") * v.getValue("a") },

        simpleDirect("kinetic", "الميكانيكا", "الطاقة الحركية", "KE = ½ m v²",
            listOf(FormulaVar("KE", "الطاقة KE", "J", 100.0), FormulaVar("m", "الكتلة m", "kg", 2.0), FormulaVar("v", "السرعة v", "m/s", 10.0))
        ) { v -> v.getValue("KE") - 0.5 * v.getValue("m") * v.getValue("v").pow(2) },

        simpleDirect("potential", "الميكانيكا", "طاقة الوضع الجاذبية", "PE = m g h",
            listOf(FormulaVar("PE", "الطاقة PE", "J", 196.2), FormulaVar("m", "الكتلة m", "kg", 2.0), FormulaVar("g", "الجاذبية g", "m/s²", 9.81), FormulaVar("h", "الارتفاع h", "m", 10.0))
        ) { v -> v.getValue("PE") - v.getValue("m") * v.getValue("g") * v.getValue("h") },

        simpleDirect("kinematics_v", "الميكانيكا", "معادلة الحركة الأولى", "v = v₀ + a t",
            listOf(FormulaVar("v", "السرعة النهائية v", "m/s", 25.0), FormulaVar("v0", "الابتدائية v₀", "m/s", 5.0), FormulaVar("a", "التسارع a", "m/s²", 4.0), FormulaVar("t", "الزمن t", "s", 5.0))
        ) { v -> v.getValue("v") - (v.getValue("v0") + v.getValue("a") * v.getValue("t")) },

        simpleDirect("kinematics_d", "الميكانيكا", "معادلة الإزاحة", "d = v₀t + ½at²",
            listOf(FormulaVar("d", "المسافة d", "m", 62.5), FormulaVar("v0", "الابتدائية v₀", "m/s", 5.0), FormulaVar("t", "الزمن t", "s", 5.0), FormulaVar("a", "التسارع a", "m/s²", 3.0))
        ) { v -> v.getValue("d") - (v.getValue("v0") * v.getValue("t") + 0.5 * v.getValue("a") * v.getValue("t").pow(2)) },

        simpleDirect("momentum", "الميكانيكا", "الزخم الخطي", "p = m × v",
            listOf(FormulaVar("p", "الزخم p", "kg·m/s", 30.0), FormulaVar("m", "الكتلة m", "kg", 5.0), FormulaVar("v", "السرعة v", "m/s", 6.0))
        ) { v -> v.getValue("p") - v.getValue("m") * v.getValue("v") },

        simpleDirect("power_work", "الميكانيكا", "القدرة الميكانيكية", "P = W / t",
            listOf(FormulaVar("P", "القدرة P", "W", 200.0), FormulaVar("W", "الشغل W", "J", 1000.0), FormulaVar("t", "الزمن t", "s", 5.0))
        ) { v -> v.getValue("P") * v.getValue("t") - v.getValue("W") },

        simpleDirect("centripetal", "الميكانيكا", "القوة المركزية", "Fc = m v² / r",
            listOf(FormulaVar("Fc", "القوة Fc", "N", 50.0), FormulaVar("m", "الكتلة m", "kg", 2.0), FormulaVar("v", "السرعة v", "m/s", 5.0), FormulaVar("r", "نصف القطر r", "m", 1.0))
        ) { v -> v.getValue("Fc") * v.getValue("r") - v.getValue("m") * v.getValue("v").pow(2) },

        simpleDirect("gravitation", "الميكانيكا", "قانون الجذب العام", "F = G m₁ m₂ / r²",
            listOf(FormulaVar("F", "القوة F", "N", 6.674e-11), FormulaVar("m1", "الكتلة 1", "kg", 1.0), FormulaVar("m2", "الكتلة 2", "kg", 1.0), FormulaVar("r", "المسافة r", "m", 1.0))
        ) { v -> v.getValue("F") * v.getValue("r").pow(2) - 6.6743e-11 * v.getValue("m1") * v.getValue("m2") },

        simpleDirect("pendulum", "الميكانيكا", "زمن البندول البسيط", "T = 2π √(L/g)",
            listOf(FormulaVar("T", "الزمن الدوري T", "s", 2.006), FormulaVar("L", "الطول L", "m", 1.0), FormulaVar("g", "الجاذبية g", "m/s²", 9.81))
        ) { v -> v.getValue("T") - 2.0 * PI * sqrt(abs(v.getValue("L") / v.getValue("g"))) },

        simpleDirect("hydro_pressure", "الميكانيكا", "الضغط الهيدروستاتيكي", "P = ρ g h",
            listOf(FormulaVar("P", "الضغط P", "Pa", 98100.0), FormulaVar("rho", "الكثافة ρ", "kg/m³", 1000.0), FormulaVar("g", "الجاذبية g", "m/s²", 9.81), FormulaVar("h", "العمق h", "m", 10.0))
        ) { v -> v.getValue("P") - v.getValue("rho") * v.getValue("g") * v.getValue("h") },

        simpleDirect("torque", "الميكانيكا", "عزم الدوران", "τ = r F sin(θ)",
            listOf(FormulaVar("tau", "العزم τ", "N·m", 25.0), FormulaVar("r", "الذراع r", "m", 0.5), FormulaVar("F", "القوة F", "N", 50.0), FormulaVar("theta", "الزاوية θ°", "deg", 90.0))
        ) { v -> v.getValue("tau") - v.getValue("r") * v.getValue("F") * sin(Math.toRadians(v.getValue("theta"))) },

        // --- 2. الكهرباء والمغناطيسية (10) ---
        simpleDirect("ohm", "الكهرباء", "قانون أوم", "V = I × R",
            listOf(FormulaVar("V", "الجهد V", "V", 12.0), FormulaVar("I", "التيار I", "A", 2.0), FormulaVar("R", "المقاومة R", "Ω", 6.0))
        ) { v -> v.getValue("V") - v.getValue("I") * v.getValue("R") },

        simpleDirect("elec_power", "الكهرباء", "القدرة الكهربائية", "P = V × I",
            listOf(FormulaVar("P", "القدرة P", "W", 240.0), FormulaVar("V", "الجهد V", "V", 12.0), FormulaVar("I", "التيار I", "A", 20.0))
        ) { v -> v.getValue("P") - v.getValue("V") * v.getValue("I") },

        simpleDirect("capacitor_q", "الكهرباء", "شحنة المكثف", "Q = C × V",
            listOf(FormulaVar("Q", "الشحنة Q", "C", 0.012), FormulaVar("C", "السعة C", "F", 0.001), FormulaVar("V", "الجهد V", "V", 12.0))
        ) { v -> v.getValue("Q") - v.getValue("C") * v.getValue("V") },

        simpleDirect("capacitor_e", "الكهرباء", "طاقة المكثف", "E = ½ C V²",
            listOf(FormulaVar("E", "الطاقة E", "J", 0.072), FormulaVar("C", "السعة C", "F", 0.001), FormulaVar("V", "الجهد V", "V", 12.0))
        ) { v -> v.getValue("E") - 0.5 * v.getValue("C") * v.getValue("V").pow(2) },

        simpleDirect("coulomb", "الكهرباء", "قانون كولوم", "F = k q₁ q₂ / r²",
            listOf(FormulaVar("F", "القوة F", "N", 8.987e9), FormulaVar("q1", "الشحنة 1", "C", 1.0), FormulaVar("q2", "الشحنة 2", "C", 1.0), FormulaVar("r", "المسافة r", "m", 1.0))
        ) { v -> v.getValue("F") * v.getValue("r").pow(2) - 8.98755e9 * v.getValue("q1") * v.getValue("q2") },

        simpleDirect("xc", "الكهرباء", "المفاعلة السعوية", "Xc = 1 / (2π f C)",
            listOf(FormulaVar("Xc", "المفاعلة Xc", "Ω", 318.31), FormulaVar("f", "التردد f", "Hz", 50.0), FormulaVar("C", "السعة C", "F", 10e-6))
        ) { v -> v.getValue("Xc") * (2.0 * PI * v.getValue("f") * v.getValue("C")) - 1.0 },

        simpleDirect("xl", "الكهرباء", "المفاعلة الحثية", "XL = 2π f L",
            listOf(FormulaVar("XL", "المفاعلة XL", "Ω", 31.416), FormulaVar("f", "التردد f", "Hz", 50.0), FormulaVar("L", "الحث L", "H", 0.1))
        ) { v -> v.getValue("XL") - 2.0 * PI * v.getValue("f") * v.getValue("L") },

        simpleDirect("resonance", "الكهرباء", "تردد الرنين LC", "f = 1 / (2π √(LC))",
            listOf(FormulaVar("f", "التردد f", "Hz", 159.15), FormulaVar("L", "الحث L", "H", 0.01), FormulaVar("C", "السعة C", "F", 100e-6))
        ) { v -> v.getValue("f") * (2.0 * PI * sqrt(abs(v.getValue("L") * v.getValue("C")))) - 1.0 },

        simpleDirect("wire_res", "الكهرباء", "مقاومة الموصل", "R = ρ L / A",
            listOf(FormulaVar("R", "المقاومة R", "Ω", 0.0172), FormulaVar("rho", "المقاومية ρ", "Ω·m", 1.72e-8), FormulaVar("L", "الطول L", "m", 1.0), FormulaVar("A", "المساحة A", "m²", 1e-6))
        ) { v -> v.getValue("R") * v.getValue("A") - v.getValue("rho") * v.getValue("L") },

        simpleDirect("mag_flux", "الكهرباء", "التدفق المغناطيسي", "Φ = B A cos(θ)",
            listOf(FormulaVar("Phi", "التدفق Φ", "Wb", 0.5), FormulaVar("B", "المجال B", "T", 1.0), FormulaVar("A", "المساحة A", "m²", 0.5), FormulaVar("theta", "الزاوية θ°", "deg", 0.0))
        ) { v -> v.getValue("Phi") - v.getValue("B") * v.getValue("A") * cos(Math.toRadians(v.getValue("theta"))) },

        // --- 3. الموجات والحرارة والبصريات (10) ---
        simpleDirect("wave_eq", "الموجات والحرارة", "سرعة الموجة", "v = f × λ",
            listOf(FormulaVar("v", "السرعة v", "m/s", 340.0), FormulaVar("f", "التردد f", "Hz", 170.0), FormulaVar("lambda", "الطول الموجي λ", "m", 2.0))
        ) { v -> v.getValue("v") - v.getValue("f") * v.getValue("lambda") },

        simpleDirect("photon", "الموجات والحرارة", "طاقة الفوتون (بلانك)", "E = h × f",
            listOf(FormulaVar("E", "الطاقة E", "J", 3.313e-19), FormulaVar("f", "التردد f", "Hz", 5e14))
        ) { v -> v.getValue("E") - 6.62607e-34 * v.getValue("f") },

        simpleDirect("snell", "الموجات والحرارة", "قانون سنيل للانكسار", "n₁ sin(θ₁) = n₂ sin(θ₂)",
            listOf(FormulaVar("n1", "معامل n₁", "", 1.0), FormulaVar("t1", "زاوية θ₁°", "deg", 30.0), FormulaVar("n2", "معامل n₂", "", 1.5), FormulaVar("t2", "زاوية θ₂°", "deg", 19.47))
        ) { v -> v.getValue("n1") * sin(Math.toRadians(v.getValue("t1"))) - v.getValue("n2") * sin(Math.toRadians(v.getValue("t2"))) },

        simpleDirect("thin_lens", "الموجات والحرارة", "معادلة العدسة الرقيقة", "1/f = 1/d₀ + 1/dᵢ",
            listOf(FormulaVar("f", "البعد البؤري f", "cm", 10.0), FormulaVar("do", "بعد الجسم d₀", "cm", 15.0), FormulaVar("di", "بعد الصورة dᵢ", "cm", 30.0))
        ) { v -> 1.0 / v.getValue("f") - (1.0 / v.getValue("do") + 1.0 / v.getValue("di")) },

        simpleDirect("specific_heat", "الموجات والحرارة", "كمية الحرارة", "Q = m c ΔT",
            listOf(FormulaVar("Q", "الحرارة Q", "J", 4184.0), FormulaVar("m", "الكتلة m", "kg", 1.0), FormulaVar("c", "الحرارة النوعية c", "J/kg·K", 4184.0), FormulaVar("dT", "تغير الحرارة ΔT", "K", 1.0))
        ) { v -> v.getValue("Q") - v.getValue("m") * v.getValue("c") * v.getValue("dT") },

        simpleDirect("carnot", "الموجات والحرارة", "كفاءة كارنو", "η = 1 − Tc / Th",
            listOf(FormulaVar("eta", "الكفاءة η", "0..1", 0.5), FormulaVar("Tc", "الباردة Tc", "K", 300.0), FormulaVar("Th", "الساخنة Th", "K", 600.0))
        ) { v -> v.getValue("eta") - (1.0 - v.getValue("Tc") / v.getValue("Th")) },

        simpleDirect("decibel", "الموجات والحرارة", "شدة الصوت بالديسيبل", "β = 10 log₁₀(I / I₀)",
            listOf(FormulaVar("beta", "الديسيبل β", "dB", 60.0), FormulaVar("I", "الشدة I", "W/m²", 1e-6))
        ) { v -> v.getValue("beta") - 10.0 * log10(abs(v.getValue("I")) / 1e-12) },

        simpleDirect("einstein", "الموجات والحرارة", "تكافؤ الكتلة والطاقة", "E = m c²",
            listOf(FormulaVar("E", "الطاقة E", "J", 8.98755e16), FormulaVar("m", "الكتلة m", "kg", 1.0))
        ) { v -> v.getValue("E") - v.getValue("m") * 299792458.0 * 299792458.0 },

        simpleDirect("debroglie", "الموجات والحرارة", "طول موجة دي برولي", "λ = h / (m v)",
            listOf(FormulaVar("lambda", "الطول الموجي λ", "m", 6.626e-34), FormulaVar("m", "الكتلة m", "kg", 1.0), FormulaVar("v", "السرعة v", "m/s", 1.0))
        ) { v -> v.getValue("lambda") * v.getValue("m") * v.getValue("v") - 6.62607e-34 },

        simpleDirect("stefan", "الموجات والحرارة", "إشعاع ستيفان-بولتزمان", "P = σ A T⁴",
            listOf(FormulaVar("P", "القدرة P", "W", 459.3), FormulaVar("A", "المساحة A", "m²", 1.0), FormulaVar("T", "الحرارة T", "K", 300.0))
        ) { v -> v.getValue("P") - 5.67037e-8 * v.getValue("A") * v.getValue("T").pow(4) },

        // --- 4. الكيمياء (10) ---
        simpleDirect("ideal_gas", "الكيمياء", "قانون الغاز المثالي", "P V = n R T",
            listOf(FormulaVar("P", "الضغط P", "atm", 1.0), FormulaVar("V", "الحجم V", "L", 22.414), FormulaVar("n", "المولات n", "mol", 1.0), FormulaVar("T", "الحرارة T", "K", 273.15))
        ) { v -> v.getValue("P") * v.getValue("V") - v.getValue("n") * 0.082057 * v.getValue("T") },

        simpleDirect("molarity", "الكيمياء", "التركيز المولاري", "M = n / V",
            listOf(FormulaVar("M", "المولارية M", "mol/L", 0.5), FormulaVar("n", "المولات n", "mol", 1.0), FormulaVar("V", "الحجم V", "L", 2.0))
        ) { v -> v.getValue("M") * v.getValue("V") - v.getValue("n") },

        simpleDirect("dilution", "الكيمياء", "معادلة التخفيف", "C₁ V₁ = C₂ V₂",
            listOf(FormulaVar("C1", "التركيز C₁", "M", 2.0), FormulaVar("V1", "الحجم V₁", "mL", 50.0), FormulaVar("C2", "التركيز C₂", "M", 0.5), FormulaVar("V2", "الحجم V₂", "mL", 200.0))
        ) { v -> v.getValue("C1") * v.getValue("V1") - v.getValue("C2") * v.getValue("V2") },

        simpleDirect("ph_h", "الكيمياء", "الرقم الهيدروجيني pH", "pH = -log₁₀([H⁺])",
            listOf(FormulaVar("pH", "الرقم pH", "", 7.0), FormulaVar("H", "تركيز [H⁺]", "M", 1e-7))
        ) { v -> v.getValue("pH") + log10(abs(v.getValue("H"))) },

        simpleDirect("moles_mass", "الكيمياء", "عدد المولات والكتلة", "n = m / Mm",
            listOf(FormulaVar("n", "المولات n", "mol", 2.0), FormulaVar("m", "الكتلة m", "g", 36.0), FormulaVar("Mm", "الكتلة المولية Mm", "g/mol", 18.0))
        ) { v -> v.getValue("n") * v.getValue("Mm") - v.getValue("m") },

        simpleDirect("gibbs", "الكيمياء", "طاقة جيبس الحرة", "ΔG = ΔH − T ΔS",
            listOf(FormulaVar("dG", "ΔG", "kJ", -20.0), FormulaVar("dH", "ΔH", "kJ", -50.0), FormulaVar("T", "الحرارة T", "K", 300.0), FormulaVar("dS", "ΔS", "kJ/K", -0.1))
        ) { v -> v.getValue("dG") - (v.getValue("dH") - v.getValue("T") * v.getValue("dS")) },

        simpleDirect("osmotic", "الكيمياء", "الضغط الأسموزي", "Π = M R T",
            listOf(FormulaVar("Pi", "الضغط Π", "atm", 24.46), FormulaVar("M", "المولارية M", "mol/L", 1.0), FormulaVar("T", "الحرارة T", "K", 298.15))
        ) { v -> v.getValue("Pi") - v.getValue("M") * 0.082057 * v.getValue("T") },

        simpleDirect("half_life", "الكيمياء", "عمر النصف (رتبة أولى)", "t½ = ln(2) / k",
            listOf(FormulaVar("t", "عمر النصف t½", "s", 6.931), FormulaVar("k", "ثابت السرعة k", "1/s", 0.1))
        ) { v -> v.getValue("t") * v.getValue("k") - ln(2.0) },

        simpleDirect("nernst_faraday", "الكيمياء", "قانون فاراداي للتحليل", "nₑ = (I t) / F",
            listOf(FormulaVar("ne", "مولات الإلكترون nₑ", "mol", 1.0), FormulaVar("I", "التيار I", "A", 96.485), FormulaVar("t", "الزمن t", "s", 1000.0))
        ) { v -> v.getValue("ne") * 96485.33 - v.getValue("I") * v.getValue("t") },

        simpleDirect("arrhenius_k", "الكيمياء", "معادلة أرهينيوس", "k = A exp(-Ea/(RT))",
            listOf(FormulaVar("k", "ثابت k", "1/s", 1.0), FormulaVar("A", "المعامل A", "1/s", 1e8), FormulaVar("Ea", "طاقة التنشيط Ea", "J/mol", 45600.0), FormulaVar("T", "الحرارة T", "K", 300.0))
        ) { v -> v.getValue("k") - v.getValue("A") * exp(-v.getValue("Ea") / (8.31446 * v.getValue("T"))) },

        // --- 5. الهندسة والإنشاءات والمساحة (10) ---
        simpleDirect("stress", "الهندسة والمساحة", "الإجهاد الميكانيكي", "σ = F / A",
            listOf(FormulaVar("sigma", "الإجهاد σ", "Pa", 50000.0), FormulaVar("F", "القوة F", "N", 1000.0), FormulaVar("A", "المساحة A", "m²", 0.02))
        ) { v -> v.getValue("sigma") * v.getValue("A") - v.getValue("F") },

        simpleDirect("young", "الهندسة والمساحة", "معامل يونغ للمرونة", "E = σ / ε",
            listOf(FormulaVar("E", "المعامل E", "GPa", 200.0), FormulaVar("sigma", "الإجهاد σ", "GPa", 0.4), FormulaVar("eps", "الانفعال ε", "", 0.002))
        ) { v -> v.getValue("E") * v.getValue("eps") - v.getValue("sigma") },

        simpleDirect("beam_inertia", "الهندسة والمساحة", "عزم القصور للمستطيل", "I = b h³ / 12",
            listOf(FormulaVar("I", "القصور I", "m⁴", 0.0001), FormulaVar("b", "العرض b", "m", 0.12), FormulaVar("h", "الارتفاع h", "m", 0.2154))
        ) { v -> v.getValue("I") * 12.0 - v.getValue("b") * v.getValue("h").pow(3) },

        simpleDirect("flow_rate", "الهندسة والمساحة", "معدل التدفق الحجمي", "Q = A × v",
            listOf(FormulaVar("Q", "التدفق Q", "m³/s", 0.5), FormulaVar("A", "المقطع A", "m²", 0.1), FormulaVar("v", "السرعة v", "m/s", 5.0))
        ) { v -> v.getValue("Q") - v.getValue("A") * v.getValue("v") },

        simpleDirect("reynolds", "الهندسة والمساحة", "عدد رينولدز", "Re = ρ v D / μ",
            listOf(FormulaVar("Re", "رينولدز Re", "", 100000.0), FormulaVar("rho", "الكثافة ρ", "kg/m³", 1000.0), FormulaVar("v", "السرعة v", "m/s", 1.0), FormulaVar("D", "القطر D", "m", 0.1), FormulaVar("mu", "اللزوجة μ", "Pa·s", 0.001))
        ) { v -> v.getValue("Re") * v.getValue("mu") - v.getValue("rho") * v.getValue("v") * v.getValue("D") },

        simpleDirect("cylinder_vol", "الهندسة والمساحة", "حجم الأسطوانة", "V = π r² h",
            listOf(FormulaVar("V", "الحجم V", "m³", 31.4159), FormulaVar("r", "نصف القطر r", "m", 1.0), FormulaVar("h", "الارتفاع h", "m", 10.0))
        ) { v -> v.getValue("V") - PI * v.getValue("r").pow(2) * v.getValue("h") },

        simpleDirect("sphere_vol", "الهندسة والمساحة", "حجم الكرة", "V = 4/3 π r³",
            listOf(FormulaVar("V", "الحجم V", "m³", 4.1888), FormulaVar("r", "نصف القطر r", "m", 1.0))
        ) { v -> v.getValue("V") - (4.0 / 3.0) * PI * v.getValue("r").pow(3) },

        simpleDirect("cone_vol", "الهندسة والمساحة", "حجم المخروط", "V = 1/3 π r² h",
            listOf(FormulaVar("V", "الحجم V", "m³", 10.472), FormulaVar("r", "نصف القطر r", "m", 1.0), FormulaVar("h", "الارتفاع h", "m", 10.0))
        ) { v -> v.getValue("V") - (1.0 / 3.0) * PI * v.getValue("r").pow(2) * v.getValue("h") },

        simpleDirect("tri_area", "الهندسة والمساحة", "مساحة مثلث بضلعين وزاوية", "Area = ½ a b sin(C)",
            listOf(FormulaVar("Area", "المساحة", "m²", 15.0), FormulaVar("a", "الضلع a", "m", 6.0), FormulaVar("b", "الضلع b", "m", 5.0), FormulaVar("C", "الزاوية C°", "deg", 90.0))
        ) { v -> v.getValue("Area") - 0.5 * v.getValue("a") * v.getValue("b") * sin(Math.toRadians(v.getValue("C"))) },

        simpleDirect("pythagoras", "الهندسة والمساحة", "فيثاغورس الثلاثي الأبعاد", "d² = x² + y² + z²",
            listOf(FormulaVar("d", "القطر d", "m", 7.0), FormulaVar("x", "x", "m", 2.0), FormulaVar("y", "y", "m", 3.0), FormulaVar("z", "z", "m", 6.0))
        ) { v -> v.getValue("d").pow(2) - (v.getValue("x").pow(2) + v.getValue("y").pow(2) + v.getValue("z").pow(2)) }
    )
}
