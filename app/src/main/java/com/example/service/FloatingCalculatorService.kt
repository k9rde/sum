package com.example.service

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.audio.KeySoundType
import com.example.audio.SoundAndHapticManager
import com.example.data.CalculatorPreferences
import com.example.math.ScientificMathEngine
import kotlinx.coroutines.flow.MutableStateFlow
import kotlin.math.abs

class FloatingCalculatorService : Service() {

    private lateinit var windowManager: WindowManager
    private lateinit var layoutParams: WindowManager.LayoutParams
    private var rootContainer: FrameLayout? = null

    private lateinit var prefs: CalculatorPreferences
    private lateinit var feedback: SoundAndHapticManager

    private var miniExpr: String = ""
    private var miniRes: String = "0"
    private var miniAns: Double = 0.0
    private var minimized: Boolean = false

    private var exprView: TextView? = null
    private var resView: TextView? = null
    private var copyView: TextView? = null
    private var bubbleTextView: TextView? = null
    private var expandedCard: LinearLayout? = null
    private var collapsedBubble: LinearLayout? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        prefs = CalculatorPreferences(this)
        feedback = SoundAndHapticManager.get(this)
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager

        startForegroundNotification()
        createOverlayView()
        isRunning.value = true
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopSelf()
            return START_NOT_STICKY
        }
        return START_STICKY
    }

    override fun onDestroy() {
        isRunning.value = false
        rootContainer?.let { view ->
            runCatching { windowManager.removeView(view) }
        }
        rootContainer = null
        super.onDestroy()
    }

    private fun startForegroundNotification() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "الحاسبة العائمة فوق التطبيقات",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "إبقاء الحاسبة المصغرة نشطة فوق التطبيقات الأخرى"
                setShowBadge(false)
            }
            val nm = getSystemService(NotificationManager::class.java)
            nm?.createNotificationChannel(channel)
        }

        val openAppIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val closeIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, FloatingCalculatorService::class.java).apply { action = ACTION_STOP },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(applicationInfo.icon)
            .setContentTitle("حاسبتي العائمة نشطة")
            .setContentText("تعمل فوق التطبيقات الأخرى • اضغط للفتح أو الإغلاق")
            .setOngoing(true)
            .setContentIntent(openAppIntent)
            .addAction(0, "إغلاق العائمة", closeIntent)
            .build()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

    private fun playTap() {
        val sp = getSharedPreferences("calculator_prefs", Context.MODE_PRIVATE)
        feedback.triggerFeedback(
            hapticEnabled = sp.getBoolean("haptic_enabled", prefs.hapticEnabled.value),
            hapticIntensity = sp.getFloat("haptic_intensity", prefs.hapticIntensity.value),
            soundEnabled = sp.getBoolean("sound_enabled", prefs.soundEnabled.value),
            soundType = KeySoundType.fromId(sp.getString("sound_type_id", prefs.soundTypeId.value)),
            soundVolume = sp.getFloat("sound_volume", prefs.soundVolume.value)
        )
    }

    private fun createOverlayView() {
        val windowType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        layoutParams = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            windowType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = dp(24)
            y = dp(110)
        }

        val root = FrameLayout(this)
        val palette = prefs.themePreset.value
        val accentColor = Color.rgb(
            (palette.primaryAccent.red * 255).toInt(),
            (palette.primaryAccent.green * 255).toInt(),
            (palette.primaryAccent.blue * 255).toInt()
        )
        val secondaryColor = Color.rgb(
            (palette.secondaryAccent.red * 255).toInt(),
            (palette.secondaryAccent.green * 255).toInt(),
            (palette.secondaryAccent.blue * 255).toInt()
        )

        // Expanded Card (100% solid dark navy so underlying apps never bleed through)
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            background = GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(Color.parseColor("#FF09182A"), Color.parseColor("#FF040A14"))
            ).apply {
                cornerRadius = dp(22).toFloat()
                setStroke(dp(1) + 1, accentColor)
            }
            setPadding(dp(11), dp(10), dp(11), dp(11))
            elevation = dp(14).toFloat()
            layoutParams = FrameLayout.LayoutParams(dp(284), ViewGroup.LayoutParams.WRAP_CONTENT)
        }

        // Dedicated Top Drag Header Pill (clearly separated above LCD & buttons)
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#FF10243C"))
                cornerRadius = dp(12).toFloat()
                setStroke(1, Color.parseColor("#2EFFFFFF"))
            }
            setPaddingRelative(dp(10), dp(7), dp(8), dp(7))
        }
        val titleTv = TextView(this).apply {
            text = "⋮⋮ الحاسبة العائمة"
            setTextColor(accentColor)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER_VERTICAL or Gravity.START
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
            includeFontPadding = false
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }
        val minBtn = createHeaderChip("—", Color.parseColor("#F8FAFC")) {
            playTap()
            setMinimizedState(true)
        }
        val closeBtn = createHeaderChip("✕", Color.parseColor("#FB7185")) {
            playTap()
            stopSelf()
        }
        header.addView(titleTv)
        header.addView(SpacerView(dp(6)))
        header.addView(minBtn)
        header.addView(SpacerView(dp(6)))
        header.addView(closeBtn)
        attachDragTouch(header)
        card.addView(header)
        card.addView(SpacerView(0, dp(8)))

        // Crisp Solid Dark LCD Box (sits cleanly above keypad)
        val lcdBox = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_LTR
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#FF0E2138"))
                cornerRadius = dp(14).toFloat()
                setStroke(dp(1), Color.parseColor("#7338BDF8"))
            }
            setPadding(dp(11), dp(8), dp(11), dp(8))
        }

        val exprTv = TextView(this).apply {
            text = "0"
            setTextColor(Color.parseColor("#CBD5E1"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f)
            typeface = Typeface.MONOSPACE
            includeFontPadding = false
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.START
            gravity = Gravity.START
        }
        exprView = exprTv

        val resRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(3), 0, 0)
        }
        val copyTv = TextView(this).apply {
            text = "نسخ"
            setTextColor(secondaryColor)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f)
            typeface = Typeface.DEFAULT_BOLD
            includeFontPadding = false
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#222DD4BF"))
                cornerRadius = dp(8).toFloat()
                setStroke(1, secondaryColor)
            }
            setPadding(dp(8), dp(4), dp(8), dp(4))
            setOnClickListener {
                playTap()
                val cm = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                cm?.setPrimaryClip(ClipData.newPlainText("Hasibati Result", miniRes))
                text = "نُسخ ✓"
                postDelayed({ copyView?.text = "نسخ" }, 1100)
            }
        }
        copyView = copyTv

        val resTv = TextView(this).apply {
            text = "0"
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 19f)
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            includeFontPadding = false
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
            gravity = Gravity.END
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }
        resView = resTv

        resRow.addView(copyTv)
        resRow.addView(SpacerView(dp(8)))
        resRow.addView(resTv)
        lcdBox.addView(exprTv)
        lcdBox.addView(resRow)
        card.addView(lcdBox)
        card.addView(SpacerView(0, dp(7)))

        // Keypad Rows
        val keyRows = listOf(
            listOf("C", "⌫", "(", ")", "÷"),
            listOf("7", "8", "9", "√", "×"),
            listOf("4", "5", "6", "^", "−"),
            listOf("1", "2", "3", ".", "+"),
            listOf("0", "π", "Ans", "=")
        )
        keyRows.forEach { row ->
            val rowLayout = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutDirection = View.LAYOUT_DIRECTION_LTR
                setPadding(0, 0, 0, dp(4))
            }
            row.forEachIndexed { idx, key ->
                val isEq = key == "="
                val isClear = key == "C" || key == "⌫"
                val isOp = key in listOf("÷", "×", "−", "+", "^", "√", "(", ")")
                val weight = if (isEq || key == "0") 1.25f else 1f
                val btn = TextView(this).apply {
                    text = key
                    gravity = Gravity.CENTER
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, if (key == "Ans") 11.5f else 14f)
                    typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                    setTextColor(
                        when {
                            isEq -> Color.parseColor("#050B16")
                            isClear -> Color.parseColor("#FB7185")
                            isOp -> accentColor
                            else -> Color.WHITE
                        }
                    )
                    background = GradientDrawable().apply {
                        if (isEq) {
                            colors = intArrayOf(accentColor, secondaryColor)
                            orientation = GradientDrawable.Orientation.LEFT_RIGHT
                        } else {
                            setColor(Color.parseColor("#FF142840"))
                        }
                        cornerRadius = dp(10).toFloat()
                        setStroke(
                            1,
                            if (isEq) Color.parseColor("#80FFFFFF") else Color.parseColor("#38FFFFFF")
                        )
                    }
                    layoutParams = LinearLayout.LayoutParams(0, dp(40), weight).apply {
                        if (idx < row.lastIndex) rightMargin = dp(4)
                    }
                    includeFontPadding = false
                    setOnClickListener {
                        playTap()
                        handleMiniKey(key)
                    }
                }
                rowLayout.addView(btn)
            }
            card.addView(rowLayout)
        }

        // Collapsed Floating Bubble (draggable over apps)
        val bubble = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            visibility = View.GONE
            background = GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                intArrayOf(Color.parseColor("#F50B1D33"), Color.parseColor("#FA071120"))
            ).apply {
                cornerRadius = dp(26).toFloat()
                setStroke(dp(2), accentColor)
            }
            setPadding(dp(12), dp(8), dp(12), dp(8))
            elevation = dp(12).toFloat()
        }
        val bIcon = TextView(this).apply {
            text = "🧮"
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
            setPadding(0, 0, dp(6), 0)
        }
        val bText = TextView(this).apply {
            text = "حاسبتي: $miniRes"
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f)
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        }
        bubbleTextView = bText
        bubble.addView(bIcon)
        bubble.addView(bText)
        attachDragTouch(bubble, onTap = {
            playTap()
            setMinimizedState(false)
        })

        expandedCard = card
        collapsedBubble = bubble
        root.addView(card)
        root.addView(bubble)
        rootContainer = root
        windowManager.addView(root, layoutParams)
    }

    private fun createHeaderChip(label: String, tint: Int, onClick: () -> Unit): TextView {
        return TextView(this).apply {
            text = label
            gravity = Gravity.CENTER
            setTextColor(tint)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            typeface = Typeface.DEFAULT_BOLD
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#20FFFFFF"))
                cornerRadius = dp(14).toFloat()
            }
            layoutParams = LinearLayout.LayoutParams(dp(28), dp(28))
            setOnClickListener { onClick() }
        }
    }

    private fun SpacerView(w: Int = 0, h: Int = 0): View = View(this).apply {
        layoutParams = LinearLayout.LayoutParams(w, h)
    }

    private fun setMinimizedState(min: Boolean) {
        minimized = min
        expandedCard?.visibility = if (min) View.GONE else View.VISIBLE
        collapsedBubble?.visibility = if (min) View.VISIBLE else View.GONE
        bubbleTextView?.text = "حاسبتي: $miniRes"
        runCatching {
            rootContainer?.let { windowManager.updateViewLayout(it, layoutParams) }
        }
    }

    private fun handleMiniKey(key: String) {
        val angleUnit = prefs.angleUnit.value
        val decimals = prefs.decimalPlaces.value
        when (key) {
            "C" -> {
                miniExpr = ""
                miniRes = "0"
            }
            "⌫" -> {
                miniExpr = miniExpr.dropLast(1)
                if (miniExpr.isEmpty()) {
                    miniRes = "0"
                } else {
                    ScientificMathEngine.evaluateDouble(miniExpr, angleUnit, miniAns)?.let { v ->
                        if (v.isFinite()) miniRes = ScientificMathEngine.formatResult(v, decimals)
                    }
                }
            }
            "=" -> {
                val v = ScientificMathEngine.evaluateDouble(miniExpr, angleUnit, miniAns)
                if (v == null || v.isNaN() || v.isInfinite()) {
                    miniRes = "خطأ"
                } else {
                    miniAns = v
                    miniRes = ScientificMathEngine.formatResult(v, decimals)
                }
            }
            "√" -> miniExpr += "√("
            "÷" -> miniExpr += "/"
            "×" -> miniExpr += "*"
            "−" -> miniExpr += "-"
            "π" -> {
                miniExpr += "π"
                ScientificMathEngine.evaluateDouble(miniExpr, angleUnit, miniAns)?.let { v ->
                    if (v.isFinite()) miniRes = ScientificMathEngine.formatResult(v, decimals)
                }
            }
            else -> {
                miniExpr += key
                ScientificMathEngine.evaluateDouble(miniExpr, angleUnit, miniAns)?.let { v ->
                    if (v.isFinite()) miniRes = ScientificMathEngine.formatResult(v, decimals)
                }
            }
        }
        exprView?.text = miniExpr.ifEmpty { "0" }
        resView?.text = miniRes
        bubbleTextView?.text = "حاسبتي: $miniRes"
    }

    private fun attachDragTouch(view: View, onTap: (() -> Unit)? = null) {
        var initX = 0
        var initY = 0
        var touchX = 0f
        var touchY = 0f
        var moved = false

        view.setOnTouchListener { _, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    initX = layoutParams.x
                    initY = layoutParams.y
                    touchX = event.rawX
                    touchY = event.rawY
                    moved = false
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = event.rawX - touchX
                    val dy = event.rawY - touchY
                    if (abs(dx) > 6 || abs(dy) > 6) moved = true
                    val dm = resources.displayMetrics
                    val minTop = dp(32)
                    val maxTop = (dm.heightPixels - dp(120)).coerceAtLeast(minTop)
                    layoutParams.x = (initX + dx.toInt()).coerceIn(-dp(40), (dm.widthPixels - dp(80)).coerceAtLeast(0))
                    layoutParams.y = (initY + dy.toInt()).coerceIn(minTop, maxTop)
                    runCatching {
                        rootContainer?.let { windowManager.updateViewLayout(it, layoutParams) }
                    }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (!moved) onTap?.invoke()
                    true
                }
                else -> false
            }
        }
    }

    companion object {
        private const val CHANNEL_ID = "floating_calc_overlay_channel"
        private const val NOTIFICATION_ID = 9912
        private const val ACTION_STOP = "com.example.service.ACTION_STOP_FLOATING"

        val isRunning = MutableStateFlow(false)

        fun canDrawOverlays(context: Context): Boolean {
            return Build.VERSION.SDK_INT < Build.VERSION_CODES.M || Settings.canDrawOverlays(context)
        }

        fun openOverlayPermissionSettings(context: Context) {
            val intent = Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:${context.packageName}")
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            runCatching { context.startActivity(intent) }
        }

        fun start(context: Context) {
            if (!canDrawOverlays(context)) {
                openOverlayPermissionSettings(context)
                return
            }
            val intent = Intent(context, FloatingCalculatorService::class.java)
            ContextCompat.startForegroundService(context, intent)
        }

        fun stop(context: Context) {
            runCatching {
                context.stopService(Intent(context, FloatingCalculatorService::class.java))
            }
            isRunning.value = false
        }
    }
}
