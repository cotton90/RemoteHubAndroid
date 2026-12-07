// 워크플로우마다 남은 생성 횟수를 보여 주고 숫자를 직접 고칠 수도 있게 합니다.
package app.remotehub.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.remotehub.model.ComfyFlow
import app.remotehub.model.HubActions

/** 서버 응답 전의 빠른 연타도 반영하는 shownRuns를 그대로 보여 줍니다. */
@Composable
internal fun ComfyFlowRow(flow: ComfyFlow, percent: Int, enabled: Boolean, actions: HubActions) {
    var editing by rememberSaveable(flow.id) { mutableStateOf(false) }
    var count by rememberSaveable(flow.id) { mutableStateOf("") }
    val detail = buildList {
        if (flow.asked > 0) add("${flow.got}/${flow.asked} 완료")
        if (flow.running) add("생성 중 ${percent.coerceIn(0, 100)}%")
        else if (flow.queued > 0) add("대기 ${flow.queued}")
        if (flow.averageSeconds > 0) add("개당 " + durationText(flow.averageSeconds))
        if (!flow.live) add("탭 닫힘")
    }.joinToString(" · ").ifEmpty { "아직 만든 적 없음" }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(flow.name, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(detail, fontSize = 11.sp, lineHeight = 15.sp,
                color = if (flow.running) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
        }
        QuietButton("−", { actions.adjustRuns(flow, -1) }, Modifier.width(32.dp), enabled = enabled && flow.shownRuns > 0)
        QuietButton(flow.shownRuns.toString(), { count = flow.shownRuns.toString(); editing = true }, Modifier.width(32.dp),
            enabled = enabled && flow.live)
        QuietButton("+", { actions.adjustRuns(flow, 1) }, Modifier.width(32.dp), enabled = enabled && flow.live && flow.shownRuns < 99)
    }
    if (editing) {
        PanelSheet("남은 생성 횟수", onDismiss = { editing = false }) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(flow.name, style = MaterialTheme.typography.bodySmall)
                OutlinedTextField(count, { count = it }, Modifier.fillMaxWidth(), label = { Text("0~99회") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
                QuietButton("적용", {
                    count.toIntOrNull()?.takeIf { it in 0..99 }?.let { actions.setRuns(flow, it) }
                    editing = false
                }, Modifier.fillMaxWidth(), enabled = enabled && flow.live && count.toIntOrNull()?.let { it in 0..99 } == true)
            }
        }
    }
}
