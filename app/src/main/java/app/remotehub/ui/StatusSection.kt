// Mac의 옆 패널처럼 PC 수치와 필요할 때 여는 진단·기록 도구를 모읍니다.
package app.remotehub.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.remotehub.model.HubActions
import app.remotehub.model.HubState
import app.remotehub.model.Reach
import java.util.Locale

/** CPU·램은 열린 동안만 받고 GPU는 버튼을 눌렀을 때만 측정합니다. */
@Composable
internal fun StatusSection(state: HubState, actions: HubActions, modifier: Modifier = Modifier, showTitle: Boolean = true) {
    var diagnosisOpen by rememberSaveable { mutableStateOf(false) }
    var logOpen by rememberSaveable { mutableStateOf(false) }
    val online = state.reach == Reach.Online
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        if (showTitle) Text("PC 상태", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("연결", fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(if (online) state.latencyMs?.let { "${it}ms" } ?: "–" else "오프라인", fontSize = 14.sp)
        }
        val stats = state.stats
        if (online) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("가동 시간", fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(stats?.bootedAtMillis?.let(::uptime) ?: "–", fontSize = 14.sp)
        }
        when {
            !online -> Text("PC가 꺼져 있거나 연결할 수 없습니다. 아래 연결 진단으로 확인할 수 있습니다.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            stats == null -> Text("불러오는 중…", fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            else -> {
                UsageMeter("CPU", stats.cpuPercent, null, 60, 85)
                if (stats.ramTotalMb > 0) UsageMeter("램", stats.ramPercent,
                    String.format(Locale.KOREA, "%.1f / %.1f GB", stats.ramUsedMb / 1024.0, stats.ramTotalMb / 1024.0), 75, 90)
            }
        }
        if (online) {
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("그래픽카드", Modifier.weight(1f), fontSize = 14.sp)
                    TextButton(onClick = actions::measureGpu, enabled = !state.gpuMeasuring && state.busy == null) {
                        Text(if (state.gpuMeasuring) "측정 중…" else "측정", fontSize = 13.sp)
                    }
                }
                val gpu = state.gpu
                if (gpu != null) {
                    Text(listOfNotNull("${gpu.usage}%", "${gpu.temperature}°C", gpu.fan?.let { "팬 ${it}%" },
                        gpu.watts?.let { String.format(Locale.KOREA, "%.0f W", it) }).joinToString(" · "),
                        fontSize = 14.sp, fontWeight = FontWeight.Medium)
                    Text(clockTime(gpu.atMillis) + "에 측정", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else Text("누를 때만 측정합니다. 측정하면 팬이 잠깐 돌 수 있습니다.",
                    fontSize = 13.sp, lineHeight = 19.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 0.5.dp)
        QuietButton("연결 진단", { diagnosisOpen = true }, Modifier.fillMaxWidth())
        QuietButton("최근 기록", { logOpen = true }, Modifier.fillMaxWidth())
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 0.5.dp)
        NasPowerRow(state, actions)
    }
    if (diagnosisOpen) DiagnosisView(state, actions, onDismiss = { diagnosisOpen = false })
    if (logOpen) ActivityLogView(state.log, actions, onDismiss = { logOpen = false })
}

/** 켜진 지 얼마나 됐는지: "12분", "3시간 5분", "2일 4시간" */
private fun uptime(bootedAtMillis: Long): String {
    val minutes = ((System.currentTimeMillis() - bootedAtMillis) / 60_000).coerceAtLeast(0)
    return when {
        minutes < 60 -> "${minutes}분"
        minutes < 60 * 24 -> "${minutes / 60}시간 ${minutes % 60}분"
        else -> "${minutes / 1440}일 ${minutes % 1440 / 60}시간"
    }
}

/** Mac처럼 사용량이 높아지면 막대 색을 바꿉니다. */
@Composable
private fun UsageMeter(title: String, percent: Int, detail: String?, warn: Int, hot: Int) {
    val color = if (percent >= hot) TileColors.Shutdown else if (percent >= warn) TileColors.Restart else Color(0xFF35B75C)
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(title, fontSize = 14.sp)
            Text("${percent.coerceIn(0, 100)}%", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        }
        ProgressMeter(percent.coerceIn(0, 100) / 100f, color)
        if (detail != null) Text(detail, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
