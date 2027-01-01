package com.m7mdov.music.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.m7mdov.music.R
import com.m7mdov.music.ui.theme.LocalColors
import com.m7mdov.music.ui.theme.LocalReduceMotion
import com.m7mdov.music.ui.theme.LocalType

/** Bottom sheet: opaque elevated surface (content), dim scrim, slides from the bottom. */
@Composable
fun Sheet(visible: Boolean, onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    val c = LocalColors.current
    val reduce = LocalReduceMotion.current
    if (visible) BackHandler(onBack = onDismiss)
    Box(Modifier.fillMaxSize()) {
        AnimatedVisibility(visible, enter = fadeIn(tween(if (reduce) 0 else 200)), exit = fadeOut(tween(if (reduce) 0 else 150))) {
            Box(
                Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.4f))
                    .clickable(remember { MutableInteractionSource() }, null, onClick = onDismiss)
            )
        }
        AnimatedVisibility(
            visible, Modifier.align(Alignment.BottomCenter),
            enter = slideInVertically(tween(if (reduce) 0 else 300)) { it },
            exit = slideOutVertically(tween(if (reduce) 0 else 210)) { it },
        ) {
            Column(
                Modifier.widthIn(max = 640.dp).fillMaxWidth()
                    .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
                    .background(c.elevated)
                    .clickable(remember { MutableInteractionSource() }, null) {}
                    .navigationBarsPadding().padding(bottom = 12.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                Box(Modifier.fillMaxWidth().height(20.dp), contentAlignment = Alignment.Center) {
                    Box(Modifier.size(36.dp, 5.dp).clip(RoundedCornerShape(3.dp)).background(c.tertiary))
                }
                content()
            }
        }
    }
}

@Composable
fun SheetAction(icon: ImageVector?, title: String, destructive: Boolean = false, onClick: () -> Unit) {
    val c = LocalColors.current
    val t = LocalType.current
    Row(
        Modifier.fillMaxWidth().heightIn(min = 52.dp).pressable(scale = 0.99f, onClick = onClick).hairline(56.dp).padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val tint = if (destructive) c.accent else c.label
        if (icon != null) Icon(icon, null, Modifier.size(22.dp), tint = tint) else Spacer(Modifier.size(22.dp))
        Spacer(Modifier.width(18.dp))
        Text(title, style = t.body, color = tint, modifier = Modifier.weight(1f))
    }
}

/** Centered alert with an optional text field (create / rename playlist, confirm delete). */
@Composable
fun AlertDialog(
    title: String,
    message: String?,
    confirm: String,
    destructive: Boolean,
    initialText: String?,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val c = LocalColors.current
    val t = LocalType.current
    var text by remember { mutableStateOf(initialText ?: "") }
    val focus = remember { FocusRequester() }
    BackHandler(onBack = onDismiss)
    Box(
        Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.4f))
            .clickable(remember { MutableInteractionSource() }, null, onClick = onDismiss),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            Modifier.width(290.dp).clip(RoundedCornerShape(16.dp)).background(c.elevated)
                .clickable(remember { MutableInteractionSource() }, null) {},
        ) {
            Column(Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(title, style = t.headline, color = c.label, textAlign = TextAlign.Center)
                if (message != null) {
                    Spacer(Modifier.height(4.dp))
                    Text(message, style = t.footnote, color = c.secondary, textAlign = TextAlign.Center)
                }
                if (initialText != null) {
                    Spacer(Modifier.height(12.dp))
                    Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(c.card).padding(10.dp)) {
                        BasicTextField(
                            text, { text = it.take(60) }, singleLine = true,
                            textStyle = t.body.copy(color = c.label), cursorBrush = SolidColor(c.accent),
                            modifier = Modifier.fillMaxWidth().focusRequester(focus),
                        )
                    }
                    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
                }
            }
            Row(Modifier.fillMaxWidth().background(c.separator).padding(top = 0.5.dp)) {
                DialogButton(stringResource(R.string.cancel), false, false, Modifier.weight(1f).background(c.elevated), onDismiss)
                Spacer(Modifier.width(0.5.dp))
                val ok = initialText == null || text.isNotBlank()
                DialogButton(confirm, destructive, ok, Modifier.weight(1f).background(c.elevated)) { if (ok) onConfirm(text.trim()) }
            }
        }
    }
}

@Composable
private fun DialogButton(label: String, destructive: Boolean, bold: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val c = LocalColors.current
    val t = LocalType.current
    Box(modifier.heightIn(min = 48.dp).pressable(scale = 0.98f, onClick = onClick), contentAlignment = Alignment.Center) {
        Text(label, style = if (bold) t.headline else t.body, color = if (destructive) c.accent else c.accent)
    }
}
