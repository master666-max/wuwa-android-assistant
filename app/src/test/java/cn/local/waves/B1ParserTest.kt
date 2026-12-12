package cn.local.waves

import cn.local.waves.data.JsonRedactor
import cn.local.waves.data.NewsItem
import cn.local.waves.data.WikiNode
import cn.local.waves.data.parseNewsDetail
import cn.local.waves.data.parseNewsList
import cn.local.waves.data.parseWikiPage
import cn.local.waves.data.parseWikiTree
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NewsParserTest {

    @Test
    fun `news list parses defaults and sorts by time`() {
        val json = JSONObject(
            """
            {"list":[
              {"id":"101","title":"维护公告","showTime":"2026-12-01 10:00:00","eventType":3},
              {"id":"102","title":"版本前瞻","showTime":"2026-12-05 10:00:00"}
            ]}
            """.trimIndent(),
        )
        val items: List<NewsItem> = parseNewsList(json, eventType = 3)
        assertEquals(2, items.size)
        assertEquals("102", items.first().id)
        assertEquals(3, items.first().eventType)
    }

    @Test
    fun `findEventList shape uses coverUrl and epoch publishTime`() {
        val json = JSONObject(
            """
            {"list":[
              {"id":"6281","postId":"1577","postTitle":"[风之所向]限时签到活动","eventType":3,
               "coverUrl":"https://cdn/a.jpg","publishTime":1796526000000}
            ]}
            """.trimIndent(),
        )
        val item = parseNewsList(json, 0).single()
        // 详情要用 postId，不能用活动 id。
        assertEquals("1577", item.id)
        assertEquals("[风之所向]限时签到活动", item.title)
        assertEquals("https://cdn/a.jpg", item.cover)
        assertTrue(item.time.matches(Regex("""\d{4}-\d{2}-\d{2}""")))
    }

    @Test
    fun `getMinePost shape reads postList and first coverImages url`() {
        val json = JSONObject(
            """
            {"viewList":[],"postList":[
              {"postId":"88","title":"鸣潮｜animate联动快闪情报公布","showTime":"4小时前",
               "coverImages":[{"index":0,"url":"https://cdn/b.jpg","sourceUrl":"https://cdn/raw.jpeg"}]}
            ]}
            """.trimIndent(),
        )
        val item = parseNewsList(json, 0).single()
        assertEquals("88", item.id)
        assertEquals("https://cdn/b.jpg", item.cover)
        assertEquals("4小时前", item.time)
    }

    @Test
    fun `news detail lifts headCodeUrl and prefers newH5Content`() {
        val json = JSONObject(
            """
            {"headCodeUrl":"https://cdn/head.png",
             "postDetail":{"postId":"55","postTitle":"公告","showTime":"2026-12-01",
               "content":"<p>旧</p>","newH5Content":"<p>新</p>"}}
            """.trimIndent(),
        )
        val detail = parseNewsDetail(json)
        assertEquals("55", detail.id)
        assertEquals("<p>新</p>", detail.html)
        assertEquals("https://cdn/head.png", detail.headCodeUrl)
    }

    @Test
    fun `null fields do not become literal null strings`() {
        val json = JSONObject("""{"list":[{"id":"1","title":null,"showTime":null,"digest":null}]}""")
        val item = parseNewsList(json, 2).single()
        assertEquals("无标题", item.title)
        assertEquals("", item.time)
        assertEquals(null, item.summary)
    }
}

class WikiParserTest {

    @Test
    fun `tree supports several shapes`() {
        val arrayShape = JSONObject("""{"list":[{"id":"1105","name":"共鸣者","children":[1,2]}]}""")
        val nodes: List<WikiNode> = parseWikiTree(arrayShape)
        assertEquals("1105", nodes.single().id)
        assertEquals(2, nodes.single().childCount)

        val objectShape = JSONObject("""{"1106":{"name":"武器"},"1107":{"name":"声骸"}}""")
        assertEquals(2, parseWikiTree(objectShape).size)
    }

    @Test
    fun `page entries read data results records and content icon`() {
        // 线上真实结构：data.results.records[]，图标在 content.contentUrl，详情 id 用 entryId（19 位，不能过 double）。
        val page = JSONObject(
            """
            {"results":{"records":[
               {"id":22708,"name":"秧秧·玄翎","entryId":1519669180526559232,
                "content":{"title":"秧秧·玄翎","star":"5","skillAttr":"7",
                  "contentUrl":"https://cdn/portrait.png","imageList":[]}}
             ],"total":67,"size":67,"current":1},"itemStyle":{},"tagTree":[]}
            """.trimIndent(),
        )
        val entry = parseWikiPage(page).single()
        assertEquals("1519669180526559232", entry.id)
        assertEquals("秧秧·玄翎", entry.name)
        assertEquals("https://cdn/portrait.png", entry.icon)
        assertEquals(5, entry.star)
    }

    @Test
    fun `page entries still accept flat list shape`() {
        val page = JSONObject("""{"items":[{"entryId":"9001","name":"椿","iconUrl":"https://cdn/a.png"}]}""")
        val entry = parseWikiPage(page).single()
        assertEquals("9001", entry.id)
        assertEquals("椿", entry.name)
        assertTrue(entry.icon!!.startsWith("https://"))
    }
}

class JsonRedactorTest {

    @Test
    fun `sensitive keys are masked at any depth`() {
        val raw = """{"code":200,"data":{"token":"JWTSECRET","roleId":"100000001","nested":{"b-at":"BATVALUE"}}}"""
        val redacted = JsonRedactor.redactJson(raw)
        assertTrue(redacted.contains("***"))
        assertTrue(!redacted.contains("JWTSECRET"))
        assertTrue(!redacted.contains("BATVALUE"))
        assertTrue("roleId keeps only the tail", redacted.contains("0001"))
        assertTrue("full roleId must not survive", !redacted.contains("100000001"))
    }

    @Test
    fun `query string payload is masked too`() {
        val masked = JsonRedactor.redactJson("token=abcdef&mobile=13800000000&x=1")
        assertTrue(!masked.contains("abcdef"))
        assertTrue(!masked.contains("13800000000"))
    }
}
