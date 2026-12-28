package com.example.data

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import com.example.audio.KeySoundType
import com.example.ui.theme.GlassThemePreset
import com.example.util.AppSecurityAndPerf
import com.squareup.moshi.JsonAdapter
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class CalculatorPreferences(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("calculator_prefs", Context.MODE_PRIVATE)
    private val moshi: Moshi = Moshi.Builder().add(KotlinJsonAdapterFactory()).build()
    private val historyAdapter: JsonAdapter<List<CalculationRecord>> = moshi.adapter(
        Types.newParameterizedType(List::class.java, CalculationRecord::class.java)
    )
    private val macrosAdapter: JsonAdapter<List<CustomMacro>> = moshi.adapter(
        Types.newParameterizedType(List::class.java, CustomMacro::class.java)
    )

    private val _glassOpacity = MutableStateFlow(prefs.getFloat("glass_opacity", 0.14f))
    val glassOpacity: StateFlow<Float> = _glassOpacity.asStateFlow()

    private val _angleUnit = MutableStateFlow(prefs.getString("angle_unit", "DEG") ?: "DEG")
    val angleUnit: StateFlow<String> = _angleUnit.asStateFlow()

    private val _decimalPlaces = MutableStateFlow(prefs.getInt("decimal_places", 6))
    val decimalPlaces: StateFlow<Int> = _decimalPlaces.asStateFlow()

    private val _hapticEnabled = MutableStateFlow(prefs.getBoolean("haptic_enabled", true))
    val hapticEnabled: StateFlow<Boolean> = _hapticEnabled.asStateFlow()

    private val _hapticIntensity = MutableStateFlow(prefs.getFloat("haptic_intensity", 0.70f))
    val hapticIntensity: StateFlow<Float> = _hapticIntensity.asStateFlow()

    private val _soundEnabled = MutableStateFlow(prefs.getBoolean("sound_enabled", true))
    val soundEnabled: StateFlow<Boolean> = _soundEnabled.asStateFlow()

    private val _soundTypeId = MutableStateFlow(
        prefs.getString("sound_type_id", KeySoundType.IPHONE_TOCK.id) ?: KeySoundType.IPHONE_TOCK.id
    )
    val soundTypeId: StateFlow<String> = _soundTypeId.asStateFlow()

    private val _soundVolume = MutableStateFlow(prefs.getFloat("sound_volume", 0.85f))
    val soundVolume: StateFlow<Float> = _soundVolume.asStateFlow()

    private val _autoUpdateCheck = MutableStateFlow(prefs.getBoolean("auto_update_check", true))
    val autoUpdateCheck: StateFlow<Boolean> = _autoUpdateCheck.asStateFlow()

    private val _themePreset = MutableStateFlow(
        GlassThemePreset.fromId(prefs.getString("theme_preset", GlassThemePreset.CYAN_DARK.id))
    )
    val themePreset: StateFlow<GlassThemePreset> = _themePreset.asStateFlow()

    private val _highPrecisionEnabled = MutableStateFlow(prefs.getBoolean("high_precision_enabled", false))
    val highPrecisionEnabled: StateFlow<Boolean> = _highPrecisionEnabled.asStateFlow()

    private val _highPrecisionDigits = MutableStateFlow(prefs.getInt("high_precision_digits", 50))
    val highPrecisionDigits: StateFlow<Int> = _highPrecisionDigits.asStateFlow()

    private val _onboardingCompleted = MutableStateFlow(prefs.getBoolean("onboarding_completed", false))
    val onboardingCompleted: StateFlow<Boolean> = _onboardingCompleted.asStateFlow()

    private val _customMacros = MutableStateFlow(loadMacros())
    val customMacros: StateFlow<List<CustomMacro>> = _customMacros.asStateFlow()

    private val _history = MutableStateFlow<List<CalculationRecord>>(loadHistory())
    val history: StateFlow<List<CalculationRecord>> = _history.asStateFlow()

    fun setGlassOpacity(opacity: Float) {
        val clamped = opacity.coerceIn(0.05f, 0.50f)
        prefs.edit().putFloat("glass_opacity", clamped).apply()
        _glassOpacity.value = clamped
    }

    fun setAngleUnit(unit: String) {
        prefs.edit().putString("angle_unit", unit).apply()
        _angleUnit.value = unit
    }

    fun setDecimalPlaces(places: Int) {
        val clamped = places.coerceIn(2, 12)
        prefs.edit().putInt("decimal_places", clamped).apply()
        _decimalPlaces.value = clamped
    }

    fun setHapticEnabled(enabled: Boolean) {
        prefs.edit().putBoolean("haptic_enabled", enabled).apply()
        _hapticEnabled.value = enabled
    }

    fun setHapticIntensity(intensity: Float) {
        val clamped = intensity.coerceIn(0.15f, 1.0f)
        prefs.edit().putFloat("haptic_intensity", clamped).apply()
        _hapticIntensity.value = clamped
    }

    fun setSoundEnabled(enabled: Boolean) {
        prefs.edit().putBoolean("sound_enabled", enabled).apply()
        _soundEnabled.value = enabled
    }

    fun setSoundType(type: KeySoundType) {
        prefs.edit().putString("sound_type_id", type.id).apply()
        _soundTypeId.value = type.id
    }

    fun setSoundVolume(volume: Float) {
        val clamped = volume.coerceIn(0.10f, 1.0f)
        prefs.edit().putFloat("sound_volume", clamped).apply()
        _soundVolume.value = clamped
    }

    fun setAutoUpdateCheck(enabled: Boolean) {
        prefs.edit().putBoolean("auto_update_check", enabled).apply()
        _autoUpdateCheck.value = enabled
    }

    fun setOnboardingCompleted(completed: Boolean) {
        prefs.edit().putBoolean("onboarding_completed", completed).apply()
        _onboardingCompleted.value = completed
    }

    fun setThemePreset(preset: GlassThemePreset) {
        prefs.edit().putString("theme_preset", preset.id).apply()
        _themePreset.value = preset
    }

    fun setHighPrecisionEnabled(enabled: Boolean) {
        prefs.edit().putBoolean("high_precision_enabled", enabled).apply()
        _highPrecisionEnabled.value = enabled
    }

    fun setHighPrecisionDigits(digits: Int) {
        val clamped = digits.coerceIn(20, 100)
        prefs.edit().putInt("high_precision_digits", clamped).apply()
        _highPrecisionDigits.value = clamped
    }

    fun addMacro(label: String, expression: String) {
        val cleanLabel = label.trim()
        val cleanExpr = expression.trim()
        if (cleanLabel.isEmpty() || cleanExpr.isEmpty()) return
        val next = (_customMacros.value + CustomMacro(label = cleanLabel, expression = cleanExpr)).take(8)
        saveMacros(next)
    }

    fun deleteMacro(id: String) {
        saveMacros(_customMacros.value.filter { it.id != id })
    }

    fun addRecord(expression: String, result: String, mode: String) {
        val list = _history.value.toMutableList()
        list.add(0, CalculationRecord(expression = expression, result = result, mode = mode))
        if (list.size > 150) list.removeAt(list.lastIndex)
        saveHistory(list)
    }

    fun deleteRecord(id: String) {
        saveHistory(_history.value.filter { it.id != id })
    }

    fun clearHistory() {
        saveHistory(emptyList())
    }

    fun resetAll() {
        clearHistory()
        setGlassOpacity(0.14f)
        setAngleUnit("DEG")
        setDecimalPlaces(6)
        setHapticEnabled(true)
        setHapticIntensity(0.70f)
        setSoundEnabled(true)
        setSoundType(KeySoundType.IPHONE_TOCK)
        setSoundVolume(0.85f)
        setAutoUpdateCheck(true)
        setThemePreset(GlassThemePreset.CYAN_DARK)
        setHighPrecisionEnabled(false)
        setHighPrecisionDigits(50)
        saveMacros(defaultMacros())
    }

    fun importHistory(content: String): Int {
        if (content.length > AppSecurityAndPerf.MAX_IMPORT_PAYLOAD_CHARS) {
            Log.w(TAG, "Rejected oversized history import (${content.length} chars)")
            return 0
        }
        val trimmed = content.trim()
        if (trimmed.isEmpty()) return 0
        if (trimmed.startsWith("[")) {
            return importJson(trimmed)
        }
        return importCsv(trimmed)
    }

    private fun importJson(json: String): Int {
        return try {
            val imported = (historyAdapter.fromJson(json) ?: return 0)
                .take(AppSecurityAndPerf.MAX_IMPORT_RECORDS)
            val seenIds = _history.value.mapTo(mutableSetOf()) { it.id }
            val normalized = imported.map { rec ->
                val uniqueId = if (rec.id.isBlank() || !seenIds.add(rec.id)) {
                    java.util.UUID.randomUUID().toString().also { seenIds.add(it) }
                } else rec.id
                rec.copy(
                    id = uniqueId,
                    expression = rec.expression.take(500),
                    result = rec.result.take(500),
                    mode = rec.mode.take(64)
                )
            }
            val merged = (normalized + _history.value)
                .distinctBy { "${it.expression}|${it.result}|${it.timestamp}" }
                .distinctBy { it.id }
                .take(150)
            saveHistory(merged)
            normalized.size
        } catch (e: Exception) {
            Log.w(TAG, "JSON history import failed", e)
            0
        }
    }

    private fun importCsv(csv: String): Int {
        return try {
            val lines = csv.lines().filter { it.isNotBlank() }
            if (lines.isEmpty()) return 0
            val startIdx = if (lines.first().startsWith("ID,", ignoreCase = true)) 1 else 0
            val endIdx = minOf(lines.size, startIdx + AppSecurityAndPerf.MAX_IMPORT_RECORDS)
            val seenIds = _history.value.mapTo(mutableSetOf()) { it.id }
            val imported = mutableListOf<CalculationRecord>()
            for (i in startIdx until endIdx) {
                val cols = parseCsvLine(lines[i])
                if (cols.size >= 4) {
                    val rawId = cols[0].trim()
                    val uniqueId = if (rawId.isBlank() || !seenIds.add(rawId)) {
                        java.util.UUID.randomUUID().toString().also { seenIds.add(it) }
                    } else rawId
                    imported.add(
                        CalculationRecord(
                            id = uniqueId,
                            expression = cols[1].take(500),
                            result = cols[2].take(500),
                            mode = cols[3].take(64),
                            timestamp = cols.getOrNull(4)?.toLongOrNull() ?: System.currentTimeMillis()
                        )
                    )
                }
            }
            if (imported.isEmpty()) return 0
            val merged = (imported + _history.value)
                .distinctBy { "${it.expression}|${it.result}|${it.timestamp}" }
                .distinctBy { it.id }
                .take(150)
            saveHistory(merged)
            imported.size
        } catch (e: Exception) {
            Log.w(TAG, "CSV history import failed", e)
            0
        }
    }

    private fun parseCsvLine(line: String): List<String> {
        val result = mutableListOf<String>()
        val sb = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < line.length) {
            val c = line[i]
            if (c == '"') {
                if (inQuotes && i + 1 < line.length && line[i + 1] == '"') {
                    sb.append('"')
                    i++
                } else {
                    inQuotes = !inQuotes
                }
            } else if (c == ',' && !inQuotes) {
                result.add(sb.toString())
                sb.clear()
            } else {
                sb.append(c)
            }
            i++
        }
        result.add(sb.toString())
        return result
    }

    fun exportHistoryJson(): String {
        return try {
            historyAdapter.toJson(_history.value)
        } catch (e: Exception) {
            Log.w(TAG, "JSON history export failed", e)
            "[]"
        }
    }

    fun exportHistoryCsv(): String {
        val sb = StringBuilder("ID,Expression,Result,Mode,Timestamp\n")
        for (item in _history.value) {
            sb.append('"').append(AppSecurityAndPerf.sanitizeCsvCell(item.id)).append("\",")
            sb.append('"').append(AppSecurityAndPerf.sanitizeCsvCell(item.expression)).append("\",")
            sb.append('"').append(AppSecurityAndPerf.sanitizeCsvCell(item.result)).append("\",")
            sb.append('"').append(AppSecurityAndPerf.sanitizeCsvCell(item.mode)).append("\",")
            sb.append(item.timestamp).append('\n')
        }
        return sb.toString()
    }

    private fun loadHistory(): List<CalculationRecord> {
        val json = prefs.getString("history_json", null) ?: return emptyList()
        return try {
            (historyAdapter.fromJson(json) ?: emptyList()).distinctBy { it.id }
        } catch (e: Exception) {
            Log.w(TAG, "Failed to load saved history", e)
            emptyList()
        }
    }

    private fun saveHistory(list: List<CalculationRecord>) {
        try {
            val uniqueList = list.distinctBy { it.id }
            prefs.edit().putString("history_json", historyAdapter.toJson(uniqueList)).apply()
            _history.value = uniqueList
        } catch (e: Exception) {
            Log.w(TAG, "Failed to persist history", e)
        }
    }

    private fun defaultMacros(): List<CustomMacro> = listOf(
        CustomMacro("m_sq", "x² + 2x", "^2+2×"),
        CustomMacro("m_circle", "πr²", "π×()^2"),
        CustomMacro("m_hyp", "√(a²+b²)", "√(^2+^2)")
    )

    private fun loadMacros(): List<CustomMacro> {
        val json = prefs.getString("custom_macros_json", null) ?: return defaultMacros()
        return try {
            macrosAdapter.fromJson(json) ?: defaultMacros()
        } catch (e: Exception) {
            Log.w(TAG, "Failed to load custom macros", e)
            defaultMacros()
        }
    }

    private fun saveMacros(list: List<CustomMacro>) {
        try {
            prefs.edit().putString("custom_macros_json", macrosAdapter.toJson(list)).apply()
            _customMacros.value = list
        } catch (e: Exception) {
            Log.w(TAG, "Failed to persist custom macros", e)
        }
    }

    companion object {
        private const val TAG = "CalculatorPreferences"
    }
}
