// 상태 패널과 ComfyBox에 Mac처럼 가늘고 끊김 없는 사용량 막대를 씁니다.
package app.remotehub.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

/** 사용량이나 진행률을 같은 작은 막대로 표현합니다. */
@Composable
internal fun ProgressMeter(fraction: Float, tint: Color, endTint: Color = tint) {
    val value = fraction.coerceIn(0f, 1f)
    Box(Modifier.fillMaxWidth().height(3.dp).clip(CircleShape)
        .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
        .semantics { progressBarRangeInfo = ProgressBarRangeInfo(value, 0f..1f) }) {
        Box(Modifier.fillMaxWidth(value).fillMaxHeight().background(Brush.horizontalGradient(listOf(tint, endTint))))
    }
}
