// 雾海蓝作为 Material 默认配色（柔和海蓝，非高饱和企业蓝）；按当前设计风格安装互斥的组件主题，并同步系统栏外观。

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
import androidx.compose.material3.lightColorScheme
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
                            primary = Color(0xFFB9D6EC),
                            onPrimary = Color(0xFF173A56),
                            primaryContainer = Color(0xFF3A5F7A),
                            onPrimaryContainer = Color(0xFFE3EFF8),
                            primaryFixed = Color(0xFFD6E8F5),
                            primaryFixedDim = Color(0xFFB9D6EC),
                            onPrimaryFixed = Color(0xFF0E2E47),
                            onPrimaryFixedVariant = Color(0xFF43769C),
                            inversePrimary = Color(0xFF43769C),
                            secondary = Color(0xFFBCCBD6),
                            onSecondary = Color(0xFF243644),
                            secondaryContainer = Color(0xFF3D5466),
                            onSecondaryContainer = Color(0xFFD8E4EC),
                            secondaryFixed = Color(0xFFD8E4EC),
                            secondaryFixedDim = Color(0xFFBCCBD6),
                            onSecondaryFixed = Color(0xFF13232E),
                            onSecondaryFixedVariant = Color(0xFF3D5466),
                            tertiary = Color(0xFFB5D2C9),
                            onTertiary = Color(0xFF24413A),
                            tertiaryContainer = Color(0xFF3A5A52),
                            onTertiaryContainer = Color(0xFFD5E8E1),
                            tertiaryFixed = Color(0xFFD5E8E1),
                            tertiaryFixedDim = Color(0xFFB5D2C9),
                            onTertiaryFixed = Color(0xFF162E29),
                            onTertiaryFixedVariant = Color(0xFF3A5A52),
                            background = Color(0xFF11181E),
                            onBackground = Color(0xFFE2EAF0),
                            surface = Color(0xFF11181E),
                            onSurface = Color(0xFFE2EAF0),
                            surfaceVariant = Color(0xFF414F59),
                            onSurfaceVariant = Color(0xFFC2CFD8),
                            surfaceTint = Color(0xFFB9D6EC),
                            inverseSurface = Color(0xFFE2EAF0),
                            inverseOnSurface = Color(0xFF28363F),
                            error = Color(0xFFFFB4AB),
                            onError = Color(0xFF690005),
                            errorContainer = Color(0xFF93000A),
                            onErrorContainer = Color(0xFFFFDAD6),
                            outline = Color(0xFF8A9AA6),
                            outlineVariant = Color(0xFF414F59),
                            scrim = Color(0xFF000000),
                            surfaceDim = Color(0xFF0C1217),
                            surfaceBright = Color(0xFF333F48),
                            surfaceContainerLowest = Color(0xFF0C1217),
                            surfaceContainerLow = Color(0xFF18222A),
                            surfaceContainer = Color(0xFF1C2831),
                            surfaceContainerHigh = Color(0xFF27343E),
                            surfaceContainerHighest = Color(0xFF333F48),
                            )
                        else -> lightColorScheme(
                            primary = Color(0xFF43769C),
                            onPrimary = Color(0xFFFFFFFF),
                            primaryContainer = Color(0xFFD6E8F5),
                            onPrimaryContainer = Color(0xFF173A56),
                            primaryFixed = Color(0xFFD6E8F5),
                            primaryFixedDim = Color(0xFFB9D6EC),
                            onPrimaryFixed = Color(0xFF0E2E47),
                            onPrimaryFixedVariant = Color(0xFF244E73),
                            inversePrimary = Color(0xFFB9D6EC),
                            secondary = Color(0xFF536878),
                            onSecondary = Color(0xFFFFFFFF),
                            secondaryContainer = Color(0xFFD8E4EC),
                            onSecondaryContainer = Color(0xFF1C2E3B),
                            secondaryFixed = Color(0xFFD8E4EC),
                            secondaryFixedDim = Color(0xFFBCCBD6),
                            onSecondaryFixed = Color(0xFF13232E),
                            onSecondaryFixedVariant = Color(0xFF3D5466),
                            tertiary = Color(0xFF4E6B66),
                            onTertiary = Color(0xFFFFFFFF),
                            tertiaryContainer = Color(0xFFD5E8E1),
                            onTertiaryContainer = Color(0xFF1E3833),
                            tertiaryFixed = Color(0xFFD5E8E1),
                            tertiaryFixedDim = Color(0xFFB5D2C9),
                            onTertiaryFixed = Color(0xFF162E29),
                            onTertiaryFixedVariant = Color(0xFF3A5A52),
                            background = Color(0xFFF7FAFC),
                            onBackground = Color(0xFF18242E),
                            surface = Color(0xFFF7FAFC),
                            onSurface = Color(0xFF18242E),
                            surfaceVariant = Color(0xFFDCE5EB),
                            onSurfaceVariant = Color(0xFF41525E),
                            surfaceTint = Color(0xFF43769C),
                            inverseSurface = Color(0xFF2C3943),
                            inverseOnSurface = Color(0xFFEAF2F8),
                            error = Color(0xFFBA1A1A),
                            onError = Color(0xFFFFFFFF),
                            errorContainer = Color(0xFFFFDAD6),
                            onErrorContainer = Color(0xFF410002),
                            outline = Color(0xFF6E7F8C),
                            outlineVariant = Color(0xFFC3D0D9),
                            scrim = Color(0xFF000000),
                            surfaceDim = Color(0xFFD9E3EA),
                            surfaceBright = Color(0xFFF7FAFC),
                            surfaceContainerLowest = Color(0xFFFFFFFF),
                            surfaceContainerLow = Color(0xFFEFF5F9),
                            surfaceContainer = Color(0xFFE8F0F5),
                            surfaceContainerHigh = Color(0xFFE1EAF1),
                            surfaceContainerHighest = Color(0xFFDAE5ED),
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
                val miuixController = remember(settings.monet) {
                    ThemeController(
                        colorSchemeMode = if (settings.monet) {
                            ColorSchemeMode.MonetSystem
                        } else {
                            ColorSchemeMode.System
                        },
                        // Miuix 深色纯黑 surface/background；MD 深灰不动。
                        darkColors = miuixDarkColorScheme(
                            surface = Color.Black,
                            background = Color.Black,
                        ),
                    )
                }

                MiuixTheme(controller = miuixController) {
                    // Monet 模式由系统动态色生成、会盖过 darkColors，
                    // 深色在此把 surface/background 压回纯黑，其余动态色保留。
                    // 内层主题常驻组合树，深浅切换不重建整页丢状态。
                    val miuixColors = if (darkTheme) {
                        MiuixTheme.colorScheme.copy(
                            surface = Color.Black,
                            background = Color.Black,
                        )
                    } else {
                        MiuixTheme.colorScheme
                    }
                    MiuixTheme(
                        colors = miuixColors,
                        content = content,
                    )
                }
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
