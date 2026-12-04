// 화면·불빛·전원 명령을 배치하며, 알 수 없는 상태를 켜짐이나 꺼짐으로 단정하지 않습니다.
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
import androidx.compose.material.icons.outlined.DesktopAccessDisabled
import androidx.compose.material.icons.outlined.PowerSettingsNew
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.remotehub.R
import app.remotehub.model.HubActions
import app.remotehub.model.HubState
import app.remotehub.model.PcAction
import app.remotehub.model.Reach
import kotlinx.coroutines.delay

/** 현재 상태를 보여 주는 여섯 타일을 통해 PC 명령을 전달합니다. */
@Composable
internal fun ActionTiles(state: HubState, actions: HubActions, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val enabled = state.reach == Reach.Online && state.busy == null && state.device.isConfigured
    val lightsDark = if (state.reach == Reach.Online) state.lightsDark else null
    val lightAccent = if (lightsDark == false) colors.tertiary else colors.onSurfaceVariant
    var holdHint by remember { mutableStateOf<String?>(null) }
    var hintVersion by remember { mutableIntStateOf(0) }
    val hintFor: (PcAction) -> Unit = {
        holdHint = "${it.label}하려면 1초 동안 길게 눌러 주세요."
        hintVersion++
    }
    LaunchedEffect(hintVersion) {
        if (holdHint != null) {
            delay(3500)
            holdHint = null
        }
    }

    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("PC 조작", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            ActionTile(
                title = if (state.monitorOff == true) "PC 모니터 꺼짐" else "모니터 끄기",
                subtitle = if (state.monitorOff == true) "이미 꺼져 있어요" else "실제 화면만 끄기",
                enabled = enabled && state.monitorOff != true,
                accent = colors.primary,
                modifier = Modifier.weight(1f).fillMaxHeight(),
                onClick = { actions.run(PcAction.MonitorOff) },
            ) { Icon(Icons.Outlined.DesktopAccessDisabled, contentDescription = null, Modifier.size(26.dp), tint = colors.primary) }
            ActionTile(
                title = "본체 불빛",
                subtitle = when (lightsDark) { true -> "꺼짐 · 켜기"; false -> "켜짐 · 끄기"; null -> "상태 모름 · 끄기" },
                enabled = enabled,
                accent = lightAccent,
                modifier = Modifier.weight(1f).fillMaxHeight(),
                container = if (lightsDark == false) colors.tertiaryContainer else colors.surface,
                onClick = { actions.setLights(dark = lightsDark != true) },
            ) {
                if (lightsDark == null) {
                    Icon(Icons.AutoMirrored.Outlined.HelpOutline, contentDescription = null, Modifier.size(26.dp), tint = lightAccent)
                } else {
                    Icon(painterResource(if (lightsDark) R.drawable.glyph_lights_off else R.drawable.glyph_lights_on),
                        contentDescription = null, Modifier.size(28.dp), tint = lightAccent)
                }
            }
        }
        Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            ActionTile(
                title = if (state.screenLocked == true) "PC 화면 잠김" else "PC 화면 잠그기",
                subtitle = when (state.screenLocked) { true -> "이미 잠겨 있어요"; false -> "Windows 잠금"; null -> "상태 모름 · 잠그기" },
                enabled = enabled && state.screenLocked != true,
                accent = colors.tertiary,
                modifier = Modifier.weight(1f).fillMaxHeight(),
                onClick = actions::lockPc,
            ) { Icon(painterResource(R.drawable.glyph_lock), contentDescription = null, Modifier.size(27.dp), tint = colors.tertiary) }
            ActionTile(
                title = "절전", subtitle = "작업을 남겨 두고 쉬기", enabled = enabled, accent = colors.primary,
                modifier = Modifier.weight(1f).fillMaxHeight(), onClick = { actions.run(PcAction.Sleep) },
            ) { Icon(Icons.Outlined.Bedtime, contentDescription = null, Modifier.size(26.dp), tint = colors.primary) }
        }
        Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            HoldActionTile(
                title = "재시작", enabled = enabled, accent = colors.tertiary,
                modifier = Modifier.weight(1f).fillMaxHeight(),
                onShortPress = { hintFor(PcAction.Restart) }, onHeld = { actions.run(PcAction.Restart) },
            ) { Icon(Icons.Outlined.RestartAlt, contentDescription = null, Modifier.size(27.dp), tint = colors.tertiary) }
            HoldActionTile(
                title = "종료", enabled = enabled, accent = colors.error,
                modifier = Modifier.weight(1f).fillMaxHeight(),
                onShortPress = { hintFor(PcAction.Shutdown) }, onHeld = { actions.run(PcAction.Shutdown) },
            ) { Icon(Icons.Outlined.PowerSettingsNew, contentDescription = null, Modifier.size(27.dp), tint = colors.error) }
        }
        Text(holdHint ?: "재시작·종료는 길게 눌러 실행해요.",
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            style = MaterialTheme.typography.bodySmall,
            color = if (holdHint == null) colors.onSurfaceVariant else colors.primary)
    }
}
