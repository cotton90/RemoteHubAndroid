// 그래픽카드 측정: 물어보는 것만으로 그래픽카드가 깨어 팬이 돌 수 있어서, "측정"을 누를 때만 한 번 읽는다.

package app.remotehub.logic

import androidx.lifecycle.viewModelScope
import app.remotehub.model.GpuSample
import kotlinx.coroutines.launch

internal fun Hub.startMeasureGpu() {
    val d = device
    if (state.value.gpuMeasuring || !online) return
    if (!d.isConfigured) return show("PC 명령을 보내려면 설정에서 주소와 Windows 사용자 이름을 넣어 주세요.", error = true)
    set { copy(gpuMeasuring = true) }
    viewModelScope.launch {
        val result = ssh.run(d.host, d.username,
            "nvidia-smi --query-gpu=utilization.gpu,temperature.gpu,fan.speed,power.draw --format=csv,noheader,nounits")
        set { copy(gpuMeasuring = false) }
        if (!online) return@launch   // 그 사이에 꺼졌으면 버린다
        val sample = if (result.ok) result.output.lines().firstNotNullOfOrNull { gpuSample(it) } else null
        if (sample != null) set { copy(gpu = sample) }
        else show("그래픽카드를 측정하지 못했습니다. (NVIDIA 그래픽카드가 아니거나 PC에 연결할 수 없습니다)", error = true)
    }
}

/** nvidia-smi가 낸 `사용률, 온도, 팬, 전력` 한 줄을 읽는다. */
private fun gpuSample(line: String): GpuSample? {
    val g = line.split(",").map { it.trim() }
    if (g.size < 4) return null
    return GpuSample(usage = g[0].toIntOrNull() ?: return null, temperature = g[1].toIntOrNull() ?: return null,
                     fan = g[2].toIntOrNull(), watts = g[3].toDoubleOrNull(), atMillis = System.currentTimeMillis())
}
