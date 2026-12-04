// 모니터 아래에 뜨는 질문들: "켤까요?", "끌까요?", "켜고 바로 원격 접속할까요?", "잠글까요?", "ComfyBox를 종료할까요?"
// 질문은 8초 동안 답이 없으면 사라진다 (화면 잠금 질문은 답할 때까지 남는다).

package app.remotehub.logic

import androidx.lifecycle.viewModelScope
import app.remotehub.model.ComfyRequest
import app.remotehub.model.PcAction
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** 모니터 그림을 눌렀을 때: 꺼져 있으면 "켤까요?", 켜져 있으면 "끌까요?" */
internal fun Hub.startAskPower() {
    if (state.value.busy != null) return
    set { copy(powerQuestion = !online, wakeConnectQuestion = false, comfyQuitQuestion = false) }
    forgetQuestionsLater()
}

internal fun Hub.startAnswerPower(yes: Boolean) {
    questionJob?.cancel()
    val turnOn = state.value.powerQuestion ?: return
    set { copy(powerQuestion = null) }
    if (!yes) return
    if (turnOn) startPowerOn(thenConnect = false) else startAction(PcAction.Shutdown)
}

/** 꺼진 PC에서 원격 접속을 눌렀을 때 */
internal fun Hub.askWakeConnect() {
    if (state.value.busy != null) return
    set { copy(powerQuestion = null, wakeConnectQuestion = true, comfyQuitQuestion = false) }
    forgetQuestionsLater()
}

internal fun Hub.startAnswerWakeConnect(yes: Boolean) {
    questionJob?.cancel()
    set { copy(wakeConnectQuestion = false) }
    if (yes) startPowerOn(thenConnect = true)
}

/** 켜져 있는 ComfyBox 바로가기를 다시 눌렀을 때 */
internal fun Hub.askComfyQuit() {
    if (state.value.comfyBusy != null) return
    set { copy(powerQuestion = null, wakeConnectQuestion = false, comfyQuitQuestion = true) }
    forgetQuestionsLater()
}

internal fun Hub.startAnswerComfyQuit(yes: Boolean) {
    questionJob?.cancel()
    set { copy(comfyQuitQuestion = false) }
    if (yes) startComfy(ComfyRequest.Quit)
}

/** "PC 화면이 열려 있습니다. 잠글까요?" 아니요면 그대로 두고, 나중에 잠금 타일로 잠글 수 있다. */
internal fun Hub.startAnswerScreenWarning(lock: Boolean) {
    set { copy(screenWarning = false) }
    if (lock) startLockPc()
}

private fun Hub.forgetQuestionsLater() {
    questionJob?.cancel()
    questionJob = viewModelScope.launch {
        delay(8000)
        set { copy(powerQuestion = null, wakeConnectQuestion = false, comfyQuitQuestion = false) }
    }
}
