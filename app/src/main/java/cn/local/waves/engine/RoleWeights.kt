package cn.local.waves.engine

import android.content.Context
import cn.local.waves.data.keyNames
import org.json.JSONArray
import org.json.JSONObject

/** 一个角色的专属权重模板（来自 XWUID 权重快照）。 */
data class RoleWeightTemplate(
    val roleId: String,
    val name: String,
    val roleName: String,
    val label: String,
    val weights: Map<SubStat, Double>,
    val preferredMain: Set<SubStat>,
    val tiers: Map<SubStat, String>,
)

class RoleWeightStore(context: Context) {

    private val appContext = context.applicationContext
    private val templates: Map<String, RoleWeightTemplate> by lazy { load() }

    fun templateFor(roleId: String?): RoleWeightTemplate? = roleId?.let { templates[it] }

    fun profileFor(roleId: String?): WeightProfile? = templateFor(roleId)?.let { template ->
        WeightProfile(
            id = "role:${template.roleId}",
            name = if (template.label.isBlank()) template.roleName else "${template.roleName} · ${template.label}",
            weights = template.weights,
            preferredMain = template.preferredMain,
            mainBonus = 10.0,
            tiers = template.tiers,
            source = "XWUID 权重快照（GPL-3.0）",
        )
    }

    private fun load(): Map<String, RoleWeightTemplate> {
        val raw = runCatching {
            appContext.assets.open("game/echo_role_weights.json").bufferedReader().use { it.readText() }
        }.getOrNull() ?: return emptyMap()
        return runCatching { parseRoleWeights(raw) }.getOrDefault(emptyMap())
    }
}

fun parseRoleWeights(raw: String): Map<String, RoleWeightTemplate> {
    val roles = JSONObject(raw).optJSONObject("roles") ?: return emptyMap()
    return buildMap {
        roles.keyNames().forEach { roleId ->
            val obj = roles.optJSONObject(roleId) ?: return@forEach
            val weightsObj = obj.optJSONObject("weights") ?: JSONObject()
            val weights = buildMap {
                weightsObj.keyNames().forEach { statKey ->
                    SubStat.fromKey(statKey)?.let { put(it, weightsObj.optDouble(statKey, 0.0)) }
                }
            }
            val preferred = obj.optJSONArray("preferredMain").asStringList()
                .mapNotNull { SubStat.fromKey(it) }.toSet()
            val tiersObj = obj.optJSONObject("tiers") ?: JSONObject()
            val tiers = buildMap {
                tiersObj.keyNames().forEach { statKey ->
                    val tier = tiersObj.optString(statKey)
                    if (tier.isNotBlank()) SubStat.fromKey(statKey)?.let { put(it, tier) }
                }
            }
            put(
                roleId,
                RoleWeightTemplate(
                    roleId = roleId,
                    name = obj.optString("name", "角色 $roleId"),
                    roleName = obj.optString("roleName", obj.optString("name", roleId)),
                    label = obj.optString("label"),
                    weights = weights,
                    preferredMain = preferred,
                    tiers = tiers,
                ),
            )
        }
    }
}

private fun JSONArray?.asStringList(): List<String> {
    if (this == null) return emptyList()
    return (0 until length()).mapNotNull { index ->
        optString(index).takeIf { it.isNotBlank() }
    }
}