// 열린 워크플로우와 연속 생성 시간을 고르는 Mac의 메뉴입니다.
package app.remotehub.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.remotehub.model.ComfyFlow
import app.remotehub.model.HubActions

/** 개별 워크플로우 또는 열린 탭 전체를 정한 시간 동안 반복합니다. */
@Composable
internal fun PlanMenu(flows: List<ComfyFlow>, enabled: Boolean, actions: HubActions, onDismiss: () -> Unit) {
    var targetId by rememberSaveable { mutableStateOf<String?>(null) }
    val target = flows.firstOrNull { it.id == targetId }
    PanelSheet("연속 생성", onDismiss) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("무엇을 계속 만들까요?", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            QuietButton("열린 워크플로우를 차례로", { targetId = null }, Modifier.fillMaxWidth(),
                selected = target == null, tint = MaterialTheme.colorScheme.primary)
            flows.forEach { flow ->
                QuietButton(flow.name, { targetId = flow.id }, Modifier.fillMaxWidth(),
                    selected = target?.id == flow.id, tint = MaterialTheme.colorScheme.primary)
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Text("얼마 동안?", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(1, 2, 4, 8, 12).forEach { hours ->
                    QuietButton("${hours}시간", { actions.startPlan(target, hours * 60); onDismiss() }, Modifier.weight(1f),
                        enabled = enabled && flows.isNotEmpty())
                }
            }
        }
    }
}
