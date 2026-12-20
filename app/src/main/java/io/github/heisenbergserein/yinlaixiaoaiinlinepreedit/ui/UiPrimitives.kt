// 提供共享语义色令牌、两种风格的开关行以及零依赖矢量图标。

package io.github.heisenbergserein.yinlaixiaoaiinlinepreedit.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.HorizontalDivider as MiuixDivider
import top.yukonga.miuix.kmp.basic.Switch as MiuixSwitch
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun uiBackgroundColor(): Color =
    if (LocalUiDesign.current == UiDesign.MIUIX) {
        MiuixTheme.colorScheme.background
    } else {
        MaterialTheme.colorScheme.background
    }

@Composable
internal fun uiSurfaceColor(): Color =
    if (LocalUiDesign.current == UiDesign.MIUIX) {
        MiuixTheme.colorScheme.surfaceContainer
    } else {
        MaterialTheme.colorScheme.surfaceContainerLow
    }

@Composable
internal fun uiOnSurfaceColor(): Color =
    if (LocalUiDesign.current == UiDesign.MIUIX) {
        MiuixTheme.colorScheme.onSurface
    } else {
        MaterialTheme.colorScheme.onSurface
    }

@Composable
internal fun uiOnSurfaceVariantColor(): Color =
    if (LocalUiDesign.current == UiDesign.MIUIX) {
        MiuixTheme.colorScheme.onSurfaceVariantSummary
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

@Composable
internal fun uiPrimaryColor(): Color =
    if (LocalUiDesign.current == UiDesign.MIUIX) {
        MiuixTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.primary
    }

@Composable
internal fun uiOutlineColor(): Color =
    if (LocalUiDesign.current == UiDesign.MIUIX) {
        MiuixTheme.colorScheme.dividerLine
    } else {
        MaterialTheme.colorScheme.outlineVariant
    }

@Composable
internal fun MiuixInsetDivider(
    modifier: Modifier = Modifier,
) {
    MiuixDivider(modifier = modifier.padding(horizontal = 16.dp))
}

@Composable
internal fun MiuixSwitchRow(
    title: String,
    summary: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    BasicComponent(
        modifier = modifier.semantics {
            toggleableState = if (checked) ToggleableState.On else ToggleableState.Off
        },
        title = title,
        summary = summary,
        onClick = { onCheckedChange(!checked) },
        role = Role.Switch,
        endActions = {
            MiuixSwitch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                modifier = Modifier.clearAndSetSemantics {},
            )
        },
    )
}

@Composable
internal fun MaterialSwitchRow(
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .semantics(mergeDescendants = true) {}
            .toggleable(
                value = checked,
                role = Role.Switch,
                onValueChange = onCheckedChange,
            ),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.clearAndSetSemantics {},
        )
    }
}

@Composable
internal fun MiuixCheckIcon(
    color: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier.size(18.dp)) {
        val stroke = 2.dp.toPx()
        val x1 = size.width * 0.18f
        val y1 = size.height * 0.52f
        val x2 = size.width * 0.42f
        val y2 = size.height * 0.76f
        val x3 = size.width * 0.84f
        val y3 = size.height * 0.28f
        drawLine(color, Offset(x1, y1), Offset(x2, y2), strokeWidth = stroke, cap = StrokeCap.Round)
        drawLine(color, Offset(x2, y2), Offset(x3, y3), strokeWidth = stroke, cap = StrokeCap.Round)
    }
}

@Composable
internal fun MiuixUnfoldIcon(
    color: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier.size(14.dp)) {
        val stroke = 1.5.dp.toPx()
        val left = size.width * 0.26f
        val center = size.width * 0.50f
        val right = size.width * 0.74f
        drawLine(color, Offset(left, size.height * 0.39f), Offset(center, size.height * 0.16f), strokeWidth = stroke, cap = StrokeCap.Round)
        drawLine(color, Offset(center, size.height * 0.16f), Offset(right, size.height * 0.39f), strokeWidth = stroke, cap = StrokeCap.Round)
        drawLine(color, Offset(left, size.height * 0.61f), Offset(center, size.height * 0.84f), strokeWidth = stroke, cap = StrokeCap.Round)
        drawLine(color, Offset(center, size.height * 0.84f), Offset(right, size.height * 0.61f), strokeWidth = stroke, cap = StrokeCap.Round)
    }
}

@Composable
internal fun MiuixChevronRight(
    color: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier.size(14.dp)) {
        val stroke = 1.6.dp.toPx()
        val left = size.width * 0.34f
        val right = size.width * 0.68f
        val top = size.height * 0.18f
        val center = size.height * 0.50f
        val bottom = size.height * 0.82f
        drawLine(color, Offset(left, top), Offset(right, center), strokeWidth = stroke, cap = StrokeCap.Round)
        drawLine(color, Offset(right, center), Offset(left, bottom), strokeWidth = stroke, cap = StrokeCap.Round)
    }
}
