// 仓库与模块声明：Macrobenchmark 仅作为开发测试模块参与构建。
pluginManagement {
    repositories {
        val localMaven = file(".toolchain/local-maven")
        if (localMaven.isDirectory) maven { url = localMaven.toURI() }
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        val localMaven = file(".toolchain/local-maven")
        if (localMaven.isDirectory) maven { url = localMaven.toURI() }
        google()
        mavenCentral()
    }
}
rootProject.name = "yinlai-xiaoai-inline-preedit"
include(":app", ":macrobenchmark")
