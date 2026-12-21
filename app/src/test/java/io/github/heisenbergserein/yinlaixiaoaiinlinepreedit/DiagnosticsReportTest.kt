package io.github.heisenbergserein.yinlaixiaoaiinlinepreedit

import io.github.heisenbergserein.yinlaixiaoaiinlinepreedit.ui.DiagnosticsReportLabels
import io.github.heisenbergserein.yinlaixiaoaiinlinepreedit.ui.PackageQueryStatus
import io.github.heisenbergserein.yinlaixiaoaiinlinepreedit.ui.formatDiagnosticsReport
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DiagnosticsReportTest {
    @Test
    fun reportIncludesModuleHostAndManagerVersions() {
        val report = formatDiagnosticsReport(
            moduleVersion = "1.0.11 (12)",
            hostStatus = PackageQueryStatus.INSTALLED,
            hostVersionName = "8.2.1",
            managerStatus = PackageQueryStatus.INSTALLED,
            labels = labels(),
        )

        assertTrue(report.contains("模块版本：1.0.11 (12)"))
        assertTrue(report.contains("超级小爱输入法版本：8.2.1"))
        assertTrue(report.contains("LSPosed 管理器：已检测到"))
        assertTrue(report.endsWith("不含输入内容"))
    }

    @Test
    fun reportPreservesUnknownAndNotInstalledHostStates() {
        val unknownReport = formatDiagnosticsReport(
            moduleVersion = "1.0.11 (12)",
            hostStatus = PackageQueryStatus.UNKNOWN,
            hostVersionName = null,
            managerStatus = PackageQueryStatus.UNKNOWN,
            labels = labels(),
        )
        val notInstalledReport = formatDiagnosticsReport(
            moduleVersion = "1.0.11 (12)",
            hostStatus = PackageQueryStatus.NOT_INSTALLED,
            hostVersionName = null,
            managerStatus = PackageQueryStatus.NOT_INSTALLED,
            labels = labels(),
        )

        assertTrue(unknownReport.contains("超级小爱输入法版本：未知"))
        assertTrue(notInstalledReport.contains("超级小爱输入法版本：未安装"))
        assertTrue(notInstalledReport.contains("LSPosed 管理器：未检测到"))
    }

    @Test
    fun reportKeepsModuleStateUnknown() {
        val report = formatDiagnosticsReport(
            moduleVersion = "1.0.11 (12)",
            hostStatus = PackageQueryStatus.INSTALLED,
            hostVersionName = "8.2.1",
            managerStatus = PackageQueryStatus.INSTALLED,
            labels = labels(),
        )

        assertTrue(report.contains("模块状态：未知（模块终态不回传，以输入框实测或 LSPosed 日志为准）"))
        assertFalse(report.contains("模块状态：已生效"))
        assertFalse(report.contains("模块状态：已启用"))
    }

    private fun labels() = DiagnosticsReportLabels(
        moduleVersion = "模块版本",
        hostVersion = "超级小爱输入法版本",
        hostNotInstalled = "未安装",
        managerStatus = "LSPosed 管理器",
        managerDetected = "已检测到",
        managerNotDetected = "未检测到",
        unknown = "未知",
        moduleStatus = "模块状态",
        moduleStatusUnknown = "未知（模块终态不回传，以输入框实测或 LSPosed 日志为准）",
        privacyNote = "不含输入内容",
        lineFormat = "%1\$s：%2\$s",
    )
}
