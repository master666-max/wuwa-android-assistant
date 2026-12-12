package cn.local.waves.ui.challenge

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cn.local.waves.core.Graph
import cn.local.waves.data.AuthState
import cn.local.waves.data.HologramData
import cn.local.waves.data.KuroException
import cn.local.waves.data.MatrixData
import cn.local.waves.data.SlashData
import cn.local.waves.data.TowerData
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

enum class ChallengeMode(val label: String) {
    TOWER("深塔"),
    SLASH("海墟"),
    MATRIX("矩阵"),
    HOLOGRAM("全息"),
}

data class ChallengeUi(
    val loading: Boolean = false,
    val error: String? = null,
    val tower: TowerData? = null,
    val slash: SlashData? = null,
    val matrix: MatrixData? = null,
    val hologram: HologramData? = null,
    val updatedAt: Long = 0L,
)

class ChallengeViewModel : ViewModel() {
    var ui by mutableStateOf(ChallengeUi())
        private set

    private var job: Job? = null

    fun load(mode: ChallengeMode, force: Boolean = false) {
        val state = Graph.auth.state.value as? AuthState.LoggedIn ?: return
        val roleId = state.current.roleId
        job?.cancel()
        if (force) Graph.cache.invalidateUid(roleId)
        ui = ui.copy(loading = true, error = null)
        job = viewModelScope.launch {
            try {
                when (mode) {
                    ChallengeMode.TOWER -> {
                        val data = Graph.auth.withBat { bat ->
                            Graph.kuro.tower(state.session.token, state.current, bat)
                        }
                        if (isCurrent(roleId)) ui = ui.copy(loading = false, tower = data, updatedAt = System.currentTimeMillis())
                    }

                    ChallengeMode.SLASH -> {
                        val data = Graph.auth.withBat { bat ->
                            Graph.kuro.slash(state.session.token, state.current, bat)
                        }
                        if (isCurrent(roleId)) ui = ui.copy(loading = false, slash = data, updatedAt = System.currentTimeMillis())
                    }

                    ChallengeMode.MATRIX -> {
                        val data = Graph.auth.withBat { bat ->
                            Graph.kuro.matrix(state.session.token, state.current, bat)
                        }
                        if (isCurrent(roleId)) ui = ui.copy(loading = false, matrix = data, updatedAt = System.currentTimeMillis())
                    }

                    ChallengeMode.HOLOGRAM -> {
                        val data = Graph.auth.withBat { bat ->
                            Graph.kuro.hologram(state.session.token, state.current, bat)
                        }
                        if (isCurrent(roleId)) ui = ui.copy(loading = false, hologram = data, updatedAt = System.currentTimeMillis())
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: KuroException) {
                if (e.tokenExpired) {
                    Graph.auth.logout()
                } else if (isCurrent(roleId)) {
                    ui = ui.copy(loading = false, error = e.message)
                }
            } catch (e: Exception) {
                if (isCurrent(roleId)) ui = ui.copy(loading = false, error = e.message ?: "加载失败")
            }
        }
    }

    private fun isCurrent(roleId: String): Boolean =
        (Graph.auth.state.value as? AuthState.LoggedIn)?.current?.roleId == roleId
}
