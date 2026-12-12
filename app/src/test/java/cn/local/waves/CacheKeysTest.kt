package cn.local.waves

import cn.local.waves.data.CacheKeys
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CacheKeysTest {

    @Test
    fun keyFormat() {
        assertEquals("home_widget|100000001|", CacheKeys.key(CacheKeys.HOME_WIDGET, "100000001"))
        assertEquals("news_detail|_|9527", CacheKeys.key(CacheKeys.NEWS_DETAIL, "_", "9527"))
    }

    @Test
    fun foreverTtlNeverExpires() {
        val old = System.currentTimeMillis() - 10 * CacheKeys.TTL_HOUR_24
        assertFalse(CacheKeys.isExpired(old, CacheKeys.TTL_FOREVER, System.currentTimeMillis()))
        assertFalse(CacheKeys.isStale(old, CacheKeys.TTL_FOREVER, System.currentTimeMillis()))
    }

    @Test
    fun expiryAndStaleness() {
        val now = System.currentTimeMillis()
        assertFalse(CacheKeys.isExpired(now - CacheKeys.TTL_MIN_10 / 2, CacheKeys.TTL_MIN_10, now))
        assertTrue(CacheKeys.isExpired(now - CacheKeys.TTL_MIN_10 * 2, CacheKeys.TTL_MIN_10, now))
        assertTrue(CacheKeys.isStale(now - CacheKeys.TTL_MIN_10 * 3 / 4, CacheKeys.TTL_MIN_10, now))
        assertFalse(CacheKeys.isStale(now - CacheKeys.TTL_MIN_10 / 4, CacheKeys.TTL_MIN_10, now))
    }
}
