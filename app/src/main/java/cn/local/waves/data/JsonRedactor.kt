package cn.local.waves.data

import org.json.JSONArray
import org.json.JSONObject

object JsonRedactor {

    private val SENSITIVE_EXACT = setOf(
        "token", "b-at", "bat", "authorization", "password", "passwd",
        "mobile", "phone", "did", "imei", "devcode", "deviceid", "distinct_id",
        "record_id", "recordid", "gee_test_data", "geetest", "stoken",
        // 账号与社区身份
        "userid", "username", "nickname", "rolename", "roleid", "playerid",
        "ipregion", "signature", "email", "openid", "sessionid", "loginid",
    )

    fun redactJson(raw: String): String {
        val trimmed = raw.trim()
        return try {
            when {
                trimmed.startsWith("[") -> redactArray(JSONArray(raw)).toString()
                trimmed.startsWith("{") -> redactObject(JSONObject(raw)).toString()
                else -> maskQueryPairs(raw)
            }
        } catch (_: Exception) {
            maskQueryPairs(raw)
        }
    }

    fun redactObject(obj: JSONObject): JSONObject {
        obj.keyNames().forEach { key ->
            val lowered = key.lowercase()
            val sensitive = lowered in SENSITIVE_EXACT || lowered.contains("token") || lowered == "uid"
            if (sensitive) {
                val keepTail = if (lowered in setOf("uid", "roleid", "userid", "playerid")) 4 else 0
                obj.put(key, maskValue(obj.opt(key), keepTail))
            } else {
                when (val value = obj.opt(key)) {
                    is JSONObject -> obj.put(key, redactObject(value))
                    is JSONArray -> obj.put(key, redactArray(value))
                    else -> Unit
                }
            }
        }
        return obj
    }

    fun redactArray(array: JSONArray): JSONArray {
        for (i in 0 until array.length()) {
            when (val value = array.opt(i)) {
                is JSONObject -> array.put(i, redactObject(value))
                is JSONArray -> array.put(i, redactArray(value))
                else -> Unit
            }
        }
        return array
    }

    private fun maskValue(value: Any?, keepTail: Int): String {
        val text = value?.toString().orEmpty()
        if (text.isEmpty()) return "***"
        return if (keepTail > 0 && text.length > keepTail) "***" + text.takeLast(keepTail) else "***"
    }

    private fun maskQueryPairs(raw: String): String {
        var out = raw
        listOf(
            "token", "b-at", "did", "mobile", "record_id", "devCode", "stoken",
            "user_id", "role_id", "player_id", "userName",
        ).forEach { key ->
            out = out.replace(Regex("""(?i)(\b${Regex.escape(key)}=)[^&\s"]+""")) { match ->
                match.value.substringBefore("=") + "=***"
            }
        }
        return out
    }
}
