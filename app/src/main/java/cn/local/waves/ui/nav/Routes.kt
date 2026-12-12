package cn.local.waves.ui.nav

object Routes {
    const val HOME = "home"
    const val CHARACTERS = "characters"
    const val CHALLENGES = "challenges"
    const val GACHA = "gacha"
    const val ME = "me"

    const val ARG_CHAR_ID = "charId"
    const val CHARACTER_DETAIL = "characters/{$ARG_CHAR_ID}"

    const val SETTINGS = "settings"
    const val DIAG = "diag"
    const val NEWS = "news"
    const val ARG_POST_ID = "postId"
    const val NEWS_DETAIL = "news/{$ARG_POST_ID}"
    const val WIKI = "wiki"
    const val ARG_NODE_ID = "nodeId"
    const val WIKI_PAGE = "wiki/page/{$ARG_NODE_ID}"
    const val ARG_ENTRY_ID = "entryId"
    const val WIKI_ENTRY = "wiki/entry/{$ARG_ENTRY_ID}"
    const val TOOLS = "tools"
    const val CALCULATOR = "tools/calculator"
    const val RESOURCE = "tools/resource"
    const val REDEEM = "tools/redeem"
    const val ARG_ECHO_CHAR = "echoChar"
    const val ECHO_TOOL = "tools/echo"
    const val ECHO_TOOL_CHAR = "tools/echo/{$ARG_ECHO_CHAR}"
    const val ECHO_SCORE = "tools/echo/score"
    const val RANK = "rank"
    const val ARG_BOARD = "board"
    const val RANK_BOARD = "rank/board/{$ARG_BOARD}"
    const val RANK_ONE = "rank/one"
    const val RANK_AUTH = "rank/auth"

    fun characterDetail(charId: String): String = "characters/$charId"

    fun newsDetail(postId: String): String = "news/$postId"

    fun wikiPage(nodeId: String): String = "wiki/page/$nodeId"

    fun wikiEntry(entryId: String): String = "wiki/entry/$entryId"

    fun rankBoard(board: String): String = "rank/board/$board"

    fun echoTool(charId: String): String = "tools/echo/$charId"

    private val mineSection = setOf(
        DIAG,
        SETTINGS,
        NEWS,
        NEWS_DETAIL,
        WIKI,
        WIKI_PAGE,
        WIKI_ENTRY,
        TOOLS,
        CALCULATOR,
        RESOURCE,
        REDEEM,
        ECHO_TOOL,
        ECHO_TOOL_CHAR,
        ECHO_SCORE,
        RANK,
        RANK_BOARD,
        RANK_ONE,
        RANK_AUTH,
    )

    fun topLevel(route: String): String = when {
        route.startsWith("characters/") -> CHARACTERS
        route in mineSection -> ME
        else -> route
    }
}
