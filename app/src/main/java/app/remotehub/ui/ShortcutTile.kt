// Mac의 정사각 바로가기처럼 그림만 남기고, 이름은 접근성 설명으로 전달합니다.
package app.remotehub.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Mac의 강조·위험·단색·앱 그림 타일을 같은 바탕으로 구분합니다. */
internal enum class ShortcutStyle { Primary, Danger, Solid, Bare }

/** 글자를 덧붙이지 않고 그림, 작은 배지와 진행 고리로 상태를 보여 줍니다. */
@Composable
@OptIn(ExperimentalFoundationApi::class)
internal fun ShortcutTile(
    title: String, tint: Color, enabled: Boolean = true, dimmed: Boolean = false,
    style: ShortcutStyle = ShortcutStyle.Solid, running: Boolean = false, progress: Float? = null,
    badge: ImageVector? = null, glow: Boolean = false, busy: Boolean = false, size: Dp = 54.dp, onLongPress: (() -> Unit)? = null,
    onClick: () -> Unit, icon: @Composable () -> Unit,
) {
    val shape = RoundedCornerShape(size * (14f / 54f))
    val foreground = if (style == ShortcutStyle.Danger) Color.Red else Color.White
    val background = when (style) {
        ShortcutStyle.Primary -> TileColors.Remote
        ShortcutStyle.Danger -> Color.Red.copy(alpha = 0.15f)
        ShortcutStyle.Solid -> tint
        ShortcutStyle.Bare -> Color.Transparent
    }
    Box(
        Modifier.size(size).alpha(if (enabled && !dimmed) 1f else 0.4f)
            // 켜져 있는 것은 Mac처럼 제 색의 빛이 살짝 번진다.
            .then(if (glow) Modifier.shadow(size / 5, shape, ambientColor = tint, spotColor = tint) else Modifier)
            .clip(shape).background(background)
            .semantics { contentDescription = title }
            .combinedClickable(enabled = enabled || onLongPress != null, role = Role.Button,
                onLongClickLabel = if (onLongPress != null) "바로가기 편집" else null,
                onLongClick = onLongPress, onClick = { if (enabled) onClick() }),
        contentAlignment = Alignment.Center,
    ) {
        if (!busy) CompositionLocalProvider(LocalContentColor provides foreground) { icon() }
        if (running || progress != null) ShortcutRing(running, progress, Modifier.matchParentSize())
        if (busy) CircularProgressIndicator(Modifier.size(size / 3), color = foreground, strokeWidth = 2.dp)
        else if (badge != null) {
            Icon(badge, contentDescription = null,
                modifier = Modifier.align(Alignment.TopEnd).padding(size / 9).size(size / 6),
                tint = foreground.copy(alpha = 0.8f))
        }
    }
}
