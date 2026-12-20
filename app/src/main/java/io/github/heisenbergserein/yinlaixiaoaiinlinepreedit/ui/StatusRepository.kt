// 只在界面打开或用户刷新时读取系统包元数据，并区分未安装与查询未知。
package io.github.heisenbergserein.yinlaixiaoaiinlinepreedit.ui

import android.content.Context
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.os.Build
import androidx.compose.runtime.Immutable
import io.github.heisenbergserein.yinlaixiaoaiinlinepreedit.PackageNames

enum class PackageQueryStatus {
    INSTALLED,
    NOT_INSTALLED,
    UNKNOWN,
}

@Immutable
data class LocalInstallState(
    val hostStatus: PackageQueryStatus,
    val hostVersionName: String?,
    val managerStatus: PackageQueryStatus,
) {
    val hostInstalled: Boolean
        get() = hostStatus == PackageQueryStatus.INSTALLED

    val lsposedManagerInstalled: Boolean
        get() = managerStatus == PackageQueryStatus.INSTALLED
}

object StatusRepository {
    // 同步读取本机包元数据；调用者负责切换到 IO 调度器。
    fun load(context: Context): LocalInstallState {
        val host = findPackage(context, PackageNames.HOST_PACKAGE)
        val manager = findPackage(context, PackageNames.LSPOSED_MANAGER_PACKAGE)
        return LocalInstallState(
            hostStatus = host.status,
            hostVersionName = host.packageInfo?.versionName,
            managerStatus = manager.status,
        )
    }

    @Suppress("DEPRECATION")
    private fun findPackage(context: Context, packageName: String): PackageQuery {
        return try {
            val manager = context.packageManager
            val packageInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                manager.getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(0L))
            } else {
                manager.getPackageInfo(packageName, 0)
            }
            PackageQuery(PackageQueryStatus.INSTALLED, packageInfo)
        } catch (_: PackageManager.NameNotFoundException) {
            PackageQuery(PackageQueryStatus.NOT_INSTALLED, null)
        } catch (_: Throwable) {
            PackageQuery(PackageQueryStatus.UNKNOWN, null)
        }
    }

    private data class PackageQuery(
        val status: PackageQueryStatus,
        val packageInfo: PackageInfo?,
    )
}
