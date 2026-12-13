package cn.local.waves.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

/** 从 XWUID 资源库按角色拉取 calc.json（公开资源，GPL-3.0）。 */
class RoleWeightApi {

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .callTimeout(25, TimeUnit.SECONDS)
        .build()

    suspend fun fetchCalc(roleId: String): String? = withContext(Dispatchers.IO) {
        if (!ROLE_ID.matches(roleId)) return@withContext null
        val request = Request.Builder()
            .url("$BASE/$roleId/calc.json")
            .header("User-Agent", "waves-android-assistant")
            .build()
        runCatching {
            client.newCall(request).execute().use { response ->
                if (response.isSuccessful) response.body?.string() else null
            }
        }.getOrNull()
    }

    private companion object {
        const val BASE =
            "https://cnb.cool/loping151/XutheringWavesUID-Resources/-/git/raw/main/" +
                "XutheringWavesUID/resource/map/character"
        val ROLE_ID = Regex("""^\d{3,8}$""")
    }
}