package com.example.math

import kotlin.math.*

data class ComplexNumber(val real: Double, val imag: Double) {
    fun format(places: Int = 4): String {
        val cleanR = if (abs(real) < 1e-12) 0.0 else real
        val cleanI = if (abs(imag) < 1e-12) 0.0 else imag
        val r = ScientificMathEngine.formatResult(cleanR, places)
        val i = ScientificMathEngine.formatResult(abs(cleanI), places)
        return if (cleanI >= 0) "$r + ${i}i" else "$r − ${i}i"
    }

    override fun toString(): String = format(4)
}

object ComplexEngine {

    fun add(a: ComplexNumber, b: ComplexNumber) = ComplexNumber(a.real + b.real, a.imag + b.imag)

    fun subtract(a: ComplexNumber, b: ComplexNumber) = ComplexNumber(a.real - b.real, a.imag - b.imag)

    fun multiply(a: ComplexNumber, b: ComplexNumber): ComplexNumber {
        return ComplexNumber(
            a.real * b.real - a.imag * b.imag,
            a.real * b.imag + a.imag * b.real
        )
    }

    fun divide(a: ComplexNumber, b: ComplexNumber): ComplexNumber {
        val denom = b.real * b.real + b.imag * b.imag
        if (denom < 1e-15) throw IllegalArgumentException("القسمة على صفر غير معرفة")
        return ComplexNumber(
            (a.real * b.real + a.imag * b.imag) / denom,
            (a.imag * b.real - a.real * b.imag) / denom
        )
    }

    fun magnitude(a: ComplexNumber): Double = hypot(a.real, a.imag)

    fun argumentDegrees(a: ComplexNumber): Double = Math.toDegrees(atan2(a.imag, a.real))

    fun conjugate(a: ComplexNumber): ComplexNumber = ComplexNumber(a.real, -a.imag)

    fun fromPolar(r: Double, angleDeg: Double): ComplexNumber {
        val rad = Math.toRadians(angleDeg)
        return ComplexNumber(r * cos(rad), r * sin(rad))
    }

    fun toPolarString(a: ComplexNumber, places: Int = 4): String {
        val mag = ScientificMathEngine.formatResult(magnitude(a), places)
        val arg = ScientificMathEngine.formatResult(argumentDegrees(a), places)
        return "$mag ∠ $arg°"
    }
}
