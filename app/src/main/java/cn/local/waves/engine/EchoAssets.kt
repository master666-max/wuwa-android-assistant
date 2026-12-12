package cn.local.waves.engine

import org.json.JSONObject

/**
 * 声骸 assets 的纯解析函数（不碰 Context/文件），方便 JVM 单测直接读仓库里的真实 JSON。
 * [WeightStore] 负责把文本读出来、叠用户覆盖，这里只做结构解析。
 */
object EchoAssets {

    fun parseSubMeta(json: String): Map<SubStat, EchoSubMeta> {
        val stats = JSONObject(json).optJSONObject("stats") ?: return emptyMap()
        val names = stats.names() ?: return emptyMap()
        return (0 until names.length()).mapNotNull { i ->
            val key = names.getString(i)
            val stat = SubStat.fromKey(key) ?: return@mapNotNull null
            val o = stats.optJSONObject(key) ?: return@mapNotNull null
            EchoSubMeta(
                stat = stat,
                cnName = o.optString("name", key),
                aliases = stringList(o.optJSONArray("aliases")),
                valuePerRoll = o.optDouble("perRoll", 0.0),
                isPercent = o.optBoolean("percent", true),
            )
        }.associateBy { it.stat }
    }

    fun parseProfiles(json: String): List<WeightProfile> {
        val root = JSONObject(json)
        val defaultMainBonus = root.optDouble("mainBonus", 10.0)
        val array = root.optJSONArray("profiles") ?: return emptyList()
        return (0 until array.length()).mapNotNull { i ->
            val o = array.optJSONObject(i) ?: return@mapNotNull null
            val id = o.optString("id").takeIf { it.isNotBlank() } ?: return@mapNotNull null
            WeightProfile(
                id = id,
                name = o.optString("name", id),
                weights = parseWeights(o.optJSONObject("weights")),
                preferredMain = stringList(o.optJSONArray("preferredMain")).mapNotNull { SubStat.fromKey(it) }.toSet(),
                mainBonus = o.optDouble("mainBonus", defaultMainBonus),
            )
        }
    }

    fun parseWeights(obj: JSONObject?): Map<SubStat, Double> {
        if (obj == null) return emptyMap()
        val names = obj.names() ?: return emptyMap()
        return (0 until names.length()).mapNotNull { i ->
            val key = names.getString(i)
            val stat = SubStat.fromKey(key) ?: return@mapNotNull null
            stat to obj.optDouble(key, 0.0)
        }.toMap()
    }

    private fun stringList(arr: org.json.JSONArray?): List<String> =
        if (arr == null) emptyList() else (0 until arr.length()).map { arr.getString(it) }
}
