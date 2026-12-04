// ComfyBox 상태 받기: 바로가기에 ComfyBox가 있고 PC가 켜져 있으면, 화면이 보이는 동안 연결 하나를 열어 둔다.
// 이 연결은 잠김·불빛용 연결, CPU·램용 연결과 따로다 (ComfyBox를 고쳐도 다른 것이 망가지지 않게).

package app.remotehub.logic

import androidx.lifecycle.viewModelScope
import app.remotehub.model.ComfyBoxState
import app.remotehub.model.ComfyState
import app.remotehub.model.Shortcut
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** 바로가기에 넣어 둔 ComfyBox (없으면 null) */
internal val Hub.comfyShortcut: Shortcut? get() = device.shortcuts.firstOrNull { it.isComfyBox }

internal fun Hub.syncComfy() {
    val d = device
    val app = comfyShortcut
    if (!visible || !online || !d.isConfigured || app == null) return stopComfy()
    if (comfyJob?.isActive == true) return
    comfyGeneration += 1
    val generation = comfyGeneration
    val script = PcCommands.comfyWatch(context, app.path.trim())
    comfyJob = viewModelScope.launch {
        ssh.stream(d.host, d.username, PcCommands.runScriptFromInput, script, opened = { comfyLink = it }) { line ->
            val box = ComfyLines.box(line)
            val value = if (box == null) ComfyLines.state(line) else null
            if (box == null && value == null) return@stream
            // 줄은 다른 스레드에서 온다. 화면 상태는 한 곳(메인)에서만 바꾼다.
            viewModelScope.launch {
                if (comfyGeneration != generation) return@launch   // 이미 닫은 연결에서 늦게 온 줄
                if (box != null) receiveBox(box) else if (value != null) receiveComfy(value)
            }
        }
        if (comfyGeneration == generation) set { copy(comfy = null, comfyBox = null) }
        delay(30_000)   // 끊겼으면 쉬었다가 다시 연다
    }
}

internal fun Hub.stopComfy() {
    comfyGeneration += 1
    comfyJob?.cancel(); comfyJob = null
    comfyLink?.close(); comfyLink = null
    comfyRaw = null
    comfySeenFinished = null
    set { copy(comfy = null, comfyBox = null, comfyQuitQuestion = false) }
}

/** ComfyBox가 알려 준 상태에, 아직 PC에 닿지 않은 − / + 누름을 얹어 화면에 낸다. */
internal fun Hub.receiveBox(box: ComfyBoxState?) {
    comfyRaw = box
    set {
        copy(comfyBox = box?.copy(flows = box.flows.map { flow ->
            flow.copy(shownRuns = (comfyInFlight[flow.id] ?: flow.wanted) + (comfyPending[flow.id] ?: 0))
        }))
    }
}

/** 작업이 새로 끝났으면 한 줄로 알린다. 처음 받은 값은 기준으로만 삼는다 (예전 작업을 알리지 않도록). */
private fun Hub.receiveComfy(value: ComfyState) {
    set { copy(comfy = value) }
    val seen = comfySeenFinished
    comfySeenFinished = value.lastFinished
    if (seen == null || value.lastFinished <= seen) return
    val left = value.running + value.pending
    show(if (left > 0) "ComfyBox 생성 완료 · 남은 작업 ${left}개" else "ComfyBox 생성이 모두 끝났습니다")
}
