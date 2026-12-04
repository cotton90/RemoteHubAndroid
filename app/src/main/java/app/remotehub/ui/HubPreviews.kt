// 실제 PC 없이 접힌 화면·펼친 화면과 주요 상태를 Android Studio에서 확인합니다.
package app.remotehub.ui

import android.content.res.Configuration
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import app.remotehub.model.Device
import app.remotehub.model.HubActions
import app.remotehub.model.HubState
import app.remotehub.model.LogEntry
import app.remotehub.model.PcAction
import app.remotehub.model.PcStats
import app.remotehub.model.Reach

private val PreviewDevice = Device(name = "OMEN", host = "omen.tailnet.ts.net", mac = "AA:BB:CC:DD:EE:FF",
    username = "owner", wolRelay = "router.tailnet.ts.net")
private val OfflinePreviewState = HubState(device = PreviewDevice, reach = Reach.Offline)
private val OnlinePreviewState = HubState(device = PreviewDevice, reach = Reach.Online,
    screenLocked = false, lightsDark = false, monitorOff = false,
    stats = PcStats(cpuPercent = 24, ramUsedMb = 12500, ramTotalMb = 32768),
    publicKey = "ssh-ed25519 AAAAC3NzaC1lZDI1NTE5AAAAI... RemoteHub",
    log = listOf(
        LogEntry(1806681900000, "PC를 켰어요", false),
        LogEntry(1806681960000, "모니터를 껐어요", false),
        LogEntry(1806682020000, "연결이 잠시 끊어졌어요", true),
    ))
private val BusyPreviewState = OfflinePreviewState.copy(busy = "PC가 켜지기를 기다리는 중…")

/** 미리보기에서 실제 PC나 다른 앱으로 명령이 나가지 않게 합니다. */
private object PreviewActions : HubActions {
    override fun powerOn() = Unit
    override fun run(action: PcAction) = Unit
    override fun setLights(dark: Boolean) = Unit
    override fun lockPc() = Unit
    override fun openRemoteDesktop() = Unit
    override fun openNas() = Unit
    override fun saveDevice(device: Device) = Unit
    override fun copySetupScript() = Unit
    override fun copyPublicKey() = Unit
    override fun setVisible(visible: Boolean) = Unit
    override fun setStatsOpen(open: Boolean) = Unit
    override fun unlock() = Unit
    override fun dismissError() = Unit
}

@Preview(name = "커버 · 꺼짐", widthDp = 370, heightDp = 840, showSystemUi = true)
@Composable
private fun CoverOfflinePreview() { HubApp(OfflinePreviewState, PreviewActions) }

@Preview(name = "커버 · 켜짐", widthDp = 370, heightDp = 840, showSystemUi = true)
@Composable
private fun CoverOnlinePreview() { HubApp(OnlinePreviewState, PreviewActions) }

@Preview(name = "커버 · 켜는 중", widthDp = 370, heightDp = 840, showSystemUi = true)
@Composable
private fun CoverBusyPreview() { HubApp(BusyPreviewState, PreviewActions) }

@Preview(name = "커버 · 앱 잠금", widthDp = 370, heightDp = 840, showSystemUi = true)
@Composable
private fun CoverLockedPreview() { HubApp(OnlinePreviewState.copy(locked = true), PreviewActions) }

@Preview(name = "펼침 · 꺼짐", widthDp = 740, heightDp = 690, showSystemUi = true)
@Composable
private fun WideOfflinePreview() { HubApp(OfflinePreviewState, PreviewActions) }

@Preview(name = "펼침 · 켜짐 · 어두운 화면", widthDp = 740, heightDp = 690,
    showSystemUi = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun WideOnlinePreview() { HubApp(OnlinePreviewState, PreviewActions) }

@Preview(name = "펼침 · 켜는 중", widthDp = 740, heightDp = 690, showSystemUi = true)
@Composable
private fun WideBusyPreview() { HubApp(BusyPreviewState, PreviewActions) }

@Preview(name = "펼침 · 앱 잠금 · 어두운 화면", widthDp = 740, heightDp = 690,
    showSystemUi = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun WideLockedPreview() { HubApp(OnlinePreviewState.copy(locked = true), PreviewActions) }

@Preview(name = "상태·기록 펼침", widthDp = 740, heightDp = 900)
@Composable
private fun StatusOpenPreview() {
    RemoteHubTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            HubScreen(OnlinePreviewState.copy(lightsDark = true, monitorOff = true, screenLocked = true),
                PreviewActions, statsOpen = true, onStatsToggle = {}, onSettings = {})
        }
    }
}

@Preview(name = "커버 · 설정", widthDp = 370, heightDp = 900)
@Composable
private fun SettingsPreview() {
    RemoteHubTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            SettingsScreen(OnlinePreviewState, PreviewActions, onBack = {}, onSaved = {})
        }
    }
}
