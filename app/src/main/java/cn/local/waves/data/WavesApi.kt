package cn.local.waves.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/**
 * 第三方「维」排行/资料接口（wh.loping151.site）。
 *
 * ⚠️ 未实测：本机的 XutheringWavesUID 源码里只有这些端点的 pydantic 模型（`xw-api/wwapi.py`），
 * 真正的 HTTP 调用与鉴权形态在插件的 rank 模块里、没抓到。因此这里：
 *  - 端点路径照 `wwapi.py:8-29` 落地；
 *  - 鉴权统一走 [AUTH_STYLE] 一个常量，实测后只改这一处；
 *  - 每个响应都进 [RawStore]，配合诊断页校准；
 *  - 没有 WavesToken 时上层直接进锁定态，不发这些请求。
 * 所以「接口存在」不等于「已验证可用」，UI 与文档都必须如实标注。
 */
class WavesApi(private val raw: RawStore? = null) {

    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .callTimeout(30, TimeUnit.SECONDS)
        .build()

    /** 鉴权形态：实测后只改这一个枚举 + [decorate]。 */
    enum class AuthStyle {
        /** 请求头 `token: <wavesToken>`（和库街区一致，最可能）。 */
        HEADER_TOKEN,

        /** 请求头 `xwtoken: <wavesToken>`（scoreecho README 提到 xwtoken）。 */
        HEADER_XWTOKEN,

        /** 查询参数 `?token=<wavesToken>`。 */
        QUERY_TOKEN,

        /** 匿名，无需鉴权（pool/list、appear_rate、code 这类）。 */
        NONE,
    }

    private companion object {
        const val MAIN = "https://wh.loping151.site"

        /** 改成实测确认的形态即可，全类共用。 */
        val AUTH_STYLE: AuthStyle = AuthStyle.HEADER_TOKEN

        val JSON = "application/json; charset=utf-8".toMediaType()
    }

    // ---------------------------------------------------------------- 排行

    suspend fun rank(token: String, body: JSONObject): WavesResult =
        post("/top/waves/rank", body, token, needsAuth = true)

    suspend fun cardsRank(token: String, body: JSONObject): WavesResult =
        post("/top/waves/cards/rank", body, token, needsAuth = true)

    suspend fun totalRank(token: String, body: JSONObject): WavesResult =
        post("/top/waves/total/rank", body, token, needsAuth = true)

    suspend fun phantomTotalRank(token: String, body: JSONObject): WavesResult =
        post("/top/waves/phantom/total/rank", body, token, needsAuth = true)

    suspend fun oneChar(token: String, body: JSONObject): WavesResult =
        post("/top/waves/one", body, token, needsAuth = true)

    /** 角色榜的筛选项（能力探测会用，成本最低）。 */
    suspend fun charOptions(token: String, charId: Int): WavesResult =
        get("/top/waves/char/options", mapOf("char_id" to charId.toString()), token, needsAuth = true)

    suspend fun slashRank(token: String, body: JSONObject): WavesResult =
        post("/top/waves/slash/rank", body, token, needsAuth = true)

    suspend fun matrixRank(token: String, body: JSONObject): WavesResult =
        post("/top/waves/matrix/rank", body, token, needsAuth = true)

    // ---------------------------------------------------------------- 匿名可读

    suspend fun holdRates(charId: Int): WavesResult =
        get("/api/waves/hold/rates", mapOf("char_id" to charId.toString()), "", needsAuth = false)

    suspend fun poolList(): WavesResult =
        get("/api/waves/pool/list", emptyMap(), "", needsAuth = false)

    suspend fun towerAppearRate(): WavesResult =
        get("/api/waves/abyss/appear_rate", emptyMap(), "", needsAuth = false)

    suspend fun slashAppearRate(): WavesResult =
        get("/api/waves/slash/appear_rate", emptyMap(), "", needsAuth = false)

    suspend fun matrixAppearRate(): WavesResult =
        get("/api/waves/matrix/appear_rate", emptyMap(), "", needsAuth = false)

