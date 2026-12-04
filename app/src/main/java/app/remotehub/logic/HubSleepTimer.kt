// 예약 절전: PC에 예약 작업을 등록해 두므로, 폰을 꺼도 PC가 스스로 절전한다.

package app.remotehub.logic

import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.withLock

internal fun Hub.startScheduleSleep(minutes: Int) {
    val script = """
        ${'$'}a = New-ScheduledTaskAction -Execute 'shutdown.exe' -Argument '/h'
        ${'$'}t = New-ScheduledTaskTrigger -Once -At (Get-Date).AddMinutes($minutes)
        ${'$'}p = New-ScheduledTaskPrincipal -UserId 'SYSTEM' -RunLevel Highest
        Register-ScheduledTask -TaskName 'RemoteHubSleep' -Action ${'$'}a -Trigger ${'$'}t -Principal ${'$'}p -Force | Out-Null
    """.trimIndent()
    sendSleepScript(script) {
        set { copy(sleepAtMillis = System.currentTimeMillis() + minutes * 60_000L) }
        show("${durationText(minutes)} 뒤 절전하도록 예약했습니다")
    }
}

internal fun Hub.startCancelSleep() {
    sendSleepScript("Unregister-ScheduledTask -TaskName 'RemoteHubSleep' -Confirm:\$false -ErrorAction SilentlyContinue") {
        set { copy(sleepAtMillis = null) }
        show("절전 예약을 취소했습니다")
    }
}

private fun Hub.sendSleepScript(script: String, done: () -> Unit) {
    val d = device
    if (!d.isConfigured) return show("PC 명령을 보내려면 설정에서 주소와 Windows 사용자 이름을 넣어 주세요.", error = true)
    viewModelScope.launch {
        val result = pcQueue.withLock { ssh.run(d.host, d.username, PcCommands.powershell(script)) }
        if (result.ok) done() else show("예약을 바꾸지 못했습니다: ${result.reason}", error = true)
    }
}

/**
 * PC에 실제로 남아 있는 절전 예약을 읽어 화면의 표시를 맞춘다 (Mac에서 예약한 것도 여기서 보인다).
 * 답을 못 받으면 그대로 두고, 다음에 다시 물어본다.
 */
internal suspend fun Hub.reconcileSleep() {
    val d = device
    if (!d.isConfigured) return
    // 시각이 지난 예약은 PC에서도 지운다. 예약이 없으면 0, 있으면 그 시각.
    val script = """
        ${'$'}ErrorActionPreference = 'Stop'
        try {
          ${'$'}at = 0
          ${'$'}t = Get-ScheduledTask | Where-Object { ${'$'}_.TaskName -eq 'RemoteHubSleep' }
          if (${'$'}t) {
            ${'$'}when = [datetime]${'$'}t.Triggers[0].StartBoundary
            if (${'$'}when -gt (Get-Date)) { ${'$'}at = [int64](${'$'}when.ToUniversalTime() - [datetime]'1970-01-01').TotalSeconds }
            else { ${'$'}t | Unregister-ScheduledTask -Confirm:${'$'}false }
          }
          "SLEEP|${'$'}at"
        } catch { }
    """.trimIndent()
    val result = ssh.run(d.host, d.username, PcCommands.powershell(script))
    val epoch = result.output.lines().map { it.trim() }.lastOrNull { it.startsWith("SLEEP|") }?.drop(6)?.toLongOrNull()
    if (!result.ok || epoch == null) return
    sleepChecked = true
    val onPc = if (epoch > 0) epoch * 1000 else null
    val shown = state.value.sleepAtMillis
    // 1분 넘게 다를 때만 고친다 (폰과 PC의 시계 차이로 숫자가 흔들리지 않게).
    if (onPc != null && shown != null && kotlin.math.abs(onPc - shown) < 60_000) return
    set { copy(sleepAtMillis = onPc) }
}

internal fun durationText(minutes: Int): String = when {
    minutes < 60 -> "${minutes}분"
    minutes % 60 == 0 -> "${minutes / 60}시간"
    else -> "${minutes / 60}시간 ${minutes % 60}분"
}
