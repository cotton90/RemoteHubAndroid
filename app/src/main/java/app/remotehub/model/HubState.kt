package app.remotehub.model

/** 화면이 그리는 데 필요한 모든 것. 화면(ui)은 이것을 읽기만 하고, 바꾸는 일은 HubActions에 부탁한다. */
data class HubState(
    val device: Device = Device(),
    val reach: Reach = Reach.Unknown,
    /** 진행 중인 작업의 안내 문구. 있는 동안 버튼을 잠근다. */
    val busy: String? = null,
    /** 잠깐 보여 주는 한 줄 안내와, 조금 더 오래 보여 주는 오류 */
    val hint: String? = null,
    val error: String? = null,
    /** PC가 알려 준 상태. 아직 모르면 null */
    val screenLocked: Boolean? = null,
    val lightsDark: Boolean? = null,
    val monitorOff: Boolean? = null,
    val stats: PcStats? = null,
    /** PC까지의 응답 속도(ms). 모르면 null */
    val latencyMs: Int? = null,
    val gpu: GpuSample? = null,
    val gpuMeasuring: Boolean = false,

    // 모니터 아래에 뜨는 질문들 (Mac 앱과 같다)
    /** true = "켤까요?", false = "끌까요?" */
    val powerQuestion: Boolean? = null,
    /** "켜고 바로 원격 접속할까요?" */
    val wakeConnectQuestion: Boolean = false,
    /** "PC 화면이 열려 있습니다. 잠글까요?" */
    val screenWarning: Boolean = false,
    /** 켜져 있는 ComfyBox 바로가기를 다시 눌렀을 때: "ComfyBox를 종료할까요?" */
    val comfyQuitQuestion: Boolean = false,

    /** 예약 절전 시각. 없으면 null */
    val sleepAtMillis: Long? = null,

    // ComfyBox (바로가기에 ComfyBox가 있을 때만 값이 온다)
    val comfy: ComfyState? = null,
    val comfyBox: ComfyBoxState? = null,
    /** 지금 보내고 있는 ComfyBox 요청 (보내는 동안 버튼을 잠근다) */
    val comfyBusy: String? = null,

    val diagnosis: List<DiagnosisStep> = emptyList(),
    val diagnosisRunning: Boolean = false,
    /** 이 폰의 SSH 공개 키 (PC와 공유기에 등록할 한 줄). 아직 없으면 null */
    val publicKey: String? = null,
    /** 폰의 Tailscale이 꺼져 있는 것으로 보이는지 */
    val tailscaleOff: Boolean = false,
    /** 앱 잠금: 지문이나 화면 잠금으로 열어야 하는 상태인지 */
    val locked: Boolean = false,
    /** 앱 잠금을 쓰는지 (끄면 앱을 열 때 지문을 묻지 않는다) */
    val lockEnabled: Boolean = true,
    /** 앱을 나간 뒤 다시 잠그기까지의 시간(분). 0 = 나가면 바로, -1 = 앱을 새로 켤 때만 */
    val lockAfterMinutes: Int = 1,
    val log: List<LogEntry> = emptyList(),

    // NAS (Mac 앱과 같다: 상태 확인과 켜기)
    val nas: NasConfig = NasConfig(),
    val nasReach: Reach = Reach.Unknown,
    /** NAS를 켜는 동안의 안내 문구 */
    val nasBusy: String? = null,
    /** 모니터 아래의 질문: "NAS를 켤까요?" */
    val nasQuestion: Boolean = false,
    /** 앱 안에서 열어 둔 웹 페이지. 없으면 null */
    val page: WebPage? = null,
)

data class PcStats(val cpuPercent: Int, val ramUsedMb: Int, val ramTotalMb: Int,
                   /** PC가 마지막으로 켜진 시각. 모르면 null */
                   val bootedAtMillis: Long? = null) {
    val ramPercent: Int get() = if (ramTotalMb > 0) ramUsedMb * 100 / ramTotalMb else 0
}

data class LogEntry(val timeMillis: Long, val text: String, val isError: Boolean)

/** 화면에서 일어난 일을 동작(logic)에 전하는 통로 */
interface HubActions {
    // 전원
    /** 모니터 그림을 눌렀을 때: 꺼져 있으면 "켤까요?", 켜져 있으면 "끌까요?"를 묻는다 */
    fun askPower()
    fun answerPower(yes: Boolean)
    /** 꺼진 PC에서 원격 접속 타일을 눌렀을 때 뜨는 "켜고 바로 원격 접속할까요?"에 답한다 */
    fun answerWakeConnect(yes: Boolean)
    fun answerScreenWarning(lock: Boolean)
    /** 오래 걸리는 작업 기다리기를 그만둔다 */
    fun cancelBusy()
    fun scheduleSleep(minutes: Int)
    fun cancelSleep()

    // 바로가기
    fun launch(shortcut: Shortcut)
    fun saveShortcut(shortcut: Shortcut)
    fun deleteShortcut(shortcut: Shortcut)

    // ComfyBox
    fun answerComfyQuit(yes: Boolean)
    fun comfy(request: ComfyRequest)
    /** 워크플로우의 남은 횟수를 늘리거나 줄인다 (여러 번 눌러도 모아서 보낸다) */
    fun adjustRuns(flow: ComfyFlow, by: Int)
    fun setRuns(flow: ComfyFlow, to: Int)
    /** 연속 생성: flow가 null이면 열린 워크플로우를 차례로 */
    fun startPlan(flow: ComfyFlow?, minutes: Int)
    /** 모두 끝나면: ""(그대로), "sleep", "shutdown" */
    fun setWhenDone(mode: String)

    // 패널의 도구
    fun measureGpu()
    fun runDiagnosis()
    fun stopDiagnosis()
    fun copyDiagnosis()
    fun copyLog()
    fun clearLog()

    fun powerOn()
    fun run(action: PcAction)
    fun setLights(dark: Boolean)
    fun lockPc()
    /** 폰의 Windows App(원격 데스크톱)을 연다 */
    fun openRemoteDesktop()
    fun saveDevice(device: Device)
    /** PC 설정 스크립트(이 폰의 키 포함)를 클립보드에 복사한다 */
    fun copySetupScript()
    fun copyPublicKey()
    /** 화면이 보이는 동안만 PC 상태를 받는다 */
    fun setVisible(visible: Boolean)
    /** CPU·램은 상태 패널을 펼친 동안만 받는다 */
    fun setStatsOpen(open: Boolean)
    fun unlock()
    /** 앱 잠금을 켜거나 끈다. 끌 때는 본인 확인을 한 번 거친다. */
    fun setLockEnabled(enabled: Boolean)
    /** 자동 잠금 시간(분)을 바꾼다. 0 = 나가면 바로, -1 = 앱을 새로 켤 때만 */
    fun setLockAfter(minutes: Int)
    /** 지금 바로 앱을 잠근다 */
    fun lockNow()
    fun dismissError()

    // NAS와 앱 안의 웹 페이지
    fun askNasWake()
    fun answerNasWake(yes: Boolean)
    fun saveNas(config: NasConfig)
    fun closePage()
}
