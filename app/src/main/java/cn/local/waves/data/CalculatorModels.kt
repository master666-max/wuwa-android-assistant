package cn.local.waves.data

import org.json.JSONArray
import org.json.JSONObject

data class OnlineRoleView(
    val roleId: String,
    val name: String,
    val star: Int,
    val attribute: String,
    val weaponType: String,
    val icon: String?,
    val isNew: Boolean,
    val isPreview: Boolean,
)

fun parseOnlineRoles(data: JSONArray): List<OnlineRoleView> = data.mapObjects { item ->
    OnlineRoleView(
        roleId = item.textOrNull("roleId").orEmpty(),
        name = item.textOrNull("roleName") ?: "角色",
        star = item.intOr("starLevel"),
        attribute = item.textOrNull("attributeId").orEmpty(),
        weaponType = item.textOrNull("weaponTypeName").orEmpty(),
        icon = item.textOrNull("roleIconUrl"),
        isNew = item.boolOr("isNew"),
        isPreview = item.boolOr("isPreview"),
    )
}

data class OnlineWeaponView(
    val weaponId: String,
    val name: String,
    val star: Int,
    val icon: String?,
    val isNew: Boolean,
    val isPreview: Boolean,
)

fun parseOnlineWeapons(data: JSONArray): List<OnlineWeaponView> = data.mapObjects { item ->
    OnlineWeaponView(
        weaponId = item.textOrNull("weaponId").orEmpty(),
        name = item.textOrNull("weaponName") ?: "武器",
        star = item.intOr("weaponStarLevel"),
        icon = item.textOrNull("weaponIcon"),
        isNew = item.boolOr("isNew"),
        isPreview = item.boolOr("isPreview"),
    )
}

data class OnlinePhantomView(
    val phantomId: String,
    val name: String,
    val cost: Int,
    val icon: String?,
    val fetterIds: List<String>,
    val isNew: Boolean,
)

fun parseOnlinePhantoms(data: JSONArray): List<OnlinePhantomView> = data.mapObjects { item ->
    OnlinePhantomView(
        phantomId = item.textOrNull("phantomId").orEmpty(),
        name = item.textOrNull("name") ?: "声骸",
        cost = item.intOr("cost"),
        icon = item.textOrNull("iconUrl"),
        fetterIds = item.textOrNull("fetterIds")?.split(",")?.filter { it.isNotBlank() } ?: emptyList(),
        isNew = item.boolOr("isNew"),
    )
}

data class OwnedRoleView(val roleId: String, val level: Int)

fun parseOwnedRoles(data: JSONObject): List<OwnedRoleView> = data.arr("roleInfoList").mapObjects { item ->
    OwnedRoleView(roleId = item.textOrNull("roleId").orEmpty(), level = item.intOr("level"))
}

/** 技能升级顺序，和库街区 calculator 模板一致。 */
val CALC_SKILL_ORDER = listOf("常态攻击", "共鸣技能", "共鸣解放", "变奏技能", "共鸣回路")

/** 全部技能突破节点（2-1 … 3-5）。 */
val CALC_ALL_BREAKS = listOf("2-1", "2-2", "2-3", "2-4", "2-5", "3-1", "3-2", "3-3", "3-4", "3-5")

const val CALC_ROLE_END_LEVEL = 90
const val CALC_WEAPON_END_LEVEL = 90

data class CultivateSkill(val type: String, val level: Int)

data class CultivateStatusView(
    val roleId: String,
    val name: String,
    val level: Int,
    val breakLevel: Int,
    val weaponId: String?,
    val weaponLevel: Int?,
    val weaponBreach: Int?,
    val skills: List<CultivateSkill>,
    val skillBreaks: List<String>,
)

fun parseCultivateStatus(data: JSONArray): List<CultivateStatusView> = data.mapObjects { item ->
    val weapon = item.optJSONObject("equipWeapon")
    CultivateStatusView(
        roleId = item.textOrNull("roleId").orEmpty(),
        name = item.textOrNull("roleName") ?: "角色",
        level = item.intOr("roleLevel"),
        breakLevel = item.intOr("roleBreakLevel"),
        weaponId = weapon?.textOrNull("id"),
        weaponLevel = weapon?.optInt("level"),
        weaponBreach = weapon?.optInt("breach"),
        skills = item.arr("skillLevelList").mapObjects { skill ->
            CultivateSkill(skill.textOrNull("type") ?: "技能", skill.intOr("level"))
        },
        skillBreaks = item.optJSONArray("skillBreakList")?.let { array ->
            (0 until array.length()).map { array.optString(it) }
        } ?: emptyList(),
    )
}

/**
 * 把「当前养成状态 + 技能目标」拼成 batchRoleCost 的单角色模板。
 * 上游要求完整字段（起始/结束等级、5 个技能、未完成的突破节点、武器等级），少一个就只会拿到空结果。
 */
fun buildRoleCostContent(status: CultivateStatusView, targets: List<Int>): JSONObject {
    val current = status.skills.associate { it.type to it.level }
    val obj = JSONObject()
    obj.put("roleId", status.roleId.toLongOrNull() ?: status.roleId)
    obj.put("roleStartLevel", status.level)
    obj.put("roleEndLevel", CALC_ROLE_END_LEVEL)
    val skillList = JSONArray()
    CALC_SKILL_ORDER.forEachIndexed { index, type ->
        val start = current[type] ?: 1
        val end = maxOf(start, targets.getOrElse(index) { 10 })
        skillList.put(JSONObject().put("startLevel", start).put("endLevel", end))
    }
    obj.put("skillLevelUpList", skillList)
    val done = status.skillBreaks.toSet()
    obj.put("advanceSkillList", JSONArray(CALC_ALL_BREAKS.filter { it !in done }))
    status.weaponId?.toLongOrNull()?.let { weaponId ->
        obj.put("weaponId", weaponId)
        obj.put("weaponStartLevel", status.weaponLevel ?: 1)
        obj.put("weaponEndLevel", CALC_WEAPON_END_LEVEL)
    }
    obj.put("_category", "all")
    return obj
}

data class CostItem(val name: String, val icon: String?, val num: Int, val quality: Int)

data class RoleCostView(
    val roleId: String,
    val weaponId: String?,
    val all: List<CostItem>,
    val missing: List<CostItem>,
    val synthetic: List<CostItem>,
    val missingRole: List<CostItem>,
    val missingSkill: List<CostItem>,
    val missingWeapon: List<CostItem>,
    val strategies: List<Pair<String, String>>,
)

fun parseBatchRoleCost(data: JSONObject): List<RoleCostView> = data.arr("costList").mapObjects { item ->
    RoleCostView(
        roleId = item.textOrNull("roleId").orEmpty(),
        weaponId = item.textOrNull("weaponId"),
        all = parseCostItems(item.arr("allCost")),
        missing = parseCostItems(item.arr("missingCost")),
        synthetic = parseCostItems(item.arr("synthetic")),
        missingRole = parseCostItems(item.arr("missingRoleCost")),
        missingSkill = parseCostItems(item.arr("missingSkillCost")),
        missingWeapon = parseCostItems(item.arr("missingWeaponCost")),
        strategies = item.arr("strategyList").mapObjects { post ->
            (post.textOrNull("postId") ?: "") to (post.textOrNull("postTitle") ?: "攻略")
        },
    )
}

private fun parseCostItems(array: JSONArray): List<CostItem> = array.mapObjects { item ->
    CostItem(
        name = item.textOrNull("name") ?: "材料",
        icon = item.textOrNull("iconUrl"),
        num = item.intOr("num"),
        quality = item.intOr("quality"),
    )
}
