package cn.local.waves.ui.echo

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import cn.local.waves.engine.Echo
import cn.local.waves.engine.EchoScore
import cn.local.waves.engine.MainStat
import cn.local.waves.engine.SonataCombo
import cn.local.waves.engine.SubScoreDetail
import cn.local.waves.engine.SubStat
import cn.local.waves.engine.SubStatValue
import cn.local.waves.ui.common.ChoiceChip
import cn.local.waves.ui.common.EmptyPane
import cn.local.waves.ui.common.GhostButton
import cn.local.waves.ui.common.Metric
import cn.local.waves.ui.common.PanelCard
import cn.local.waves.ui.common.StatTile
import cn.local.waves.ui.common.Tag
import cn.local.waves.ui.common.ThinBar
import cn.local.waves.ui.common.WavesBackdrop
import cn.local.waves.ui.common.WavesButton
import cn.local.waves.ui.common.WavesTopBar
import cn.local.waves.ui.theme.Accent
import cn.local.waves.ui.theme.Cyan
import cn.local.waves.ui.theme.Danger
import cn.local.waves.ui.theme.Gold
import cn.local.waves.ui.theme.GoldBright
import cn.local.waves.ui.theme.Rarity4
import cn.local.waves.ui.theme.Stroke
import cn.local.waves.ui.theme.Success
import cn.local.waves.ui.theme.TechFont
import cn.local.waves.ui.theme.TextDim
import cn.local.waves.ui.theme.TextMain
import cn.local.waves.ui.theme.TextSub
import cn.local.waves.ui.theme.Tile
import coil3.compose.AsyncImage
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
fun EchoToolScreen(
    onBack: () -> Unit,
    charId: String? = null,
    vm: EchoToolViewModel = viewModel(),
) {
    val ui = vm.ui
    val context = androidx.compose.ui.platform.LocalContext.current
    val capture = cn.local.waves.ui.common.rememberCapture()
    val shareScope = androidx.compose.runtime.rememberCoroutineScope()

    WavesBackdrop {
        Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
            WavesTopBar(
                title = "声骸评分",
                en = "ECHO SCORING",
                onBack = onBack,
                actions = {
                    if (ui.scored.isNotEmpty()) {
                        IconButton(onClick = { shareScope.launch { capture.share(context, "echo") } }) {
                            Icon(Icons.Filled.Share, contentDescription = "分享", tint = Accent)
                        }
                    }
                },
            )

            if (ui.profiles.isEmpty()) {
                EmptyPane("未找到权重表（assets/game）")
                return@Column
            }

            LazyColumn(
                modifier = Modifier.then(capture.modifier),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 32.dp),
            ) {
                item { ProfilePicker(ui) { vm.selectProfile(it) } }
                item { ActionRow(vm, charId) }

                ui.error?.let { item { PanelCard(title = "错误", en = "ERROR", accent = Danger) { Text(it, color = Danger) } } }
                ui.message?.let { item { Text(it, color = Success, fontSize = 12.sp, modifier = Modifier.padding(start = 2.dp)) } }

                if (ui.scored.isNotEmpty()) {
                    item { SummaryCard(ui) }
                    items(ui.scored.size) { index ->
                        EchoCard(ui.scored[index])
                    }
                }

                if (ui.combos.isNotEmpty()) {
                    item { ComboCard(ui.combos) }
                } else if (ui.echoes.size >= 5) {
                    item { Text("声骸不足以凑成 3+2", color = TextSub, fontSize = 12.sp) }
                }

                item { WeightCard(vm, ui) }
            }
        }
    }
}

@Composable
private fun ProfilePicker(ui: EchoUi, onPick: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("评分画像", color = TextDim, fontSize = 10.sp, letterSpacing = 1.sp)
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ui.profiles.forEach { p ->
                ChoiceChip(p.name, selected = p.id == ui.profileId, onClick = { onPick(p.id) })
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            LegendDot(Gold, "S 核心")
            LegendDot(Rarity4, "A 次要")
            LegendDot(Cyan, "B 可选")
            LegendDot(TextDim, "C 无效")
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(5.dp).clip(CircleShape).background(color))
        Text(label, color = TextDim, fontSize = 9.sp, modifier = Modifier.padding(start = 4.dp))
    }
}

