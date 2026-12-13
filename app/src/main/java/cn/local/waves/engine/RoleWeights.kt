package cn.local.waves.engine

import android.content.Context
import cn.local.waves.data.RoleWeightApi
import cn.local.waves.data.keyNames
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.concurrent.ConcurrentHashMap

/** 一个角色的专属权重模板（内置快照或从 XWUID 资源库远程拉取）。 */
data class RoleWeightTemplate(
    val roleId: String,
    val name: String,
    val roleName: String,
    val label: String,
    val weights: Map<SubStat, Double>,
    val preferredMain: Set<SubStat>,
    val tiers: Map<SubStat, String>,
    val origin: String = "bundled",
)

class RoleWeightStore(context: Context) {

    private val appContext = context.applicationContext
    private val bundled: Map<String, RoleWeightTemplate> by lazy { loadBundled() }
    private val remoteTemplates = ConcurrentHashMap<String, RoleWeightTemplate>()
    private val remoteEntries = ConcurrentHashMap<String, RemoteEntry>()
    private val cacheFile = File(appContext.filesDir, CACHE_FILE)

    @Volatile
    private var cacheLoaded = false

    fun templateFor(roleId: String?): RoleWeightTemplate? {
        if (roleId == null) return null
        ensureCacheLoaded()
        return remoteTemplates[roleId] ?: bundled[roleId]
    }

    /** 需要联网更新的场景：未内置，或已缓存的远程权重过期。 */
    fun needsRemote(roleId: String?): Boolean {
        if (roleId == null) return false
        ensureCacheLoaded()
        val cached = remoteEntries[roleId]
        if (cached != null) return System.currentTimeMillis() - cached.fetchedAt > TTL_MS
        return bundled[roleId] == null
    }

    /**
     * 拉取并缓存 calc.json。
     * - 内置角色默认不联网，除非 [force]（手动「从上游更新」）。
     * - 未内置角色首次导入时拉取；失败则回退通用画像。
     */
    suspend fun ensureRemote(roleId: String, api: RoleWeightApi, force: Boolean = false): Boolean {
        ensureCacheLoaded()
        val now = System.currentTimeMillis()
        val cached = remoteEntries[roleId]
        val fresh = cached != null && now - cached.fetchedAt <= TTL_MS
        if (fresh && !force) return true
        if (!force && bundled.containsKey(roleId)) return false
        val raw = api.fetchCalc(roleId) ?: return false
        val template = parseCalcTemplate(roleId, raw) ?: return false
        remoteEntries[roleId] = RemoteEntry(now, raw)
        remoteTemplates[roleId] = template
        saveCache()
        return true
    }

    fun profileFor(roleId: String?): WeightProfile? = templateFor(roleId)?.let { template ->
        WeightProfile(
            id = "role:${template.roleId}",
            name = if (template.label.isBlank()) template.roleName else "${template.roleName} · ${template.label}",
            weights = template.weights,
            preferredMain = template.preferredMain,
            mainBonus = 10.0,
            tiers = template.tiers,
            source = if (template.origin == "remote") {
                "XWUID Resources 远程缓存（GPL-3.0）"
            } else {
                "XWUID 权重快照（GPL-3.0）"
            },
        )
    }

    private fun ensureCacheLoaded() {
        if (cacheLoaded) return
        synchronized(this) {
            if (cacheLoaded) return
            loadCache()
            cacheLoaded = true
        }
    }

    private fun loadCache() {
        val raw = runCatching { cacheFile.readText() }.getOrNull() ?: return
        val roles = runCatching { JSONObject(raw).optJSONObject("roles") }.getOrNull() ?: return
        roles.keyNames().forEach { roleId ->
            val entry = roles.optJSONObject(roleId) ?: return@forEach
            val calc = entry.optJSONObject("calc")?.toString() ?: return@forEach
            val template = parseCalcTemplate(roleId, calc) ?: return@forEach
            remoteEntries[roleId] = RemoteEntry(entry.optLong("fetchedAt"), calc)
            remoteTemplates[roleId] = template
        }
    }

    private fun saveCache() {
        runCatching {
            val roles = JSONObject()
            remoteEntries.forEach { (roleId, entry) ->
                roles.put(
                    roleId,
                    JSONObject()
                        .put("fetchedAt", entry.fetchedAt)
                        .put("calc", JSONObject(entry.calcJson)),
                )
            }
            val root = JSONObject().put("version", 1).put("roles", roles)
            val tmp = File(cacheFile.parentFile, cacheFile.name + ".tmp")
            tmp.writeText(root.toString())
            if (!tmp.renameTo(cacheFile)) {
                cacheFile.delete()
                tmp.renameTo(cacheFile)
            }
        }
    }

