package cn.local.waves.ui.common

import android.view.View
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView

/** 用 WebView 渲染官方图文（Wiki 正文、公告正文）；禁用 JS 与本地文件访问。 */
@Composable
fun HtmlArticle(
    html: String,
    modifier: Modifier = Modifier,
    baseUrl: String = "https://prod-alicdn-community.kurobbs.com/",
) {
    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            WebView(ctx).apply {
                setBackgroundColor(android.graphics.Color.TRANSPARENT)
                settings.javaScriptEnabled = false
                settings.allowFileAccess = false
                settings.allowContentAccess = false
                settings.loadsImagesAutomatically = true
                settings.blockNetworkImage = false
                isVerticalScrollBarEnabled = false
                overScrollMode = View.OVER_SCROLL_NEVER
                webViewClient = object : WebViewClient() {
                    override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean = true
                }
            }
        },
        update = { web ->
            web.loadDataWithBaseURL(baseUrl, html, "text/html", "utf-8", null)
        },
    )
}

/** 给只含正文片段的 HTML 套上暗色排版。 */
fun wrapArticleDocument(body: String): String = buildString {
    append("<!doctype html><html><head><meta charset=\"utf-8\">")
    append("<meta name=\"viewport\" content=\"width=device-width, initial-scale=1\">")
    append("<style>").append(ARTICLE_CSS).append("</style></head><body>")
    append(body)
    append("</body></html>")
}

private const val ARTICLE_CSS = """
:root{color-scheme:dark}
*{box-sizing:border-box}
body{margin:0;padding:0 2px 32px;background:transparent;color:#E8ECF1;font-family:sans-serif;font-size:14px;line-height:1.75;-webkit-text-size-adjust:100%}
h1,h2,h3{color:#F3F3F3}
p{color:#D8DEE6;margin:8px 0}
span{color:inherit!important}
img{max-width:100%!important;height:auto!important;border-radius:10px;display:block;margin:8px 0}
table{width:100%!important;border-collapse:collapse!important;font-size:12px;margin:8px 0}
td,th{border:1px solid rgba(255,255,255,.14)!important;padding:6px 8px!important;color:#E8ECF1!important;background:transparent!important}
hr{border:none;border-top:1px solid rgba(255,255,255,.10);margin:14px 0}
a{color:#D4B163}
"""