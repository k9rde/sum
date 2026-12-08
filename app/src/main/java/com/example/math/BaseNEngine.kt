package com.example.math

object BaseNEngine {

    fun parse(value: String, base: Int): Long? {
        val clean = value.trim().replace(" ", "")
        if (clean.isEmpty()) return 0L
        return try {
            if (base == 10) {
                clean.toLongOrNull()
            } else {
                clean.toULongOrNull(base)?.toLong()
            }
        } catch (_: Exception) {
            null
        }
    }

    fun format(value: Long, base: Int): String {
        return when (base) {
            10 -> value.toString()
            16 -> java.lang.Long.toHexString(value).uppercase()
            8 -> java.lang.Long.toOctalString(value)
            2 -> {
                val raw = java.lang.Long.toBinaryString(value)
                raw.reversed().chunked(4).joinToString(" ").reversed()
            }
            else -> value.toString()
        }
    }

    fun bitwiseAnd(a: Long, b: Long): Long = a and b
    fun bitwiseOr(a: Long, b: Long): Long = a or b
    fun bitwiseXor(a: Long, b: Long): Long = a xor b
    fun bitwiseNot(a: Long): Long = a.inv()
    fun shiftLeft(a: Long, bits: Int = 1): Long = a shl bits
    fun shiftRight(a: Long, bits: Int = 1): Long = a shr bits
}
