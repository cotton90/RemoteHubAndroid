// 앱 잠금은 저장 버튼과 별개로 적용하고, 본인 확인 결과는 Hub의 상태를 기다립니다.
package app.remotehub.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import app.remotehub.model.HubActions
import app.remotehub.model.HubState

private val LockDelays = listOf(
    0 to "나가면 바로", 1 to "1분 뒤", 5 to "5분 뒤", 10 to "10분 뒤",
    30 to "30분 뒤", -1 to "앱을 새로 켤 때만",
)

/** 잠금 사용 여부와 다시 잠글 시간을 기존 설정 묶음 안에 보여 줍니다. */
@Composable
internal fun AppLockSettings(state: HubState, actions: HubActions) {
    var menuOpen by rememberSaveable(state.lockEnabled) { mutableStateOf(false) }
    val delayLabel = LockDelays.firstOrNull { it.first == state.lockAfterMinutes }?.second
        ?: "${state.lockAfterMinutes}분 뒤"
    SettingsSection("앱 잠금", "잠금 설정은 저장을 누르지 않아도 바로 적용돼요.") {
        Row(
            Modifier.fillMaxWidth().toggleable(
                value = state.lockEnabled, role = Role.Switch, onValueChange = actions::setLockEnabled,
            ),
            horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("앱 잠금 사용", style = MaterialTheme.typography.bodyLarge)
                Text("끄면 앱을 열 때 지문을 묻지 않아요.", style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Switch(checked = state.lockEnabled, onCheckedChange = null)
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("자동 잠금", Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = if (state.lockEnabled) 1f else 0.38f))
            Box {
                TextButton(onClick = { menuOpen = true }, enabled = state.lockEnabled) {
                    Text(delayLabel)
                    Icon(Icons.Outlined.ExpandMore, contentDescription = null)
                }
                DropdownMenu(expanded = menuOpen && state.lockEnabled, onDismissRequest = { menuOpen = false }) {
                    LockDelays.forEach { (minutes, label) ->
                        DropdownMenuItem(
                            text = { Text(label) },
                            onClick = { menuOpen = false; actions.setLockAfter(minutes) },
                            enabled = state.lockEnabled,
                            trailingIcon = {
                                if (state.lockAfterMinutes == minutes) Icon(Icons.Outlined.Check, contentDescription = "선택됨")
                            },
                        )
                    }
                }
            }
        }
    }
}
