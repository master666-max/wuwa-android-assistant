package cn.local.waves

import cn.local.waves.engine.SubStat
import cn.local.waves.engine.parseCalcTemplate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** 校验端上把 XWUID calc.json 转成权重模板时，与快照资产口径一致。 */
class RoleCalcParseTest {

    @Test
    fun parsesRemoteCalcLikeSnapshot() {
        val raw = """
            {
              "name":"尤诺-通用",
              "main_props":{
                "1":{"攻击%":0.4,"生命":0},
                "3":{"共鸣效率":0,"属性伤害加成":0.275,"攻击":0.025,"攻击%":0.275},
                "4":{"攻击":0.025,"攻击%":0.275,"暴击":0.33,"暴击伤害":0.25}
              },
              "sub_props":{
                "攻击":0.1,"攻击%":1.1,"生命":0,"生命%":0,"防御":0,"防御%":0,
                "暴击":2,"暴击伤害":1,"技能伤害加成":1.1,"共鸣效率":0.2
              },
              "max_main_props":{"1.1":["攻击%","生命"],"3.1":["属性伤害加成","攻击"],"4.1":["暴击伤害","攻击"]},
              "skill_weight":[0,0,0,0.65],
              "grade":{
                "valid_s":["暴击","暴击伤害","攻击","气动伤害加成"],
                "valid_a":["共鸣解放伤害加成"],
                "valid_b":["共鸣效率"]
              }
            }
        """.trimIndent()

        val template = parseCalcTemplate("1410", raw)!!
        assertEquals("尤诺", template.roleName)
        assertEquals("通用", template.label)
        assertEquals(2.0, template.weights[SubStat.CRIT_RATE]!!, 1e-9)
        assertEquals(1.0, template.weights[SubStat.CRIT_DMG]!!, 1e-9)
        assertEquals(1.1, template.weights[SubStat.ATK_PCT]!!, 1e-9)
        assertEquals(0.2, template.weights[SubStat.ENERGY_REGEN]!!, 1e-9)
        assertEquals(0.0, template.weights[SubStat.BASIC_DMG]!!, 1e-9)
        assertEquals(0.715, template.weights[SubStat.LIBERATION_DMG]!!, 1e-9)
        assertEquals("S", template.tiers[SubStat.CRIT_RATE])
        assertEquals("A", template.tiers[SubStat.LIBERATION_DMG])
        assertEquals("B", template.tiers[SubStat.ENERGY_REGEN])
        assertTrue(
            template.preferredMain.containsAll(
                setOf(SubStat.ATK_PCT, SubStat.ELEM_DMG, SubStat.CRIT_DMG),
            ),
        )
        assertEquals("remote", template.origin)
    }

    @Test
    fun skillWeightsUseBaseTimesRatio() {
        val raw = """
            {"name":"测试-通用","sub_props":{"技能伤害加成":1.2,"普攻伤害加成":99,"暴击":2},
             "skill_weight":[0.6,0,0.2,0.4],"main_props":{},"max_main_props":{},"grade":{}}
        """.trimIndent()
        val template = parseCalcTemplate("9999", raw)!!
        assertEquals(0.72, template.weights[SubStat.BASIC_DMG]!!, 1e-9)
        assertEquals(0.0, template.weights[SubStat.HEAVY_DMG]!!, 1e-9)
        assertEquals(0.24, template.weights[SubStat.RESO_SKILL_DMG]!!, 1e-9)
        assertEquals(0.48, template.weights[SubStat.LIBERATION_DMG]!!, 1e-9)
    }
}