package cn.local.waves.data

import org.json.JSONArray
import org.json.JSONObject

fun JSONObject.textOrNull(key: String): String? =
    if (isNull(key)) null else optString(key).takeIf { it.isNotBlank() && it != "null" }

fun JSONObject.strOrNum(key: String): String {
    val value = opt(key) ?: return ""
    return when (value) {
        is JSONObject, is JSONArray -> value.toString()
        else -> value.toString()
    }
}

fun JSONObject.intOr(key: String, default: Int = 0): Int = if (isNull(key)) default else optInt(key, default)

fun JSONObject.longOr(key: String, default: Long = 0L): Long = if (isNull(key)) default else optLong(key, default)

fun JSONObject.boolOr(key: String, default: Boolean = false): Boolean =
    if (isNull(key)) default else optBoolean(key, default)

fun JSONObject.arr(key: String): JSONArray = optJSONArray(key) ?: JSONArray()

fun JSONObject.obj(key: String): JSONObject? = optJSONObject(key)

fun <T> JSONArray.mapObjects(transform: (JSONObject) -> T): List<T> =
    (0 until length()).mapNotNull { i -> optJSONObject(i)?.let(transform) }

fun JSONObject.keyNames(): List<String> {
    val names = names() ?: return emptyList()
    return (0 until names.length()).map { names.getString(it) }
}

fun JSONObject.knownStatLines(skip: Set<String> = emptySet()): List<StatLine> {
    val result = mutableListOf<StatLine>()
    keyNames().forEach { key ->
        if (key in skip) return@forEach
        val value = opt(key)
        when {
            value is JSONObject || value is JSONArray -> Unit
            value == null || value == JSONObject.NULL -> Unit
            else -> result.add(StatLine(key, value.toString()))
        }
    }
    return result
}
