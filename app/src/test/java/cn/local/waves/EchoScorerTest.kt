package cn.local.waves

import cn.local.waves.data.StatLine
import cn.local.waves.engine.Echo
import cn.local.waves.engine.EchoOptimizer
import cn.local.waves.engine.EchoScorer
import cn.local.waves.engine.EchoSubMeta
import cn.local.waves.engine.MainStat
import cn.local.waves.engine.SubStat
import cn.local.waves.engine.SubStatValue
import cn.local.waves.engine.WeightProfile
import cn.local.waves.engine.WeightTable
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 只验证评分 / 优化的**算法**，用整数友好的标定（perRoll=10），不绑定任何真实游戏数值。
 */
class EchoScorerTest {

    private val meta = listOf(
        SubStat.CRIT_RATE, SubStat.CRIT_DMG, SubStat.ATK_PCT, SubStat.HP_PCT, SubStat.DEF_PCT,
    ).associateWith {
        EchoSubMeta(it, it.key, listOf(it.key), valuePerRoll = 10.0, isPercent = true)
    }

    private val table = WeightTable(subMeta = meta, profiles = emptyList())

    private val critProfile = WeightProfile(
        id = "t",
        name = "test",
        weights = mapOf(
            SubStat.CRIT_RATE to 2.0,
            SubStat.CRIT_DMG to 1.4,
            SubStat.ATK_PCT to 1.0,
            SubStat.HP_PCT to 0.3,
            SubStat.DEF_PCT to 0.0,
        ),
        preferredMain = setOf(SubStat.CRIT_RATE),
        mainBonus = 10.0,
    )

    private fun echo(vararg subs: Pair<SubStat, Double>, sonata: String = "S1", main: SubStat? = null) =
        Echo(
            name = "E",
            cost = 4,
            sonata = sonata,
            main = main?.let { MainStat(it, 10.0) },
            subs = subs.map { SubStatValue(it.first, it.second) },
        )

    @Test
    fun subScoreIsWeightTimesRolls() {
        // crit 20/10=2 档 × 2.0 = 4.0；atk 10/10=1 档 × 1.0 = 1.0 → 5.0
        val s = EchoScorer.score(echo(SubStat.CRIT_RATE to 20.0, SubStat.ATK_PCT to 10.0), critProfile, table)
        assertEquals(5.0, s.subScore, 1e-6)
        // 满分基准 = 最高权重 2 × 5 档 = 10 → 5/10 = 0.5 → 50 分 → B
        assertEquals(0.5, s.ratio, 1e-6)
        assertEquals(50.0, s.score, 1e-6)
        assertEquals("B", s.grade)
    }

    @Test
    fun rollsCappedAtMax() {
        val s = EchoScorer.score(echo(SubStat.CRIT_RATE to 100.0), critProfile, table)
        // 100/10=10 → 截到 5 档 × 2.0 = 10 = 天花板 → 100 分 → SSS
        assertEquals(10.0, s.subScore, 1e-6)
        assertEquals(1.0, s.ratio, 1e-6)
        assertEquals("SSS", s.grade)
    }

    @Test
    fun zeroWeightStatAddsNothingButDoesNotBreakRatio() {
        val s = EchoScorer.score(echo(SubStat.DEF_PCT to 50.0, SubStat.CRIT_RATE to 10.0), critProfile, table)
        // def 权重 0 → 0 贡献；crit 1 档 × 2.0 = 2；2/10 = 0.2
        assertEquals(2.0, s.subScore, 1e-6)
        assertEquals(0.2, s.ratio, 1e-6)
        assertEquals(1, s.validCount)
    }

    @Test
    fun detailsExposeRollsContributionAndTier() {
        val s = EchoScorer.score(
            echo(SubStat.CRIT_RATE to 25.0, SubStat.ATK_PCT to 5.0, SubStat.DEF_PCT to 10.0),
            critProfile,
            table,
        )
        val crit = s.details.first { it.stat == SubStat.CRIT_RATE }
        val atk = s.details.first { it.stat == SubStat.ATK_PCT }
        val def = s.details.first { it.stat == SubStat.DEF_PCT }
        assertEquals(2.5, crit.rolls, 1e-6)
        assertEquals(5.0, crit.contribution, 1e-6)
        assertEquals("S", crit.tier)
        assertEquals(0.5, atk.rolls, 1e-6)
        assertEquals("A", atk.tier)
        assertEquals("C", def.tier)
        assertEquals(0.0, def.contribution, 1e-6)
        assertEquals(2, s.validCount)
    }

