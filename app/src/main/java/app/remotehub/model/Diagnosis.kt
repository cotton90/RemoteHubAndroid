package app.remotehub.model

/** 연결 진단의 한 단계 */
data class DiagnosisStep(
    val id: String,
    val title: String,
    val state: State,
    val detail: String,
    /** 실패했을 때 다음에 할 일 */
    val fix: String? = null,
) {
    enum class State { Checking, Ok, Warning, Failed }
}

/** 그래픽카드를 한 번 측정한 값. 읽는 것만으로 팬이 돌 수 있어 "측정"을 누를 때만 읽는다. */
data class GpuSample(val usage: Int, val temperature: Int, val fan: Int?, val watts: Double?, val atMillis: Long)
