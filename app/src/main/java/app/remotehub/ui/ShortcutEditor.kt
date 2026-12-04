// 바로가기의 이름과 여는 곳을 편집하며 실제 저장과 삭제는 동작 계층에 맡깁니다.
package app.remotehub.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.remotehub.model.HubActions
import app.remotehub.model.Shortcut
import java.util.UUID

/** 새 바로가기 추가와 기존 바로가기 편집을 같은 화면에서 처리합니다. */
@Composable
internal fun ShortcutEditor(shortcut: Shortcut?, actions: HubActions, onDismiss: () -> Unit) {
    val id = rememberSaveable(shortcut?.id) { shortcut?.id ?: UUID.randomUUID().toString() }
    var name by rememberSaveable(id) { mutableStateOf(shortcut?.name.orEmpty()) }
    var path by rememberSaveable(id) { mutableStateOf(shortcut?.path.orEmpty()) }
    var confirmDelete by rememberSaveable(id) { mutableStateOf(false) }
    PanelSheet(if (shortcut == null) "바로가기 추가" else "바로가기 편집", onDismiss) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedTextField(name, { name = it }, Modifier.fillMaxWidth(), label = { Text("이름") }, singleLine = true)
            OutlinedTextField(path, { path = it }, Modifier.fillMaxWidth(), label = { Text("경로 또는 주소") }, singleLine = true)
            Text("PC 프로그램의 경로, http(s) 웹 주소, 또는 app:패키지이름을 넣으세요. app:ugreen은 이 폰의 UGREEN NAS 앱을 엽니다.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (shortcut != null) {
                    QuietButton("삭제", { confirmDelete = true }, Modifier.weight(1f), tint = MaterialTheme.colorScheme.error)
                }
                QuietButton("저장", {
                    actions.saveShortcut(Shortcut(id, name.trim(), path.trim()))
                    onDismiss()
                }, Modifier.weight(1f), enabled = name.isNotBlank() && path.isNotBlank(), tint = MaterialTheme.colorScheme.primary)
            }
        }
    }
    if (confirmDelete && shortcut != null) {
        AlertDialog(onDismissRequest = { confirmDelete = false }, title = { Text("'" + name + "' 삭제") },
            text = { Text("이 바로가기를 지울까요? PC의 프로그램은 지워지지 않습니다.") },
            confirmButton = { TextButton(onClick = { actions.deleteShortcut(shortcut); onDismiss() }) { Text("삭제") } },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("취소") } })
    }
}
