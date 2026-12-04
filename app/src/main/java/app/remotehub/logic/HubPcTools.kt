// 본체 불빛과 PC 화면 잠그기

package app.remotehub.logic

import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.withLock

/** 본체 불빛을 끄거나 켠다. 실제로 바뀐 상태는 PC가 알려 주는 값(LIGHTS 줄)으로 다시 확인된다. */
internal fun Hub.startLights(dark: Boolean) {
    val d = device
    if (!d.isConfigured) return
    viewModelScope.launch {
        val result = pcQueue.withLock { ssh.run(d.host, d.username, PcCommands.lights(dark)) }
        if (result.ok) {
            set { copy(lightsDark = dark) }
            show(if (dark) "본체 불빛을 껐습니다" else "본체 불빛을 켰습니다")
        } else {
            show("본체 불빛을 바꾸지 못했습니다: ${result.reason}", error = true)
        }
    }
}

internal fun Hub.startLockPc() {
    val d = device
    if (!d.isConfigured) return
    viewModelScope.launch {
        val result = pcQueue.withLock { ssh.run(d.host, d.username, PcCommands.lockScreen) }
        if (result.ok) show("PC 화면을 잠갔습니다")
        else show("PC 화면을 잠그지 못했습니다: ${result.reason}", error = true)
    }
}
