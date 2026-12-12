package cn.local.waves.ui.home

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cn.local.waves.core.Graph
import cn.local.waves.data.ActivityView
import cn.local.waves.data.AuthState
import cn.local.waves.data.BaseInfo
import cn.local.waves.data.CalabashView
import cn.local.waves.data.DailyInfo
import cn.local.waves.data.ExploreView
import cn.local.waves.data.KuroException
import cn.local.waves.data.SignInitInfo
import cn.local.waves.worker.Workers
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

data class HomeUi(
    val loading: Boolean = false,
    val error: String? = null,
    val daily: DailyInfo? = null,
    val base: BaseInfo? = null,
    val sign: SignInitInfo? = null,
    val explore: ExploreView? = null,
    val calabash: CalabashView? = null,
    val activities: ActivityView? = null,
    val updatedAt: Long = 0L,
)

class HomeViewModel : ViewModel() {
    var ui by mutableStateOf(HomeUi())
        private set

    var signing by mutableStateOf(false)
        private set
    var actionMessage by mutableStateOf<String?>(null)
        private set
    var actionError by mutableStateOf(false)
        private set

    private var loadJob: Job? = null

    fun signIn() {
        val state = Graph.auth.state.value as? AuthState.LoggedIn ?: return
        val roleId = state.current.roleId
        viewModelScope.launch {
            signing = true
            actionMessage = null
            try {
                val month = "%02d".format(java.time.LocalDate.now(java.time.ZoneId.of("Asia/Shanghai")).monthValue)
                Graph.auth.withBat { bat ->
                    Graph.kuro.signIn(state.session.token, state.current, bat, month)
                }
                if (isCurrentRole(roleId)) {
                    actionError = false
                    actionMessage = "签到成功"
                }
                signing = false
                if (isCurrentRole(roleId)) load()
            } catch (e: CancellationException) {
                throw e
            } catch (e: KuroException) {
                if (e.tokenExpired) {
                    Graph.auth.logout()
                } else {
                    actionError = true
                    actionMessage = e.message
                }
                signing = false
            } catch (e: Exception) {
                actionError = true
                actionMessage = e.message ?: "签到失败"
                signing = false
            }
        }
    }

    fun load(force: Boolean = false) {
        val state = Graph.auth.state.value as? AuthState.LoggedIn ?: return
        val roleId = state.current.roleId
        loadJob?.cancel()
        if (force) Graph.cache.invalidateUid(roleId)
        loadJob = viewModelScope.launch {
            ui = ui.copy(loading = true, error = null)
            try {
                val daily = Graph.auth.withBat { bat ->
                    Graph.kuro.widget(state.session.token, state.current, bat)
                }.let(::liveEnergy)
                if (!isCurrentRole(roleId)) return@launch
                val base = runCatching {
                    Graph.auth.withBat { bat ->
                        Graph.kuro.baseInfo(state.session.token, state.current, bat)
                    }
                }.getOrNull()
                val sign = runCatching {
                    Graph.auth.withBat { bat ->
                        Graph.kuro.signInit(state.session.token, state.current, bat)
                    }
                }.getOrNull()
                val explore = runCatching {
                    Graph.auth.withBat { bat ->
                        Graph.kuro.explore(state.session.token, state.current, bat)
                    }
                }.getOrNull()
                val calabash = runCatching {
                    Graph.auth.withBat { bat ->
                        Graph.kuro.calabash(state.session.token, state.current, bat)
                    }
                }.getOrNull()
                val activities = runCatching {
                    Graph.auth.withBat { bat ->
                        Graph.kuro.activities(state.session.token, state.current, bat)
                    }
                }.getOrNull()
                if (!isCurrentRole(roleId)) return@launch
                // 体力提醒按「预计回满 - 提前分钟」重新排期；开关关闭时这里只会取消。
                runCatching {
                    val settings = Graph.settings.settings.first()
                    Workers.scheduleEnergy(Graph.appContext, settings, daily.energyFullAt * 1000)
                }
                ui = HomeUi(
                    loading = false,
                    daily = daily,
                    base = base,
                    sign = sign,
                    explore = explore,
                    calabash = calabash,
                    activities = activities,
                    updatedAt = System.currentTimeMillis(),
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: KuroException) {
                if (e.tokenExpired) {
                    Graph.auth.logout()
                } else {
                    ui = ui.copy(loading = false, error = e.message)
                }
            } catch (e: Exception) {
                ui = ui.copy(loading = false, error = e.message ?: "加载失败")
            }
        }
    }

    private fun isCurrentRole(roleId: String): Boolean =
        (Graph.auth.state.value as? AuthState.LoggedIn)?.current?.roleId == roleId
}

/** widget 返回的是快照；用回满时刻反推快照时间，把之后自然恢复的波片补上。 */
private fun liveEnergy(daily: DailyInfo): DailyInfo {
    val step = 6 * 60 * 1000L
    if (daily.energyTotal <= 0 || daily.energyFullAt <= 0) return daily
    val snapAt = daily.energyFullAt * 1000 - (daily.energyTotal - daily.energyCur) * step
    val now = System.currentTimeMillis()
    val dt = now - snapAt
    if (dt <= 0) return daily
    val cur = minOf(daily.energyTotal, daily.energyCur + (dt / step).toInt())
    return daily.copy(
        energyCur = cur,
        energyFullAt = (now + (daily.energyTotal - cur) * step) / 1000,
    )
}
