package com.example.math

import java.math.BigDecimal
import java.math.BigInteger
import java.math.MathContext
import kotlin.math.abs

data class NibbleGroup(
    val bits: String,
    val digit: String
)

data class Ieee754Breakdown(
    val sign: String,
    val exponent: String,
    val mantissa: String,
    val hexWord: String,
    val fullBits: String
)

data class DigitalConversionResult(
    val valid: Boolean,
    val isFractional: Boolean,
    val binaryGrouped: String,
    val binaryRaw: String,
    val octal: String,
    val decimalSigned: String,
    val decimalUnsigned: String,
    val hex: String,
    val onesComplement: String,
    val twosComplement: String,
    val bcd: String,
    val grayCode: String,
    val binToHexNibbles: List<NibbleGroup>,
    val binToOctGroups: List<NibbleGroup>,
    val errorMsg: String? = null
)

object DigitalRadixEngine {

    fun maskForWidth(width: Int): ULong = when (width) {
        8 -> 0xFFUL
        16 -> 0xFFFFUL
        32 -> 0xFFFFFFFFUL
        else -> ULong.MAX_VALUE
    }

    fun convertAll(
        rawInput: String,
        sourceBase: Int,
        bitWidth: Int = 16,
        signed: Boolean = false
    ): DigitalConversionResult {
        val cleaned = rawInput.trim()
            .replace(" ", "")
            .replace("_", "")
            .uppercase()
        if (cleaned.isEmpty()) {
            return DigitalConversionResult(
                valid = false, isFractional = false, binaryGrouped = "0", binaryRaw = "0",
                octal = "0", decimalSigned = "0", decimalUnsigned = "0", hex = "0",
                onesComplement = "0", twosComplement = "0", bcd = "0000", grayCode = "0",
                binToHexNibbles = listOf(NibbleGroup("0000", "0")),
                binToOctGroups = listOf(NibbleGroup("000", "0")),
                errorMsg = "أدخل قيمة للتحويل"
            )
        }

        if (cleaned.contains(".")) {
            return convertFractional(cleaned, sourceBase)
        }

        val widthMask = maskForWidth(bitWidth)
        val parsedLong = try {
            if (sourceBase == 10 && cleaned.startsWith("-")) {
                cleaned.toLong().toULong() and widthMask
            } else {
                val neg = cleaned.startsWith("-")
                val body = if (neg) cleaned.substring(1) else cleaned
                val u = body.toULong(sourceBase)
                val masked = if (neg) (u.inv() + 1UL) else u
                masked and widthMask
            }
        } catch (_: Exception) {
            return DigitalConversionResult(
                valid = false, isFractional = false, binaryGrouped = "-", binaryRaw = "-",
                octal = "-", decimalSigned = "-", decimalUnsigned = "-", hex = "-",
                onesComplement = "-", twosComplement = "-", bcd = "-", grayCode = "-",
                binToHexNibbles = emptyList(), binToOctGroups = emptyList(),
                errorMsg = "صيغة غير صالحة للنظام ذي الأساس $sourceBase"
            )
        }

        val rawBinUnpadded = parsedLong.toString(2)
        val displayBinPadded = if (bitWidth <= 32) {
            rawBinUnpadded.padStart(bitWidth, '0').takeLast(bitWidth)
        } else {
            rawBinUnpadded
        }
        val groupedBin = displayBinPadded.reversed().chunked(4).joinToString(" ").reversed()

        val unsignedVal = parsedLong.toString(10)
        val signBit = 1UL shl (bitWidth - 1)
        val signedVal = if ((parsedLong and signBit) != 0UL && bitWidth < 64) {
            val sub = (parsedLong and widthMask).toLong() - (1L shl bitWidth)
            sub.toString()
        } else if (bitWidth == 64) {
            parsedLong.toLong().toString()
        } else {
            parsedLong.toString(10)
        }

        val hexStr = parsedLong.toString(16).uppercase()
        val octStr = parsedLong.toString(8)

        val ones = (parsedLong.inv() and widthMask).toString(2).padStart(minOf(bitWidth, 32), '0')
            .reversed().chunked(4).joinToString(" ").reversed()
        val twos = ((parsedLong.inv() + 1UL) and widthMask).toString(2).padStart(minOf(bitWidth, 32), '0')
            .reversed().chunked(4).joinToString(" ").reversed()

        val decForBcd = if (signed) abs(signedVal.toLongOrNull() ?: 0L) else parsedLong.toLong().coerceAtLeast(0L)
        val bcdStr = decimalToBcd(decForBcd)
        val grayVal = binaryToGray(parsedLong)
        val grayStr = grayVal.toString(2).padStart(rawBinUnpadded.length, '0')
            .reversed().chunked(4).joinToString(" ").reversed()

        return DigitalConversionResult(
            valid = true,
            isFractional = false,
            binaryGrouped = groupedBin,
            binaryRaw = rawBinUnpadded,
            octal = octStr,
            decimalSigned = signedVal,
            decimalUnsigned = unsignedVal,
            hex = hexStr,
            onesComplement = ones,
            twosComplement = twos,
            bcd = bcdStr,
            grayCode = grayStr,
            binToHexNibbles = binaryToHexNibbles(rawBinUnpadded),
            binToOctGroups = binaryToOctalGroups(rawBinUnpadded)
        )
    }

