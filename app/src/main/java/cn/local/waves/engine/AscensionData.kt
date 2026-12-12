package cn.local.waves.engine

import android.content.Context
import org.json.JSONObject

/** 声骸强化曲线（回本参考）。读不到就用一个安全默认。 */
data class AscensionData(val maxLevel: Int, val expToMaxByCost: Map<Int, Int>) {
    fun expFor(cost: Int): Int? = expToMaxByCost[cost]

    companion object {
        val FALLBACK = AscensionData(25, mapOf(1 to 12800, 3 to 32000, 4 to 62000))

        fun load(context: Context): AscensionData {
            val root = try {
                JSONObject(context.applicationContext.assets.open("game/echo_ascension.json")
                    .bufferedReader().use { it.readText() })
            } catch (_: Exception) {
                return FALLBACK
            }
            val table = root.optJSONObject("expToMaxByCost")
            val map = if (table == null || table.names() == null) FALLBACK.expToMaxByCost
            else buildMap {
                val names = table.names()!!
                for (i in 0 until names.length()) {
                    val raw = names.getString(i)
                    val key = raw.toIntOrNull() ?: continue
                    put(key, table.optInt(raw))
                }
            }
            return AscensionData(root.optInt("maxLevel", 25), map)
        }
    }
}
