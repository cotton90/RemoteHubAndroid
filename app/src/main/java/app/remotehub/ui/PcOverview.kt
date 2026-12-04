// Mac처럼 모니터 그림 왼쪽, 바로가기 격자 오른쪽을 유지합니다.
package app.remotehub.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.remotehub.R
import app.remotehub.model.HubActions
import app.remotehub.model.HubState
import app.remotehub.model.Reach

/** 모니터 그림에서 전원 확인을 열고, 옆의 작은 타일로 앱을 엽니다. */
@Composable
internal fun PcOverview(state: HubState, actions: HubActions, large: Boolean = false) {
    val online = state.reach == Reach.Online
    val configured = state.device.isConfigured
    val canAsk = configured && state.reach != Reach.Unknown && state.busy == null
    val art = when {
        state.busy != null || state.reach == Reach.Unknown -> R.drawable.pc_loading
        online -> R.drawable.pc_on
        else -> R.drawable.pc_off
    }
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val pictureSize = (maxWidth - if (large) 158.dp else 130.dp).coerceIn(120.dp, if (large) 286.dp else 212.dp)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(pictureSize)
                    .then(if (canAsk) Modifier.clickable(role = Role.Button,
                        onClickLabel = if (online) "PC 끄기 확인" else "PC 켜기 확인", onClick = actions::askPower) else Modifier)
                    .semantics {
                        contentDescription = when {
                            canAsk -> if (online) "PC 켜져 있음, 누르면 끌지 묻습니다" else "PC 꺼짐, 누르면 켤지 묻습니다"
                            state.busy != null -> state.busy
                            online -> "PC 켜져 있음"
                            else -> "PC 상태 확인 중"
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                Image(painterResource(art), contentDescription = null,
                    modifier = Modifier.size(pictureSize).alpha(if (state.reach == Reach.Unknown && state.busy == null) 0.55f else 1f),
                    contentScale = ContentScale.Fit)
                if (state.busy != null || (configured && state.reach == Reach.Unknown)) {
                    CircularProgressIndicator(Modifier.size(24.dp).offset(y = -(pictureSize * 0.09f)),
                        color = Color.White, strokeWidth = 2.5.dp)
                }
            }
            ShortcutGrid(state, actions, large)
        }
    }
}
