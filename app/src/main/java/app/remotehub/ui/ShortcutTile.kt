// 바로가기의 비율과 색은 유지하고, 펼친 화면에서는 조금 키웁니다.
package app.remotehub.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.sp

/** 원격 접속과 NAS를 여는 작고 단색인 바로가기입니다. */
@Composable
@OptIn(ExperimentalFoundationApi::class)
internal fun ShortcutTile(title: String, tint: Color, enabled: Boolean = true, dimmed: Boolean = false,
    running: Boolean = false, size: Dp = 54.dp, onLongPress: (() -> Unit)? = null, onClick: () -> Unit, icon: @Composable () -> Unit) {
    Column(
        Modifier.size(size).alpha(if (enabled && !dimmed) 1f else 0.4f).clip(RoundedCornerShape(14.dp))
            .background(tint).then(if (running) Modifier.border(2.dp, Color(0xFF73C7FF), RoundedCornerShape(14.dp)) else Modifier)
            .combinedClickable(enabled = enabled || onLongPress != null, role = Role.Button,
                onLongClickLabel = if (onLongPress != null) "바로가기 편집" else null,
                onLongClick = onLongPress, onClick = { if (enabled) onClick() }),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically),
    ) {
        icon()
        Text(title, fontSize = if (size > 54.dp) 10.sp else 9.sp, lineHeight = 12.sp, fontWeight = FontWeight.Medium,
            color = Color.White, textAlign = TextAlign.Center, maxLines = 1)
    }
}
