package cn.local.waves

import cn.local.waves.data.JsonRedactor
import cn.local.waves.ui.common.maskMiddle
import cn.local.waves.ui.common.maskTail
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class RedactTextTest {

    @Test
    fun maskTailKeepsLastChars() {
        assertEquals("…0001", maskTail("100000001", 4))
        assertEquals("…1", maskTail("100000001", 1))
    }

    @Test
    fun maskTailHandlesShortAndBlank() {
        assertEquals("42", maskTail("42", 4))
        assertEquals("—", maskTail("", 4))
    }

    @Test
    fun maskMiddleKeepsHeadAndTail() {
        assertEquals("100…0001", maskMiddle("100000001"))
        assertEquals("abc", maskMiddle("abc"))
    }

    @Test
    fun jsonRedactorMasksIdentityFields() {
        val raw = JSONObject(
            """
            {"userName":"某玩家","mobile":"13700000000","roleId":"130157816",
             "ipRegion":"上海","record_id":"abcdef0123456789","token":"secret"}
            """.trimIndent(),
        ).toString()
        val out = JsonRedactor.redactJson(raw)
        assertFalse(out.contains("某玩家"))
        assertFalse(out.contains("13700000000"))
        assertFalse(out.contains("130157816"))
        assertFalse(out.contains("上海"))
        assertFalse(out.contains("abcdef0123456789"))
        assertFalse(out.contains("secret"))
    }
}
