// Mac과 같은 두 줄 배치를 유지하며 색과 그림으로 현재 상태를 보여 줍니다.
package app.remotehub.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.PowerSettingsNew
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import app.remotehub.R
import app.remotehub.model.HubActions
import app.remotehub.model.HubState
import app.remotehub.model.PcAction
import app.remotehub.model.Reach

/** 위에는 화면·불빛·잠금·예약, 아래에는 전원 명령을 놓습니다. */
@Composable
internal fun ActionTiles(state: HubState, actions: HubActions, onHint: (String) -> Unit, modifier: Modifier = Modifier, large: Boolean = false) {
    val enabled = state.reach == Reach.Online && state.busy == null && state.device.isConfigured
    val lightsDark = if (state.reach == Reach.Online) state.lightsDark else null
    var sleepOpen by rememberSaveable { mutableStateOf(false) }
    val sleepRemaining = remainingSleep(state.sleepAtMillis)
    val iconSize = if (large) 32.dp else 26.dp
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            ActionTile(
                large = large,
                title = if (state.monitorOff == true) "PC 모니터\n꺼짐" else "모니터 끄기",
                enabled = enabled && state.monitorOff != true, tint = TileColors.Monitor,
                modifier = Modifier.weight(1f).fillMaxHeight(), onClick = { actions.run(PcAction.MonitorOff) },
            ) { Icon(Icons.Outlined.VisibilityOff, contentDescription = null, Modifier.size(iconSize), tint = Color.White) }
            ActionTile(
                large = large,
                title = "본체 불빛", enabled = enabled,
                tint = if (lightsDark == false) TileColors.LightsOn else TileColors.LightsOff,
                description = when (lightsDark) { true -> "꺼짐, 누르면 켜기"; false -> "켜짐, 누르면 끄기"; null -> "상태 모름, 누르면 끄기" },
                modifier = Modifier.weight(1f).fillMaxHeight(), onClick = { actions.setLights(dark = lightsDark != true) },
            ) {
                if (lightsDark == null) {
                    Icon(Icons.AutoMirrored.Outlined.HelpOutline, contentDescription = null, Modifier.size(iconSize), tint = Color.White)
                } else {
                    Icon(painterResource(if (lightsDark) R.drawable.glyph_lights_off else R.drawable.glyph_lights_on),
                        contentDescription = null, Modifier.size(iconSize), tint = Color.White)
                }
            }
            ActionTile(
                large = large,
                title = if (state.screenLocked == true) "PC 화면\n잠김" else "PC 화면\n잠그기",
                enabled = enabled && state.screenLocked != true, tint = TileColors.Lock,
                modifier = Modifier.weight(1f).fillMaxHeight(), onClick = actions::lockPc,
            ) { Icon(painterResource(R.drawable.glyph_lock), contentDescription = null, Modifier.size(iconSize), tint = Color.White) }
            ActionTile(
                large = large,
                title = sleepRemaining?.let { "예약 절전\n$it" } ?: "예약 절전", enabled = enabled,
                tint = Color(0xFF2DBEC7), modifier = Modifier.weight(1f).fillMaxHeight(), onClick = { sleepOpen = true },
            ) { Icon(Icons.Outlined.Timer, contentDescription = null, Modifier.size(iconSize), tint = Color.White) }
        }
        Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            ActionTile(
                large = large,
                title = "절전", enabled = enabled, tint = TileColors.Sleep,
                modifier = Modifier.weight(1f).fillMaxHeight(), onClick = { actions.run(PcAction.Sleep) },
            ) { Icon(Icons.Outlined.Bedtime, contentDescription = null, Modifier.size(iconSize), tint = Color.White) }
            HoldActionTile(
                large = large,
                title = "재시작", enabled = enabled, tint = TileColors.Restart,
                modifier = Modifier.weight(1f).fillMaxHeight(),
                onShortPress = { onHint("재시작하려면 1초 동안 길게 눌러 주세요.") },
                onHeld = { actions.run(PcAction.Restart) },
            ) { Icon(Icons.Outlined.RestartAlt, contentDescription = null, Modifier.size(iconSize), tint = Color.White) }
            HoldActionTile(
                large = large,
                title = "종료", enabled = enabled, tint = TileColors.Shutdown,
                modifier = Modifier.weight(1f).fillMaxHeight(),
                onShortPress = { onHint("종료하려면 1초 동안 길게 눌러 주세요.") },
                onHeld = { actions.run(PcAction.Shutdown) },
            ) { Icon(Icons.Outlined.PowerSettingsNew, contentDescription = null, Modifier.size(iconSize), tint = Color.White) }
        }
    }
    if (sleepOpen) SleepMenu(state.sleepAtMillis, enabled, actions, onDismiss = { sleepOpen = false })
}
