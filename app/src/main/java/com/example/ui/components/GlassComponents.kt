package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.content.pm.Signature
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.util.Log
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.FileProvider
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.BuildConfig
import com.example.R
import com.example.ui.theme.*
import com.example.util.AppSecurityAndPerf
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.CacheControl
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt

@Composable
fun LiquidGlassBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val palette = LocalGlassPalette.current
    Box(
        modifier = modifier
            .fillMaxSize()
            .drawBehind {
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(palette.canvasStart, palette.canvasMid, palette.canvasEnd),
                        start = Offset.Zero,
                        end = Offset(size.width, size.height)
                    )
                )
                // Ambient Primary Lighting (Top-Right)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            palette.primaryAccent.copy(alpha = 0.24f),
                            palette.primaryAccent.copy(alpha = 0.05f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.88f, size.height * 0.12f),
                        radius = size.width * 0.68f
                    ),
                    center = Offset(size.width * 0.88f, size.height * 0.12f),
                    radius = size.width * 0.68f
                )
                // Ambient Secondary Lighting (Bottom-Left)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            palette.secondaryAccent.copy(alpha = 0.21f),
                            palette.secondaryAccent.copy(alpha = 0.04f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.12f, size.height * 0.82f),
                        radius = size.width * 0.72f
                    ),
                    center = Offset(size.width * 0.12f, size.height * 0.82f),
                    radius = size.width * 0.72f
                )
            },
        content = content
    )
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    opacity: Float = 0.14f,
    cornerRadius: Dp = 24.dp,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    borderHighlight: Color = LocalGlassPalette.current.primaryAccent,
    content: @Composable ColumnScope.() -> Unit
) {
    val palette = LocalGlassPalette.current
    val shape = RoundedCornerShape(cornerRadius)
    val clampedOpacity = opacity.coerceIn(0.04f, 0.55f)
    val surfaceBrush = Brush.linearGradient(
        colors = listOf(
            Color.White.copy(alpha = clampedOpacity * 1.15f),
            palette.cardDark.copy(alpha = (0.50f + clampedOpacity * 0.65f).coerceAtMost(0.92f))
        ),
        start = Offset.Zero,
        end = Offset(600f, 800f)
    )
    val borderBrush = Brush.linearGradient(
        colors = listOf(
            Color.White.copy(alpha = (0.30f + clampedOpacity * 0.42f).coerceAtMost(0.68f)),
            borderHighlight.copy(alpha = 0.34f),
            Color.White.copy(alpha = 0.08f)
        ),
        start = Offset.Zero,
        end = Offset(500f, 700f)
    )

    Column(
        modifier = modifier
            .clip(shape)
            .background(surfaceBrush)
            .border(width = 1.dp, brush = borderBrush, shape = shape)
            .padding(contentPadding),
        content = content
    )
}

@Composable
fun GlassKeySurface(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    opacity: Float = 0.14f,
    cornerRadius: Dp = 18.dp,
    tint: Color = Color.Transparent,
    isAccent: Boolean = false,
    borderColor: Color? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val palette = LocalGlassPalette.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.93f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessHigh, dampingRatio = 0.65f),
        label = "key_scale"
    )
    val shape = RoundedCornerShape(cornerRadius)
    val bgBrush = if (isAccent) {
        Brush.linearGradient(listOf(palette.primaryAccent, palette.secondaryAccent))
    } else {
        val baseAlpha = (opacity * 0.9f).coerceIn(0.06f, 0.48f)
        Brush.verticalGradient(
            listOf(
                if (tint != Color.Transparent) tint.copy(alpha = (baseAlpha + 0.16f).coerceAtMost(0.58f))
                else Color.White.copy(alpha = baseAlpha + 0.05f),
                if (tint != Color.Transparent) tint.copy(alpha = baseAlpha)
                else palette.keyBg.copy(alpha = 0.78f)
            )
        )
    }
    val strokeColor = when {
        isAccent -> Color.White.copy(alpha = 0.5f)
        borderColor != null -> borderColor
        else -> Color.White.copy(alpha = 0.20f)
    }

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .then(
                if (isAccent) Modifier.shadow(14.dp, shape, ambientColor = palette.primaryAccent, spotColor = palette.secondaryAccent)
                else Modifier
            )
            .clip(shape)
            .background(bgBrush)
            .border(1.dp, strokeColor, shape)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(color = if (isAccent) palette.canvasStart else palette.primaryAccent),
                onClick = onClick
            ),
        contentAlignment = Alignment.Center,
        content = content
    )
}

@Composable
fun GlowingIconCircle(
    icon: ImageVector,
    contentDescription: String?,
    color: Color = LocalGlassPalette.current.primaryAccent,
    size: Dp = 46.dp,
    iconSize: Dp = 24.dp
) {
    val palette = LocalGlassPalette.current
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(
                Brush.linearGradient(
                    listOf(palette.keyBg, palette.canvasEnd)
                )
            )
            .border(1.5.dp, color, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = Color.White,
            modifier = Modifier.size(iconSize)
        )
    }
}

