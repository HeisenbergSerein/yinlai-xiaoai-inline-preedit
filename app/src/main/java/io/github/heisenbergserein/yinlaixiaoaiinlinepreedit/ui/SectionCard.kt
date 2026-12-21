// 分发 Material 分组卡与 HyperOS 外置小标题分组卡。

package io.github.heisenbergserein.yinlaixiaoaiinlinepreedit.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Surface
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.basic.Card as MiuixCard
import top.yukonga.miuix.kmp.basic.SmallTitle

@Composable
internal fun SectionCard(
    @StringRes title: Int,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    when (LocalUiDesign.current) {
        // MD 合规阴影：静止 Level 1（1dp），按下升 Level 2（3dp）；
        // 阴影只在卡片下方，开关等控件无影。
        UiDesign.MD -> {
            val pressedElevation = rememberPressedCardElevation()
            Surface(
                modifier = modifier
                    .fillMaxWidth()
                    .then(pressedElevation.modifier),
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                contentColor = MaterialTheme.colorScheme.onSurface,
                shadowElevation = pressedElevation.elevation,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Text(
                        text = stringResource(title),
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.semantics { heading() },
                    )
                    content()
                }
            }
        }

        UiDesign.MIUIX -> Column(modifier = modifier.fillMaxWidth()) {
            SmallTitle(
                text = stringResource(title),
                modifier = Modifier.semantics { heading() },
            )
            MiuixCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp),
                cornerRadius = 16.dp,
                insideMargin = PaddingValues(0.dp),
                content = content,
            )
        }
    }
}