    private fun convertFractional(cleaned: String, sourceBase: Int): DigitalConversionResult {
        val negative = cleaned.startsWith("-")
        val body = if (negative) cleaned.substring(1) else cleaned
        val parts = body.split(".")
        if (parts.size != 2 || parts[0].isEmpty() && parts[1].isEmpty()) {
            return DigitalConversionResult(
                valid = false, isFractional = true, binaryGrouped = "-", binaryRaw = "-",
                octal = "-", decimalSigned = "-", decimalUnsigned = "-", hex = "-",
                onesComplement = "-", twosComplement = "-", bcd = "-", grayCode = "-",
                binToHexNibbles = emptyList(), binToOctGroups = emptyList(),
                errorMsg = "صيغة كسرية غير صالحة"
            )
        }

        val intPartStr = parts[0].ifEmpty { "0" }
        val fracPartStr = parts[1]

        val decValue: BigDecimal = try {
            val intBig = BigInteger(intPartStr, sourceBase).toBigDecimal()
            var fracSum = BigDecimal.ZERO
            var basePow = BigDecimal.valueOf(sourceBase.toLong())
            val mc = MathContext(24)
            for (ch in fracPartStr) {
                val d = ch.digitToIntOrNull(sourceBase) ?: throw IllegalArgumentException("bad digit")
                fracSum = fracSum.add(BigDecimal.valueOf(d.toLong()).divide(basePow, mc), mc)
                basePow = basePow.multiply(BigDecimal.valueOf(sourceBase.toLong()))
            }
            val total = intBig.add(fracSum)
            if (negative) total.negate() else total
        } catch (_: Exception) {
            return DigitalConversionResult(
                valid = false, isFractional = true, binaryGrouped = "-", binaryRaw = "-",
                octal = "-", decimalSigned = "-", decimalUnsigned = "-", hex = "-",
                onesComplement = "-", twosComplement = "-", bcd = "-", grayCode = "-",
                binToHexNibbles = emptyList(), binToOctGroups = emptyList(),
                errorMsg = "أرقام غير صالحة للأساس $sourceBase"
            )
        }

        val prefix = if (decValue < BigDecimal.ZERO) "-" else ""
        val absDec = decValue.abs()
        val binStr = prefix + bigDecimalToBase(absDec, 2, 16)
        val octStr = prefix + bigDecimalToBase(absDec, 8, 12)
        val hexStr = prefix + bigDecimalToBase(absDec, 16, 12)
        val decStr = decValue.stripTrailingZeros().toPlainString()

        val intBin = absDec.toBigInteger().toString(2)
        return DigitalConversionResult(
            valid = true,
            isFractional = true,
            binaryGrouped = binStr,
            binaryRaw = binStr,
            octal = octStr,
            decimalSigned = decStr,
            decimalUnsigned = decStr,
            hex = hexStr,
            onesComplement = "غير متاح للكسور",
            twosComplement = "غير متاح للكسور",
            bcd = "غير متاح للكسور",
            grayCode = "للجزء الصحيح: ${binaryToGray(absDec.toBigInteger().toLong().toULong()).toString(2)}",
            binToHexNibbles = binaryToHexNibbles(intBin),
            binToOctGroups = binaryToOctalGroups(intBin)
        )
    }

