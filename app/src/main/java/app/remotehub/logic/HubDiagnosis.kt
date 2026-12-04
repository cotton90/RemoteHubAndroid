// 연결 확인: PC를 깨우거나 설정을 바꾸지 않고, 어디에서 막히는지 차례로 본다.

package app.remotehub.logic

import androidx.lifecycle.viewModelScope
import app.remotehub.model.DiagnosisStep
import app.remotehub.model.DiagnosisStep.State
import kotlinx.coroutines.launch

private val checks = listOf(
    "vpn" to "이 폰의 Tailscale", "rdp" to "원격 화면 통신", "ssh" to "PC 명령 통신", "login" to "SSH 로그인",
    "helpers" to "PC 설정 작업", "windows" to "Windows App",
)

internal fun Hub.startDiagnosis() {
    if (state.value.diagnosisRunning) return
    set { copy(diagnosisRunning = true, diagnosis = checks.map { DiagnosisStep(it.first, it.second, State.Checking, "확인 순서를 기다리는 중…") }) }
    diagnosisJob = viewModelScope.launch {
        check()
        set { copy(diagnosisRunning = false) }
    }
}

/** 창을 닫으면 다음 검사를 시작하지 않는다. */
internal fun Hub.stopDiagnosisNow() {
    diagnosisJob?.cancel(); diagnosisJob = null
    set { copy(diagnosisRunning = false) }
}

internal fun Hub.diagnosisText(): String =
    (listOf("원격 센터 연결 확인") + state.value.diagnosis.map { step ->
        val word = when (step.state) { State.Checking -> "확인 중"; State.Ok -> "정상"; State.Warning -> "확인 필요"; State.Failed -> "실패" }
        "[$word] ${step.title}: ${step.detail}" + (step.fix?.let { "\n  다음 할 일: $it" } ?: "")
    }).joinToString("\n")

private fun Hub.update(id: String, state: State, detail: String, fix: String? = null) = set {
    copy(diagnosis = diagnosis.map { if (it.id == id) it.copy(state = state, detail = detail, fix = fix) else it })
}

private suspend fun Hub.check() {
    val d = device
    // 폰에서는 Tailscale인지까지는 알 수 없어, VPN이 켜져 있는지만 본다.
    if (Network.vpnIsOn(context)) update("vpn", State.Ok, "이 폰의 VPN(Tailscale)이 켜져 있습니다.")
    else update("vpn", State.Warning, "이 폰에 켜진 VPN이 없습니다.", "집 밖이라면 Tailscale 앱을 열어 연결을 켜 주세요.")

    update("rdp", State.Checking, "원격 화면 포트에 연결해 보는 중…")
    val rdp = Network.connectTime(d.host, d.port, 3000)
    update("rdp", if (rdp == null) State.Failed else State.Ok,
           if (rdp == null) "원격 화면 포트에 연결할 수 없습니다." else "원격 화면 포트에 연결할 수 있습니다. (${rdp}ms)",
           if (rdp == null) "PC가 켜져 있는지, PC의 Tailscale과 원격 데스크톱 설정을 확인하세요. 이 검사에서는 PC를 깨우지 않습니다." else null)

    update("ssh", State.Checking, "PC 명령 포트에 연결해 보는 중…")
    val sshOpen = Network.connectTime(d.host, 22, 3000) != null
    update("ssh", if (sshOpen) State.Ok else State.Failed,
           if (sshOpen) "PC 명령 포트에 연결할 수 있습니다." else "PC 명령 포트에 연결할 수 없습니다.",
           if (sshOpen) null else "PC가 켜져 있다면, PC 설정 스크립트를 다시 실행하세요. SSH 서비스와 방화벽을 준비합니다.")

    var loggedIn = false
    if (!sshOpen) {
        update("login", State.Warning, "PC 명령 포트가 연결되지 않아 로그인 시험을 건너뛰었습니다.")
    } else if (d.username.isBlank()) {
        update("login", State.Failed, "Windows 사용자 이름이 비어 있습니다.", "설정에서 Windows 사용자 이름을 넣어 주세요.")
    } else {
        update("login", State.Checking, "이 폰의 키로 로그인하는 중…")
        val result = ssh.run(d.host, d.username, "echo ok")
        loggedIn = result.ok
        update("login", if (loggedIn) State.Ok else State.Failed, if (loggedIn) "이 폰의 키로 로그인했습니다." else result.reason,
               if (loggedIn) null else "설정에서 이 폰의 키를 복사해 PC에 등록하고, 사용자 이름이 맞는지 확인하세요.")
    }

    if (loggedIn) {
        update("helpers", State.Checking, "PC에 등록한 작업을 확인하는 중…")
        val script = """
            ${'$'}missing = ${'$'}false
            foreach (${'$'}name in @('RemoteHubMonitorOff', 'RemoteHubGuard', 'RemoteHubLights')) {
              & schtasks.exe /query /tn ${'$'}name *> ${'$'}null
              if (${'$'}LASTEXITCODE -ne 0) { ${'$'}missing = ${'$'}true }
            }
            if (${'$'}missing) { exit 3 }
            exit 0
        """.trimIndent()
        val ok = ssh.run(d.host, d.username, PcCommands.powershell(script)).ok
        update("helpers", if (ok) State.Ok else State.Failed,
               if (ok) "모니터 끄기·모니터 지킴이·본체 불빛 작업이 등록되어 있습니다." else "필요한 PC 작업을 확인하지 못했습니다.",
               if (ok) null else "Mac의 원격 센터에서 PC 설정 스크립트를 복사해 PC에서 다시 실행하세요.")
    } else {
        update("helpers", State.Warning, "PC 로그인 뒤에 설정 작업을 확인할 수 있습니다.")
    }

    val installed = remoteDesktopInstalled()
    update("windows", if (installed) State.Ok else State.Failed,
           if (installed) "Windows App이 설치되어 있습니다." else "Windows App을 찾지 못했습니다.",
           if (installed) null else "Play 스토어에서 Windows App을 설치하고 원격으로 쓸 PC를 저장해 주세요.")
}
