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
import androidx.compose.material.icons.outlined.DesktopWindows
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Storage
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
import androidx.compose.ui.unit.dp
import app.remotehub.R
import app.remotehub.model.HubActions
import app.remotehub.model.HubState
import app.remotehub.model.Reach
import app.remotehub.model.Shortcut

/** 짧게 누르면 열고, 길게 누르면 편집하는 두 칸 격자입니다. */
@Composable
internal fun ShortcutGrid(state: HubState, actions: HubActions, large: Boolean = false) {
    var editorOpen by rememberSaveable { mutableStateOf(false) }
    var editingId by rememberSaveable { mutableStateOf<String?>(null) }
    val shortcuts = state.device.shortcuts.take(Shortcut.MAX)
    val count = 1 + shortcuts.size + if (shortcuts.size < Shortcut.MAX) 1 else 0
    val online = state.reach == Reach.Online
    val tileSize = if (large) 64.dp else 54.dp
    val iconSize = if (large) 26.dp else 22.dp
    Column(Modifier.width(tileSize * 2 + 10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        repeat((count + 1) / 2) { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                repeat(2) { column ->
                    val index = row * 2 + column
                    when {
                        index == 0 -> ShortcutTile("원격 접속", TileColors.Remote, dimmed = !online, size = tileSize,
                            enabled = state.device.isConfigured && state.reach != Reach.Unknown && state.busy == null,
                            onClick = actions::openRemoteDesktop) {
                            Icon(Icons.Outlined.DesktopWindows, contentDescription = null, Modifier.size(iconSize), tint = Color.White)
                        }
                        index <= shortcuts.size -> {
                            val shortcut = shortcuts[index - 1]
                            val nas = shortcut.path.contains("ugreen", ignoreCase = true) || shortcut.name.equals("NAS", ignoreCase = true)
                            val tint = when { shortcut.isComfyBox -> Color(0xFF222432); nas -> TileColors.Nas; shortcut.opensOnPhone -> Color(0xFF5856A8); else -> Color(0xFF5F769D) }
                            ShortcutTile(shortcut.name, tint, size = tileSize,
                                enabled = shortcut.opensOnPhone || (online && state.busy == null),
                                running = shortcut.isComfyBox && online && state.comfyBox?.running == true,
                                onLongPress = { editingId = shortcut.id; editorOpen = true }, onClick = { actions.launch(shortcut) }) {
                                when {
                                    shortcut.isComfyBox -> Image(painterResource(R.drawable.comfybox), contentDescription = null, Modifier.size(iconSize + 4.dp))
                                    nas -> Icon(Icons.Outlined.Storage, contentDescription = null, Modifier.size(iconSize), tint = Color.White)
                                    shortcut.isLink -> Icon(Icons.Outlined.Link, contentDescription = null, Modifier.size(iconSize), tint = Color.White)
                                    else -> Text(shortcut.initials, color = Color.White)
                                }
                            }
                        }
                        index < count -> ShortcutTile("추가", Color(0xFF96969E), size = tileSize, onClick = { editingId = null; editorOpen = true }) {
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
