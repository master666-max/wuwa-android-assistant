package cn.local.waves.ui.login

import android.annotation.SuppressLint
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.webkit.JavascriptInterface
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import androidx.webkit.WebViewAssetLoader

/**
 * 极验 v4 人机验证的宿主 WebView。
 *
 * - 用 [WebViewAssetLoader] 把内置 `geetest.html` 挂到 https 域（`appassets.androidplatform.net`）下，
 *   给极验一个正常 https origin，避免 file:// 被风控判死；极验自己的远程脚本仍走真实网络。
 * - 通过 `WaveCaptcha` JS 接口把 proof 回抛主线程。
 * - UA 用一条常规手机 Chrome，保证极验按移动端（client_type=web_mobile）出简化交互。
 *
 * ⚠️ 需真机验证：极验是否接受本 WebView 环境。失败会回调 onFail，上层保留手动 token 导入兜底。
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun GeetestWebView(
    onSuccess: (String) -> Unit,
    onFail: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val main = remember { Handler(Looper.getMainLooper()) }

    AndroidView(
        modifier = modifier.fillMaxSize(),
        factory = { context ->
            buildWebView(context, main, onSuccess, onFail)
        },
    )
}

private const val ASSET_URL = "https://appassets.androidplatform.net/assets/geetest.html"
private const val TAG = "GeetestWebView"

private fun buildWebView(
    context: Context,
    main: Handler,
    onSuccess: (String) -> Unit,
    onFail: (String) -> Unit,
): WebView {
    val loader = WebViewAssetLoader.Builder()
        .addPathHandler("/assets/", WebViewAssetLoader.AssetsPathHandler(context))
        .build()

    return WebView(context).apply {
        settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            // 故意不改 UA：伪造高版本 Chrome UA 会被极验指纹判定为环境异常（实测报 Network failure）。
            // 用 WebView 真实 UA 即可，极验正常出滑块。
            loadWithOverviewMode = true
            useWideViewPort = true
        }

        addJavascriptInterface(
            object {
                @JavascriptInterface
                fun onSuccess(json: String) {
                    Log.i(TAG, "JS bridge onSuccess proof=$json")
                    main.post { onSuccess(json) }
                }

                @JavascriptInterface
                fun onFail(msg: String) {
                    Log.i(TAG, "JS bridge onFail msg=$msg")
                    main.post { onFail(msg) }
                }
            },
            "WaveCaptcha",
        )

        webViewClient = object : WebViewClient() {
            override fun shouldInterceptRequest(
                view: WebView,
                request: WebResourceRequest,
            ): WebResourceResponse? = loader.shouldInterceptRequest(request.url)

            override fun onReceivedError(
                view: WebView,
                request: WebResourceRequest,
                error: android.webkit.WebResourceError,
            ) {
                Log.w(TAG, "net error ${error.errorCode} ${request.url} desc=${error.description}")
            }
        }

        webChromeClient = object : android.webkit.WebChromeClient() {
            override fun onConsoleMessage(message: android.webkit.ConsoleMessage): Boolean {
                Log.i(TAG, "console[${message.messageLevel()}] ${message.sourceId()}:${message.lineNumber()} ${message.message()}")
                return true
            }
        }

        loadUrl(ASSET_URL)
    }
}
