package cn.local.waves.data

data class ChallengeRoleRef(val roleId: String, val icon: String?)

data class TowerFloor(
    val floor: Int,
    val star: Int,
    val roles: List<ChallengeRoleRef>,
)

data class TowerArea(
    val areaId: Int,
    val name: String,
    val star: Int,
    val maxStar: Int,
    val floors: List<TowerFloor>,
)

data class TowerDifficulty(
    val difficulty: Int,
    val name: String,
    val areas: List<TowerArea>,
)

data class TowerData(
    val unlocked: Boolean,
    val endAt: Long,
    val difficulties: List<TowerDifficulty>,
)

data class SlashHalf(
    val buffName: String,
    val buffDesc: String,
    val buffIcon: String?,
    val buffQuality: Int,
    val score: Int,
    val roles: List<ChallengeRoleRef>,
)

data class SlashChallenge(
    val id: Int,
    val name: String,
    val score: Int,
    val rank: String,
    val halves: List<SlashHalf>,
)

data class SlashDifficulty(
    val difficulty: Int,
    val name: String,
    val allScore: Int,
    val maxScore: Int,
    val challenges: List<SlashChallenge>,
)

data class SlashData(
    val unlocked: Boolean,
    val endAt: Long,
    val difficulties: List<SlashDifficulty>,
)

data class MatrixBuff(val name: String, val icon: String?, val desc: String)

data class MatrixTeam(
    val round: Int,
    val score: Int,
    val bossCount: Int,
    val passBoss: Int,
    val buffs: List<MatrixBuff>,
    val roles: List<ChallengeRoleRef>,
)

data class MatrixMode(
    val modeId: Int,
    val unlocked: Boolean,
    val hasRecord: Boolean,
    val rank: Int,
    val score: Int,
    val bossCount: Int,
    val passBoss: Int,
    val round: Int,
    val teams: List<MatrixTeam>,
)

data class MatrixData(
    val unlocked: Boolean,
    val endAt: Long,
    val reward: Int,
    val totalReward: Int,
    val modes: List<MatrixMode>,
)

data class HologramChallenge(
    val id: Int,
    val bossName: String,
    val bossIcon: String?,
    val bossLevel: Int,
    val difficulty: Int,
    val passTimeMs: Long,
    val roles: List<Pair<String, Int>>,
)

data class HologramArea(
    val name: String,
    val challenges: List<HologramChallenge>,
)

data class HologramData(
    val open: Boolean,
    val unlocked: Boolean,
    val areas: List<HologramArea>,
)
