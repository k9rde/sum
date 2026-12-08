package com.example.ai

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.util.Log
import com.example.BuildConfig
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory
import com.google.firebase.appcheck.recaptcha.RecaptchaAppCheckProviderFactory
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import kotlin.math.max
import kotlin.math.roundToInt

private const val APP_CHECK_TAG = "AppCheckInit"
private const val AI_SOLVER_TAG = "PhotoMathSolver"

private const val DEBUG_TOKEN_EXTRA = "FIREBASE_APPCHECK_DEBUG_TOKEN"
private const val DEBUG_STORE_PREFIX = "com.google.firebase.appcheck.debug.store."
private const val DEBUG_SECRET_KEY = "com.google.firebase.appcheck.debug.DEBUG_SECRET"
private const val RECAPTCHA_SITE_KEY_RES = "recaptcha_site_key"

private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

fun configureAppCheck(context: Context, intent: Intent?) {
    try {
        if (FirebaseApp.getApps(context).isEmpty()) {
            FirebaseApp.initializeApp(context)
        }
        if (FirebaseApp.getApps(context).isEmpty()) {
            Log.w(APP_CHECK_TAG, "FirebaseApp unavailable; skipping App Check initialization.")
            return
        }

        if (BuildConfig.DEBUG) {
            val debugToken = intent?.getStringExtra(DEBUG_TOKEN_EXTRA)
            if (!debugToken.isNullOrEmpty()) {
                val persistenceKey = FirebaseApp.getInstance().persistenceKey
                val prefs = context.getSharedPreferences(
                    "$DEBUG_STORE_PREFIX$persistenceKey",
                    Context.MODE_PRIVATE
                )
                // Synchronous commit ensures DebugAppCheckProviderFactory sees the token immediately.
                prefs.edit()
                    .putString(DEBUG_SECRET_KEY, debugToken)
                    .commit()
                Log.d(APP_CHECK_TAG, "App Check debug secret configured successfully.")
            } else {
                Log.w(APP_CHECK_TAG, "No debug token found in Intent extra.")
            }

            FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                DebugAppCheckProviderFactory.getInstance()
            )
            Log.d(APP_CHECK_TAG, "DebugAppCheckProviderFactory installed.")
        } else {
            val resId = context.resources.getIdentifier(RECAPTCHA_SITE_KEY_RES, "string", context.packageName)
            if (resId != 0) {
                val siteKey = context.getString(resId)
                if (siteKey.isNotBlank()) {
                    FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                        RecaptchaAppCheckProviderFactory.getInstance(siteKey)
                    )
                    Log.d(APP_CHECK_TAG, "RecaptchaAppCheckProviderFactory installed.")
                } else {
                    Log.e(APP_CHECK_TAG, "recaptcha_site_key resource string is blank.")
                }
            } else {
                Log.e(APP_CHECK_TAG, "recaptcha_site_key string resource not found in package.")
            }
        }
    } catch (e: Exception) {
        Log.e(APP_CHECK_TAG, "Failed to initialize Firebase App Check", e)
    }
}

data class PhotoMathSolution(
    val expression: String,
    val finalAnswer: String,
    val explanation: String,
    val steps: List<String>
)

sealed interface PhotoMathUiState {
    data object Idle : PhotoMathUiState
    data object Loading : PhotoMathUiState
    data class Streaming(val partialText: String) : PhotoMathUiState
    data class Success(val solution: PhotoMathSolution) : PhotoMathUiState
    data class Error(val message: String) : PhotoMathUiState
}

object PhotoMathSolver {

    private val solutionSchema = Schema.obj(
        properties = mapOf(
            "expression" to Schema.string(description = "Exact recognized mathematical expression or equation in plain text notation"),
            "finalAnswer" to Schema.string(description = "Concise final mathematical answer or solutions"),
            "explanation" to Schema.string(description = "Brief clear Arabic summary of what problem is solved"),
            "steps" to Schema.array(
                items = Schema.string(),
                description = "Ordered clear Arabic step-by-step solution steps"
            )
        )
    )

    private fun buildConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = solutionSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = buildConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = buildConfig(ThinkingLevel.MINIMAL)
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(block: suspend (GenerativeModel) -> T): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(AI_SOLVER_TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(AI_SOLVER_TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    fun prepareBitmapForUpload(source: Bitmap, maxDim: Int = 1280): Bitmap {
        val w = source.width.coerceAtLeast(1)
        val h = source.height.coerceAtLeast(1)
        val scale = if (max(w, h) > maxDim) maxDim.toFloat() / max(w, h).toFloat() else 1f
        val targetW = (w * scale).roundToInt().coerceAtLeast(1)
        val targetH = (h * scale).roundToInt().coerceAtLeast(1)
        val scaled = if (scale < 1f) Bitmap.createScaledBitmap(source, targetW, targetH, true) else source
        // Verify compressed payload remains well under 20MB inline limit
        val checkStream = ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.JPEG, 85, checkStream)
        if (checkStream.size() > 12 * 1024 * 1024 && maxDim > 720) {
            return prepareBitmapForUpload(scaled, 720)
        }
        return scaled
    }

    suspend fun solveFromImage(
        bitmap: Bitmap,
        userHint: String = "",
        onStreamingChunk: (String) -> Unit
    ): PhotoMathSolution {
        val prepared = prepareBitmapForUpload(bitmap)
        val hintLine = if (userHint.isNotBlank()) "\nملاحظة المستخدم: $userHint" else ""
        val prompt = content {
            image(prepared)
            text(
                "اقرأ المسألة الرياضية أو المعادلة أو التكامل أو المشتقة أو النظام الموجود في هذه الصورة بدقة تامة، " +
                    "ثم قدّم الحل الصحيح خطوة بخطوة باللغة العربية الواضحة. " +
                    "في حقل expression اكتب الصيغة الرياضية بصياغة قياسية مثل 2*x^2 - 5*x + 2 = 0 أو sin(x).$hintLine"
            )
        }

        val jsonString = runWithFallback { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onStreamingChunk(buffer.toString())
                }
            }
            buffer.toString()
        }

        if (jsonString.isBlank()) {
            throw IllegalStateException("لم يُرجع الذكاء الاصطناعي أي استجابة.")
        }

        val json = JSONObject(jsonString)
        val expression = json.optString("expression", "").ifBlank { "مسألة غير واضحة" }
        val finalAnswer = json.optString("finalAnswer", "").ifBlank { "تعذر استخراج النتيجة" }
        val explanation = json.optString("explanation", "")
        val stepsArray = json.optJSONArray("steps")
        val steps = if (stepsArray != null) {
            (0 until stepsArray.length()).mapNotNull { idx ->
                stepsArray.optString(idx).takeIf { it.isNotBlank() }
            }
        } else {
            emptyList()
        }
        return PhotoMathSolution(
            expression = expression,
            finalAnswer = finalAnswer,
            explanation = explanation,
            steps = steps
        )
    }
}
