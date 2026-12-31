// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.artcraftandroid.capcraft.ui.editor.panels

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.artcraftandroid.capcraft.core.PackageInfo
import io.github.artcraftandroid.capcraft.ui.Glyph
import io.github.artcraftandroid.capcraft.ui.LucideIcons
import io.github.artcraftandroid.capcraft.ui.Palette
import io.github.artcraftandroid.capcraft.ui.Type
import io.github.artcraftandroid.capcraft.ui.common.ConfirmDialog
import java.util.Locale

@Composable
internal fun VisualPresetNameDialog(
    title: String,
    initial: String,
    confirm: String,
    onDismiss: () -> Unit,
    onSubmit: (String) -> String?,
) {
    var value by remember(initial, title) { mutableStateOf(initial.take(VisualPresets.MAX_NAME)) }
    var error by remember(initial, title) { mutableStateOf<String?>(null) }
    ConfirmDialog(
        text = title,
        confirm = confirm,
        onDismiss = onDismiss,
        content = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                BasicTextField(
                    value = value,
                    onValueChange = { value = it.take(VisualPresets.MAX_NAME); error = null },
                    singleLine = true,
                    textStyle = Type.Body.copy(color = Palette.Text),
                    cursorBrush = SolidColor(Palette.Accent),
                    decorationBox = { inner ->
                        Box {
                            if (value.isEmpty()) Text("Preset name", style = Type.Small.copy(color = Palette.TextSecondary))
                            inner()
                        }
                    },
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp))
                        .background(Palette.Card).border(1.dp, Palette.Divider, RoundedCornerShape(8.dp)).padding(12.dp),
                )
                Text("${value.length}/${VisualPresets.MAX_NAME}", style = Type.Small.copy(color = Palette.TextSecondary))
                error?.let { Text(it, style = Type.Small.copy(color = Palette.Danger)) }
                Text("Saved only on this phone. The original effect stays editable.", style = Type.Small.copy(color = Palette.TextSecondary))
            }
        },
    ) { error = onSubmit(value) }
}

@Composable
internal fun VisualPresetShelf(
    items: List<VisualPreset>,
    installed: Map<String, PackageInfo>,
    query: String,
    canApply: Boolean,
    modifier: Modifier = Modifier,
    onApply: (VisualPreset, PackageInfo) -> Unit,
    onRename: (VisualPreset) -> Unit,
    onDelete: (VisualPreset) -> Unit,
) {
    val shown = remember(items, installed, query) {
        items.mapNotNull { preset ->
            val pkg = installed[preset.packageId]
            VisualDiscovery.score(query, preset.name, pkg?.name.orEmpty() + " " + pkg?.category.orEmpty(), preset.packageId)?.let { it to preset }
        }.sortedBy { it.first }.map { it.second }
    }
    if (shown.isEmpty()) {
        Box(modifier.fillMaxWidth().padding(20.dp), contentAlignment = Alignment.Center) {
            Text(
                if (query.isNotBlank()) "No matching presets." else "Apply an effect or filter to a video or photo, adjust it, then tap Save preset.",
                style = Type.Small.copy(color = Palette.TextSecondary),
            )
        }
        return
    }
    LazyColumn(modifier.fillMaxWidth().padding(horizontal = 12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (!canApply) item {
            Text("Select a video or photo clip to apply a preset.", style = Type.Small.copy(color = Palette.TextSecondary), modifier = Modifier.padding(vertical = 4.dp))
        }
        items(shown, key = { it.id }) { preset ->
            val pkg = installed[preset.packageId]
            val compatible = remember(pkg, preset) { pkg != null && runCatching { VisualPresets.validated(preset, pkg.presetSchema()) }.isSuccess }
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Palette.Card).padding(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(Modifier.size(62.dp).clip(RoundedCornerShape(8.dp)).background(Palette.Panel), contentAlignment = Alignment.Center) {
                    if (pkg != null) EffectCover(pkg.id) {
                        Glyph(LucideIcons.Sparkles, Palette.Accent, size = 26.dp)
                    } else Glyph(LucideIcons.CircleSlash, Palette.TextSecondary, size = 26.dp)
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(preset.name, maxLines = 1, overflow = TextOverflow.Ellipsis, style = Type.BodyStrong.copy(color = Palette.Text))
                    Text(pkg?.name ?: "Effect unavailable", maxLines = 1, overflow = TextOverflow.Ellipsis, style = Type.Small.copy(color = Palette.TextSecondary))
                    Text(
                        if (compatible) preset.values.entries.take(3).joinToString(" · ") { (key, number) ->
                            "${key.replace('-', ' ')} ${String.format(Locale.ROOT, "%.1f", number).removeSuffix(".0")}"
                        } else "Incompatible or no longer installed",
                        maxLines = 2, overflow = TextOverflow.Ellipsis,
                        style = Type.Small.copy(color = Palette.TextSecondary),
                    )
                    Text("Base effect preview", style = Type.Small.copy(color = Palette.TextSecondary))
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            "Apply", style = Type.Small.copy(color = if (compatible && canApply) Palette.Accent else Palette.TextSecondary, fontWeight = FontWeight.SemiBold),
                            modifier = Modifier.clickable(enabled = compatible && canApply) { if (pkg != null) onApply(preset, pkg) }.padding(vertical = 5.dp),
                        )
                        Text("Rename", style = Type.Small.copy(color = Palette.Text), modifier = Modifier.clickable { onRename(preset) }.padding(vertical = 5.dp))
                        Text("Delete", style = Type.Small.copy(color = Palette.Danger), modifier = Modifier.clickable { onDelete(preset) }.padding(vertical = 5.dp))
                    }
                }
            }
        }
    }
}
