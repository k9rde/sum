package com.example.ui.theme

import androidx.compose.ui.graphics.Color

val DarkCanvasStart = Color(0xFF050B16)
val DarkCanvasMid = Color(0xFF071321)
val DarkCanvasEnd = Color(0xFF091B2C)

val CyanAccent = Color(0xFF38BDF8)
val TealAccent = Color(0xFF2DD4BF)
val CyanGlow = Color(0x4D38BDF8)
val TealGlow = Color(0x402DD4BF)

val GlassBaseDark = Color(0xFF0B1C2E)
val GlassSurface = Color(0x1CFFFFFF)
val GlassSurfaceElevated = Color(0x28FFFFFF)
val GlassBorderBright = Color(0x4DFFFFFF)
val GlassBorderDim = Color(0x14FFFFFF)
val GlassBorder = Color(0x2EFFFFFF)

val TextPrimary = Color(0xFFF8FAFC)
val TextSecondary = Color(0xFF94A3B8)
val TextMuted = Color(0xFF64748B)

val KeyNumBg = Color(0xFF0E2238)
val KeyFnBg = Color(0xFF0B1B2D)
val KeyOpBg = Color(0x2A38BDF8)
val KeyDangerBg = Color(0x28F43F5E)
val KeyDangerText = Color(0xFFFB7185)
val KeyTealText = Color(0xFF5EEAD4)

val WhatsAppGreen = Color(0xFF25D366)
val InstagramPink = Color(0xFFE1306C)
val InstagramViolet = Color(0xFFC13584)

enum class GlassThemePreset(
    val id: String,
    val titleAr: String,
    val canvasStart: Color,
    val canvasMid: Color,
    val canvasEnd: Color,
    val primaryAccent: Color,
    val secondaryAccent: Color,
    val cardDark: Color,
    val keyBg: Color
) {
    CYAN_DARK(
        id = "CYAN_DARK",
        titleAr = "سماوي زجاجي",
        canvasStart = Color(0xFF050B16),
        canvasMid = Color(0xFF071321),
        canvasEnd = Color(0xFF091B2C),
        primaryAccent = Color(0xFF38BDF8),
        secondaryAccent = Color(0xFF2DD4BF),
        cardDark = Color(0xFF0B1C2E),
        keyBg = Color(0xFF0E2238)
    ),
    EMERALD_GLASS(
        id = "EMERALD_GLASS",
        titleAr = "زمردي فاخر",
        canvasStart = Color(0xFF04120E),
        canvasMid = Color(0xFF061E18),
        canvasEnd = Color(0xFF0A2A22),
        primaryAccent = Color(0xFF10B981),
        secondaryAccent = Color(0xFF34D399),
        cardDark = Color(0xFF09221B),
        keyBg = Color(0xFF0D2C23)
    ),
    NEON_VIOLET(
        id = "NEON_VIOLET",
        titleAr = "بنفسجي نيون",
        canvasStart = Color(0xFF0D071A),
        canvasMid = Color(0xFF160B2B),
        canvasEnd = Color(0xFF1D1038),
        primaryAccent = Color(0xFFA855F7),
        secondaryAccent = Color(0xFFEC4899),
        cardDark = Color(0xFF170D2C),
        keyBg = Color(0xFF1F123A)
    ),
    ROYAL_GOLD(
        id = "ROYAL_GOLD",
        titleAr = "ذهبي ملكي",
        canvasStart = Color(0xFF120D05),
        canvasMid = Color(0xFF1B1408),
        canvasEnd = Color(0xFF241B0B),
        primaryAccent = Color(0xFFF59E0B),
        secondaryAccent = Color(0xFFFBBF24),
        cardDark = Color(0xFF1E170A),
        keyBg = Color(0xFF271E0D)
    ),
    OLED_PURE(
        id = "OLED_PURE",
        titleAr = "OLED أسود خالص",
        canvasStart = Color(0xFF000000),
        canvasMid = Color(0xFF030712),
        canvasEnd = Color(0xFF060C18),
        primaryAccent = Color(0xFF38BDF8),
        secondaryAccent = Color(0xFF818CF8),
        cardDark = Color(0xFF070B14),
        keyBg = Color(0xFF0B1220)
    );

    companion object {
        fun fromId(id: String?): GlassThemePreset = entries.firstOrNull { it.id == id } ?: CYAN_DARK
    }
}
