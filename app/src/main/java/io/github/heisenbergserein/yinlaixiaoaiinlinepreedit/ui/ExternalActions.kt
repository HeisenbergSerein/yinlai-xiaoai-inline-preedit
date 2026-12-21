// 处理用户主动发起的管理器和源码链接跳转，并为不可用入口提供提示。
package io.github.heisenbergserein.yinlaixiaoaiinlinepreedit.ui

import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.core.net.toUri
import io.github.heisenbergserein.yinlaixiaoaiinlinepreedit.PackageNames
import io.github.heisenbergserein.yinlaixiaoaiinlinepreedit.R

private const val SOURCE_URL =
    "https://github.com/HeisenbergSerein/yinlai-xiaoai-inline-preedit"

private const val RELEASES_URL = "$SOURCE_URL/releases"

internal fun openLsposedManager(context: Context) {
    try {
        val intent = context.packageManager.getLaunchIntentForPackage(
            PackageNames.LSPOSED_MANAGER_PACKAGE,
        )
        if (intent == null) {
            Toast.makeText(context, R.string.open_manager_failed, Toast.LENGTH_LONG).show()
            return
        }
        context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (_: Exception) {
        Toast.makeText(context, R.string.open_manager_failed, Toast.LENGTH_LONG).show()
    }
}

internal fun openSourceRepository(context: Context) = openExternalUrl(context, SOURCE_URL)

internal fun openGithubReleases(context: Context) = openExternalUrl(context, RELEASES_URL)

private fun openExternalUrl(context: Context, url: String) {
    try {
        context.startActivity(
            Intent(Intent.ACTION_VIEW, url.toUri()).apply {
                addCategory(Intent.CATEGORY_BROWSABLE)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            },
        )
    } catch (_: Exception) {
        Toast.makeText(context, R.string.open_browser_failed, Toast.LENGTH_LONG).show()
    }
}