    private fun bigDecimalToBase(value: BigDecimal, targetBase: Int, maxFracDigits: Int): String {
        val intPart = value.toBigInteger()
        var frac = value.subtract(intPart.toBigDecimal())
        val intStr = intPart.toString(targetBase).uppercase()
        if (frac.compareTo(BigDecimal.ZERO) == 0) return intStr
        val sb = StringBuilder(intStr).append(".")
        val baseDec = BigDecimal.valueOf(targetBase.toLong())
        var count = 0
        while (frac.compareTo(BigDecimal.ZERO) > 0 && count < maxFracDigits) {
            frac = frac.multiply(baseDec)
            val digit = frac.toInt()
            sb.append(digit.toString(targetBase).uppercase())
            frac = frac.subtract(BigDecimal.valueOf(digit.toLong()))
            count++
        }
        return sb.toString().trimEnd('0').let { if (it.endsWith(".")) "${it}0" else it }
    }

    fun binaryToHexNibbles(binInput: String): List<NibbleGroup> {
        val clean = binInput.filter { it == '0' || it == '1' }.ifEmpty { "0" }
        val rem = clean.length % 4
        val padded = if (rem == 0) clean else clean.padStart(clean.length + (4 - rem), '0')
        return padded.chunked(4).map { chunk ->
            val v = chunk.toInt(2)
            NibbleGroup(chunk, v.toString(16).uppercase())
        }
    }

    fun binaryToOctalGroups(binInput: String): List<NibbleGroup> {
        val clean = binInput.filter { it == '0' || it == '1' }.ifEmpty { "0" }
        val rem = clean.length % 3
        val padded = if (rem == 0) clean else clean.padStart(clean.length + (3 - rem), '0')
        return padded.chunked(3).map { chunk ->
            val v = chunk.toInt(2)
            NibbleGroup(chunk, v.toString(8))
        }
    }

    fun decimalToBcd(n: Long): String {
        val digits = abs(n).toString()
        return digits.map { ch ->
            (ch - '0').toString(2).padStart(4, '0')
        }.joinToString(" ")
    }

    fun bcdToDecimal(bcd: String): Long? {
        val clean = bcd.filter { it == '0' || it == '1' }
        if (clean.isEmpty() || clean.length % 4 != 0) return null
        val sb = StringBuilder()
        for (chunk in clean.chunked(4)) {
            val d = chunk.toInt(2)
            if (d > 9) return null
            sb.append(d)
        }
        return sb.toString().toLongOrNull()
    }

    fun binaryToGray(binary: ULong): ULong = binary xor (binary shr 1)

    fun grayToBinary(gray: ULong): ULong {
        var b = gray
        var mask = gray shr 1
        while (mask != 0UL) {
            b = b xor mask
            mask = mask shr 1
        }
        return b
    }

    fun asciiToHexBinDec(text: String): Triple<String, String, String> {
        if (text.isEmpty()) return Triple("", "", "")
        val bytes = text.toByteArray(Charsets.UTF_8)
        val hex = bytes.joinToString(" ") { "%02X".format(it.toInt() and 0xFF) }
        val bin = bytes.joinToString(" ") { Integer.toBinaryString(it.toInt() and 0xFF).padStart(8, '0') }
        val dec = bytes.joinToString(" ") { (it.toInt() and 0xFF).toString() }
        return Triple(hex, bin, dec)
    }

    fun hexToAscii(hexInput: String): String {
        val clean = hexInput.replace(" ", "").replace("0x", "", ignoreCase = true)
        if (clean.isEmpty() || clean.length % 2 != 0) return ""
        return try {
            val bytes = clean.chunked(2).map { it.toInt(16).toByte() }.toByteArray()
            String(bytes, Charsets.UTF_8)
        } catch (_: Exception) {
            ""
        }
    }

