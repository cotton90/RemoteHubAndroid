// Mac 창의 배치(모니터와 바로가기 → 물결 → 명령 타일 두 줄)를 화면 크기에 맞는 한 가지 비율로 그립니다.
package app.remotehub.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.remotehub.model.HubActions
import app.remotehub.model.HubState

/** 세로로 긴 화면은 Mac처럼 위아래로, 가로로 낮은 화면은 모니터 옆에 명령 타일을 둡니다. */
@Composable
internal fun ControlPanel(
    state: HubState, actions: HubActions, hint: String?, onHint: (String) -> Unit,
    onSettings: () -> Unit, modifier: Modifier,
    showComfy: Boolean, comfyExpanded: Boolean, onComfyExpanded: (Boolean) -> Unit,
) {
    BoxWithConstraints(modifier.fillMaxHeight(), contentAlignment = Alignment.TopCenter) {
        val low = maxWidth > maxHeight * 1.45f
        val panelHeight = maxHeight
        // 가로와 세로 중 더 빠듯한 쪽에 맞춰 Mac 치수를 통째로 키운다.
        val scale = if (low) minOf(maxHeight.value / 250f, (maxWidth.value - 28f) / (Mac.Monitor + Mac.MonitorGap + Mac.Tile * 2 + Mac.TileGap + 300f))
                    else minOf(maxWidth.value / Mac.Content, maxHeight.value / (Mac.BoardHeight + if (showComfy) 70f else 0f))
        CompositionLocalProvider(LocalMacScale provides scale.coerceIn(0.8f, 2.4f)) {
            val divider = MaterialTheme.colorScheme.outlineVariant
            if (low) {
                Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(28.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.width(mac(Mac.Monitor + Mac.MonitorGap + Mac.Tile * 2 + Mac.TileGap)),
                        verticalArrangement = Arrangement.spacedBy(mac(10f), Alignment.CenterVertically)) {
                        PcOverview(state, actions)
                        PcStatusLine(state, hint, actions, onSettings)
                        if (showComfy) ComfyBoxPanel(state, actions, comfyExpanded, onComfyExpanded,
                            Modifier.heightIn(max = panelHeight * 0.35f))
                    }
                    ActionTiles(state, actions, onHint, Modifier.width(mac(300f)))
                }
            } else {
                Column(Modifier.width(mac(Mac.Content)).fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Spacer(Modifier.weight(0.6f))
                    PcOverview(state, actions)
                    Spacer(Modifier.weight(0.5f).heightIn(min = mac(14f)))
                    PcStatusLine(state, hint, actions, onSettings)
                    Spacer(Modifier.height(mac(10f)))
                    HorizontalDivider(color = divider, thickness = 0.5.dp)
                    Spacer(Modifier.height(mac(13f)))
                    ActionTiles(state, actions, onHint)
                    if (showComfy) {
                        Spacer(Modifier.height(mac(13f)))
                        HorizontalDivider(color = divider, thickness = 0.5.dp)
                        Spacer(Modifier.height(mac(8f)))
                        ComfyBoxPanel(state, actions, comfyExpanded, onComfyExpanded,
                            if (comfyExpanded) Modifier.weight(3f) else Modifier)
                    }
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}
