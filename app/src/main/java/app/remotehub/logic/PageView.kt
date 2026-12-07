// 앱 안에서 웹 페이지를 보여 주는 창(WebView)을 만든다. 집 안의 대시보드를 크롬으로 넘기지 않고 여기서 연다.

package app.remotehub.logic

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.view.ViewGroup
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient

/** 불러오는 중인지와, 첫 화면을 못 불러왔을 때의 이유를 알려 주는 웹 창 */
@SuppressLint("SetJavaScriptEnabled")
fun newPageView(context: Context, url: String, onLoading: (Boolean) -> Unit, onFailed: (String?) -> Unit): WebView =
    WebView(context).apply {
        // 크기를 "화면에 꽉 차게"로 알려 주지 않으면 페이지가 높이를 0으로 알고 아무것도 그리지 않는다.
        layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        settings.javaScriptEnabled = true   // 대시보드는 스크립트로 그려진다
        settings.domStorageEnabled = true
        webViewClient = object : WebViewClient() {
            override fun onPageStarted(view: WebView, url: String, favicon: Bitmap?) { onLoading(true); onFailed(null) }
            override fun onPageFinished(view: WebView, url: String) = onLoading(false)
            override fun onReceivedError(view: WebView, request: WebResourceRequest, error: WebResourceError) {
                if (request.isForMainFrame) onFailed(error.description?.toString() ?: "알 수 없는 오류")
            }
        }
        loadUrl(url)
    }
