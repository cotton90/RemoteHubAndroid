// Fold의 커버에는 조작을 모으고, 내부 화면에는 보조 패널 자리를 둡니다.
package app.remotehub.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import app.remotehub.model.HubActions
import app.remotehub.model.HubState
import app.remotehub.model.Reach
import kotlinx.coroutines.delay

/** 화면 크기가 바뀌어도 전원 조작은 항상 같은 왼쪽 영역에 남습니다. */
@Composable
internal fun HubScreen(state: HubState, actions: HubActions, statsOpen: Boolean, onStatsToggle: () -> Unit, onSettings: () -> Unit) {
    var localHint by remember { mutableStateOf<String?>(null) }
    var hintVersion by remember { mutableIntStateOf(0) }
    val showHint: (String) -> Unit = { localHint = it; hintVersion++ }
    LaunchedEffect(hintVersion) {
        if (localHint != null) { delay(3500); localHint = null }
    }
    BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        val wide = maxWidth >= 760.dp
        val shortLandscape = maxWidth > maxHeight * 1.45f
        // Mac처럼 ComfyBox가 PC에서 실행 중일 때만 생성 패널을 보여 준다.
        val hasComfy = state.reach == Reach.Online && state.comfyBox?.running == true && state.device.shortcuts.any { it.isComfyBox }
        // 펼친 화면은 Mac의 오른쪽 서랍을 늘 열어 둔 모습으로 쓴다.
        val sidePanel = wide
        // CPU·램은 상태 패널이 실제로 보이는 동안만 받는다 (펼친 화면은 ComfyBox가 없으면 늘 보인다).
        val statsShown = if (wide) statsOpen || !hasComfy else statsOpen
        DisposableEffect(actions, statsShown) {
            actions.setStatsOpen(statsShown)
            onDispose { actions.setStatsOpen(false) }
        }
        var coverComfyExpanded by rememberSaveable { mutableStateOf(false) }
        var innerComfyExpanded by rememberSaveable { mutableStateOf(true) }
        val comfyExpanded = if (wide) innerComfyExpanded else coverComfyExpanded
        Column(
            Modifier.widthIn(max = if (sidePanel) 1160.dp else if (wide) 820.dp else if (shortLandscape) 960.dp else 520.dp)
                .fillMaxWidth().fillMaxSize()
                .padding(horizontal = if (wide) 24.dp else 12.dp).padding(top = 4.dp, bottom = 16.dp),
        ) {
            Row(Modifier.fillMaxWidth().height(if (shortLandscape) 40.dp else 48.dp), verticalAlignment = Alignment.CenterVertically) {
                Spacer(Modifier.weight(1f))
                if (state.busy != null) IconButton(onClick = actions::cancelBusy) {
                    Icon(Icons.Outlined.Close, contentDescription = "기다리기 중단", Modifier.size(22.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (state.lockEnabled) IconButton(onClick = actions::lockNow) {
                    Icon(Icons.Outlined.Lock, contentDescription = "지금 잠그기", Modifier.size(20.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                IconButton(onClick = onSettings) {
                    Icon(Icons.Outlined.Settings, contentDescription = "설정", Modifier.size(22.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                IconButton(onClick = onStatsToggle, modifier = Modifier.semantics {
                    contentDescription = "PC 상태와 기록"
                    stateDescription = if (statsOpen) "펼쳐짐" else "접힘"
                }) { PulseIcon(if (statsOpen) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant) }
            }
            Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                ControlPanel(state, actions, localHint, showHint, onSettings,
                    Modifier.weight(if (sidePanel) 1.25f else 1f),
                    showComfy = hasComfy && !wide, comfyExpanded = comfyExpanded,
                    onComfyExpanded = { coverComfyExpanded = it })
                if (sidePanel) {
                    SidePanel(state, actions, statsOpen || !hasComfy, hasComfy, comfyExpanded && !statsOpen,
                        onComfyExpanded = { expanded ->
                            innerComfyExpanded = expanded
                            if (expanded && statsOpen) onStatsToggle()
                        }, modifier = Modifier.weight(1f))
                }
            }
        }
        if (!wide && statsOpen) {
            PanelSheet("PC 상태", onStatsToggle) {
                StatusSection(state, actions, Modifier.padding(top = 12.dp), showTitle = false)
            }
        }
    }
}

/** Mac 제목 막대처럼 가는 맥박 선을 그립니다. */
@Composable
private fun PulseIcon(color: Color) {
    Canvas(Modifier.size(22.dp)) {
        val path = Path().apply {
            moveTo(0f, size.height * 0.5f)
            lineTo(size.width * 0.24f, size.height * 0.5f)
            lineTo(size.width * 0.37f, size.height * 0.12f)
            lineTo(size.width * 0.52f, size.height * 0.9f)
            lineTo(size.width * 0.67f, size.height * 0.3f)
            lineTo(size.width * 0.77f, size.height * 0.5f)
            lineTo(size.width, size.height * 0.5f)
        }
        drawPath(path, color, style = Stroke(width = 1.1.dp.toPx(), cap = StrokeCap.Round))
    }
}
