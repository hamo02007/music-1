package com.m7mdov.music.ui.theme

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import android.provider.Settings
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.sp
import com.m7mdov.music.data.AccentTheme
import com.m7mdov.music.data.AppSettings
import com.m7mdov.music.data.PerfMode
import com.m7mdov.music.data.ThemeMode

@Immutable
data class AppColors(
    val isDark: Boolean,
    val background: Color,
    val elevated: Color,
    val card: Color,
    val label: Color,
    val secondary: Color,
    val tertiary: Color,
    val separator: Color,
    val accent: Color,       // text / icon tint on background (>= 4.5:1)
    val accentFill: Color,   // filled primary action
    val onAccentFill: Color, // text on accentFill (>= 4.5:1)
    val glassTint: Color,    // tint over live blur
    val glassSolid: Color,   // pseudo-glass (no live blur)
    val rimLight: Color,
    val rimDark: Color,
)

fun appColors(dark: Boolean, accent: AccentTheme): AppColors {
    val (acc, fill, onFill) = when (accent) {
        AccentTheme.RED -> if (dark) Triple(Color(0xFFFF4D6A), Color(0xFFD6284A), Color.White)
        else Triple(Color(0xFFC41E3F), Color(0xFFD6284A), Color.White)
        AccentTheme.GOLD -> if (dark) Triple(Color(0xFFD4AF37), Color(0xFFD4AF37), Color(0xFF0A0A0C))
        else Triple(Color(0xFF7A5E0F), Color(0xFF8E6E14), Color.White)
    }
    return if (dark) AppColors(
        isDark = true,
        background = Color(0xFF000000),
        elevated = Color(0xFF1C1C1E),
        card = Color(0xFF1C1C1E),
        label = Color.White,
        secondary = Color(0x99EBEBF5),
        tertiary = Color(0x4DEBEBF5),
        separator = Color(0xFF38383A),
        accent = acc, accentFill = fill, onAccentFill = onFill,
        glassTint = Color(0xB31C1C1E),
        glassSolid = Color(0xF21C1C1E),
        rimLight = Color(0xCCFFFFFF),
        rimDark = Color(0x66000000),
    ) else AppColors(
        isDark = false,
        background = Color(0xFFF2F2F7),
        elevated = Color(0xFFFFFFFF),
        card = Color(0xFFFFFFFF),
        label = Color(0xFF000000),
        secondary = Color(0x993C3C43),
        tertiary = Color(0x4D3C3C43),
        separator = Color(0xFFC6C6C8),
        accent = acc, accentFill = fill, onAccentFill = onFill,
        glassTint = Color(0xC7F9F9F9),
        glassSolid = Color(0xF5FFFFFF),
        rimLight = Color(0xE6FFFFFF),
        rimDark = Color(0x1F000000),
    )
}

/** Live-blur budget per performance mode: High 3, Balanced 2, Lite 0. */
enum class ResolvedPerf(val maxLiveBlur: Int) { HIGH(3), BALANCED(2), LITE(0) }

object DeviceClass {
    fun resolve(context: Context, mode: PerfMode): ResolvedPerf = when (mode) {
        PerfMode.HIGH -> if (Build.VERSION.SDK_INT >= 31) ResolvedPerf.HIGH else ResolvedPerf.LITE
        PerfMode.BALANCED -> if (Build.VERSION.SDK_INT >= 31) ResolvedPerf.BALANCED else ResolvedPerf.LITE
        PerfMode.LITE -> ResolvedPerf.LITE
        PerfMode.AUTO -> auto(context)
    }

    private fun auto(context: Context): ResolvedPerf {
        if (Build.VERSION.SDK_INT < 31) return ResolvedPerf.LITE
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager ?: return ResolvedPerf.LITE
        if (am.isLowRamDevice) return ResolvedPerf.LITE
        val mi = ActivityManager.MemoryInfo().also { am.getMemoryInfo(it) }
        return if (mi.totalMem < 2_500_000_000L) ResolvedPerf.LITE else ResolvedPerf.BALANCED
    }

    fun reduceMotion(context: Context): Boolean =
        runCatching { Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f }
            .getOrDefault(false)
}

