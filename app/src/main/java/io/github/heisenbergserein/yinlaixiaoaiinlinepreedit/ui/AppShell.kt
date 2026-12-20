// 分发两种全宽沉浸折叠顶栏，并向共用内容交付系统内边距与折叠进度。

package io.github.heisenbergserein.yinlaixiaoaiinlinepreedit.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.sp
import io.github.heisenbergserein.yinlaixiaoaiinlinepreedit.R
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold as MiuixScaffold
import top.yukonga.miuix.kmp.basic.TopAppBar as MiuixTopAppBar
import top.yukonga.miuix.kmp.basic.rememberTopAppBarState
import top.yukonga.miuix.kmp.theme.MiuixTheme

internal val MaxContentWidth = 840.dp

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun AppShell(
    style: UiDesign,
    modifier: Modifier = Modifier,
    content: @Composable (PaddingValues, () -> Float) -> Unit,
) {
    when (style) {
        UiDesign.MD -> {
            val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
            val collapsedFraction = scrollBehavior.state.collapsedFraction

            Scaffold(
                modifier = modifier
                    .fillMaxSize()
                    .nestedScroll(scrollBehavior.nestedScrollConnection),
                topBar = {
                    LargeTopAppBar(
                        modifier = Modifier.fillMaxWidth(),
                        title = {
                            Box(
                                modifier = Modifier.fillMaxWidth(),
                                contentAlignment = Alignment.Center,
                            ) {
                                Column(
                                    modifier = Modifier
                                        .widthIn(max = MaxContentWidth)
                                        .fillMaxWidth(),
                                ) {
                                    Text(
                                        text = stringResource(R.string.app_name),
                                        fontSize = lerp(
                                            start = 32.sp,
                                            stop = 22.sp,
                                            fraction = collapsedFraction,
                                        ),
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    AnimatedVisibility(
                                        visible = collapsedFraction < 0.72f,
                                        enter = fadeIn() + expandVertically(
                                            expandFrom = Alignment.Top,
                                        ),
                                        exit = fadeOut() + shrinkVertically(
                                            shrinkTowards = Alignment.Top,
                                        ),
                                    ) {
                                        Text(
                                            text = stringResource(R.string.app_subtitle),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        },
                        scrollBehavior = scrollBehavior,
                    )
                },
                content = { innerPadding ->
                    content(innerPadding) { scrollBehavior.state.collapsedFraction }
                },
            )
        }

        UiDesign.MIUIX -> {
            val scrollBehavior = MiuixScrollBehavior(
                state = rememberTopAppBarState(),
            )

            MiuixScaffold(
                modifier = modifier
                    .fillMaxSize()
                    .nestedScroll(scrollBehavior.nestedScrollConnection),
                containerColor = MiuixTheme.colorScheme.surface,
                topBar = {
                    MiuixTopAppBar(
                        title = stringResource(R.string.app_name),
                        scrollBehavior = scrollBehavior,
                    )
                },
                content = { innerPadding ->
                    content(innerPadding) { scrollBehavior.state.collapsedFraction }
                },
            )
        }
    }
}
