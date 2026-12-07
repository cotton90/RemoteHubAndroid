// 앱의 중심: 화면이 보여 주는 상태를 갖고 있고, 화면이 부탁한 일을 한다.
// 기능별 동작은 같은 폴더의 Hub….kt 파일들에 나뉘어 있다.

package app.remotehub.logic

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import app.remotehub.model.ComfyBoxState
import app.remotehub.model.ComfyFlow
import app.remotehub.model.ComfyRequest
import app.remotehub.model.Device
import app.remotehub.model.Shortcut
import app.remotehub.model.HubActions
import app.remotehub.model.HubState
import app.remotehub.model.LogEntry
import app.remotehub.model.NasConfig
import app.remotehub.model.PcAction
import app.remotehub.model.Reach
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import java.io.Closeable

class Hub(app: Application) : AndroidViewModel(app), HubActions {
    internal val context = app
    internal val settings = Settings(app)
    internal val key = SshKey(app)
    internal val ssh = Ssh(app, key)

    private val mutable = MutableStateFlow(HubState(
        device = settings.device,
        locked = settings.lockEnabled && AppLock.needed(app),
        lockEnabled = settings.lockEnabled,
        lockAfterMinutes = settings.lockAfterMinutes,
        nas = settings.nas,
    ))
    val state: StateFlow<HubState> = mutable

    /** PC에 보내는 명령을 한 줄로 세운다. 겹쳐 보내면 PC의 예약 작업이 서로 덮어쓴다. */
    internal val pcQueue = Mutex()
    /** 오래 걸리는 전원 작업 (켜지기·꺼지기를 기다리는 중) */
    internal var powerJob: Job? = null
    internal var refreshJob: Job? = null
    internal var statusJob: Job? = null
    internal var statsJob: Job? = null
    internal var statusLink: Closeable? = null
    internal var statsLink: Closeable? = null
    internal var visible = false
    internal var statsOpen = false
    private var hintJob: Job? = null
    /** PC가 연달아 응답하지 않은 횟수. 세 번 쌓여야 꺼진 것으로 본다. */
    internal var misses = 0
    internal var questionJob: Job? = null
    internal var diagnosisJob: Job? = null
    /** 이번에 켜진 뒤로 PC의 절전 예약을 확인했는지 */
    internal var sleepChecked = false

    // NAS
    internal var nasJob: Job? = null
    internal var nasQuestionJob: Job? = null
    /** NAS가 연달아 응답하지 않은 횟수 */
    internal var nasMisses = 0

    // ComfyBox
    internal var comfyJob: Job? = null
    internal var comfyLink: Closeable? = null
    /** 연결을 닫을 때마다 올린다. 닫은 연결에서 늦게 온 줄을 버리는 데 쓴다. */
    internal var comfyGeneration = 0
    /** ComfyBox가 마지막으로 알려 준 그대로의 상태 */
    internal var comfyRaw: ComfyBoxState? = null
    /** 워크플로우별로 아직 보내지 않은 − / + 누름과, 보내는 중인 목표 횟수 */
    internal val comfyPending = mutableMapOf<String, Int>()
    internal val comfyInFlight = mutableMapOf<String, Int>()
    internal var adjustSeq = 0
    internal var adjustFlushing = false
    internal var comfySeenFinished: Long? = null

    init {
        viewModelScope.launch { set { copy(publicKey = key.publicLine) } }
    }

    internal val device: Device get() = state.value.device
    internal val online: Boolean get() = state.value.reach == Reach.Online

    internal fun set(change: HubState.() -> HubState) = mutable.update(change)

    /** 안내는 잠깐, 오류는 닫을 때까지 보여 준다. 둘 다 기록에 남는다. */
    internal fun show(message: String, error: Boolean = false) {
        val entry = LogEntry(System.currentTimeMillis(), message, error)
        set { copy(log = (listOf(entry) + log).take(100), hint = if (error) hint else message, error = if (error) message else this.error) }
        if (error) return
        hintJob?.cancel()
        hintJob = viewModelScope.launch {
            delay(3000)
            set { copy(hint = null) }
        }
    }

    // MARK: 화면이 부탁하는 일 (HubActions)

