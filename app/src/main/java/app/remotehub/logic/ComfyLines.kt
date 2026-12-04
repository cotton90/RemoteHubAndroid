// PC의 comfy.ps1이 보내는 줄을 읽는다.
//   COMFY|켜짐|생성 중|대기|지금|시작|마지막 완료|마지막 소요|평균|만든 수
//   BOX|0 꺼짐, 1 답함, 2 켜졌지만 답 없음|ComfyUI 상태|워크플로우들|연속 생성 끝 시각|방식|진행률|끝난 수|모두 끝나면
//   워크플로우 하나: id,이름,평균,열림,남은 횟수,대기,요청,완료,생성 중 (id와 이름은 base64)

package app.remotehub.logic

import android.util.Base64
import app.remotehub.model.ComfyBoxState
import app.remotehub.model.ComfyFlow
import app.remotehub.model.ComfyState

internal object ComfyLines {
    fun state(line: String): ComfyState? {
        val p = line.trim().split("|")
        if (p.size < 9 || p[0] != "COMFY") return null
        val n = p.subList(1, 9).map { it.toLongOrNull() ?: return null }
        val (now, started) = n[3] to n[4]
        return ComfyState(serverUp = n[0] == 1L, running = n[1].toInt(), pending = n[2].toInt(),
                          elapsed = if (started > 0) maxOf(0, now - started).toInt() else null,
                          lastFinished = n[5], lastSeconds = n[6].toInt(), averageSeconds = n[7].toInt())
    }

    fun box(line: String): ComfyBoxState? {
        val p = line.trim().split("|")
        if (p.size < 4 || p[0] != "BOX") return null
        val flows = p[3].split(";").mapNotNull { item ->
            val f = item.split(",")
            if (f.size < 6) return@mapNotNull null
            ComfyFlow(id = plain(f[0]) ?: return@mapNotNull null, name = plain(f[1]) ?: return@mapNotNull null,
                      averageSeconds = f[2].toIntOrNull() ?: 0, live = f[3] == "1",
                      wanted = f[4].toIntOrNull() ?: 0, queued = f[5].toIntOrNull() ?: 0,
                      asked = f.getOrNull(6)?.toIntOrNull() ?: 0, got = f.getOrNull(7)?.toIntOrNull() ?: 0,
                      running = f.getOrNull(8) == "1")
        }
        return ComfyBoxState(running = p[1] != "0", answered = p[1] == "1", comfyUI = p[2], flows = flows,
                             planUntil = p.getOrNull(4)?.toLongOrNull() ?: 0, planMode = p.getOrNull(5).orEmpty(),
                             percent = p.getOrNull(6)?.toIntOrNull() ?: 0, done = p.getOrNull(7)?.toIntOrNull() ?: 0,
                             whenDone = p.getOrNull(8).orEmpty())
    }

    private fun plain(text: String): String? =
        runCatching { String(Base64.decode(text, Base64.DEFAULT), Charsets.UTF_8) }.getOrNull()
}
