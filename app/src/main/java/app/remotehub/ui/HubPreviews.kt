// Fold 8의 커버 475×751dp와 내부 932×704dp에서 실제 PC 없이 상태를 확인합니다.
package app.remotehub.ui

import android.content.res.Configuration
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import app.remotehub.model.Device
import app.remotehub.model.ComfyBoxState
import app.remotehub.model.ComfyFlow
import app.remotehub.model.ComfyRequest
import app.remotehub.model.ComfyState
import app.remotehub.model.HubActions
import app.remotehub.model.HubState
import app.remotehub.model.LogEntry
import app.remotehub.model.PcAction
import app.remotehub.model.PcStats
import app.remotehub.model.Reach
import app.remotehub.model.Shortcut

private val PreviewDevice = Device(name = "OMEN", host = "omen.tailnet.ts.net", mac = "AA:BB:CC:DD:EE:FF",
    username = "owner", wolRelay = "router.tailnet.ts.net", shortcuts = listOf(Shortcut("nas", "NAS", "app:ugreen")))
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
private val ComfyPreviewState = OnlinePreviewState.copy(
    device = PreviewDevice.copy(shortcuts = listOf(Shortcut("comfy", "ComfyBox", "C:/Apps/ComfyBox.exe")) + PreviewDevice.shortcuts),
    comfy = ComfyState(true, 1, 2, 32, 0, 71, 82),
    comfyBox = ComfyBoxState(true, true, "running", listOf(
        ComfyFlow("one", "MiniMax_HL_SWF_AllLoras_00006", 71, true, 1, 1, 2, 1, true),
        ComfyFlow("two", "Qwen T2I", 82, true, 2, 0, 2, 0),
    ), percent = 67, done = 3),
)

/** 미리보기에서 실제 PC나 다른 앱으로 명령이 나가지 않게 합니다. */
private object PreviewActions : HubActions {
    override fun lockNow() = Unit
    override fun askNasWake() = Unit
    override fun answerNasWake(yes: Boolean) = Unit
    override fun saveNas(config: app.remotehub.model.NasConfig) = Unit
    override fun closePage() = Unit
    override fun askPower() = Unit
    override fun answerPower(yes: Boolean) = Unit
    override fun answerWakeConnect(yes: Boolean) = Unit
    override fun answerScreenWarning(lock: Boolean) = Unit
    override fun cancelBusy() = Unit
    override fun scheduleSleep(minutes: Int) = Unit
    override fun cancelSleep() = Unit
    override fun launch(shortcut: Shortcut) = Unit
    override fun saveShortcut(shortcut: Shortcut) = Unit
    override fun deleteShortcut(shortcut: Shortcut) = Unit
    override fun answerComfyQuit(yes: Boolean) = Unit
    override fun comfy(request: ComfyRequest) = Unit
    override fun adjustRuns(flow: ComfyFlow, by: Int) = Unit
    override fun setRuns(flow: ComfyFlow, to: Int) = Unit
    override fun startPlan(flow: ComfyFlow?, minutes: Int) = Unit
    override fun setWhenDone(mode: String) = Unit
    override fun measureGpu() = Unit
    override fun runDiagnosis() = Unit
    override fun stopDiagnosis() = Unit
    override fun copyDiagnosis() = Unit
    override fun copyLog() = Unit
    override fun clearLog() = Unit
    override fun powerOn() = Unit
    override fun run(action: PcAction) = Unit
    override fun setLights(dark: Boolean) = Unit
    override fun lockPc() = Unit
    override fun openRemoteDesktop() = Unit
    override fun saveDevice(device: Device) = Unit
    override fun copySetupScript() = Unit
    override fun copyPublicKey() = Unit
    override fun setVisible(visible: Boolean) = Unit
    override fun setStatsOpen(open: Boolean) = Unit
    override fun unlock() = Unit
    override fun setLockEnabled(enabled: Boolean) = Unit
    override fun setLockAfter(minutes: Int) = Unit
    override fun dismissError() = Unit
}

@Preview(name = "커버 · 꺼짐", widthDp = 475, heightDp = 751, showSystemUi = true)
@Composable
private fun CoverOfflinePreview() { HubApp(OfflinePreviewState, PreviewActions) }

@Preview(name = "커버 · 켜짐", widthDp = 475, heightDp = 751, showSystemUi = true)
@Composable
private fun CoverOnlinePreview() { HubApp(OnlinePreviewState, PreviewActions) }

