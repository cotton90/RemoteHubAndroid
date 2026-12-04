// 짧은 생성 요약은 항상 보이고, 펼친 조작만 패널 안에서 스크롤합니다.
package app.remotehub.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.remotehub.R
import app.remotehub.model.ComfyRequest
import app.remotehub.model.ComfyState
import app.remotehub.model.HubActions
import app.remotehub.model.HubState

/** ComfyBox 상태를 접거나 펼치고 생성 요청만 동작 계층에 전합니다. */
@Composable
internal fun ComfyBoxPanel(
    state: HubState, actions: HubActions, expanded: Boolean, onExpandedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    var planOpen by rememberSaveable { mutableStateOf(false) }
    val bodyScroll = rememberScrollState()
    val box = state.comfyBox
    val enabled = state.comfyBusy == null && state.busy == null
    val boxState = if (box?.answered == true) box.comfyUI else "idle"
    val flows = box?.flows.orEmpty().filter { it.live || it.wanted > 0 || it.queued > 0 || it.asked > 0 }
    val shape = RoundedCornerShape(16.dp)
    val sky = Color(0xFF73C7FF)
    val lilac = Color(0xFFB09EED)
    Column(
        modifier.fillMaxWidth().clip(shape)
            .background(Brush.linearGradient(listOf(sky.copy(alpha = 0.13f), lilac.copy(alpha = 0.10f))))
            .border(1.dp, Brush.linearGradient(listOf(sky.copy(alpha = 0.45f), lilac.copy(alpha = 0.30f))), shape)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(Modifier.fillMaxWidth()
            .semantics { contentDescription = "ComfyBox 상태"; stateDescription = if (expanded) "펼쳐짐" else "접힘" }
            .clickable(role = Role.Button, onClickLabel = if (expanded) "접기" else "펴기") { onExpandedChange(!expanded) },
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            Image(painterResource(R.drawable.comfybox), contentDescription = null, Modifier.size(18.dp))
            Text("ComfyBox", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            Text(state.comfyBusy ?: if (box?.running == true && !box.answered) "응답 기다리는 중…" else comfyStatus(state.comfy),
                Modifier.weight(1f), fontSize = 10.sp, lineHeight = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            Icon(if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore, null, Modifier.size(16.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        ProgressMeter((box?.percent ?: 0).coerceIn(0, 100) / 100f, sky, lilac)
        if (expanded) {
            Column(Modifier.weight(1f, fill = false).verticalScroll(bodyScroll), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(comfyStatus(state.comfy) + " · 총 ${box?.done ?: 0}개", fontSize = 10.sp, lineHeight = 14.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                when (boxState) {
                    "starting" -> Text("ComfyUI 켜는 중…", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    "stopping" -> Text("ComfyUI 끄는 중…", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    "running" -> {
                        if (flows.isEmpty()) Text("ComfyUI에 열린 워크플로우 탭을 읽는 중이거나 없습니다",
                            fontSize = 11.sp, lineHeight = 15.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        flows.forEachIndexed { index, flow ->
                            ComfyFlowRow(flow, box?.percent ?: 0, enabled, actions)
                            if (index != flows.lastIndex) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 0.5.dp)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            if ((box?.planUntil ?: 0) > 0) {
                                ConfirmControl("연속 생성 멈춤\n" + clockTime(box!!.planUntil * 1000) + "까지", enabled, Modifier.weight(1f)) {
                                    actions.comfy(ComfyRequest.PlanStop)
                                }
                            } else {
                                QuietButton("연속 생성", { planOpen = true }, Modifier.weight(1f),
                                    enabled = enabled && flows.any { it.live })
                            }
                            ConfirmControl("전체 중단", enabled && (box?.hasWork == true || (box?.planUntil ?: 0) > 0), Modifier.weight(1f)) {
                                actions.comfy(ComfyRequest.StopAll)
                            }
                            ConfirmControl("ComfyUI 끄기", enabled, Modifier.weight(1f), tint = MaterialTheme.colorScheme.error) {
                                actions.comfy(ComfyRequest.StopComfyUI)
                            }
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("모두 끝나면", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf("그대로" to "", "절전" to "sleep", "종료" to "shutdown").forEach { (title, mode) ->
                                    val current = box?.whenDone.orEmpty()
                                    val tint = when (mode) { "sleep" -> TileColors.Sleep; "shutdown" -> TileColors.Shutdown; else -> Color(0xFF707077) }
                                    QuietButton(title, { if (current != mode) actions.setWhenDone(mode) }, Modifier.weight(1f),
                                        enabled = enabled, selected = current == mode, tint = tint)
                                }
                            }
                        }
                    }
                    else -> QuietButton(if (state.comfy?.serverUp == true) "ComfyBox에 연결" else "ComfyUI 켜기",
                        { actions.comfy(ComfyRequest.StartComfyUI) }, Modifier.fillMaxWidth(), enabled = enabled, tint = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }
    if (planOpen) PlanMenu(flows.filter { it.live }, enabled, actions, onDismiss = { planOpen = false })
}

private fun comfyStatus(comfy: ComfyState?): String {
    if (comfy == null) return "불러오는 중…"
    if (!comfy.serverUp) return "ComfyUI 꺼짐"
    if (!comfy.isGenerating) return "쉬는 중" + if (comfy.lastFinished > 0 && comfy.lastSeconds > 0) " · 최근 " + durationText(comfy.lastSeconds) else ""
    return "생성 중" + (comfy.elapsed?.let { " " + durationText(it) } ?: "") +
        (if (comfy.averageSeconds > 0) " / 약 " + durationText(comfy.averageSeconds) else "") +
        (if (comfy.pending > 0) " · 대기 ${comfy.pending}" else "")
}
