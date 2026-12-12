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
            id = item.textOrNull("postId") ?: item.textOrNull("id").orEmpty(),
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
    val rich = detail.textOrNull("postNewH5Content")
        ?: detail.textOrNull("newH5Content")
        ?: detail.textOrNull("h5Content")
        ?: detail.textOrNull("content")
    return NewsDetail(
        id = detail.textOrNull("postId") ?: detail.textOrNull("id").orEmpty(),
        title = detail.textOrNull("postTitle") ?: detail.textOrNull("title") ?: "公告",
        html = rich?.takeIf { it.isNotBlank() } ?: blocksToHtml(detail.optJSONArray("postContent")),
        time = newsTime(detail),
        headCodeUrl = data.textOrNull("headCodeUrl") ?: detail.textOrNull("headCodeUrl"),
    )
}

/** 富文本缺失时，把 postContent 块（文本 + 图片）拼成最小 HTML。 */
private fun blocksToHtml(array: org.json.JSONArray?): String {
    if (array == null) return ""
    val sb = StringBuilder()
    fun walk(items: org.json.JSONArray) {
        for (i in 0 until items.length()) {
            val block = items.optJSONObject(i) ?: continue
            val url = block.textOrNull("url")
            val text = block.textOrNull("content")
            when {
                !url.isNullOrBlank() -> sb.append("<img src=\"").append(url).append("\">")
                !text.isNullOrBlank() -> sb.append("<p>").append(text).append("</p>")
            }
            block.optJSONArray("children")?.let { walk(it) }
        }
    }
    walk(array)
    return sb.toString()
}
