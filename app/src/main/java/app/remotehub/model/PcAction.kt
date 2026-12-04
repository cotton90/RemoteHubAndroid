package app.remotehub.model

/** PC에 보내는 전원·화면 명령 */
enum class PcAction(val label: String, val command: String) {
    MonitorOff("모니터 끄기", "schtasks /run /tn RemoteHubMonitorOff"),
    Sleep("절전", "shutdown /h"),
    Restart("재시작", "shutdown /r /t 0"),
    Shutdown("종료", "shutdown /s /t 0");

    /** 실수로 누르지 않게 길게 눌러야 하는 명령 */
    val needsHold: Boolean get() = this == Restart || this == Shutdown

    /** PC를 내리는 명령 */
    val powersDown: Boolean get() = this != MonitorOff
}
