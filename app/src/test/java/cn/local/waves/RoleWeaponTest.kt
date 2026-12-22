package cn.local.waves

import cn.local.waves.data.RoleWeaponStore
import cn.local.waves.data.WeaponBrief
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RoleWeaponTest {

    @Test
    fun briefRoundTrip() {
        val brief = WeaponBrief("1410", "万物持存的注释", 1, 1766000000000L)
        assertEquals(brief, RoleWeaponStore.parse("1410", RoleWeaponStore.encode(brief).toString()))
    }

    @Test
    fun parseRejectsInvalidPayload() {
        assertNull(RoleWeaponStore.parse("1410", "not-json"))
        assertNull(RoleWeaponStore.parse("1410", "{}"))
        assertNull(RoleWeaponStore.parse("1410", """{"name":"x","reson":0,"at":1}"""))
    }
}
