// Mac과 같은 두 줄(4개 + 3개)의 그림 타일로 PC 명령을 놓습니다.
package app.remotehub.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import app.remotehub.R
import app.remotehub.model.HubActions
import app.remotehub.model.HubState
import app.remotehub.model.PcAction
import app.remotehub.model.Reach

/** 위에는 모니터·불빛·잠금·예약, 아래에는 절전·재시작·종료를 놓습니다. */
@Composable
internal fun ActionTiles(state: HubState, actions: HubActions, onHint: (String) -> Unit, modifier: Modifier = Modifier) {
    val enabled = state.reach == Reach.Online && state.busy == null && state.device.isConfigured
    val lightsDark = if (state.reach == Reach.Online) state.lightsDark else null
    var sleepOpen by rememberSaveable { mutableStateOf(false) }
    val sleepRemaining = remainingSleep(state.sleepAtMillis)
    val gap = Arrangement.spacedBy(mac(Mac.ActionGap))
    Column(modifier.fillMaxWidth(), verticalArrangement = gap) {
        Row(horizontalArrangement = gap) {
            ActionTile(
                title = if (state.monitorOff == true) "PC 모니터 꺼짐" else "PC 모니터 끄기",
                enabled = enabled && state.monitorOff != true, tint = TileColors.Monitor,
                modifier = Modifier.weight(1f), onClick = { actions.run(PcAction.MonitorOff) },
            ) { Glyph(Icons.Rounded.VisibilityOff) }
            ActionTile(
                title = when (lightsDark) { true -> "본체 불빛 켜기"; false -> "본체 불빛 끄기"; null -> "본체 불빛" },
                enabled = enabled,
                tint = if (lightsDark == false) TileColors.LightsOn else TileColors.LightsOff,
                description = when (lightsDark) { true -> "꺼짐, 누르면 켜기"; false -> "켜짐, 누르면 끄기"; null -> "상태 모름, 누르면 끄기" },
                modifier = Modifier.weight(1f), onClick = { actions.setLights(dark = lightsDark != true) },
            ) {
                if (lightsDark == null) Glyph(Icons.AutoMirrored.Rounded.HelpOutline)
                else Glyph(if (lightsDark) R.drawable.glyph_lights_off else R.drawable.glyph_lights_on)
            }
            ActionTile(
                title = if (state.screenLocked == true) "PC 화면 잠김" else "PC 화면 잠그기",
                enabled = enabled && state.screenLocked != true, tint = TileColors.Lock,
                modifier = Modifier.weight(1f), onClick = actions::lockPc,
            ) { Glyph(R.drawable.glyph_lock) }
            ActionTile(
                title = "예약 절전", description = sleepRemaining?.let { "예약 절전, $it" } ?: "예약 절전",
                caption = sleepRemaining, enabled = enabled,
                tint = Color(0xFF2DBEC7), modifier = Modifier.weight(1f), onClick = { sleepOpen = true },
            ) { Glyph(Icons.Rounded.Timer, small = sleepRemaining != null) }
        }
        Row(horizontalArrangement = gap) {
            ActionTile(
                title = "절전", enabled = enabled, tint = TileColors.Sleep,
                modifier = Modifier.weight(1f), onClick = { actions.run(PcAction.Sleep) },
            ) { Glyph(Icons.Rounded.Bedtime) }
            HoldActionTile(
                title = "재시작", enabled = enabled, tint = TileColors.Restart,
                modifier = Modifier.weight(1f),
                onShortPress = { onHint("재시작하려면 1초 동안 길게 눌러 주세요.") },
                onHeld = { actions.run(PcAction.Restart) },
            ) { Glyph(Icons.Rounded.Refresh) }
            HoldActionTile(
                title = "종료", enabled = enabled, tint = TileColors.Shutdown,
                modifier = Modifier.weight(1f),
                onShortPress = { onHint("종료하려면 1초 동안 길게 눌러 주세요.") },
                onHeld = { actions.run(PcAction.Shutdown) },
            ) { Glyph(Icons.Rounded.PowerSettingsNew) }
        }
    }
    if (sleepOpen) SleepMenu(state.sleepAtMillis, enabled, actions, onDismiss = { sleepOpen = false })
}

/** 타일 가운데의 흰 그림. 글자가 함께 들어갈 때는 조금 줄입니다. */
@Composable
private fun Glyph(image: ImageVector, small: Boolean = false) =
    Icon(image, contentDescription = null, Modifier.size(mac(if (small) Mac.ActionIcon * 0.8f else Mac.ActionIcon)), tint = Color.White)

@Composable
private fun Glyph(resource: Int) =
    Icon(painterResource(resource), contentDescription = null, Modifier.size(mac(Mac.ActionIcon)), tint = Color.White)
