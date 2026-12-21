// 展示启用步骤、原生输入边界和用户主动触发的管理器入口。

package io.github.heisenbergserein.yinlaixiaoaiinlinepreedit.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import io.github.heisenbergserein.yinlaixiaoaiinlinepreedit.R
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.Button as MiuixButton
import top.yukonga.miuix.kmp.basic.ButtonDefaults as MiuixButtonDefaults
import top.yukonga.miuix.kmp.basic.Text as MiuixText
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun EnableCard(
    managerStatus: PackageQueryStatus?,
    onOpenManager: () -> Unit,
    modifier: Modifier = Modifier,
) {
    when (LocalUiDesign.current) {
        UiDesign.MD -> MaterialEnableCard(
            managerStatus = managerStatus,
            onOpenManager = onOpenManager,
            modifier = modifier,
        )

        UiDesign.MIUIX -> MiuixEnableCard(
            managerStatus = managerStatus,
            onOpenManager = onOpenManager,
            modifier = modifier,
        )
    }
}

@Composable
private fun MaterialEnableCard(
    managerStatus: PackageQueryStatus?,
    onOpenManager: () -> Unit,
    modifier: Modifier = Modifier,
) {
    SectionCard(title = R.string.enable_heading, modifier = modifier) {
        MaterialInstructionStep(1, stringResource(R.string.enable_step_one))
        MaterialInstructionStep(2, stringResource(R.string.enable_step_two))
        MaterialInstructionStep(3, stringResource(R.string.enable_step_three))

        MaterialInlinePreview()

        Text(
            text = stringResource(R.string.enable_native_behavior),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Button(
            onClick = onOpenManager,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .expressivePress(),
        ) {
            Text(text = stringResource(R.string.open_lsposed))
        }

        if (managerStatus == PackageQueryStatus.NOT_INSTALLED) {
            Text(
                text = stringResource(R.string.manager_not_detected),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun MaterialInstructionStep(
    number: Int,
    text: String,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Box(
            modifier = Modifier
                .defaultMinSize(minWidth = 32.dp, minHeight = 32.dp)
                .background(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = CircleShape,
                )
                .padding(horizontal = 10.dp, vertical = 6.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = stringResource(R.string.step_number, number),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
        }

        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier
                .weight(1f)
                .padding(top = 4.dp),
        )
    }
}

@Composable
private fun MiuixEnableCard(
    managerStatus: PackageQueryStatus?,
    onOpenManager: () -> Unit,
    modifier: Modifier = Modifier,
) {
    SectionCard(title = R.string.enable_heading, modifier = modifier) {
        MiuixInstructionStep(1, stringResource(R.string.enable_step_one))
        MiuixInsetDivider()
        MiuixInstructionStep(2, stringResource(R.string.enable_step_two))
        MiuixInsetDivider()
        MiuixInstructionStep(3, stringResource(R.string.enable_step_three))
        MiuixInsetDivider()

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            MiuixInlinePreview()

            MiuixText(
                text = stringResource(R.string.enable_native_behavior),
                style = MiuixTheme.textStyles.footnote1,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            )

            MiuixButton(
                onClick = onOpenManager,
                colors = MiuixButtonDefaults.buttonColorsPrimary(),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp),
            ) {
                MiuixText(
                    text = stringResource(R.string.open_lsposed),
                    style = MiuixTheme.textStyles.button,
                )
            }

            if (managerStatus == PackageQueryStatus.NOT_INSTALLED) {
                MiuixText(
                    text = stringResource(R.string.manager_not_detected),
                    style = MiuixTheme.textStyles.footnote1,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
            }
        }
    }
}

@Composable
private fun MiuixInstructionStep(
    number: Int,
    text: String,
) {
    BasicComponent(
        title = text,
        startAction = {
            MiuixText(
                text = stringResource(R.string.step_number, number),
                style = MiuixTheme.textStyles.body2,
                color = MiuixTheme.colorScheme.primary,
            )
        },
    )
}

@Composable
private fun MaterialInlinePreview() {
    val description = stringResource(R.string.preview_description)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clearAndSetSemantics { contentDescription = description },
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = stringResource(R.string.preview_heading),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .border(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.outline,
                    shape = MaterialTheme.shapes.medium,
                )
                .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            Text(
                text = buildAnnotatedString {
                    withStyle(SpanStyle(textDecoration = TextDecoration.Underline)) {
                        append("yin'lai")
                    }
                    append("|")
                },
                style = MaterialTheme.typography.bodyLarge,
            )
        }
        Text(
            text = stringResource(R.string.preview_candidates),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun MiuixInlinePreview() {
    val description = stringResource(R.string.preview_description)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clearAndSetSemantics { contentDescription = description },
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        MiuixText(
            text = stringResource(R.string.preview_heading),
            style = MiuixTheme.textStyles.footnote1,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .border(
                    width = 1.dp,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
                )
                .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            MiuixText(
                text = buildAnnotatedString {
                    withStyle(SpanStyle(textDecoration = TextDecoration.Underline)) {
                        append("yin'lai")
                    }
                    append("|")
                },
                style = MiuixTheme.textStyles.body1,
            )
        }
        MiuixText(
            text = stringResource(R.string.preview_candidates),
            style = MiuixTheme.textStyles.body2,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
        )
    }
}
