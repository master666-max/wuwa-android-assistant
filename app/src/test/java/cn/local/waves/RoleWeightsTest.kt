package cn.local.waves

import cn.local.waves.engine.SubStat
import cn.local.waves.engine.parseRoleWeights
import org.junit.Assert.assertEquals
import org.junit.Test

class RoleWeightsTest {

    @Test
    fun parsesRoleTemplate() {
        val raw = """
            {"roles":{"1410":{
              "name":"尤诺-通用","roleName":"尤诺","label":"通用",
              "weights":{"critRate":2,"critDmg":1,"liberDmg":0.715,"unknownStat":9},
              "preferredMain":["atkPct","elemDmg"],
              "tiers":{"critRate":"S","critDmg":"S","liberDmg":"A","badStat":"S"}
            }}}
        """.trimIndent()
        val template = parseRoleWeights(raw)["1410"]!!
        assertEquals("尤诺", template.roleName)
        assertEquals("通用", template.label)
        assertEquals(2.0, template.weights[SubStat.CRIT_RATE]!!, 1e-9)
        assertEquals(0.715, template.weights[SubStat.LIBERATION_DMG]!!, 1e-9)
        assertEquals(null, template.weights.keys.firstOrNull { it.key == "unknownStat" })
        assertEquals(setOf(SubStat.ATK_PCT, SubStat.ELEM_DMG), template.preferredMain)
        assertEquals("S", template.tiers[SubStat.CRIT_RATE])
        assertEquals("A", template.tiers[SubStat.LIBERATION_DMG])
    }
}