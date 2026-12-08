package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.example.data.CalculationRecord
import com.example.data.CalculatorPreferences
import com.example.math.ScientificMathEngine
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class CalcMode(val casioIndex: Int, val code: String, val titleAr: String) {
    STANDARD(1, "COMP", "حساب علمي"),
    COMPLEX(2, "CMPLX", "أعداد مركبة"),
    PROGRAMMER(3, "BASE-N", "المبرمج"),
    MATRICES(4, "MATRIX", "المصفوفات"),
    EQUATIONS(5, "EQUA", "المعادلات"),
    CALCULUS(6, "CALC", "تفاضل وتكامل")
}

class CalculatorViewModel(application: Application) : AndroidViewModel(application) {
    private val prefs = CalculatorPreferences(application)

    val glassOpacity: StateFlow<Float> = prefs.glassOpacity
    val angleUnit: StateFlow<String> = prefs.angleUnit
    val decimalPlaces: StateFlow<Int> = prefs.decimalPlaces
    val hapticEnabled: StateFlow<Boolean> = prefs.hapticEnabled
    val history: StateFlow<List<CalculationRecord>> = prefs.history

    private val _currentTab = MutableStateFlow("calculator")
    val currentTab: StateFlow<String> = _currentTab.asStateFlow()

    private val _calcMode = MutableStateFlow(CalcMode.STANDARD)
    val calcMode: StateFlow<CalcMode> = _calcMode.asStateFlow()

    private val _expression = MutableStateFlow("")
    val expression: StateFlow<String> = _expression.asStateFlow()

    private val _cursorIndex = MutableStateFlow(0)
    val cursorIndex: StateFlow<Int> = _cursorIndex.asStateFlow()

    private val _result = MutableStateFlow("0")
    val result: StateFlow<String> = _result.asStateFlow()

    private val _lastAns = MutableStateFlow(0.0)
    val lastAns: StateFlow<Double> = _lastAns.asStateFlow()

    private val _memoryM = MutableStateFlow(0.0)
    val memoryM: StateFlow<Double> = _memoryM.asStateFlow()

    private val _variables = MutableStateFlow(
        mapOf("A" to 0.0, "B" to 0.0, "C" to 0.0, "D" to 0.0, "X" to 0.0, "Y" to 0.0)
    )
    val variables: StateFlow<Map<String, Double>> = _variables.asStateFlow()

    private val _isShift = MutableStateFlow(false)
    val isShift: StateFlow<Boolean> = _isShift.asStateFlow()

    private val _isAlpha = MutableStateFlow(false)
    val isAlpha: StateFlow<Boolean> = _isAlpha.asStateFlow()

    private val _isHyp = MutableStateFlow(false)
    val isHyp: StateFlow<Boolean> = _isHyp.asStateFlow()

    private val _isStoreMode = MutableStateFlow(false)
    val isStoreMode: StateFlow<Boolean> = _isStoreMode.asStateFlow()

    private val _fractionState = MutableStateFlow(0) // 0=decimal, 1=improper fraction, 2=mixed fraction
    val fractionState: StateFlow<Int> = _fractionState.asStateFlow()

    private val _historyCursor = MutableStateFlow(-1)

    fun selectTab(tab: String) {
        _currentTab.value = tab
    }

    fun selectMode(mode: CalcMode) {
        _calcMode.value = mode
        clearModifiers()
    }

    fun toggleShift() {
        _isShift.value = !_isShift.value
        if (_isShift.value) _isAlpha.value = false
    }

    fun toggleAlpha() {
        _isAlpha.value = !_isAlpha.value
        if (_isAlpha.value) _isShift.value = false
    }

    fun toggleHyp() {
        _isHyp.value = !_isHyp.value
    }

    fun toggleStoreMode() {
        _isStoreMode.value = !_isStoreMode.value
        _isShift.value = false
        _isAlpha.value = false
    }

    fun clearModifiers() {
        _isShift.value = false
        _isAlpha.value = false
        _isStoreMode.value = false
    }

    fun insertAtCursor(token: String) {
        val expr = _expression.value
        val pos = _cursorIndex.value.coerceIn(0, expr.length)
        val next = expr.substring(0, pos) + token + expr.substring(pos)
        _expression.value = next
        _cursorIndex.value = pos + token.length
        _fractionState.value = 0
        _historyCursor.value = -1
        clearModifiers()
        updateLivePreview(next)
    }

    fun moveCursorLeft() {
        _cursorIndex.value = (_cursorIndex.value - 1).coerceAtLeast(0)
    }

    fun moveCursorRight() {
        _cursorIndex.value = (_cursorIndex.value + 1).coerceAtMost(_expression.value.length)
    }

    fun historyUp() {
        val list = history.value
        if (list.isEmpty()) return
        val nextIdx = (_historyCursor.value + 1).coerceAtMost(list.lastIndex)
        _historyCursor.value = nextIdx
        val item = list[nextIdx]
        _expression.value = item.expression
        _cursorIndex.value = item.expression.length
        _result.value = item.result
    }

    fun historyDown() {
        val list = history.value
        if (list.isEmpty() || _historyCursor.value <= 0) {
            _historyCursor.value = -1
            return
        }
        val nextIdx = _historyCursor.value - 1
        _historyCursor.value = nextIdx
        val item = list[nextIdx]
        _expression.value = item.expression
        _cursorIndex.value = item.expression.length
        _result.value = item.result
    }

