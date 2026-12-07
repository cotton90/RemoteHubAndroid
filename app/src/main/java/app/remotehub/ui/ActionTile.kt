// Mac의 색 타일처럼 그림만 보여 주고, 이름은 길게 눌렀을 때와 화면 읽기에서만 알려 줍니다.
package app.remotehub.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/** 한 번 눌러 실행하는 PC 명령 타일입니다. 길게 누르면 이름이 뜹니다. */
@Composable
internal fun ActionTile(
    title: String,
    enabled: Boolean,
    tint: Color,
    modifier: Modifier = Modifier,
    description: String = title,
    caption: String? = null,
    onClick: () -> Unit,
    icon: @Composable () -> Unit,
) {
    TileName(title, modifier) {
        TileFace(title, enabled, tint,
            Modifier.clickable(enabled = enabled, role = Role.Button, onClick = onClick)
                .semantics { stateDescription = description }, caption = caption, icon = icon)
    }
}

/** 일반 버튼과 길게 누르는 버튼이 같은 모양을 씁니다. caption은 남은 시간처럼 꼭 필요한 글자만 넣습니다. */
@Composable
internal fun TileFace(
    title: String,
    enabled: Boolean,
    tint: Color,
    modifier: Modifier = Modifier,
    caption: String? = null,
    fill: () -> Float = { 0f },
    icon: @Composable () -> Unit,
) {
    val scale = LocalMacScale.current
    Box(modifier.fillMaxWidth().height(mac(Mac.ActionHeight)).alpha(if (enabled) 1f else 0.4f)
        .clip(RoundedCornerShape(mac(Mac.ActionRadius)))
        .background(Brush.verticalGradient(listOf(tint.copy(alpha = 0.82f), tint)))
        .drawBehind {
            val height = size.height * fill()
            drawRect(Color.Black.copy(alpha = 0.35f), topLeft = Offset(0f, size.height - height), size = Size(size.width, height))
        }
        .semantics { contentDescription = title },
        contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(mac(2f))) {
            icon()
            if (caption != null) {
                Text(caption, color = Color.White, fontSize = (10f * scale).sp, lineHeight = (12f * scale).sp,
                    fontWeight = FontWeight.SemiBold, maxLines = 1)
            }
        }
    }
}
