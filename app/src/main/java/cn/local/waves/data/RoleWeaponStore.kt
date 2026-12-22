package cn.local.waves.data

import org.json.JSONObject

/** 图墙卡片用的武器摘要缓存，按账号下的游戏角色（roleId）隔离。 */
class RoleWeaponStore(private val cache: CacheStore) {

    fun load(roleId: String): Map<String, WeaponBrief> = buildMap {
        for ((charId, payload) in cache.payloads(CacheKeys.ROLE_WEAPON, roleId)) {
            parse(charId, payload)?.let { put(charId, it) }
        }
    }

    fun put(roleId: String, brief: WeaponBrief) {
        cache.put(CacheKeys.ROLE_WEAPON, roleId, brief.charId, encode(brief).toString(), CacheKeys.TTL_FOREVER)
    }

    companion object {
        fun encode(brief: WeaponBrief): JSONObject = JSONObject()
            .put("name", brief.name)
            .put("reson", brief.reson)
            .put("at", brief.at)

        fun parse(charId: String, payload: String): WeaponBrief? = try {
            val obj = JSONObject(payload)
            val name = obj.optString("name")
            val reson = obj.optInt("reson")
            val at = obj.optLong("at")
            if (name.isBlank() || reson <= 0) null else WeaponBrief(charId, name, reson, at)
        } catch (_: Exception) {
            null
        }
    }
}
