package cn.local.waves.engine

import cn.local.waves.data.StatLine

data class ZoneRow(
    val skill: String,
    val skillBonus: Double,
    val zone: Double,
    /** 面板攻击 × 暴击期望 × 增伤区，相当于 100% 倍率、无防御/抗性时的期望伤害。 */
    val index: Double,
)

data class DamageZones(
    val attack: Double,
    val critRate: Double,
    val critDmg: Double,
    val critExpected: Double,
    val elemName: String,
    val elemBonus: Double,
    val rows: List<ZoneRow>,
) {
    val elemZone: Double get() = 1 + elemBonus

    val elemLabel: String get() = if (elemName.isBlank()) "属性伤害加成" else "${elemName}伤害加成"
}

/** 只算面板乘区，不含技能倍率、防御/抗性与触发类 buff。 */
object DamageZoneCalc {

    private val SKILL_BONUS = listOf(
        "普攻" to "普攻伤害加成",
        "重击" to "重击伤害加成",
        "共鸣技能" to "共鸣技能伤害加成",
        "共鸣解放" to "共鸣解放伤害加成",
    )

    fun compute(attributes: List<StatLine>, attribute: String): DamageZones? {
        val critRate = percent(attributes, "暴击") ?: return null
        val critDmg = percent(attributes, "暴击伤害") ?: return null
        val attack = number(attributes, "攻击") ?: return null
        val critExpected = 1 + critRate.coerceIn(0.0, 1.0) * (critDmg - 1)
        val elemBonus = if (attribute.isNotBlank()) {
            percent(attributes, "${attribute}伤害加成") ?: 0.0
        } else {
            0.0
        }
        val rows = SKILL_BONUS.map { (skill, key) ->
            val bonus = percent(attributes, key) ?: 0.0
            val zone = 1 + elemBonus + bonus
            ZoneRow(
                skill = skill,
                skillBonus = bonus,
                zone = zone,
                index = attack * critExpected * zone,
            )
        }
        return DamageZones(
            attack = attack,
            critRate = critRate,
            critDmg = critDmg,
            critExpected = critExpected,
            elemName = attribute,
            elemBonus = elemBonus,
            rows = rows,
        )
    }

    private fun percent(attributes: List<StatLine>, name: String): Double? =
        attributes.firstOrNull { it.name == name }?.value?.let(::parsePercent)

    private fun number(attributes: List<StatLine>, name: String): Double? =
        attributes.firstOrNull { it.name == name }?.value?.let(::parseNumber)

    fun parsePercent(raw: String): Double? {
        val value = parseNumber(raw) ?: return null
        return if (raw.trim().endsWith("%")) value / 100 else value
    }

    private fun parseNumber(raw: String): Double? =
        Regex("-?\\d+(?:\\.\\d+)?").find(raw.replace(",", ""))?.value?.toDoubleOrNull()
}
