package cn.local.waves.engine

import cn.local.waves.data.EchoSlot
import cn.local.waves.data.StatLine

/**
 * 纯函数声骸评分器，不碰网络、不碰文件、不碰 Android，方便 JVM 单测。
 *
 * 口径（对齐 bot 卡片的颗粒度）：每条副词条先按「单档中值」折算成等效档位（最多 5 档），
 * 再乘该画像下这条词条的相对权重；完成度以「5 档全部落在最高权重词条」为 100 分。
 * 每条副词条同时给出梯度 S/A/B/C：S=核心、A=次要、B=可选、C=无效。
 *
 * 这是本地启发式，不代表官方评分，也不冒充第三方识图分（那是 scoreecho API，需 WavesToken）。
 */
object EchoScorer {

    /** 单条副词条理论上最多被 roll 几次（初始 1 + 强化 4）。 */
    const val MAX_ROLLS_PER_SUB = 5

    /** 对一枚声骸按画像评分。缺 valuePerRoll 的词条按每档 = 1 处理。 */
    fun score(echo: Echo, profile: WeightProfile, table: WeightTable): EchoScore {
        val positiveWeights = profile.weights.values.filter { it > 0 }
        val maxWeight = positiveWeights.maxOrNull() ?: 0.0
        // 理论天花板：5 档全部落在该画像权重最高的词条上（现实中不可能，保证分数不虚高）。
        val ideal = MAX_ROLLS_PER_SUB * maxWeight

        val details = echo.subs.map { sub ->
            // 接口按角色标注 valid=false 的词条不参与评分（和 bot 按角色取权重同义）。
            val weight = if (sub.valid == false) 0.0 else (profile.weights[sub.stat] ?: 0.0)
            val meta = table.meta(sub.stat)
            val perRoll = meta?.valuePerRoll?.takeIf { it > 0 } ?: 1.0
            val rolls = (sub.value / perRoll).coerceIn(0.0, MAX_ROLLS_PER_SUB.toDouble())
            SubScoreDetail(
                stat = sub.stat,
                name = meta?.cnName ?: sub.stat.key,
                value = sub.value,
                percent = meta?.isPercent ?: false,
                rolls = rolls,
                weight = weight,
                contribution = weight * rolls,
                tier = when {
                    sub.valid == false -> "C"
                    else -> profile.tiers[sub.stat] ?: tierOf(weight, maxWeight)
                },
            )
        }

        val subScore = details.sumOf { it.contribution }
        val mainHit = echo.main?.let { it.stat in profile.preferredMain } ?: false
        val ratio = if (ideal > 0) (subScore / ideal).coerceIn(0.0, 1.0) else 0.0
        val score = ratio * 100.0
        val bonus = if (mainHit) profile.mainBonus else 0.0
        return EchoScore(
            echo = echo,
            details = details,
            subScore = subScore,
            mainHit = mainHit,
            ratio = ratio,
            score = score,
            grade = gradeOf(score + bonus),
        ).also { it.mainBonusApplied = bonus }
    }

    /** 词条梯度：和画像内最高权重比较。 */
    private fun tierOf(weight: Double, maxWeight: Double): String = when {
        weight <= 0.0 || maxWeight <= 0.0 -> "C"
        weight >= maxWeight * 0.85 -> "S"
        weight >= maxWeight * 0.5 -> "A"
        else -> "B"
    }

    /** 评级阈值按 0~110 总分（词条分 + 主词条加分）定。 */
    private fun gradeOf(total: Double): String = when {
        total >= 90.0 -> "SSS"
        total >= 82.0 -> "SS"
        total >= 72.0 -> "S"
        total >= 55.0 -> "A"
        total >= 38.0 -> "B"
        else -> "C"
    }

    /** 把角色详情里的 [EchoSlot] 归一化成评分用的 [Echo]。 */
    fun fromSlot(slot: EchoSlot): Echo = Echo(
        name = slot.name,
        cost = slot.cost,
        sonata = slot.sonata,
        main = slot.mainStats.firstNotNullOfOrNull { parseStat(it) }?.let { MainStat(it.stat, it.value) },
        subs = slot.subStats.mapNotNull { parseStat(it) },
        extraMains = slot.mainStats.drop(1).mapNotNull { parseStat(it) }.map { MainStat(it.stat, it.value) },
        level = slot.level,
        quality = slot.quality,
        icon = slot.icon,
    )

    /** 把「暴击率  12.4%」这类 [StatLine] 解析成 [SubStatValue]；识别不了返回 null。 */
    fun parseStat(line: StatLine): SubStatValue? {
        var stat = SubStatCatalog.match(line.name) ?: return null
        // 「生命 8.6%」和「生命 390」同名：带百分号的一律归到百分比词条。
        if (line.value.contains("%")) {
            stat = when (stat) {
                SubStat.ATK_FLAT -> SubStat.ATK_PCT
                SubStat.HP_FLAT -> SubStat.HP_PCT
                SubStat.DEF_FLAT -> SubStat.DEF_PCT
                else -> stat
            }
        }
        val value = line.value.trim().removeSuffix("%").replace(",", "").toDoubleOrNull() ?: return null
        return SubStatValue(stat, value, line.valid)
    }
}