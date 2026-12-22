package cn.local.waves

import cn.local.waves.data.StatLine
import cn.local.waves.engine.DamageZoneCalc
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DamageZonesTest {

    // 来自真实 getRoleDetail 返回（尤诺 1410）的面板属性
    private val attrs = listOf(
        StatLine("生命", "17599"),
        StatLine("攻击", "1944"),
        StatLine("防御", "1327"),
        StatLine("暴击", "88.3%"),
        StatLine("暴击伤害", "264.2%"),
        StatLine("共鸣效率", "117.6%"),
        StatLine("共鸣技能伤害加成", "15.0%"),
        StatLine("重击伤害加成", "7.9%"),
        StatLine("共鸣解放伤害加成", "26.6%"),
        StatLine("气动伤害加成", "70.0%"),
    )

    @Test
    fun computeFromRealPanel() {
        val zones = DamageZoneCalc.compute(attrs, "气动")!!
        assertEquals(0.883, zones.critRate, 1e-9)
        assertEquals(2.642, zones.critDmg, 1e-9)
        val expected = 1 + 0.883 * (2.642 - 1)
        assertEquals(expected, zones.critExpected, 1e-9)
        assertEquals(1.70, zones.elemZone, 1e-9)
        assertEquals("气动伤害加成", zones.elemLabel)
        assertEquals(listOf("普攻", "重击", "共鸣技能", "共鸣解放"), zones.rows.map { it.skill })

        val normal = zones.rows.first { it.skill == "普攻" }
        assertEquals(0.0, normal.skillBonus, 1e-9)
        assertEquals(1.70, normal.zone, 1e-9)
        assertEquals(1944 * expected * 1.70, normal.index, 1e-6)

        val liberation = zones.rows.first { it.skill == "共鸣解放" }
        assertEquals(0.266, liberation.skillBonus, 1e-9)
        assertEquals(1.966, liberation.zone, 1e-9)
        assertEquals(1944 * expected * 1.966, liberation.index, 1e-6)
    }

    @Test
    fun critRateIsClampedForExpectedValue() {
        val over = listOf(
            StatLine("攻击", "1000"),
            StatLine("暴击", "120%"),
            StatLine("暴击伤害", "200%"),
        )
        val zones = DamageZoneCalc.compute(over, "")!!
        assertEquals(1.2, zones.critRate, 1e-9)
        assertEquals(2.0, zones.critExpected, 1e-9)
        assertEquals(1.0, zones.elemZone, 1e-9)
        assertEquals("属性伤害加成", zones.elemLabel)
    }

    @Test
    fun missingCoreStatsReturnsNull() {
        assertNull(DamageZoneCalc.compute(listOf(StatLine("攻击", "1944"), StatLine("暴击", "50%")), "气动"))
        assertNull(DamageZoneCalc.compute(listOf(StatLine("暴击", "50%"), StatLine("暴击伤害", "200%")), "气动"))
    }

    @Test
    fun parsePercent() {
        assertEquals(0.883, DamageZoneCalc.parsePercent("88.3%")!!, 1e-9)
        assertEquals(2.642, DamageZoneCalc.parsePercent("264.2%")!!, 1e-9)
        assertEquals(1944.0, DamageZoneCalc.parsePercent("1944")!!, 1e-9)
        assertNull(DamageZoneCalc.parsePercent("—"))
    }
}
