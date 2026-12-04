// PC 그림, 원격 접속·NAS 바로가기, 현재 연결 안내를 한 카드에 모읍니다.
package app.remotehub.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DesktopWindows
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.PowerSettingsNew
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.remotehub.R
import app.remotehub.model.HubActions
import app.remotehub.model.HubState
import app.remotehub.model.Reach

/** PC의 전원 상태를 보여 주고 원격 화면과 NAS를 여는 카드입니다. */
@Composable
internal fun PcOverview(state: HubState, actions: HubActions, onSettings: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val online = state.reach == Reach.Online
    val configured = state.device.isConfigured
    val canWake = configured && state.reach == Reach.Offline && state.busy == null
    val art = when {
        state.busy != null || state.reach == Reach.Unknown -> R.drawable.pc_loading
        online -> R.drawable.pc_on
        else -> R.drawable.pc_off
    }
    val reachText = when {
        !configured -> "설정 필요"
        state.busy != null -> "작업 중"
        online -> "온라인"
        state.reach == Reach.Offline -> "오프라인"
        else -> "확인 중"
    }
    Surface(shape = MaterialTheme.shapes.large, color = colors.surface) {
        Column(
            Modifier.fillMaxWidth().padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(state.device.title.ifBlank { "내 PC" }, modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold,
                    maxLines = 2, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.width(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(Modifier.size(7.dp).background(if (online) colors.primary else colors.outline, CircleShape))
                    Text(reachText, style = MaterialTheme.typography.labelMedium,
                        color = if (online) colors.primary else colors.onSurfaceVariant)
                }
            }
            Column(
                Modifier.fillMaxWidth()
                    .then(if (canWake) Modifier.clickable(role = Role.Button, onClickLabel = "PC 켜기", onClick = actions::powerOn) else Modifier)
                    .semantics(mergeDescendants = true) {
                        contentDescription = if (canWake) "PC 꺼짐, 눌러서 켜기" else "PC $reachText"
                    },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(Modifier.size(208.dp), contentAlignment = Alignment.Center) {
                    Image(painterResource(art), contentDescription = null,
                        modifier = Modifier.size(208.dp).alpha(if (state.reach == Reach.Unknown && state.busy == null) 0.6f else 1f),
                        contentScale = ContentScale.Fit)
                    if (state.busy != null || (configured && state.reach == Reach.Unknown)) {
                        CircularProgressIndicator(Modifier.size(26.dp).offset(y = (-19).dp),
                            color = Color.White, strokeWidth = 2.5.dp)
                    }
                }
                if (canWake) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        Icon(Icons.Outlined.PowerSettingsNew, contentDescription = null, Modifier.size(16.dp), tint = colors.primary)
                        Text("그림을 눌러 PC 켜기", style = MaterialTheme.typography.labelMedium, color = colors.primary)
                    }
                } else {
                    Image(painterResource(R.drawable.deco_wave), contentDescription = null,
                        modifier = Modifier.width(172.dp).height(18.dp).alpha(if (online) 0.8f else 0.25f))
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                if (configured) {
                    Button(onClick = actions::openRemoteDesktop, modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                        enabled = online && state.busy == null) {
                        Icon(Icons.Outlined.DesktopWindows, contentDescription = null, Modifier.size(20.dp))
                        Spacer(Modifier.width(7.dp))
                        Text("원격 접속")
                    }
                } else {
                    Button(onClick = onSettings, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) { Text("PC 설정하기") }
                }
                FilledTonalButton(
                    onClick = actions::openNas,
                    modifier = Modifier.heightIn(min = 48.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = Color(0xFFD1EFD9), contentColor = Color(0xFF185B32),
                    ),
                ) {
                    Icon(Icons.Outlined.Storage, contentDescription = null, Modifier.size(20.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("NAS")
                }
            }
            PcMessage(state, actions::dismissError)
        }
    }
}

/** 연결 문제를 전원 꺼짐으로 단정하지 않고, 다음에 할 일을 짧게 알려 줍니다. */
@Composable
private fun PcMessage(state: HubState, onDismissError: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val text = state.error ?: state.busy ?: state.hint ?: when {
        !state.device.isConfigured -> "설정에서 PC 주소와 Windows 사용자 이름을 입력하세요."
        state.tailscaleOff -> "이 폰의 Tailscale을 켜야 PC에 연결할 수 있어요."
        state.reach == Reach.Online -> "PC 켜져 있음"
        state.reach == Reach.Offline -> "PC가 꺼져 있거나 연결할 수 없어요."
        else -> "PC 상태를 확인하고 있어요."
    }
    val warning = state.error != null || state.tailscaleOff
    Surface(
        modifier = Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite },
        shape = MaterialTheme.shapes.small,
        color = if (state.error != null) colors.errorContainer else colors.surfaceVariant.copy(alpha = 0.55f),
    ) {
        Row(Modifier.padding(start = 10.dp, end = if (state.error == null) 10.dp else 0.dp, top = 7.dp, bottom = 7.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(if (warning) Icons.Outlined.WarningAmber else Icons.Outlined.Info, contentDescription = null,
                modifier = Modifier.size(17.dp), tint = if (state.error != null) colors.onErrorContainer else colors.onSurfaceVariant)
            Text(text, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall,
                color = if (state.error != null) colors.onErrorContainer else colors.onSurfaceVariant,
                textAlign = TextAlign.Start)
            if (state.error != null) {
                IconButton(onClick = onDismissError) {
                    Icon(Icons.Outlined.Close, contentDescription = "오류 안내 닫기", Modifier.size(18.dp), tint = colors.onErrorContainer)
                }
            }
        }
    }
}
