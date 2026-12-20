// app 模块构建：零权限、启用 R8 与启动配置文件，签名只从完整本地材料读取。

import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

val localProps = Properties().apply {
    val localPropertiesFile = rootProject.file("local.properties")
    if (localPropertiesFile.isFile) {
        localPropertiesFile.inputStream().use { load(it) }
    }
}

fun localProp(name: String): String? =
    localProps.getProperty(name)?.trim()?.takeIf { it.isNotEmpty() }

val keystorePath = localProp("yinlai.keystore")
val passwordFilePath = localProp("yinlai.keystore.passwordFile")
val releaseSigningMaterialComplete = keystorePath != null &&
    passwordFilePath != null &&
    file(keystorePath).isFile &&
    file(passwordFilePath).isFile

android {
    namespace = "io.github.heisenbergserein.yinlaixiaoaiinlinepreedit"

    compileSdk {
        version = release(37) {
            minorApiLevel = 2
        }
    }

    buildToolsVersion = "37.0.0"

    defaultConfig {
        applicationId = "io.github.heisenbergserein.yinlaixiaoaiinlinepreedit"
        minSdk = 29
        targetSdk = 36
        versionCode = 6
        versionName = "1.0.5"
        vectorDrawables.useSupportLibrary = true
    }

    signingConfigs {
        create("release") {
            if (releaseSigningMaterialComplete) {
                val passwordLines = file(requireNotNull(passwordFilePath)).readLines()
                require(
                    passwordLines.size >= 2 &&
                        passwordLines[0].isNotBlank() &&
                        passwordLines[1].isNotBlank(),
                ) {
                    "Release password file must contain non-empty store and key passwords on separate lines."
                }

                storeFile = file(requireNotNull(keystorePath))
                storePassword = passwordLines[0].trim()
                keyAlias = localProp("yinlai.key.alias") ?: "release"
                keyPassword = passwordLines[1].trim()
            }
        }
    }

    buildTypes {
        debug {
            isMinifyEnabled = false
        }

        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )

            if (releaseSigningMaterialComplete) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlin {
        compilerOptions {
            jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    packaging {
        resources {
            excludes += setOf(
                "/META-INF/{AL2.0,LGPL2.1}",
                "META-INF/*.kotlin_module",
            )
        }

        jniLibs {
            useLegacyPackaging = false
        }
    }

    lint {
        abortOnError = true
        checkReleaseBuilds = true
        warningsAsErrors = false
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.core.ktx)
    implementation(libs.miuix.ui)
    implementation(libs.miuix.preference)
    implementation(libs.miuix.icons.symbol)

    compileOnly(libs.libxposed.api)
    testImplementation(libs.junit)
}
