package cn.local.waves.ui.rank

import cn.local.waves.data.WavesApi
import cn.local.waves.data.WavesResult

/** 某个排行子能力的可用性三态。 */
enum class CapState {
    /** 匿名可读，已确认可用。 */
    AVAILABLE,

    /** 需要 WavesToken 才能用（当前没配）。 */
    NEEDS_TOKEN,

    /** 接口形态未实测，无法判定。 */
    UNVERIFIED,

    /** 探测失败 / 明确不可用。 */
    UNAVAILABLE,
    ;

    val label: String get() = when (this) {
        AVAILABLE -> "可用"
        NEEDS_TOKEN -> "需 WavesToken"
        UNVERIFIED -> "未适配"
        UNAVAILABLE -> "不可用"
    }
}

/** 一个子榜的元信息 + 当前可用性。 */
data class RankBoard(
    val id: String,
    val title: String,
    val state: CapState,
)

/**
 * 进入排行前的一次低成本探测：匿名端点真发一次，鉴权端点只看有没有 token。
 * 结果给 [RankHubViewModel] 缓存用（缓存层在 ViewModel 侧，避免这里碰 Android）。
 */
object RankCaps {

    suspend fun probe(api: WavesApi, hasToken: Boolean): List<RankBoard> {
        val boards = mutableListOf<RankBoard>()

        // 匿名：卡池列表
        val pool = runCatching { api.poolList() }.getOrNull()
        boards += RankBoard("pool", "卡池 / 持有率", capOfAnonymous(pool))

        // 匿名：深塔出场率
        val appear = runCatching { api.towerAppearRate() }.getOrNull()
        boards += RankBoard("appear", "出场率", capOfAnonymous(appear))

        // 鉴权：角色榜 / 总榜 / 单人 —— 无 token 直接 NEEDS_TOKEN，有 token 也标 UNVERIFIED（未实测）
        val authState = if (hasToken) CapState.UNVERIFIED else CapState.NEEDS_TOKEN
        boards += RankBoard("char", "角色排行", authState)
        boards += RankBoard("total", "总排行", authState)
        boards += RankBoard("one", "单人查询", authState)

        return boards
    }

    private fun capOfAnonymous(result: WavesResult?): CapState = when {
        result == null -> CapState.UNAVAILABLE
        result.ok -> CapState.AVAILABLE
        result.httpStatus == 0 -> CapState.UNAVAILABLE
        else -> CapState.UNVERIFIED
    }
}
