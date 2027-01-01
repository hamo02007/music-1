package com.m7mdov.music.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.m7mdov.music.R
import com.m7mdov.music.ui.theme.LocalColors
import com.m7mdov.music.ui.theme.LocalType
import com.m7mdov.music.ui.theme.Motion

/** Space reserved under content for the floating tab bar + mini player. */
@Composable
fun bottomInset(): Dp = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 170.dp

@Composable
private fun topInset(): Dp = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()

@Composable
fun LargeTitle(title: String) {
    Text(
        title,
        style = LocalType.current.largeTitle,
        color = LocalColors.current.label,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp).semantics { heading() },
    )
}

@Composable
fun ScreenList(
    title: String,
    canGoBack: Boolean,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    state: LazyListState = rememberLazyListState(),
    showLargeTitle: Boolean = true,
    trailing: (@Composable RowScope.() -> Unit)? = null,
    content: LazyListScope.() -> Unit,
) {
    val c = LocalColors.current
    val collapsed by remember(state) {
        derivedStateOf { state.firstVisibleItemIndex > 0 || state.firstVisibleItemScrollOffset > 48 }
    }
    Box(modifier.fillMaxSize().background(c.background)) {
        LazyColumn(
            state = state,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = topInset() + 52.dp, bottom = bottomInset()),
        ) {
            if (showLargeTitle) item(key = "__title", contentType = "title") { LargeTitle(title) }
            content()
        }
        TopBar(title, { collapsed || !showLargeTitle }, canGoBack, onBack, trailing)
    }
}

@Composable
fun ScreenGrid(
    title: String,
    canGoBack: Boolean,
    onBack: () -> Unit,
    minCell: Dp = 150.dp,
    state: LazyGridState = rememberLazyGridState(),
    content: LazyGridScope.() -> Unit,
) {
    val c = LocalColors.current
    val collapsed by remember(state) {
        derivedStateOf { state.firstVisibleItemIndex > 0 || state.firstVisibleItemScrollOffset > 48 }
    }
    Box(Modifier.fillMaxSize().background(c.background)) {
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minCell),
            state = state,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = topInset() + 52.dp, bottom = bottomInset()),
        ) {
            item(key = "__title", span = { GridItemSpan(maxLineSpan) }, contentType = "title") { LargeTitle(title) }
            content()
        }
        TopBar(title, { collapsed }, canGoBack, onBack, null)
    }
}

/** Inline title fades in as the large title scrolls away; scroll-edge gradient instead of live blur. */
@Composable
private fun TopBar(
    title: String,
    collapsed: () -> Boolean,
    canGoBack: Boolean,
    onBack: () -> Unit,
    trailing: (@Composable RowScope.() -> Unit)?,
) {
    val c = LocalColors.current
    val t = LocalType.current
    val barAlpha by animateFloatAsState(if (collapsed()) 1f else 0f, Motion.gentle, label = "bar")
    val top = topInset()
    Box(
        Modifier.fillMaxWidth().height(top + 56.dp)
            .background(Brush.verticalGradient(listOf(c.background, c.background.copy(alpha = 0.92f), c.background.copy(alpha = 0f)))),
    ) {
        Row(
            Modifier.fillMaxWidth().padding(top = top).height(56.dp).padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (canGoBack) {
                val label = stringResource(R.string.back)
                GlassSurface(shape = CircleShape, live = false, modifier = Modifier.size(44.dp).pressable(onClick = onBack).semantics { contentDescription = label }) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, null, Modifier.align(Alignment.Center).size(22.dp), tint = c.label)
                }
            } else Spacer(Modifier.width(44.dp))
            Text(
                title, style = t.headline, color = c.label, maxLines = 1, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).padding(horizontal = 8.dp).graphicsLayer { alpha = barAlpha },
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
            if (trailing != null) Row(verticalAlignment = Alignment.CenterVertically, content = trailing)
            else Spacer(Modifier.width(44.dp))
        }
    }
}
