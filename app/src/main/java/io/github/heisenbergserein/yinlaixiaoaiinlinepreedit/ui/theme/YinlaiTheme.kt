// 砚青作为 Material 默认配色；按当前设计风格安装互斥的组件主题，并同步系统栏外观。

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
                            primary = Color(0xFFB6C9E1),
                            onPrimary = Color(0xFF24394F),
                            primaryContainer = Color(0xFF3B526A),
                            onPrimaryContainer = Color(0xFFDCE8F5),
                            primaryFixed = Color(0xFFD9E5F3),
                            primaryFixedDim = Color(0xFFB8CBE1),
                            onPrimaryFixed = Color(0xFF152B43),
                            onPrimaryFixedVariant = Color(0xFF2C435E),
                            inversePrimary = Color(0xFF435B78),
                            secondary = Color(0xFFBFCBD2),
                            onSecondary = Color(0xFF29363E),
                            secondaryContainer = Color(0xFF3A4851),
                            onSecondaryContainer = Color(0xFFDCE5EA),
                            secondaryFixed = Color(0xFFDCE4E9),
                            secondaryFixedDim = Color(0xFFBFCBD2),
                            onSecondaryFixed = Color(0xFF1D2B35),
                            onSecondaryFixedVariant = Color(0xFF364450),
                            tertiary = Color(0xFFB8D0CA),
                            onTertiary = Color(0xFF263B37),
                            tertiaryContainer = Color(0xFF3C5550),
                            onTertiaryContainer = Color(0xFFDDEBE7),
                            tertiaryFixed = Color(0xFFDEE9E6),
                            tertiaryFixedDim = Color(0xFFB8D0CA),
                            onTertiaryFixed = Color(0xFF182E2A),
                            onTertiaryFixedVariant = Color(0xFF334844),
                            background = Color(0xFF161A1C),
                            onBackground = Color(0xFFE2E6E8),
                            surface = Color(0xFF191D1F),
                            onSurface = Color(0xFFE2E6E8),
                            surfaceVariant = Color(0xFF41494F),
                            onSurfaceVariant = Color(0xFFC1C9CE),
                            surfaceTint = Color(0xFFB6C9E1),
                            inverseSurface = Color(0xFFE2E6E8),
                            inverseOnSurface = Color(0xFF2E3337),
                            error = Color(0xFFFFB4AB),
                            onError = Color(0xFF690005),
                            errorContainer = Color(0xFF93000A),
                            onErrorContainer = Color(0xFFFFDAD6),
                            outline = Color(0xFF8B949A),
                            outlineVariant = Color(0xFF41494F),
                            scrim = Color(0xFF000000),
                            surfaceDim = Color(0xFF141719),
                            surfaceBright = Color(0xFF33383B),
                            surfaceContainerLowest = Color(0xFF141719),
                            surfaceContainerLow = Color(0xFF1A1E20),
                            surfaceContainer = Color(0xFF1E2224),
                            surfaceContainerHigh = Color(0xFF282D30),
                            surfaceContainerHighest = Color(0xFF33383B),
                        )
                        else -> lightColorScheme(
                            primary = Color(0xFF435B78),
                            onPrimary = Color(0xFFFFFFFF),
                            primaryContainer = Color(0xFFD9E5F3),
                            onPrimaryContainer = Color(0xFF152B43),
                            primaryFixed = Color(0xFFD9E5F3),
                            primaryFixedDim = Color(0xFFB8CBE1),
                            onPrimaryFixed = Color(0xFF152B43),
                            onPrimaryFixedVariant = Color(0xFF2C435E),
                            inversePrimary = Color(0xFFB8CBE1),
                            secondary = Color(0xFF505E69),
                            onSecondary = Color(0xFFFFFFFF),
                            secondaryContainer = Color(0xFFDCE4E9),
                            onSecondaryContainer = Color(0xFF1D2B35),
                            secondaryFixed = Color(0xFFDCE4E9),
                            secondaryFixedDim = Color(0xFFBFCBD2),
                            onSecondaryFixed = Color(0xFF1D2B35),
                            onSecondaryFixedVariant = Color(0xFF364450),
                            tertiary = Color(0xFF4E625E),
                            onTertiary = Color(0xFFFFFFFF),
                            tertiaryContainer = Color(0xFFDEE9E6),
                            onTertiaryContainer = Color(0xFF182E2A),
                            tertiaryFixed = Color(0xFFDEE9E6),
                            tertiaryFixedDim = Color(0xFFB8D0CA),
                            onTertiaryFixed = Color(0xFF182E2A),
                            onTertiaryFixedVariant = Color(0xFF334844),
                            background = Color(0xFFF7F8F7),
                            onBackground = Color(0xFF191C1E),
                            surface = Color(0xFFF7F8F7),
                            onSurface = Color(0xFF191C1E),
                            surfaceVariant = Color(0xFFDDE3E8),
                            onSurfaceVariant = Color(0xFF40484E),
                            surfaceTint = Color(0xFF435B78),
                            inverseSurface = Color(0xFF2E3337),
                            inverseOnSurface = Color(0xFFEFF1F2),
                            error = Color(0xFFBA1A1A),
                            onError = Color(0xFFFFFFFF),
                            errorContainer = Color(0xFFFFDAD6),
                            onErrorContainer = Color(0xFF410002),
                            outline = Color(0xFF70787E),
                            outlineVariant = Color(0xFFC5CDD2),
                            scrim = Color(0xFF000000),
                            surfaceDim = Color(0xFFDDE3E8),
                            surfaceBright = Color(0xFFF7F8F7),
                            surfaceContainerLowest = Color(0xFFFFFFFF),
                            surfaceContainerLow = Color(0xFFF1F3F3),
                            surfaceContainer = Color(0xFFEBEEEE),
                            surfaceContainerHigh = Color(0xFFE5E9EB),
                            surfaceContainerHighest = Color(0xFFDFE4E7),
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
                        if (settings.monet) ColorSchemeMode.MonetSystem else ColorSchemeMode.System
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
