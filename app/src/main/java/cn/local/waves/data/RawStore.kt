package cn.local.waves.data

import org.json.JSONArray
import org.json.JSONObject

class RawStore(private val cache: CacheStore) : KuroClient.RawSink {

    override fun record(path: String, status: Int, code: Int, payload: String) {
        cache.recordRaw(
            endpoint = path,
            uidMasked = "",
            httpStatus = status,
            code = code,
            payload = JsonRedactor.redactJson(payload),
        )
    }

    fun endpoints(): List<Pair<String, Int>> = cache.rawEndpoints()

    fun list(): List<RawRow> = cache.rawList()

    fun forEndpoint(endpoint: String): List<RawRow> = cache.rawFor(endpoint)

    fun clear() = cache.clearRaw()

    fun export(row: RawRow): String = JSONObject()
        .put("endpoint", row.endpoint)
        .put("ts", row.ts)
        .put("httpStatus", row.httpStatus)
        .put("code", row.code)
        .put("payload", parsePayload(row.payload))
        .toString(2)

    private fun parsePayload(raw: String): Any =
        try {
            if (raw.trimStart().startsWith("[")) JSONArray(raw) else JSONObject(raw)
        } catch (_: Exception) {
            raw
        }
}