@Composable
private fun SummaryCard(ui: EchoUi) {
    val scored = ui.scored
    PanelCard(title = "评分总览", en = "OVERVIEW") {
        if (ui.roleName != null) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                val shape = CutCornerShape(topEnd = 8.dp)
                Box(
                    Modifier.size(34.dp).clip(shape).background(Tile).border(1.dp, Stroke, shape),
                    contentAlignment = Alignment.Center,
                ) {
                    if (ui.roleIcon != null) {
                        AsyncImage(
                            model = ui.roleIcon,
                            contentDescription = ui.roleName,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        Text(ui.roleName.take(1), color = Gold, fontSize = 14.sp)
                    }
                }
                Text(
                    "${ui.roleName} 的声骸",
                    color = TextMain,
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.weight(1f).padding(start = 10.dp),
                )
                Tag("离线评分", color = Cyan)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatTile(
                "平均分",
                "%.1f".format(scored.map { it.total }.average()),
                modifier = Modifier.weight(1f),
                en = "AVG",
                valueColor = Gold,
            )
            StatTile(
                "最高分",
                "${scored.maxOf { it.total }.roundToInt()}",
                modifier = Modifier.weight(1f),
                en = "BEST",
            )
            StatTile(
                "有效词条",
                "%.1f".format(scored.map { it.validCount }.average()),
                unit = "/5",
                modifier = Modifier.weight(1f),
                en = "VALID",
                valueColor = Cyan,
            )
        }
        val groups = listOf("SSS", "SS", "S", "A", "B", "C").map { grade ->
            grade to scored.count { it.grade == grade }
        }.filter { it.second > 0 }
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            groups.forEach { (grade, count) -> Tag("$grade ×$count", color = gradeColor(grade)) }
        }
        scored.minByOrNull { it.total }?.let { worst ->
            Text(
                "优先替换：${worst.echo.name}（${worst.total.roundToInt()} 分）",
                color = TextSub,
                fontSize = 11.sp,
            )
        }
    }
}

@Composable
private fun EchoCard(score: EchoScore) {
    val echo = score.echo
    val color = gradeColor(score.grade)
    PanelCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            val shape = CutCornerShape(topEnd = 10.dp)
            Box(
                Modifier.size(46.dp).clip(shape).background(Tile).border(1.dp, Stroke, shape),
                contentAlignment = Alignment.Center,
            ) {
                if (echo.icon != null) {
                    AsyncImage(
                        model = echo.icon,
                        contentDescription = echo.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Text(echo.name.take(1), color = Gold, fontSize = 16.sp)
                }
            }
            Column(Modifier.weight(1f).padding(start = 10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    echo.name,
                    color = Gold,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Lv.${echo.level}", color = TextDim, fontSize = 10.sp, fontFamily = TechFont)
                    CostDots(echo.cost)
                    Text(
                        echo.sonata,
                        color = TextSub,
                        fontSize = 10.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Metric("${score.total.roundToInt()}", color = color, size = 22.sp)
                    Text("分", color = TextDim, fontSize = 9.sp, modifier = Modifier.padding(start = 1.dp, bottom = 4.dp))
                }
                Tag(score.grade, color = color)
            }
        }
        ThinBar(score.score.toFloat() / 100f, color = color, height = 4.dp)
        echo.main?.let { MainRow(it, score.mainHit) }
        echo.extraMains.forEach { ExtraMainRow(it) }
        score.details.forEach { SubRow(it) }
        Row {
            Text(
                "有效词条 ${score.validCount}/${score.details.size}" +
                    if (score.mainHit) " · 主词条 +${score.mainBonusApplied.roundToInt()}" else "",
                color = TextDim,
                fontSize = 9.sp,
                modifier = Modifier.weight(1f),
            )
            Text("词条分 ${"%.0f".format(score.score)} / 100", color = TextDim, fontSize = 9.sp, fontFamily = TechFont)
        }
    }
}

