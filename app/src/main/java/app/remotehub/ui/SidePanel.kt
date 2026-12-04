// 내부 화면의 오른쪽에서 생성 상태와 PC 수치를 확인합니다.
package app.remotehub.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.dp
import app.remotehub.model.HubActions
import app.remotehub.model.HubState

/** 상태를 볼 때는 생성 요약만 남겨 두 패널이 높이를 다투지 않게 합니다. */
@Composable
internal fun SidePanel(
    state: HubState, actions: HubActions, statsOpen: Boolean, hasComfy: Boolean,
    comfyExpanded: Boolean, onComfyExpanded: (Boolean) -> Unit, modifier: Modifier,
) {
    val divider = MaterialTheme.colorScheme.outlineVariant
    Column(modifier.fillMaxHeight()
        .drawBehind { drawLine(divider, Offset.Zero, Offset(0f, size.height), strokeWidth = 0.5.dp.toPx()) }
        .padding(start = 20.dp, top = 12.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        if (hasComfy) {
            ComfyBoxPanel(state, actions, comfyExpanded, onComfyExpanded,
                if (statsOpen) Modifier else Modifier.weight(1f, fill = false))
        }
        if (statsOpen) {
            StatusSection(state, actions, Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()))
        }
    }
}