    fun floatToIeee754(value: Float): Ieee754Breakdown {
        val bits = java.lang.Float.floatToIntBits(value)
        val bin = Integer.toBinaryString(bits).padStart(32, '0')
        val hex = Integer.toHexString(bits).uppercase().padStart(8, '0')
        return Ieee754Breakdown(
            sign = bin.substring(0, 1),
            exponent = bin.substring(1, 9),
            mantissa = bin.substring(9, 32),
            hexWord = "0x$hex",
            fullBits = bin
        )
    }
}

data class TruthTableRow(
    val inputs: List<Int>,
    val output: Int
)

data class KMapResult(
    val sopExpression: String,
    val primeImplicants: List<String>,
    val minterms: List<Int>
)

object KarnaughEngine {

    fun grayOrder(bits: Int): List<Int> = when (bits) {
        1 -> listOf(0, 1)
        2 -> listOf(0, 1, 3, 2)
        else -> listOf(0, 1)
    }

    fun grayBitsLabel(value: Int, bits: Int): String = value.toString(2).padStart(bits, '0')

    fun evaluateTruthTable(expr: String, numVars: Int): List<TruthTableRow>? {
        val safeVars = numVars.coerceIn(2, 4)
        val totalRows = 1 shl safeVars
        val varNames = listOf("A", "B", "C", "D").take(safeVars)
        val normalized = normalizeBoolExpr(expr) ?: return null
        return try {
            val rows = mutableListOf<TruthTableRow>()
            for (mask in 0 until totalRows) {
                val env = mutableMapOf<String, Boolean>()
                val inputBits = mutableListOf<Int>()
                for (i in 0 until safeVars) {
                    val bit = (mask shr (safeVars - 1 - i)) and 1
                    inputBits.add(bit)
                    env[varNames[i]] = (bit == 1)
                }
                val out = if (BoolParser(normalized, env).parseOr()) 1 else 0
                rows.add(TruthTableRow(inputBits, out))
            }
            rows
        } catch (_: Exception) {
            null
        }
    }

    private fun normalizeBoolExpr(raw: String): String? {
        if (raw.isBlank()) return null
        return raw.uppercase()
            .replace("XNOR", "=")
            .replace("NAND", "@")
            .replace("NOR", "#")
            .replace("XOR", "^")
            .replace("AND", "&")
            .replace("OR", "|")
            .replace("NOT", "!")
            .replace("*", "&")
            .replace("+", "|")
            .replace("~", "!")
            .replace("·", "&")
            .replace(" ", "")
    }

    private class BoolParser(private val s: String, private val env: Map<String, Boolean>) {
        var pos = 0

        fun parseOr(): Boolean {
            var v = parseXor()
            while (pos < s.length) {
                when (s[pos]) {
                    '|' -> { pos++; val r = parseXor(); v = v || r }
                    '#' -> { pos++; val r = parseXor(); v = !(v || r) } // NOR
                    else -> break
                }
            }
            return v
        }

        private fun parseXor(): Boolean {
            var v = parseAnd()
            while (pos < s.length) {
                when (s[pos]) {
                    '^' -> { pos++; val r = parseAnd(); v = v xor r }
                    '=' -> { pos++; val r = parseAnd(); v = (v == r) } // XNOR
                    else -> break
                }
            }
            return v
        }

        private fun parseAnd(): Boolean {
            var v = parseUnary()
            while (pos < s.length) {
                when (s[pos]) {
                    '&' -> { pos++; val r = parseUnary(); v = v && r }
                    '@' -> { pos++; val r = parseUnary(); v = !(v && r) } // NAND
                    else -> break
                }
            }
            return v
        }

        private fun parseUnary(): Boolean {
            if (pos < s.length && s[pos] == '!') {
                pos++
                return !parseUnary()
            }
            var v = parsePrimary()
            while (pos < s.length && s[pos] == '\'') {
                pos++
                v = !v
            }
            return v
        }