@Composable
private fun CostDots(cost: Int) {
    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        repeat(cost.coerceIn(1, 4)) {
            Box(Modifier.size(4.dp).clip(CircleShape).background(Gold.copy(alpha = 0.7f)))
        }
    }
}

@Composable
private fun MainRow(main: MainStat, hit: Boolean) {
    val color = if (hit) Gold else TextSub
    Row(
        Modifier
            .fillMaxWidth()
            .clip(CutCornerShape(topEnd = 6.dp))
            .background(Tile.copy(alpha = 0.55f))
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Tag("主", color = color)
        Text(
            main.stat.cnLabel(),
            color = if (hit) Gold else TextMain,
            fontSize = 12.sp,
            modifier = Modifier.weight(1f).padding(start = 8.dp),
        )
        Text(
            fmtValue(main.value, isPercentStat(main.stat)),
            color = TextMain,
            fontSize = 12.sp,
            fontFamily = TechFont,
        )
        Text(
            if (hit) "  推荐" else "  非推荐",
            color = color,
            fontSize = 9.sp,
        )
    }
}

@Composable
private fun ExtraMainRow(main: MainStat) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Tag("附", color = TextDim)
        Text(
            main.stat.cnLabel(),
            color = TextSub,
            fontSize = 12.sp,
            modifier = Modifier.weight(1f).padding(start = 8.dp),
        )
        Text(
            fmtValue(main.value, isPercentStat(main.stat)),
            color = TextSub,
            fontSize = 12.sp,
            fontFamily = TechFont,
        )
        Text("  不计分", color = TextDim, fontSize = 9.sp)
    }
}

@Composable
private fun SubRow(detail: SubScoreDetail) {
    val color = tierColor(detail.tier)
    Row(
        Modifier.fillMaxWidth().padding(vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(5.dp).clip(CircleShape).background(color))
        Text(
            detail.name,
            color = color,
            fontSize = 12.sp,
            modifier = Modifier.weight(1f).padding(start = 7.dp),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (detail.tier == "C") {
            Text("无效", color = TextDim, fontSize = 9.sp, modifier = Modifier.padding(end = 6.dp))
        } else {
            Text(
                "×${"%.1f".format(detail.rolls)}档",
                color = TextDim,
                fontSize = 9.sp,
                fontFamily = TechFont,
                modifier = Modifier.padding(end = 6.dp),
            )
        }
        Text(
            fmtValue(detail.value, detail.percent),
            color = TextMain,
            fontSize = 12.sp,
            fontFamily = TechFont,
            textAlign = TextAlign.End,
            modifier = Modifier.width(56.dp),
        )
        Text(
            "+${"%.1f".format(detail.contribution)}",
            color = color.copy(alpha = 0.85f),
            fontSize = 10.sp,
            fontFamily = TechFont,
            textAlign = TextAlign.End,
            modifier = Modifier.width(42.dp),
        )
    }
}

@Composable
private fun ComboCard(combos: List<SonataCombo>) {
    PanelCard(title = "套装组合", en = "BEST 3+2") {
        combos.forEachIndexed { index, combo ->
            val label = if (combo.twoPiece.startsWith("5")) {
                "5 件套 ${combo.threePiece}"
            } else {
                "3 件套 ${combo.threePiece} + 2 件套 ${combo.twoPiece.removePrefix("2件·")}"
            }
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        label,
                        color = TextMain,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f),
                    )
                    Metric("%.0f".format(combo.totalScore), color = Gold, size = 15.sp)
                }
                combo.echoes.forEach { scored ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(4.dp).clip(CircleShape).background(gradeColor(scored.grade)))
                        Text(
                            scored.echo.name,
                            color = TextSub,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f).padding(start = 6.dp),
                        )
                        Text("C${scored.echo.cost}", color = TextDim, fontSize = 9.sp, modifier = Modifier.padding(end = 6.dp))
                        Text(
                            "${scored.total.roundToInt()} 分",
                            color = gradeColor(scored.grade),
                            fontSize = 10.sp,
                            fontFamily = TechFont,
                            textAlign = TextAlign.End,
                            modifier = Modifier.width(44.dp),
                        )
                    }
                }
            }
            if (index != combos.lastIndex) {
                Box(Modifier.fillMaxWidth().padding(vertical = 6.dp).height(1.dp).background(Stroke))
            }
        }
        Text("只按套数 + 总分排布，不强制 cost 槽位", color = TextDim, fontSize = 9.sp)
    }
}

