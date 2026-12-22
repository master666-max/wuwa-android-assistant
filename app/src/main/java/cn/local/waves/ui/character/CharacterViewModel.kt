package cn.local.waves.ui.character

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cn.local.waves.core.Graph
import cn.local.waves.data.AuthState
import cn.local.waves.data.KuroException
import cn.local.waves.data.Role
import cn.local.waves.data.RoleDetail
import cn.local.waves.data.RoleSummary
import cn.local.waves.data.WeaponBrief
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger

data class CharacterListUi(
    val loading: Boolean = false,
    val error: String? = null,
    val roles: List<RoleSummary> = emptyList(),
    val weapons: Map<String, WeaponBrief> = emptyMap(),
    val weaponStatus: String? = null,
)

class CharacterListViewModel : ViewModel() {
    var ui by mutableStateOf(CharacterListUi())
        private set

    private var job: Job? = null

    fun load() {
        val state = Graph.auth.state.value as? AuthState.LoggedIn ?: return
        val roleId = state.current.roleId
        job?.cancel()
        job = viewModelScope.launch {
            ui = ui.copy(loading = true, error = null)
            val cached = withContext(Dispatchers.IO) { Graph.roleWeapons.load(roleId) }
            ui = ui.copy(weapons = cached)
            try {
                val roles = Graph.auth.withBat { bat ->
                    Graph.kuro.roleSummaries(state.session.token, state.current, bat)
                }
                if (!isCurrentRole(roleId)) return@launch
                ui = ui.copy(loading = false, error = null, roles = roles)
                syncWeapons(roleId, roles, state.session.token, state.current)
            } catch (e: CancellationException) {
                throw e
            } catch (e: KuroException) {
                if (e.tokenExpired) Graph.auth.logout() else ui = ui.copy(loading = false, error = e.message)
            } catch (e: Exception) {
                ui = ui.copy(loading = false, error = e.message ?: "加载失败")
            }
        }
    }

    /** 列表接口不带武器，按角色补拉详情并落缓存；只拉缺失或过期的条目（并发 2，间隔 200ms）。 */
    private suspend fun syncWeapons(roleId: String, roles: List<RoleSummary>, token: String, role: Role) {
        val cutoff = System.currentTimeMillis() - WEAPON_MAX_AGE_MS
        val targets = roles.filter { r -> (ui.weapons[r.roleId]?.at ?: 0L) < cutoff }
        if (targets.isEmpty()) {
            ui = ui.copy(weaponStatus = null)
            return
        }
        val total = targets.size
        val done = AtomicInteger(0)
        val synced = AtomicInteger(0)
        val halt = AtomicBoolean(false)
        ui = ui.copy(weaponStatus = "武器信息同步中 0/$total")
        coroutineScope {
            val gate = Semaphore(2)
            targets.forEach { target ->
                launch {
                    gate.withPermit {
                        if (halt.get()) return@withPermit
                        try {
                            val detail = Graph.auth.withBat { bat ->
                                Graph.kuro.roleDetail(token, role, bat, target.roleId)
                            }
                            val w = detail.weapon
                            if (w != null && w.name.isNotBlank() && w.resonLevel > 0) {
                                val brief = WeaponBrief(
                                    charId = target.roleId,
                                    name = w.name,
                                    reson = w.resonLevel,
                                    at = System.currentTimeMillis(),
                                )
                                withContext(Dispatchers.IO) { Graph.roleWeapons.put(roleId, brief) }
                                ui = ui.copy(weapons = ui.weapons + (target.roleId to brief))
                                synced.incrementAndGet()
                            }
                        } catch (e: CancellationException) {
                            throw e
                        } catch (e: KuroException) {
                            if (e.tokenExpired) {
                                Graph.auth.logout()
                                halt.set(true)
                            } else if (e.code == 270) {
                                // 270 是风控冷却，继续请求只会更糟，停掉本轮。
                                halt.set(true)
                            }
                        } catch (e: Exception) {
                            // 单个角色失败不影响其余角色，下次进入页面再补。
                        }
                        ui = ui.copy(weaponStatus = "武器信息同步中 ${done.incrementAndGet()}/$total")
                        delay(200)
                    }
                }
            }
        }
        val missing = total - synced.get()
        ui = ui.copy(
            weaponStatus = if (missing > 0) "有 $missing 个角色的武器信息未同步，重新进入页面会再试" else null,
        )
    }

    private fun isCurrentRole(roleId: String): Boolean =
        (Graph.auth.state.value as? AuthState.LoggedIn)?.current?.roleId == roleId

    private companion object {
        const val WEAPON_MAX_AGE_MS = 24 * 60 * 60 * 1000L
    }
}

data class CharacterDetailUi(
    val loading: Boolean = false,
    val error: String? = null,
    val detail: RoleDetail? = null,
)

class CharacterDetailViewModel : ViewModel() {
    var ui by mutableStateOf(CharacterDetailUi())
        private set

    private var job: Job? = null

    fun load(charId: String) {
        val state = Graph.auth.state.value as? AuthState.LoggedIn ?: return
        val roleId = state.current.roleId
        job?.cancel()
        job = viewModelScope.launch {
            ui = CharacterDetailUi(loading = true)
            try {
                val detail = Graph.auth.withBat { bat ->
                    Graph.kuro.roleDetail(state.session.token, state.current, bat, charId)
                }
                if (!isCurrentRole(roleId)) return@launch
                // 详情拿到的是最新武器，顺手刷新图墙的武器摘要。
                detail.weapon?.takeIf { it.name.isNotBlank() && it.resonLevel > 0 }?.let { w ->
                    val brief = WeaponBrief(charId, w.name, w.resonLevel, System.currentTimeMillis())
                    withContext(Dispatchers.IO) { Graph.roleWeapons.put(roleId, brief) }
                }
                ui = CharacterDetailUi(detail = detail)
            } catch (e: CancellationException) {
                throw e
            } catch (e: KuroException) {
                if (e.tokenExpired) Graph.auth.logout() else ui = CharacterDetailUi(error = e.message)
            } catch (e: Exception) {
                ui = CharacterDetailUi(error = e.message ?: "加载失败")
            }
        }
    }

    private fun isCurrentRole(roleId: String): Boolean =
        (Graph.auth.state.value as? AuthState.LoggedIn)?.current?.roleId == roleId
}
