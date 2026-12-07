// 바로가기: 저장·삭제, 그리고 실행 (PC 프로그램은 PC에서, 웹 주소는 앱 안에서, 폰 앱은 이 폰에서)

package app.remotehub.logic

import android.content.Intent
import androidx.lifecycle.viewModelScope
import app.remotehub.model.Reach
import app.remotehub.model.Shortcut
import app.remotehub.model.WebPage
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.withLock

internal fun Hub.startSaveShortcut(shortcut: Shortcut) {
    val list = device.shortcuts
    val next = if (list.any { it.id == shortcut.id }) list.map { if (it.id == shortcut.id) shortcut else it }
               else (list + shortcut).take(Shortcut.MAX)
    keepShortcuts(next)
}

internal fun Hub.startDeleteShortcut(shortcut: Shortcut) = keepShortcuts(device.shortcuts.filter { it.id != shortcut.id })

private fun Hub.keepShortcuts(list: List<Shortcut>) {
    val d = device.copy(shortcuts = list)
    settings.device = d
    set { copy(device = d) }
    syncComfy()   // ComfyBox 바로가기가 생기거나 없어졌을 수 있다
}

internal fun Hub.startLaunch(shortcut: Shortcut) {
    val path = shortcut.path.trim()
    when {
        // 꺼진 NAS는 열어도 빈 화면이라, 꺼져 있다고만 알린다 (켜기는 상태 패널에서).
        shortcut.isNas && state.value.nasReach == Reach.Offline -> show("NAS가 꺼져 있습니다")
        shortcut.isNas && state.value.nasBusy != null -> Unit
        shortcut.isLink -> set { copy(page = WebPage(shortcut.name.ifBlank { path }, path)) }
        shortcut.isPhoneApp -> openPhoneApp(shortcut.name, path.removePrefix("app:").trim())
        // 켜져 있는 ComfyBox를 다시 누르면 또 띄우지 않고, 종료할지 묻는다.
        shortcut.isComfyBox && state.value.comfyBox?.running == true -> askComfyQuit()
        else -> launchOnPc(shortcut)
    }
}

/** 폰에 설치된 앱을 연다. "ugreen"은 UGREEN NAS 앱을 뜻한다 (패키지 이름이 판마다 달라서 따로 찾는다). */
private fun Hub.openPhoneApp(name: String, packageName: String) {
    if (packageName.equals("ugreen", ignoreCase = true)) return launchNas()
    val intent = context.packageManager.getLaunchIntentForPackage(packageName)
        ?: return show("${name}을(를) 이 폰에서 찾을 수 없습니다", error = true)
    context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
}

/**
 * PC에 로그인해 있는 사용자의 화면에서 프로그램을 실행한다 (탐색기에서 더블클릭한 것과 같다).
 * SSH로 바로 실행하면 보이지 않는 곳에서 뜨기 때문에, 예약 작업을 거쳐 사용자 화면에서 띄운다.
 */
private fun Hub.launchOnPc(shortcut: Shortcut) {
    val d = device
    val path = shortcut.path.trim().replace("'", "''")
    if (path.isEmpty()) return
    if (!d.isConfigured) return show("PC 명령을 보내려면 설정에서 주소와 Windows 사용자 이름을 넣어 주세요.", error = true)
    if (!online) return show("PC가 꺼져 있습니다", error = true)
    // 실행 파일이면 이미 떠 있는지 먼저 본다 (두 번 뜨지 않게). 떠 있으면 종료 코드 3.
    val script = """
        ${'$'}path = '$path'
        if (${'$'}path -like '*.exe') {
          ${'$'}name = [IO.Path]::GetFileNameWithoutExtension(${'$'}path)
          if (Get-Process -Name ${'$'}name -ErrorAction SilentlyContinue) { exit 3 }
        }
        ${'$'}a = New-ScheduledTaskAction -Execute 'explorer.exe' -Argument ('"' + ${'$'}path + '"')
        ${'$'}p = New-ScheduledTaskPrincipal -UserId "${'$'}env:COMPUTERNAME\${'$'}env:USERNAME" -LogonType Interactive
        Register-ScheduledTask -TaskName 'RemoteHubLaunch' -Action ${'$'}a -Principal ${'$'}p -Force | Out-Null
        Start-ScheduledTask -TaskName 'RemoteHubLaunch'
    """.trimIndent()
    show("${shortcut.name} 실행하는 중…")
    viewModelScope.launch {
        val result = pcQueue.withLock { ssh.run(d.host, d.username, PcCommands.powershell(script)) }
        when (result.status) {
            0 -> show("${shortcut.name}을(를) PC에서 실행했습니다")
            3 -> show("${shortcut.name}은(는) PC에서 이미 실행 중입니다")
            else -> show("실행하지 못했습니다: ${result.reason}", error = true)
        }
    }
}
