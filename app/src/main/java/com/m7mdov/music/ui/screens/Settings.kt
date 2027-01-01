package com.m7mdov.music.ui.screens

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.m7mdov.music.BuildConfig
import com.m7mdov.music.R
import com.m7mdov.music.data.AccentTheme
import com.m7mdov.music.data.PerfMode
import com.m7mdov.music.data.ThemeMode
import com.m7mdov.music.ui.MainViewModel
import com.m7mdov.music.ui.UiEvent
import com.m7mdov.music.ui.components.GlassSwitch
import com.m7mdov.music.ui.components.ScreenList
import com.m7mdov.music.ui.components.Segmented
import com.m7mdov.music.ui.components.SmoothSlider
import com.m7mdov.music.ui.components.hairline
import com.m7mdov.music.ui.components.pressable
import com.m7mdov.music.ui.nav.Navigator
import com.m7mdov.music.ui.theme.LocalColors
import com.m7mdov.music.ui.theme.LocalPerf
import com.m7mdov.music.ui.theme.LocalType
import com.m7mdov.music.ui.theme.ResolvedPerf
import kotlin.math.roundToInt

private val countries = listOf(
    "EG" to R.string.country_eg, "SA" to R.string.country_sa, "AE" to R.string.country_ae,
    "KW" to R.string.country_kw, "MA" to R.string.country_ma, "DZ" to R.string.country_dz,
    "TN" to R.string.country_tn, "JO" to R.string.country_jo, "LB" to R.string.country_lb,
    "IQ" to R.string.country_iq,
)