        private fun parsePrimary(): Boolean {
            if (pos >= s.length) throw IllegalArgumentException("Unexpected end")
            return when (val ch = s[pos]) {
                '(' -> {
                    pos++
                    val v = parseOr()
                    if (pos < s.length && s[pos] == ')') pos++
                    v
                }
                '0' -> { pos++; false }
                '1' -> { pos++; true }
                in 'A'..'D' -> {
                    pos++
                    env[ch.toString()] ?: false
                }
                else -> throw IllegalArgumentException("Bad token $ch")
            }
        }
    }

    private data class Implicant(
        val bits: Int,
        val mask: Int, // 1 = don't care bit in implicant
        val covered: Set<Int>
    )

    fun minimizeSop(numVars: Int, ones: Set<Int>, dontCares: Set<Int> = emptySet()): KMapResult {
        val vars = numVars.coerceIn(2, 4)
        val total = 1 shl vars
        val validOnes = ones.filter { it in 0 until total }.toSet()
        val validDC = dontCares.filter { it in 0 until total && it !in validOnes }.toSet()

        if (validOnes.isEmpty()) {
            return KMapResult("0", emptyList(), emptyList())
        }
        if ((validOnes + validDC).size == total && validOnes.isNotEmpty()) {
            return KMapResult("1", listOf("1"), validOnes.sorted())
        }

        val allMinterms = (validOnes + validDC).sorted()
        var current = allMinterms.map { m -> Implicant(m, 0, setOf(m)) }.toSet()
        val primeImplicants = mutableSetOf<Implicant>()

        while (current.isNotEmpty()) {
            val next = mutableSetOf<Implicant>()
            val used = mutableSetOf<Implicant>()
            val list = current.toList()
            for (i in list.indices) {
                for (j in i + 1 until list.size) {
                    val a = list[i]
                    val b = list[j]
                    if (a.mask == b.mask) {
                        val diff = (a.bits xor b.bits) and a.mask.inv()
                        if (diff != 0 && (diff and (diff - 1)) == 0) {
                            used.add(a)
                            used.add(b)
                            next.add(
                                Implicant(
                                    bits = a.bits and diff.inv(),
                                    mask = a.mask or diff,
                                    covered = a.covered + b.covered
                                )
                            )
                        }
                    }
                }
            }
            for (imp in list) {
                if (imp !in used) primeImplicants.add(imp)
            }
            current = next
        }

        // Cover only validOnes greedily starting with essential prime implicants
        val uncovered = validOnes.toMutableSet()
        val chosen = mutableListOf<Implicant>()
        val remaining = primeImplicants.toMutableList()

        // Essential PIs
        for (m in validOnes) {
            val covering = remaining.filter { m in it.covered }
            if (covering.size == 1) {
                val ess = covering.first()
                if (ess !in chosen) {
                    chosen.add(ess)
                    uncovered.removeAll(ess.covered)
                }
            }
        }

        // Greedy cover remaining
        while (uncovered.isNotEmpty() && remaining.isNotEmpty()) {
            val best = remaining.maxByOrNull { imp ->
                val covers = imp.covered.count { it in uncovered }
                // Prefer larger implicant (more masked bits) then more covered minterms
                covers * 100 + Integer.bitCount(imp.mask)
            } ?: break
            if (best.covered.none { it in uncovered }) break
            chosen.add(best)
            uncovered.removeAll(best.covered)
            remaining.remove(best)
        }

        val terms = chosen.map { formatImplicant(it, vars) }.distinct()
        return KMapResult(
            sopExpression = terms.joinToString(" + ").ifEmpty { "1" },
            primeImplicants = terms,
            minterms = validOnes.sorted()
        )
    }

    private fun formatImplicant(imp: Implicant, vars: Int): String {
        val names = listOf("A", "B", "C", "D")
        val sb = StringBuilder()
        for (i in 0 until vars) {
            val bitPos = vars - 1 - i
            val bitMask = 1 shl bitPos
            if ((imp.mask and bitMask) == 0) {
                val isOne = (imp.bits and bitMask) != 0
                sb.append(names[i])
                if (!isOne) sb.append("'")
            }
        }
        return sb.toString().ifEmpty { "1" }
    }
}

data class NumberTheorySummary(
    val n: Long,
    val isPrime: Boolean,
    val factorization: String,
    val divisorsCount: Int,
    val eulerTotient: Long
)

