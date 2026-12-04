// ComfyBox를 펼쳐도 기본 조작이 화면 밖으로 밀리지 않게 자리를 먼저 확보합니다.
package app.remotehub.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.remotehub.model.HubActions
import app.remotehub.model.HubState

/** 모니터와 전원 타일은 고정하고 ComfyBox만 남은 높이를 씁니다. */
@Composable
internal fun ControlPanel(
    state: HubState, actions: HubActions, hint: String?, onHint: (String) -> Unit,
    onSettings: () -> Unit, modifier: Modifier, large: Boolean,
    showComfy: Boolean, comfyExpanded: Boolean, onComfyExpanded: (Boolean) -> Unit,
) {
    Column(modifier.fillMaxHeight().padding(horizontal = 8.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        PcOverview(state, actions, large)
        PcStatusLine(state, hint, actions, onSettings)
        if (showComfy) {
            ComfyBoxPanel(state, actions, comfyExpanded, onComfyExpanded, Modifier.weight(1f, fill = false))
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 0.5.dp)
        ActionTiles(state, actions, onHint, large = large)
    }
}
