package io.github.heisenbergserein.yinlaixiaoaiinlinepreedit.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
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
import androidx.compose.material3.Button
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
import androidx.compose.ui.platform.LocalContext
import io.github.heisenbergserein.yinlaixiaoaiinlinepreedit.BuildConfig
import io.github.heisenbergserein.yinlaixiaoaiinlinepreedit.R
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.Button as MiuixButton
import top.yukonga.miuix.kmp.basic.ButtonDefaults as MiuixButtonDefaults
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
    val hostVersion = if (state == null) {
        stringResource(R.string.value_loading)
    } else {
        hostVersionValue(
            state.hostStatus,
            state.hostVersionName,
            stringResource(R.string.diagnostic_host_not_installed),
            stringResource(R.string.diagnostic_unknown),
        )
    }

    val managerStatus = if (state == null) {
        stringResource(R.string.value_loading)
    } else {
        managerStatusValue(
            state.managerStatus,
            stringResource(R.string.value_detected),
            stringResource(R.string.value_not_detected),
            stringResource(R.string.diagnostic_unknown),
        )
    }

    // 状态行与预览一致只显示「未知」；复制报告里保留带说明的长文案。
    val moduleStatus = stringResource(R.string.diagnostic_unknown)
    val labels = DiagnosticsReportLabels(
        moduleVersion = stringResource(R.string.module_version_label),
        hostVersion = stringResource(R.string.host_version_label),
        hostNotInstalled = stringResource(R.string.diagnostic_host_not_installed),
        managerStatus = stringResource(R.string.manager_status_label),
        managerDetected = stringResource(R.string.value_detected),
        managerNotDetected = stringResource(R.string.value_not_detected),
        unknown = stringResource(R.string.diagnostic_unknown),
        moduleStatus = stringResource(R.string.module_status_label),
        moduleStatusUnknown = stringResource(R.string.module_status_unknown),
        privacyNote = stringResource(R.string.diagnostic_report_privacy),
        lineFormat = stringResource(R.string.diagnostic_report_line_format),
    )
    val report = formatDiagnosticsReport(
        moduleVersion = stringResource(
            R.string.diagnostic_module_version_value,
            BuildConfig.VERSION_NAME,
            BuildConfig.VERSION_CODE,
        ),
        hostStatus = state?.hostStatus ?: PackageQueryStatus.UNKNOWN,
        hostVersionName = state?.hostVersionName,
        managerStatus = state?.managerStatus ?: PackageQueryStatus.UNKNOWN,
        labels = labels,
    )

    val context = LocalContext.current
    val copiedMessage = stringResource(R.string.diagnostics_copied)
    val copyDiagnostics = {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText(context.getString(R.string.app_name), report))
        Toast.makeText(context, copiedMessage, Toast.LENGTH_SHORT).show()
    }

    when (LocalUiDesign.current) {
        UiDesign.MD -> MaterialDiagnosticsCard(
            hostVersion = hostVersion,
            managerStatus = managerStatus,
            moduleStatus = moduleStatus,
            refreshing = refreshing,
            onRefresh = onRefresh,
            onCopyDiagnostics = copyDiagnostics,
            modifier = modifier,
        )

        UiDesign.MIUIX -> MiuixDiagnosticsCard(
            hostVersion = hostVersion,
            managerStatus = managerStatus,
            moduleStatus = moduleStatus,
            refreshing = refreshing,
            onRefresh = onRefresh,
            onCopyDiagnostics = copyDiagnostics,
            modifier = modifier,
        )
    }
}

@Composable
private fun MaterialDiagnosticsCard(
    hostVersion: String,
    managerStatus: String,
    moduleStatus: String,
    refreshing: Boolean,
    onRefresh: () -> Unit,
    onCopyDiagnostics: () -> Unit,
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
                MaterialDiagnosticValue(
                    label = stringResource(R.string.module_status_label),
                    value = moduleStatus,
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

        Button(
            onClick = onCopyDiagnostics,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .expressivePress(),
        ) {
            Text(text = stringResource(R.string.copy_diagnostics))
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
    moduleStatus: String,
    refreshing: Boolean,
    onRefresh: () -> Unit,
    onCopyDiagnostics: () -> Unit,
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
        MiuixDiagnosticRow(
            label = stringResource(R.string.module_status_label),
            value = moduleStatus,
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
                onClick = onCopyDiagnostics,
                colors = MiuixButtonDefaults.buttonColorsPrimary(),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp),
            ) {
                MiuixText(
                    text = stringResource(R.string.copy_diagnostics),
                    style = MiuixTheme.textStyles.button,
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
                    maxLines = 3,
                    modifier = Modifier.widthIn(max = 180.dp),
                )
            }
        },
    )
}
