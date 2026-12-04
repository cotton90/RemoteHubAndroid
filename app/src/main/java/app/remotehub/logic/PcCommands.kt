// PC에 보내는 명령과 스크립트를 만든다.

package app.remotehub.logic

import android.content.Context
import android.util.Base64

object PcCommands {
    /** PowerShell 스크립트 한 덩어리를 명령줄 하나로 만든다. */
    fun powershell(script: String): String =
        "powershell -NoProfile -EncodedCommand " + Base64.encodeToString(script.toByteArray(Charsets.UTF_16LE), Base64.NO_WRAP)

    /** 긴 스크립트는 명령줄에 싣지 못하므로, 입력으로 넘겨받아 실행하게 한다. */
    val runScriptFromInput: String = powershell("\$s = [Console]::In.ReadToEnd(); Invoke-Expression \$s")

    /** 본체 불빛 끄기·켜기 (PC에 설치된 lights.ps1) */
    fun lights(dark: Boolean): String =
        "powershell -NoProfile -ExecutionPolicy Bypass -File C:\\ProgramData\\RemoteHub\\lights.ps1 " + if (dark) "off" else "on"

    /** PC 화면 잠그기: 로그인한 사용자의 화면 안에서 실행해야 해서 예약 작업으로 돌린다. */
    val lockScreen: String = powershell(
        """
        ${'$'}a = New-ScheduledTaskAction -Execute 'rundll32.exe' -Argument 'user32.dll,LockWorkStation'
        ${'$'}p = New-ScheduledTaskPrincipal -UserId "${'$'}env:COMPUTERNAME\${'$'}env:USERNAME" -LogonType Interactive
        Register-ScheduledTask -TaskName 'RemoteHubLock' -Action ${'$'}a -Principal ${'$'}p -Force | Out-Null
        Start-ScheduledTask -TaskName 'RemoteHubLock'
        """.trimIndent()
    )

    /** 이 폰의 키를 PC에 등록하는 스크립트 (PC의 관리자 PowerShell에 붙여 넣는다). */
    fun registerKey(publicLine: String): String =
        """
        ${'$'}key = '$publicLine'
        ${'$'}file = "${'$'}env:ProgramData\ssh\administrators_authorized_keys"
        if (-not (Select-String -Path ${'$'}file -SimpleMatch ${'$'}key -Quiet)) { Add-Content -Path ${'$'}file -Value ${'$'}key -Encoding ascii }
        Write-Host '이 폰의 키를 등록했습니다.'
        """.trimIndent()

    /** ComfyBox 상태를 계속 보내 주는 스크립트. exePath: PC에 있는 ComfyBox.exe의 경로 */
    fun comfyWatch(context: Context, exePath: String): String =
        asset(context, "comfy").replace("__COMFYBOX_EXE__", quoted(exePath))

    /** ComfyBox에 요청 하나를 보내는 스크립트. flow: 대상 워크플로우의 id (필요할 때만) */
    fun comfyRequest(context: Context, action: String, count: Int, exePath: String, flow: String): String =
        asset(context, "comfy-do")
            .replace("__ACTION__", action)
            .replace("__FLOW__", Base64.encodeToString(flow.toByteArray(), Base64.NO_WRAP))
            .replace("__COUNT__", count.toString())
            .replace("__COMFYBOX_EXE__", quoted(exePath))

    /** PowerShell의 작은따옴표 문자열 안에 넣을 수 있게 한다. */
    private fun quoted(text: String): String = text.replace("'", "''")

    /** 앱에 넣어 둔 PC용 스크립트 (assets/pc) */
    fun asset(context: Context, name: String): String =
        context.assets.open("pc/$name.ps1").bufferedReader().use { it.readText() }
}
