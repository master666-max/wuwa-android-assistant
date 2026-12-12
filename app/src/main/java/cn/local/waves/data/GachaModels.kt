package cn.local.waves.data

import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

enum class GachaPool(val id: Int, val displayName: String, val character: Boolean) {
    CHARACTER_EVENT(1, "角色活动唤取", true),
    WEAPON_EVENT(2, "武器活动唤取", false),
    CHARACTER_STANDARD(3, "角色常驻唤取", true),
    WEAPON_STANDARD(4, "武器常驻唤取", false),
    NOVICE(5, "新手唤取", true),
    NOVICE_SELECT(6, "新手自选唤取", true),
    NOVICE_GRATITUDE(7, "新手自选唤取（感恩）", true),
    CHARACTER_NEW(8, "角色新旅唤取", true),
    WEAPON_NEW(9, "武器新旅唤取", false),
    CHARACTER_COLLAB(10, "角色联动唤取", true),
    WEAPON_COLLAB(11, "武器联动唤取", false),
    CHARACTER_MEMORY(12, "角色忆旅唤取", true),
    WEAPON_MEMORY(13, "武器忆旅唤取", false),
    ;

    companion object {
        fun byId(id: Int): GachaPool? = entries.firstOrNull { it.id == id }
    }
}

data class GachaRecord(
    val poolId: Int,
    val cardPoolType: String,
    val resourceId: Int,
    val qualityLevel: Int,
    val resourceType: String,
    val name: String,
    val count: Int,
    val time: String,
) {
    val timeMs: Long get() = parseTime(time)
}

private fun parseTime(value: String): Long = try {
    val format = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.CHINA)
    format.timeZone = TimeZone.getTimeZone("Asia/Shanghai")
    format.parse(value)?.time ?: 0L
} catch (_: Exception) {
    0L
}

data class GachaParams(
    val playerId: String,
    val recordId: String,
    val cardPoolId: String = "",
    val serverId: String = "",
    val languageCode: String = "zh-Hans",
    val serverArea: String? = null,
)

data class PoolStats(
    val pool: GachaPool,
    val total: Int,
    val ssr: Int,
    val sr: Int,
    val pity: Int,
    val ssrAverage: Double,
)

data class GachaStats(
    val total: Int,
    val ssr: Int,
    val sr: Int,
    val r: Int,
    val astrites: Int,
    val ssrAverage: Double,
    val pools: List<PoolStats>,
    val fiveStars: List<GachaRecord>,
)

data class GachaFetchResult(
    val records: List<GachaRecord>,
    val failedPools: List<GachaPool>,
    val invalid: Boolean = false,
    val error: String? = null,
)
