// 展示本机安装信息，并提供对应风格的手动刷新入口。

package io.github.heisenbergserein.yinlaixiaoaiinlinepreedit.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.heisenbergserein.yinlaixiaoaiinlinepreedit.R
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.Button as MiuixButton
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator as MiuixProgressIndicator
import top.yukonga.miuix.kmp.basic.Text as MiuixText
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun DiagnosticsCard(
    state: LocalInstallState?,
    refreshing: Boolean,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val hostVersion = when {
        state == null -> stringResource(R.string.value_loading)
        state.hostStatus == PackageQueryStatus.NOT_INSTALLED ->
            stringResource(R.string.value_not_installed)
        state.hostStatus == PackageQueryStatus.UNKNOWN ->
            stringResource(R.string.value_version_unknown)
        else -> state.hostVersionName?.takeIf { it.isNotBlank() }
            ?: stringResource(R.string.value_version_unknown)
    }

    val managerStatus = when {
        state == null -> stringResource(R.string.value_loading)
        state.managerStatus == PackageQueryStatus.INSTALLED ->
            stringResource(R.string.value_detected)
        state.managerStatus == PackageQueryStatus.NOT_INSTALLED ->
            stringResource(R.string.value_not_detected)
        else -> stringResource(R.string.value_version_unknown)
    }

    when (LocalUiDesign.current) {
        UiDesign.MD -> MaterialDiagnosticsCard(
            hostVersion = hostVersion,
            managerStatus = managerStatus,
            refreshing = refreshing,
            onRefresh = onRefresh,
            modifier = modifier,
        )

        UiDesign.MIUIX -> MiuixDiagnosticsCard(
            hostVersion = hostVersion,
            managerStatus = managerStatus,
            refreshing = refreshing,
            onRefresh = onRefresh,
            modifier = modifier,
        )
    }
}

@Composable
private fun MaterialDiagnosticsCard(
    hostVersion: String,
    managerStatus: String,
    refreshing: Boolean,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
) {
    SectionCard(title = R.string.diagnostics_heading, modifier = modifier) {
        SelectionContainer {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                MaterialDiagnosticValue(
                    label = stringResource(R.string.host_version_label),
                    value = hostVersion,
                )
                MaterialDiagnosticValue(
                    label = stringResource(R.string.manager_status_label),
                    value = managerStatus,
                )
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        SelectionContainer {
            Text(
                text = stringResource(R.string.local_check_note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        shape = RoundedCornerShape(12.dp),
                    )
                    .padding(14.dp),
            )
        }

        OutlinedButton(
            onClick = onRefresh,
            enabled = !refreshing,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .expressivePress(enabled = !refreshing),
        ) {
            if (refreshing) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.primary,
                )
                Spacer(Modifier.width(10.dp))
            }
            Text(
                text = stringResource(
                    if (refreshing) R.string.refreshing else R.string.refresh,
                ),
            )
        }
    }
}

@Composable
private fun MaterialDiagnosticValue(
    label: String,
    value: String,
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun MiuixDiagnosticsCard(
    hostVersion: String,
    managerStatus: String,
    refreshing: Boolean,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
) {
    SectionCard(title = R.string.diagnostics_heading, modifier = modifier) {
        MiuixDiagnosticRow(
            label = stringResource(R.string.host_version_label),
            value = hostVersion,
        )
        MiuixInsetDivider()
        MiuixDiagnosticRow(
            label = stringResource(R.string.manager_status_label),
            value = managerStatus,
        )
        MiuixInsetDivider()

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SelectionContainer {
                MiuixText(
                    text = stringResource(R.string.local_check_note),
                    style = MiuixTheme.textStyles.footnote1,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
            }

            MiuixButton(
                onClick = onRefresh,
                enabled = !refreshing,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp),
            ) {
                if (refreshing) {
                    MiuixProgressIndicator(modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(10.dp))
                }
                MiuixText(
                    text = stringResource(
                        if (refreshing) R.string.refreshing else R.string.refresh,
                    ),
                    style = MiuixTheme.textStyles.button,
                )
            }
        }
    }
}

@Composable
private fun MiuixDiagnosticRow(
    label: String,
    value: String,
) {
    BasicComponent(
        title = label,
        endActions = {
            SelectionContainer {
                MiuixText(
                    text = value,
                    style = MiuixTheme.textStyles.body2,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    textAlign = TextAlign.End,
                    maxLines = 2,
                    modifier = Modifier.widthIn(max = 180.dp),
                )
            }
        },
    )
}