@Composable
fun LiquidGlassSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    steps: Int = 0,
    modifier: Modifier = Modifier,
    onValueChangeFinished: (() -> Unit)? = null
) {
    val palette = LocalGlassPalette.current
    val fraction = ((value - valueRange.start) / (valueRange.endInclusive - valueRange.start)).coerceIn(0f, 1f)
    var trackWidthPx by remember { mutableFloatStateOf(1f) }
    val density = LocalDensity.current

    fun snapAndEmit(rawFraction: Float) {
        val clamped = rawFraction.coerceIn(0f, 1f)
        val snapped = if (steps > 0) {
            val totalSteps = steps + 1
            (clamped * totalSteps).roundToInt().toFloat() / totalSteps.toFloat()
        } else {
            clamped
        }
        val mapped = valueRange.start + snapped * (valueRange.endInclusive - valueRange.start)
        onValueChange(mapped)
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(40.dp)
                .onSizeChanged { trackWidthPx = it.width.toFloat().coerceAtLeast(1f) }
                .pointerInput(valueRange, steps) {
                    detectTapGestures { offset ->
                        snapAndEmit(offset.x / trackWidthPx)
                        onValueChangeFinished?.invoke()
                    }
                }
                .pointerInput(valueRange, steps) {
                    detectHorizontalDragGestures(
                        onDragEnd = { onValueChangeFinished?.invoke() },
                        onDragCancel = { onValueChangeFinished?.invoke() }
                    ) { change, _ ->
                        change.consume()
                        snapAndEmit(change.position.x / trackWidthPx)
                    }
                },
            contentAlignment = Alignment.CenterStart
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.12f))
                    .border(1.dp, Color.White.copy(alpha = 0.14f), CircleShape)
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction.coerceAtLeast(0.02f))
                    .height(8.dp)
                    .shadow(8.dp, CircleShape, ambientColor = palette.primaryAccent, spotColor = palette.secondaryAccent)
                    .clip(CircleShape)
                    .background(Brush.horizontalGradient(listOf(palette.primaryAccent, palette.secondaryAccent)))
            )
            val thumbSize = 26.dp
            val thumbOffsetDp = with(density) {
                ((trackWidthPx - thumbSize.toPx()) * fraction).coerceAtLeast(0f).toDp()
            }
            Box(
                modifier = Modifier
                    .offset(x = thumbOffsetDp)
                    .size(thumbSize)
                    .shadow(12.dp, CircleShape, ambientColor = palette.primaryAccent, spotColor = palette.secondaryAccent)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            listOf(Color.White.copy(alpha = 0.52f), palette.primaryAccent.copy(alpha = 0.38f))
                        )
                    )
                    .border(1.5.dp, Color.White.copy(alpha = 0.85f), CircleShape)
            )
        }
    }
}

@Composable
fun LiquidGlassSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalGlassPalette.current
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 24.dp else 3.dp,
        animationSpec = spring(stiffness = Spring.StiffnessMedium, dampingRatio = 0.7f),
        label = "switch_thumb"
    )
    val trackBrush = if (checked) {
        Brush.horizontalGradient(listOf(palette.primaryAccent, palette.secondaryAccent))
    } else {
        Brush.horizontalGradient(listOf(Color.White.copy(alpha = 0.12f), Color.White.copy(alpha = 0.08f)))
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Box(
            modifier = modifier
                .size(width = 54.dp, height = 30.dp)
                .then(
                    if (checked) Modifier.shadow(10.dp, CircleShape, ambientColor = palette.primaryAccent, spotColor = palette.secondaryAccent)
                    else Modifier
                )
                .clip(CircleShape)
                .background(trackBrush)
                .border(
                    1.dp,
                    if (checked) Color.White.copy(alpha = 0.45f) else Color.White.copy(alpha = 0.2f),
                    CircleShape
                )
                .clickable { onCheckedChange(!checked) },
            contentAlignment = Alignment.CenterStart
        ) {
            Box(
                modifier = Modifier
                    .offset(x = thumbOffset)
                    .size(24.dp)
                    .shadow(6.dp, CircleShape)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            listOf(Color.White.copy(alpha = 0.92f), Color.White.copy(alpha = 0.55f))
                        )
                    )
                    .border(1.dp, Color.White, CircleShape)
            )
        }
    }
}

