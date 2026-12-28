package com.example.ui

import android.app.Application
import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.PhotoMathSolver
import com.example.ai.PhotoMathUiState
import com.example.audio.KeySoundType
import com.example.audio.SoundAndHapticManager
import com.example.data.CalculationRecord
import com.example.data.CalculatorPreferences
import com.example.data.CustomMacro
import com.example.export.PdfExportUiState
import com.example.export.PdfReportGenerator
import com.example.export.PdfReportRequest
import com.example.math.HighPrecisionEngine
import com.example.math.ScientificMathEngine
import com.example.ui.theme.GlassThemePreset
import com.example.util.AppSecurityAndPerf
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

enum class CalcMode(val casioIndex: Int, val code: String, val titleAr: String) {
    STANDARD(1, "COMP", "حساب علمي"),
    COMPLEX(2, "CMPLX", "أعداد مركبة"),
    PROGRAMMER(3, "BASE-N", "المبرمج"),
    MATRICES(4, "MATRIX", "المصفوفات"),
    EQUATIONS(5, "EQUA", "المعادلات"),
    CALCULUS(6, "CALC", "تفاضل وتكامل"),
    GRAPH(7, "GRAPH", "الرسم البياني"),
    CAS(8, "CAS", "الجبر الرمزي"),
    STAT(9, "STAT", "الإحصاء والتوزيعات"),
    TABLE(10, "TABLE", "جدول القيم"),
    CONVERT(11, "CONV", "الثوابت والتحويل"),
    FINANCIAL(12, "FIN", "المالية والاستثمار"),
    PHOTO_SOLVE(13, "SCAN", "مسح المعادلات"),
    GRAPH_3D(14, "3D", "رسم ثلاثي الأبعاد"),
    VECTORS(15, "VECTOR", "المتجهات 3D"),
    DIGITAL(16, "LOGIC", "رقمي وكارنوف"),
    NUMBER_THEORY(17, "N-TH", "نظرية الأعداد"),
    ODE(18, "ODE", "معادلات تفاضلية"),
    FORMULAS(19, "FORM", "مكتبة القوانين"),
    PDF_EXPORT(20, "PDF", "تصدير PDF")
}

class CalculatorViewModel(application: Application) : AndroidViewModel(application) {
    private val prefs = CalculatorPreferences(application)
    private val soundAndHaptic = SoundAndHapticManager.get(application)

    val glassOpacity: StateFlow<Float> = prefs.glassOpacity
    val angleUnit: StateFlow<String> = prefs.angleUnit
    val decimalPlaces: StateFlow<Int> = prefs.decimalPlaces
    val hapticEnabled: StateFlow<Boolean> = prefs.hapticEnabled
    val hapticIntensity: StateFlow<Float> = prefs.hapticIntensity
    val soundEnabled: StateFlow<Boolean> = prefs.soundEnabled
    val soundTypeId: StateFlow<String> = prefs.soundTypeId
    val soundVolume: StateFlow<Float> = prefs.soundVolume
    val autoUpdateCheck: StateFlow<Boolean> = prefs.autoUpdateCheck
    val themePreset: StateFlow<GlassThemePreset> = prefs.themePreset
    val highPrecisionEnabled: StateFlow<Boolean> = prefs.highPrecisionEnabled
    val highPrecisionDigits: StateFlow<Int> = prefs.highPrecisionDigits
    val onboardingCompleted: StateFlow<Boolean> = prefs.onboardingCompleted
    val customMacros: StateFlow<List<CustomMacro>> = prefs.customMacros
    val history: StateFlow<List<CalculationRecord>> = prefs.history

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private val _showOnboardingPreview = MutableStateFlow(false)
    val showOnboardingPreview: StateFlow<Boolean> = _showOnboardingPreview.asStateFlow()

    private val pdfCooldown = AppSecurityAndPerf.ActionCooldown(1_500L)
    private val ocrCooldown = AppSecurityAndPerf.ActionCooldown(1_200L)

    fun showToast(message: String) {
        if (message.isNotBlank()) _toastMessage.value = message
    }

    fun clearToast() {
        _toastMessage.value = null
    }

    fun completeOnboarding() {
        prefs.setOnboardingCompleted(true)
        _showOnboardingPreview.value = false
    }

    fun openOnboardingGuide() {
        _showOnboardingPreview.value = true
    }

    private val _currentTab = MutableStateFlow("calculator")
    val currentTab: StateFlow<String> = _currentTab.asStateFlow()

    private val _calcMode = MutableStateFlow(CalcMode.STANDARD)
    val calcMode: StateFlow<CalcMode> = _calcMode.asStateFlow()

    private val _graphInitExpr = MutableStateFlow("x^2 - 4")
    val graphInitExpr: StateFlow<String> = _graphInitExpr.asStateFlow()

    private val _expression = MutableStateFlow("")
    val expression: StateFlow<String> = _expression.asStateFlow()

    private val _cursorIndex = MutableStateFlow(0)
    val cursorIndex: StateFlow<Int> = _cursorIndex.asStateFlow()