    fun backspace() {
        val expr = _expression.value
        val pos = _cursorIndex.value.coerceIn(0, expr.length)
        if (pos > 0) {
            val next = expr.substring(0, pos - 1) + expr.substring(pos)
            _expression.value = next
            _cursorIndex.value = pos - 1
            _fractionState.value = 0
            updateLivePreview(next)
        }
    }

    fun clear() {
        _expression.value = ""
        _cursorIndex.value = 0
        _result.value = "0"
        _fractionState.value = 0
        _historyCursor.value = -1
        clearModifiers()
    }

    fun storeIntoVariable(varName: String) {
        val valToStore = currentNumericValue() ?: _lastAns.value
        if (varName == "M") {
            _memoryM.value = valToStore
        } else {
            _variables.value = _variables.value.toMutableMap().apply { put(varName, valToStore) }
        }
        _result.value = "$varName → ${ScientificMathEngine.formatResult(valToStore, decimalPlaces.value)}"
        _isStoreMode.value = false
    }

    fun memoryAdd(subtract: Boolean = false) {
        val v = currentNumericValue() ?: return
        _memoryM.value = if (subtract) _memoryM.value - v else _memoryM.value + v
        clearModifiers()
    }

    fun formatAsDms() {
        val v = currentNumericValue() ?: return
        _result.value = ScientificMathEngine.toDmsString(v)
        clearModifiers()
    }

    fun formatAsEng() {
        val v = currentNumericValue() ?: return
        _result.value = ScientificMathEngine.toEngineeringString(v, decimalPlaces.value)
        clearModifiers()
    }

    fun evaluateStandard() {
        val expr = _expression.value
        if (expr.isBlank()) return
        val vars = _variables.value + ("M" to _memoryM.value)
        val value = ScientificMathEngine.evaluateDouble(expr, angleUnit.value, _lastAns.value, vars)
        if (value == null || value.isNaN() || value.isInfinite()) {
            _result.value = if (value != null && (value.isNaN() || value.isInfinite())) "Math ERROR" else "Syntax ERROR"
        } else {
            _lastAns.value = value
            val formatted = ScientificMathEngine.formatResult(value, decimalPlaces.value)
            _result.value = formatted
            _fractionState.value = 0
            prefs.addRecord(expr, formatted, "Casio ${angleUnit.value}")
        }
        clearModifiers()
    }

    fun toggleFractionSD(forceMixed: Boolean = false) {
        val numeric = currentNumericValue() ?: return
        if (forceMixed) {
            val mixed = ScientificMathEngine.toFractionString(numeric, mixed = true)
            if (mixed != null) {
                _result.value = mixed
                _fractionState.value = 2
            }
            clearModifiers()
            return
        }
        if (_fractionState.value == 0) {
            val frac = ScientificMathEngine.toFractionString(numeric, mixed = false)
            if (frac != null) {
                _result.value = frac
                _fractionState.value = 1
            }
        } else {
            _result.value = ScientificMathEngine.formatResult(numeric, decimalPlaces.value)
            _fractionState.value = 0
        }
        clearModifiers()
    }

    private fun currentNumericValue(): Double? {
        val vars = _variables.value + ("M" to _memoryM.value)
        return ScientificMathEngine.evaluateDouble(_expression.value, angleUnit.value, _lastAns.value, vars)
            ?: _result.value.toDoubleOrNull()
            ?: _lastAns.value
    }

    private fun updateLivePreview(expr: String) {
        if (expr.isBlank()) {
            _result.value = "0"
            return
        }
        val vars = _variables.value + ("M" to _memoryM.value)
        val preview = ScientificMathEngine.evaluateDouble(expr, angleUnit.value, _lastAns.value, vars)
        if (preview != null && !preview.isNaN() && !preview.isInfinite()) {
            _result.value = ScientificMathEngine.formatResult(preview, decimalPlaces.value)
        }
    }

    fun updateResultAndSave(expression: String, result: String, modeLabel: String) {
        _expression.value = expression
        _cursorIndex.value = expression.length
        _result.value = result
        prefs.addRecord(expression, result, modeLabel)
    }

    fun reuseFromHistory(record: CalculationRecord) {
        _calcMode.value = CalcMode.STANDARD
        _expression.value = record.expression
        _cursorIndex.value = record.expression.length
        _result.value = record.result
        _currentTab.value = "calculator"
    }

    fun setGlassOpacity(value: Float) = prefs.setGlassOpacity(value)
    fun setAngleUnit(unit: String) {
        prefs.setAngleUnit(unit)
        updateLivePreview(_expression.value)
    }
    fun cycleAngleUnit() {
        val next = when (angleUnit.value) {
            "DEG" -> "RAD"
            "RAD" -> "GRAD"
            else -> "DEG"
        }
        setAngleUnit(next)
    }
    fun setDecimalPlaces(places: Int) = prefs.setDecimalPlaces(places)
    fun setHapticEnabled(enabled: Boolean) = prefs.setHapticEnabled(enabled)
    fun deleteRecord(id: String) = prefs.deleteRecord(id)
    fun clearHistory() = prefs.clearHistory()
    fun exportJson(): String = prefs.exportHistoryJson()
    fun exportCsv(): String = prefs.exportHistoryCsv()
    fun importHistory(content: String): Int = prefs.importHistory(content)
    fun resetAll() {
        prefs.resetAll()
        _memoryM.value = 0.0
        _variables.value = mapOf("A" to 0.0, "B" to 0.0, "C" to 0.0, "D" to 0.0, "X" to 0.0, "Y" to 0.0)
        clear()
    }
}
