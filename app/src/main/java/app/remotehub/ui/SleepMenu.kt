// 절전 예약 시각과 취소를 보여 주며, 남은 시간은 화면에 보일 때만 갱신합니다.
package app.remotehub.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.remotehub.model.HubActions
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** 예약 시간을 고르면 PC가 실행하므로 폰 화면을 닫아도 예약은 유지됩니다. */
@Composable
internal fun SleepMenu(atMillis: Long?, enabled: Boolean, actions: HubActions, onDismiss: () -> Unit) {
    PanelSheet("예약 절전", onDismiss) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (atMillis != null) {
                Text(clockTime(atMillis) + "에 절전 예약됨", style = MaterialTheme.typography.bodyMedium)
                QuietButton("예약 취소", { actions.cancelSleep(); onDismiss() }, Modifier.fillMaxWidth(),
                    enabled = enabled, tint = MaterialTheme.colorScheme.error)
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }
            Text(if (atMillis == null) "언제 절전할까요?" else "다른 시간으로 바꾸기",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            listOf(15, 30, 60, 120, 180).forEach { minutes ->
                QuietButton(if (minutes < 60) "${minutes}분 뒤" else "${minutes / 60}시간 뒤",
                    { actions.scheduleSleep(minutes); onDismiss() }, Modifier.fillMaxWidth(), enabled = enabled)
            }
        }
    }
}

/** 예약이 지났다고 화면에서 임의로 지우지 않고 PC의 답을 기다립니다. */
@Composable
internal fun remainingSleep(atMillis: Long?): String? {
    var now by remember(atMillis) { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(atMillis) {
        if (atMillis != null) while (true) { now = System.currentTimeMillis(); delay(1000) }
    }
    if (atMillis == null) return null
    val seconds = ((atMillis - now + 999) / 1000).coerceAtLeast(0)
    return if (seconds == 0L) "예약 확인 중" else if (seconds < 60) "${seconds}초 남음" else "${(seconds + 59) / 60}분 남음"
}

internal fun clockTime(millis: Long): String = SimpleDateFormat("HH:mm", Locale.KOREA).format(Date(millis))
internal fun durationText(seconds: Int): String = "%d:%02d".format(Locale.KOREA, seconds.coerceAtLeast(0) / 60, seconds.coerceAtLeast(0) % 60)
