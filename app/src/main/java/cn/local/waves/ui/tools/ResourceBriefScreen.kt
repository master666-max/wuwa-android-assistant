package cn.local.waves.ui.tools

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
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
import cn.local.waves.data.KuroException
import cn.local.waves.data.PeriodDetailView
import cn.local.waves.data.PeriodListView
import cn.local.waves.data.PeriodView
import cn.local.waves.ui.common.ChoiceChip
import cn.local.waves.ui.common.EmptyPane
import cn.local.waves.ui.common.ErrorBanner
import cn.local.waves.ui.common.Metric
import cn.local.waves.ui.common.PanelCard
import cn.local.waves.ui.common.RefreshAction
import cn.local.waves.ui.common.SkeletonList
import cn.local.waves.ui.common.StatRow
import cn.local.waves.ui.common.WavesBackdrop
import cn.local.waves.ui.common.WavesTopBar
import cn.local.waves.ui.theme.Gold
import cn.local.waves.ui.theme.TextDim
import cn.local.waves.ui.theme.TextSub
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

data class ResourceUi(
    val loading: Boolean = false,
    val error: String? = null,
    val kind: String = "week",
    val periods: PeriodListView? = null,
    val selected: Int? = null,
    val detail: PeriodDetailView? = null,
)

class ResourceViewModel : ViewModel() {
    var ui by mutableStateOf(ResourceUi())
        private set

    fun load(kind: String = ui.kind, period: Int? = ui.selected) {
        val state = Graph.auth.state.value as? AuthState.LoggedIn ?: return
        viewModelScope.launch {
            ui = ui.copy(loading = true, error = null, kind = kind)
            try {
                val periods = Graph.auth.withBat { bat ->
                    Graph.kuro.resourcePeriods(state.session.token, state.current, bat)
                }
                val list = when (kind) {
                    "week" -> periods.weeks
                    "month" -> periods.months
                    else -> periods.versions
                }
                val target = period ?: list.firstOrNull()?.index
                val detail = target?.let { index ->
                    Graph.auth.withBat { bat ->
                        Graph.kuro.resourceDetail(state.session.token, state.current, bat, kind, index)
                    }
                }
                ui = ui.copy(loading = false, periods = periods, selected = target, detail = detail)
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

@Composable
fun ResourceBriefScreen(onBack: () -> Unit, vm: ResourceViewModel = viewModel()) {
    LaunchedEffect(Unit) { vm.load() }
    val ui = vm.ui

    WavesBackdrop {
        Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
            WavesTopBar(
                title = "资源简报",
                en = "RESOURCE REPORT",
                onBack = onBack,
                actions = { RefreshAction(busy = ui.loading, onRefresh = { vm.load() }) },
            )

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(vertical = 8.dp)) {
                listOf("week" to "周报", "month" to "月报", "version" to "版本报").forEach { (key, label) ->
                    ChoiceChip(label, selected = ui.kind == key, onClick = { vm.load(kind = key) })
                }
            }

            when {
                ui.loading && ui.detail == null -> SkeletonList(rows = 4)

                ui.error != null -> ErrorBanner(ui.error!!, { vm.load() })

                ui.detail == null -> EmptyPane("暂无简报数据")

                else -> LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 28.dp),
                ) {
                    val detail = ui.detail!!
                    item {
                        PanelCard(title = "总量", en = "TOTAL") {
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                Column(Modifier.weight(1f)) {
                                    Text("星声", color = TextDim, fontSize = 10.sp)
                                    Metric("${detail.totalStar}", color = Gold, size = 24.sp)
                                }
                                Column(Modifier.weight(1f)) {
                                    Text("货币", color = TextDim, fontSize = 10.sp)
                                    Metric("${detail.totalCoin}", size = 24.sp)
                                }
                            }
                            if (detail.copyWriting.isNotBlank()) {
                                Text(detail.copyWriting, color = TextSub, fontSize = 12.sp)
                            }
                        }
                    }
                    if (detail.coin.isNotEmpty()) {
                        item {
                            PanelCard(title = "货币构成", en = "COIN") {
                                detail.coin.forEach { StatRow(it.name, it.value) }
                            }
                        }
                    }
                    if (detail.star.isNotEmpty()) {
                        item {
                            PanelCard(title = "星声构成", en = "ASTERITE") {
                                detail.star.forEach { StatRow(it.name, it.value) }
                            }
                        }
                    }
                    detail.items.forEach { (title, lines) ->
                        item {
                            PanelCard(title = title) {
                                if (lines.isEmpty()) {
                                    Text("无明细", color = TextSub)
                                } else {
                                    lines.forEach { StatRow(it.name, it.value) }
                                }
                            }
                        }
                    }
                    val options: List<PeriodView> = when (ui.kind) {
                        "week" -> ui.periods?.weeks.orEmpty()
                        "month" -> ui.periods?.months.orEmpty()
                        else -> ui.periods?.versions.orEmpty()
                    }
                    if (options.isNotEmpty()) {
                        item {
                            PanelCard(title = "切换期数", en = "PERIODS") {
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    options.take(12).forEach { period ->
                                        ChoiceChip(
                                            "${period.title}",
                                            selected = ui.selected == period.index,
                                            onClick = { vm.load(period = period.index) },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}