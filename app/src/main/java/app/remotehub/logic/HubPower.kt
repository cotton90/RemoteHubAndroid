// 전원: 켜기 신호 보내기, 절전·재시작·종료와 그 뒤 PC가 실제로 내려갔는지 지켜보기

package app.remotehub.logic

import androidx.lifecycle.viewModelScope
import app.remotehub.model.PcAction
import app.remotehub.model.Reach
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.withLock

/** 켜기 신호를 보내고, 켜질 때까지 기다린다. 켜지면 PC 모니터와 본체 불빛을 끈다. */
internal fun Hub.startPowerOn(thenConnect: Boolean = false) {
    val d = device
    if (state.value.busy != null) return
    val mac = Network.formatMac(d.mac) ?: return show("MAC 주소가 없어서 켤 수 없습니다. 설정에서 입력해 주세요.", error = true)
    powerJob?.cancel()
    powerJob = viewModelScope.launch {
        set { copy(busy = "켜기 신호 보내는 중…") }
        val start = System.currentTimeMillis()
        var lastWake = 0L
        try {
            while (true) {
                if (Network.canConnect(d.host, d.port)) {
                    misses = 0
                    set { copy(reach = Reach.Online, busy = null) }
                    if (thenConnect) launchRemoteDesktop() else show("${d.title}이(가) 켜졌습니다")
                    // 원격 센터로 켠 PC는 모니터와 본체 불빛을 꺼 둔다.
                    launch { afterPowerOn() }
                    return@launch
                }
                val seconds = (System.currentTimeMillis() - start) / 1000
                if (seconds > 180) {
                    show("${d.title}이(가) 3분 안에 켜지지 않았습니다.", error = true)
                    return@launch
                }
                // 신호는 10초마다 다시 보낸다. 이미 켜지는 중인 PC는 무시하므로 겹쳐도 문제없다.
                if (System.currentTimeMillis() - lastWake > 10_000) {
                    sendWake(mac)?.let { return@launch show(it, error = true) }
                    lastWake = System.currentTimeMillis()
                }
                set { copy(busy = "켜지는 중… ${seconds}초") }
                delay(2000)
            }
        } finally {
            set { copy(busy = null) }
        }
    }
}

/** 오래 걸리는 전원 작업(켜지기·꺼지기) 기다리기를 그만둔다. PC에 이미 보낸 명령은 되돌리지 않는다. */
internal fun Hub.stopWaiting() {
    powerJob?.cancel(); powerJob = null
    set { copy(busy = null) }
}

/** 켜기 신호를 보낸다. 실패하면 이유를 돌려준다. */
private suspend fun Hub.sendWake(mac: String): String? {
    val relay = device.wolRelay.trim()
    if (relay.isEmpty()) {
        return if (Network.broadcastWake(mac)) null else "켜기 신호를 보내지 못했습니다. 와이파이 연결을 확인하세요."
    }
    // 집 밖에서는 공유기에게 대신 보내 달라고 한다.
    val result = ssh.run(relay, "root", "etherwake -i br-lan $mac")
    return if (result.ok) null else "공유기($relay)로 켜기 신호를 보내지 못했습니다: ${result.reason}"
}

/** 막 켜진 PC는 아직 명령을 못 받을 수 있어 몇 번 다시 해 본다. */
private suspend fun Hub.afterPowerOn() {
    val d = device
    if (!d.isConfigured) return
    repeat(4) { attempt ->
        val done = pcQueue.withLock {
            ssh.run(d.host, d.username, PcAction.MonitorOff.command)
            ssh.run(d.host, d.username, PcCommands.lights(dark = true)).ok
        }
        if (done) return
        if (attempt < 3) delay(6000)
    }
    show("PC를 켠 뒤 본체 불빛을 끄지 못했습니다.", error = true)
}

/** 모니터 끄기·절전·재시작·종료 */
internal fun Hub.startAction(action: PcAction) {
    val d = device
    if (state.value.busy != null) return
    if (!d.isConfigured) return show("PC 명령을 보내려면 설정에서 주소와 Windows 사용자 이름을 넣어 주세요.", error = true)
    powerJob?.cancel()
    powerJob = viewModelScope.launch {
        set { copy(busy = "${action.label} 보내는 중…") }
        try {
            val result = pcQueue.withLock { ssh.run(d.host, d.username, action.command) }
            // 절전은 PC가 바로 잠들어 답을 못 받고 끊길 수 있다. 그 경우는 보낸 것으로 본다.
            val sent = result.ok || (action == PcAction.Sleep && result.status == null && result.error?.contains("등록") != true)
            if (!sent) return@launch show("${action.label}을(를) 보내지 못했습니다: ${result.reason}", error = true)
            if (!action.powersDown) return@launch show("${action.label} 신호를 보냈습니다")
            watchPowerDown(action)
        } finally {
            set { copy(busy = null) }
        }
    }
}

/** PC가 실제로 내려갔는지(재시작이면 다시 올라왔는지) 확인한다. */
private suspend fun Hub.watchPowerDown(action: PcAction) {
    val d = device
    set { copy(busy = if (action == PcAction.Restart) "재시작하는 중…" else "꺼지는 중…") }
    var failed = 0
    val start = System.currentTimeMillis()
    // 두 번 연달아 응답이 없어야 내려간 것으로 본다.
    while (failed < 2) {
        if (System.currentTimeMillis() - start > 90_000) {
            return show("${d.title}이(가) ${if (action == PcAction.Restart) "재시작되지" else "꺼지지"} 않았습니다. PC에서 무언가가 막고 있을 수 있습니다.", error = true)
        }
        delay(3000)
        failed = if (Network.canConnect(d.host, d.port)) 0 else failed + 1
    }
    misses = 3
    set { copy(reach = Reach.Offline) }
    stopStreams()
    if (action != PcAction.Restart) return show("${d.title}이(가) ${if (action == PcAction.Sleep) "절전에 들어갔습니다" else "꺼졌습니다"}")

    val downAt = System.currentTimeMillis()
    while (System.currentTimeMillis() - downAt < 300_000) {
        delay(3000)
        if (Network.canConnect(d.host, d.port)) {
            misses = 0
            set { copy(reach = Reach.Online) }
            return show("${d.title}이(가) 다시 켜졌습니다")
        }
    }
    show("${d.title}이(가) 5분 안에 다시 켜지지 않았습니다.", error = true)
}
