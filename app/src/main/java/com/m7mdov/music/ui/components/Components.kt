package com.m7mdov.music.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.m7mdov.music.R
import com.m7mdov.music.data.Song
import com.m7mdov.music.data.SongArt
import com.m7mdov.music.ui.theme.LocalColors
import com.m7mdov.music.ui.theme.LocalReduceMotion
import com.m7mdov.music.ui.theme.LocalType
import com.m7mdov.music.ui.theme.Motion
import kotlinx.coroutines.delay
import java.util.Locale
import kotlin.math.roundToInt

/** Press state for every custom control: spring scale-down + dim, no ripple. */
fun Modifier.pressable(
    enabled: Boolean = true,
    scale: Float = 0.96f,
    role: Role = Role.Button,
    haptic: Boolean = false,
    onClick: () -> Unit,
): Modifier = composed {
    val source = remember { MutableInteractionSource() }
    val pressed = source.collectIsPressedAsState()
    val reduce = LocalReduceMotion.current
    val s = animateFloatAsState(if (pressed.value && !reduce) scale else 1f, Motion.pressSpring, label = "press")
    val h = LocalHapticFeedback.current
    this
        .graphicsLayer {
            scaleX = s.value; scaleY = s.value
            alpha = if (pressed.value) 0.82f else 1f
        }
        .clickable(interactionSource = source, indication = null, enabled = enabled, role = role) {
            if (haptic) h.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onClick()
        }
}

@Composable
fun Artwork(art: SongArt?, modifier: Modifier = Modifier, corner: Dp = 8.dp, url: String? = null) {
    val colors = LocalColors.current
    Box(modifier.clip(RoundedCornerShape(corner)).background(colors.card)) {
        Icon(
            Icons.Rounded.MusicNote, null,
            modifier = Modifier.align(Alignment.Center).fillMaxSize(0.38f),
            tint = colors.tertiary,
        )
        val data: Any? = art ?: url?.takeIf { it.startsWith("http") }
        if (data != null) {
            AsyncImage(
                model = data,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize(),
            )
        }
    }
}

@Composable
fun IconAction(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = LocalColors.current.label,
    size: Dp = 24.dp,
    enabled: Boolean = true,
) {
    Box(
        modifier
            .size(48.dp)
            .pressable(enabled = enabled, scale = 0.88f, onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, null, Modifier.size(size), tint = if (enabled) tint else tint.copy(alpha = 0.35f))
    }
}

/** Capsule button: filled = the single primary action, tonal = secondary. */
@Composable
fun CapsuleButton(
    text: String,
    icon: ImageVector?,
    filled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = LocalColors.current
    val t = LocalType.current
    Row(
        modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (filled) c.accentFill else c.card)
            .pressable(onClick = onClick)
            .padding(horizontal = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        val fg = if (filled) c.onAccentFill else c.accent
        if (icon != null) {
            Icon(icon, null, Modifier.size(20.dp), tint = fg)
            Spacer(Modifier.width(8.dp))
        }
        Text(text, style = t.headline, color = fg, maxLines = 1)
    }
}

