// Mac의 색 타일에 작은 이름을 더해, 마우스 없이도 명령을 알아볼 수 있게 합니다.
package app.remotehub.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** 한 번 눌러 실행하는 PC 명령 타일입니다. */
@Composable
internal fun ActionTile(
    title: String,
    enabled: Boolean,
    tint: Color,
    modifier: Modifier = Modifier,
    description: String = title,
    large: Boolean = false,
    onClick: () -> Unit,
    icon: @Composable () -> Unit,
) {
    TileFace(title, enabled, tint,
        modifier.clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics { stateDescription = description }, large = large, icon = icon)
}

/** 일반 버튼과 길게 누르는 버튼이 같은 그라데이션과 이름 배치를 씁니다. */
@Composable
internal fun TileFace(
    title: String,
    enabled: Boolean,
    tint: Color,
    modifier: Modifier = Modifier,
    large: Boolean = false,
    fill: () -> Float = { 0f },
    icon: @Composable () -> Unit,
) {
    Box(modifier.alpha(if (enabled) 1f else 0.4f).clip(RoundedCornerShape(16.dp))
        .background(Brush.verticalGradient(listOf(tint.copy(alpha = 0.82f), tint)))
        .drawBehind {
            val height = size.height * fill()
            drawRect(Color.Black.copy(alpha = 0.35f), topLeft = Offset(0f, size.height - height), size = Size(size.width, height))
        }) {
        Column(
            Modifier.fillMaxWidth().heightIn(min = if (large) 90.dp else 76.dp).padding(horizontal = 4.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterVertically),
        ) {
            icon()
            Text(title, color = Color.White, fontSize = if (large) 12.sp else 10.5.sp, lineHeight = if (large) 15.sp else 13.sp,
                fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
        }
    }
}
