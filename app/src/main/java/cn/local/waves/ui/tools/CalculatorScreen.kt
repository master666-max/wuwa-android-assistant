package cn.local.waves.ui.tools

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import cn.local.waves.core.Graph
import cn.local.waves.data.AuthState
import cn.local.waves.data.CALC_ALL_BREAKS
import cn.local.waves.data.CALC_ROLE_END_LEVEL
import cn.local.waves.data.CALC_SKILL_ORDER
import cn.local.waves.data.CALC_WEAPON_END_LEVEL
import cn.local.waves.data.CostItem
import cn.local.waves.data.CultivateStatusView
import cn.local.waves.data.KuroException
import cn.local.waves.data.RoleCostView
import cn.local.waves.data.buildRoleCostContent
import cn.local.waves.ui.common.ChoiceChip
import cn.local.waves.ui.common.EmptyState
import cn.local.waves.ui.common.ErrorBanner
import cn.local.waves.ui.common.GhostButton
import cn.local.waves.ui.common.Metric
import cn.local.waves.ui.common.PanelCard
import cn.local.waves.ui.common.RefreshAction
import cn.local.waves.ui.common.SkeletonList
import cn.local.waves.ui.common.Tag
import cn.local.waves.ui.common.WavesBackdrop
import cn.local.waves.ui.common.WavesButton
import cn.local.waves.ui.common.WavesSearchField
import cn.local.waves.ui.common.WavesTopBar
import cn.local.waves.ui.theme.Accent
import cn.local.waves.ui.theme.Danger
import cn.local.waves.ui.theme.Gold
import cn.local.waves.ui.theme.Rarity3
import cn.local.waves.ui.theme.Rarity4
import cn.local.waves.ui.theme.Stroke
import cn.local.waves.ui.theme.TechFont
import cn.local.waves.ui.theme.TextDim
import cn.local.waves.ui.theme.TextMain
import cn.local.waves.ui.theme.TextSub
import cn.local.waves.ui.theme.Tile
import coil3.compose.AsyncImage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.text.NumberFormat
import java.util.Locale

data class CalculatorUi(
    val loading: Boolean = false,
    val computing: Boolean = false,
    val error: String? = null,
    val message: String? = null,
    val statuses: List<CultivateStatusView> = emptyList(),
    val icons: Map<String, String> = emptyMap(),
    val selected: List<String> = emptyList(),
    val skillTargets: List<Int> = List(CALC_SKILL_ORDER.size) { 10 },
    val results: List<RoleCostView> = emptyList(),
    val computedNames: Map<String, String> = emptyMap(),
    val computed: Boolean = false,
)

class CalculatorViewModel : ViewModel() {
    var ui by mutableStateOf(CalculatorUi())
        private set

