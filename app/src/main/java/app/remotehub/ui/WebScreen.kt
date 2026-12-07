// 웹 바로가기(NAS 대시보드 등)를 앱 안에서 보여 주는 화면입니다. 위 막대에 닫기·새로 고침·브라우저로 열기를 둡니다.
package app.remotehub.ui

import android.webkit.WebView
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import app.remotehub.logic.newPageView
import app.remotehub.model.WebPage

/** 뒤로 가기는 먼저 페이지 안에서 한 걸음 돌아가고, 더 돌아갈 곳이 없으면 닫습니다. */
@Composable
internal fun WebScreen(page: WebPage, onClose: () -> Unit) {
    var view by remember { mutableStateOf<WebView?>(null) }
    var loading by remember { mutableStateOf(true) }
    var failed by remember { mutableStateOf<String?>(null) }
    val browser = LocalUriHandler.current
    BackHandler { view?.takeIf { it.canGoBack() }?.goBack() ?: onClose() }

    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().height(48.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onClose) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "닫기") }
            Text(page.title, Modifier.weight(1f), fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
            IconButton(onClick = { view?.reload() }) { Icon(Icons.Outlined.Refresh, contentDescription = "새로 고침") }
            IconButton(onClick = { runCatching { browser.openUri(view?.url ?: page.url) } }) {
                Icon(Icons.AutoMirrored.Outlined.OpenInNew, contentDescription = "브라우저로 열기")
            }
        }
        Box(Modifier.fillMaxWidth().height(2.dp)) {
            if (loading) LinearProgressIndicator(Modifier.fillMaxSize())
        }
        Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
            AndroidView(modifier = Modifier.fillMaxSize(),
                factory = { context -> newPageView(context, page.url, { loading = it }, { failed = it }).also { view = it } },
                onRelease = { it.destroy() })
            failed?.let {
                Text("${page.title}을(를) 열지 못했습니다.\n$it\n\n꺼져 있거나 Tailscale이 꺼져 있을 수 있습니다.",
                    Modifier.fillMaxSize().padding(28.dp), textAlign = TextAlign.Center, fontSize = 15.sp, lineHeight = 22.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
