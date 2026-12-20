// 提供界面风格切换与莫奈取色设置，Miuix 使用原生设置行与下拉菜单。

package io.github.heisenbergserein.yinlaixiaoaiinlinepreedit.ui

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import io.github.heisenbergserein.yinlaixiaoaiinlinepreedit.R
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.HorizontalDivider as MiuixDivider
import top.yukonga.miuix.kmp.basic.Text as MiuixText
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun AppearanceCard(
    settings: UiSettings,
    onSettingsChange: ((UiSettings) -> UiSettings) -> Unit,
    modifier: Modifier = Modifier,
) {
    val monetSummary = stringResource(R.string.appearance_monet_summary) +
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
            "\n" + stringResource(R.string.appearance_monet_fallback)
        } else {
            ""
        }

    when (LocalUiDesign.current) {
        UiDesign.MD -> MaterialAppearanceCard(
            settings = settings,
            monetSummary = monetSummary,
            onSettingsChange = onSettingsChange,
            modifier = modifier,
        )

        UiDesign.MIUIX -> MiuixAppearanceCard(
            settings = settings,
            monetSummary = monetSummary,
            onSettingsChange = onSettingsChange,
            modifier = modifier,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MaterialAppearanceCard(
    settings: UiSettings,
    monetSummary: String,
    onSettingsChange: ((UiSettings) -> UiSettings) -> Unit,
    modifier: Modifier = Modifier,
) {
    SectionCard(
        title = R.string.appearance_heading,
        modifier = modifier,
    ) {
        Text(
            text = stringResource(R.string.appearance_style_label),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            UiDesign.entries.forEach { option ->
                FilterChip(
                    selected = settings.design == option,
                    onClick = { onSettingsChange { it.copy(design = option) } },
                    label = {
                        Text(
                            text = designLabel(option),
                            style = MaterialTheme.typography.labelLarge,
                        )
                    },
                )
            }
        }

        MaterialSwitchRow(
            title = stringResource(R.string.appearance_monet_title),
            description = monetSummary,
            checked = settings.monet,
            onCheckedChange = { checked ->
                onSettingsChange { it.copy(monet = checked) }
            },
        )
    }
}

@Composable
private fun MiuixAppearanceCard(
    settings: UiSettings,
    monetSummary: String,
    onSettingsChange: ((UiSettings) -> UiSettings) -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }
    val options = remember { UiDesign.entries }
    val density = LocalDensity.current
    val menuShape = remember { RoundedCornerShape(16.dp) }
    val surfaceContainer = MiuixTheme.colorScheme.surfaceContainer
    val menuBackground = if (surfaceContainer.luminance() > 0.5f) {
        surfaceContainer
    } else {
        MiuixTheme.colorScheme.onSurface
            .copy(alpha = 0.05f)
            .compositeOver(surfaceContainer)
    }

    SectionCard(
        title = R.string.appearance_heading,
        modifier = modifier,
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            BasicComponent(
                title = stringResource(R.string.appearance_style_label),
                endActions = {
                    MiuixText(
                        text = designLabel(settings.design),
                        style = MiuixTheme.textStyles.body2,
                        color = MiuixTheme.colorScheme.primary,
                        maxLines = 1,
                    )
                    Spacer(Modifier.width(4.dp))
                    MiuixUnfoldIcon(color = MiuixTheme.colorScheme.primary)
                },
                onClick = { expanded = true },
            )

            if (expanded) {
                Popup(
                    alignment = Alignment.TopEnd,
                    offset = IntOffset(
                        x = with(density) { (-12).dp.roundToPx() },
                        y = with(density) { 44.dp.roundToPx() },
                    ),
                    onDismissRequest = { expanded = false },
                    properties = PopupProperties(focusable = true),
                ) {
                    Column(
                        modifier = Modifier
                            .width(216.dp)
                            .shadow(
                                elevation = 12.dp,
                                shape = menuShape,
                                ambientColor = Color.Black.copy(alpha = 0.24f),
                                spotColor = Color.Black.copy(alpha = 0.24f),
                            )
                            .clip(menuShape)
                            .background(menuBackground)
                            .border(
                                width = 0.5.dp,
                                color = MiuixTheme.colorScheme.dividerLine,
                                shape = menuShape,
                            ),
                    ) {
                        options.forEachIndexed { index, option ->
                            val selected = option == settings.design
                            val rowColor = if (selected) {
                                MiuixTheme.colorScheme.primary.copy(alpha = 0.12f)
                            } else {
                                Color.Transparent
                            }
                            val textColor = if (selected) {
                                MiuixTheme.colorScheme.primary
                            } else {
                                MiuixTheme.colorScheme.onSurface
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .background(rowColor)
                                    .selectable(
                                        selected = selected,
                                        role = Role.RadioButton,
                                        onClick = {
                                            expanded = false
                                            onSettingsChange { it.copy(design = option) }
                                        },
                                    )
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                MiuixText(
                                    text = designLabel(option),
                                    style = if (selected) {
                                        MiuixTheme.textStyles.headline2
                                    } else {
                                        MiuixTheme.textStyles.body1
                                    },
                                    color = textColor,
                                    maxLines = 2,
                                    modifier = Modifier.weight(1f),
                                )
                                if (selected) {
                                    Spacer(Modifier.width(12.dp))
                                    MiuixCheckIcon(color = MiuixTheme.colorScheme.primary)
                                }
                            }

                            if (index < options.lastIndex) {
                                MiuixDivider()
                            }
                        }
                    }
                }
            }
        }

        MiuixInsetDivider()

        MiuixSwitchRow(
            title = stringResource(R.string.appearance_monet_title),
            summary = monetSummary,
            checked = settings.monet,
            onCheckedChange = { checked ->
                onSettingsChange { it.copy(monet = checked) }
            },
        )
    }
}

@Composable
private fun designLabel(design: UiDesign): String = when (design) {
    UiDesign.MD -> stringResource(R.string.appearance_style_md)
    UiDesign.MIUIX -> stringResource(R.string.appearance_style_miuix)
}
