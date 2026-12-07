// 켜진 ComfyBox만 고리를 움직여 평소 바로가기는 조용하게 둡니다.
package app.remotehub.ui

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp

/** 켜짐의 부드러운 빛과 실제 생성 진행률을 별개의 고리로 그립니다. */
@Composable
internal fun ShortcutRing(running: Boolean, progress: Float?, modifier: Modifier) {
    val pulse = rememberInfiniteTransition(label = "ComfyBox 켜짐")
    val brightness by pulse.animateFloat(0.45f, 0.95f,
        infiniteRepeatable(tween(1300), RepeatMode.Reverse), label = "고리 밝기")
    val amount by animateFloatAsState(progress?.coerceIn(0.03f, 1f) ?: 0f, tween(600), label = "생성 진행률")
    Canvas(modifier) {
        val inset = 1.5.dp.toPx()
        val path = Path().apply {
            addRoundRect(RoundRect(inset, inset, size.width - inset, size.height - inset,
                CornerRadius(size.width * (14f / 54f) - inset)))
        }
        val sky = Color(0xFF73C7FF)
        if (running) {
            drawPath(path, sky.copy(alpha = brightness * 0.18f), style = Stroke(10.dp.toPx()))
            drawPath(path, sky.copy(alpha = brightness), style = Stroke(2.5.dp.toPx()))
        }
        if (progress != null) {
            val segment = Path()
            val measure = PathMeasure().apply { setPath(path, false) }
            measure.getSegment(0f, measure.length * amount, segment)
            drawPath(segment, Color(0xFF409CFF), style = Stroke(3.dp.toPx(), cap = StrokeCap.Round))
        }
    }
}
