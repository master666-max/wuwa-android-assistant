package cn.local.waves.data

import org.json.JSONObject

data class GenericView(
    val stats: List<StatLine>,
    val lists: List<Pair<String, Int>>,
    val raw: JSONObject,
)

fun parseGeneric(data: JSONObject): GenericView {
    val lists = data.keyNames().mapNotNull { key ->
        data.optJSONArray(key)?.let { key to it.length() }
    }
    return GenericView(data.knownStatLines(skip = lists.map { it.first }.toSet()), lists, data)
}

data class ExploreItemView(val name: String, val progress: Int, val type: Int)

data class ExploreAreaView(val name: String, val progress: Int, val items: List<ExploreItemView>)

data class ExploreCountryView(val name: String, val progress: String, val areas: List<ExploreAreaView>)

data class ExploreView(val open: Boolean, val countries: List<ExploreCountryView>)

fun parseExplore(data: JSONObject): ExploreView {
    val countries = data.arr("exploreList").mapObjects { country ->
        ExploreCountryView(
            name = country.obj("country")?.textOrNull("countryName") ?: "未知区域",
            progress = country.strOrNum("countryProgress"),
            areas = country.arr("areaInfoList").mapObjects { area ->
                ExploreAreaView(
                    name = area.textOrNull("areaName") ?: "未知",
                    progress = area.intOr("areaProgress"),
                    items = area.arr("itemList").mapObjects { item ->
                        ExploreItemView(
                            name = item.textOrNull("name") ?: "探索物",
                            progress = item.intOr("progress"),
                            type = item.intOr("type"),
                        )
                    },
                )
            },
        )
    }
    return ExploreView(open = data.boolOr("open"), countries = countries)
}

data class CalabashView(
    val unlocked: Boolean,
    val level: Int,
    val baseCatch: String,
    val strengthenCatch: String,
    val catchQuality: Int,
    val cost: Int,
    val maxCount: Int,
    val unlockCount: Int,
)

fun parseCalabash(data: JSONObject): CalabashView = CalabashView(
    unlocked = data.boolOr("isUnlock"),
    level = data.intOr("level"),
    baseCatch = data.strOrNum("baseCatch"),
    strengthenCatch = data.strOrNum("strengthenCatch"),
    catchQuality = data.intOr("catchQuality"),
    cost = data.intOr("cost"),
    maxCount = data.intOr("maxCount"),
    unlockCount = data.intOr("unlockCount"),
)

data class ActivityItem(val title: String, val sort: Int, val stats: List<StatLine>)

data class ActivityView(val items: List<ActivityItem>)

fun parseMoreActivity(data: JSONObject): ActivityView {
    val items = data.keyNames().mapNotNull { key ->
        val obj = data.optJSONObject(key) ?: return@mapNotNull null
        ActivityItem(
            title = obj.textOrNull("title") ?: key,
            sort = obj.intOr("sort"),
            stats = obj.knownStatLines(skip = setOf("title", "sort")),
        )
    }.sortedBy { it.sort }
    return ActivityView(items)
}