@Composable
fun GlowingGradientButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true
) {
    val palette = LocalGlassPalette.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled) 0.96f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = 0.7f),
        label = "cta_scale"
    )
    val shape = RoundedCornerShape(22.dp)
    val brush = if (enabled) {
        Brush.horizontalGradient(listOf(palette.primaryAccent, palette.secondaryAccent))
    } else {
        Brush.horizontalGradient(listOf(Color(0xFF334155), Color(0xFF1E293B)))
    }

    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .then(
                if (enabled) Modifier.shadow(16.dp, shape, ambientColor = palette.primaryAccent, spotColor = palette.secondaryAccent)
                else Modifier
            )
            .clip(shape)
            .background(brush)
            .border(1.dp, Color.White.copy(alpha = 0.45f), shape)
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = ripple(color = palette.canvasStart),
                onClick = onClick
            )
            .padding(horizontal = 18.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (enabled) palette.canvasStart else TextSecondary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
            }
            Text(
                text = text,
                color = if (enabled) palette.canvasStart else TextSecondary,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun DeveloperContactCard(glassOpacity: Float) {
    val context = LocalContext.current
    val palette = LocalGlassPalette.current

    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        opacity = glassOpacity,
        cornerRadius = 24.dp,
        borderHighlight = palette.primaryAccent
    ) {
        Text(
            text = "للتواصل مع المطور",
            color = palette.primaryAccent,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Start
        )
        Spacer(modifier = Modifier.height(16.dp))

        // Left: WhatsApp (green glow), Right: Instagram (pink glow)
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Left: WhatsApp rounded-square glass button with green glow
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .shadow(14.dp, RoundedCornerShape(20.dp), ambientColor = WhatsAppGreen, spotColor = WhatsAppGreen)
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color(0xFF0A2218))
                        .border(1.5.dp, WhatsAppGreen, RoundedCornerShape(20.dp))
                        .clickable {
                            runCatching {
                                context.startActivity(
                                    Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/9647746088000"))
                                )
                            }
                        }
                        .testTag("contact_whatsapp_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_whatsapp),
                        contentDescription = "WhatsApp",
                        tint = WhatsAppGreen,
                        modifier = Modifier.size(36.dp)
                    )
                }

                Spacer(modifier = Modifier.width(24.dp))

                // Right: Instagram rounded-square glass button with pink glow
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .shadow(14.dp, RoundedCornerShape(20.dp), ambientColor = InstagramPink, spotColor = InstagramViolet)
                        .clip(RoundedCornerShape(20.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(Color(0xFF2B1026), Color(0xFF1A0D22))
                            )
                        )
                        .border(1.5.dp, InstagramPink, RoundedCornerShape(20.dp))
                        .clickable {
                            runCatching {
                                context.startActivity(
                                    Intent(Intent.ACTION_VIEW, Uri.parse("https://instagram.com/0nusn"))
                                )
                            }
                        }
                        .testTag("contact_instagram_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_instagram),
                        contentDescription = "Instagram",
                        tint = InstagramPink,
                        modifier = Modifier.size(34.dp)
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = "@0nusn  •  +9647746088000",
            color = TextSecondary,
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center
        )
    }
}

data class UpdateMetadata(
    val versionName: String,
    val versionCode: Int,
    val releaseDate: String,
    val fileSizeLabel: String,
    val totalSizeMb: Float,
    val apkUrl: String,
    val changelog: List<String>,
    val isUpdateAvailable: Boolean
)

internal fun compareSemanticVersions(remote: String, local: String): Int {
    val rParts = remote.removePrefix("v").trim().split(".").map { it.toIntOrNull() ?: 0 }
    val lParts = local.removePrefix("v").trim().split(".").map { it.toIntOrNull() ?: 0 }
    val maxLen = maxOf(rParts.size, lParts.size)
    for (i in 0 until maxLen) {
        val r = rParts.getOrElse(i) { 0 }
        val l = lParts.getOrElse(i) { 0 }
        if (r != l) return r.compareTo(l)
    }
    return 0
}

private const val UPDATE_TAG = "HasibatiUpdater"
private const val DEFAULT_APK_URL = "https://k9rde.github.io/sum/sum.apk"
private val manualUpdateCheckCooldown = AppSecurityAndPerf.ActionCooldown(10_000L)

private val sharedUpdateClient: OkHttpClient by lazy {
    OkHttpClient.Builder()
        .cache(null)
        .followRedirects(true)
        .followSslRedirects(true)
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .addNetworkInterceptor { chain ->
            val req = chain.request()
            val reqUrl = req.url.toString()
            if (!AppSecurityAndPerf.isTrustedUpdateUrl(reqUrl)) {
                throw SecurityException("Untrusted update host blocked")
            }
            chain.proceed(req)
        }
        .build()
}

