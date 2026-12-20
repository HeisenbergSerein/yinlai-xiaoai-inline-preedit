// 提供界面风格切换与莫奈取色设置，Miuix 使用原生设置行与下拉菜单。

package io.github.heisenbergserein.yinlaixiaoaiinlinepreedit.ui

import android.os.Build
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import io.github.heisenbergserein.yinlaixiaoaiinlinepreedit.R
import top.yukonga.miuix.kmp.preference.OverlayDropdownPreference
import top.yukonga.miuix.kmp.preference.SwitchPreference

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

        val options = remember { UiDesign.entries }
        SingleChoiceSegmentedButtonRow(
            modifier = Modifier.fillMaxWidth(),
        ) {
            options.forEachIndexed { index, option ->
                SegmentedButton(
                    selected = settings.design == option,
                    onClick = { onSettingsChange { it.copy(design = option) } },
                    shape = SegmentedButtonDefaults.itemShape(
                        index = index,
                        count = options.size,
                    ),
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
    val options = remember { UiDesign.entries }
    val optionsLabels = options.map { designLabel(it) }

    SectionCard(
        title = R.string.appearance_heading,
        modifier = modifier,
    ) {
        OverlayDropdownPreference(
            title = stringResource(R.string.appearance_style_label),
            items = optionsLabels,
            selectedIndex = options.indexOf(settings.design).coerceAtLeast(0),
            showValue = true,
            onSelectedIndexChange = { index ->
                onSettingsChange { it.copy(design = options[index]) }
            },
        )

        SwitchPreference(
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
