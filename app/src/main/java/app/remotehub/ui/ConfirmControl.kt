// 생성 중단과 종료는 Mac처럼 한 번 더 눌러야 실행되게 합니다.
package app.remotehub.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import kotlinx.coroutines.delay

/** 첫 누름 뒤 4초 안에 다시 눌렀을 때만 명령을 보냅니다. */
@Composable
internal fun ConfirmControl(title: String, enabled: Boolean, modifier: Modifier = Modifier,
    tint: Color = MaterialTheme.colorScheme.onSurface, onConfirm: () -> Unit) {
    var armed by remember { mutableStateOf(false) }
    LaunchedEffect(armed, enabled) {
        if (!enabled) armed = false
        else if (armed) { delay(4000); armed = false }
    }
    QuietButton(if (armed) "정말요? 한 번 더" else title, {
        if (armed) { armed = false; onConfirm() } else armed = true
    }, modifier, enabled = enabled, tint = if (armed) MaterialTheme.colorScheme.error else tint)
}
