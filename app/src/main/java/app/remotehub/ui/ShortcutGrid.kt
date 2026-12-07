// PC의 바로가기와 폰에서 여는 바로가기를 같은 Mac식 격자에 놓습니다.
package app.remotehub.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.NorthEast
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.remotehub.R
import app.remotehub.model.HubActions
import app.remotehub.model.HubState
import app.remotehub.model.Reach
import app.remotehub.model.Shortcut

/** 짧게 누르면 열고, 길게 누르면 편집하는 두 칸 격자입니다. */
@Composable
internal fun ShortcutGrid(state: HubState, actions: HubActions, tileSize: Dp = 54.dp) {
    var editorOpen by rememberSaveable { mutableStateOf(false) }
    var editingId by rememberSaveable { mutableStateOf<String?>(null) }
    val shortcuts = state.device.shortcuts.take(Shortcut.MAX)
    // Mac처럼 네 칸이 차면 더하기 타일은 숨긴다 (그 뒤로는 타일을 길게 눌러 고친다).
    val count = 1 + shortcuts.size + if (shortcuts.size < 3) 1 else 0
    val online = state.reach == Reach.Online
    val iconSize = tileSize * (20f / 54f)
    Column(Modifier.width(tileSize * 2 + 10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        repeat((count + 1) / 2) { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                repeat(2) { column ->
                    val index = row * 2 + column
                    when {
                        index == 0 -> ShortcutTile("원격 접속", TileColors.Remote, dimmed = state.reach == Reach.Offline,
                            style = ShortcutStyle.Primary, size = tileSize,
                            enabled = state.device.isConfigured && state.reach != Reach.Unknown && state.busy == null,
                            onClick = actions::openRemoteDesktop) {
                            ShortcutGlyph(nas = false, Modifier.size(iconSize))
                        }
                        index <= shortcuts.size -> {
                            val shortcut = shortcuts[index - 1]
                            val nas = shortcut.isNas
                            val nasOff = nas && state.nasReach == Reach.Offline
                            val nasBusy = nas && state.nasBusy != null
                            val appIcon = if (shortcut.isPhoneApp) rememberPhoneAppIcon(shortcut.path.trim().removePrefix("app:").trim()) else null
                            val tint = if (shortcut.isComfyBox) Color(0xFF212433) else if (nasOff) Color(0xFF737373)
                                       else if (nas) TileColors.Nas else shortcutTint(shortcut.name)
                            ShortcutTile(shortcut.name, tint, size = tileSize,
                                style = if (appIcon != null) ShortcutStyle.Bare else ShortcutStyle.Solid,
                                enabled = shortcut.opensOnPhone || (online && state.busy == null),
                                dimmed = (!shortcut.opensOnPhone && !online) || nasOff,
                                running = shortcut.isComfyBox && online && state.comfyBox?.running == true,
                                progress = if (shortcut.isComfyBox && online && state.comfy?.isGenerating == true)
                                    (state.comfyBox?.percent ?: 5) / 100f else null,
                                // NAS는 꺼져 있으면 전원 표시, 켜져 있으면 빛과 "열기" 표시 (Mac과 같다)
                                badge = if (nasOff) Icons.Rounded.PowerSettingsNew else if (shortcut.isLink) Icons.Outlined.NorthEast else null,
                                glow = nas && state.nasReach == Reach.Online, busy = nasBusy,
                                onLongPress = { editingId = shortcut.id; editorOpen = true }, onClick = { actions.launch(shortcut) }) {
                                when {
                                    shortcut.isComfyBox -> Image(painterResource(R.drawable.comfybox), contentDescription = null, Modifier.size(tileSize * (34f / 54f)))
                                    appIcon != null -> Image(appIcon, contentDescription = null, Modifier.size(tileSize))
                                    nas -> ShortcutGlyph(nas = true, Modifier.size(tileSize * 0.5f))
                                    else -> Text(shortcut.initials, color = Color.White,
                                        fontSize = (tileSize.value * 17f / 54f).sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                                }
                            }
                        }
                        index < count -> ShortcutTile("바로가기 추가", Color(0xFF8E8E93), size = tileSize, onClick = { editingId = null; editorOpen = true }) {
                            Icon(Icons.Outlined.Add, contentDescription = null, Modifier.size(iconSize), tint = Color.White)
                        }
                        else -> Spacer(Modifier.size(tileSize))
                    }
                }
            }
        }
    }
    if (editorOpen) ShortcutEditor(shortcuts.firstOrNull { it.id == editingId }, actions, onDismiss = { editorOpen = false })
}

private fun shortcutTint(name: String): Color {
    val palette = listOf(Color(0xFF30B0C7), Color(0xFF5856D6), Color(0xFFFF9500),
        Color(0xFFFF2D55), Color(0xFF34C759), Color(0xFFAF52DE))
    val sum = name.codePoints().toArray().fold(0) { total, point -> (total + point) % 9973 }
    return palette[sum % palette.size]
}
