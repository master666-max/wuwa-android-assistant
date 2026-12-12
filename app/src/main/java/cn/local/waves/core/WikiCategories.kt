package cn.local.waves.core

data class WikiCategory(val id: String, val name: String)

object WikiCategories {
    val all = listOf(
        WikiCategory("1105", "共鸣者"),
        WikiCategory("1106", "武器"),
        WikiCategory("1107", "声骸"),
        WikiCategory("1219", "合鸣效果"),
        WikiCategory("1158", "敌人"),
        WikiCategory("1264", "可合成道具"),
        WikiCategory("1265", "道具合成图纸"),
        WikiCategory("1217", "补给"),
        WikiCategory("1161", "资源"),
        WikiCategory("1218", "素材"),
        WikiCategory("1223", "特殊道具"),
        WikiCategory("1293", "活动"),
    )

    fun name(id: String): String = all.firstOrNull { it.id == id }?.name ?: id
}
