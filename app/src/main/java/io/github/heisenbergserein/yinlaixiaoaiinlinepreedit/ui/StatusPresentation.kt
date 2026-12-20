// 将本机安装检查映射为文案与主题色，不推断 Hook 是否生效。

package io.github.heisenbergserein.yinlaixiaoaiinlinepreedit.ui

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import io.github.heisenbergserein.yinlaixiaoaiinlinepreedit.R

@Immutable
internal data class StatusPresentation(
    @StringRes val title: Int,
    @StringRes val message: Int,
    val tone: StatusTone,
)

internal enum class StatusTone {
    Attention,
    Neutral,
}

@Composable
internal fun StatusTone.color(): Color =
    when (this) {
        StatusTone.Attention -> uiPrimaryColor()
        StatusTone.Neutral -> uiOnSurfaceVariantColor()
    }

internal fun presentationFor(state: LocalInstallState?): StatusPresentation {
    if (state == null) {
        return StatusPresentation(
            R.string.status_loading_title,
            R.string.status_loading_message,
            StatusTone.Neutral,
        )
    }

    return when (state.hostStatus) {
        PackageQueryStatus.NOT_INSTALLED -> StatusPresentation(
            R.string.status_host_missing_title,
            R.string.status_host_missing_message,
            StatusTone.Attention,
        )

        PackageQueryStatus.UNKNOWN -> StatusPresentation(
            R.string.status_host_unknown_title,
            R.string.status_host_unknown_message,
            StatusTone.Neutral,
        )

        PackageQueryStatus.INSTALLED -> StatusPresentation(
            R.string.status_host_installed_title,
            R.string.status_host_installed_message,
            StatusTone.Neutral,
        )
    }
}