suspend fun fetchLatestUpdateMetadata(
    installedVersion: String,
    installedCode: Int
): Result<UpdateMetadata> = withContext(Dispatchers.IO) {
    val client = sharedUpdateClient

    var pagesMeta: UpdateMetadata? = null
    var ghMeta: UpdateMetadata? = null
    var lastError: Exception? = null

    try {
        val ts = System.currentTimeMillis()
        val req = Request.Builder()
            .url("https://k9rde.github.io/sum/version.json?t=$ts")
            .cacheControl(CacheControl.FORCE_NETWORK)
            .header("Cache-Control", "no-cache, no-store, must-revalidate")
            .header("Pragma", "no-cache")
            .build()
        client.newCall(req).execute().use { resp ->
            val body = resp.body?.string()
            if (resp.isSuccessful && !body.isNullOrBlank()) {
                val json = JSONObject(body)
                val rVer = json.optString("versionName", installedVersion)
                val rCode = json.optInt("versionCode", installedCode)
                val rDate = json.optString("releaseDate", "2026-12-15")
                val rSizeStr = json.optString("fileSize", "22.0 MB")
                val rSizeMb = rSizeStr.replace("MB", "", ignoreCase = true).trim().toFloatOrNull() ?: 22.0f
                val rawUrl = json.optString("apkUrl", DEFAULT_APK_URL)
                val rUrl = if (AppSecurityAndPerf.isTrustedUpdateUrl(rawUrl)) rawUrl else DEFAULT_APK_URL
                val changelogArr = json.optJSONArray("changelog") ?: JSONArray()
                val logs = buildList {
                    for (i in 0 until changelogArr.length()) {
                        add(changelogArr.optString(i))
                    }
                    if (isEmpty()) {
                        add("تحسينات شاملة على أداء وسرعة الاستجابة بمعدل 120Hz")
                        add("تطوير واجهة Dark Liquid Glass وضبط الشفافية")
                    }
                }
                val hasNew = compareSemanticVersions(rVer, installedVersion) > 0 || rCode > installedCode
                pagesMeta = UpdateMetadata(
                    versionName = if (rVer.startsWith("v")) rVer else "v$rVer",
                    versionCode = rCode,
                    releaseDate = rDate,
                    fileSizeLabel = rSizeStr,
                    totalSizeMb = rSizeMb,
                    apkUrl = rUrl,
                    changelog = logs,
                    isUpdateAvailable = hasNew
                )
            }
        }
    } catch (e: Exception) {
        Log.w(UPDATE_TAG, "version.json check failed", e)
        lastError = e
    }

    // Always also check GitHub Releases API when Pages returned nothing OR lagged behind (no update seen yet)
    if (pagesMeta == null || pagesMeta?.isUpdateAvailable == false) {
        try {
            val ts = System.currentTimeMillis()
            val req = Request.Builder()
                .url("https://api.github.com/repos/k9rde/sum/releases/latest?t=$ts")
                .cacheControl(CacheControl.FORCE_NETWORK)
                .header("Cache-Control", "no-cache, no-store, must-revalidate")
                .header("Pragma", "no-cache")
                .header("Accept", "application/vnd.github+json")
                .build()
            client.newCall(req).execute().use { resp ->
                val body = resp.body?.string()
                if (resp.isSuccessful && !body.isNullOrBlank()) {
                    val json = JSONObject(body)
                    val tag = json.optString("tag_name", installedVersion)
                    val published = json.optString("published_at", "2026-12-15").take(10)
                    val assets = json.optJSONArray("assets") ?: JSONArray()
                    var apkUrl = pagesMeta?.apkUrl ?: "https://k9rde.github.io/sum/sum.apk"
                    var sizeMb = pagesMeta?.totalSizeMb ?: 22.0f
                    for (i in 0 until assets.length()) {
                        val asset = assets.optJSONObject(i) ?: continue
                        val name = asset.optString("name", "")
                        if (name.endsWith(".apk", ignoreCase = true)) {
                            val candidate = asset.optString("browser_download_url", apkUrl)
                            if (AppSecurityAndPerf.isTrustedUpdateUrl(candidate)) {
                                apkUrl = candidate
                            }
                            sizeMb = (asset.optLong("size", 22_000_000L) / (1024f * 1024f))
                            break
                        }
                    }
                    val releaseBody = json.optString("body", "")
                        .lines()
                        .map { it.trim().removePrefix("-").removePrefix("*").trim() }
                        .filter { it.isNotBlank() && !it.startsWith("http", ignoreCase = true) }
                        .take(5)
                        .ifEmpty { pagesMeta?.changelog ?: listOf("تحديث جديد متاح من المستودع الرسمي") }
                    val hasNew = compareSemanticVersions(tag, installedVersion) > 0
                    ghMeta = UpdateMetadata(
                        versionName = if (tag.startsWith("v")) tag else "v$tag",
                        versionCode = maxOf(pagesMeta?.versionCode ?: installedCode, installedCode),
                        releaseDate = published,
                        fileSizeLabel = String.format(Locale.US, "%.1f MB", sizeMb),
                        totalSizeMb = sizeMb,
                        apkUrl = apkUrl,
                        changelog = releaseBody,
                        isUpdateAvailable = hasNew
                    )
                }
            }
        } catch (e: Exception) {
            Log.w(UPDATE_TAG, "GitHub releases check failed", e)
            if (lastError == null) lastError = e
        }
    }

    val chosen = when {
        ghMeta != null && pagesMeta != null -> {
            if (compareSemanticVersions(ghMeta!!.versionName, pagesMeta!!.versionName) > 0) ghMeta!!
            else pagesMeta!!
        }
        pagesMeta != null -> pagesMeta!!
        ghMeta != null -> ghMeta!!
        lastError != null -> {
            val err = lastError
            return@withContext Result.failure(err)
        }
        else -> UpdateMetadata(
            versionName = installedVersion,
            versionCode = installedCode,
            releaseDate = "2026-12-15",
            fileSizeLabel = "22.0 MB",
            totalSizeMb = 22.0f,
            apkUrl = "https://k9rde.github.io/sum/sum.apk",
            changelog = listOf(
                "أنت تستخدم أحدث إصدار من تطبيق حاسبتي",
                "تصميم كاسيو fx-991EX الكلاسيكي بواجهة Dark Liquid Glass"
            ),
            isUpdateAvailable = false
        )
    }

    Result.success(chosen)
}

