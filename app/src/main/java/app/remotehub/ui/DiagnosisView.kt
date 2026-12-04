// 진단은 이 창이 열려 있을 때만 이어 가며 닫으면 동작 계층에 중단을 알립니다.
package app.remotehub.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Error
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.remotehub.model.DiagnosisStep
import app.remotehub.model.HubActions
import app.remotehub.model.HubState

/** 연결 확인의 결과와 다음에 할 일을 읽고 복사하는 창입니다. */
@Composable
internal fun DiagnosisView(state: HubState, actions: HubActions, onDismiss: () -> Unit) {
    DisposableEffect(actions) {
        actions.runDiagnosis()
        onDispose { actions.stopDiagnosis() }
    }
    PanelSheet("연결 문제 확인", onDismiss) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text("PC를 깨우거나 설정을 바꾸지 않습니다.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            if (state.diagnosis.isEmpty()) Text(if (state.diagnosisRunning) "확인하는 중…" else "아직 확인한 항목이 없습니다.", fontSize = 12.sp)
            state.diagnosis.forEach { step ->
                Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                    when (step.state) {
                        DiagnosisStep.State.Checking -> CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                        DiagnosisStep.State.Ok -> Icon(Icons.Filled.CheckCircle, null, Modifier.size(18.dp), tint = Color(0xFF35B75C))
                        DiagnosisStep.State.Warning -> Icon(Icons.Filled.Error, null, Modifier.size(18.dp), tint = TileColors.Restart)
                        DiagnosisStep.State.Failed -> Icon(Icons.Filled.Cancel, null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.error)
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(step.title, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                        Text(step.detail, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        step.fix?.let { Text(it, fontSize = 11.sp,
                            color = if (step.state == DiagnosisStep.State.Failed) MaterialTheme.colorScheme.error else TileColors.Restart) }
                    }
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                QuietButton("다시 확인", actions::runDiagnosis, Modifier.weight(1f), enabled = !state.diagnosisRunning)
                QuietButton("결과 복사", actions::copyDiagnosis, Modifier.weight(1f),
                    enabled = state.diagnosis.isNotEmpty() && !state.diagnosisRunning)
            }
        }
    }
}