    private fun loadBundled(): Map<String, RoleWeightTemplate> {
        val raw = runCatching {
            appContext.assets.open("game/echo_role_weights.json").bufferedReader().use { it.readText() }
        }.getOrNull() ?: return emptyMap()
        return runCatching { parseRoleWeights(raw) }.getOrDefault(emptyMap())
    }

    private data class RemoteEntry(val fetchedAt: Long, val calcJson: String)

    private companion object {
        const val CACHE_FILE = "role_weights_dynamic.json"
        const val TTL_MS = 7L * 24 * 60 * 60 * 1000
    }
}

/** 解析内置的紧凑权重资产。 */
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

/** 把 XWUID 资源库的 calc.json 转成同样的模板；技能权重 = 技能伤害加成 × skill_weight[i]。 */
fun parseCalcTemplate(roleId: String, raw: String): RoleWeightTemplate? = runCatching {
    val obj = JSONObject(raw)
    val sub = obj.optJSONObject("sub_props") ?: JSONObject()
    val skillWeights = obj.optJSONArray("skill_weight")
    val skillBase = sub.optDouble("技能伤害加成", 0.0)
    val weights = buildMap {
        STAT_CN.forEach { (cn, stat) -> put(stat, sub.optDouble(cn, 0.0)) }
        SKILL_CN.forEach { (_, target) ->
            val ratio = skillWeights?.optDouble(target.second, 0.0) ?: 0.0
            put(target.first, skillBase * ratio)
        }
        put(SubStat.INTRO_DMG, 0.0)
        put(SubStat.FIXED_DMG, 0.0)
        put(SubStat.ELEM_DMG, 0.0)
    }
    val preferred = buildSet {
        val maxMain = obj.optJSONObject("max_main_props") ?: JSONObject()
        maxMain.keyNames().forEach { costKey ->
            maxMain.optJSONArray(costKey).asStringList().forEach { name ->
                mainStatOf(name)?.let(::add)
            }
        }
    }
    val tiers = buildMap {
        val grade = obj.optJSONObject("grade") ?: JSONObject()
        listOf("valid_b" to "B", "valid_a" to "A", "valid_s" to "S").forEach { (key, tier) ->
            grade.optJSONArray(key).asStringList().forEach { name ->
                gradeStatOf(name)?.let { put(it, tier) }
            }
        }
    }
    val fullName = obj.optString("name", "角色 $roleId").trim()
    val parts = fullName.split("-", limit = 2)
    RoleWeightTemplate(
        roleId = roleId,
        name = fullName,
        roleName = parts.first(),
        label = parts.getOrNull(1).orEmpty(),
        weights = weights,
        preferredMain = preferred,
        tiers = tiers,
        origin = "remote",
    )
}.getOrNull()

private val STAT_CN = mapOf(
    "攻击" to SubStat.ATK_FLAT,
    "攻击%" to SubStat.ATK_PCT,
    "生命" to SubStat.HP_FLAT,
    "生命%" to SubStat.HP_PCT,
    "防御" to SubStat.DEF_FLAT,
    "防御%" to SubStat.DEF_PCT,
    "暴击" to SubStat.CRIT_RATE,
    "暴击伤害" to SubStat.CRIT_DMG,
    "共鸣效率" to SubStat.ENERGY_REGEN,
)

private val SKILL_CN = mapOf(
    "普攻伤害加成" to (SubStat.BASIC_DMG to 0),
    "重击伤害加成" to (SubStat.HEAVY_DMG to 1),
    "共鸣技能伤害加成" to (SubStat.RESO_SKILL_DMG to 2),
    "共鸣解放伤害加成" to (SubStat.LIBERATION_DMG to 3),
)

private val ELEM_CN = setOf(
    "属性伤害加成", "气动伤害加成", "热熔伤害加成", "导电伤害加成",
    "衍射伤害加成", "湮灭伤害加成", "冷凝伤害加成",
)

private fun mainStatOf(name: String): SubStat? =
    STAT_CN[name] ?: if (name in ELEM_CN) SubStat.ELEM_DMG else null

private fun gradeStatOf(name: String): SubStat? = mainStatOf(name) ?: SKILL_CN[name]?.first

private fun JSONArray?.asStringList(): List<String> {
    if (this == null) return emptyList()
    return (0 until length()).mapNotNull { index ->
        optString(index).takeIf { it.isNotBlank() }
    }
}