suspend fun checkHasNewerUpdateSilent(installedVersion: String, installedCode: Int): UpdateMetadata? {
    val result = fetchLatestUpdateMetadata(installedVersion, installedCode)
    return result.getOrNull()?.takeIf { it.isUpdateAvailable }
}

private fun isValidApkZipFile(file: File): Boolean {
    if (!file.exists() || file.length() < 100_000L) return false
    return runCatching {
        FileInputStream(file).use { fis ->
            val header = ByteArray(2)
            fis.read(header) == 2 && header[0] == 'P'.code.toByte() && header[1] == 'K'.code.toByte()
        }
    }.getOrDefault(false)
}

private fun extractCertSha256Set(info: PackageInfo?): Set<String> {
    if (info == null) return emptySet()
    val sigs: Array<Signature>? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        val signingInfo = info.signingInfo
        signingInfo?.apkContentsSigners
            ?: signingInfo?.signingCertificateHistory
            ?: @Suppress("DEPRECATION") info.signatures
    } else {
        @Suppress("DEPRECATION") info.signatures
    }
    if (sigs.isNullOrEmpty()) return emptySet()
    val md = runCatching { MessageDigest.getInstance("SHA-256") }.getOrNull() ?: return emptySet()
    return sigs.mapNotNull { sig ->
        runCatching {
            md.digest(sig.toByteArray()).joinToString("") { "%02x".format(it) }
        }.getOrNull()
    }.toSet()
}

private fun getInstalledCertSha256Set(context: Context): Set<String> {
    val pm = context.packageManager
    val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        PackageManager.GET_SIGNING_CERTIFICATES
    } else {
        @Suppress("DEPRECATION") PackageManager.GET_SIGNATURES
    }
    val pkgInfo = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.getPackageInfo(context.packageName, PackageManager.PackageInfoFlags.of(flags.toLong()))
        } else {
            @Suppress("DEPRECATION") pm.getPackageInfo(context.packageName, flags)
        }
    }.getOrNull()
    return extractCertSha256Set(pkgInfo)
}

private fun getArchivePackageInfo(context: Context, apkFile: File): PackageInfo? {
    val pm = context.packageManager
    val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        PackageManager.GET_SIGNING_CERTIFICATES
    } else {
        @Suppress("DEPRECATION") PackageManager.GET_SIGNATURES
    }
    val primary = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.getPackageArchiveInfo(apkFile.absolutePath, PackageManager.PackageInfoFlags.of(flags.toLong()))
        } else {
            @Suppress("DEPRECATION") pm.getPackageArchiveInfo(apkFile.absolutePath, flags)
        }
    }.getOrNull()
    if (extractCertSha256Set(primary).isNotEmpty()) return primary
    @Suppress("DEPRECATION")
    return runCatching {
        pm.getPackageArchiveInfo(apkFile.absolutePath, PackageManager.GET_SIGNATURES)
    }.getOrNull() ?: primary
}

