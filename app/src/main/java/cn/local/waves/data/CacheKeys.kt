package cn.local.waves.data

object CacheKeys {

    const val ROLE_LIST = "role_list"
    const val HOME_WIDGET = "home_widget"
    const val HOME_BASE = "home_base"
    const val HOME_EXPLORE = "home_explore"
    const val HOME_CALABASH = "home_calabash"
    const val HOME_SKIN = "home_skin"
    const val HOME_MOTOR = "home_motor"
    const val HOME_ACTIVITY = "home_activity"
    const val MINE_V2 = "mine_v2"
    const val DATA_REVIEW = "data_review"
    const val GOLD_TOTAL = "gold_total"
    const val TASK_PROCESS = "task_process"
    const val SIGN_INIT = "sign_init"
    const val SIGN_CALENDAR = "sign_calendar"
    const val TOWER = "tower"
    const val SLASH = "slash"
    const val MATRIX = "matrix"
    const val HOLOGRAM = "hologram"
    const val ROLE_SUMMARIES = "role_summaries"
    const val ROLE_DETAIL = "role_detail"
    const val ROLE_WEAPON = "role_weapon"
    const val NEWS_LIST = "news_list"
    const val NEWS_DETAIL = "news_detail"
    const val WIKI_TREE = "wiki_tree"
    const val WIKI_PAGE = "wiki_page"
    const val WIKI_ENTRY = "wiki_entry"
    const val LIST_ROLE = "list_role"
    const val LIST_WEAPON = "list_weapon"
    const val LIST_PHANTOM = "list_phantom"
    const val CULTIVATE_STATUS = "cultivate_status"
    const val OWNED_ROLE = "owned_role"
    const val BATCH_COST = "batch_cost"
    const val RESOURCE_PERIODS = "resource_periods"
    const val RESOURCE_DETAIL = "resource_detail"
    const val RANK_BOARD = "rank_board"
    const val RANK_CAPS = "rank_caps"
    const val RANK_OPTIONS = "rank_options"
    const val ECHO_SCORE = "echo_score"

    const val TTL_FOREVER = 0L
    const val TTL_MIN_10 = 10 * 60_000L
    const val TTL_MIN_30 = 30 * 60_000L
    const val TTL_HOUR_1 = 60 * 60_000L
    const val TTL_HOUR_2 = 2 * 60 * 60_000L
    const val TTL_HOUR_6 = 6 * 60 * 60_000L
    const val TTL_HOUR_12 = 12 * 60 * 60_000L
    const val TTL_HOUR_24 = 24 * 60 * 60_000L

    fun key(type: String, uid: String, sub: String = ""): String = "$type|$uid|$sub"

    fun isExpired(fetchedAt: Long, ttl: Long, now: Long): Boolean =
        ttl != TTL_FOREVER && now - fetchedAt > ttl

    fun isStale(fetchedAt: Long, ttl: Long, now: Long): Boolean {
        if (ttl == TTL_FOREVER) return false
        val age = now - fetchedAt
        return age > ttl / 2
    }
}
