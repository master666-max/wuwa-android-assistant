package cn.local.waves.data

data class Role(
    val gameId: Int,
    val serverId: String,
    val roleId: String,
    val roleName: String,
    val level: Int,
    val iconUrl: String?,
)

data class DailyInfo(
    val roleName: String,
    val hasSignIn: Boolean,
    val signInText: String,
    val energyCur: Int,
    val energyTotal: Int,
    val energyFullAt: Long,
    val storeEnergyCur: Int,
    val storeEnergyTotal: Int,
    val livenessCur: Int,
    val livenessTotal: Int,
    val towerName: String?,
    val towerCur: Int,
    val towerTotal: Int,
    val towerEndAt: Long,
    val slashName: String?,
    val slashCur: Int,
    val slashTotal: Int,
    val slashEndAt: Long,
)

data class BaseInfo(
    val name: String,
    val uid: String,
    val level: Int,
    val worldLevel: Int,
    val activeDays: Int,
    val roleNum: Int,
    val achievementCount: Int,
    val storeEnergy: Int,
    val storeEnergyLimit: Int,
)

data class SignInitInfo(
    val signed: Boolean,
    val signedNum: Int,
    val serverTime: String,
)

class KuroException(val code: Int, override val message: String) : Exception(message) {
    val tokenExpired: Boolean get() = code == 220
    val batExpired: Boolean get() = code == 10903
}
