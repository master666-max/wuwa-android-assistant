package cn.local.waves.data

data class RoleSummary(
    val roleId: String,
    val name: String,
    val level: Int,
    val star: Int,
    val attribute: String,
    val weaponType: String,
    val chain: Int,
    val icon: String?,
    val isMainRole: Boolean,
    val skillLevel: Int,
)

data class StatLine(val name: String, val value: String, val valid: Boolean? = null)

data class EchoSlot(
    val name: String,
    val cost: Int,
    val quality: Int,
    val level: Int,
    val icon: String?,
    val sonata: String,
    val sonataNum: Int,
    val mainStats: List<StatLine>,
    val subStats: List<StatLine>,
)

data class WeaponInfo(
    val name: String,
    val star: Int,
    val level: Int,
    val resonLevel: Int,
    val icon: String?,
    val effect: String?,
)

data class ChainInfo(
    val name: String,
    val order: Int,
    val desc: String,
    val icon: String?,
    val unlocked: Boolean,
)

data class SkillInfo(
    val type: String,
    val name: String,
    val level: Int,
    val icon: String?,
)

data class RoleDetail(
    val roleId: String,
    val name: String,
    val level: Int,
    val star: Int,
    val attribute: String,
    val weaponType: String,
    val icon: String?,
    val chainCount: Int,
    val attributes: List<StatLine>,
    val weapon: WeaponInfo?,
    val echoes: List<EchoSlot?>,
    val chains: List<ChainInfo>,
    val skills: List<SkillInfo>,
)
