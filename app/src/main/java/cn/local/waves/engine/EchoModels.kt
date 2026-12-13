package cn.local.waves.engine

/**
 * 副词条类型。键名和 [EchoSubMeta.key] 对齐，权重表 / 主词条表都用它做 id。
 *
 * 说明：这是本地评分器的**抽象口径**，不代表游戏里官方给声骸打了这个分。
 * 具体数值（每档 roll 的百分比）全部来自可编辑的 assets 表，用户能改。
 */
enum class SubStat(val key: String) {
    ATK_PCT("atkPct"),
    HP_PCT("hpPct"),
    DEF_PCT("defPct"),
    ATK_FLAT("atkFlat"),
    HP_FLAT("hpFlat"),
    DEF_FLAT("defFlat"),
    CRIT_RATE("critRate"),
    CRIT_DMG("critDmg"),
    ENERGY_REGEN("energyRegen"),
    BASIC_DMG("basicDmg"),
    HEAVY_DMG("heavyDmg"),
    INTRO_DMG("introDmg"),
    RESO_SKILL_DMG("resoSkiDmg"),
    LIBERATION_DMG("liberDmg"),
    FIXED_DMG("fixedDmg"),
    ELEM_DMG("elemDmg"),
    ;

    companion object {
        fun fromKey(key: String): SubStat? = entries.firstOrNull { it.key == key }
    }
}

/** 一条已归一化的副词条：类型 + 游戏里显示的原始数值；valid 来自接口的「对本角色有效」标记。 */
data class SubStatValue(val stat: SubStat, val value: Double, val valid: Boolean? = null)

/** 声骸主词条（同样复用 [SubStat]，主词条只是可选集合不同）。 */
data class MainStat(val stat: SubStat, val value: Double)

/**
 * 一枚声骸，评分器的输入单元。
 * 手工录入和「从角色详情带入」都会先归一化成这个结构。
 */
data class Echo(
    val name: String,
    val cost: Int,
    val sonata: String,
    val main: MainStat?,
    val subs: List<SubStatValue>,
    /** 主词条之外的固定附加项（如 4 费声骸附带的固定攻击），只展示、不参与评分。 */
    val extraMains: List<MainStat> = emptyList(),
    val level: Int = 25,
    val quality: Int = 5,
    val icon: String? = null,
)

/**
 * 单个副词条的标定：每 roll 的增量（value-per-roll），用来把显示数值换算成「等效词条数」。
 * 全部读自 assets，用户可在权重页覆盖。
 */
data class EchoSubMeta(
    val stat: SubStat,
    val cnName: String,
    val aliases: List<String>,
    val valuePerRoll: Double,
    val isPercent: Boolean,
)

/** 某个角色/套用的评分画像：每个副词条的相对权重 + 期望主词条。 */
data class WeightProfile(
    val id: String,
    val name: String,
    /** 0 表示该词条不计分；正数是相对权重，一般 0.5~2。 */
    val weights: Map<SubStat, Double>,
    /** 该画像理想的主词条集合，命中给固定加分。 */
    val preferredMain: Set<SubStat>,
    val mainBonus: Double,
    /** 角色专属权重自带的 S/A/B 词条梯度；空则按权重比例推导。 */
    val tiers: Map<SubStat, String> = emptyMap(),
    /** 数据来源说明（角色画像展示用）。 */
    val source: String? = null,
)

/** 单条副词条的明细：档位、权重、贡献分与词条梯度（S/A/B/C）。 */
data class SubScoreDetail(
    val stat: SubStat,
    val name: String,
    val value: Double,
    val percent: Boolean,
    /** 等效档位（0~5，按每档增量折算）。 */
    val rolls: Double,
    val weight: Double,
    val contribution: Double,
    /** S=核心 A=次要 B=可选 C=无效（对齐 bot 的有效词条梯度）。 */
    val tier: String,
)

/** 单枚声骸的评分结果。 */
data class EchoScore(
    val echo: Echo,
    val details: List<SubScoreDetail>,
    /** 副词条加权得分之和（等效词条数口径）。 */
    val subScore: Double,
    val mainHit: Boolean,
    /** 归一到 0~1：subScore / 5 档全落最高权重词条的理论上限。 */
    val ratio: Double,
    /** 0~100 的词条完成度；主词条命中另加固定分，最高略超 100。 */
    val score: Double,
    val grade: String,
) {
    val total: Double get() = score + if (mainHit) mainBonusApplied else 0.0
    var mainBonusApplied: Double = 0.0
        internal set

    val validCount: Int get() = details.count { it.tier != "C" }
}

/** 一个「3+2」套装组合方案（3件套 + 2件套），带总分与逐枚明细。 */
data class SonataCombo(
    val threePiece: String,
    val twoPiece: String,
    val echoes: List<EchoScore>,
    val totalScore: Double,
)

/** 权重表整体，来自 assets + 用户覆盖合并后的产物。 */
data class WeightTable(
    val subMeta: Map<SubStat, EchoSubMeta>,
    val profiles: List<WeightProfile>,
) {
    fun meta(stat: SubStat): EchoSubMeta? = subMeta[stat]
}
