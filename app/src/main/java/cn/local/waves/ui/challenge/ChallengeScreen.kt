package cn.local.waves.ui.challenge

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import cn.local.waves.data.HologramData
import cn.local.waves.data.MatrixData
import cn.local.waves.data.SlashData
import cn.local.waves.data.TowerData
import cn.local.waves.ui.common.ChoiceChip
import cn.local.waves.ui.common.DifficultySelector
import cn.local.waves.ui.common.EmptyPane
import cn.local.waves.ui.common.ErrorBanner
import cn.local.waves.ui.common.Metric
import cn.local.waves.ui.common.PanelCard
import cn.local.waves.ui.common.ProgressBar
import cn.local.waves.ui.common.RefreshAction
import cn.local.waves.ui.common.Refreshable
import cn.local.waves.ui.common.RoleIcons
import cn.local.waves.ui.common.SkeletonList
import cn.local.waves.ui.common.StatRow
import cn.local.waves.ui.common.StatTile
import cn.local.waves.ui.common.Tag
import cn.local.waves.ui.common.ThinBar
import cn.local.waves.ui.common.WavesBackdrop
import cn.local.waves.ui.common.WavesTopBar
import cn.local.waves.ui.common.formatDuration
import cn.local.waves.ui.common.remainingText
import cn.local.waves.ui.theme.Accent
import cn.local.waves.ui.theme.Gold
import cn.local.waves.ui.theme.TextDim
import cn.local.waves.ui.theme.TextMain
import cn.local.waves.ui.theme.TextSub

@Composable
fun ChallengeTab(vm: ChallengeViewModel = viewModel()) {
    var mode by rememberSaveable { mutableStateOf(ChallengeMode.TOWER) }
    LaunchedEffect(mode) { vm.load(mode) }
    val ui = vm.ui

    WavesBackdrop {
        Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
            WavesTopBar(
                title = "挑战",
                en = "CHALLENGES",
                actions = { RefreshAction(busy = ui.loading, onRefresh = { vm.load(mode, force = true) }) },
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(vertical = 8.dp),
            ) {
                ChallengeMode.entries.forEach { item ->
                    ChoiceChip(item.label, selected = mode == item, onClick = { mode = item })
                }
            }

            val hasData = when (mode) {
                ChallengeMode.TOWER -> ui.tower != null
                ChallengeMode.SLASH -> ui.slash != null
                ChallengeMode.MATRIX -> ui.matrix != null
                ChallengeMode.HOLOGRAM -> ui.hologram != null
            }

            Refreshable(
                refreshing = ui.loading && !hasData,
                onRefresh = { vm.load(mode, force = true) },
                modifier = Modifier.weight(1f).fillMaxWidth(),
            ) {
                when {
                    ui.loading && !hasData -> SkeletonList(rows = 3, modifier = Modifier.padding(top = 8.dp))

                    ui.error != null && !hasData -> ErrorBanner(ui.error!!, { vm.load(mode, force = true) })

                    else -> when (mode) {
                        ChallengeMode.TOWER -> TowerPane(ui.tower)
                        ChallengeMode.SLASH -> SlashPane(ui.slash)
                        ChallengeMode.MATRIX -> MatrixPane(ui.matrix)
                        ChallengeMode.HOLOGRAM -> HologramPane(ui.hologram)
                    }
                }
            }
        }
    }
}

@Composable
private fun InfoHeader(endAt: Long) {
    if (endAt > 0) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Tag("剩余 " + remainingText(endAt), color = Gold)
        }
    }
}

