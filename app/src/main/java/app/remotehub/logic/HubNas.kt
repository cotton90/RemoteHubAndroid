// NAS: 켜져 있는지 확인하기(ping)와 켜기(공유기에 SSH로 접속해 켜기 신호를 보내게 한다). Mac 앱과 같다.
// 비밀번호는 쓰지 않는다. 이 폰의 SSH 키가 공유기에 등록되어 있어야 한다. 끄기는 NAS 쪽에 맡긴다.

package app.remotehub.logic

import androidx.lifecycle.viewModelScope
import app.remotehub.model.NasConfig
import app.remotehub.model.Reach
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/** 화면이 보이는 동안 10초마다 NAS가 켜져 있는지 본다. */
internal fun Hub.startNasRefreshing() {
    nasJob?.cancel()
    nasJob = viewModelScope.launch {
        while (isActive) {
            refreshNas()
            delay(10_000)
        }
    }
}

/** 켜져 있던 NAS가 한 번 응답하지 않은 것은 (신호가 잠깐 끊긴 것일 수 있어) 꺼진 것으로 치지 않는다. */
private suspend fun Hub.refreshNas() {
    val hosts = state.value.nas.hosts
    if (hosts.isEmpty() || state.value.nasBusy != null) return
    val up = Network.anyAnswers(hosts)
    nasMisses = if (up) 0 else nasMisses + 1
    set {
        val on = up || (nasReach == Reach.Online && nasMisses < 2)
        // 그 사이에 켜졌으면 "켤까요?"는 거둔다.
        copy(nasReach = if (on) Reach.Online else Reach.Offline, nasQuestion = nasQuestion && !on)
    }
}

/** "켜기"를 눌렀을 때: 모니터 아래에 "NAS를 켤까요?"를 띄운다. 8초 동안 답이 없으면 사라진다. */
internal fun Hub.startAskNasWake() {
    if (state.value.nasBusy != null) return
    set { copy(nasQuestion = true) }
    nasQuestionJob?.cancel()
    nasQuestionJob = viewModelScope.launch {
        delay(8000)
        set { copy(nasQuestion = false) }
    }
}

internal fun Hub.startAnswerNasWake(yes: Boolean) {
    nasQuestionJob?.cancel()
    set { copy(nasQuestion = false) }
    if (yes) wakeNas()
}

/** 공유기에 켜기 신호를 부탁하고, 2분 동안 5초마다 NAS가 켜졌는지 확인해 보여 준다. */
private fun Hub.wakeNas() {
    if (state.value.nasBusy != null) return
    val nas = state.value.nas
    val mac = Network.formatMac(nas.mac)
        ?: return show("NAS의 MAC 주소가 올바르지 않습니다. 설정에서 확인해 주세요.", error = true)
    set { copy(nasBusy = "NAS 켜기 신호 보내는 중…") }
    viewModelScope.launch {
        try {
            sendNasWake(nas, mac)?.let { return@launch show(it, error = true) }
            val start = System.currentTimeMillis()
            while (isActive) {
                val elapsed = ((System.currentTimeMillis() - start) / 1000).toInt()
                if (Network.anyAnswers(nas.hosts)) {
                    nasMisses = 0
                    set { copy(nasReach = Reach.Online) }
                    return@launch show("NAS가 켜졌습니다 (${elapsed}초)")
                }
                if (elapsed >= 120) {
                    return@launch show("NAS가 2분 안에 켜지지 않았습니다. 더 걸릴 수도 있어 상태는 계속 확인합니다.", error = true)
                }
                set { copy(nasBusy = "NAS 켜지는 중… ${elapsed}초") }
                delay(5000)
            }
        } finally {
            set { copy(nasBusy = null) }
        }
    }
}

/** 성공하면 null, 실패하면 안내 문구. Tailscale 주소가 안 되면 집 안 주소로 한 번 더 해 본다. */
private suspend fun Hub.sendNasWake(nas: NasConfig, mac: String): String? {
    if (nas.relays.isEmpty()) return "켜기 신호를 보낼 공유기 주소가 없습니다. 설정에서 넣어 주세요."
    var reason = ""
    for (relay in nas.relays) {
        val result = ssh.run(relay, "root", "etherwake -i br-lan $mac", timeoutSeconds = 12)
        if (result.ok) return null
        reason = result.reason
    }
    return "NAS 켜기 신호를 보내지 못했습니다: $reason"
}

internal fun Hub.keepNas(config: NasConfig) {
    settings.nas = config
    nasMisses = 0
    set { copy(nas = config, nasReach = Reach.Unknown) }
    startNasRefreshing()
    show("NAS 설정을 저장했습니다")
}
