// 평소에는 물결을, 답이 필요할 때는 Mac과 같은 질문과 안내를 보여 줍니다.
package app.remotehub.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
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

/** Mac의 안내 줄과 같다: 높이가 늘 같아서 글이 떠도 아래 타일이 움직이지 않고, 글이 있을 때만 옅은 알약 바탕이 생깁니다. */
@Composable
internal fun PcStatusLine(state: HubState, localHint: String?, actions: HubActions, onSettings: () -> Unit) {
    val online = state.reach == Reach.Online
    val busy = state.busy ?: state.nasBusy
    val red = TileColors.Shutdown
    val orange = TileColors.Restart
    val blue = TileColors.Remote
    val message = busy ?: state.error ?: localHint ?: state.hint
    // 무엇을 보여 줄지 Mac과 같은 순서로 고른다.
    val content: (@Composable () -> Unit)? = when {
        state.powerQuestion != null && state.busy == null ->
            { { Question(if (state.powerQuestion) "PC를 켤까요?" else "PC를 끌까요?", if (state.powerQuestion) blue else red, actions::answerPower) } }
        state.screenWarning && online && state.busy == null ->
            { { Question("PC 화면이 열려 있습니다. 지금 잠글까요?", orange, actions::answerScreenWarning) } }
        state.wakeConnectQuestion && !online && state.busy == null ->
            { { Question("PC가 꺼져 있습니다. 켜고 바로 원격 접속할까요?", blue, actions::answerWakeConnect) } }
        state.comfyQuitQuestion && state.busy == null -> {
            val question = when {
                state.comfy?.isGenerating == true || state.comfyBox?.hasWork == true -> "생성 중인 작업이 있어요. 전체 중단하고 ComfyUI까지 끄고 종료할까요?"
                state.comfy?.serverUp == true || (state.comfyBox?.comfyUI ?: "idle") != "idle" -> "ComfyUI까지 끄고 ComfyBox를 종료할까요?"
                else -> "ComfyBox를 종료할까요?"
            }
            { Question(question, red, actions::answerComfyQuit) }
        }
        state.nasQuestion -> { { Question("NAS를 켤까요?", blue, actions::answerNasWake) } }
        message != null -> { { Notice(message, spinning = busy != null, error = busy == null && state.error != null, onDismiss = actions::dismissError) } }
        state.tailscaleOff -> { { Notice("이 폰의 Tailscale을 켜 주세요.", spinning = false, error = false, onDismiss = {}) } }
        !state.device.isConfigured -> { { MessageButton("설정에서 PC 등록하기", blue, onSettings) } }
        else -> null
    }
    val shape = RoundedCornerShape(50)
    val ink = MaterialTheme.colorScheme.onSurface
    // 줄의 높이는 물결의 높이로 고정한다.
    Box(Modifier.fillMaxWidth().height(mac(Mac.Wave)), contentAlignment = Alignment.Center) {
        if (content == null) {
            Image(painterResource(R.drawable.deco_wave),
                contentDescription = when (state.reach) { Reach.Online -> "PC 켜져 있음"; Reach.Offline -> "PC 꺼져 있거나 연결되지 않음"; Reach.Unknown -> "PC 상태 확인 중" },
                modifier = Modifier.fillMaxWidth().height(mac(Mac.Wave)).alpha(if (online) 1f else 0.4f),
                colorFilter = if (online) null else ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) }))
        } else {
            Box(Modifier.fillMaxWidth().height(mac(34f)).clip(shape).background(ink.copy(alpha = 0.045f))
                .border(0.5.dp, ink.copy(alpha = 0.07f), shape).padding(horizontal = mac(12f))
                .semantics { liveRegion = LiveRegionMode.Polite }, contentAlignment = Alignment.Center) { content() }
        }
    }
}

/** 질문 한 줄: 글 옆에 색이 있는 "예"와 색 없는 "아니요" */
@Composable
private fun Question(question: String, tint: Color, answer: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(mac(8f))) {
        LineText(question, Modifier.weight(1f, fill = false), FontWeight.Medium)
        MessageButton("예", tint) { answer(true) }
        MessageButton("아니요", null) { answer(false) }
    }
}

/** 안내 한 줄: 진행 중이면 앞에 도는 표시, 오류면 빨간 글과 닫기 */
@Composable
private fun Notice(message: String, spinning: Boolean, error: Boolean, onDismiss: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(mac(7f))) {
        if (spinning) CircularProgressIndicator(Modifier.size(mac(12f)), color = MaterialTheme.colorScheme.onSurfaceVariant, strokeWidth = 1.5.dp)
        LineText(message, Modifier.weight(1f, fill = false), if (spinning) FontWeight.Medium else FontWeight.Normal,
            if (error) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface)
        if (error) Icon(Icons.Outlined.Close, contentDescription = "오류 안내 닫기",
            Modifier.size(mac(22f)).clip(RoundedCornerShape(50)).clickable(onClick = onDismiss).padding(mac(4f)),
            tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** 긴 글은 두 줄까지, 글씨를 줄여 알약 안에 담습니다. */
@Composable
private fun LineText(text: String, modifier: Modifier, weight: FontWeight, color: Color = MaterialTheme.colorScheme.onSurface) {
    val size = if (text.length > 22) 10f else 12.5f
    Text(text, modifier, color = color, fontSize = (size * LocalMacScale.current).sp, lineHeight = (size * 1.2f * LocalMacScale.current).sp,
        fontWeight = weight, textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis)
}

/** Mac의 작은 단추: 색을 주면 채운 단추, 없으면 옅은 회색 단추 */
@Composable
private fun MessageButton(text: String, tint: Color?, onClick: () -> Unit) {
    val ink = MaterialTheme.colorScheme.onSurface
    Box(Modifier.height(mac(22f)).clip(RoundedCornerShape(mac(6f))).background(tint ?: ink.copy(alpha = 0.10f))
        .clickable(role = Role.Button, onClick = onClick).padding(horizontal = mac(10f)), contentAlignment = Alignment.Center) {
        Text(text, color = if (tint != null) Color.White else ink, fontSize = (12f * LocalMacScale.current).sp,
            fontWeight = if (tint != null) FontWeight.SemiBold else FontWeight.Normal, maxLines = 1)
    }
}
