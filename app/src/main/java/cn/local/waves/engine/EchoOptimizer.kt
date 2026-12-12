package cn.local.waves.engine

/**
 * 「3+2」套装优化：从玩家的声骸池里挑出 5 枚，凑成一个三件套 + 一个二件套（或五件套），
 * 使评分之和最大，返回 Top-N 方案。
 *
 * 只按「套数 + 分数」排布，不强制 cost 4/3/3/1/1 的槽位（那和主词条选择绑定，交给用户），
 * 结果里带 cost 让用户自己对号入座。输入是已经用同一 profile 打过分的一批声骸。
 */
object EchoOptimizer {

    fun bestCombos(scored: List<EchoScore>, topN: Int = 3): List<SonataCombo> {
        if (scored.size < 5) return emptyList()

        val bySonata = scored
            .groupBy { it.echo.sonata.trim() }
            .mapValues { (_, list) -> list.sortedByDescending { it.total } }

        val sonatas = bySonata.keys.toList()
        val results = mutableListOf<SonataCombo>()

        // 五件套
        sonatas.forEach { a ->
            val pool = bySonata.getValue(a)
            if (pool.size >= 5) results += combo(a, "5件", pool.take(5))
        }

        // 3 + 2（两个不同套）
        sonatas.forEach { a ->
            val three = bySonata.getValue(a)
            if (three.size < 3) return@forEach
            sonatas.forEach { b ->
                if (a == b) return@forEach
                val two = bySonata.getValue(b)
                if (two.size < 2) return@forEach
                results += combo(a, "2件·$b", three.take(3) + two.take(2))
            }
        }

        return results
            .distinctBy { combo -> combo.echoes.map { it.echo }.toSortedSetBy { "${it.name}:${it.cost}" }.joinToString("|") }
            .sortedByDescending { it.totalScore }
            .take(topN)
    }

    private fun combo(three: String, twoLabel: String, echoes: List<EchoScore>): SonataCombo =
        SonataCombo(
            threePiece = three,
            twoPiece = twoLabel,
            echoes = echoes,
            totalScore = echoes.sumOf { it.total },
        )

    private fun <T> List<T>.toSortedSetBy(key: (T) -> String): List<T> =
        distinctBy(key).sortedBy(key)
}
