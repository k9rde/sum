package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

enum class KeySoundType(val id: String, val titleAr: String, val subtitleAr: String) {
    IPHONE_TOCK("iphone_tock", "نقر الآيفون (iOS Tock)", "صوت كيبورد الآيفون الكلاسيكي الأصلي"),
    IOS_GLASS("ios_glass", "زجاج الآيفون الخفيف", "نقرة كريستال ناعمة وعصرية"),
    MECH_BLUE("mech_blue", "ميكانيكي أزرق", "طقطقة كيبورد ميكانيكي واضحة"),
    MECH_BROWN("mech_brown", "ميكانيكي هادئ", "نقرة عميقة مريحة للأذن"),
    CASIO_KEY("casio_key", "أزرار كاسيو", "ضغطة أزرار الحاسبة العلمية"),
    WATER_DROP("water_drop", "قطرة ماء", "صوت قطرة ناعمة وسلسة"),
    POP_BUBBLE("pop_bubble", "فقاعة Pop", "نقرة خفيفة سريعة"),
    MARIMBA("marimba", "ماريمبا خشبية", "نغمة خشبية هادئة");

    companion object {
        fun fromId(id: String?): KeySoundType =
            entries.firstOrNull { it.id == id } ?: IPHONE_TOCK
    }
}

object SoundSynthesizer {
    const val SAMPLE_RATE = 44100