    private val _result = MutableStateFlow("0")
    val result: StateFlow<String> = _result.asStateFlow()

    private val _lastAns = MutableStateFlow(0.0)
    val lastAns: StateFlow<Double> = _lastAns.asStateFlow()

    private val _lastAnsText = MutableStateFlow("0")

    private val _memoryM = MutableStateFlow(0.0)
    val memoryM: StateFlow<Double> = _memoryM.asStateFlow()

    private val _variables = MutableStateFlow(
        mapOf("A" to 0.0, "B" to 0.0, "C" to 0.0, "D" to 0.0, "E" to 0.0, "F" to 0.0, "X" to 0.0, "Y" to 0.0)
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

    private val _showFloatingMiniCalc = MutableStateFlow(false)
    val showFloatingMiniCalc: StateFlow<Boolean> = _showFloatingMiniCalc.asStateFlow()

    private val _photoMathState = MutableStateFlow<PhotoMathUiState>(PhotoMathUiState.Idle)
    val photoMathState: StateFlow<PhotoMathUiState> = _photoMathState.asStateFlow()

    private val _pdfExportState = MutableStateFlow<PdfExportUiState>(PdfExportUiState.Idle)
    val pdfExportState: StateFlow<PdfExportUiState> = _pdfExportState.asStateFlow()

    fun toggleFloatingMiniCalc(force: Boolean? = null) {
        _showFloatingMiniCalc.value = force ?: !_showFloatingMiniCalc.value
    }

    fun generatePdfReport(request: PdfReportRequest) {
        if (!pdfCooldown.tryAcquire()) {
            showToast("جاري تجهيز التقرير، انتظر لحظة...")
            return
        }
        viewModelScope.launch {
            _pdfExportState.value = PdfExportUiState.Generating
            try {
                val ctx = getApplication<Application>()
                val report = PdfReportGenerator.generate(ctx, request)
                val pages = PdfReportGenerator.renderPreviewBitmaps(report.file)
                _pdfExportState.value = PdfExportUiState.Ready(report, pages)
                showToast("تم إنشاء تقرير PDF بنجاح (${report.pageCount} صفحة)")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("CalculatorViewModel", "PDF generation failed", e)
                val msg = e.localizedMessage ?: "تعذر إنشاء ملف PDF"
                _pdfExportState.value = PdfExportUiState.Error(msg)
                showToast("تعذر إنشاء ملف PDF")
            }
        }
    }

    fun openPdfExportFromHistory() {
        _calcMode.value = CalcMode.PDF_EXPORT
        _currentTab.value = "calculator"
        clearModifiers()
    }

    fun solveMathFromPhoto(bitmap: Bitmap) {
        if (!ocrCooldown.tryAcquire()) {
            showToast("جاري قراءة الصورة الحالية...")
            return
        }
        viewModelScope.launch {
            _photoMathState.value = PhotoMathUiState.Loading
            try {
                val solution = PhotoMathSolver.scanAndSolveFromImage(
                    bitmap = bitmap,
                    angleUnit = angleUnit.value,
                    decimalPlaces = decimalPlaces.value
                )
                _photoMathState.value = PhotoMathUiState.Success(solution)
                prefs.addRecord(solution.expression, solution.finalAnswer, "مسح بالصور")
                showToast("تم حل المعادلة وحفظها في السجل")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("CalculatorViewModel", "Local photo OCR math failed", e)
                val msg = e.localizedMessage ?: "تعذر قراءة المعادلة من الصورة. جرّب صورة أوضح أو اكتبها يدوياً."
                _photoMathState.value = PhotoMathUiState.Error(msg)
                showToast("تعذر قراءة المعادلة من الصورة")
            }
        }
    }

    fun solveManualScannedExpression(rawExpr: String, existingLines: List<String> = emptyList()) {
        if (rawExpr.isBlank()) return
        val solution = PhotoMathSolver.solveLocalMath(
            rawInput = rawExpr,
            angleUnit = angleUnit.value,
            decimalPlaces = decimalPlaces.value,
            detectedLines = existingLines
        )
        _photoMathState.value = PhotoMathUiState.Success(solution)
        prefs.addRecord(solution.expression, solution.finalAnswer, "مسح بالصور")
    }

    fun selectTab(tab: String) {
        _currentTab.value = tab
    }

    fun selectMode(mode: CalcMode) {
        _calcMode.value = mode
        clearModifiers()
    }

    fun openInGraph(expr: String) {
        if (expr.isNotBlank()) _graphInitExpr.value = expr
        _calcMode.value = CalcMode.GRAPH
        _currentTab.value = "calculator"
        clearModifiers()
    }

    fun insertConstant(valueExpr: String) {
        _calcMode.value = CalcMode.STANDARD
        _currentTab.value = "calculator"
        insertAtCursor(valueExpr)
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
        _isHyp.value = false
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
        if (list.isEmpty() || _historyCursor.value < 0) {
            _historyCursor.value = -1
            return
        }
        if (_historyCursor.value == 0) {
            _historyCursor.value = -1
            _expression.value = ""
            _cursorIndex.value = 0
            _result.value = "0"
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
        _lastAns.value = valToStore
        _result.value = "$varName → ${ScientificMathEngine.formatResult(valToStore, decimalPlaces.value)}"
        _isStoreMode.value = false
        showToast("تم حفظ القيمة في المتغير $varName")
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
        if (highPrecisionEnabled.value) {
            val hp = HighPrecisionEngine.evaluate(expr, highPrecisionDigits.value, _lastAnsText.value, vars)
            if (hp != null) {
                _lastAnsText.value = hp
                _lastAns.value = hp.toDoubleOrNull() ?: 0.0
                _result.value = hp
                _fractionState.value = 0
                prefs.addRecord(expr, hp, "Casio HP-${highPrecisionDigits.value}")
                clearModifiers()
                return
            }
        }
        val value = ScientificMathEngine.evaluateDouble(expr, angleUnit.value, _lastAns.value, vars)
        if (value == null || value.isNaN() || value.isInfinite()) {
            _result.value = if (value != null && (value.isNaN() || value.isInfinite())) "Math ERROR" else "Syntax ERROR"
        } else {
            _lastAns.value = value
            _lastAnsText.value = value.toString()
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
        if (highPrecisionEnabled.value) {
            val hp = HighPrecisionEngine.evaluate(expr, highPrecisionDigits.value, _lastAnsText.value, vars)
            if (hp != null) {
                _result.value = hp
                return
            }
        }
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
    fun setDecimalPlaces(places: Int) {
        prefs.setDecimalPlaces(places)
        updateLivePreview(_expression.value)
    }
    fun setHapticEnabled(enabled: Boolean) {
        prefs.setHapticEnabled(enabled)
        if (enabled) soundAndHaptic.triggerVibration(true, hapticIntensity.value)
    }
    fun setHapticIntensity(intensity: Float) = prefs.setHapticIntensity(intensity)
    fun previewHaptic() = soundAndHaptic.triggerVibration(true, hapticIntensity.value)

    fun setSoundEnabled(enabled: Boolean) {
        prefs.setSoundEnabled(enabled)
        if (enabled) {
            soundAndHaptic.playKeySound(true, KeySoundType.fromId(soundTypeId.value), soundVolume.value)
        }
    }
    fun setSoundType(type: KeySoundType) {
        prefs.setSoundType(type)
        soundAndHaptic.playKeySound(true, type, soundVolume.value)
    }
    fun setSoundVolume(volume: Float) = prefs.setSoundVolume(volume)
    fun setAutoUpdateCheck(enabled: Boolean) = prefs.setAutoUpdateCheck(enabled)
    fun previewCurrentSound() {
        soundAndHaptic.playKeySound(true, KeySoundType.fromId(soundTypeId.value), soundVolume.value)
    }

    fun triggerKeyFeedback() {
        soundAndHaptic.triggerFeedback(
            hapticEnabled = hapticEnabled.value,
            hapticIntensity = hapticIntensity.value,
            soundEnabled = soundEnabled.value,
            soundType = KeySoundType.fromId(soundTypeId.value),
            soundVolume = soundVolume.value
        )
    }

    fun setThemePreset(preset: GlassThemePreset) = prefs.setThemePreset(preset)
    fun setHighPrecisionEnabled(enabled: Boolean) {
        prefs.setHighPrecisionEnabled(enabled)
        updateLivePreview(_expression.value)
    }
    fun setHighPrecisionDigits(digits: Int) {
        prefs.setHighPrecisionDigits(digits)
        updateLivePreview(_expression.value)
    }
    fun addMacro(label: String, expression: String) {
        prefs.addMacro(label, expression)
        showToast("تمت إضافة الاختصار «${label.trim()}»")
    }
    fun deleteMacro(id: String) {
        prefs.deleteMacro(id)
        showToast("تم حذف الاختصار")
    }
    fun deleteRecord(id: String) {
        prefs.deleteRecord(id)
        showToast("تم حذف العملية من السجل")
    }
    fun clearHistory() {
        prefs.clearHistory()
        showToast("تم مسح السجل بالكامل")
    }
    fun exportJson(): String = prefs.exportHistoryJson()
    fun exportCsv(): String = prefs.exportHistoryCsv()
    fun importHistory(content: String): Int = prefs.importHistory(content)
    fun resetAll() {
        prefs.resetAll()
        _lastAns.value = 0.0
        _lastAnsText.value = "0"
        _memoryM.value = 0.0
        _graphInitExpr.value = "x^2 - 4"
        _calcMode.value = CalcMode.STANDARD
        _variables.value = mapOf("A" to 0.0, "B" to 0.0, "C" to 0.0, "D" to 0.0, "E" to 0.0, "F" to 0.0, "X" to 0.0, "Y" to 0.0)
        clear()
        showToast("تمت إعادة ضبط البيانات والإعدادات")
    }
}