@Preview(name = "커버 · 켜는 중", widthDp = 475, heightDp = 751, showSystemUi = true)
@Composable
private fun CoverBusyPreview() { HubApp(BusyPreviewState, PreviewActions) }

@Preview(name = "커버 · 앱 잠금", widthDp = 475, heightDp = 751, showSystemUi = true)
@Composable
private fun CoverLockedPreview() { HubApp(OnlinePreviewState.copy(locked = true), PreviewActions) }

@Preview(name = "펼침 · 꺼짐", widthDp = 932, heightDp = 704, showSystemUi = true)
@Composable
private fun WideOfflinePreview() { HubApp(OfflinePreviewState, PreviewActions) }

@Preview(name = "펼침 · 켜짐 · 시스템 다크에서도 밝게", widthDp = 932, heightDp = 704,
    showSystemUi = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun WideOnlinePreview() { HubApp(OnlinePreviewState, PreviewActions) }

@Preview(name = "펼침 · 켜는 중", widthDp = 932, heightDp = 704, showSystemUi = true)
@Composable
private fun WideBusyPreview() { HubApp(BusyPreviewState, PreviewActions) }

@Preview(name = "펼침 · 앱 잠금 · 어두운 화면", widthDp = 932, heightDp = 704,
    showSystemUi = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun WideLockedPreview() { HubApp(OnlinePreviewState.copy(locked = true), PreviewActions) }

@Preview(name = "상태·기록 펼침", widthDp = 932, heightDp = 704)
@Composable
private fun StatusOpenPreview() {
    RemoteHubTheme(light = true) {
        Surface(color = MaterialTheme.colorScheme.background) {
            Box(Modifier.fillMaxSize().safeDrawingPadding()) {
                HubScreen(OnlinePreviewState.copy(lightsDark = true, monitorOff = true, screenLocked = true),
                    PreviewActions, statsOpen = true, onStatsToggle = {}, onSettings = {})
            }
        }
    }
}

@Preview(name = "커버 · 설정", widthDp = 475, heightDp = 751)
@Composable
private fun SettingsPreview() {
    RemoteHubTheme(light = true) {
        Surface(color = MaterialTheme.colorScheme.background) {
            Box(Modifier.fillMaxSize().safeDrawingPadding()) {
                SettingsScreen(OnlinePreviewState, PreviewActions, onBack = {}, onSaved = {})
            }
        }
    }
}

@Preview(name = "커버 · ComfyBox", widthDp = 475, heightDp = 751)
@Composable
private fun ComfyBoxPreview() { HubApp(ComfyPreviewState, PreviewActions) }

@Preview(name = "펼침 · 전원 질문", widthDp = 932, heightDp = 704)
@Composable
private fun PowerQuestionPreview() { HubApp(OnlinePreviewState.copy(powerQuestion = false), PreviewActions) }

@Preview(name = "펼침 · ComfyBox", widthDp = 932, heightDp = 704, showSystemUi = true)
@Composable
private fun WideComfyBoxPreview() { HubApp(ComfyPreviewState, PreviewActions) }

@Preview(name = "커버 · ComfyBox 질문", widthDp = 475, heightDp = 751,
    showSystemUi = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun CoverComfyQuestionPreview() { HubApp(ComfyPreviewState.copy(powerQuestion = false), PreviewActions) }

@Preview(name = "커버 가로 · 켜짐", widthDp = 751, heightDp = 475, showSystemUi = true)
@Composable
private fun CoverLandscapeOnlinePreview() { HubApp(OnlinePreviewState, PreviewActions) }

@Preview(name = "커버 가로 · 꺼짐", widthDp = 751, heightDp = 475, showSystemUi = true)
@Composable
private fun CoverLandscapeOfflinePreview() { HubApp(OfflinePreviewState, PreviewActions) }

@Preview(name = "커버 · 모니터 꺼짐 · 화면 잠김", widthDp = 475, heightDp = 751, showSystemUi = true)
@Composable
private fun CoverMonitorOffPreview() {
    HubApp(OnlinePreviewState.copy(monitorOff = true, screenLocked = true, lightsDark = true), PreviewActions)
}

@Preview(name = "커버 · 어두운 설정", widthDp = 475, heightDp = 751)
@Composable
private fun DarkSettingsPreview() {
    RemoteHubTheme(light = false) {
        Surface(color = MaterialTheme.colorScheme.background) {
            Box(Modifier.fillMaxSize().safeDrawingPadding()) {
                SettingsScreen(OfflinePreviewState, PreviewActions, onBack = {}, onSaved = {})
            }
        }
    }
}
