// 재시작과 종료는 1초 동안 눌러야 실행되며, 손을 떼거나 스크롤하면 취소됩니다.
package app.remotehub.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** 길게 누르는 진행률과 취소 처리를 맡고, 완료한 명령만 바깥으로 전합니다. */
@Composable
internal fun HoldActionTile(
    title: String,
    enabled: Boolean,
    accent: Color,
    modifier: Modifier = Modifier,
    onShortPress: () -> Unit,
    onHeld: () -> Unit,
    icon: @Composable () -> Unit,
) {
    val progress = remember { Animatable(0f) }
    val latestHeld = rememberUpdatedState(onHeld)
    val latestShortPress = rememberUpdatedState(onShortPress)
    val haptic = LocalHapticFeedback.current
    val gesture = Modifier
        .semantics(mergeDescendants = true) {
            role = Role.Button
            stateDescription = "1초 동안 길게 눌러 $title"
            if (!enabled) disabled()
            onClick(label = "누르는 방법 안내") {
                if (enabled) latestShortPress.value()
                enabled
            }
            onLongClick(label = title) {
                if (enabled) latestHeld.value()
                enabled
            }
        }
        .focusable(enabled)
        .pointerInput(enabled) {
            if (enabled) detectTapGestures(onPress = {
                coroutineScope {
                    var completed = false
                    val filling = launch {
                        progress.snapTo(0f)
                        val animation = launch { progress.animateTo(1f, tween(1000, easing = LinearEasing)) }
                        // 폰에서 애니메이션을 꺼도 1초 확인은 생략하지 않습니다.
                        delay(1000)
                        animation.cancelAndJoin()
                        progress.snapTo(1f)
                        completed = true
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        latestHeld.value()
                    }
                    try {
                        val released = tryAwaitRelease()
                        filling.cancelAndJoin()
                        if (released && !completed) latestShortPress.value()
                    } finally {
                        filling.cancel()
                        withContext(NonCancellable) { progress.snapTo(0f) }
                    }
                }
            })
        }
    Surface(
        modifier = modifier.then(gesture),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
    ) {
        Box {
            Box(Modifier.matchParentSize().drawBehind {
                drawRect(accent.copy(alpha = 0.22f), size = Size(size.width * progress.value, size.height))
            })
            ActionTileContent(title, "1초간 길게", enabled, accent, icon)
        }
    }
}
