package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.ui.theme.*
import kotlinx.coroutines.delay

/**
 * Hardware-friendly skeleton loading card using only compositor alpha pulsing
 * to stay smooth at 120Hz without layout thrashing.
 */
@Composable
fun SkeletonShimmerCard(
    statusLabel: String,
    modifier: Modifier = Modifier,
    lines: Int = 3
) {
    val palette = LocalGlassPalette.current
    val transition = rememberInfiniteTransition(label = "skeleton_pulse")
    val pulseAlpha by transition.animateFloat(
        initialValue = 0.25f,
        targetValue = 0.65f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 750, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "skeleton_alpha"
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(Color.White.copy(alpha = 0.05f))
            .border(1.dp, palette.primaryAccent.copy(alpha = 0.22f), RoundedCornerShape(18.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CircularProgressIndicator(
                modifier = Modifier.size(16.dp),
                color = palette.primaryAccent,
                strokeWidth = 2.dp
            )
            Text(
                text = statusLabel,
                color = palette.primaryAccent,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold
            )
        }
        val fractions = listOf(0.92f, 0.74f, 0.56f, 0.84f)
        repeat(lines.coerceIn(1, 4)) { idx ->
            Box(
                modifier = Modifier
                    .fillMaxWidth(fractions[idx % fractions.size])
                    .height(12.dp)
                    .graphicsLayer { alpha = pulseAlpha }
                    .clip(CircleShape)
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                palette.primaryAccent.copy(alpha = 0.35f),
                                Color.White.copy(alpha = 0.22f),
                                palette.secondaryAccent.copy(alpha = 0.30f)
                            )
                        )
                    )
            )
        }
    }
}

/**
 * Floating Liquid Glass toast notification host with safe navigation bar padding
 * and automatic dismissal after 2.6 seconds.
 */
@Composable
fun LiquidGlassToastHost(
    message: String?,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalGlassPalette.current
    LaunchedEffect(message) {
        if (message != null) {
            delay(2600L)
            onDismiss()
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 22.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        AnimatedVisibility(
            visible = message != null,
            enter = slideInVertically(initialOffsetY = { it / 2 }) + fadeIn(tween(180)),
            exit = slideOutVertically(targetOffsetY = { it / 2 }) + fadeOut(tween(180))
        ) {
            val text = message.orEmpty()
            Row(
                modifier = Modifier
                    .widthIn(max = 420.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(Color(0xE60B1D30))
                    .border(
                        1.dp,
                        Brush.horizontalGradient(
                            listOf(
                                palette.primaryAccent.copy(alpha = 0.65f),
                                palette.secondaryAccent.copy(alpha = 0.45f)
                            )
                        ),
                        RoundedCornerShape(22.dp)
                    )
                    .clickable(onClick = onDismiss)
                    .semantics { liveRegion = LiveRegionMode.Polite }
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                    .testTag("toast_banner"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.CheckCircle,
                    contentDescription = null,
                    tint = palette.secondaryAccent,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = text,
                    color = TextPrimary,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2
                )
            }
        }
    }
}

private data class OnboardingStep(
    val title: String,
    val description: String,
    val badge: String,
    val icon: ImageVector
)

/**
 * Concise 3-step Arabic RTL onboarding dialog shown once on first launch
 * or on demand from Settings.
 */
@Composable
fun OnboardingModal(
    onDismiss: () -> Unit
) {
    val palette = LocalGlassPalette.current
    val steps = remember {
        listOf(
            OnboardingStep(
                badge = "20 وضعاً علمياً",
                title = "كل أدوات الرياضيات في مكان واحد",
                description = "حساب علمي بدقة عالية حتى 100 خانة، أعداد مركبة، مصفوفات، تفاضل وتكامل، رسم ثنائي وثلاثي الأبعاد، وجبر رمزي — تعمل جميعها بدون إنترنت.",
                icon = Icons.Filled.Calculate
            ),
            OnboardingStep(
                badge = "بدون إنترنت 100%",
                title = "امسح المعادلات وصدّر تقارير PDF",
                description = "صوّر المسألة أو اختر صورة من المعرض ليتم حلها محلياً على جهازك مع الخطوات، ويمكنك تصدير تقارير PDF جاهزة للطباعة والمشاركة.",
                icon = Icons.Filled.PhotoCamera
            ),
            OnboardingStep(
                badge = "تجربة زجاجية سلسة",
                title = "حاسبة عائمة وتحكم كامل بالشفافية",
                description = "فعّل الحاسبة العائمة فوق التطبيقات، وخصّص شفافية الزجاج واللون وصوت النقر وشدة الاهتزاز من شاشة الإعدادات.",
                icon = Icons.Filled.PictureInPictureAlt
            )
        )
    }
    var stepIndex by remember { mutableIntStateOf(0) }
    val current = steps[stepIndex]

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .widthIn(max = 440.dp)
                .clip(RoundedCornerShape(28.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFF0E2238), DarkCanvasStart)
                    )
                )
                .border(
                    1.dp,
                    Brush.linearGradient(
                        listOf(
                            palette.primaryAccent.copy(alpha = 0.65f),
                            palette.secondaryAccent.copy(alpha = 0.3f),
                            GlassBorderDim
                        )
                    ),
                    RoundedCornerShape(28.dp)
                )
                .padding(22.dp)
        ) {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = palette.primaryAccent.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, palette.primaryAccent.copy(alpha = 0.35f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = null,
                                tint = palette.primaryAccent,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = current.badge,
                                color = palette.primaryAccent,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("onboarding_skip_button")
                    ) {
                        Text("تخطي", color = TextSecondary, fontWeight = FontWeight.SemiBold)
                    }
                }

                Box(
                    modifier = Modifier
                        .size(84.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    palette.primaryAccent.copy(alpha = 0.22f),
                                    palette.secondaryAccent.copy(alpha = 0.14f)
                                )
                            )
                        )
                        .border(1.dp, palette.primaryAccent.copy(alpha = 0.45f), RoundedCornerShape(24.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    if (stepIndex == 0) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_calculator_fg_1796760738778),
                            contentDescription = "شعار حاسبتي",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(66.dp)
                                .clip(RoundedCornerShape(18.dp))
                        )
                    } else {
                        Icon(
                            imageVector = current.icon,
                            contentDescription = null,
                            tint = palette.primaryAccent,
                            modifier = Modifier.size(40.dp)
                        )
                    }
                }

                Text(
                    text = current.title,
                    color = TextPrimary,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )

                Text(
                    text = current.description,
                    color = TextSecondary,
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center,
                    lineHeight = 22.sp
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    steps.forEachIndexed { idx, _ ->
                        val active = idx == stepIndex
                        Box(
                            modifier = Modifier
                                .height(8.dp)
                                .width(if (active) 24.dp else 8.dp)
                                .clip(CircleShape)
                                .background(
                                    if (active) palette.primaryAccent
                                    else Color.White.copy(alpha = 0.2f)
                                )
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (stepIndex > 0) {
                        OutlinedButton(
                            onClick = { stepIndex -= 1 },
                            shape = RoundedCornerShape(18.dp),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f)),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                        ) {
                            Text("السابق", color = TextSecondary)
                        }
                    }
                    GlowingGradientButton(
                        text = if (stepIndex < steps.lastIndex) "التالي" else "ابدأ الاستخدام",
                        onClick = {
                            if (stepIndex < steps.lastIndex) {
                                stepIndex += 1
                            } else {
                                onDismiss()
                            }
                        },
                        modifier = Modifier
                            .weight(1.4f)
                            .testTag("onboarding_next_button")
                    )
                }
            }
        }
    }
}
