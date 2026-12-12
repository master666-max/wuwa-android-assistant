package cn.local.waves.ui.tools

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import cn.local.waves.core.Graph
import cn.local.waves.data.AuthState
import cn.local.waves.data.CostItem
import cn.local.waves.data.CultivateStatusView
import cn.local.waves.data.KuroException
import cn.local.waves.data.RoleCostView
import cn.local.waves.ui.common.ErrorBanner
import cn.local.waves.ui.common.PanelCard
import cn.local.waves.ui.common.RefreshAction
import cn.local.waves.ui.common.SkeletonList
import cn.local.waves.ui.common.StatRow
import cn.local.waves.ui.common.WavesBackdrop
import cn.local.waves.ui.common.WavesButton
import cn.local.waves.ui.common.WavesTopBar
import cn.local.waves.ui.theme.TextDim
import cn.local.waves.ui.theme.TextMain
import cn.local.waves.ui.theme.TextSub
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

data class CalculatorUi(
    val loading: Boolean = false,
    val computing: Boolean = false,
    val error: String? = null,
    val roles: List<CultivateStatusView> = emptyList(),
    val costs: List<RoleCostView> = emptyList(),
)

class CalculatorViewModel : ViewModel() {
    var ui by mutableStateOf(CalculatorUi())
        private set

    fun load() {
        val state = Graph.auth.state.value as? AuthState.LoggedIn ?: return
        viewModelScope.launch {
            ui = ui.copy(loading = true, error = null)
            try {
                val ids = Graph.auth.withBat { bat ->
                    Graph.kuro.ownedRoles(state.session.token, state.current, bat).map { it.roleId }
                }.ifEmpty {
                    Graph.kuro.onlineRoles(state.session.token).map { it.roleId }
                }
                val roles = if (ids.isEmpty()) {
                    emptyList()
                } else {
                    Graph.auth.withBat { bat ->
                        Graph.kuro.cultivateStatus(state.session.token, state.current, bat, ids)
                    }
                }
                ui = ui.copy(loading = false, roles = roles)
            } catch (e: CancellationException) {
                throw e
            } catch (e: KuroException) {
                if (e.tokenExpired) Graph.auth.logout() else ui = ui.copy(loading = false, error = e.message)
            } catch (e: Exception) {
                ui = ui.copy(loading = false, error = e.message ?: "加载失败")
            }
        }
    }

    fun compute() {
        val state = Graph.auth.state.value as? AuthState.LoggedIn ?: return
        if (ui.roles.isEmpty()) return
        viewModelScope.launch {
            ui = ui.copy(computing = true, error = null)
            try {
                val content = JSONArray()
                ui.roles.forEach { role ->
                    content.put(
                        JSONObject()
                            .put("roleId", role.roleId)
                            .put("roleLevel", role.level)
                            .put("roleBreakLevel", role.breakLevel),
                    )
                }
                val costs = Graph.auth.withBat { bat ->
                    Graph.kuro.batchRoleCost(state.session.token, state.current, bat, content)
                }
                ui = ui.copy(computing = false, costs = costs)
            } catch (e: CancellationException) {
                throw e
            } catch (e: KuroException) {
                ui = ui.copy(
                    computing = false,
                    error = "成本接口结构未实测：${e.message}。请到诊断页导出 batchRoleCost 响应。",
                )
            } catch (e: Exception) {
                ui = ui.copy(computing = false, error = e.message ?: "计算失败")
            }
        }
    }
}

@Composable
fun CalculatorScreen(onBack: () -> Unit, vm: CalculatorViewModel = viewModel()) {
    LaunchedEffect(Unit) { vm.load() }
    val ui = vm.ui

    WavesBackdrop {
        Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
            WavesTopBar(
                title = "培养计算",
                en = "CULTIVATION · ${ui.roles.size}",
                onBack = onBack,
                actions = { RefreshAction(busy = ui.loading, onRefresh = { vm.load() }) },
            )

            ui.error?.let {
                ErrorBanner(it, { vm.load() })
            }

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(top = 8.dp, bottom = 28.dp),
            ) {
                if (ui.loading && ui.roles.isEmpty()) {
                    item { SkeletonList(rows = 4) }
                } else {
                    ui.roles.forEach { role ->
                        item {
                            PanelCard(
                                title = role.name,
                                en = "LV.${role.level}",
                                trailing = { cn.local.waves.ui.common.Tag("已持有", color = cn.local.waves.ui.theme.Cyan) },
                            ) {
                                role.skills.forEach { StatRow(it.name, it.value) }
                                if (role.skillBreaks.isNotEmpty()) {
                                    Text("突破节点：${role.skillBreaks.joinToString("、")}", color = TextDim, fontSize = 11.sp)
                                }
                            }
                        }
                    }
                }

                if (ui.roles.isNotEmpty()) {
                    item {
                        WavesButton(
                            text = if (ui.computing) "计算中…" else "计算培养成本",
                            onClick = { vm.compute() },
                            enabled = !ui.computing,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }

                ui.costs.forEach { cost ->
                    item {
                        PanelCard(title = "角色 ${cost.roleId} 材料需求", en = "MATERIALS") {
                            CostBlock("全部需求", cost.all)
                            CostBlock("缺口", cost.missing)
                            CostBlock("需合成", cost.synthetic)
                            if (cost.strategies.isNotEmpty()) {
                                Text(
                                    "攻略：${cost.strategies.joinToString("、") { it.second }}",
                                    color = TextSub,
                                    fontSize = 11.sp,
                                )
                            }
                        }
                    }
                }

                if (ui.roles.isEmpty() && !ui.loading) {
                    item {
                        PanelCard { Text("没有可计算的角色数据", color = TextSub) }
                    }
                }
            }
        }
    }
}

@Composable
private fun CostBlock(title: String, items: List<CostItem>) {
    if (items.isEmpty()) return
    Column(Modifier.padding(vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(title, color = TextMain, style = MaterialTheme.typography.titleSmall)
        items.take(12).forEach { StatRow(it.name, "${it.num}") }
    }
}