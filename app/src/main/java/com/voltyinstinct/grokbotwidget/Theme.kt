package com.voltyinstinct.grokbotwidget

import android.content.Context
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.DeviceFontFamilyName
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.shape.RoundedCornerShape

object Themer {
    private fun hsv(h: Float, s: Float, v: Float) = Color.hsv(h.mod(360f), s.coerceIn(0f, 1f), v.coerceIn(0f, 1f))

    private fun hueOf(c: Int): Triple<Float, Float, Float> {
        val a = FloatArray(3); android.graphics.Color.colorToHSV(c, a); return Triple(a[0], a[1], a[2])
    }

    fun custom(accent: Int, dark: Boolean): ColorScheme {
        val (h, s0, v0) = hueOf(accent)
        val s = s0.coerceAtLeast(0.35f)
        val base = Color(accent)
        return if (!dark) {
            val onP = if (base.luminance() > 0.5f) Color(0xFF1A1A1A) else Color.White
            lightColorScheme(
                primary = base, onPrimary = onP,
                primaryContainer = hsv(h, 0.14f, 0.98f), onPrimaryContainer = hsv(h, 0.9f, 0.25f),
                secondary = hsv(h, 0.35f, 0.45f), onSecondary = Color.White,
                secondaryContainer = hsv(h, 0.10f, 0.94f), onSecondaryContainer = hsv(h, 0.6f, 0.25f),
                tertiary = hsv(h + 40, 0.5f, 0.6f), tertiaryContainer = hsv(h + 40, 0.12f, 0.96f),
                background = Color(0xFFF7F5F0), onBackground = Color(0xFF14161F),
                surface = Color(0xFFF7F5F0), onSurface = Color(0xFF14161F),
                surfaceVariant = hsv(h, 0.06f, 0.92f), onSurfaceVariant = Color(0xFF5A5D6B),
                surfaceContainerLowest = Color.White, surfaceContainerLow = hsv(h, 0.03f, 0.97f),
                surfaceContainer = hsv(h, 0.06f, 0.94f), surfaceContainerHigh = hsv(h, 0.08f, 0.91f), surfaceContainerHighest = hsv(h, 0.10f, 0.88f),
                outline = Color(0xFF8A8C99), outlineVariant = Color(0xFFD3D1DA),
                error = Color(0xFFC62828), onError = Color.White, errorContainer = Color(0xFFFFE0DE), onErrorContainer = Color(0xFF5C0B0B),
            )
        } else {
            val p = hsv(h, (s * 0.45f), 1.0f)
            darkColorScheme(
                primary = p, onPrimary = hsv(h, s, 0.25f),
                primaryContainer = hsv(h, 0.55f, 0.34f), onPrimaryContainer = hsv(h, 0.15f, 1f),
                secondary = hsv(h, 0.25f, 0.85f), onSecondary = hsv(h, 0.6f, 0.2f),
                secondaryContainer = hsv(h, 0.3f, 0.26f), onSecondaryContainer = hsv(h, 0.15f, 0.95f),
                tertiary = hsv(h + 40, 0.35f, 0.9f), tertiaryContainer = hsv(h + 40, 0.4f, 0.28f),
                background = Color(0xFF12141C), onBackground = Color(0xFFECEAF5),
                surface = Color(0xFF12141C), onSurface = Color(0xFFECEAF5),
                surfaceVariant = hsv(h, 0.16f, 0.22f), onSurfaceVariant = Color(0xFFB9BBC8),
                surfaceContainerLowest = Color(0xFF0C0E14), surfaceContainerLow = Color(0xFF171A23),
                surfaceContainer = hsv(h, 0.2f, 0.16f), surfaceContainerHigh = hsv(h, 0.2f, 0.20f), surfaceContainerHighest = hsv(h, 0.2f, 0.24f),
                outline = Color(0xFF8E909E), outlineVariant = Color(0xFF3A3D4A),
                error = Color(0xFFFF8A80), onError = Color(0xFF5C0B0B), errorContainer = Color(0xFF5C1A1A), onErrorContainer = Color(0xFFFFDAD6),
            )
        }
    }

    /** light, dark schemes honoring the theme mode. Forced light or dark returns the same scheme twice. */
    fun schemes(ctx: Context, s: Settings, accentOverride: Int = 0): Pair<ColorScheme, ColorScheme> {
        val acc = if (accentOverride != 0) accentOverride else s.accent
        val dyn = s.theme == "dynamic" && accentOverride == 0 && Build.VERSION.SDK_INT >= 31
        val l = if (dyn) dynamicLightColorScheme(ctx) else custom(acc, false)
        val d = if (dyn) dynamicDarkColorScheme(ctx) else custom(acc, true)
        return when (s.theme) { "light" -> l to l; "dark" -> d to d; else -> l to d }
    }

    fun isDark(s: Settings, systemDark: Boolean) = when (s.theme) { "light" -> false; "dark" -> true; else -> systemDark }

    fun fontFamily(font: String): FontFamily = when (font) {
        "serif" -> FontFamily.Serif
        "mono" -> FontFamily.Monospace
        "rounded" -> FontFamily(Font(DeviceFontFamilyName("sans-serif-rounded")))
        else -> FontFamily.SansSerif
    }

    fun scale(density: String) = when (density) { "compact" -> 0.92f; "large" -> 1.18f; else -> 1f }
    fun padScale(density: String) = when (density) { "compact" -> 0.8f; "large" -> 1.1f; else -> 1f }

    fun typography(s: Settings): Typography {
        val f = fontFamily(s.font); val k = scale(s.density)
        fun t(size: Float, w: FontWeight, ls: Float = 0f, lh: Float = size * 1.3f) =
            TextStyle(fontFamily = f, fontSize = (size * k).sp, fontWeight = w, letterSpacing = ls.sp, lineHeight = (lh * k).sp)
        return Typography(
            displayLarge = t(44f, FontWeight.Bold), displayMedium = t(34f, FontWeight.Bold), displaySmall = t(28f, FontWeight.Bold),
            headlineLarge = t(26f, FontWeight.Bold), headlineMedium = t(22f, FontWeight.SemiBold), headlineSmall = t(20f, FontWeight.SemiBold),
            titleLarge = t(20f, FontWeight.SemiBold), titleMedium = t(16f, FontWeight.SemiBold, 0.1f), titleSmall = t(14f, FontWeight.SemiBold, 0.1f),
            bodyLarge = t(16f, FontWeight.Normal, 0.2f, 24f), bodyMedium = t(14f, FontWeight.Normal, 0.2f, 20f), bodySmall = t(12f, FontWeight.Normal, 0.3f, 16f),
            labelLarge = t(14f, FontWeight.SemiBold, 0.3f), labelMedium = t(12f, FontWeight.SemiBold, 0.6f), labelSmall = t(11f, FontWeight.SemiBold, 0.8f),
        )
    }

    fun shapes(radius: Int): Shapes {
        val r = radius
        return Shapes(
            extraSmall = RoundedCornerShape((r * 0.25f).dp), small = RoundedCornerShape((r * 0.45f).dp),
            medium = RoundedCornerShape((r * 0.7f).dp), large = RoundedCornerShape(r.dp), extraLarge = RoundedCornerShape((r * 1.2f).dp),
        )
    }
}

@Composable
fun GbwTheme(s: Settings, content: @Composable () -> Unit) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val dark = Themer.isDark(s, isSystemInDarkTheme())
    val (l, d) = Themer.schemes(ctx, s)
    MaterialTheme(colorScheme = if (dark) d else l, typography = Themer.typography(s), shapes = Themer.shapes(s.radius), content = content)
}
