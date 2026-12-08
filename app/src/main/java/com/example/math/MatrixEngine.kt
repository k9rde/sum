package com.example.math

import kotlin.math.abs

object MatrixEngine {

    fun add(a: Array<DoubleArray>, b: Array<DoubleArray>): Array<DoubleArray> {
        val rows = a.size
        val cols = a[0].size
        if (b.size != rows || b[0].size != cols) {
            throw IllegalArgumentException("أبعاد المصفوفتين غير متطابقة للجمع")
        }
        return Array(rows) { i -> DoubleArray(cols) { j -> a[i][j] + b[i][j] } }
    }

    fun subtract(a: Array<DoubleArray>, b: Array<DoubleArray>): Array<DoubleArray> {
        val rows = a.size
        val cols = a[0].size
        if (b.size != rows || b[0].size != cols) {
            throw IllegalArgumentException("أبعاد المصفوفتين غير متطابقة للطرح")
        }
        return Array(rows) { i -> DoubleArray(cols) { j -> a[i][j] - b[i][j] } }
    }

    fun multiply(a: Array<DoubleArray>, b: Array<DoubleArray>): Array<DoubleArray> {
        val r1 = a.size
        val c1 = a[0].size
        val r2 = b.size
        val c2 = b[0].size
        if (c1 != r2) throw IllegalArgumentException("أبعاد المصفوفة غير متوافقة للضرب")
        val res = Array(r1) { DoubleArray(c2) }
        for (i in 0 until r1) {
            for (j in 0 until c2) {
                var sum = 0.0
                for (k in 0 until c1) sum += a[i][k] * b[k][j]
                res[i][j] = sum
            }
        }
        return res
    }

    fun transpose(a: Array<DoubleArray>): Array<DoubleArray> {
        val rows = a.size
        val cols = a[0].size
        return Array(cols) { j -> DoubleArray(rows) { i -> a[i][j] } }
    }

    fun determinant(matrix: Array<DoubleArray>): Double {
        if (matrix.isEmpty() || matrix.any { it.size != matrix.size }) {
            throw IllegalArgumentException("يجب أن تكون المصفوفة مربعة غير فارغة")
        }
        val n = matrix.size
        if (n == 1) return matrix[0][0]
        if (n == 2) return matrix[0][0] * matrix[1][1] - matrix[0][1] * matrix[1][0]

        val a = Array(n) { r -> DoubleArray(n) { c -> matrix[r][c] } }
        var det = 1.0
        for (i in 0 until n) {
            var pivot = i
            for (j in i + 1 until n) {
                if (abs(a[j][i]) > abs(a[pivot][i])) pivot = j
            }
            if (pivot != i) {
                val temp = a[i]; a[i] = a[pivot]; a[pivot] = temp
                det = -det
            }
            if (abs(a[i][i]) < 1e-12) return 0.0
            det *= a[i][i]
            for (j in i + 1 until n) {
                val factor = a[j][i] / a[i][i]
                for (k in i until n) a[j][k] -= factor * a[i][k]
            }
        }
        return det
    }

    fun inverse(matrix: Array<DoubleArray>): Array<DoubleArray> {
        if (matrix.isEmpty() || matrix.any { it.size != matrix.size }) {
            throw IllegalArgumentException("يجب أن تكون المصفوفة مربعة غير فارغة")
        }
        val n = matrix.size
        val det = determinant(matrix)
        if (abs(det) < 1e-12) throw IllegalArgumentException("المصفوفة ليس لها معكوس (المحدد = 0)")

        val aug = Array(n) { r ->
            DoubleArray(2 * n) { c ->
                when {
                    c < n -> matrix[r][c]
                    c == r + n -> 1.0
                    else -> 0.0
                }
            }
        }
        for (i in 0 until n) {
            var pivot = i
            for (j in i + 1 until n) {
                if (abs(aug[j][i]) > abs(aug[pivot][i])) pivot = j
            }
            val temp = aug[i]; aug[i] = aug[pivot]; aug[pivot] = temp
            val div = aug[i][i]
            for (c in 0 until 2 * n) aug[i][c] /= div
            for (r in 0 until n) {
                if (r != i) {
                    val factor = aug[r][i]
                    for (c in 0 until 2 * n) aug[r][c] -= factor * aug[i][c]
                }
            }
        }
        return Array(n) { r -> DoubleArray(n) { c -> aug[r][c + n] } }
    }

    fun formatMatrix(matrix: Array<DoubleArray>, places: Int = 4): String {
        return matrix.joinToString("\n") { row ->
            "[ " + row.joinToString("  ") { ScientificMathEngine.formatResult(it, places) } + " ]"
        }
    }
}
