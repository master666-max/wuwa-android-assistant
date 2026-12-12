package cn.local.waves.ui.character

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cn.local.waves.core.Graph
import cn.local.waves.data.AuthState
import cn.local.waves.data.KuroException
import cn.local.waves.data.RoleDetail
import cn.local.waves.data.RoleSummary
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

data class CharacterListUi(
    val loading: Boolean = false,
    val error: String? = null,
    val roles: List<RoleSummary> = emptyList(),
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
            try {
                val roles = Graph.auth.withBat { bat ->
                    Graph.kuro.roleSummaries(state.session.token, state.current, bat)
                }
                if (!isCurrentRole(roleId)) return@launch
                ui = CharacterListUi(roles = roles)
            } catch (e: CancellationException) {
                throw e
            } catch (e: KuroException) {
                if (e.tokenExpired) Graph.auth.logout() else ui = ui.copy(loading = false, error = e.message)
            } catch (e: Exception) {
                ui = ui.copy(loading = false, error = e.message ?: "加载失败")
            }
        }
    }

    private fun isCurrentRole(roleId: String): Boolean =
        (Graph.auth.state.value as? AuthState.LoggedIn)?.current?.roleId == roleId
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
