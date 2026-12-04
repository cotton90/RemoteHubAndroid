// ComfyBox에 요청 보내기: ComfyUI 켜기·끄기, 횟수 조절, 연속 생성, 전체 중단, 종료.
// 실제로 켜고 생성하는 것은 PC의 ComfyBox라서, 진행·결과·기록이 ComfyBox에 그대로 남는다.

package app.remotehub.logic

import androidx.lifecycle.viewModelScope
import app.remotehub.model.ComfyBoxState
import app.remotehub.model.ComfyFlow
import app.remotehub.model.ComfyRequest
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

internal fun Hub.startComfy(request: ComfyRequest) = comfyDo(request.wire)

/** 연속 생성: 정한 시간 동안 한 워크플로우만, 또는 열린 워크플로우를 차례로 */
internal fun Hub.startComfyPlan(flow: ComfyFlow?, minutes: Int) {
    val target = flow?.takeIf { it.live }
    comfyDo(if (target == null) "planeach" else "planone", target, minutes)
}

/** 모두 끝나면: 그대로(0), 종료(1), 절전(2) */
internal fun Hub.startWhenDone(mode: String) =
    comfyDo("whendone", count = when (mode) { "shutdown" -> 1; "sleep" -> 2; else -> 0 })

private fun Hub.comfyDo(action: String, flow: ComfyFlow? = null, count: Int = 1) {
    if (state.value.comfyBusy != null) return
    viewModelScope.launch { sendComfy(action, flow, count) }
}

/** 요청을 보내고 답을 기다린다. 답에 딸려 온 ComfyBox 상태는 바로 반영한다. */
private suspend fun Hub.sendComfy(action: String, flow: ComfyFlow?, count: Int) {
    val d = device
    val app = comfyShortcut ?: return
    if (!d.isConfigured) return
    set { copy(comfyBusy = action) }
    val script = PcCommands.comfyRequest(context, action, count, app.path.trim(), flow?.id.orEmpty())
    // 종료는 ComfyUI가 꺼지기를 기다리느라 PC 쪽에서 4분 가까이 걸릴 수 있다.
    val result = ssh.run(d.host, d.username, PcCommands.runScriptFromInput, input = script,
                         timeoutSeconds = if (action == "quit") 270 else 60)
    set { copy(comfyBusy = null) }
    val lines = result.output.lines().map { it.trim() }
    val answer = lines.lastOrNull { it.startsWith("OK") || it.startsWith("ERR") }.orEmpty()
    val ok = answer.startsWith("OK")
    lines.mapNotNull { ComfyLines.box(it) }.lastOrNull()?.let { receiveBox(it) }
    if (action == "quit" && ok) receiveBox(ComfyBoxState(running = false, answered = false, comfyUI = "", flows = emptyList()))
    // 횟수 조절과 "모두 끝나면"은 잘 됐으면 조용히 넘어간다 (화면이 바로 바뀌므로).
    if (ok && (action == "adjust" || action == "whendone")) return
    var message = comfyMessage(action, answer)
    if (answer.isEmpty()) message += " (${result.reason.take(80)})"
    show(message, error = !ok)
}

/** 워크플로우의 남은 횟수를 늘리거나 줄인다. 여러 번 빠르게 눌러도 한 번에 모아 보낸다. */
internal fun Hub.startAdjustRuns(flow: ComfyFlow, by: Int) {
    val target = shownRuns(flow.id) + by
    if (by == 0 || target < 0 || target > 99) return
    comfyPending[flow.id] = (comfyPending[flow.id] ?: 0) + by
    receiveBox(comfyRaw)
    adjustSeq += 1
    val seq = adjustSeq
    viewModelScope.launch {
        delay(500)
        if (seq == adjustSeq) flushAdjust()   // 그 사이에 또 눌렀으면 그쪽이 보낸다
    }
}

/** 남은 횟수를 직접 정한다 (숫자를 써넣었을 때). */
internal fun Hub.startSetRuns(flow: ComfyFlow, to: Int) = startAdjustRuns(flow, to.coerceIn(0, 99) - shownRuns(flow.id))

private fun Hub.shownRuns(id: String): Int {
    val wanted = comfyRaw?.flows?.firstOrNull { it.id == id }?.wanted ?: 0
    return (comfyInFlight[id] ?: wanted) + (comfyPending[id] ?: 0)
}

private suspend fun Hub.flushAdjust() {
    if (adjustFlushing) return   // 보내는 중이면 끝나고 나서 남은 것을 이어서 보낸다
    adjustFlushing = true
    try {
        while (comfyPending.values.any { it != 0 }) {
            while (state.value.comfyBusy != null) delay(150)
            val pending = comfyPending.filterValues { it != 0 }
            comfyPending.clear()
            val flows = comfyRaw?.flows.orEmpty()
            for ((id, change) in pending) flows.firstOrNull { it.id == id }?.let { comfyInFlight[id] = it.wanted + change }
            for ((id, change) in pending) {
                flows.firstOrNull { it.id == id }?.let { sendComfy("adjust", it, change) }
                comfyInFlight.remove(id)
            }
            receiveBox(comfyRaw)
        }
    } finally {
        adjustFlushing = false
    }
}

private fun comfyMessage(action: String, answer: String): String {
    if (answer.startsWith("OK")) return when (action) {
        "start" -> "ComfyBox가 ComfyUI를 켜는 중입니다"
        "stop" -> "ComfyBox가 ComfyUI를 끄는 중입니다"
        "planone", "planeach" -> "연속 생성을 시작했습니다"
        "planstop" -> "연속 생성을 멈췄습니다. 만들고 있는 것은 끝까지 만듭니다."
        "stopall" -> "전체 중단했습니다"
        "quit" -> "ComfyBox를 종료했습니다"
        else -> "완료"
    }
    return when {
        "plan running" in answer -> "이미 연속 생성 중입니다"
        "no workflow" in answer -> "ComfyUI에 열린 워크플로우 탭이 없습니다"
        "not running" in answer -> "ComfyBox가 꺼져 있습니다. ComfyUI 켜기를 누르면 함께 켜집니다."
        "did not stop" in answer -> "ComfyUI가 꺼지지 않아 ComfyBox를 종료하지 못했습니다"
        "did not close" in answer -> "ComfyBox가 닫히지 않았습니다. PC에서 확인해 주세요."
        "did not answer" in answer -> "ComfyBox가 응답하지 않습니다"
        "busy" in answer -> "ComfyBox가 다른 작업 중입니다. 잠시 뒤 다시 눌러 주세요."
        "tab closed" in answer -> "ComfyUI에 이 워크플로우 탭이 열려 있지 않습니다"
        "comfyui off" in answer -> "ComfyUI가 꺼져 있습니다. 먼저 켜 주세요."
        answer.isEmpty() -> "PC에 명령을 보내지 못했습니다"
        else -> "실패: " + answer.drop(4)
    }
}
