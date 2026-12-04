// 평소에는 물결을, 답이 필요할 때는 Mac과 같은 질문과 안내를 보여 줍니다.
package app.remotehub.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.remotehub.R
import app.remotehub.model.HubActions
import app.remotehub.model.HubState
import app.remotehub.model.Reach

/** 기다리는 일과 확인 질문을 같은 자리에 놓아 다음 행동을 분명하게 합니다. */
@Composable
internal fun PcStatusLine(state: HubState, localHint: String?, actions: HubActions, onSettings: () -> Unit) {
    if (state.busy != null) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                CircularProgressIndicator(Modifier.size(14.dp), color = MaterialTheme.colorScheme.onSurfaceVariant, strokeWidth = 1.5.dp)
                Text(state.busy, fontSize = 12.sp, lineHeight = 17.sp, textAlign = TextAlign.Center)
            }
            QuietButton("기다리기 중단", actions::cancelBusy)
        }
        return
    }
    when {
        state.powerQuestion != null -> { QuestionPrompt(if (state.powerQuestion) "PC를 켤까요?" else "PC를 끌까요?", actions::answerPower); return }
        state.screenWarning && state.reach == Reach.Online -> { QuestionPrompt("PC 화면이 열려 있습니다. 지금 잠글까요?", actions::answerScreenWarning); return }
        state.wakeConnectQuestion -> { QuestionPrompt("PC가 꺼져 있습니다. 켜고 바로 원격 접속할까요?", actions::answerWakeConnect); return }
        state.comfyQuitQuestion -> {
            val question = when {
                state.comfy?.isGenerating == true || state.comfyBox?.hasWork == true -> "생성 중인 작업이 있어요. 전체 중단하고 ComfyUI까지 끄고 종료할까요?"
                state.comfy?.serverUp == true || (state.comfyBox?.comfyUI ?: "idle") != "idle" -> "ComfyUI까지 끄고 ComfyBox를 종료할까요?"
                else -> "ComfyBox를 종료할까요?"
            }
            QuestionPrompt(question, actions::answerComfyQuit)
            return
        }
    }
    val message = state.error ?: localHint ?: state.hint ?: if (state.tailscaleOff) "이 폰의 Tailscale을 켜 주세요." else null
    Box(Modifier.fillMaxWidth().heightIn(min = 42.dp), contentAlignment = Alignment.Center) {
        if (message != null) {
            Row(Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite },
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp, Alignment.CenterHorizontally)) {
                Text(message, Modifier.weight(1f, fill = false), fontSize = 12.sp, lineHeight = 17.sp, textAlign = TextAlign.Center,
                    color = if (state.error != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface)
                if (state.error != null) {
                    IconButton(onClick = actions::dismissError) {
                        Icon(Icons.Outlined.Close, contentDescription = "오류 안내 닫기", Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        } else if (!state.device.isConfigured) {
            TextButton(onClick = onSettings) { Text("설정에서 PC 등록하기", fontSize = 12.sp) }
        } else {
            val online = state.reach == Reach.Online
            Image(painterResource(R.drawable.deco_wave),
                contentDescription = when (state.reach) { Reach.Online -> "PC 켜져 있음"; Reach.Offline -> "PC 꺼져 있거나 연결되지 않음"; Reach.Unknown -> "PC 상태 확인 중" },
                modifier = Modifier.fillMaxWidth().height(40.dp).alpha(if (online) 1f else 0.4f),
                colorFilter = if (online) null else ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) }))
        }
    }
}

/** 예와 아니요는 화면 상태를 직접 바꾸지 않고 질문을 만든 동작에 답합니다. */
@Composable
private fun QuestionPrompt(question: String, answer: (Boolean) -> Unit) {
    Column(Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite }, horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(question, fontSize = 12.sp, lineHeight = 17.sp, textAlign = TextAlign.Center)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            QuietButton("예", { answer(true) }, Modifier.width(64.dp), tint = MaterialTheme.colorScheme.primary)
            QuietButton("아니요", { answer(false) }, Modifier.width(64.dp))
        }
    }
}
