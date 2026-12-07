// PC 상태 받기: 켜져 있는지는 5초마다 확인하고, 잠김·불빛·모니터와 CPU·램은 PC가 보내 주는 줄로 받는다.
// 폰의 배터리를 아끼려고, 화면이 보이는 동안에만 한다.

package app.remotehub.logic

import androidx.lifecycle.viewModelScope
import app.remotehub.model.PcStats
import app.remotehub.model.Reach
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

internal fun Hub.startRefreshing() {
    refreshJob?.cancel()
    refreshJob = viewModelScope.launch {
        while (isActive) {
            refresh()
            delay(5000)
        }
    }
}

private suspend fun Hub.refresh() {
    val d = device
    if (d.host.isBlank()) return
    val time = Network.connectTime(d.host, d.port)
    val up = time != null
    // 켜져 있던 PC가 한두 번 응답하지 않은 것은 (신호가 잠깐 끊긴 것일 수 있으므로) 꺼진 것으로 치지 않는다.
    misses = if (up) 0 else misses + 1
    val isOnline = up || (online && misses < 3)
    set {
        copy(reach = if (isOnline) Reach.Online else Reach.Offline,
             tailscaleOff = !isOnline && !Network.vpnIsOn(context),
             // 꺼진 PC의 상태는 모르는 것이다.
             screenLocked = if (isOnline) screenLocked else null,
             lightsDark = if (isOnline) lightsDark else null,
             monitorOff = if (isOnline) monitorOff else null,
             stats = if (isOnline) stats else null,
             gpu = if (isOnline) gpu else null,
             screenWarning = isOnline && screenWarning,
             latencyMs = if (up) time else if (isOnline) latencyMs else null)
    }
    syncStreams()
    syncComfy()
    // 절전 예약은 켜진 것을 알게 될 때마다 한 번 PC에 물어 맞춘다 (Mac에서 예약한 것도 보이게).
    if (!isOnline) sleepChecked = false
    else if (!sleepChecked && visible) reconcileSleep()
}

/** 열려 있어야 할 연결은 열고, 필요 없는 연결은 닫는다. */
internal fun Hub.syncStreams() {
    val d = device
    val wanted = visible && online && d.isConfigured
    if (!wanted) return stopStreams()

    if (statusJob?.isActive != true) {
        statusJob = viewModelScope.launch {
            ssh.stream(d.host, d.username, PcCommands.runScriptFromInput, PcCommands.asset(context, "status"),
                       opened = { statusLink = it }) { line ->
                val parts = line.trim().split("|")
                val value = parts.getOrNull(1)?.toIntOrNull() ?: return@stream
                when (parts[0]) {
                    // 잠겨 있다가(또는 모르다가) 열린 것을 알게 된 순간 한 번 "잠글까요?"를 묻는다.
                    "SCREEN" -> set { copy(screenLocked = value == 1, screenWarning = value == 0 && (screenWarning || screenLocked != false)) }
                    "LIGHTS" -> set { copy(lightsDark = value == 1) }
                    "DISPLAY" -> set { copy(monitorOff = value == 0) }
                }
            }
            delay(10_000)   // 끊겼으면 조금 쉬었다가 다음 확인 때 다시 연다
        }
    }

    if (statsOpen && statsJob?.isActive != true) {
        statsJob = viewModelScope.launch {
            ssh.stream(d.host, d.username, PcCommands.runScriptFromInput, PcCommands.asset(context, "stats"),
                       opened = { statsLink = it }) { line ->
                // STAT|cpu|램 사용|램 전체||켜진 시각
                val parts = line.trim().split("|")
                if (parts.size < 4 || parts[0] != "STAT") return@stream
                val cpu = parts[1].toIntOrNull() ?: return@stream
                val used = parts[2].toIntOrNull() ?: return@stream
                val total = parts[3].toIntOrNull() ?: return@stream
                val booted = parts.getOrNull(5)?.toLongOrNull()?.takeIf { it > 0 }?.times(1000)
                set { copy(stats = PcStats(cpu, used, total, booted)) }
            }
            delay(10_000)
        }
    } else if (!statsOpen) {
        stopStats()
    }
}

internal fun Hub.stopStats() {
    statsJob?.cancel(); statsJob = null
    statsLink?.close(); statsLink = null
    set { copy(stats = null) }
}

internal fun Hub.stopStreams() {
    statusJob?.cancel(); statusJob = null
    statusLink?.close(); statusLink = null
    stopStats()
    stopComfy()
}
