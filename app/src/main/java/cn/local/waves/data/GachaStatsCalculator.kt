package cn.local.waves.data

object GachaStatsCalculator {

    fun compute(records: List<GachaRecord>): GachaStats {
        val total = records.sumOf { it.count }
        val ssr = records.filter { it.qualityLevel >= 5 }.sumOf { it.count }
        val sr = records.filter { it.qualityLevel == 4 }.sumOf { it.count }
        val r = records.filter { it.qualityLevel == 3 }.sumOf { it.count }
        val fiveStars = records.filter { it.qualityLevel >= 5 }
            .sortedByDescending { it.timeMs }

        val pools = GachaPool.entries.mapNotNull { pool ->
            val poolRecords = records.filter { it.poolId == pool.id }
            if (poolRecords.isEmpty()) return@mapNotNull null
            val poolTotal = poolRecords.sumOf { it.count }
            val poolSsr = poolRecords.filter { it.qualityLevel >= 5 }.sumOf { it.count }

            var pity = 0
            poolRecords.sortedBy { it.timeMs }.forEach { record ->
                pity += record.count
                if (record.qualityLevel >= 5) pity = 0
            }

            PoolStats(
                pool = pool,
                total = poolTotal,
                ssr = poolSsr,
                sr = poolRecords.filter { it.qualityLevel == 4 }.sumOf { it.count },
                pity = pity,
                ssrAverage = if (poolSsr == 0) 0.0 else poolTotal.toDouble() / poolSsr,
            )
        }

        return GachaStats(
            total = total,
            ssr = ssr,
            sr = sr,
            r = r,
            astrites = total * 160,
            ssrAverage = if (ssr == 0) 0.0 else total.toDouble() / ssr,
            pools = pools,
            fiveStars = fiveStars,
        )
    }
}