@Composable
fun SongRow(
    song: Song,
    isCurrent: Boolean,
    onClick: () -> Unit,
    onMore: () -> Unit,
    modifier: Modifier = Modifier,
    number: Int? = null,
) {
    val c = LocalColors.current
    val t = LocalType.current
    val inset = if (number == null) 76.dp else 56.dp
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .pressable(scale = 0.985f, onClick = onClick)
            .hairline(inset)
            .padding(start = 16.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (number == null) {
            Artwork(song.art, Modifier.size(48.dp), corner = 6.dp)
        } else {
            Text(
                number.toString(), style = t.numbers, color = if (isCurrent) c.accent else c.secondary,
                modifier = Modifier.width(28.dp), textAlign = TextAlign.Center,
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                song.title, style = t.body, color = if (isCurrent) c.accent else c.label,
                maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            Text(
                song.artist.ifBlank { stringResource(R.string.unknown_artist) }, style = t.subhead, color = c.secondary,
                maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
        }
        IconAction(Icons.Rounded.MoreHoriz, stringResource(R.string.more), onMore, tint = c.secondary, size = 22.dp)
    }
}

/** 0.5dp separator inset past the leading artwork (RTL aware). */
fun Modifier.hairline(startInset: Dp): Modifier = composed {
    val color = LocalColors.current.separator
    drawBehind {
        val y = size.height - 0.5f
        val inset = startInset.toPx()
        val rtl = layoutDirection == LayoutDirection.Rtl
        val x0 = if (rtl) 0f else inset
        val x1 = if (rtl) size.width - inset else size.width
        drawLine(color, Offset(x0, y), Offset(x1, y), strokeWidth = 1f)
    }
}

@Composable
fun SectionHeader(title: String, modifier: Modifier = Modifier, action: String? = null, onAction: (() -> Unit)? = null) {
    val c = LocalColors.current
    val t = LocalType.current
    Row(
        modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 24.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, style = t.title2, color = c.label, modifier = Modifier.weight(1f))
        if (action != null && onAction != null) {
            Text(
                action, style = t.callout, color = c.accent,
                modifier = Modifier.heightIn(min = 48.dp).pressable(onClick = onAction).padding(horizontal = 8.dp, vertical = 12.dp),
            )
        }
    }
}

@Composable
fun NavRow(icon: ImageVector, title: String, onClick: () -> Unit, modifier: Modifier = Modifier, trailing: String? = null) {
    val c = LocalColors.current
    val t = LocalType.current
    Row(
        modifier.fillMaxWidth().heightIn(min = 52.dp).pressable(scale = 0.985f, onClick = onClick)
            .hairline(52.dp).padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, Modifier.size(24.dp), tint = c.accent)
        Spacer(Modifier.width(12.dp))
        Text(title, style = t.body, color = c.label, modifier = Modifier.weight(1f))
        if (trailing != null) Text(trailing, style = t.callout, color = c.secondary)
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, Modifier.size(22.dp), tint = c.tertiary)
    }
}

/** Five empty/error states share one layout. */
@Composable
fun EmptyState(icon: ImageVector, title: String, message: String, modifier: Modifier = Modifier, action: String? = null, onAction: (() -> Unit)? = null) {
    val c = LocalColors.current
    val t = LocalType.current
    Column(modifier.fillMaxWidth().padding(horizontal = 32.dp, vertical = 48.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(icon, null, Modifier.size(56.dp), tint = c.tertiary)
        Spacer(Modifier.height(16.dp))
        Text(title, style = t.title3, color = c.label, textAlign = TextAlign.Center)
        Spacer(Modifier.height(6.dp))
        Text(message, style = t.callout, color = c.secondary, textAlign = TextAlign.Center)
        if (action != null && onAction != null) {
            Spacer(Modifier.height(20.dp))
            CapsuleButton(action, null, filled = true, onClick = onAction)
        }
    }
}

/** Skeleton appears only if loading exceeds 200 ms. */
@Composable
fun DelayedSkeleton(modifier: Modifier = Modifier, rows: Int = 6) {
    var show by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { delay(200); show = true }
    if (!show) return
    val c = LocalColors.current
    Column(modifier.padding(16.dp)) {
        repeat(rows) {
            Row(Modifier.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(48.dp).clip(RoundedCornerShape(6.dp)).background(c.card))
                Spacer(Modifier.width(12.dp))
                Column {
                    Box(Modifier.width(180.dp).height(12.dp).clip(CircleShape).background(c.card))
                    Spacer(Modifier.height(8.dp))
                    Box(Modifier.width(110.dp).height(10.dp).clip(CircleShape).background(c.card))
                }
            }
        }
    }
}

/**
 * Apple-style slider: thin track that thickens while dragging. RTL aware.
 * Value is read inside draw/layout lambdas to keep recomposition minimal.
 */
