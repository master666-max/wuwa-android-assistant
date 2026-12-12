package cn.local.waves.data

import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class NewsItem(
    val id: String,
    val title: String,
    val time: String,
    val eventType: Int,
    val cover: String?,
    val summary: String?,
)

private val NEWS_DATE = SimpleDateFormat("yyyy-MM-dd", Locale.CHINA)

private val NEWS_TIME_KEYS = listOf("publishTime", "createShowTimestamp", "firstPublishTime", "createTimestamp")

private fun newsTime(item: JSONObject): String {
    item.textOrNull("showTime")?.let { return it }
    for (key in NEWS_TIME_KEYS) {
        val ms = item.optLong(key)
        if (ms > 0L) return NEWS_DATE.format(Date(ms))
    }
    return ""
}

fun parseNewsList(data: JSONObject, eventType: Int): List<NewsItem> {
    // findEventList 用 list，getMinePost 用 postList。
    val array = data.arr("list").let { if (it.length() > 0) it else data.arr("postList") }
    return array.mapObjects { item ->
        NewsItem(
            id = item.textOrNull("id") ?: item.textOrNull("postId").orEmpty(),
            title = item.textOrNull("title") ?: item.textOrNull("postTitle") ?: "无标题",
            time = newsTime(item),
            eventType = item.intOr("eventType", eventType),
            cover = item.textOrNull("coverUrl")
                ?: item.optJSONArray("coverImages")?.optJSONObject(0)?.textOrNull("url"),
            summary = item.textOrNull("digest") ?: item.textOrNull("content")?.take(80),
        )
    }.sortedByDescending { it.time }
}

data class NewsDetail(
    val id: String,
    val title: String,
    val html: String,
    val time: String,
    val headCodeUrl: String?,
)

fun parseNewsDetail(data: JSONObject): NewsDetail {
    val detail = data.obj("postDetail") ?: data
    return NewsDetail(
        id = detail.textOrNull("postId") ?: detail.textOrNull("id").orEmpty(),
        title = detail.textOrNull("postTitle") ?: detail.textOrNull("title") ?: "公告",
        html = detail.textOrNull("newH5Content") ?: detail.textOrNull("h5Content")
            ?: detail.textOrNull("content").orEmpty(),
        time = newsTime(detail),
        headCodeUrl = data.textOrNull("headCodeUrl") ?: detail.textOrNull("headCodeUrl"),
    )
}
