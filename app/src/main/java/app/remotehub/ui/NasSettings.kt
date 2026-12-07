// 설정 화면의 NAS 칸: 켜져 있는지 볼 주소와 켜기 신호를 보낼 곳. PC 설정과 따로 저장합니다.
package app.remotehub.ui

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import app.remotehub.model.HubActions
import app.remotehub.model.HubState
import app.remotehub.model.NasConfig

/** 다섯 칸을 고친 뒤 "NAS 설정 저장"을 눌러야 바뀝니다. */
@Composable
internal fun NasSettings(state: HubState, actions: HubActions) {
    var host by rememberSaveable { mutableStateOf(state.nas.host) }
    var lanHost by rememberSaveable { mutableStateOf(state.nas.lanHost) }
    var mac by rememberSaveable { mutableStateOf(state.nas.mac) }
    var relay by rememberSaveable { mutableStateOf(state.nas.relay) }
    var lanRelay by rememberSaveable { mutableStateOf(state.nas.lanRelay) }
    val edited = NasConfig(host.trim(), lanHost.trim(), mac.trim(), relay.trim(), lanRelay.trim())
    SettingsSection("NAS", "NAS가 켜져 있는지 보고, 꺼져 있으면 공유기를 통해 켭니다.") {
        NasField("NAS 주소 (Tailscale)", host) { host = it }
        NasField("NAS 주소 (집 안)", lanHost) { lanHost = it }
        NasField("NAS의 MAC 주소", mac) { mac = it }
        NasField("공유기 주소 (Tailscale)", relay) { relay = it }
        NasField("공유기 주소 (집 안)", lanRelay) { lanRelay = it }
        QuietButton("NAS 설정 저장", { actions.saveNas(edited) }, Modifier.fillMaxWidth(), enabled = edited != state.nas)
    }
}

@Composable
private fun NasField(label: String, value: String, onChange: (String) -> Unit) {
    OutlinedTextField(value, onChange, Modifier.fillMaxWidth(), label = { Text(label) }, singleLine = true)
}
