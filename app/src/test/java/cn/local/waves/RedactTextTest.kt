package cn.local.waves

import cn.local.waves.ui.common.maskMiddle
import cn.local.waves.ui.common.maskTail
import org.junit.Assert.assertEquals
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
}
