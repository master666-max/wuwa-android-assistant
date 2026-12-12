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

data class CultivateStatusView(
    val roleId: String,
    val name: String,
    val level: Int,
    val breakLevel: Int,
    val weaponName: String?,
    val skills: List<StatLine>,
    val skillBreaks: List<String>,
)

fun parseCultivateStatus(data: JSONArray): List<CultivateStatusView> = data.mapObjects { item ->
    CultivateStatusView(
        roleId = item.textOrNull("roleId").orEmpty(),
        name = item.textOrNull("roleName") ?: "角色",
        level = item.intOr("roleLevel"),
        breakLevel = item.intOr("roleBreakLevel"),
        weaponName = item.obj("equipWeapon")?.textOrNull("id"),
        skills = item.arr("skillLevelList").mapObjects { skill ->
            StatLine(skill.textOrNull("type") ?: "技能", "Lv.${skill.intOr("level")}")
        },
        skillBreaks = item.optJSONArray("skillBreakList")?.let { array ->
            (0 until array.length()).map { array.optString(it) }
        } ?: emptyList(),
    )
}

data class CostItem(val name: String, val icon: String?, val num: Int, val quality: Int)

data class RoleCostView(
    val roleId: String,
    val weaponId: String?,
    val all: List<CostItem>,
    val missing: List<CostItem>,
    val synthetic: List<CostItem>,
    val strategies: List<Pair<String, String>>,
)

fun parseBatchRoleCost(data: JSONObject): List<RoleCostView> = data.arr("costList").mapObjects { item ->
    RoleCostView(
        roleId = item.textOrNull("roleId").orEmpty(),
        weaponId = item.textOrNull("weaponId"),
        all = parseCostItems(item.arr("allCost")),
        missing = parseCostItems(item.arr("missingCost")),
        synthetic = parseCostItems(item.arr("synthetic")),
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