@Composable
fun SmoothSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    onFinished: () -> Unit = {},
    active: Color = LocalColors.current.label,
    inactive: Color = LocalColors.current.tertiary,
    label: String = "",
) {
    var dragging by remember { mutableStateOf(false) }
    val thick by animateFloatAsState(if (dragging) 1f else 0f, Motion.gentle, label = "thick")
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val change by rememberUpdatedState(onValueChange)
    val finished by rememberUpdatedState(onFinished)
    fun fraction(x: Float, width: Int): Float {
        val f = (x / width.coerceAtLeast(1)).coerceIn(0f, 1f)
        return if (rtl) 1f - f else f
    }
    Box(
        modifier
            .fillMaxWidth()
            .height(32.dp)
            .semantics { contentDescription = label }
            .pointerInput(rtl) {
                detectTapGestures(onTap = { change(fraction(it.x, size.width)); finished() })
            }
            .pointerInput(rtl) {
                detectHorizontalDragGestures(
                    onDragStart = { dragging = true; change(fraction(it.x, size.width)) },
                    onDragEnd = { dragging = false; finished() },
                    onDragCancel = { dragging = false; finished() },
                    onHorizontalDrag = { ch, _ -> change(fraction(ch.position.x, size.width)) },
                )
            }
            .drawBehind {
                val h = (6.dp.toPx() + 6.dp.toPx() * thick)
                val y = size.height / 2f
                val v = value.coerceIn(0f, 1f)
                drawLine(inactive, Offset(h / 2, y), Offset(size.width - h / 2, y), strokeWidth = h, cap = androidx.compose.ui.graphics.StrokeCap.Round)
                val filled = (size.width - h) * v
                val start = if (rtl) size.width - h / 2 else h / 2
                val end = if (rtl) start - filled else start + filled
                drawLine(active, Offset(start, y), Offset(end, y), strokeWidth = h, cap = androidx.compose.ui.graphics.StrokeCap.Round)
            },
    )
}

/** Apple-style switch with a springy knob. */
@Composable
fun GlassSwitch(checked: Boolean, onChange: (Boolean) -> Unit, label: String, modifier: Modifier = Modifier) {
    val c = LocalColors.current
    val pos by animateFloatAsState(if (checked) 1f else 0f, Motion.travel, label = "switch")
    Box(
        modifier
            .size(width = 51.dp, height = 31.dp)
            .clip(CircleShape)
            .background(if (checked) c.accentFill else c.tertiary)
            .pressable(scale = 1f, role = Role.Switch, haptic = true) { onChange(!checked) }
            .semantics { contentDescription = label },
    ) {
        Box(
            Modifier
                .offset { IntOffset((2.dp.toPx() + 20.dp.toPx() * pos).roundToInt(), 2.dp.roundToPx()) }
                .size(27.dp)
                .shadow(3.dp, CircleShape)
                .background(Color.White, CircleShape),
        )
    }
}

/** Segmented control: equal segments, the selected thumb travels with a spring. */
@Composable
fun Segmented(options: List<String>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    val c = LocalColors.current
    val t = LocalType.current
    val pos by animateFloatAsState(selected.toFloat(), Motion.travel, label = "segment")
    BoxWithConstraints(
        modifier.fillMaxWidth().height(40.dp).clip(RoundedCornerShape(10.dp))
            .background(if (c.isDark) Color(0xFF2C2C2E) else Color(0xFFE3E3E8)).padding(2.dp),
    ) {
        val segW = maxWidth / options.size
        Box(
            Modifier.offset { IntOffset((segW.toPx() * pos).roundToInt(), 0) }
                .width(segW).fillMaxHeight()
                .shadow(2.dp, RoundedCornerShape(8.dp))
                .background(if (c.isDark) Color(0xFF636366) else Color.White, RoundedCornerShape(8.dp)),
        )
        Row(Modifier.fillMaxSize()) {
            options.forEachIndexed { i, label ->
                Box(
                    Modifier.weight(1f).fillMaxHeight().pressable(scale = 0.97f, role = Role.Tab, haptic = true) { onSelect(i) },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(label, style = if (i == selected) t.subhead.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold) else t.subhead, color = c.label, maxLines = 1)
                }
            }
        }
    }
}

fun formatTime(ms: Long): String {
    val total = (ms.coerceAtLeast(0) / 1000)
    val h = total / 3600
    val m = (total % 3600) / 60
    val s = total % 60
    return if (h > 0) String.format(Locale.US, "%d:%02d:%02d", h, m, s) else String.format(Locale.US, "%d:%02d", m, s)
}
