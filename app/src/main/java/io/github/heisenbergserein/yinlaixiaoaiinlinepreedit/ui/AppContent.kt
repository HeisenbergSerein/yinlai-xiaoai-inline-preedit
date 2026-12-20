// 在两种风格下渲染同一组内容卡片，并保持列表索引一致以保留滚动位置。

package io.github.heisenbergserein.yinlaixiaoaiinlinepreedit.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.heisenbergserein.yinlaixiaoaiinlinepreedit.R
import top.yukonga.miuix.kmp.basic.Text as MiuixText
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun AppContent(
    settings: UiSettings,
    state: LocalInstallState?,
    refreshing: Boolean,
    heroVisible: Boolean,
    innerPadding: PaddingValues,
    collapsedFraction: () -> Float,
    listState: LazyListState,
    onSettingsChange: ((UiSettings) -> UiSettings) -> Unit,
    onOpenManager: () -> Unit,
    onOpenSource: () -> Unit,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isMiuix = LocalUiDesign.current == UiDesign.MIUIX

    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
    ) {
        val twoColumns = maxWidth >= MaxContentWidth

        if (isMiuix) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(MiuixTheme.colorScheme.surface),
            )
        } else {
            MaterialBackground(modifier = Modifier.matchParentSize())
        }

        val contentPadding = if (isMiuix) {
            PaddingValues(
                top = innerPadding.calculateTopPadding() + 4.dp,
                bottom = innerPadding.calculateBottomPadding() + 24.dp,
            )
        } else {
            PaddingValues(
                start = 16.dp,
                top = innerPadding.calculateTopPadding() + 16.dp,
                end = 16.dp,
                bottom = innerPadding.calculateBottomPadding() + 16.dp,
            )
        }

        val itemSpacing = if (isMiuix) 8.dp else 12.dp

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .consumeWindowInsets(innerPadding),
            state = listState,
            contentPadding = contentPadding,
            verticalArrangement = Arrangement.spacedBy(itemSpacing),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            item(key = "hero_enable") {
                Column(
                    modifier = Modifier
                        .widthIn(max = MaxContentWidth)
                        .fillMaxWidth()
                        .then(if (!isMiuix) Modifier.staggeredEntrance(0) else Modifier),
                    verticalArrangement = Arrangement.spacedBy(if (isMiuix) 8.dp else 12.dp),
                ) {
                    if (isMiuix) {
                        MiuixText(
                            text = stringResource(R.string.app_subtitle),
                            style = MiuixTheme.textStyles.body2,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            maxLines = 1,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(
                                    start = 26.dp,
                                    end = 26.dp,
                                    bottom = 8.dp,
                                ),
                        )
                    }

                    if (twoColumns) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(if (isMiuix) 0.dp else 12.dp),
                            verticalAlignment = Alignment.Top,
                        ) {
                            HeroStatusSection(
                                state = state,
                                visible = heroVisible,
                                modifier = Modifier.weight(1f),
                            )
                            EnableCard(
                                managerStatus = state?.managerStatus,
                                onOpenManager = onOpenManager,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    } else {
                        HeroStatusSection(
                            state = state,
                            visible = heroVisible,
                        )
                        EnableCard(
                            managerStatus = state?.managerStatus,
                            onOpenManager = onOpenManager,
                        )
                    }
                }
            }

            item(key = "appearance") {
                AppearanceCard(
                    settings = settings,
                    onSettingsChange = onSettingsChange,
                    modifier = Modifier
                        .widthIn(max = MaxContentWidth)
                        .fillMaxWidth()
                        .then(if (!isMiuix) Modifier.staggeredEntrance(1) else Modifier),
                )
            }

            item(key = "diagnostics") {
                DiagnosticsCard(
                    state = state,
                    refreshing = refreshing,
                    onRefresh = onRefresh,
                    modifier = Modifier
                        .widthIn(max = MaxContentWidth)
                        .fillMaxWidth()
                        .then(if (!isMiuix) Modifier.staggeredEntrance(2) else Modifier),
                )
            }

            item(key = "about") {
                AboutCard(
                    onOpenSource = onOpenSource,
                    modifier = Modifier
                        .widthIn(max = MaxContentWidth)
                        .fillMaxWidth()
                        .then(if (!isMiuix) Modifier.staggeredEntrance(3) else Modifier),
                )
            }
        }
    }
}

@Composable
private fun MaterialBackground(
    modifier: Modifier = Modifier,
) {
    val backgroundColor = MaterialTheme.colorScheme.background
    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.onSurfaceVariant

    val backgroundBrush = remember(
        backgroundColor,
        primaryColor,
        secondaryColor,
    ) {
        Brush.linearGradient(
            colors = listOf(
                primaryColor
                    .copy(alpha = 0.18f)
                    .compositeOver(backgroundColor),
                backgroundColor,
                secondaryColor
                    .copy(alpha = 0.10f)
                    .compositeOver(backgroundColor),
            ),
        )
    }

    Box(modifier = modifier) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(backgroundBrush),
        )

        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset(x = 72.dp, y = 52.dp)
                .size(220.dp)
                .background(
                    color = primaryColor.copy(alpha = 0.16f),
                    shape = CircleShape,
                ),
        )

        Box(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .offset(x = (-76).dp, y = 84.dp)
                .size(260.dp)
                .background(
                    color = secondaryColor.copy(alpha = 0.12f),
                    shape = CircleShape,
                ),
        )

        Box(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .offset(x = 54.dp, y = (-96).dp)
                .size(128.dp)
                .background(
                    color = primaryColor.copy(alpha = 0.10f),
                    shape = CircleShape,
                ),
        )
    }
}
