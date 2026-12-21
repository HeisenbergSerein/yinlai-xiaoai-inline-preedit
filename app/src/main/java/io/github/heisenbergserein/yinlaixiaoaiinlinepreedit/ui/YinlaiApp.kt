// 提升业务状态与滚动位置，使外观切换只更换界面分发而不回顶或重查。

package io.github.heisenbergserein.yinlaixiaoaiinlinepreedit.ui

import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun YinlaiApp(
    settings: UiSettings,
    onSettingsChange: ((UiSettings) -> UiSettings) -> Unit,
    onReadyDraw: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val appContext = context.applicationContext
    val view = LocalView.current
    val listState = rememberLazyListState()
    val latestOnReadyDraw by rememberUpdatedState(onReadyDraw)
    val readyDrawPosted = remember { AtomicBoolean(false) }

    var state by remember { mutableStateOf<LocalInstallState?>(null) }
    var refreshing by remember { mutableStateOf(true) }
    var refreshGeneration by remember { mutableStateOf(0) }
    var heroVisible by remember { mutableStateOf(false) }

    LaunchedEffect(appContext, refreshGeneration) {
        heroVisible = true
        refreshing = true
        try {
            state = withContext(Dispatchers.IO) {
                StatusRepository.load(appContext)
            }
        } finally {
            refreshing = false
        }
    }

    val openManager = remember(context) { { openLsposedManager(context) } }
    val openSource = remember(context) { { openSourceRepository(context) } }
    val openReleases = remember(context) { { openGithubReleases(context) } }
    val refresh = remember {
        {
            if (!refreshing) {
                refreshing = true
                refreshGeneration += 1
            }
        }
    }
    val contentReady = state != null && !refreshing

    AppShell(
        style = settings.design,
        onOpenReleases = openReleases,
        modifier = modifier.drawWithContent {
            drawContent()
            if (contentReady && readyDrawPosted.compareAndSet(false, true)) {
                if (!view.post { latestOnReadyDraw() }) {
                    readyDrawPosted.set(false)
                }
            }
        },
    ) { innerPadding ->
        AppContent(
            settings = settings,
            state = state,
            refreshing = refreshing,
            heroVisible = heroVisible,
            innerPadding = innerPadding,
            listState = listState,
            onSettingsChange = onSettingsChange,
            onOpenManager = openManager,
            onOpenSource = openSource,
            onRefresh = refresh,
        )
    }
}
