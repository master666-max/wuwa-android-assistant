package cn.local.waves

import cn.local.waves.worker.Workers
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneId

/** 只测纯函数：下一次 08:05（Asia/Shanghai）的延迟。 */
class WorkScheduleTest {

    private val zone = ZoneId.of("Asia/Shanghai")

    private fun at(date: String, time: String): Long =
        java.time.LocalDateTime.parse("${date}T$time").atZone(zone).toInstant().toEpochMilli()

    @Test
    fun beforeMorningTargetsToday() {
        val now = at("2026-12-10", "06:00:00")
        val delay = Workers.nextSignInDelayMillis(now)
        val target = at("2026-12-10", "08:05:00")
        assertTrue("delay=$delay", delay in 1..(target - now + 1000))
    }

    @Test
    fun afterMorningTargetsTomorrow() {
        val now = at("2026-12-10", "12:00:00")
        val delay = Workers.nextSignInDelayMillis(now)
        val target = at("2026-12-11", "08:05:00")
        assertTrue("delay=$delay", delay in 1..(target - now + 1000))
    }

    @Test
    fun neverNegative() {
        val now = at("2026-12-10", "08:05:00")
        assertTrue(Workers.nextSignInDelayMillis(now) >= 0)
    }
}
