package cn.local.waves.ui.account

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cn.local.waves.core.Graph
import cn.local.waves.data.AuthState
import cn.local.waves.data.BaseInfo
import cn.local.waves.data.GenericView
import cn.local.waves.data.KuroException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

data class AccountUi(
    val loading: Boolean = false,
    val error: String? = null,
    val mine: GenericView? = null,
    val review: GenericView? = null,
    val base: BaseInfo? = null,
)

class AccountViewModel : ViewModel() {
    var ui by mutableStateOf(AccountUi())
        private set

    fun load() {
        val state = Graph.auth.state.value as? AuthState.LoggedIn ?: return
        viewModelScope.launch {
            ui = ui.copy(loading = true, error = null)
            try {
                val mine = runCatching { Graph.kuro.mine(state.session.token) }.getOrNull()
                val review = runCatching { Graph.kuro.dataReview(state.session.token) }.getOrNull()
                val base = runCatching {
                    Graph.auth.withBat { bat -> Graph.kuro.baseInfo(state.session.token, state.current, bat) }
                }.getOrNull()
                ui = AccountUi(mine = mine, review = review, base = base)
            } catch (e: CancellationException) {
                throw e
            } catch (e: KuroException) {
                if (e.tokenExpired) Graph.auth.logout() else ui = ui.copy(loading = false, error = e.message)
            } catch (e: Exception) {
                ui = ui.copy(loading = false, error = e.message ?: "加载失败")
            }
        }
    }
}