@Composable
private fun WeightCard(vm: EchoToolViewModel, ui: EchoUi) {
    var show by rememberSaveable { mutableStateOf(false) }
    PanelCard(title = "评分口径", en = "WEIGHTS") {
        Text(
            "词条分 = 加权档位和 / (最高权重 × 5 档) × 100；S/A/B/C 按当前画像权重分梯度，主词条命中另加固定分。",
            color = TextSub,
            fontSize = 11.sp,
        )
        ui.profileSource?.let {
            Text("数据来源：$it", color = TextDim, fontSize = 10.sp)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 2.dp)) {
            GhostButton(if (show) "收起权重" else "展开权重", { show = !show }, Modifier.weight(1f))
            GhostButton("恢复默认", { vm.resetOverrides() }, Modifier.weight(1f))
        }
        if (ui.roleId != null) {
            GhostButton(
                text = if (ui.remoteBusy) "同步中…" else "从上游更新角色权重",
                onClick = vm::refreshRoleWeights,
                enabled = !ui.remoteBusy && !ui.loading,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (show) {
            val maxWeight = ui.weightRows.maxOfOrNull { it.second } ?: 1.0
            ui.weightRows.forEach { (name, weight) ->
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 2.dp)) {
                    Text(name, color = TextSub, fontSize = 10.sp, modifier = Modifier.width(76.dp), maxLines = 1)
                    ThinBar(
                        (weight / maxWeight).toFloat(),
                        modifier = Modifier.weight(1f),
                        color = Gold,
                        height = 4.dp,
                    )
                    Text(
                        "%.2f".format(weight),
                        color = TextDim,
                        fontSize = 9.sp,
                        fontFamily = TechFont,
                        textAlign = TextAlign.End,
                        modifier = Modifier.width(34.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun ActionRow(vm: EchoToolViewModel, initialCharId: String? = null) {
    var charId by rememberSaveable { mutableStateOf(initialCharId.orEmpty()) }
    var showManual by rememberSaveable { mutableStateOf(false) }
    var autoImported by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(initialCharId) {
        if (!initialCharId.isNullOrBlank() && !autoImported) {
            autoImported = true
            vm.importFrom(initialCharId)
        }
    }

    PanelCard(title = "导入", en = "IMPORT") {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = charId,
                onValueChange = { charId = it },
                placeholder = { Text("共鸣者 ID", color = TextDim, fontSize = 13.sp) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                shape = CutCornerShape(topEnd = 10.dp),
                colors = fieldColors(),
                modifier = Modifier.weight(1f),
            )
            WavesButton("导入", { vm.importFrom(charId) }, enabled = charId.isNotBlank())
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            GhostButton(if (showManual) "收起录入" else "手动添加", { showManual = !showManual }, Modifier.weight(1f))
            GhostButton("清空", { vm.clearAll() }, Modifier.weight(1f))
        }
        if (showManual) ManualAddForm { vm.addEcho(it) }
    }
}

@Composable
private fun ManualAddForm(onAdd: (Echo) -> Unit) {
    var name by rememberSaveable { mutableStateOf("") }
    var cost by rememberSaveable { mutableStateOf("4") }
    var sonata by rememberSaveable { mutableStateOf("") }
    var main by rememberSaveable { mutableStateOf(SubStat.CRIT_RATE) }
    var subText by rememberSaveable { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("手动录入", color = TextMain, style = MaterialTheme.typography.titleSmall)
        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            placeholder = { Text("声骸名", color = TextDim, fontSize = 13.sp) },
            singleLine = true,
            shape = CutCornerShape(topEnd = 10.dp),
            colors = fieldColors(),
            modifier = Modifier.fillMaxWidth(),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            listOf("1", "3", "4").forEach { c ->
                ChoiceChip("C$c", selected = c == cost, onClick = { cost = c })
            }
            OutlinedTextField(
                value = sonata,
                onValueChange = { sonata = it },
                placeholder = { Text("套装", color = TextDim, fontSize = 13.sp) },
                singleLine = true,
                shape = CutCornerShape(topEnd = 10.dp),
                colors = fieldColors(),
                modifier = Modifier.weight(1f),
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("主词条 ", color = TextSub, fontSize = 12.sp)
            StatDropdown(main) { main = it }
        }
        OutlinedTextField(
            value = subText,
            onValueChange = { subText = it },
            placeholder = { Text("副词条，每行「名称 数值」\n暴击率 12.4\n攻击加成 18.0", color = TextDim, fontSize = 12.sp) },
            minLines = 3,
            shape = CutCornerShape(topEnd = 10.dp),
            colors = fieldColors(),
            modifier = Modifier.fillMaxWidth(),
        )
        WavesButton(
            "加入",
            {
                val subs = parseSubLines(subText)
                onAdd(Echo(name.ifBlank { "未命名" }, cost.toIntOrNull() ?: 4, sonata.ifBlank { "无套装" }, MainStat(main, 0.0), subs))
                name = ""; sonata = ""; subText = ""
            },
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun StatDropdown(selected: SubStat, onPick: (SubStat) -> Unit) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
        SubStat.entries.forEach { s ->
            DropdownMenuItem(text = { Text(s.cnLabel()) }, onClick = { onPick(s); expanded = false })
        }
    }
    GhostButton(selected.cnLabel(), { expanded = true })
}

@Composable
private fun fieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = Accent.copy(alpha = 0.6f),
    unfocusedBorderColor = Stroke,
    focusedContainerColor = Tile,
    unfocusedContainerColor = Tile,
    cursorColor = Accent,
    focusedTextColor = TextMain,
    unfocusedTextColor = TextMain,
)

/** 极简解析「名称 数值」多行；识别不了的副词条跳过。 */
private fun parseSubLines(text: String): List<SubStatValue> =
    text.lineSequence().mapNotNull { line ->
        val trimmed = line.trim()
        if (trimmed.isEmpty()) return@mapNotNull null
        val stat = cn.local.waves.engine.SubStatCatalog.match(trimmed) ?: return@mapNotNull null
        val num = trimmed.filter { it.isDigit() || it == '.' || it == '-' }.toDoubleOrNull() ?: return@mapNotNull null
        SubStatValue(stat, num)
    }.toList()

private fun fmtValue(value: Double, percent: Boolean): String {
    val text = if (value == value.toLong().toDouble()) "${value.toLong()}" else "%.1f".format(value)
    return if (percent) "$text%" else text
}

private fun isPercentStat(stat: SubStat): Boolean =
    stat !in setOf(SubStat.ATK_FLAT, SubStat.HP_FLAT, SubStat.DEF_FLAT)

private fun gradeColor(grade: String): Color = when (grade) {
    "SSS" -> GoldBright
    "SS", "S" -> Gold
    "A" -> Rarity4
    "B" -> Cyan
    else -> TextDim
}

private fun tierColor(tier: String): Color = when (tier) {
    "S" -> Gold
    "A" -> Rarity4
    "B" -> Cyan
    else -> TextDim
}

private fun SubStat.cnLabel(): String = when (this) {
    SubStat.ATK_PCT -> "攻击加成"
    SubStat.HP_PCT -> "生命加成"
    SubStat.DEF_PCT -> "防御加成"
    SubStat.ATK_FLAT -> "攻击"
    SubStat.HP_FLAT -> "生命"
    SubStat.DEF_FLAT -> "防御"
    SubStat.CRIT_RATE -> "暴击率"
    SubStat.CRIT_DMG -> "暴击伤害"
    SubStat.ENERGY_REGEN -> "共鸣效率"
    SubStat.BASIC_DMG -> "普攻伤害"
    SubStat.HEAVY_DMG -> "重击伤害"
    SubStat.INTRO_DMG -> "谐度伤害"
    SubStat.RESO_SKILL_DMG -> "共鸣技能伤害"
    SubStat.LIBERATION_DMG -> "共鸣解放伤害"
    SubStat.FIXED_DMG -> "固定伤害"
    SubStat.ELEM_DMG -> "属性伤害加成"
}