// 提供共享语义色令牌、交互弹性与开关行原语。

package io.github.heisenbergserein.yinlaixiaoaiinlinepreedit.ui

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.ripple
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import top.yukonga.miuix.kmp.basic.HorizontalDivider as MiuixDivider
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun uiOnSurfaceVariantColor(): Color =
    if (LocalUiDesign.current == UiDesign.MIUIX) {
        MiuixTheme.colorScheme.onSurfaceVariantSummary
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

@Composable
internal fun uiPrimaryColor(): Color =
    if (LocalUiDesign.current == UiDesign.MIUIX) {
        MiuixTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.primary
    }

@Composable
internal fun MiuixInsetDivider(
    modifier: Modifier = Modifier,
) {
    MiuixDivider(modifier = modifier.padding(horizontal = 16.dp))
}

@Composable
internal fun MaterialSwitchRow(
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .expressivePress()
            .semantics(mergeDescendants = true) {}
            .toggleable(
                value = checked,
                interactionSource = interactionSource,
                indication = ripple(),
                role = Role.Switch,
                onValueChange = onCheckedChange,
            ),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.clearAndSetSemantics {},
            thumbContent = if (checked) {
                {
                    val checkColor = MaterialTheme.colorScheme.onPrimaryContainer
                    Canvas(modifier = Modifier.size(16.dp)) {
                        val stroke = size.minDimension * 0.14f
                        drawLine(
                            color = checkColor,
                            start = Offset(size.width * 0.22f, size.height * 0.55f),
                            end = Offset(size.width * 0.42f, size.height * 0.75f),
                            strokeWidth = stroke,
                            cap = StrokeCap.Round,
                        )
                        drawLine(
                            color = checkColor,
                            start = Offset(size.width * 0.42f, size.height * 0.75f),
                            end = Offset(size.width * 0.80f, size.height * 0.28f),
                            strokeWidth = stroke,
                            cap = StrokeCap.Round,
                        )
                    }
                }
            } else {
                null
            },
        )
    }
}

internal data class PressedCardElevation(
    val modifier: Modifier,
    val elevation: Dp,
)

/**
 * MD 合规动态阴影：卡片静止 Level 1（1dp），按下升 Level 2（3dp），松手回落。
 * 卡片本身不可点击（内含开关/按钮），故只在 Initial 通道观察触摸、不消费事件、
 * 不加点击语义与涟漪；滑动超过触摸阈值（滚动页面）即回落，避免滚动时假悬浮。
 * 海拔由 Surface.shadowElevation 直接驱动（非点击 ElevatedCard 的
 * defaultElevation 变化不保证跟随动画）。
 */
@Composable
internal fun rememberPressedCardElevation(): PressedCardElevation {
    var isPressed by remember { mutableStateOf(false) }
    val elevation by animateDpAsState(
        targetValue = if (isPressed) 3.dp else 1.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "cardElevation",
    )
    val modifier = Modifier.pointerInput(Unit) {
        val touchSlop = viewConfiguration.touchSlop
        awaitPointerEventScope {
            var activePointerId: Long? = null
            var downPosition: Offset? = null
            var cancelled = false
            var waitingAllUp = false
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                if (waitingAllUp) {
                    // 主指先抬起、副指仍按着：等全部抬起再复位，
                    // 避免副指被重新捕获造成阴影抖动或丢失 cancelled。
                    if (event.changes.none { it.pressed }) {
                        waitingAllUp = false
                    }
                    continue
                }
                val activeId = activePointerId
                if (activeId == null) {
                    val downChange = event.changes.firstOrNull { it.pressed }
                        ?: continue
                    activePointerId = downChange.id.value
                    downPosition = downChange.position
                    cancelled = false
                    isPressed = true
                    continue
                }
                val change = event.changes.firstOrNull { it.id.value == activeId }
                if (change == null || !change.pressed) {
                    isPressed = false
                    activePointerId = null
                    downPosition = null
                    cancelled = false
                    waitingAllUp = event.changes.any { it.pressed }
                    continue
                }
                val down = downPosition
                if (!cancelled && down != null &&
                    (change.position - down).getDistance() > touchSlop
                ) {
                    cancelled = true
                    isPressed = false
                }
            }
        }
    }
    return PressedCardElevation(modifier = modifier, elevation = elevation)
}

@Composable
internal fun Modifier.expressivePress(enabled: Boolean = true): Modifier {
    if (!enabled) return this
    var isPressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.97f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow,
        ),
        label = "pressScale",
    )
    return this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .pointerInput(Unit) {
            awaitPointerEventScope {
                while (true) {
                    val event = awaitPointerEvent()
                    isPressed = event.changes.any { it.pressed }
                }
            }
        }
}

@Composable
internal fun Modifier.staggeredEntrance(index: Int): Modifier {
    var visible by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(index * 60L)
        visible = true
    }
    val alpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "alpha",
    )
    val translateY by animateFloatAsState(
        targetValue = if (visible) 0f else 28f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessLow,
        ),
        label = "translateY",
    )
    return this.graphicsLayer {
        this.alpha = alpha
        this.translationY = translateY
    }
}
