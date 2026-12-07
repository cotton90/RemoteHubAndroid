// NAS 상태와 켜기 버튼을 상태 패널 맨 아래에 작게 모읍니다. PC가 꺼져 있어도 쓸 수 있습니다.
package app.remotehub.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.remotehub.model.HubActions
import app.remotehub.model.HubState
import app.remotehub.model.Reach

/** 켜는 것만 합니다. 켜져 있을 때는 버튼을 두지 않습니다 (끄는 것은 NAS 쪽에서 합니다). */
@Composable
internal fun NasPowerRow(state: HubState, actions: HubActions) {
    val online = state.nasReach == Reach.Online
    val text = state.nasBusy ?: when (state.nasReach) { Reach.Online -> "켜져 있음"; Reach.Offline -> "꺼져 있음"; Reach.Unknown -> "확인 중" }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(Icons.Rounded.Storage, contentDescription = null, Modifier.size(20.dp),
            tint = if (online) TileColors.Nas else MaterialTheme.colorScheme.onSurfaceVariant)
        Text("NAS", fontSize = 14.sp)
        Text(text, Modifier.weight(1f), fontSize = 13.sp, textAlign = TextAlign.End, maxLines = 1, overflow = TextOverflow.Ellipsis,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (!online) QuietButton("켜기", actions::askNasWake, enabled = state.nasBusy == null)
    }
}
