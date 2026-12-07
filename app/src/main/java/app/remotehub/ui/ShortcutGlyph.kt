// Mac의 창·포인터와 xserve 그림을 폰에서도 같은 간결한 선으로 그립니다.
package app.remotehub.ui

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.material3.LocalContentColor
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke

/** 원격 접속은 창과 포인터, NAS는 서버 한 대의 앞면을 보여 줍니다. */
@Composable
internal fun ShortcutGlyph(nas: Boolean, modifier: Modifier) {
    val color = LocalContentColor.current
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val line = w * 0.065f
        if (nas) {
            drawRoundRect(color, Offset(w * 0.06f, h * 0.29f), Size(w * 0.88f, h * 0.42f),
                CornerRadius(w * 0.05f), style = Stroke(line))
            repeat(3) { index ->
                drawRoundRect(color, Offset(w * (0.15f + index * 0.20f), h * 0.39f), Size(w * 0.13f, h * 0.22f),
                    CornerRadius(w * 0.018f), style = Stroke(line * 0.7f))
            }
            drawCircle(color, w * 0.035f, Offset(w * 0.83f, h * 0.5f))
        } else {
            drawRoundRect(color, Offset(w * 0.07f, h * 0.13f), Size(w * 0.76f, h * 0.58f),
                CornerRadius(w * 0.06f), style = Stroke(line))
            drawLine(color, Offset(w * 0.08f, h * 0.28f), Offset(w * 0.82f, h * 0.28f), line)
            drawCircle(color, w * 0.023f, Offset(w * 0.18f, h * 0.21f))
            val pointer = Path().apply {
                moveTo(w * 0.58f, h * 0.48f); lineTo(w * 0.91f, h * 0.76f)
                lineTo(w * 0.76f, h * 0.78f); lineTo(w * 0.70f, h * 0.94f); close()
            }
            drawPath(pointer, color)
        }
    }
}