object NumberTheoryEngine {

    fun isPrime(n: Long): Boolean {
        if (n < 2L) return false
        return BigInteger.valueOf(n).isProbablePrime(30)
    }

    fun primeFactorization(n: Long): List<Pair<Long, Int>> {
        if (n < 2L) return emptyList()
        var rem = n
        val factors = mutableListOf<Pair<Long, Int>>()
        var count2 = 0
        while (rem % 2L == 0L) {
            count2++
            rem /= 2L
        }
        if (count2 > 0) factors.add(2L to count2)

        var d = 3L
        while (d * d <= rem) {
            var count = 0
            while (rem % d == 0L) {
                count++
                rem /= d
            }
            if (count > 0) factors.add(d to count)
            d += 2L
        }
        if (rem > 1L) factors.add(rem to 1)
        return factors
    }

    fun formatFactorization(n: Long): String {
        if (n <= 1L) return n.toString()
        val factors = primeFactorization(n)
        return factors.joinToString(" × ") { (p, exp) ->
            if (exp == 1) "$p" else "$p^$exp"
        }
    }

    fun eulerTotient(n: Long): Long {
        if (n <= 0L) return 0L
        if (n == 1L) return 1L
        var result = n
        for ((p, _) in primeFactorization(n)) {
            result = result - result / p
        }
        return result
    }

    fun analyzeNumber(n: Long): NumberTheorySummary {
        val absN = abs(n)
        val factors = primeFactorization(absN)
        val divs = if (absN == 0L) 0 else factors.fold(1) { acc, (_, e) -> acc * (e + 1) }
        return NumberTheorySummary(
            n = absN,
            isPrime = isPrime(absN),
            factorization = if (absN < 2L) absN.toString() else formatFactorization(absN),
            divisorsCount = divs,
            eulerTotient = if (absN >= 1L) eulerTotient(absN) else 0L
        )
    }

    fun gcd(a: Long, b: Long): Long {
        var x = abs(a)
        var y = abs(b)
        while (y != 0L) {
            val t = x % y
            x = y
            y = t
        }
        return x
    }

    fun gcdList(nums: List<Long>): Long =
        nums.fold(0L) { acc, v -> gcd(acc, v) }

    fun lcmList(nums: List<Long>): Long {
        if (nums.isEmpty()) return 0L
        var acc = abs(nums.first())
        for (i in 1 until nums.size) {
            val v = abs(nums[i])
            if (acc == 0L || v == 0L) return 0L
            val g = gcd(acc, v)
            acc = (acc / g) * v
        }
        return acc
    }

    fun extendedGcd(a: Long, b: Long): Triple<Long, Long, Long> {
        var oldR = a; var r = b
        var oldS = 1L; var s = 0L
        var oldT = 0L; var t = 1L
        while (r != 0L) {
            val q = oldR / r
            val nextR = oldR - q * r; oldR = r; r = nextR
            val nextS = oldS - q * s; oldS = s; s = nextS
            val nextT = oldT - q * t; oldT = t; t = nextT
        }
        return if (oldR < 0L) Triple(-oldR, -oldS, -oldT) else Triple(oldR, oldS, oldT)
    }

    fun modPow(base: Long, exp: Long, mod: Long): Long? {
        if (mod <= 0L || exp < 0L) return null
        return BigInteger.valueOf(base).modPow(BigInteger.valueOf(exp), BigInteger.valueOf(mod)).toLong()
    }

    fun modInverse(a: Long, mod: Long): Long? {
        if (mod <= 1L) return null
        return try {
            BigInteger.valueOf(a).modInverse(BigInteger.valueOf(mod)).toLong()
        } catch (_: Exception) {
            null
        }
    }

    fun convertArbitraryBase(value: String, fromBase: Int, toBase: Int): String? {
        if (fromBase !in 2..36 || toBase !in 2..36) return null
        val clean = value.trim().replace(" ", "").uppercase()
        if (clean.isEmpty()) return null
        return try {
            val big = BigInteger(clean, fromBase)
            big.toString(toBase).uppercase()
        } catch (_: Exception) {
            null
        }
    }
}
