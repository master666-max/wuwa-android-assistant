package cn.local.waves.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/**
 * scoreecho 识图评分（scoreecho.loping151.site）。
 *
 * ⚠️ 未实测：endpoint 名（/score_zh、/score_en）来自 README，字段与鉴权形态没抓到源码。
 * 没有 WavesToken 时上层不发请求。图片先过 [ImageCompress]（≤1MB、限速）。
 */
class ScoreEchoApi(private val raw: RawStore? = null) {

    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .callTimeout(90, TimeUnit.SECONDS)
        .build()

    enum class Lang(val endpoint: String) { ZH("/score_zh"), EN("/score_en") }

    suspend fun score(
        token: String,
        image: ImageCompress.Result,
        lang: Lang = Lang.ZH,
        weightId: String = "",
    ): ScoreEchoResult = withContext(Dispatchers.IO) {
        val body = MultipartBody.Builder().setType(MultipartBody.FORM)
            .addFormDataPart("image", "echo.jpg", image.bytes.toRequestBody("image/jpeg".toMediaType()))
            .apply {
                if (token.isNotBlank()) addFormDataPart("xwtoken", token)
                if (weightId.isNotBlank()) addFormDataPart("weight", weightId)
            }
            .build()
        val request = Request.Builder()
            .url(MAIN + lang.endpoint)
            .header("User-Agent", "WavesAssistant/1.0 (personal)")
            .post(body)
            .build()
        try {
            client.newCall(request).execute().use { resp ->
                val text = resp.body?.string().orEmpty()
                val json = runCatching { JSONObject(text) }.getOrNull()
                raw?.record("scoreecho:${lang.endpoint}", resp.code, json?.optInt("code", -1) ?: -1, text)
                ScoreEchoResult(
                    ok = resp.isSuccessful,
                    httpStatus = resp.code,
                    message = json?.optString("message").orEmpty(),
                    data = json?.opt("data"),
                    raw = text,
                )
            }
        } catch (e: Exception) {
            ScoreEchoResult(false, 0, e.message ?: "网络错误", null, "")
        }
    }

    private companion object {
        const val MAIN = "https://scoreecho.loping151.site"
    }
}

data class ScoreEchoResult(
    val ok: Boolean,
    val httpStatus: Int,
    val message: String,
    val data: Any?,
    val raw: String,
) {
    val asObject: JSONObject? get() = data as? JSONObject
}