@Composable
private fun TowerPane(data: TowerData?) {
    if (data == null) return EmptyPane("暂无深塔数据")
    if (!data.unlocked) return EmptyPane("本期深塔未解锁或未参与")
    var diffIndex by rememberSaveable(data) { mutableIntStateOf(0) }
    val diff = data.difficulties.getOrNull(diffIndex)

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(bottom = 28.dp),
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                DifficultySelector(
                    data.difficulties.map { it.name },
                    diffIndex,
                    modifier = Modifier.weight(1f),
                ) { diffIndex = it }
                InfoHeader(data.endAt)
            }
        }
        if (diff == null) {
            item { EmptyPane("暂无深渊记录") }
        } else {
            diff.areas.forEach { area ->
                item {
                    PanelCard(
                        title = area.name,
                        en = "TOWER AREA",
                        trailing = { Tag("★ ${area.star} / ${area.maxStar}", color = Gold) },
                    ) {
                        if (area.floors.isEmpty()) {
                            Text("本期无楼层记录", color = TextSub)
                        } else {
                            area.floors.forEach { floor ->
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        "F${floor.floor}",
                                        color = TextDim,
                                        fontFamily = cn.local.waves.ui.theme.TechFont,
                                        fontSize = 12.sp,
                                        modifier = Modifier.size(width = 34.dp, height = 18.dp),
                                    )
                                    Text(
                                        "★".repeat(floor.star.coerceIn(0, 3)),
                                        color = if (floor.star > 0) Gold else TextDim,
                                        fontSize = 12.sp,
                                        modifier = Modifier.weight(1f),
                                    )
                                    RoleIcons(floor.roles)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SlashPane(data: SlashData?) {
    if (data == null) return EmptyPane("暂无海墟数据")
    if (!data.unlocked) return EmptyPane("本期海墟未解锁或未参与")
    var diffIndex by rememberSaveable(data) { mutableIntStateOf(0) }
    val diff = data.difficulties.getOrNull(diffIndex)

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(bottom = 28.dp),
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                DifficultySelector(
                    data.difficulties.map { it.name },
                    diffIndex,
                    modifier = Modifier.weight(1f),
                ) { diffIndex = it }
                InfoHeader(data.endAt)
            }
        }
        if (diff == null) {
            item { EmptyPane("本期未挑战") }
        } else {
            item {
                PanelCard(title = "总览", en = "OVERVIEW") {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Metric("${diff.allScore}", size = 28.sp, color = Gold)
                        Text(" / ${diff.maxScore}", color = TextDim, fontSize = 12.sp, modifier = Modifier.padding(bottom = 4.dp))
                    }
                    val ratio = if (diff.maxScore > 0) diff.allScore.toFloat() / diff.maxScore else 0f
                    ProgressBar(ratio, color = Gold)
                }
            }
            diff.challenges.forEach { challenge ->
                item {
                    PanelCard(
                        title = challenge.name,
                        en = "ZONE",
                        trailing = if (challenge.rank.isNotBlank()) {
                            { Tag(challenge.rank.uppercase(), color = Accent) }
                        } else null,
                    ) {
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text("分数 ", color = TextSub, fontSize = 12.sp, modifier = Modifier.padding(bottom = 3.dp))
                            Metric("${challenge.score}", size = 18.sp)
                        }
                        if (challenge.halves.isEmpty()) {
                            Text("无半场记录", color = TextSub)
                        } else {
                            challenge.halves.forEach { half ->
                                Column(Modifier.fillMaxWidth().padding(top = 6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            half.buffName.ifBlank { "半场" },
                                            color = TextMain,
                                            style = MaterialTheme.typography.titleSmall,
                                            modifier = Modifier.weight(1f),
                                        )
                                        Metric("${half.score}", size = 14.sp, color = Accent)
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        RoleIcons(half.roles)
                                        if (half.buffDesc.isNotBlank()) {
                                            Text(
                                                half.buffDesc,
                                                color = TextDim,
                                                fontSize = 10.sp,
                                                maxLines = 2,
                                                modifier = Modifier.padding(start = 8.dp),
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
}

@Composable
private fun MatrixPane(data: MatrixData?) {
    if (data == null) return EmptyPane("暂无矩阵数据")
    if (!data.unlocked) return EmptyPane("本期矩阵未解锁或未参与")
    var modeIndex by rememberSaveable(data) { mutableIntStateOf(0) }
    val mode = data.modes.getOrNull(modeIndex)

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(bottom = 28.dp),
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                DifficultySelector(
                    data.modes.map { modeName(it.modeId) },
                    modeIndex,
                    modifier = Modifier.weight(1f),
                ) { modeIndex = it }
                InfoHeader(data.endAt)
            }
        }
        if (mode == null) {
            item { EmptyPane("本期无矩阵模式") }
        } else {
            item {
                PanelCard(title = modeName(mode.modeId), en = "MATRIX") {
                    if (!mode.hasRecord) {
                        Text("本期无记录", color = TextSub)
                    } else {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            StatTile("总分", "${mode.score}", modifier = Modifier.weight(1f), en = "SCORE")
                            StatTile("排名", if (mode.rank > 0) "#${mode.rank}" else "—", modifier = Modifier.weight(1f), en = "RANK", valueColor = Gold)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            StatTile("Boss", "${mode.passBoss}/${mode.bossCount}", modifier = Modifier.weight(1f), en = "BOSS")
                            StatTile("轮次", "${mode.round}", modifier = Modifier.weight(1f), en = "ROUND")
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("奖励", color = TextSub, fontSize = 12.sp, modifier = Modifier.weight(1f))
                            Text("${data.reward} / ${data.totalReward}", color = Gold, fontSize = 12.sp)
                        }
                        ThinBar(
                            data.reward.toFloat() / data.totalReward.coerceAtLeast(1),
                            color = Gold,
                            height = 4.dp,
                        )
                    }
                }
            }
            mode.teams.forEachIndexed { index, team ->
                val teamNo = mode.teams.take(index).count { it.round == team.round } + 1
                item {
                    PanelCard(
                        title = "第 ${team.round} 轮 · 队伍 $teamNo",
                        en = "ROUND ${team.round} · TEAM $teamNo",
                        trailing = { Metric("${team.score}", size = 14.sp, color = Accent) },
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Boss ${team.passBoss}/${team.bossCount}", color = TextSub, fontSize = 12.sp, modifier = Modifier.weight(1f))
                            RoleIcons(team.roles, iconSize = 30)
                        }
                        team.buffs.forEach { buff ->
                            Column(Modifier.padding(top = 4.dp)) {
                                Text(buff.name, color = Accent, style = MaterialTheme.typography.bodySmall)
                                if (buff.desc.isNotBlank()) {
                                    Text(buff.desc, color = TextDim, style = MaterialTheme.typography.bodySmall, maxLines = 2)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HologramPane(data: HologramData?) {
    if (data == null) return EmptyPane("暂无全息数据")
    if (!data.open) return EmptyPane("本期全息未开启")
    if (!data.unlocked) return EmptyPane("本期全息未解锁")

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(bottom = 28.dp),
    ) {
        if (data.areas.isEmpty()) {
            item { EmptyPane("暂无通关记录") }
        }
        data.areas.forEach { area ->
            item {
                PanelCard(title = area.name, en = "HOLOGRAM") {
                    if (area.challenges.isEmpty()) {
                        Text("暂无记录", color = TextSub)
                    } else {
                        area.challenges.forEach { c ->
                            Column(
                                Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 5.dp),
                                verticalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(c.bossName, color = TextMain, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                                    Tag("Lv.${c.bossLevel}", color = Accent)
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        "★".repeat(c.difficulty.coerceIn(0, 6)),
                                        color = Gold,
                                        fontSize = 11.sp,
                                    )
                                    Spacer(Modifier.size(8.dp))
                                    Text(
                                        formatDuration(c.passTimeMs),
                                        color = TextSub,
                                        fontFamily = cn.local.waves.ui.theme.TechFont,
                                        fontSize = 11.sp,
                                    )
                                }
                                if (c.roles.isNotEmpty()) {
                                    Text(
                                        c.roles.joinToString(" / ") { "${it.first} Lv.${it.second}" },
                                        color = TextDim,
                                        fontSize = 10.sp,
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

private fun modeName(modeId: Int): String = when (modeId) {
    0 -> "稳态协议"
    1 -> "奇点扩张"
    else -> "模式 $modeId"
}