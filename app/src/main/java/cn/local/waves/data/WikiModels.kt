package cn.local.waves.data

import org.json.JSONArray
import org.json.JSONObject

data class WikiNode(val id: String, val name: String, val childCount: Int, val raw: JSONObject)

data class WikiEntryItem(
    val id: String,
    val name: String,
    val icon: String?,
    val star: Int = 0,
    val subtitle: String? = null,
    val raw: JSONObject,
)

private val TREE_KEYS = listOf("list", "children", "childList", "catalogueList", "nodes", "data")
private val PAGE_KEYS = listOf("list", "items", "entryList", "catalogueItemList", "records")

private fun firstArray(data: JSONObject, keys: List<String>): JSONArray? =
    keys.firstNotNullOfOrNull { data.optJSONArray(it) }

fun parseWikiTree(data: JSONObject): List<WikiNode> {
    val array = firstArray(data, TREE_KEYS)
    if (array != null) {
        return array.mapObjects { node ->
            WikiNode(
                id = node.textOrNull("id") ?: node.textOrNull("catalogueId").orEmpty(),
                name = node.textOrNull("name") ?: node.textOrNull("catalogueName") ?: "未命名",
                childCount = node.optJSONArray("children")?.length()
                    ?: node.optJSONArray("childList")?.length() ?: 0,
                raw = node,
            )
        }
    }
    return data.keyNames().mapNotNull { key ->
        val node = data.optJSONObject(key) ?: return@mapNotNull null
        WikiNode(id = key, name = node.textOrNull("name") ?: key, childCount = 0, raw = node)
    }
}

data class WikiEntryDetail(
    val id: String,
    val title: String,
    val org: String?,
    val poster: String?,
    val html: String,
)

private fun escapeHtml(text: String): String = text
    .replace("&", "&amp;")
    .replace("<", "&lt;")
    .replace(">", "&gt;")
    .replace("\"", "&quot;")

private fun StringBuilder.appendComponent(
    comp: JSONObject,
    setPoster: (String) -> Unit,
) {
    val type = comp.textOrNull("type").orEmpty()
    val role = comp.optJSONObject("role")
    if (role != null) {
        role.textOrNull("title")?.takeIf { it.isNotBlank() }?.let { append("<h3>").append(escapeHtml(it)).append("</h3>") }
        role.optJSONArray("info")?.mapObjects { it.textOrNull("text").orEmpty() }
            ?.filter { it.isNotBlank() }
            ?.takeIf { it.isNotEmpty() }
            ?.let { lines ->
                append("<div class=\"chips\">")
                lines.forEach { append("<span>").append(escapeHtml(it)).append("</span>") }
                append("</div>")
            }
        role.optJSONArray("figures")?.mapObjects { fig ->
            val name = fig.textOrNull("name").orEmpty()
            val url = fig.textOrNull("verticalFigureUrl") ?: fig.textOrNull("url")
            if (name.contains("海报") && url != null) setPoster(url)
        }
    }
    // 语音组件没有可播放地址，跳过。
    if (type.startsWith("audio")) return
    comp.textOrNull("title")?.takeIf { it.isNotBlank() }?.let {
        if (role == null) append("<h3>").append(escapeHtml(it)).append("</h3>")
    }
    comp.optJSONArray("tabs")?.mapObjects { tab ->
        val tabTitle = tab.textOrNull("title").orEmpty()
        if (tabTitle.isNotBlank() && tabTitle != "1") {
            append("<h4>").append(escapeHtml(tabTitle)).append("</h4>")
        }
        append(tab.textOrNull("content").orEmpty())
    }
    comp.textOrNull("content")?.takeIf { it.isNotBlank() }?.let { append(it) }
}