@Composable
fun UpdateModal(
    initialMetadata: UpdateMetadata? = null,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val installedVersion = "v${BuildConfig.VERSION_NAME}"
    val installedCode = BuildConfig.VERSION_CODE

    var isChecking by remember { mutableStateOf(initialMetadata == null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var infoMessage by remember { mutableStateOf<String?>(null) }
    var hasSignatureMismatch by remember { mutableStateOf(false) }
    var metadata by remember { mutableStateOf(initialMetadata) }

    var isDownloading by remember { mutableStateOf(false) }
    var downloadProgress by remember { mutableFloatStateOf(0f) }
    var downloadedMb by remember { mutableFloatStateOf(0f) }
    var downloadDone by remember { mutableStateOf(false) }
    var downloadedApkFile by remember { mutableStateOf<File?>(null) }
    var pendingInstallAfterPerm by remember { mutableStateOf(false) }
    var downloadJob by remember { mutableStateOf<Job?>(null) }

    fun launchDirectApkInstaller(apkFile: File) {
        errorMessage = null
        infoMessage = null
        hasSignatureMismatch = false
        if (!isValidApkZipFile(apkFile)) {
            errorMessage = "ملف التحديث غير مكتمل أو تالف. اضغط إعادة التنزيل."
            downloadDone = false
            return
        }

        val archiveInfo = getArchivePackageInfo(context, apkFile)
        if (archiveInfo != null) {
            if (archiveInfo.packageName != context.packageName) {
                errorMessage = "حزمة التحديث غير مطابقة للتطبيق الحالي."
                return
            }
            val archiveCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                archiveInfo.longVersionCode
            } else {
                @Suppress("DEPRECATION") archiveInfo.versionCode.toLong()
            }
            if (archiveCode < installedCode.toLong()) {
                errorMessage = "إصدار ملف التحديث ($archiveCode) أقدم من المثبت حالياً ($installedCode)."
                return
            }
            val installedCerts = getInstalledCertSha256Set(context)
            val archiveCerts = extractCertSha256Set(archiveInfo)
            if (installedCerts.isNotEmpty() && archiveCerts.isNotEmpty() && installedCerts.intersect(archiveCerts).isEmpty()) {
                hasSignatureMismatch = true
                errorMessage = "توقيع النسخة المثبتة على جهازك يختلف عن توقيع الإصدار الجديد الموحد. احذف التطبيق الحالي مرة واحدة فقط ثم ثبّت التحديث من (https://k9rde.github.io/sum/)، وبعدها ستتثبت كل التحديثات القادمة مباشرة من داخل التطبيق."
                return
            }
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !context.packageManager.canRequestPackageInstalls()) {
            pendingInstallAfterPerm = true
            infoMessage = "اسمح بتثبيت التطبيقات من هذا المصدر ثم ارجع ليكتمل التثبيت مباشرة"
            val permIntent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}")
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            val launched = runCatching { context.startActivity(permIntent) }.isSuccess
            if (!launched) {
                errorMessage = "فعّل إذن تثبيت التطبيقات غير المعروفة من إعدادات الجهاز لتطبيق حاسبتي."
            }
            return
        }

        val apkUri = runCatching {
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", apkFile)
        }.getOrNull()

        if (apkUri == null) {
            errorMessage = "تعذر تجهيز ملف التثبيت المحلي."
            return
        }

        val installIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(apkUri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val started = runCatching { context.startActivity(installIntent) }.isSuccess
        if (!started) {
            @Suppress("DEPRECATION")
            val fallbackIntent = Intent(Intent.ACTION_INSTALL_PACKAGE).apply {
                data = apkUri
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                putExtra(Intent.EXTRA_NOT_UNKNOWN_SOURCE, true)
            }
            val fallbackOk = runCatching { context.startActivity(fallbackIntent) }.isSuccess
            if (!fallbackOk) {
                errorMessage = "تعذر فتح مثبّت الحزم على هذا الجهاز."
            }
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME && pendingInstallAfterPerm) {
                pendingInstallAfterPerm = false
                if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O || context.packageManager.canRequestPackageInstalls()) {
                    downloadedApkFile?.let { launchDirectApkInstaller(it) }
                } else {
                    infoMessage = "ما زال إذن التثبيت غير مفعّل. فعّله واضغط تثبيت التحديث."
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    fun fetchUpdateInfo(bypassCooldown: Boolean = false) {
        if (!bypassCooldown && !manualUpdateCheckCooldown.tryAcquire()) {
            val waitSec = ((manualUpdateCheckCooldown.remainingMs() + 999L) / 1000L).coerceAtLeast(1L)
            infoMessage = "انتظر $waitSec ثانية قبل إعادة الفحص لتجنب الضغط على الخادم."
            return
        }
        isChecking = true
        errorMessage = null
        infoMessage = null
        scope.launch {
            val result = fetchLatestUpdateMetadata(installedVersion, installedCode)
            result.onSuccess {
                metadata = it
                isChecking = false
            }.onFailure {
                errorMessage = "تعذر الاتصال بخادم التحديثات. تحقق من الإنترنت."
                isChecking = false
            }
        }
    }

    LaunchedEffect(Unit) {
        if (initialMetadata == null) {
            fetchUpdateInfo(bypassCooldown = true)
        }
    }

    fun startRealDownload(meta: UpdateMetadata) {
        downloadJob?.cancel()
        isDownloading = true
        downloadDone = false
        downloadProgress = 0f
        downloadedMb = 0f
        downloadedApkFile = null
        errorMessage = null
        infoMessage = null

        val updatesDir = File(context.cacheDir, "updates").apply { if (!exists()) mkdirs() }
        val outFile = File(updatesDir, "sum-update.apk")

        val safeUrl = if (AppSecurityAndPerf.isTrustedUpdateUrl(meta.apkUrl)) {
            meta.apkUrl
        } else {
            errorMessage = "تم رفض رابط تحديث غير موثوق."
            isDownloading = false
            return
        }

        downloadJob = scope.launch {
            try {
                withContext(Dispatchers.IO) {
                    if (outFile.exists()) outFile.delete()
                    val ts = System.currentTimeMillis()
                    val separator = if (safeUrl.contains("?")) "&" else "?"
                    val req = Request.Builder()
                        .url("${safeUrl}${separator}t=$ts")
                        .cacheControl(CacheControl.FORCE_NETWORK)
                        .header("Cache-Control", "no-cache, no-store, must-revalidate")
                        .header("Pragma", "no-cache")
                        .build()

                    sharedUpdateClient.newCall(req).execute().use { resp ->
                        if (!resp.isSuccessful) throw IllegalStateException("HTTP ${resp.code}")
                        val finalUrl = resp.request.url.toString()
                        if (!AppSecurityAndPerf.isTrustedUpdateUrl(finalUrl)) {
                            throw SecurityException("Untrusted redirect blocked")
                        }
                        val body = resp.body ?: throw IllegalStateException("Empty APK stream")
                        val contentLen = body.contentLength()
                        if (contentLen > AppSecurityAndPerf.MAX_APK_DOWNLOAD_BYTES) {
                            throw IllegalStateException("APK exceeds max allowed size")
                        }
                        val totalBytes = contentLen.takeIf { it > 0 }
                            ?: (meta.totalSizeMb * 1024f * 1024f).toLong().coerceAtLeast(1L)
                        body.byteStream().use { input ->
                            FileOutputStream(outFile).use { output ->
                                val buffer = ByteArray(8192)
                                var bytesRead: Int
                                var totalRead = 0L
                                var lastUiUpdate = 0L
                                while (input.read(buffer).also { bytesRead = it } != -1) {
                                    totalRead += bytesRead
                                    if (totalRead > AppSecurityAndPerf.MAX_APK_DOWNLOAD_BYTES) {
                                        throw IllegalStateException("APK stream exceeded max allowed size")
                                    }
                                    output.write(buffer, 0, bytesRead)
                                    val now = System.currentTimeMillis()
                                    if (now - lastUiUpdate >= 50L || totalRead >= totalBytes) {
                                        lastUiUpdate = now
                                        val progress = (totalRead.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
                                        val mb = totalRead / (1024f * 1024f)
                                        withContext(Dispatchers.Main) {
                                            downloadProgress = progress
                                            downloadedMb = mb
                                        }
                                    }
                                }
                            }
                        }
                    }
                    if (!isValidApkZipFile(outFile)) {
                        throw IllegalStateException("Invalid APK file")
                    }
                }
                downloadedApkFile = outFile
                downloadProgress = 1f
                downloadDone = true
                isDownloading = false
            } catch (_: CancellationException) {
                runCatching { outFile.delete() }
                isDownloading = false
            } catch (e: Exception) {
                Log.w(UPDATE_TAG, "APK download failed", e)
                runCatching { outFile.delete() }
                isDownloading = false
                errorMessage = "تعذر تنزيل ملف التحديث. تحقق من الاتصال وأعد المحاولة."
            }
        }
    }

    Dialog(
        onDismissRequest = {
            downloadJob?.cancel()
            onDismiss()
        },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        val scrollState = rememberScrollState()
        Box(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .widthIn(max = 460.dp)
                .clip(RoundedCornerShape(28.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFF0D2136), DarkCanvasStart)
                    )
                )
                .border(
                    1.dp,
                    Brush.linearGradient(
                        listOf(CyanAccent.copy(alpha = 0.65f), TealAccent.copy(alpha = 0.25f), GlassBorderDim)
                    ),
                    RoundedCornerShape(28.dp)
                )
                .padding(20.dp)
        ) {
            Column(
                modifier = Modifier.verticalScroll(scrollState),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color.White.copy(alpha = 0.06f))
                        .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(20.dp))
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_calculator_fg_1796760738778),
                        contentDescription = "أيقونة حاسبتي",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(54.dp)
                            .clip(RoundedCornerShape(14.dp))
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        val statusText = when {
                            isChecking -> "جاري التحقق من التحديثات..."
                            isDownloading -> "جاري تنزيل التحديث..."
                            downloadDone -> "تم تنزيل التحديث بنجاح"
                            errorMessage != null -> "تعذر إكمال الفحص"
                            metadata?.isUpdateAvailable == true -> "يتوفر تحديث جديد (${metadata?.versionName})"
                            else -> "التطبيق محدث لأحدث إصدار"
                        }
                        Text(
                            text = statusText,
                            color = if (metadata?.isUpdateAvailable == true || isDownloading) CyanAccent else TextPrimary,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "الإصدار المثبت حالياً: $installedVersion",
                            color = TextSecondary,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }

                metadata?.let { meta ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        UpdateMetaChip(meta.releaseDate, Icons.Filled.CalendarToday, Modifier.weight(1f))
                        UpdateMetaChip(meta.fileSizeLabel, Icons.Filled.Storage, Modifier.weight(1f))
                        UpdateMetaChip("$installedVersion ← ${meta.versionName}", Icons.Filled.SystemUpdateAlt, Modifier.weight(1.25f))
                    }
                }

                if (isChecking) {
                    SkeletonShimmerCard(
                        statusLabel = "جاري فحص أحدث إصدار وملاحظات التحديث...",
                        lines = 3
                    )
                } else if (isDownloading || downloadDone) {
                    val totalMb = metadata?.totalSizeMb ?: 18.4f
                    val pct = (downloadProgress * 100).toInt()
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(Color.White.copy(alpha = 0.05f))
                            .border(1.dp, CyanAccent.copy(alpha = 0.25f), RoundedCornerShape(18.dp))
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = if (downloadDone) "جاهز للتثبيت" else "جاري التنزيل...",
                                color = CyanAccent,
                                style = MaterialTheme.typography.labelMedium
                            )
                            Text(
                                text = "$pct%",
                                color = TextPrimary,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        LinearProgressIndicator(
                            progress = { downloadProgress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(CircleShape),
                            color = TealAccent,
                            trackColor = Color.White.copy(alpha = 0.1f)
                        )
                        Text(
                            text = String.format(
                                Locale.US,
                                "تم تنزيل %.1f MB | الحجم الكلي: %.1f MB",
                                downloadedMb,
                                totalMb
                            ),
                            color = TextSecondary,
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }

                errorMessage?.let { err ->
                    Text(
                        text = err,
                        color = KeyDangerText,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }

                infoMessage?.let { info ->
                    Text(
                        text = info,
                        color = CyanAccent,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                metadata?.let { meta ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(Color.White.copy(alpha = 0.04f))
                            .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(18.dp))
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "ما تم إضافته أو تحديثه",
                            color = TealAccent,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        meta.changelog.forEach { bullet ->
                            Row(verticalAlignment = Alignment.Top) {
                                Box(
                                    modifier = Modifier
                                        .padding(top = 7.dp)
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(CyanAccent)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = bullet,
                                    color = TextPrimary,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = {
                            downloadJob?.cancel()
                            onDismiss()
                        },
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f)),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Text(
                            text = if (isDownloading) "إلغاء التنزيل" else "إغلاق",
                            color = TextSecondary
                        )
                    }

                    if (hasSignatureMismatch) {
                        GlowingGradientButton(
                            text = "حذف النسخة القديمة",
                            icon = Icons.Filled.DeleteOutline,
                            onClick = {
                                runCatching {
                                    context.startActivity(
                                        Intent(
                                            Intent.ACTION_DELETE,
                                            Uri.parse("package:${context.packageName}")
                                        ).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
                                    )
                                }
                            },
                            modifier = Modifier.weight(1.35f)
                        )
                    } else if (errorMessage != null && !downloadDone) {
                        GlowingGradientButton(
                            text = "إعادة المحاولة",
                            icon = Icons.Filled.Refresh,
                            onClick = {
                                val currentMeta = metadata
                                if (currentMeta?.isUpdateAvailable == true) {
                                    startRealDownload(currentMeta)
                                } else {
                                    fetchUpdateInfo()
                                }
                            },
                            modifier = Modifier.weight(1.2f)
                        )
                    } else if (downloadDone) {
                        GlowingGradientButton(
                            text = "تثبيت التحديث",
                            icon = Icons.Filled.InstallMobile,
                            onClick = {
                                val apkFile = downloadedApkFile
                                    ?: File(File(context.cacheDir, "updates"), "sum-update.apk")
                                launchDirectApkInstaller(apkFile)
                            },
                            modifier = Modifier.weight(1.3f)
                        )
                    } else if (!isChecking && !isDownloading && metadata?.isUpdateAvailable == true) {
                        GlowingGradientButton(
                            text = "تنزيل التحديث",
                            icon = Icons.Filled.Download,
                            onClick = { metadata?.let { startRealDownload(it) } },
                            modifier = Modifier.weight(1.3f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun UpdateMetaChip(
    label: String,
    icon: ImageVector,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Color.White.copy(alpha = 0.06f))
            .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(12.dp))
            .padding(horizontal = 8.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = CyanAccent,
            modifier = Modifier.size(14.dp)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = label,
            color = TextPrimary,
            style = MaterialTheme.typography.labelSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
