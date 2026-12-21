package io.github.heisenbergserein.yinlaixiaoaiinlinepreedit.ui

import java.util.Locale

// libxposed Remote Preferences 在宿主进程只读，模块终态无法回写；App 侧 XposedService 方向相反且依赖较重。
// 不用广播，避免唤醒、伪造刷写和 HyperOS 链式启动拦截；复制诊断只含本地信息，模块状态明确标为未知。
internal data class DiagnosticsReportLabels(
    val moduleVersion: String,
    val hostVersion: String,
    val hostNotInstalled: String,
    val managerStatus: String,
    val managerDetected: String,
    val managerNotDetected: String,
    val unknown: String,
    val moduleStatus: String,
    val moduleStatusUnknown: String,
    val privacyNote: String,
    val lineFormat: String,
)

internal fun formatDiagnosticsReport(
    moduleVersion: String,
    hostStatus: PackageQueryStatus,
    hostVersionName: String?,
    managerStatus: PackageQueryStatus,
    labels: DiagnosticsReportLabels,
): String {
    val hostValue = hostVersionValue(
        hostStatus, hostVersionName, labels.hostNotInstalled, labels.unknown,
    )
    val managerValue = managerStatusValue(
        managerStatus, labels.managerDetected, labels.managerNotDetected, labels.unknown,
    )

    return listOf(
        formatLine(labels, labels.moduleVersion, moduleVersion),
        formatLine(labels, labels.hostVersion, hostValue),
        formatLine(labels, labels.managerStatus, managerValue),
        formatLine(labels, labels.moduleStatus, labels.moduleStatusUnknown),
        labels.privacyNote,
    ).joinToString("\n")
}

internal fun hostVersionValue(
    status: PackageQueryStatus,
    versionName: String?,
    notInstalled: String,
    unknown: String,
): String = when (status) {
    PackageQueryStatus.INSTALLED ->
        versionName?.takeIf { it.isNotBlank() } ?: unknown
    PackageQueryStatus.NOT_INSTALLED -> notInstalled
    PackageQueryStatus.UNKNOWN -> unknown
}

internal fun managerStatusValue(
    status: PackageQueryStatus,
    detected: String,
    notDetected: String,
    unknown: String,
): String = when (status) {
    PackageQueryStatus.INSTALLED -> detected
    PackageQueryStatus.NOT_INSTALLED -> notDetected
    PackageQueryStatus.UNKNOWN -> unknown
}

private fun formatLine(
    labels: DiagnosticsReportLabels,
    label: String,
    value: String,
): String = String.format(Locale.ROOT, labels.lineFormat, label, value)