    @Test
    fun perfectTopFourSubsReachFullScore() {
        val s = EchoScorer.score(
            echo(
                SubStat.CRIT_RATE to 50.0,
                SubStat.CRIT_DMG to 70.0,
                SubStat.ATK_PCT to 50.0,
                SubStat.HP_PCT to 50.0,
            ),
            critProfile,
            table,
        )
        assertEquals(1.0, s.ratio, 1e-6)
        assertEquals(100.0, s.score, 1e-6)
        assertEquals("SSS", s.grade)
        assertEquals(4, s.validCount)
    }

    @Test
    fun profileTiersOverrideWeightRatio() {
        val prof = critProfile.copy(tiers = mapOf(SubStat.CRIT_DMG to "B"))
        val s = EchoScorer.score(echo(SubStat.CRIT_DMG to 10.0), prof, table)
        assertEquals("B", s.details.first().tier)
    }

    @Test
    fun mainHitAddsBonus() {
        val withMain = EchoScorer.score(echo(SubStat.CRIT_RATE to 10.0, main = SubStat.CRIT_RATE), critProfile, table)
        val without = EchoScorer.score(echo(SubStat.CRIT_RATE to 10.0, main = SubStat.HP_PCT), critProfile, table)
        assertTrue(withMain.mainHit)
        assertEquals(without.total + 10.0, withMain.total, 1e-6)
    }

    @Test
    fun unknownPerRollDefaultsToOne() {
        // energyRegen 不在 meta 里 → perRoll 兜底 1 → value 3 = 3 档 ×（该画像无权重=0）→ 0
        val s = EchoScorer.score(echo(SubStat.ENERGY_REGEN to 3.0), critProfile, table)
        assertEquals(0.0, s.subScore, 1e-6)
    }

    @Test
    fun invalidSubDoesNotScore() {
        val s = EchoScorer.score(
            Echo(
                name = "E",
                cost = 4,
                sonata = "S1",
                main = null,
                subs = listOf(SubStatValue(SubStat.CRIT_RATE, 20.0, valid = false)),
            ),
            critProfile,
            table,
        )
        assertEquals(0.0, s.subScore, 1e-6)
        assertEquals("C", s.details.first().tier)
        assertEquals(0, s.validCount)
    }

    @Test
    fun percentValueDisambiguatesBareStatNames() {
        // 「攻击 100」= 小攻击，「攻击 7.9%」= 攻击加成
        assertEquals(SubStat.ATK_FLAT, EchoScorer.parseStat(StatLine("攻击", "100"))?.stat)
        assertEquals(SubStat.ATK_PCT, EchoScorer.parseStat(StatLine("攻击", "7.9%"))?.stat)
        assertEquals(SubStat.HP_PCT, EchoScorer.parseStat(StatLine("生命", "8.6%"))?.stat)
        assertEquals(SubStat.HP_FLAT, EchoScorer.parseStat(StatLine("生命", "390"))?.stat)
    }

    @Test
    fun elementalMainMapsToElemDmg() {
        val stat = EchoScorer.parseStat(StatLine("气动伤害加成", "30.0%"))?.stat
        assertEquals(SubStat.ELEM_DMG, stat)
    }

    @Test
    fun optimizerPrefersBestThreePlusTwo() {
        val pool = buildList {
            // 套 A：3 枚高分
            repeat(3) { add(EchoScorer.score(echo(SubStat.CRIT_RATE to 50.0, sonata = "A"), critProfile, table)) }
            // 套 B：2 枚
            repeat(2) { add(EchoScorer.score(echo(SubStat.CRIT_RATE to 50.0, sonata = "B"), critProfile, table)) }
            // 干扰套 C：一堆低分
            repeat(5) { add(EchoScorer.score(echo(SubStat.HP_PCT to 10.0, sonata = "C"), critProfile, table)) }
        }
        val combos = EchoOptimizer.bestCombos(pool, topN = 3)
        assertTrue(combos.isNotEmpty())
        val best = combos.first()
        // 最优应是全暴击组：3A+2B 或 5 件套（A 只有 3 枚，所以 5 件套只能是 C，但 C 低分）
        assertEquals(5, best.echoes.size)
        assertTrue(best.totalScore >= combos.last().totalScore)
    }
}