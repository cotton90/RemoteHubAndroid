// Mac에서 마우스를 올리면 뜨는 이름을, 폰에서는 길게 눌렀을 때 말풍선으로 보여 줍니다.
package app.remotehub.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.sp

/** 감싼 타일을 길게 누르면 그 위에 이름을 잠깐 띄웁니다. */
@Composable
@OptIn(ExperimentalMaterial3Api::class)
internal fun TileName(name: String, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    // 줄 안에서의 너비(weight)는 바깥 상자가 받아야 타일들이 고르게 나뉜다.
    Box(modifier) {
        TooltipBox(
            positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
            tooltip = { PlainTooltip { Text(name, fontSize = 14.sp) } },
            state = rememberTooltipState(),
            content = content,
        )
    }
}
