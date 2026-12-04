// 입력 중인 설정은 초안으로 두고, 저장과 복사는 HubActions에 맡깁니다.
package app.remotehub.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import app.remotehub.model.HubActions
import app.remotehub.model.HubState

/** PC 주소를 편집하고, 이 폰을 등록할 공개 키와 설정 스크립트를 복사합니다. */
@Composable
internal fun SettingsScreen(state: HubState, actions: HubActions, onBack: () -> Unit, onSaved: () -> Unit) {
    val device = state.device
    var name by rememberSaveable(device) { mutableStateOf(device.name) }
    var host by rememberSaveable(device) { mutableStateOf(device.host) }
    var mac by rememberSaveable(device) { mutableStateOf(device.mac) }
    var port by rememberSaveable(device) { mutableStateOf(device.port.toString()) }
    var username by rememberSaveable(device) { mutableStateOf(device.username) }
    var relay by rememberSaveable(device) { mutableStateOf(device.wolRelay) }
    val portNumber = port.toIntOrNull()
    val portValid = portNumber != null && portNumber in 1..65535
    val canSave = host.isNotBlank() && username.isNotBlank() && portValid && state.busy == null
    val key = state.publicKey?.takeIf { it.isNotBlank() }
    val save: () -> Unit = {
        if (canSave) {
            actions.saveDevice(device.copy(name = name.trim(), host = host.trim(), mac = mac.trim(),
                port = portNumber, username = username.trim(), wolRelay = relay.trim()))
            onSaved()
        }
    }
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(Modifier.widthIn(max = 720.dp).fillMaxWidth().fillMaxHeight()) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "돌아가기") }
                Text("설정", Modifier.weight(1f), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                TextButton(onClick = save, enabled = canSave) { Text("저장") }
            }
            Column(
                Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 18.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                val message = state.error ?: state.hint
                if (message != null) {
                    Text(message, Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite },
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (state.error != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary)
                }
                SettingsSection("내 PC", "PC 주소와 Windows 사용자 이름을 입력하면 저장할 수 있어요.") {
                    SettingsField("이름", name, { name = it }, "앱에서 부를 이름이에요. 예: OMEN")
                    SettingsField("PC 주소", host, { host = it }, "Tailscale에 보이는 PC의 주소나 이름을 넣으세요.", KeyboardType.Uri)
                    SettingsField("Windows 사용자 이름", username, { username = it }, "PC에서 쓰는 계정 이름이에요. 암호를 넣는 곳은 아니에요.")
                    SettingsField("원격 데스크톱 포트", port, { port = it },
                        if (portValid) "보통 3389를 사용해요." else "1~65535 사이의 숫자를 입력하세요.",
                        KeyboardType.Number, isError = !portValid)
                }
                SettingsSection("PC 켜기", "꺼진 PC를 켜려면 아래 정보도 필요해요.") {
                    SettingsField("MAC 주소", mac, { mac = it }, "PC 유선 랜카드의 주소예요. 예: AA:BB:CC:DD:EE:FF", KeyboardType.Ascii)
                    SettingsField("공유기 주소", relay, { relay = it }, "집 밖에서 켜기 신호를 대신 보낼 공유기의 Tailscale 주소예요.", KeyboardType.Uri)
                    if (state.busy != null) {
                        Text("PC 작업이 끝나면 설정을 저장할 수 있어요.", style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                SettingsSection("이 폰의 키", "이 공개 키를 PC와 공유기에 등록하면 암호를 매번 입력하지 않아도 돼요.") {
                    Surface(shape = MaterialTheme.shapes.small, color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)) {
                        Text(key ?: "이 폰의 키를 준비하고 있어요…", Modifier.fillMaxWidth().padding(12.dp),
                            style = MaterialTheme.typography.bodySmall, fontFamily = if (key != null) FontFamily.Monospace else FontFamily.Default,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    OutlinedButton(onClick = actions::copyPublicKey, enabled = key != null, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Outlined.ContentCopy, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("공개 키 복사")
                    }
                    Text("아래 스크립트를 PC의 관리자 권한 PowerShell에 붙여 넣어 한 번 실행하세요. 이 폰의 키를 PC에 추가해요.",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Button(onClick = actions::copySetupScript, enabled = key != null, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Outlined.ContentCopy, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("PC 설정 스크립트 복사")
                    }
                }
            }
        }
    }
}

/** 설명과 입력란을 묶어 설정의 목적이 먼저 보이게 합니다. */
@Composable
private fun SettingsSection(title: String, detail: String, content: @Composable () -> Unit) {
    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surface) {
        Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            content()
        }
    }
}

/** 작은 화면에서도 입력값 아래에 설명을 남기는 설정 입력란입니다. */
@Composable
private fun SettingsField(
    label: String,
    value: String,
    onChange: (String) -> Unit,
    help: String,
    keyboardType: KeyboardType = KeyboardType.Text,
    isError: Boolean = false,
) {
    OutlinedTextField(
        value = value, onValueChange = onChange, modifier = Modifier.fillMaxWidth(),
        label = { Text(label) }, supportingText = { Text(help) }, singleLine = true, isError = isError,
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.None,
            keyboardType = keyboardType, imeAction = ImeAction.Next),
        shape = MaterialTheme.shapes.small,
    )
}
