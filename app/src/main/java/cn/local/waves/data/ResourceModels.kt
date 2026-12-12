package cn.local.waves.data

import org.json.JSONObject

data class PeriodView(val kind: String, val title: String, val index: Int)

data class PeriodListView(
    val weeks: List<PeriodView>,
    val months: List<PeriodView>,
    val versions: List<PeriodView>,
)

fun parsePeriodList(data: JSONObject): PeriodListView = PeriodListView(
    weeks = parsePeriods(data, "weeks", "周"),
    months = parsePeriods(data, "months", "月"),
    versions = parsePeriods(data, "versions", "版本"),
)

private fun parsePeriods(data: JSONObject, key: String, kind: String): List<PeriodView> =
    data.arr(key).mapObjects { item ->
        PeriodView(
            kind = kind,
            title = item.textOrNull("title") ?: "第${item.intOr("index")}期",
            index = item.intOr("index"),
        )
    }

data class PeriodDetailView(
    val totalCoin: Int,
    val totalStar: Int,
    val coin: List<StatLine>,
    val star: List<StatLine>,
    val items: List<Pair<String, List<StatLine>>>,
    val copyWriting: String,
    val raw: JSONObject,
)

fun parsePeriodDetail(data: JSONObject): PeriodDetailView {
    val itemArray = data.arr("itemList")
    val items = (0 until itemArray.length()).map { index ->
        val obj = itemArray.optJSONObject(index)
        if (obj == null) {
            "条目" to emptyList<StatLine>()
        } else {
            val title = obj.textOrNull("type")?.let { "类型 $it" } ?: obj.textOrNull("copyWriting") ?: "条目"
            val detail = obj.arr("detail").mapObjects { line ->
                StatLine(line.textOrNull("type") ?: "项", line.strOrNum("num"))
            }
            val inc = obj.strOrNum("inc")
            title to (if (inc.isBlank()) detail else detail + StatLine("较上期", inc))
        }
    }
    return PeriodDetailView(
        totalCoin = data.intOr("totalCoin"),
        totalStar = data.intOr("totalStar"),
        coin = data.arr("coinList").mapObjects { line ->
            StatLine(line.textOrNull("type") ?: "星声", line.strOrNum("num"))
        },
        star = data.arr("starList").mapObjects { line ->
            StatLine(line.textOrNull("type") ?: "资源", line.strOrNum("num"))
        },
        items = items,
        copyWriting = data.textOrNull("copyWriting").orEmpty(),
        raw = data,
    )
}
