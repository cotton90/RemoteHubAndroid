// 접었을 때는 한 줄로, 펼쳤을 때는 PC 상태와 조작을 나란히 배치합니다.
package app.remotehub.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.remotehub.model.HubActions
import app.remotehub.model.HubState

/** 창 너비에 맞춰 같은 PC 조작 화면을 재배치합니다. */
@Composable
internal fun HubScreen(
    state: HubState,
    actions: HubActions,
    statsOpen: Boolean,
    onStatsToggle: () -> Unit,
    onSettings: () -> Unit,
) {
    BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        val wide = maxWidth >= 640.dp
        Column(
            modifier = Modifier.widthIn(max = 1080.dp).fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = if (wide) 24.dp else 18.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("RemoteHub", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Text("내 PC, 어디서나", style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                IconButton(onClick = onSettings) {
                    Icon(Icons.Outlined.Settings, contentDescription = "설정")
                }
            }
            if (wide) {
                Row(horizontalArrangement = Arrangement.spacedBy(20.dp), verticalAlignment = Alignment.Top) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        PcOverview(state, actions, onSettings)
                        StatusSection(state, statsOpen, onStatsToggle)
                    }
                    ActionTiles(state, actions, modifier = Modifier.weight(1f))
                }
            } else {
                PcOverview(state, actions, onSettings)
                ActionTiles(state, actions)
                StatusSection(state, statsOpen, onStatsToggle)
            }
        }
    }
}
