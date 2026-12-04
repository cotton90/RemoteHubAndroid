// CPU·RAM 사용량과 최근 기록은 필요할 때만 펼쳐 봅니다.
package app.remotehub.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.remotehub.model.HubState
import app.remotehub.model.LogEntry
import app.remotehub.model.Reach
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** 상태 패널의 열린 모습만 그리고, 조회 여부는 상위 화면에 맡깁니다. */
@Composable
internal fun StatusSection(state: HubState, expanded: Boolean, onToggle: () -> Unit) {
    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surface) {
        Column(Modifier.fillMaxWidth().animateContentSize()) {
            Row(
                Modifier.fillMaxWidth().clickable(role = Role.Button,
                    onClickLabel = if (expanded) "PC 상태 접기" else "PC 상태 펼치기", onClick = onToggle)
                    .semantics { stateDescription = if (expanded) "펼쳐짐" else "접힘" }.padding(18.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Outlined.Insights, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text("PC 상태와 기록", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Text("CPU · RAM · 최근 동작", style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Icon(if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore, contentDescription = null)
            }
            AnimatedVisibility(expanded) {
                Column(Modifier.padding(start = 18.dp, end = 18.dp, bottom = 18.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    when {
                        state.reach != Reach.Online -> Text("PC에 연결되면 사용량을 볼 수 있어요.",
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        state.stats == null -> Text("사용량을 가져오고 있어요…", style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                        else -> {
                            val stats = state.stats
                            UsageMeter("CPU", stats.cpuPercent.coerceIn(0, 100), "${stats.cpuPercent.coerceIn(0, 100)}%")
                            if (stats.ramTotalMb > 0) {
                                UsageMeter("RAM", stats.ramPercent.coerceIn(0, 100),
                                    String.format(Locale.KOREA, "%.1f / %.1f GB", stats.ramUsedMb / 1024.0, stats.ramTotalMb / 1024.0))
                            } else {
                                Text("RAM 정보를 기다리고 있어요.", style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    RecentLog(state.log)
                }
            }
        }
    }
}

/** 숫자를 보지 않아도 대략적인 사용량을 읽을 수 있는 막대입니다. */
@Composable
private fun UsageMeter(title: String, percent: Int, detail: String) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(title, modifier = Modifier.weight(1f), style = MaterialTheme.typography.labelLarge)
            Text(detail, style = MaterialTheme.typography.labelMedium, fontFamily = FontFamily.Monospace,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        LinearProgressIndicator(progress = { percent / 100f }, modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.primary, trackColor = MaterialTheme.colorScheme.surfaceVariant)
    }
}

/** 최신 항목을 위에 놓고, 오류는 색뿐 아니라 글자로도 구분합니다. */
@Composable
private fun RecentLog(entries: List<LogEntry>) {
    val latest = remember(entries) { entries.sortedByDescending { it.timeMillis }.take(12) }
    val timeFormat = remember { SimpleDateFormat("MM.dd HH:mm", Locale.KOREA) }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("최근 기록", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
        if (latest.isEmpty()) {
            Text("아직 기록이 없어요.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            latest.forEach { entry ->
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Top) {
                    Text(timeFormat.format(Date(entry.timeMillis)), modifier = Modifier.width(78.dp),
                        style = MaterialTheme.typography.labelSmall, fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(if (entry.isError) "오류 · ${entry.text}" else entry.text, modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.bodySmall,
                        color = if (entry.isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}