    fun synthesizeSamples(type: KeySoundType): ShortArray {
        val durationMs = when (type) {
            KeySoundType.IPHONE_TOCK -> 20
            KeySoundType.IOS_GLASS -> 16
            KeySoundType.MECH_BLUE -> 24
            KeySoundType.MECH_BROWN -> 22
            KeySoundType.CASIO_KEY -> 18
            KeySoundType.WATER_DROP -> 42
            KeySoundType.POP_BUBBLE -> 28
            KeySoundType.MARIMBA -> 46
        }
        val count = (SAMPLE_RATE * durationMs) / 1000
        val out = ShortArray(count)
        var noiseSeed = 1337L

        fun nextNoise(): Double {
            noiseSeed = (noiseSeed * 1103515245L + 12345L) and 0x7fffffffL
            return (noiseSeed.toDouble() / 0x7fffffffL) * 2.0 - 1.0
        }

        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE
            val progress = i.toDouble() / count
            val sample = when (type) {
                KeySoundType.IPHONE_TOCK -> {
                    // Authentic iOS Tock: crisp short noise transient + damped twin wooden body resonances
                    val envBody = exp(-t * 210.0)
                    val envClick = exp(-t * 950.0)
                    val body = sin(2.0 * PI * 940.0 * t) * 0.58 + sin(2.0 * PI * 1820.0 * t) * 0.34
                    val click = nextNoise() * 0.42 * envClick
                    (body * envBody + click) * 0.85
                }
                KeySoundType.IOS_GLASS -> {
                    val env = exp(-t * 280.0)
                    val tone = sin(2.0 * PI * 1720.0 * t) * 0.65 + sin(2.0 * PI * 3440.0 * t) * 0.25
                    val tap = nextNoise() * exp(-t * 1100.0) * 0.25
                    (tone * env + tap) * 0.82
                }
                KeySoundType.MECH_BLUE -> {
                    // Double-stage mechanical switch snap
                    val mainClick = (sin(2.0 * PI * 2650.0 * t) * 0.55 + nextNoise() * 0.50) * exp(-t * 360.0)
                    val bottomOut = if (t > 0.008) {
                        val dt = t - 0.008
                        (sin(2.0 * PI * 1120.0 * dt) * 0.55 + nextNoise() * 0.25) * exp(-dt * 240.0)
                    } else 0.0
                    (mainClick + bottomOut * 0.75) * 0.85
                }
                KeySoundType.MECH_BROWN -> {
                    val env = exp(-t * 220.0)
                    val thud = sin(2.0 * PI * 540.0 * t) * 0.68 + sin(2.0 * PI * 1280.0 * t) * 0.28
                    val friction = nextNoise() * exp(-t * 650.0) * 0.22
                    (thud * env + friction) * 0.85
                }
                KeySoundType.CASIO_KEY -> {
                    val env = exp(-t * 260.0)
                    val crisp = sin(2.0 * PI * 1380.0 * t) * 0.62 + sin(2.0 * PI * 2760.0 * t) * 0.22
                    val transient = nextNoise() * exp(-t * 900.0) * 0.30
                    (crisp * env + transient) * 0.82
                }
                KeySoundType.WATER_DROP -> {
                    val freq = 520.0 + 780.0 * progress
                    phase += 2.0 * PI * freq / SAMPLE_RATE
                    val env = sin(PI * progress) * exp(-t * 55.0)
                    sin(phase) * env * 0.88
                }
                KeySoundType.POP_BUBBLE -> {
                    val freq = 320.0 + 520.0 * progress
                    phase += 2.0 * PI * freq / SAMPLE_RATE
                    val env = exp(-t * 145.0) * (1.0 - exp(-t * 1200.0))
                    sin(phase) * env * 0.95
                }
                KeySoundType.MARIMBA -> {
                    val env = exp(-t * 95.0) * (1.0 - exp(-t * 1500.0))
                    val tone = sin(2.0 * PI * 880.0 * t) * 0.72 +
                        sin(2.0 * PI * 1760.0 * t) * 0.24 * exp(-t * 150.0)
                    tone * env * 0.85
                }
            }
            val clamped = sample.coerceIn(-1.0, 1.0)
            out[i] = (clamped * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    fun buildWavBytes(samples: ShortArray, sampleRate: Int = SAMPLE_RATE): ByteArray {
        val dataSize = samples.size * 2
        val totalSize = 36 + dataSize
        val baos = ByteArrayOutputStream(44 + dataSize)
        fun writeIntLe(v: Int) {
            baos.write(v and 0xFF)
            baos.write((v shr 8) and 0xFF)
            baos.write((v shr 16) and 0xFF)
            baos.write((v shr 24) and 0xFF)
        }
        fun writeShortLe(v: Int) {
            baos.write(v and 0xFF)
            baos.write((v shr 8) and 0xFF)
        }
        baos.write("RIFF".toByteArray(Charsets.US_ASCII))
        writeIntLe(totalSize)
        baos.write("WAVE".toByteArray(Charsets.US_ASCII))
        baos.write("fmt ".toByteArray(Charsets.US_ASCII))
        writeIntLe(16) // PCM chunk size
        writeShortLe(1) // AudioFormat = PCM
        writeShortLe(1) // Mono
        writeIntLe(sampleRate)
        writeIntLe(sampleRate * 2)
        writeShortLe(2) // BlockAlign
        writeShortLe(16) // BitsPerSample
        baos.write("data".toByteArray(Charsets.US_ASCII))
        writeIntLe(dataSize)
        for (s in samples) {
            writeShortLe(s.toInt())
        }
        return baos.toByteArray()
    }
}

class SoundAndHapticManager(context: Context) {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val soundPool: SoundPool = SoundPool.Builder()
        .setMaxStreams(6)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
        )
        .build()

    private val soundIds = mutableMapOf<KeySoundType, Int>()
    private val loadedIds = mutableSetOf<Int>()

    @Volatile
    private var initialized = false

    private val vibrator: Vibrator? by lazy {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = appContext.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            vm?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            appContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }

    init {
        soundPool.setOnLoadCompleteListener { _, sampleId, status ->
            if (status == 0) {
                loadedIds.add(sampleId)
            }
        }
        prepareSoundsAsync()
    }

    private fun prepareSoundsAsync() {
        if (initialized) return
        initialized = true
        scope.launch {
            runCatching {
                val dir = File(appContext.cacheDir, "key_sounds").apply {
                    if (!exists()) mkdirs()
                }
                KeySoundType.entries.forEach { type ->
                    val wavFile = File(dir, "${type.id}_v1.wav")
                    if (!wavFile.exists() || wavFile.length() < 44L) {
                        val samples = SoundSynthesizer.synthesizeSamples(type)
                        val bytes = SoundSynthesizer.buildWavBytes(samples)
                        FileOutputStream(wavFile).use { it.write(bytes) }
                    }
                    val sid = soundPool.load(wavFile.absolutePath, 1)
                    soundIds[type] = sid
                }
            }
        }
    }

    fun playKeySound(enabled: Boolean, type: KeySoundType, volume: Float = 0.8f) {
        if (!enabled || volume <= 0.01f) return
        val sid = soundIds[type] ?: return
        if (sid in loadedIds) {
            val vol = volume.coerceIn(0.05f, 1.0f)
            soundPool.play(sid, vol, vol, 1, 0, 1.0f)
        }
    }

    fun triggerVibration(enabled: Boolean, intensity: Float = 0.65f) {
        if (!enabled || intensity <= 0.01f) return
        val vib = vibrator ?: return
        if (!vib.hasVibrator()) return
        val clamped = intensity.coerceIn(0.1f, 1.0f)
        val durationMs = (10f + clamped * 36f).toLong().coerceIn(10L, 46L)
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val amp = if (vib.hasAmplitudeControl()) {
                    (38f + clamped * 217f).toInt().coerceIn(38, 255)
                } else {
                    VibrationEffect.DEFAULT_AMPLITUDE
                }
                vib.vibrate(VibrationEffect.createOneShot(durationMs, amp))
            } else {
                @Suppress("DEPRECATION")
                vib.vibrate(durationMs)
            }
        }
    }

    fun triggerFeedback(
        hapticEnabled: Boolean,
        hapticIntensity: Float,
        soundEnabled: Boolean,
        soundType: KeySoundType,
        soundVolume: Float
    ) {
        triggerVibration(hapticEnabled, hapticIntensity)
        playKeySound(soundEnabled, soundType, soundVolume)
    }

    companion object {
        @Volatile
        private var instance: SoundAndHapticManager? = null

        fun get(context: Context): SoundAndHapticManager {
            return instance ?: synchronized(this) {
                instance ?: SoundAndHapticManager(context).also { instance = it }
            }
        }
    }
}
