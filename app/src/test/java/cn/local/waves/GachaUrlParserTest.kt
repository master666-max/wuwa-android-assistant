package cn.local.waves

import cn.local.waves.data.GachaUrlParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GachaUrlParserTest {

    @Test
    fun `full link parses every field`() {
        val link = "https://aki-gm-resources.aki-game.com/aki/gacha/index.html#/record" +
            "?svr_id=76402e5b20be2c39f095a152090afddc&player_id=100000001&lang=zh-Hans" +
            "&gacha_id=100084&gacha_type=1&svr_area=cn&record_id=0123456789abcdef0123456789abcdef" +
            "&resources_id=4e72d71659676be7c39c94f18f807740&platform=PC"
        val params = GachaUrlParser.parse(link)!!
        assertEquals("100000001", params.playerId)
        assertEquals("0123456789abcdef0123456789abcdef", params.recordId)
        assertEquals("76402e5b20be2c39f095a152090afddc", params.serverId)
        assertEquals("cn", params.serverArea)
        assertFalse(GachaUrlParser.isGlobal(params))
    }

    @Test
    fun `escaped log line is unescaped then parsed`() {
        val raw = "\"...#/record?player_id\\u003d100000002\\u0026record_id\\u003dffff0000ffff0000ffff0000ffff0000\""
        val params = GachaUrlParser.parse(raw)!!
        assertEquals("100000002", params.playerId)
        assertEquals("ffff0000ffff0000ffff0000ffff0000", params.recordId)
    }

    @Test
    fun `bare record id falls back to known uid`() {
        val params = GachaUrlParser.parse(
            "record_id=abcdef0123456789abcdef0123456789",
            fallbackPlayerId = "802104525",
        )!!
        assertEquals("802104525", params.playerId)
        assertEquals("919752ae5ea09c1ced910dd668a63ffb", params.serverId)
        assertTrue(GachaUrlParser.isGlobal(params))
    }

    @Test
    fun `raw bare record id uses fallback uid`() {
        val params = GachaUrlParser.parse(
            "abcdef0123456789abcdef0123456789",
            fallbackPlayerId = "100000001",
        )!!
        assertEquals("100000001", params.playerId)
        assertEquals("abcdef0123456789abcdef0123456789", params.recordId)
    }

    @Test
    fun `missing record id returns null`() {
        assertNull(GachaUrlParser.parse("player_id=100000001", fallbackPlayerId = "100000001"))
    }

    @Test
    fun `query only fragment parses`() {
        val params = GachaUrlParser.parse(
            "player_id=100000001&record_id=0123456789abcdef0123456789abcdef&lang=en",
        )!!
        assertEquals("en", params.languageCode)
    }
}