    fun load() {
        val state = Graph.auth.state.value as? AuthState.LoggedIn ?: return
        viewModelScope.launch {
            ui = ui.copy(loading = true, error = null, message = null)
            try {
                val owned = Graph.auth.withBat { bat ->
                    Graph.kuro.ownedRoles(state.session.token, state.current, bat)
                }
                val ids = owned.map { it.roleId }.filter { it.isNotBlank() }
                val statuses = if (ids.isEmpty()) {
                    emptyList()
                } else {
                    Graph.auth.withBat { bat ->
                        Graph.kuro.cultivateStatus(state.session.token, state.current, bat, ids)
                    }
                }
                val icons = runCatching {
                    Graph.kuro.onlineRoles(state.session.token).associate { it.roleId to it.icon }
                }.getOrDefault(emptyMap()).mapNotNull { (id, url) -> url?.let { id to it } }.toMap()
                ui = ui.copy(
                    loading = false,
                    statuses = statuses,
                    icons = icons,
                    selected = ui.selected.filter { id -> statuses.any { it.roleId == id } },
                    results = emptyList(),
                    computed = false,
                    error = if (statuses.isEmpty()) "没有可计算的已拥有角色" else null,
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: KuroException) {
                if (e.tokenExpired) Graph.auth.logout() else ui = ui.copy(loading = false, error = e.message)
            } catch (e: Exception) {
                ui = ui.copy(loading = false, error = e.message ?: "加载失败")
            }
        }
    }

    fun toggleRole(roleId: String) {
        val next = if (ui.selected.contains(roleId)) {
            ui.selected - roleId
        } else {
            if (ui.selected.size >= 2) {
                ui = ui.copy(message = "最多同时计算 2 名角色")
                return
            }
            ui.selected + roleId
        }
        ui = ui.copy(selected = next, results = emptyList(), computed = false, message = null)
    }

    fun setSkillTarget(index: Int, level: Int) {
        if (index !in ui.skillTargets.indices) return
        val next = ui.skillTargets.toMutableList()
        next[index] = level.coerceIn(1, 10)
        ui = ui.copy(skillTargets = next, results = emptyList(), computed = false)
    }

    fun setAllSkills(level: Int) {
        ui = ui.copy(
            skillTargets = List(CALC_SKILL_ORDER.size) { level.coerceIn(1, 10) },
            results = emptyList(),
            computed = false,
        )
    }

    fun compute() {
        val state = Graph.auth.state.value as? AuthState.LoggedIn ?: return
        val selected = ui.selected.mapNotNull { id -> ui.statuses.firstOrNull { it.roleId == id } }
        if (selected.isEmpty()) {
            ui = ui.copy(message = "先选择要计算的角色")
            return
        }
        viewModelScope.launch {
            ui = ui.copy(computing = true, error = null, message = null)
            try {
                val content = JSONArray()
                selected.forEach { status -> content.put(buildRoleCostContent(status, ui.skillTargets)) }
                // 官方计算器需要先刷新一次养成数据，失败不阻塞（沿用旧数据）。
                runCatching {
                    Graph.auth.withBat { bat ->
                        Graph.kuro.calculatorRefresh(state.session.token, state.current, bat)
                    }
                }
                val costs = Graph.auth.withBat { bat ->
                    Graph.kuro.batchRoleCost(state.session.token, state.current, bat, content, force = true)
                }
                ui = ui.copy(
                    computing = false,
                    results = costs,
                    computed = true,
                    computedNames = selected.associate { it.roleId to it.name },
                    message = "已计算 ${selected.size} 名角色",
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: KuroException) {
                if (e.tokenExpired) Graph.auth.logout() else ui = ui.copy(computing = false, error = e.message)
            } catch (e: Exception) {
                ui = ui.copy(computing = false, error = e.message ?: "计算失败")
            }
        }
    }

    }

@Composable
fun CalculatorScreen(onBack: () -> Unit, vm: CalculatorViewModel = viewModel()) {
    LaunchedEffect(Unit) { if (vm.ui.statuses.isEmpty()) vm.load() }
    val ui = vm.ui
    val selectedStatuses = ui.selected.mapNotNull { id -> ui.statuses.firstOrNull { it.roleId == id } }

    WavesBackdrop {
        Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
            WavesTopBar(
                title = "培养计算",
                en = "CULTIVATION",
                onBack = onBack,
                actions = { RefreshAction(busy = ui.loading, onRefresh = { vm.load() }) },
            )

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 32.dp),
            ) {
                item {
                    PanelCard(title = "口径", en = "HOW IT WORKS") {
                        Text(
                            "选 1–2 名已拥有角色，按当前等级/技能/武器算到目标：角色 Lv.90、技能目标等级、武器 Lv.90；" +
                                "突破节点按“全部节点 - 已完成”补算。数据来自库街区 calculator 接口。",
                            color = TextSub,
                            fontSize = 11.sp,
                        )
                    }
                }

                ui.error?.let { item { ErrorBanner(it, { vm.load() }) } }

                if (ui.loading && ui.statuses.isEmpty()) {
                    item { SkeletonList(rows = 4) }
                } else if (ui.statuses.isEmpty() && ui.error == null) {
                    item { EmptyState("没有可计算的已拥有角色", actionLabel = "重新加载", onAction = { vm.load() }) }
                } else {
                    item { RolePickerCard(ui, vm) }
                    item { TargetCard(ui, selectedStatuses, vm) }
                    item {
                        WavesButton(
                            text = if (ui.computing) "计算中…" else "计算培养成本（${ui.selected.size}）",
                            onClick = { vm.compute() },
                            enabled = ui.selected.isNotEmpty() && !ui.computing,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    ui.message?.let { msg ->
                        item { Text(msg, color = Accent, fontSize = 11.sp, modifier = Modifier.padding(start = 2.dp)) }
                    }
                }

                if (ui.computed) {
                    if (ui.results.isEmpty()) {
                        item { PanelCard { Text("接口没有返回材料清单", color = TextSub) } }
                    }
                    items(ui.results, key = { "cost-" + it.roleId }) { cost ->
                        CostCard(cost, ui.computedNames[cost.roleId] ?: "角色 ${cost.roleId}")
                    }
                }
            }
        }
    }
}

@Composable
private fun RolePickerCard(ui: CalculatorUi, vm: CalculatorViewModel) {
    var query by rememberSaveable { mutableStateOf("") }
    val filtered = remember(ui.statuses, query) {
        if (query.isBlank()) ui.statuses else ui.statuses.filter { it.name.contains(query.trim(), ignoreCase = true) }
    }

    PanelCard(title = "选择角色", en = "ROLES · ${ui.selected.size}/2") {
        WavesSearchField(value = query, onValueChange = { query = it }, placeholder = "搜索已拥有角色")
        filtered.chunked(3).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { status ->
                    RolePickTile(
                        status = status,
                        icon = ui.icons[status.roleId],
                        selected = ui.selected.contains(status.roleId),
                        onClick = { vm.toggleRole(status.roleId) },
                        modifier = Modifier.weight(1f),
                    )
                }
                repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
        if (filtered.isEmpty()) {
            Text("没有匹配「$query」的角色", color = TextDim, fontSize = 11.sp)
        }
        Text("最多同时计算 2 名角色", color = TextDim, fontSize = 9.sp)
    }
}

@Composable
private fun RolePickTile(
    status: CultivateStatusView,
    icon: String?,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = CutCornerShape(topEnd = 8.dp)
    Column(
        modifier
            .clip(shape)
            .background(if (selected) Accent.copy(alpha = 0.10f) else Tile)
            .border(1.dp, if (selected) Gold else Stroke, shape)
            .clickable(role = Role.Checkbox, onClick = onClick)
            .padding(6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Box(
            Modifier.size(34.dp).clip(CutCornerShape(topEnd = 6.dp)).background(Tile),
            contentAlignment = Alignment.Center,
        ) {
            if (icon != null) {
                AsyncImage(
                    model = icon,
                    contentDescription = status.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Text(status.name.take(1), color = Gold, fontSize = 13.sp)
            }
        }
        Text(
            status.name,
            color = if (selected) Gold else TextMain,
            fontSize = 10.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text("Lv.${status.level}", color = TextDim, fontSize = 8.sp, fontFamily = TechFont)
    }
}

@Composable
private fun TargetCard(ui: CalculatorUi, selected: List<CultivateStatusView>, vm: CalculatorViewModel) {
    PanelCard(title = "目标", en = "TARGETS") {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Tag("角色 Lv.${CALC_ROLE_END_LEVEL}", color = Gold)
            Tag("武器 Lv.${CALC_WEAPON_END_LEVEL}", color = Gold)
            Tag("技能上限 Lv.10", color = Gold)
        }

        if (selected.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                selected.forEach { status ->
                    val current = CALC_SKILL_ORDER.map { type -> status.skills.firstOrNull { it.type == type }?.level ?: 1 }
                    Text(
                        "${status.name}：Lv.${status.level} · 武器 Lv.${status.weaponLevel ?: "—"} · " +
                            "技能 ${current.joinToString("/")} · 突破 ${status.skillBreaks.size}/${CALC_ALL_BREAKS.size}",
                        color = TextDim,
                        fontSize = 10.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            ChoiceChip("全 10", ui.skillTargets.all { it == 10 }, { vm.setAllSkills(10) })
            ChoiceChip("全 6", ui.skillTargets.all { it == 6 }, { vm.setAllSkills(6) })
            ChoiceChip("全 1", ui.skillTargets.all { it == 1 }, { vm.setAllSkills(1) })
        }

        CALC_SKILL_ORDER.forEachIndexed { index, name ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(name, color = TextMain, fontSize = 12.sp, modifier = Modifier.weight(1f))
                StepButton("−", enabled = ui.skillTargets[index] > 1) { vm.setSkillTarget(index, ui.skillTargets[index] - 1) }
                Text(
                    "${ui.skillTargets[index]}",
                    color = Gold,
                    fontSize = 14.sp,
                    fontFamily = TechFont,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.width(34.dp),
                )
                StepButton("＋", enabled = ui.skillTargets[index] < 10) { vm.setSkillTarget(index, ui.skillTargets[index] + 1) }
            }
        }
    }
}

@Composable
private fun StepButton(label: String, enabled: Boolean, onClick: () -> Unit) {
    val shape = CutCornerShape(6.dp)
    Box(
        Modifier
            .size(28.dp)
            .clip(shape)
            .background(Tile)
            .border(1.dp, if (enabled) Stroke else Stroke.copy(alpha = 0.4f), shape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, color = if (enabled) Gold else TextDim, fontSize = 14.sp, fontFamily = TechFont)
    }
}

@Composable
private fun CostCard(cost: RoleCostView, name: String) {
    PanelCard(
        title = name,
        en = "CULTIVATION COST",
        trailing = { Tag("→ Lv.${CALC_ROLE_END_LEVEL}", color = Gold) },
    ) {
        MaterialSection("所需材料总览", "ALL", cost.all)
        MaterialSection("仍需材料（不考虑合成）", "MISSING", cost.missing)
        MaterialSection("背包可合成材料", "SYNTHESIZE", cost.synthetic)
        MaterialSection("角色升级缺口", "ROLE", cost.missingRole)
        MaterialSection("技能升级缺口", "SKILL", cost.missingSkill)
        MaterialSection("武器升级缺口", "WEAPON", cost.missingWeapon)
        if (cost.strategies.isNotEmpty()) {
            Text(
                "攻略：" + cost.strategies.joinToString("、") { it.second },
                color = TextSub,
                fontSize = 10.sp,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun MaterialSection(title: String, en: String, items: List<CostItem>) {
    if (items.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(title, color = TextMain, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            Text(en, color = TextDim, fontSize = 8.sp, letterSpacing = 1.sp)
        }
        items.chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { item ->
                    MaterialItem(item, Modifier.weight(1f))
                }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun MaterialItem(item: CostItem, modifier: Modifier = Modifier) {
    val shape = CutCornerShape(topEnd = 6.dp)
    val qualityColor = when (item.quality) {
        5 -> Gold
        4 -> Rarity4
        3 -> Rarity3
        2 -> TextSub
        else -> TextDim
    }
    Row(modifier.padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .size(34.dp)
                .clip(shape)
                .background(Tile)
                .border(1.dp, qualityColor.copy(alpha = 0.45f), shape),
            contentAlignment = Alignment.Center,
        ) {
            if (item.icon != null) {
                AsyncImage(
                    model = item.icon,
                    contentDescription = item.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Text(item.name.take(1), color = qualityColor, fontSize = 13.sp)
            }
        }
        Column(Modifier.padding(start = 8.dp)) {
            Text(item.name, color = TextMain, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Metric(
                NumberFormat.getIntegerInstance(Locale.CHINA).format(item.num),
                color = qualityColor,
                size = 13.sp,
            )
        }
    }
}