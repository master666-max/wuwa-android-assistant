package cn.local.waves.ui.echo

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cn.local.waves.core.Graph
import cn.local.waves.data.AuthState
import cn.local.waves.data.KuroException
import cn.local.waves.engine.Echo
import cn.local.waves.engine.EchoOptimizer
import cn.local.waves.engine.EchoScorer
import cn.local.waves.engine.EchoScore
import cn.local.waves.engine.SonataCombo
import cn.local.waves.engine.SubStat
import cn.local.waves.engine.WeightProfile
import cn.local.waves.engine.WeightTable
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

data class EchoUi(
    val loading: Boolean = false,
    val message: String? = null,
    val error: String? = null,
    val echoes: List<Echo> = emptyList(),
    val scored: List<EchoScore> = emptyList(),
    val combos: List<SonataCombo> = emptyList(),
    val profileId: String = "",
    val profiles: List<WeightProfile> = emptyList(),
    val roleId: String? = null,
    val roleName: String? = null,
    val roleIcon: String? = null,
    /** 当前画像的词条权重（已按权重降序），用于展开口径。 */
    val weightRows: List<Pair<String, Double>> = emptyList(),
    /** 当前画像的数据来源（角色专属时有值）。 */
    val profileSource: String? = null,
    val remoteBusy: Boolean = false,
)

class EchoToolViewModel : ViewModel() {

    private val store = Graph.weights
    private var table: WeightTable = WeightTable(emptyMap(), emptyList())

    var ui by mutableStateOf(EchoUi())
        private set

    init {
        reloadTable()
    }

    private fun reloadTable() {
        table = store.load()
        recompute()
    }

    /** 角色专属画像排在通用画像前面；角色未收录时只有通用画像。 */
    private fun availableProfiles(): List<WeightProfile> =
        (listOfNotNull(Graph.roleWeights.profileFor(ui.roleId)) + table.profiles)
            .distinctBy { it.id }

    private fun currentProfile(): WeightProfile? {
        val profiles = availableProfiles()
        return profiles.firstOrNull { it.id == ui.profileId } ?: profiles.firstOrNull()
    }

    fun selectProfile(id: String) {
        ui = ui.copy(profileId = id)
        recompute()
    }

    /** 从角色详情导入该共鸣者佩戴的声骸（需登录）。 */
    fun importFrom(charId: String) {
        val state = Graph.auth.state.value as? AuthState.LoggedIn ?: run {
            ui = ui.copy(error = "未登录，无法导入")
            return
        }
        viewModelScope.launch {
            ui = ui.copy(loading = true, error = null)
            try {
                val detail = Graph.auth.withBat { bat ->
                    Graph.kuro.roleDetail(state.session.token, state.current, bat, charId)
                }
                val imported = detail.echoes.filterNotNull().map { EchoScorer.fromSlot(it) }
                if (imported.isEmpty()) {
                    ui = ui.copy(loading = false, message = "该共鸣者没有可解析的声骸")
                } else {
                    // 未内置或缓存过期的角色，导入时直接从 XWUID 资源库拉 calc.json。
                    var remoteNote = ""
                    if (Graph.roleWeights.needsRemote(charId)) {
                        val ok = Graph.roleWeights.ensureRemote(charId, Graph.roleWeightApi)
                        remoteNote = when {
                            ok && Graph.roleWeights.templateFor(charId)?.origin == "remote" ->
                                " · 已同步上游权重"
                            !ok && Graph.roleWeights.templateFor(charId) == null ->
                                "（专属权重拉取失败，使用通用画像）"
                            !ok -> " · 上游更新失败，使用缓存权重"
                            else -> ""
                        }
                    }
                    val roleProfile = Graph.roleWeights.profileFor(charId)
                    val switched = ui.roleId != null && ui.roleId != charId
                    // 已有角色数据时整组替换，避免把两个角色的声骸混在同一套权重下评分。
                    val nextEchoes = if (ui.roleId != null) imported else ui.echoes + imported
                    val prefix = if (switched) "已切换到「${detail.name}」 · " else ""
                    ui = ui.copy(
                        loading = false,
                        echoes = nextEchoes,
                        message = prefix + if (roleProfile != null) {
                            "已导入 ${imported.size} 枚 · 使用「${roleProfile.name}」权重"
                        } else {
                            "已导入 ${imported.size} 枚（该角色暂无专属权重，使用通用画像）"
                        } + remoteNote,
                        roleId = charId,
                        roleName = detail.name,
                        roleIcon = detail.icon,
                        profileId = roleProfile?.id ?: ui.profileId,
                    )
                    recompute()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: KuroException) {
                if (e.tokenExpired) Graph.auth.logout() else ui = ui.copy(loading = false, error = e.message)
            } catch (e: Exception) {
                ui = ui.copy(loading = false, error = e.message ?: "导入失败")
            }
        }
    }

    fun addEcho(echo: Echo) {
        ui = ui.copy(echoes = ui.echoes + echo, message = null)
        recompute()
    }

    fun removeAt(index: Int) {
        if (index !in ui.echoes.indices) return
        ui = ui.copy(echoes = ui.echoes.toMutableList().also { it.removeAt(index) })
        recompute()
    }

    fun clearAll() {
        ui = ui.copy(
            echoes = emptyList(),
            scored = emptyList(),
            combos = emptyList(),
            roleId = null,
            roleName = null,
            roleIcon = null,
        )
        recompute()
    }

    /** 手动从上游刷新当前角色权重（内置角色也会覆盖为远程版本）。 */
    fun refreshRoleWeights() {
        val roleId = ui.roleId ?: return
        if (ui.remoteBusy) return
        viewModelScope.launch {
            ui = ui.copy(remoteBusy = true, message = null)
            val ok = Graph.roleWeights.ensureRemote(roleId, Graph.roleWeightApi, force = true)
            ui = ui.copy(
                remoteBusy = false,
                message = if (ok) "已从上游更新「${ui.roleName ?: roleId}」权重" else "上游权重更新失败，继续使用当前权重",
            )
            recompute()
        }
    }

    fun setPerRoll(stat: SubStat, value: Double?) {
        store.setPerRoll(stat, value)
        reloadTable()
    }

    fun setProfileWeights(profileId: String, weights: Map<SubStat, Double>) {
        store.setProfileWeights(profileId, weights)
        reloadTable()
    }

    fun resetOverrides() {
        store.resetAll()
        reloadTable()
    }

    private fun recompute() {
        val profiles = availableProfiles()
        val profile = currentProfile()
        if (profile == null) {
            ui = ui.copy(profiles = profiles, scored = emptyList(), combos = emptyList())
            return
        }
        val scored = ui.echoes.map { EchoScorer.score(it, profile, table) }.sortedByDescending { it.total }
        val combos = EchoOptimizer.bestCombos(scored)
        val weightRows = profile.weights.entries
            .filter { it.value > 0 }
            .sortedByDescending { it.value }
            .map { (stat, weight) -> (table.meta(stat)?.cnName ?: stat.key) to weight }
        ui = ui.copy(
            profiles = profiles,
            profileId = profile.id,
            scored = scored,
            combos = combos,
            weightRows = weightRows,
            profileSource = profile.source,
        )
    }
}