private const val WIKI_CSS = """
:root { color-scheme: dark; }
* { box-sizing: border-box; }
body {
  margin: 0; padding: 0 2px 40px; background: transparent;
  color: #E8ECF1; font-family: sans-serif; font-size: 14px; line-height: 1.7;
  -webkit-text-size-adjust: 100%;
}
h1 { font-size: 22px; margin: 4px 0 2px; color: #F3F3F3; }
.org { color: #6D717A; font-size: 11px; margin-bottom: 10px; }
h2 {
  font-size: 16px; color: #D4B163; margin: 22px 0 8px;
  border-left: 3px solid #D4B163; padding-left: 9px;
}
h3 { font-size: 13px; color: #9AA0AA; margin: 14px 0 6px; }
h4 { font-size: 12px; color: #D4B163; margin: 10px 0 4px; }
p { color: #D8DEE6; }
span { color: inherit !important; font-size: inherit !important; }
span[style*="187, 159, 94"] { color: #D4B163 !important; }
strong { color: inherit; }
img { max-width: 100% !important; height: auto !important; border-radius: 10px; display: block; margin: 8px 0; }
table { width: 100% !important; border-collapse: collapse !important; font-size: 12px; margin: 8px 0; }
td, th {
  border: 1px solid rgba(255,255,255,.14) !important;
  padding: 6px 8px !important; color: #E8ECF1 !important; background: transparent !important;
}
hr { border: none; border-top: 1px solid rgba(255,255,255,.10); margin: 14px 0; }
a { color: #D4B163; }
.poster { margin: 4px 0 14px; }
.chips { margin: 6px 0 10px; }
.chips span {
  display: inline-block; background: rgba(212,177,99,.10);
  border: 1px solid rgba(212,177,99,.35); color: #D4B163 !important;
  border-radius: 6px; padding: 2px 8px; margin: 2px 4px 2px 0; font-size: 11px;
}
"""

fun parseWikiEntryDetail(data: JSONObject): WikiEntryDetail {
    val content = data.optJSONObject("content")
    val title = content?.textOrNull("title")?.takeIf { it.isNotBlank() }
        ?: data.textOrNull("name") ?: "条目详情"
    val org = data.textOrNull("orgFullName")

    var poster: String? = null
    val body = StringBuilder()
    content?.optJSONArray("modules")?.mapObjects { module ->
        module.textOrNull("title")?.takeIf { it.isNotBlank() }?.let {
            body.append("<h2>").append(escapeHtml(it)).append("</h2>")
        }
        module.optJSONArray("components")?.mapObjects { comp ->
            body.appendComponent(comp) { url -> if (poster == null) poster = url }
        }
    }
    if (body.isEmpty()) {
        body.append("<p>该条目没有可渲染的正文。</p>")
    }

    val html = buildString {
        append("<!doctype html><html><head><meta charset=\"utf-8\">")
        append("<meta name=\"viewport\" content=\"width=device-width, initial-scale=1\">")
        append("<style>").append(WIKI_CSS).append("</style></head><body>")
        poster?.let { append("<img class=\"poster\" src=\"").append(it).append("\">") }
        append(body)
        append("</body></html>")
    }

    return WikiEntryDetail(
        id = data.textOrNull("id") ?: data.textOrNull("entryId").orEmpty(),
        title = title,
        org = org,
        poster = poster,
        html = html,
    )
}

fun parseWikiPage(data: JSONObject): List<WikiEntryItem> {
    // 真实分页响应把条目藏在 data.results.records，外层还有 itemStyle/tagTree 等兄弟字段。
    val holder = data.optJSONObject("results") ?: data
    val array = firstArray(holder, PAGE_KEYS) ?: JSONArray()
    return array.mapObjects { item ->
        val content = item.optJSONObject("content")
        WikiEntryItem(
            id = item.textOrNull("entryId") ?: item.textOrNull("id") ?: item.textOrNull("catalogueItemId").orEmpty(),
            name = item.textOrNull("name") ?: content?.textOrNull("title") ?: "条目",
            icon = content?.textOrNull("contentUrl")
                ?: item.textOrNull("iconUrl")
                ?: item.optJSONArray("imageList")?.optJSONObject(0)?.textOrNull("url"),
            star = content?.optInt("star") ?: 0,
            subtitle = content?.textOrNull("skillAttr"),
            raw = item,
        )
    }
}
