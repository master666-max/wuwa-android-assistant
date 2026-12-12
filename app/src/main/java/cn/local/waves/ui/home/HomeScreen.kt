package cn.local.waves.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import cn.local.waves.data.Role
import cn.local.waves.ui.common.ErrorBanner
import cn.local.waves.ui.common.Metric
import cn.local.waves.ui.common.PanelCard
import cn.local.waves.ui.common.ProgressRing
import cn.local.waves.ui.common.RefreshAction
import cn.local.waves.ui.common.Refreshable
import cn.local.waves.ui.common.SkeletonList
import cn.local.waves.ui.common.StatRow
import cn.local.waves.ui.common.StatTile
import cn.local.waves.ui.common.Tag
import cn.local.waves.ui.common.ThinBar
import cn.local.waves.ui.common.WavesBackdrop
import cn.local.waves.ui.common.WavesButton
import cn.local.waves.ui.common.WavesTopBar
import cn.local.waves.ui.common.countdownText
import cn.local.waves.ui.common.remainingText
import cn.local.waves.ui.common.rememberNow
import cn.local.waves.ui.theme.Accent
import cn.local.waves.ui.theme.Danger
import cn.local.waves.ui.theme.Gold
import cn.local.waves.ui.theme.Success
import cn.local.waves.ui.theme.TextDim
import cn.local.waves.ui.theme.TextMain
import cn.local.waves.ui.theme.TextSub
import coil3.compose.AsyncImage

