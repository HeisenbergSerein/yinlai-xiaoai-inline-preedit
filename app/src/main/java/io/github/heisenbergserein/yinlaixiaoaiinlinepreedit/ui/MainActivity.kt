// 提供用户主动打开的窗口入口，并在离开时同步保存外观设置。

package io.github.heisenbergserein.yinlaixiaoaiinlinepreedit.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import io.github.heisenbergserein.yinlaixiaoaiinlinepreedit.ui.theme.YinlaiTheme

class MainActivity : ComponentActivity() {
    private var fullyDrawnReported = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        UiSettingsStore.initialize(this)
        enableEdgeToEdge()

        setContent {
            val settings by UiSettingsStore.state.collectAsState()

            YinlaiTheme(settings) {
                YinlaiApp(
                    settings = settings,
                    onSettingsChange = { transform ->
                        UiSettingsStore.update(this, transform)
                    },
                    onReadyDraw = {
                        if (!isDestroyed && !fullyDrawnReported) {
                            fullyDrawnReported = true
                            reportFullyDrawn()
                        }
                    },
                )
            }
        }
    }

    override fun onStop() {
        UiSettingsStore.persistNow()
        super.onStop()
    }
}
