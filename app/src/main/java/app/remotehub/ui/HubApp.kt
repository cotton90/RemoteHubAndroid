// 화면 이동과 상태 패널의 펼침 여부만 보관하고, PC 작업은 HubActions로 보냅니다.
package app.remotehub.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import app.remotehub.model.HubActions
import app.remotehub.model.HubState

/** Activity가 받은 상태를 화면에 연결하는 앱의 입구입니다. */
@Composable
fun HubApp(state: HubState, actions: HubActions) {
    var settingsOpen by rememberSaveable { mutableStateOf(false) }
    var statsOpen by rememberSaveable { mutableStateOf(false) }
    val statsVisible = statsOpen && !settingsOpen && !state.locked

    // 설정이나 잠금 화면 뒤에서 불필요한 CPU·RAM 조회가 계속되지 않게 합니다.
    DisposableEffect(actions, statsVisible) {
        actions.setStatsOpen(statsVisible)
        onDispose { actions.setStatsOpen(false) }
    }
    BackHandler(enabled = settingsOpen && !state.locked) { settingsOpen = false }

    RemoteHubTheme {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Box(Modifier.fillMaxSize().safeDrawingPadding()) {
                when {
                    state.locked -> AppLockScreen(actions::unlock)
                    settingsOpen -> SettingsScreen(
                        state = state,
                        actions = actions,
                        onBack = { settingsOpen = false },
                        onSaved = { settingsOpen = false },
                    )
                    else -> HubScreen(
                        state = state,
                        actions = actions,
                        statsOpen = statsOpen,
                        onStatsToggle = { statsOpen = !statsOpen },
                        onSettings = { settingsOpen = true },
                    )
                }
            }
        }
    }
}
