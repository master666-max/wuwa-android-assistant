package cn.local.waves.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit
import kotlin.coroutines.coroutineContext

class GachaApi {

    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .callTimeout(30, TimeUnit.SECONDS)
        .build()

    suspend fun fetch(
        params: GachaParams,
        onProgress: (done: Int, pool: GachaPool) -> Unit = { _, _ -> },
    ): GachaFetchResult = withContext(Dispatchers.IO) {
        val host = if (GachaUrlParser.isGlobal(params)) {
            "https://gmserver-api.aki-game2.net/gacha/record/query"
        } else {
            "https://gmserver-api.aki-game2.com/gacha/record/query"
        }
        val serverId = params.serverId.takeIf { it.isNotBlank() }
            ?: GachaUrlParser.serverIdFor(params.playerId)
            ?: GachaUrlParser.FALLBACK_SERVERS.first()

        val records = mutableListOf<GachaRecord>()
        val failed = mutableListOf<GachaPool>()
        var consecutiveErrors = 0
        var successPools = 0

        GachaPool.entries.forEachIndexed { index, pool ->
            coroutineContext.ensureActive()
            val outcome: Pair<Boolean, List<GachaRecord>>? = try {
                val body = JSONObject()
                    .put("playerId", params.playerId)
                    .put("recordId", params.recordId)
                    .put("cardPoolId", params.cardPoolId)
                    .put("cardPoolType", pool.id)
                    .put("serverId", serverId)
                    .put("languageCode", params.languageCode)
                    .toString()
                    .toRequestBody("application/json; charset=utf-8".toMediaType())
                val request = Request.Builder().url(host).post(body).build()
                client.newCall(request).execute().use { response ->
                    val text = response.body?.string().orEmpty()
                    val root = JSONObject(text)
                    if (root.optInt("code", -1) != 0) {
                        false to emptyList()
                    } else {
                        true to parse(pool, root.optJSONArray("data"))
                    }
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (_: Exception) {
                null
            }

            when {
                outcome == null -> {
                    consecutiveErrors++
                    failed.add(pool)
                    if (consecutiveErrors >= 3 && successPools == 0) {
                        return@withContext GachaFetchResult(
                            records = records,
                            failedPools = failed,
                            error = "连续 $consecutiveErrors 个卡池连接失败，请检查网络",
                        )
                    }
                }

                !outcome.first -> {
                    consecutiveErrors = 0
                    failed.add(pool)
                }

                else -> {
                    consecutiveErrors = 0
                    successPools++
                    records.addAll(outcome.second)
                }
            }
            onProgress(index + 1, pool)
            delay(120)
        }

        GachaFetchResult(
            records = records,
            failedPools = failed,
            invalid = successPools == 0,
            error = if (successPools == 0) "没有拿到任何卡池数据，record_id 可能已过期" else null,
        )
    }

    private fun parse(pool: GachaPool, array: JSONArray?): List<GachaRecord> {
        if (array == null) return emptyList()
        return buildList {
            for (i in 0 until array.length()) {
                val item = array.optJSONObject(i) ?: continue
                val name = item.textOrNull("name") ?: continue
                val time = item.textOrNull("time") ?: continue
                add(
                    GachaRecord(
                        poolId = pool.id,
                        cardPoolType = item.textOrNull("cardPoolType").orEmpty(),
                        resourceId = item.optInt("resourceId"),
                        qualityLevel = item.optInt("qualityLevel"),
                        resourceType = item.textOrNull("resourceType").orEmpty(),
                        name = name,
                        count = item.optInt("count", 1).coerceAtLeast(1),
                        time = time,
                    ),
                )
            }
        }
    }

    private fun JSONObject.textOrNull(key: String): String? =
        if (isNull(key)) null else optString(key).takeIf { it.isNotBlank() && it != "null" }
}
