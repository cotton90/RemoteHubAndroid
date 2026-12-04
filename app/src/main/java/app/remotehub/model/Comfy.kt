package app.remotehub.model

/** ComfyBox / ComfyUI의 생성 상태 한 번 */
data class ComfyState(
    val serverUp: Boolean,        // ComfyUI가 켜져 있는지
    val running: Int,             // 지금 생성 중인 작업 수
    val pending: Int,             // 대기 중인 작업 수
    val elapsed: Int?,            // 지금 작업이 시작된 뒤 지난 시간(초). 모르면 null
    val lastFinished: Long,       // 마지막으로 끝난 작업의 완료 시각 (PC 시계, 유닉스 초). 없으면 0
    val lastSeconds: Int,         // 마지막 작업에 걸린 시간(초)
    val averageSeconds: Int,      // 최근 작업들의 평균 소요 시간(초)
) {
    val isGenerating: Boolean get() = running > 0
}

/** ComfyBox 생성 탭의 워크플로우 하나 */
data class ComfyFlow(
    val id: String,
    val name: String,
    val averageSeconds: Int,      // 한 번 만드는 데 걸린 평균 시간(초). 모르면 0
    val live: Boolean,            // ComfyUI에 탭이 열려 있어 지금 생성할 수 있는지
    val wanted: Int,              // 아직 남은 생성 횟수
    val queued: Int,              // 그중 ComfyUI 대기열에 들어가 있는 수
    val asked: Int = 0,           // 이번 묶음에서 요청한 수
    val got: Int = 0,             // 그중 만들어진 수
    val running: Boolean = false, // 지금 이 워크플로우를 만들고 있는지
    /** 화면에 보여 줄 남은 횟수: 방금 누른 − / + 가 아직 PC에 닿기 전에도 바로 반영된 값 */
    val shownRuns: Int = wanted,
)

/** ComfyBox 자체의 상태 */
data class ComfyBoxState(
    val running: Boolean,         // ComfyBox가 PC에서 켜져 있는지
    val answered: Boolean,        // 켜져 있고 물음에 답했는지
    val comfyUI: String,          // idle, starting, running, stopping
    val flows: List<ComfyFlow>,
    val planUntil: Long = 0,      // 연속 생성이 끝나는 시각 (PC 시계, 유닉스 초). 아니면 0
    val planMode: String = "",
    val percent: Int = 0,         // 지금 만들고 있는 것의 진행률(%)
    val done: Int = 0,
    val whenDone: String = "",    // 모두 끝나면: ""(그대로), sleep(절전), shutdown(종료)
) {
    val hasWork: Boolean get() = flows.any { it.wanted > 0 || it.queued > 0 }
}

/** ComfyBox에 보내는 요청 */
enum class ComfyRequest(val wire: String) {
    StartComfyUI("start"), StopComfyUI("stop"), StopAll("stopall"), PlanStop("planstop"), Quit("quit"),
}