    override fun askPower() = startAskPower()
    override fun answerPower(yes: Boolean) = startAnswerPower(yes)
    override fun answerWakeConnect(yes: Boolean) = startAnswerWakeConnect(yes)
    override fun answerScreenWarning(lock: Boolean) = startAnswerScreenWarning(lock)
    override fun cancelBusy() = stopWaiting()
    override fun scheduleSleep(minutes: Int) = startScheduleSleep(minutes)
    override fun cancelSleep() = startCancelSleep()

    override fun launch(shortcut: Shortcut) = startLaunch(shortcut)
    override fun saveShortcut(shortcut: Shortcut) = startSaveShortcut(shortcut)
    override fun deleteShortcut(shortcut: Shortcut) = startDeleteShortcut(shortcut)

    override fun answerComfyQuit(yes: Boolean) = startAnswerComfyQuit(yes)
    override fun comfy(request: ComfyRequest) = startComfy(request)
    override fun adjustRuns(flow: ComfyFlow, by: Int) = startAdjustRuns(flow, by)
    override fun setRuns(flow: ComfyFlow, to: Int) = startSetRuns(flow, to)
    override fun startPlan(flow: ComfyFlow?, minutes: Int) = startComfyPlan(flow, minutes)
    override fun setWhenDone(mode: String) = startWhenDone(mode)

    override fun measureGpu() = startMeasureGpu()
    override fun runDiagnosis() = startDiagnosis()
    override fun stopDiagnosis() = stopDiagnosisNow()
    override fun copyDiagnosis() = copy("연결 확인", diagnosisText(), "연결 확인 결과를 복사했습니다")
    override fun copyLog() = copy("활동 기록", logText(), "활동 기록을 복사했습니다")
    override fun clearLog() = set { copy(log = emptyList()) }

    override fun powerOn() = startPowerOn()
    override fun run(action: PcAction) = startAction(action)
    override fun setLights(dark: Boolean) = startLights(dark)
    override fun lockPc() = startLockPc()
    /** 켜져 있으면 Windows App을 열고, 꺼져 있으면 켜고 접속할지 먼저 묻는다. */
    override fun openRemoteDesktop() = if (online || Network.formatMac(device.mac) == null) launchRemoteDesktop() else askWakeConnect()
    override fun copySetupScript() = copy("PC 설정 스크립트", PcCommands.registerKey(key.publicLine), "스크립트를 복사했습니다. PC의 관리자 PowerShell에 붙여 넣으세요.")
    override fun copyPublicKey() = copy("SSH 공개 키", key.publicLine, "이 폰의 키를 복사했습니다")
    override fun dismissError() = set { copy(error = null) }
    override fun unlock() = AppLock.ask("ianRemote 잠금 풀기") { set { copy(locked = false) } }
    override fun setLockEnabled(enabled: Boolean) = changeLockEnabled(enabled)
    override fun setLockAfter(minutes: Int) = changeLockAfter(minutes)

    override fun lockNow() { if (AppLock.lockedAtStart(this)) set { copy(locked = true) } }

    override fun askNasWake() = startAskNasWake()
    override fun answerNasWake(yes: Boolean) = startAnswerNasWake(yes)
    override fun saveNas(config: NasConfig) = keepNas(config)
    override fun closePage() = set { copy(page = null) }

    override fun saveDevice(device: Device) {
        settings.device = device
        set { copy(device = device, reach = Reach.Unknown) }
        misses = 0
        stopStreams()
        show("설정을 저장했습니다")
    }

    override fun setVisible(visible: Boolean) {
        this.visible = visible
        if (visible) { startRefreshing(); startNasRefreshing() }
        else { refreshJob?.cancel(); nasJob?.cancel(); stopStreams() }
    }

    override fun setStatsOpen(open: Boolean) {
        statsOpen = open
        syncStreams()
    }

    private fun logText(): String {
        val clock = java.text.SimpleDateFormat("MM-dd HH:mm:ss", java.util.Locale.KOREA)
        return state.value.log.joinToString("\n") { clock.format(java.util.Date(it.timeMillis)) + (if (it.isError) " [오류] " else " ") + it.text }
    }

    override fun onCleared() = stopStreams()
}
