package cn.local.waves

import cn.local.waves.engine.EchoAssets
import cn.local.waves.engine.SubStat
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * 直接读仓库里真正打进 assets 的 JSON，验证结构能解析、关键画像/词条在位。
 * 这样即便没有设备、没有 token，也能确认声骸工具不会因数据表格式错误而空表。
 */
class EchoAssetsTest {

    private fun asset(name: String): String {
        val candidates = listOf(
            "src/main/assets/game/$name",
            "app/src/main/assets/game/$name",
        )
        val file = candidates.map(::File).firstOrNull { it.exists() }
            ?: error("找不到 asset $name（cwd=${File(".").absolutePath}）")
        return file.readText()
    }

    @Test
    fun subPropsParseWithCritAndAtk() {
        val meta = EchoAssets.parseSubMeta(asset("echo_sub_props.json"))
        assertTrue(meta.containsKey(SubStat.CRIT_RATE))
        assertTrue(meta.containsKey(SubStat.ATK_PCT))
        assertTrue((meta.getValue(SubStat.CRIT_RATE).valuePerRoll) > 0)
        assertTrue(meta.getValue(SubStat.CRIT_RATE).aliases.isNotEmpty())
    }

    @Test
    fun profilesParseWithWeights() {
        val profiles = EchoAssets.parseProfiles(asset("echo_suit_weights.json"))
        assertTrue(profiles.isNotEmpty())
        val crit = profiles.first { it.id == "general_crit" }
        assertTrue(crit.weights.getValue(SubStat.CRIT_RATE) > 0)
        assertTrue(crit.preferredMain.contains(SubStat.CRIT_RATE))
        assertTrue(crit.mainBonus > 0)
    }

    @Test
    fun everySubStatHasMeta() {
        val meta = EchoAssets.parseSubMeta(asset("echo_sub_props.json"))
        // 数据表应覆盖所有副词条，否则评分时该词条会退化到 perRoll=1
        SubStat.entries.forEach { assertTrue("缺 $it", meta.containsKey(it)) }
    }
}
