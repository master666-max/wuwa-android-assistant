package cn.local.waves.engine

import android.content.Context
import org.json.JSONObject

/**
 * 声骸权重表读写：从 assets 读种子，叠一层用户覆盖（SharedPreferences）。
 *
 * 覆盖只存「和种子不同的值」，删除覆盖即回退到 assets 默认，保证 assets 永远是可信基线。
 * [load] 会顺带把别名装进 [SubStatCatalog]，让中文词条识别跟着数据表走。
 */
class WeightStore(context: Context) {

    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    /** 读取并合并出当前生效的权重表。 */
    fun load(): WeightTable {
        val subMeta = readSubMeta()
        SubStatCatalog.install(subMeta.mapValues { (_, m) -> m.aliases })
        val profiles = readProfiles()
        return WeightTable(subMeta = subMeta, profiles = profiles)
    }

    private fun readSubMeta(): Map<SubStat, EchoSubMeta> {
        val base = EchoAssets.parseSubMeta(readAsset("game/echo_sub_props.json"))
        return base.mapValues { (stat, m) ->
            val override = prefs.getFloat("perRoll_${stat.key}", m.valuePerRoll.toFloat()).toDouble()
            m.copy(valuePerRoll = override)
        }
    }

    private fun readProfiles(): List<WeightProfile> =
        EchoAssets.parseProfiles(readAsset("game/echo_suit_weights.json")).map { p ->
            p.copy(
                weights = mergeWeights(p.id, p.weights),
                mainBonus = prefs.getFloat("mainBonus_${p.id}", p.mainBonus.toFloat()).toDouble(),
            )
        }

    private fun mergeWeights(profileId: String, seed: Map<SubStat, Double>): Map<SubStat, Double> {
        val raw = prefs.getString("weights_$profileId", null) ?: return seed
        val overrides = EchoAssets.parseWeights(JSONObject(raw))
        return (seed.keys + overrides.keys).associateWith { overrides[it] ?: seed[it] ?: 0.0 }
    }

    /** 覆盖某个副词条的每档增量。传 null 删除覆盖回退默认。 */
    fun setPerRoll(stat: SubStat, value: Double?) = edit { editor ->
        if (value == null) editor.remove("perRoll_${stat.key}") else editor.putFloat("perRoll_${stat.key}", value.toFloat())
        editor.apply()
    }

    /** 覆盖一个画像的权重（整表写入）。传 null 删除覆盖。 */
    fun setProfileWeights(profileId: String, weights: Map<SubStat, Double>?) = edit { editor ->
        if (weights == null) {
            editor.remove("weights_$profileId")
        } else {
            val obj = JSONObject()
            weights.forEach { (stat, w) -> obj.put(stat.key, w) }
            editor.putString("weights_$profileId", obj.toString())
        }
        editor.apply()
    }

    fun resetAll() = prefs.edit().clear().apply()

    private fun edit(block: (android.content.SharedPreferences.Editor) -> Unit) = block(prefs.edit())

    private fun readAsset(assetPath: String): String = try {
        appContext.assets.open(assetPath).bufferedReader().use { it.readText() }
    } catch (_: Exception) {
        "{}"
    }

    private companion object {
        const val PREFS = "echo_overrides"
    }
}
