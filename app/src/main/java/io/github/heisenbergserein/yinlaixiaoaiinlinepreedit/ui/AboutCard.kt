// 展示项目原理、隐私、许可证、字体说明与仓库入口。

package io.github.heisenbergserein.yinlaixiaoaiinlinepreedit.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.heisenbergserein.yinlaixiaoaiinlinepreedit.BuildConfig
import io.github.heisenbergserein.yinlaixiaoaiinlinepreedit.R
import top.yukonga.miuix.kmp.basic.Text as MiuixText
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun AboutCard(
    onOpenSource: () -> Unit,
    modifier: Modifier = Modifier,
) {
    when (LocalUiDesign.current) {
        UiDesign.MD -> MaterialAboutCard(
            onOpenSource = onOpenSource,
            modifier = modifier,
        )

        UiDesign.MIUIX -> MiuixAboutCard(
            onOpenSource = onOpenSource,
            modifier = modifier,
        )
    }
}

@Composable
private fun MaterialAboutCard(
    onOpenSource: () -> Unit,
    modifier: Modifier = Modifier,
) {
    SectionCard(title = R.string.about_heading, modifier = modifier) {
        Text(
            text = stringResource(R.string.about_version, BuildConfig.VERSION_NAME),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
        )
        Text(
            text = stringResource(R.string.about_principle),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Text(
            text = stringResource(R.string.about_privacy),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = stringResource(R.string.about_license),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = stringResource(R.string.about_font),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        OutlinedButton(
            onClick = onOpenSource,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .expressivePress(),
        ) {
            Text(text = stringResource(R.string.open_github))
        }
    }
}

@Composable
private fun MiuixAboutCard(
    onOpenSource: () -> Unit,
    modifier: Modifier = Modifier,
) {
    SectionCard(title = R.string.about_heading, modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            MiuixText(
                text = stringResource(R.string.about_version, BuildConfig.VERSION_NAME),
                style = MiuixTheme.textStyles.footnote1,
                color = MiuixTheme.colorScheme.primary,
            )
            MiuixText(
                text = stringResource(R.string.about_principle),
                style = MiuixTheme.textStyles.body2,
                color = MiuixTheme.colorScheme.onSurfaceContainer,
            )
        }
        MiuixInsetDivider()
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            MiuixText(
                text = stringResource(R.string.about_privacy),
                style = MiuixTheme.textStyles.body2,
                color = MiuixTheme.colorScheme.onSurfaceContainer,
            )
            MiuixText(
                text = stringResource(R.string.about_license),
                style = MiuixTheme.textStyles.footnote1,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            )
            MiuixText(
                text = stringResource(R.string.about_font),
                style = MiuixTheme.textStyles.footnote1,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            )
        }
        MiuixInsetDivider()
        ArrowPreference(
            title = stringResource(R.string.open_github),
            onClick = onOpenSource,
        )
    }
}