@Immutable
data class AppType(
    val largeTitle: TextStyle,
    val title1: TextStyle,
    val title2: TextStyle,
    val title3: TextStyle,
    val headline: TextStyle,
    val body: TextStyle,
    val callout: TextStyle,
    val subhead: TextStyle,
    val footnote: TextStyle,
    val caption1: TextStyle,
    val caption2: TextStyle,
    val numbers: TextStyle,
)

private fun appType(family: FontFamily): AppType {
    fun s(size: Int, line: Int, w: FontWeight) =
        TextStyle(fontFamily = family, fontSize = size.sp, lineHeight = line.sp, fontWeight = w)
    return AppType(
        largeTitle = s(34, 41, FontWeight.Bold),
        title1 = s(28, 34, FontWeight.Bold),
        title2 = s(22, 28, FontWeight.Bold),
        title3 = s(20, 25, FontWeight.SemiBold),
        headline = s(17, 22, FontWeight.SemiBold),
        body = s(17, 22, FontWeight.Normal),
        callout = s(16, 21, FontWeight.Normal),
        subhead = s(15, 20, FontWeight.Normal),
        footnote = s(13, 18, FontWeight.Normal),
        caption1 = s(12, 16, FontWeight.Normal),
        caption2 = s(11, 13, FontWeight.Medium),
        numbers = s(12, 16, FontWeight.Medium).copy(fontFeatureSettings = "tnum"),
    )
}

@OptIn(ExperimentalTextApi::class)
object AppFonts {
    @Volatile private var cached: FontFamily? = null
    private val files = listOf(
        "IBMPlexSansArabic-Regular.ttf" to FontWeight.Normal,
        "IBMPlexSansArabic-Medium.ttf" to FontWeight.Medium,
        "IBMPlexSansArabic-SemiBold.ttf" to FontWeight.SemiBold,
        "IBMPlexSansArabic-Bold.ttf" to FontWeight.Bold,
    )

    /** Uses bundled IBM Plex Sans Arabic when the build downloaded it; otherwise the system font. */
    fun family(context: Context): FontFamily = cached ?: run {
        val present = runCatching { context.assets.list("fonts")?.toSet() }.getOrNull().orEmpty()
        val f = if (files.all { it.first in present }) {
            FontFamily(files.map { (name, w) -> Font("fonts/$name", context.assets, w) })
        } else FontFamily.Default
        cached = f
        f
    }
}

object Motion {
    val pressSpring = spring<Float>(dampingRatio = 0.6f, stiffness = 900f)
    val travel = spring<Float>(dampingRatio = 0.78f, stiffness = 500f)
    val gentle = spring<Float>(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow)
    private val emphasized = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
    fun <T> enter(reduce: Boolean): AnimationSpec<T> = if (reduce) snap() else tween(300, easing = emphasized)
    /** Exits are ~30% faster than entries. */
    fun <T> exit(reduce: Boolean): AnimationSpec<T> = if (reduce) snap() else tween(210, easing = emphasized)
}

val LocalColors = staticCompositionLocalOf { appColors(true, AccentTheme.RED) }
val LocalType = staticCompositionLocalOf { appType(FontFamily.Default) }
val LocalPerf = staticCompositionLocalOf { ResolvedPerf.BALANCED }
val LocalReduceMotion = staticCompositionLocalOf { false }

@Composable
fun MusicTheme(settings: AppSettings, content: @Composable () -> Unit) {
    val context = LocalContext.current
    val dark = when (settings.theme) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
    }
    val colors = remember(dark, settings.accent) { appColors(dark, settings.accent) }
    val type = remember { appType(AppFonts.family(context)) }
    val perf = remember(settings.perf) { DeviceClass.resolve(context, settings.perf) }
    val reduce = remember { DeviceClass.reduceMotion(context) }
    CompositionLocalProvider(
        LocalColors provides colors,
        LocalType provides type,
        LocalPerf provides perf,
        LocalReduceMotion provides reduce,
        LocalLayoutDirection provides LayoutDirection.Rtl,
        content = content,
    )
}
