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
    /** 이 폰의 SSH 공개 키 (PC와 공유기에 등록할 한 줄). 아직 없으면 null */
    val publicKey: String? = null,
    /** 폰의 Tailscale이 꺼져 있는 것으로 보이는지 */
    val tailscaleOff: Boolean = false,
    /** 앱 잠금: 지문이나 화면 잠금으로 열어야 하는 상태인지 */
    val locked: Boolean = false,
    val log: List<LogEntry> = emptyList(),
)

data class PcStats(val cpuPercent: Int, val ramUsedMb: Int, val ramTotalMb: Int) {
    val ramPercent: Int get() = if (ramTotalMb > 0) ramUsedMb * 100 / ramTotalMb else 0
}

data class LogEntry(val timeMillis: Long, val text: String, val isError: Boolean)

/** 화면에서 일어난 일을 동작(logic)에 전하는 통로 */
interface HubActions {
    fun powerOn()
    fun run(action: PcAction)
    fun setLights(dark: Boolean)
    fun lockPc()
    /** 폰의 Windows App(원격 데스크톱)을 연다 */
    fun openRemoteDesktop()
    /** 폰에 설치된 UGREEN NAS 앱을 연다 (Mac에서는 웹 주소로 열던 바로가기) */
    fun openNas()
    fun saveDevice(device: Device)
    /** PC 설정 스크립트(이 폰의 키 포함)를 클립보드에 복사한다 */
    fun copySetupScript()
    fun copyPublicKey()
    /** 화면이 보이는 동안만 PC 상태를 받는다 */
    fun setVisible(visible: Boolean)
    /** CPU·램은 상태 패널을 펼친 동안만 받는다 */
    fun setStatsOpen(open: Boolean)
    fun unlock()
    fun dismissError()
}
