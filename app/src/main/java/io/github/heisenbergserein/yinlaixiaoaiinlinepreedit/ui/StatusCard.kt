// 以纯色规范卡片展示本机安装检查结果。

package io.github.heisenbergserein.yinlaixiaoaiinlinepreedit.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.heisenbergserein.yinlaixiaoaiinlinepreedit.R
import top.yukonga.miuix.kmp.basic.Card as MiuixCard
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Text as MiuixText
import top.yukonga.miuix.kmp.theme.MiuixTheme

private val HeroShape = RoundedCornerShape(20.dp)

@Composable
internal fun HeroStatusSection(
    state: LocalInstallState?,
    visible: Boolean,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(
        visible = visible,
        modifier = modifier,
        enter = fadeIn(animationSpec = tween(durationMillis = 180)) +
            expandVertically(
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow,
                ),
                expandFrom = Alignment.Top,
            ),
    ) {
        val presentation = remember(state) { presentationFor(state) }
        val title = stringResource(presentation.title)
        val statusDescription = stringResource(
            R.string.status_indicator_description,
            title,
        )

        when (LocalUiDesign.current) {
            UiDesign.MD -> MaterialHeroStatusCard(
                presentation = presentation,
                title = title,
                statusDescription = statusDescription,
            )

            UiDesign.MIUIX -> MiuixHeroStatusCard(
                presentation = presentation,
                title = title,
                statusDescription = statusDescription,
            )
        }
    }
}

@Composable
private fun MaterialHeroStatusCard(
    presentation: StatusPresentation,
    title: String,
    statusDescription: String,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow,
                ),
            )
            .clip(HeroShape)
            .background(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = HeroShape,
            )
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                shape = HeroShape,
            )
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .background(
                        color = presentation.tone.color(),
                        shape = CircleShape,
                    )
                    .semantics {
                        contentDescription = statusDescription
                    },
            )

            Text(
                text = stringResource(R.string.status_heading),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
            )
        }

        Text(
            text = title,
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.semantics { heading() },
        )

        Text(
            text = stringResource(presentation.message),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
        )

        Text(
            text = stringResource(R.string.status_local_only),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
        )
    }
}

@Composable
private fun MiuixHeroStatusCard(
    presentation: StatusPresentation,
    title: String,
    statusDescription: String,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        SmallTitle(
            text = stringResource(R.string.status_heading),
            modifier = Modifier.semantics { heading() },
        )
        MiuixCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp)
                .animateContentSize(
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMediumLow,
                    ),
                ),
            cornerRadius = 16.dp,
            insideMargin = PaddingValues(16.dp),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .background(
                                color = presentation.tone.color(),
                                shape = CircleShape,
                            )
                            .semantics {
                                contentDescription = statusDescription
                            },
                    )
                    MiuixText(
                        text = title,
                        style = MiuixTheme.textStyles.title2,
                        color = MiuixTheme.colorScheme.onSurfaceContainer,
                        modifier = Modifier
                            .weight(1f)
                            .semantics { heading() },
                    )
                }

                MiuixText(
                    text = stringResource(presentation.message),
                    style = MiuixTheme.textStyles.body2,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )

                MiuixText(
                    text = stringResource(R.string.status_local_only),
                    style = MiuixTheme.textStyles.footnote1,
                    color = MiuixTheme.colorScheme.primary,
                )
            }
        }
    }
}
