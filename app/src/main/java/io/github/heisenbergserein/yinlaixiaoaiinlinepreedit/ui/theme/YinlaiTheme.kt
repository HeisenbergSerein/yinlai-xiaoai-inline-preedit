// 按当前设计风格安装互斥的组件主题，并同步系统栏外观。

package io.github.heisenbergserein.yinlaixiaoaiinlinepreedit.ui.theme

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.expressiveLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.core.view.WindowInsetsControllerCompat
import io.github.heisenbergserein.yinlaixiaoaiinlinepreedit.ui.LocalUiDesign
import io.github.heisenbergserein.yinlaixiaoaiinlinepreedit.ui.UiDesign
import io.github.heisenbergserein.yinlaixiaoaiinlinepreedit.ui.UiSettings
import top.yukonga.miuix.kmp.theme.ColorSchemeMode
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.ThemeController
import top.yukonga.miuix.kmp.theme.darkColorScheme as miuixDarkColorScheme
import top.yukonga.miuix.kmp.theme.lightColorScheme as miuixLightColorScheme

private val ThemeBrandBlue = Color(0xFF4665B5)
private val ThemeBrandBlueLight = Color(0xFFB2C5FF)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun YinlaiTheme(
    settings: UiSettings,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val darkTheme = isSystemInDarkTheme()

    SideEffect {
        context.findActivity()?.window?.let { window ->
            WindowInsetsControllerCompat(window, window.decorView).apply {
                isAppearanceLightStatusBars = !darkTheme
                isAppearanceLightNavigationBars = !darkTheme
            }
            window.isNavigationBarContrastEnforced = false
        }
    }

    CompositionLocalProvider(LocalUiDesign provides settings.design) {
        when (settings.design) {
            UiDesign.MD -> {
                val materialColors = remember(context, darkTheme, settings.monet) {
                    val useMonet = settings.monet && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
                    when {
                        useMonet && darkTheme -> dynamicDarkColorScheme(context)
                        useMonet -> dynamicLightColorScheme(context)
                        darkTheme -> darkColorScheme(
                            primary = ThemeBrandBlueLight,
                            onPrimary = Color(0xFF10295D),
                            primaryContainer = Color(0xFF304B88),
                            onPrimaryContainer = Color(0xFFDCE2FF),
                            secondary = Color(0xFFC1C5DD),
                            tertiary = Color(0xFFE0BBDD),
                        )

                        else -> expressiveLightColorScheme().copy(
                            primary = ThemeBrandBlue,
                            onPrimary = Color.White,
                            primaryContainer = Color(0xFFDCE2FF),
                            onPrimaryContainer = Color(0xFF00174A),
                            secondary = Color(0xFF565E75),
                            tertiary = Color(0xFF76546E),
                        )
                    }
                }

                MaterialExpressiveTheme(
                    colorScheme = materialColors,
                    motionScheme = MotionScheme.expressive(),
                    content = content,
                )
            }

            UiDesign.MIUIX -> {
                val miuixController = remember(context, darkTheme, settings.monet) {
                    val useMonet = settings.monet && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
                    val lightColors = if (!darkTheme && useMonet) {
                        val dynamic = dynamicLightColorScheme(context)
                        miuixLightColorScheme(
                            primary = dynamic.primary,
                            onPrimary = dynamic.onPrimary,
                        )
                    } else {
                        miuixLightColorScheme()
                    }
                    val darkColors = if (darkTheme && useMonet) {
                        val dynamic = dynamicDarkColorScheme(context)
                        miuixDarkColorScheme(
                            primary = dynamic.primary,
                            onPrimary = dynamic.onPrimary,
                        )
                    } else {
                        miuixDarkColorScheme()
                    }
                    ThemeController(
                        if (darkTheme) ColorSchemeMode.Dark else ColorSchemeMode.Light,
                        lightColors = lightColors,
                        darkColors = darkColors,
                    )
                }

                MiuixTheme(
                    controller = miuixController,
                    content = content,
                )
            }
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> {
        val base = baseContext
        if (base === this) null else base.findActivity()
    }

    else -> null
}
