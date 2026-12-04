// 최근 작업은 시간 순서로 읽고, 복사와 삭제는 동작 계층에 맡깁니다.
package app.remotehub.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.remotehub.model.HubActions
import app.remotehub.model.LogEntry
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** 최신 기록부터 보여 주며 오류는 빨간색과 글자로 구분합니다. */
@Composable
internal fun ActivityLogView(entries: List<LogEntry>, actions: HubActions, onDismiss: () -> Unit) {
    val latest = remember(entries) { entries.sortedByDescending { it.timeMillis } }
    val timeFormat = remember { SimpleDateFormat("HH:mm:ss", Locale.KOREA) }
    PanelSheet("최근 기록", onDismiss) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                QuietButton("복사", actions::copyLog, Modifier.weight(1f), enabled = entries.isNotEmpty())
                QuietButton("지우기", actions::clearLog, Modifier.weight(1f), enabled = entries.isNotEmpty(), tint = MaterialTheme.colorScheme.error)
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Text("${entries.size}개", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (latest.isEmpty()) Text("아직 기록이 없습니다", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            latest.forEach { entry ->
                Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                    Text(timeFormat.format(Date(entry.timeMillis)), Modifier.width(62.dp), fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(if (entry.isError) "오류 · " + entry.text else entry.text, Modifier.weight(1f), fontSize = 11.sp, lineHeight = 16.sp,
                        color = if (entry.isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface)
                }
            }
        }
    }
}
