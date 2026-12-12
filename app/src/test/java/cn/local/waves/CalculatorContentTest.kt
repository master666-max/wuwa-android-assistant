package cn.local.waves

import cn.local.waves.data.CultivateSkill
import cn.local.waves.data.CultivateStatusView
import cn.local.waves.data.buildRoleCostContent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

/** 锁住 batchRoleCost 的上游模板契约：字段缺失时接口只会返回空清单。 */
class CalculatorContentTest {

    private val status = CultivateStatusView(
        roleId = "1410",
        name = "尤诺",
        level = 40,
        breakLevel = 3,
        weaponId = "21010056",
        weaponLevel = 20,
        weaponBreach = 2,
        skills = listOf(
            CultivateSkill("常态攻击", 1),
            CultivateSkill("共鸣技能", 5),
            CultivateSkill("共鸣解放", 10),
            CultivateSkill("变奏技能", 1),
            CultivateSkill("共鸣回路", 1),
        ),
        skillBreaks = listOf("2-1", "2-2", "2-3"),
    )

    @Test
    fun contentMatchesUpstreamTemplate() {
        val obj = buildRoleCostContent(status, listOf(10, 10, 10, 10, 10))
        assertEquals(1410L, obj.getLong("roleId"))
        assertEquals(40, obj.getInt("roleStartLevel"))
        assertEquals(90, obj.getInt("roleEndLevel"))

        val skills = obj.getJSONArray("skillLevelUpList")
        assertEquals(5, skills.length())
        assertEquals(1, skills.getJSONObject(0).getInt("startLevel"))
        assertEquals(10, skills.getJSONObject(0).getInt("endLevel"))
        assertEquals(5, skills.getJSONObject(1).getInt("startLevel"))
        assertEquals(10, skills.getJSONObject(2).getInt("endLevel"))

        val advance = obj.getJSONArray("advanceSkillList")
        assertEquals(7, advance.length())
        val nodes = (0 until advance.length()).map { advance.getString(it) }
        assertFalse(nodes.contains("2-1"))

        assertEquals(21010056L, obj.getLong("weaponId"))
        assertEquals(20, obj.getInt("weaponStartLevel"))
        assertEquals(90, obj.getInt("weaponEndLevel"))
        assertEquals("all", obj.getString("_category"))
    }

    @Test
    fun targetBelowCurrentKeepsCurrentLevel() {
        val obj = buildRoleCostContent(status, listOf(1, 1, 1, 1, 1))
        val skills = obj.getJSONArray("skillLevelUpList")
        // 已 Lv.10 的共鸣解放不会被目标 1 降级
        assertEquals(10, skills.getJSONObject(2).getInt("endLevel"))
    }
}