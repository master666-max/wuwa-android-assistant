package cn.local.waves.engine

/**
 * 副词条中文名 → [SubStat] 的识别表。
 *
 * 内置一份兜底别名（不依赖 assets），[WeightStore] 读到 assets 里的 aliases 后再合并进来，
 * 这样即使数据表缺失，从角色详情带入的声骸也能识别常见词条。
 */
object SubStatCatalog {
    private val builtin: Map<SubStat, List<String>> = mapOf(
        SubStat.ATK_PCT to listOf("攻击加成", "攻击百分比", "atk"),
        SubStat.HP_PCT to listOf("生命加成", "生命百分比", "hp"),
        SubStat.DEF_PCT to listOf("防御加成", "防御百分比", "def"),
        SubStat.ATK_FLAT to listOf("攻击", "小攻击"),
        SubStat.HP_FLAT to listOf("生命", "小生命"),
        SubStat.DEF_FLAT to listOf("防御", "小防御"),
        SubStat.CRIT_RATE to listOf("暴击率", "暴击"),
        SubStat.CRIT_DMG to listOf("暴击伤害", "爆伤"),
        SubStat.ENERGY_REGEN to listOf("共鸣效率", "充能效率"),
        SubStat.BASIC_DMG to listOf("普攻伤害", "普通攻击伤害"),
        SubStat.HEAVY_DMG to listOf("重击伤害"),
        SubStat.INTRO_DMG to listOf("谐度伤害", "谐奏伤害"),
        SubStat.RESO_SKILL_DMG to listOf("共鸣技能伤害"),
        SubStat.LIBERATION_DMG to listOf("共鸣解放伤害"),
        SubStat.FIXED_DMG to listOf("固定伤害"),
        SubStat.ELEM_DMG to listOf(
            "属性伤害加成", "气动伤害加成", "热熔伤害加成", "导电伤害加成",
            "衍射伤害加成", "湮灭伤害加成", "冷凝伤害加成",
        ),
    )

    @Volatile
    private var merged: Map<SubStat, List<String>> = builtin

    /** 用 assets 里的别名覆盖/补充内置表。key = SubStat.key。 */
    fun install(extras: Map<SubStat, List<String>>) {
        merged = if (extras.isEmpty()) builtin else builtin.mapValues { (stat, names) ->
            (extras[stat].orEmpty() + names).distinct()
        }
    }

    /** 匹配一个显示名。先精确（去空格），再包含匹配（长名优先，避免「攻击」误吃「攻击加成」）。 */
    fun match(rawName: String): SubStat? {
        val name = rawName.trim()
        if (name.isEmpty()) return null
        merged.forEach { (stat, aliases) ->
            if (aliases.any { it.equals(name, ignoreCase = true) }) return stat
        }
        val ordered = merged.entries
            .flatMap { (stat, aliases) -> aliases.map { stat to it } }
            .filter { (_, alias) -> alias.length >= 2 && name.contains(alias, ignoreCase = true) }
            .sortedByDescending { it.second.length }
        return ordered.firstOrNull()?.first
    }
}