@Composable
fun SettingsScreen(vm: MainViewModel, nav: Navigator, onOpenEqualizer: () -> Unit) {
    val s by vm.settings.collectAsStateWithLifecycle()
    val c = LocalColors.current
    val t = LocalType.current
    val context = LocalContext.current
    val perf = LocalPerf.current
    val pickTree = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            vm.onEvent(UiEvent.SetLyricsTree(uri.toString()))
        }
    }
    var fadeDraft by remember(s.fadeSeconds) { mutableFloatStateOf(s.fadeSeconds / 12f) }

    ScreenList(stringResource(R.string.settings), canGoBack = true, onBack = { nav.pop() }) {
        // 1. Playback
        item(key = "g1") {
            Group(stringResource(R.string.set_playback)) {
                Column(Modifier.padding(16.dp)) {
                    val secs = (fadeDraft * 12).roundToInt()
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(stringResource(R.string.set_fade), style = t.body, color = c.label, modifier = Modifier.weight(1f))
                        Text(
                            if (secs == 0) stringResource(R.string.set_fade_off) else stringResource(R.string.set_fade_value_fmt, secs.toString()),
                            style = t.numbers.copy(fontSize = t.callout.fontSize), color = c.secondary,
                        )
                    }
                    SmoothSlider(
                        fadeDraft, { fadeDraft = it },
                        onFinished = { vm.onEvent(UiEvent.SetFade((fadeDraft * 12).roundToInt())) },
                        active = c.accentFill, label = stringResource(R.string.set_fade),
                    )
                    Text(stringResource(R.string.set_fade_note), style = t.footnote, color = c.secondary)
                }
            }
        }
        // 2. Audio
        item(key = "g2") {
            Group(stringResource(R.string.set_audio)) {
                LinkRow(stringResource(R.string.equalizer), if (s.eqEnabled) stringResource(R.string.on) else stringResource(R.string.off), onClick = onOpenEqualizer)
            }
        }
        // 3. Lyrics
        item(key = "g3") {
            Group(stringResource(R.string.set_lyrics)) {
                ToggleRow(stringResource(R.string.set_online_lyrics), s.onlineLyrics) { vm.onEvent(UiEvent.SetOnlineLyrics(it)) }
                LinkRow(
                    stringResource(R.string.set_lyrics_folder),
                    if (s.lyricsTree == null) stringResource(R.string.set_lyrics_folder_none) else stringResource(R.string.set_lyrics_folder_set),
                ) { pickTree.launch(null) }
                if (s.lyricsTree != null) {
                    LinkRow(stringResource(R.string.set_lyrics_folder_clear), null, destructive = true) { vm.onEvent(UiEvent.SetLyricsTree(null)) }
                }
            }
        }
        // 4. Radio
        item(key = "g4") {
            Group(stringResource(R.string.set_country)) {
                countries.forEach { (code, label) ->
                    Row(
                        Modifier.fillMaxWidth().heightIn(min = 48.dp).pressable(scale = 0.99f) { vm.onEvent(UiEvent.SetCountry(code)) }
                            .hairline(16.dp).padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(stringResource(label), style = t.body, color = c.label, modifier = Modifier.weight(1f))
                        if (s.radioCountry == code) Icon(Icons.Rounded.Check, null, tint = c.accent)
                    }
                }
            }
        }
        // 5. Appearance
        item(key = "g5") {
            Group(stringResource(R.string.set_appearance)) {
                Column(Modifier.padding(16.dp)) {
                    Text(stringResource(R.string.set_theme), style = t.subhead, color = c.secondary)
                    Spacer(Modifier.height(8.dp))
                    Segmented(
                        listOf(stringResource(R.string.theme_system), stringResource(R.string.theme_dark), stringResource(R.string.theme_light)),
                        s.theme.ordinal, { vm.onEvent(UiEvent.SetTheme(ThemeMode.entries[it])) },
                    )
                    Spacer(Modifier.height(16.dp))
                    Text(stringResource(R.string.set_accent), style = t.subhead, color = c.secondary)
                    Spacer(Modifier.height(8.dp))
                    Segmented(
                        listOf(stringResource(R.string.accent_red), stringResource(R.string.accent_gold)),
                        s.accent.ordinal, { vm.onEvent(UiEvent.SetAccent(AccentTheme.entries[it])) },
                    )
                }
            }
        }
        // 6. Performance
        item(key = "g6") {
            Group(stringResource(R.string.set_performance)) {
                Column(Modifier.padding(16.dp)) {
                    Segmented(
                        listOf(stringResource(R.string.perf_auto), stringResource(R.string.perf_high), stringResource(R.string.perf_balanced), stringResource(R.string.perf_lite)),
                        s.perf.ordinal, { vm.onEvent(UiEvent.SetPerf(PerfMode.entries[it])) },
                    )
                    Spacer(Modifier.height(8.dp))
                    val current = stringResource(
                        when (perf) {
                            ResolvedPerf.HIGH -> R.string.perf_high
                            ResolvedPerf.BALANCED -> R.string.perf_balanced
                            ResolvedPerf.LITE -> R.string.perf_lite
                        }
                    )
                    Text(stringResource(R.string.perf_current_fmt, current), style = t.footnote, color = c.secondary)
                    Text(stringResource(R.string.perf_note), style = t.footnote, color = c.secondary)
                }
            }
        }
        // 7. About
        item(key = "g7") {
            Group(stringResource(R.string.set_about)) {
                Column(Modifier.padding(16.dp)) {
                    Text(stringResource(R.string.version_fmt, BuildConfig.VERSION_NAME), style = t.body, color = c.label)
                    Spacer(Modifier.height(6.dp))
                    Text(stringResource(R.string.credit_radio), style = t.footnote, color = c.secondary)
                    Text(stringResource(R.string.credit_lyrics), style = t.footnote, color = c.secondary)
                    Text(stringResource(R.string.credit_note), style = t.footnote, color = c.secondary)
                }
            }
        }
    }
}

@Composable
fun Group(title: String, content: @Composable ColumnScope.() -> Unit) {
    val c = LocalColors.current
    val t = LocalType.current
    Column(Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
        Text(title, style = t.footnote, color = c.secondary, modifier = Modifier.padding(start = 16.dp, bottom = 6.dp))
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(c.card), content = content)
    }
}

@Composable
private fun ToggleRow(title: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    val c = LocalColors.current
    val t = LocalType.current
    Row(
        Modifier.fillMaxWidth().heightIn(min = 52.dp).hairline(16.dp).padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, style = t.body, color = c.label, modifier = Modifier.weight(1f))
        Spacer(Modifier.width(8.dp))
        GlassSwitch(checked, onChange, title)
    }
}

@Composable
private fun LinkRow(title: String, value: String?, destructive: Boolean = false, onClick: () -> Unit) {
    val c = LocalColors.current
    val t = LocalType.current
    Row(
        Modifier.fillMaxWidth().heightIn(min = 52.dp).pressable(scale = 0.99f, onClick = onClick).hairline(16.dp).padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, style = t.body, color = if (destructive) c.accent else c.label, modifier = Modifier.weight(1f))
        if (value != null) Text(value, style = t.callout, color = c.secondary)
    }
}
