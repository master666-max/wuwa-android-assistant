package cn.local.waves.ui.gacha

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import cn.local.waves.data.GachaPool
import cn.local.waves.data.GachaRecord
import cn.local.waves.ui.common.ChoiceChip
import cn.local.waves.ui.common.Metric
import cn.local.waves.ui.common.PanelCard
import cn.local.waves.ui.common.StatRow
import cn.local.waves.ui.common.StatTile
import cn.local.waves.ui.common.WavesBackdrop
import cn.local.waves.ui.common.WavesButton
import cn.local.waves.ui.common.WavesTopBar
import cn.local.waves.ui.theme.Accent
import cn.local.waves.ui.theme.Danger
import cn.local.waves.ui.theme.Gold
import cn.local.waves.ui.theme.Rarity3
import cn.local.waves.ui.theme.Rarity4
import cn.local.waves.ui.theme.Stroke
import cn.local.waves.ui.theme.Success
import cn.local.waves.ui.theme.TechFont
import cn.local.waves.ui.theme.TextDim
import cn.local.waves.ui.theme.TextMain
import cn.local.waves.ui.theme.TextSub
import cn.local.waves.ui.theme.Tile
import kotlinx.coroutines.launch

@Composable
fun GachaTab(uid: String, vm: GachaViewModel = viewModel()) {
    LaunchedEffect(uid) { vm.reload(uid) }
    val ui = vm.ui
    var raw by rememberSaveable { mutableStateOf("") }
    var poolFilter by rememberSaveable { mutableIntStateOf(-1) }

    val filtered = if (poolFilter > 0) ui.records.filter { it.poolId == poolFilter } else ui.records

    val gachaContext = androidx.compose.ui.platform.LocalContext.current
    val capture = cn.local.waves.ui.common.rememberCapture()
    val shareScope = rememberCoroutineScope()
    val keyboard = LocalSoftwareKeyboardController.current

    WavesBackdrop {
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp).then(capture.modifier),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(top = 6.dp, bottom = 32.dp),
        ) {
            item {
                WavesTopBar(
                    title = "唤取",
                    en = "CONVENE RECORDS",
                    actions = {
                        if ((ui.stats?.total ?: 0) > 0) {
                            IconButton(onClick = {
                                shareScope.launch { capture.share(gachaContext, "gacha_$uid") }
                            }) {
                                Icon(Icons.Filled.Share, contentDescription = "分享", tint = Accent)
                            }
                        }
                    },
                )
            }

            item {
                PanelCard(title = "导入抽卡记录", en = "IMPORT") {
                    Text(
                        "从游戏「唤取记录」页复制链接，或直接粘贴 record_id（32 位）。record_id 即凭证，不需要登录态。",
                        color = TextSub,
                        fontSize = 12.sp,
                    )
                    OutlinedTextField(
                        value = raw,
                        onValueChange = { raw = it },
                        placeholder = { Text("抽卡链接 / record_id", color = TextDim, fontSize = 13.sp) },
                        minLines = 2,
                        shape = CutCornerShape(topEnd = 10.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Accent.copy(alpha = 0.6f),
                            unfocusedBorderColor = Stroke,
                            focusedContainerColor = Tile,
                            unfocusedContainerColor = Tile,
                            cursorColor = Accent,
                            focusedTextColor = TextMain,
                            unfocusedTextColor = TextMain,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    WavesButton(
                        text = if (ui.loading) "抓取中…" else "抓取 13 个卡池",
                        onClick = {
                            keyboard?.hide()
                            vm.import(raw, uid)
                        },
                        enabled = !ui.loading && raw.isNotBlank(),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    ui.progress?.let { Text(it, color = Accent, fontSize = 12.sp) }
                    ui.message?.let { Text(it, color = Success, fontSize = 12.sp) }
                    ui.error?.let { Text(it, color = Danger, fontSize = 12.sp) }
                }
            }

            ui.stats?.takeIf { it.total > 0 }?.let { stats ->
                item {
                    PanelCard(title = "总览", en = "OVERVIEW") {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            StatTile("总抽数", "${stats.total}", modifier = Modifier.weight(1f), en = "PULLS")
                            StatTile("五星", "${stats.ssr}", modifier = Modifier.weight(1f), en = "5★", valueColor = Gold)
                            StatTile("四星", "${stats.sr}", modifier = Modifier.weight(1f), en = "4★", valueColor = Rarity4)
                            StatTile("三星", "${stats.r}", modifier = Modifier.weight(1f), en = "3★", valueColor = Rarity3)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            StatTile(
                                "五星平均",
                                if (stats.ssr == 0) "—" else "%.1f".format(stats.ssrAverage),
                                unit = if (stats.ssr == 0) null else "抽",
                                modifier = Modifier.weight(1f),
                                en = "AVG",
                            )
                            StatTile("折算星声", "${stats.astrites}", modifier = Modifier.weight(1f), en = "ASTRITES", valueColor = Gold)
                        }
                    }
                }
                item {
                    PanelCard(title = "各卡池", en = "POOLS") {
                        stats.pools.forEach { pool ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(pool.pool.displayName, color = TextMain, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                                Text(
                                    "${pool.total} 抽",
                                    color = TextSub,
                                    fontFamily = TechFont,
                                    fontSize = 11.sp,
                                )
                                Text("  五星 ${pool.ssr}", color = Gold, fontSize = 11.sp)
                                Text("  垫 ${pool.pity}", color = TextDim, fontSize = 11.sp)
                            }
                        }
                    }
                }
                if (stats.fiveStars.isNotEmpty()) {
                    item {
                        PanelCard(title = "最近五星", en = "RECENT 5★") {
                            stats.fiveStars.take(8).forEach { record ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(vertical = 3.dp),
                                ) {
                                    Box(Modifier.size(6.dp).clip(CutCornerShape(2.dp)).background(Gold))
                                    Text(
                                        record.name,
                                        color = Gold,
                                        fontWeight = FontWeight.SemiBold,
                                        style = MaterialTheme.typography.titleSmall,
                                        modifier = Modifier.weight(1f).padding(start = 10.dp),
                                    )
                                    Text(record.time.take(10), color = TextDim, fontSize = 10.sp)
                                }
                            }
                        }
                    }
                }
            }

            if (ui.records.isNotEmpty()) {
                item {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        ChoiceChip("全部", selected = poolFilter <= 0, onClick = { poolFilter = -1 })
                        ui.stats?.pools?.forEach { pool ->
                            ChoiceChip(
                                pool.pool.displayName,
                                selected = poolFilter == pool.pool.id,
                                onClick = { poolFilter = pool.pool.id },
                            )
                        }
                    }
                }
                item {
                    Text(
                        "已加载 ${filtered.size} 条" + if (ui.hasMore) "（还有更多未加载）" else "",
                        color = TextDim,
                        fontSize = 10.sp,
                        modifier = Modifier.padding(start = 2.dp),
                    )
                }
                items(filtered, key = { "${it.poolId}-${it.time}-${it.resourceId}-${it.cardPoolType}" }) { record ->
                    RecordRow(record)
                }
                if (ui.hasMore) {
                    item {
                        WavesButton(
                            text = "加载更多",
                            onClick = { vm.loadMore(uid) },
                            enabled = !ui.loading,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            } else if (!ui.loading) {
                item {
                    PanelCard { Text("还没有抽卡记录，先导入一条链接。", color = TextSub) }
                }
            }
        }
    }
}

@Composable
private fun RecordRow(record: GachaRecord) {
    val color = when {
        record.qualityLevel >= 5 -> Gold
        record.qualityLevel == 4 -> Rarity4
        else -> Rarity3
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(CutCornerShape(topEnd = 10.dp))
            .background(Tile)
            .padding(horizontal = 10.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            Modifier
                .width(3.dp)
                .height(30.dp)
                .background(color),
        )
        Column(Modifier.weight(1f)) {
            Text(record.name, color = TextMain, style = MaterialTheme.typography.titleSmall)
            Text(
                (GachaPool.byId(record.poolId)?.displayName ?: "卡池 ${record.poolId}") +
                    if (record.count > 1) " · x${record.count}" else "",
                color = TextDim,
                fontSize = 10.sp,
            )
        }
        Column(horizontalAlignment = Alignment.End) {
            Metric("${record.qualityLevel}", unit = "★", size = 12.sp, color = color)
            Text(record.time.take(10), color = TextDim, fontSize = 9.sp)
        }
    }
}