@Composable
fun HomeScreen(
    role: Role,
    vm: HomeViewModel = viewModel(),
) {
    LaunchedEffect(role.roleId) { vm.load() }
    val ui = vm.ui
    val now = rememberNow()

    Refreshable(
        refreshing = ui.loading && ui.daily != null,
        onRefresh = { vm.load(force = true) },
        modifier = Modifier.fillMaxSize(),
    ) {
        WavesBackdrop {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(top = 8.dp, bottom = 28.dp),
            ) {
                item {
                    WavesTopBar(
                        title = "终端",
                        en = "WAVELINK · TERMINAL",
                        actions = { RefreshAction(busy = ui.loading, onRefresh = { vm.load(force = true) }) },
                    )
                }

                if (ui.loading && ui.daily == null) {
                    item { SkeletonList(rows = 4) }
                }

                ui.error?.let { message ->
                    item { ErrorBanner(message, { vm.load(force = true) }) }
                }

                item { AccountHero(role, baseName = ui.base?.name, baseLevel = ui.base?.level, worldLevel = ui.base?.worldLevel, activeDays = ui.base?.activeDays, roleNum = ui.base?.roleNum, achievements = ui.base?.achievementCount) }

                ui.daily?.let { daily ->
                    item {
                        PanelCard(title = "结晶波片", en = "WAVEPLATE") {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                ProgressRing(
                                    progress = daily.energyCur.toFloat() / daily.energyTotal.coerceAtLeast(1),
                                    size = 96.dp,
                                    color = Accent,
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Metric("${daily.energyCur}", size = 24.sp)
                                        Text(
                                            "/ ${daily.energyTotal}",
                                            color = TextDim,
                                            fontSize = 10.sp,
                                        )
                                    }
                                }
                                Column(
                                    Modifier.weight(1f).padding(start = 16.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Tag("回满")
                                        Spacer(Modifier.size(8.dp))
                                        Text(
                                            if (daily.energyCur >= daily.energyTotal) "已回满" else countdownText(daily.energyFullAt, now),
                                            color = TextSub,
                                            style = MaterialTheme.typography.bodySmall,
                                        )
                                    }
                                    StatRow("结晶单质", "${daily.storeEnergyCur} / ${daily.storeEnergyTotal}")
                                    ThinBar(
                                        progress = daily.storeEnergyCur.toFloat() / daily.storeEnergyTotal.coerceAtLeast(1),
                                        color = Gold,
                                    )
                                }
                            }
                        }
                    }
                    item {
                        PanelCard(title = "今日活跃", en = "ACTIVITY") {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                ProgressRing(
                                    progress = daily.livenessCur.toFloat() / daily.livenessTotal.coerceAtLeast(1),
                                    size = 72.dp,
                                    strokeWidth = 6.dp,
                                    color = cn.local.waves.ui.theme.Cyan,
                                ) {
                                    Metric("${daily.livenessCur}", size = 18.sp)
                                }
                                Column(
                                    Modifier.weight(1f).padding(start = 16.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    StatRow("目标", "${daily.livenessTotal} 点")
                                    Text(
                                        if (daily.livenessCur >= daily.livenessTotal) "今日活跃已满" else "还差 ${daily.livenessTotal - daily.livenessCur} 点",
                                        color = TextSub,
                                        style = MaterialTheme.typography.bodySmall,
                                    )
                                }
                            }
                        }
                    }
                    item {
                        PanelCard(title = "挑战剩余", en = "CHALLENGE") {
                            val tower = daily.towerName
                            val slash = daily.slashName
                            if (tower == null && slash == null) {
                                Text("暂无进行中的挑战", color = TextSub)
                            } else {
                                if (tower != null) {
                                    ChallengeLine(tower, daily.towerCur, daily.towerTotal, daily.towerEndAt)
                                }
                                if (tower != null && slash != null) {
                                    Box(Modifier.fillMaxWidth().height(1.dp).background(cn.local.waves.ui.theme.Stroke))
                                }
                                if (slash != null) {
                                    ChallengeLine(slash, daily.slashCur, daily.slashTotal, daily.slashEndAt)
                                }
                            }
                        }
                    }
                }

                if (ui.sign != null || ui.daily != null) {
                    item {
                        PanelCard(title = "游戏签到", en = "SIGN-IN") {
                            val signed = ui.sign?.signed ?: ui.daily?.hasSignIn ?: false
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Tag(if (signed) "已签到" else "未签到", color = if (signed) Success else Gold)
                                        Spacer(Modifier.size(8.dp))
                                        ui.sign?.let {
                                            Text("本月已签 ${it.signedNum} 天", color = TextSub, fontSize = 12.sp)
                                        }
                                    }
                                    val serverTime = ui.sign?.serverTime?.takeIf { it.isNotBlank() }
                                    val detail = serverTime?.let { "服务器时间 $it" }
                                        ?: ui.daily?.signInText?.takeIf { it.isNotBlank() }
                                    if (detail != null) {
                                        Text(detail, color = TextDim, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                                if (!signed) {
                                    WavesButton(
                                        if (vm.signing) "签到中…" else "一键签到",
                                        onClick = { vm.signIn() },
                                        enabled = !vm.signing,
                                    )
                                }
                            }
                            vm.actionMessage?.let {
                                Text(it, color = if (vm.actionError) Danger else Success, fontSize = 12.sp)
                            }
                        }
                    }
                }

                ui.calabash?.let { calabash ->
                    item {
                        PanelCard(title = "数据坞", en = "DATA BANK") {
                            if (!calabash.unlocked) {
                                Text("未解锁", color = TextSub)
                            } else {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    StatTile("等级", "${calabash.level}", modifier = Modifier.weight(1f), en = "LEVEL")
                                    StatTile("声骸收集", "${calabash.unlockCount}/${calabash.maxCount}", modifier = Modifier.weight(1f), en = "ECHOES")
                                    StatTile("COST 上限", "${calabash.cost}", modifier = Modifier.weight(1f), en = "COST")
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    StatTile("基础吸收", calabash.baseCatch, modifier = Modifier.weight(1f), en = "BASE")
                                    StatTile("强化吸收", calabash.strengthenCatch, modifier = Modifier.weight(1f), en = "BOOST")
                                    StatTile("最高品质", "★${calabash.catchQuality}", modifier = Modifier.weight(1f), en = "QUALITY", valueColor = Gold)
                                }
                            }
                        }
                    }
                }

                ui.explore?.let { explore ->
                    item {
                        PanelCard(title = "探索度", en = "EXPLORATION") {
                            if (!explore.open || explore.countries.isEmpty()) {
                                Text("暂无探索数据", color = TextSub)
                            } else {
                                explore.countries.forEach { country ->
                                    val pct = country.progress.trimEnd('%').toFloatOrNull()
                                    Column(Modifier.padding(vertical = 3.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(country.name, color = TextMain, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                                            Metric(country.progress.removeSuffix("%"), unit = "%", size = 14.sp, color = Accent)
                                        }
                                        if (pct != null) ThinBar(pct / 100f, height = 4.dp)
                                        country.areas.take(3).forEach { area ->
                                            Row {
                                                Text(
                                                    area.name,
                                                    color = TextDim,
                                                    fontSize = 11.sp,
                                                    modifier = Modifier.weight(1f),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                                Text("${area.progress}%", color = TextSub, fontSize = 11.sp)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                ui.activities?.let { activities ->
                    if (activities.items.isNotEmpty()) {
                        item {
                            PanelCard(title = "活动进度", en = "EVENTS") {
                                activities.items.forEach { activity ->
                                    Column(Modifier.padding(vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(activity.title, color = TextMain, style = MaterialTheme.typography.titleSmall)
                                        activity.stats.take(4).forEach { StatRow(it.name, it.value) }
                                    }
                                }
                            }
                        }
                    }
                }

                if (ui.updatedAt > 0) {
                    item {
                        Text(
                            "更新于 " + java.text.SimpleDateFormat("HH:mm:ss", java.util.Locale.getDefault())
                                .format(java.util.Date(ui.updatedAt)),
                            color = TextDim,
                            fontSize = 10.sp,
                            modifier = Modifier.padding(start = 2.dp, top = 2.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AccountHero(
    role: Role,
    baseName: String?,
    baseLevel: Int?,
    worldLevel: Int?,
    activeDays: Int?,
    roleNum: Int?,
    achievements: Int?,
) {
    PanelCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            val shape = CutCornerShape(topEnd = 14.dp)
            Box(
                Modifier
                    .size(58.dp)
                    .clip(shape)
                    .background(cn.local.waves.ui.theme.Tile)
                    .border(1.dp, cn.local.waves.ui.theme.StrokeStrong, shape),
                contentAlignment = Alignment.Center,
            ) {
                if (role.iconUrl != null) {
                    AsyncImage(
                        model = role.iconUrl,
                        contentDescription = role.roleName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Text(role.roleName.take(1), color = Accent, style = MaterialTheme.typography.headlineSmall)
                }
            }
            Column(Modifier.weight(1f).padding(start = 14.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    baseName ?: role.roleName,
                    color = TextMain,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    "Lv.${baseLevel ?: role.level}" + (worldLevel?.let { " · 世界 $it" } ?: "") + " · UID ${role.roleId}",
                    color = TextSub,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Tag("在线", color = Success)
        }
        if (activeDays != null || roleNum != null || achievements != null) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatTile("活跃天数", "${activeDays ?: 0}", unit = "天", modifier = Modifier.weight(1f), en = "DAYS")
                StatTile("解锁角色", "${roleNum ?: 0}", modifier = Modifier.weight(1f), en = "ROLES")
                StatTile("成就", "${achievements ?: 0}", modifier = Modifier.weight(1f), en = "ACHIEVE")
            }
        }
    }
}

@Composable
private fun ChallengeLine(name: String, cur: Int, total: Int, endAt: Long) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(name, color = TextMain, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            ThinBar(cur.toFloat() / total.coerceAtLeast(1), height = 4.dp, color = Gold)
        }
        Column(horizontalAlignment = Alignment.End, modifier = Modifier.padding(start = 12.dp)) {
            Metric("$cur", unit = "/$total", size = 16.sp, color = Gold)
            if (endAt > 0) {
                Text("剩余 " + remainingText(endAt), color = TextDim, fontSize = 10.sp)
            }
        }
    }
}