    /** 兑换码清单（bot 侧同源，未实测）。 */
    suspend fun codes(): WavesResult =
        get("/top/waves/code", emptyMap(), "", needsAuth = false)

    // ---------------------------------------------------------------- 上传（默认不在 UI 暴露）

    suspend fun uploadPanel(token: String, body: JSONObject): WavesResult =
        post("/top/waves/upload", body, token, needsAuth = true)

    suspend fun uploadAbyss(token: String, body: JSONObject): WavesResult =
        post("/top/waves/abyss/upload", body, token, needsAuth = true)

    suspend fun uploadSlash(token: String, body: JSONObject): WavesResult =
        post("/top/waves/slash/upload", body, token, needsAuth = true)

    suspend fun uploadMatrix(token: String, body: JSONObject): WavesResult =
        post("/top/waves/matrix/upload", body, token, needsAuth = true)

    // ---------------------------------------------------------------- 内部

    private suspend fun post(path: String, body: JSONObject, token: String, needsAuth: Boolean): WavesResult =
        withContext(Dispatchers.IO) {
            val url = buildUrl(path, token, needsAuth)
            val request = Request.Builder()
                .url(url)
                .post(body.toString().toRequestBody(JSON))
                .apply { decorate(token, needsAuth) }
                .build()
            execute(request, path)
        }

    private suspend fun get(path: String, query: Map<String, String>, token: String, needsAuth: Boolean): WavesResult =
        withContext(Dispatchers.IO) {
            val url = buildUrl(path, token, needsAuth, query)
            val request = Request.Builder()
                .url(url)
                .get()
                .apply { decorate(token, needsAuth) }
                .build()
            execute(request, path)
        }

    private fun buildUrl(path: String, token: String, needsAuth: Boolean, query: Map<String, String> = emptyMap()): String {
        val pairs: MutableList<Pair<String, String>> = query.toList().toMutableList()
        if (needsAuth && AUTH_STYLE == AuthStyle.QUERY_TOKEN && token.isNotBlank()) pairs += "token" to token
        val sb = StringBuilder(MAIN).append(path)
        if (pairs.isNotEmpty()) {
            sb.append('?').append(pairs.joinToString("&") { (k, v) -> "$k=${java.net.URLEncoder.encode(v, "UTF-8")}" })
        }
        return sb.toString()
    }

    private fun okhttp3.Request.Builder.decorate(token: String, needsAuth: Boolean) {
        header("User-Agent", "WavesAssistant/1.0 (personal)")
        if (!needsAuth || token.isBlank()) return
        when (AUTH_STYLE) {
            AuthStyle.HEADER_TOKEN -> header("token", token)
            AuthStyle.HEADER_XWTOKEN -> header("xwtoken", token)
            AuthStyle.QUERY_TOKEN -> Unit // 已在 URL 里
            AuthStyle.NONE -> Unit
        }
    }

    private fun execute(request: Request, path: String): WavesResult = try {
        client.newCall(request).execute().use { resp ->
            val text = resp.body?.string().orEmpty()
            val json = runCatching { JSONObject(text) }.getOrNull()
            val code = json?.optInt("code", if (resp.isSuccessful) 0 else -1) ?: -1
            raw?.record("waves:$path", resp.code, code, text)
            WavesResult(
                ok = resp.isSuccessful && code == 0,
                httpStatus = resp.code,
                code = code,
                message = json?.optString("message").orEmpty(),
                data = json?.opt("data"),
                raw = text,
            )
        }
    } catch (e: Exception) {
        WavesResult(ok = false, httpStatus = 0, code = -1, message = e.message ?: "网络错误", data = null, raw = "")
    }
}

/** 统一返回壳：`data` 可能是对象也可能是数组，交给上层按需解析。 */
data class WavesResult(
    val ok: Boolean,
    val httpStatus: Int,
    val code: Int,
    val message: String,
    val data: Any?,
    val raw: String,
) {
    val asObject: JSONObject? get() = data as? JSONObject
    val needsToken: Boolean get() = code != 0 && (httpStatus == 401 || httpStatus == 403 || message.contains("token", true))
}
