package cn.local.waves.ui.character

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import cn.local.waves.core.Flags
import cn.local.waves.data.ChainInfo
import cn.local.waves.data.EchoSlot
import cn.local.waves.data.RoleDetail
import cn.local.waves.data.SkillInfo
import cn.local.waves.ui.common.ErrorBanner
import cn.local.waves.ui.common.Metric
import cn.local.waves.ui.common.PanelCard
import cn.local.waves.ui.common.SkeletonList
import cn.local.waves.ui.common.Tag
import cn.local.waves.ui.common.WavesBackdrop
import cn.local.waves.ui.common.WavesTopBar
import cn.local.waves.ui.theme.Accent
import cn.local.waves.ui.theme.Danger
import cn.local.waves.ui.theme.Gold
import cn.local.waves.ui.theme.Rarity4
import cn.local.waves.ui.theme.Rarity5
import cn.local.waves.ui.theme.Stroke
import cn.local.waves.ui.theme.Success
import cn.local.waves.ui.theme.TechFont
import cn.local.waves.ui.theme.TextDim
import cn.local.waves.ui.theme.TextMain
import cn.local.waves.ui.theme.TextSub
import cn.local.waves.ui.theme.Tile
import coil3.compose.AsyncImage
import kotlinx.coroutines.launch

@Composable
fun CharacterDetailScreen(
    charId: String,
    onBack: () -> Unit,
    onOpenEcho: (() -> Unit)? = null,
    vm: CharacterDetailViewModel = viewModel(),
) {
    LaunchedEffect(charId) { vm.load(charId) }
    val ui = vm.ui
    val context = androidx.compose.ui.platform.LocalContext.current
    val capture = cn.local.waves.ui.common.rememberCapture()
    val shareScope = rememberCoroutineScope()

    WavesBackdrop {
        LazyColumn(
            modifier = Modifier.fillMaxSize().then(capture.modifier),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(top = 8.dp, bottom = 32.dp),
        ) {
            item {
                WavesTopBar(
                    title = ui.detail?.name ?: "角色面板",
                    en = "RESONATOR FILE",
                    onBack = onBack,
                    actions = {
                        if (ui.detail != null) {
                            IconButton(onClick = {
                                shareScope.launch { capture.share(context, "panel_${ui.detail?.name ?: charId}") }
                            }) {
                                Icon(Icons.Filled.Share, contentDescription = "分享", tint = Accent)
                            }
                        }
                        if (onOpenEcho != null && Flags.ECHO_ENGINE) {
                            IconButton(onClick = onOpenEcho) {
                                Text("评分", color = Accent, fontSize = 12.sp)
                            }
                        }
                    },
                )
            }

            if (ui.loading && ui.detail == null) {
                item { SkeletonList(rows = 4, modifier = Modifier.padding(horizontal = 16.dp)) }
            }

            ui.error?.let { message ->
                item {
                    ErrorBanner(message, { vm.load(charId) }, modifier = Modifier.padding(horizontal = 16.dp))
                }
            }

            ui.detail?.let { detail ->
                item { Hero(detail) }
                if (detail.attributes.isNotEmpty()) {
                    item {
                        Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            PanelCard(title = "属性", en = "ATTRIBUTES") {
                                detail.attributes.chunked(3).forEach { row ->
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        row.forEach { attr ->
                                            AttrCell(attr.name, attr.value, Modifier.weight(1f))
                                        }
                                        repeat(3 - row.size) {
                                            Column(Modifier.weight(1f)) {}
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                detail.weapon?.let { weapon ->
                    item {
                        PanelCard(title = "武器", en = "WEAPON", modifier = Modifier.padding(horizontal = 16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    Modifier.size(58.dp).clip(CutCornerShape(topEnd = 10.dp)).background(Tile),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (weapon.icon != null) {
                                        AsyncImage(
                                            model = weapon.icon,
                                            contentDescription = weapon.name,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize(),
                                        )
                                    }
                                }
                                Column(Modifier.weight(1f).padding(start = 12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text(weapon.name, color = TextMain, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        "Lv.${weapon.level} · 谐振 ${weapon.resonLevel}",
                                        color = TextSub,
                                        fontSize = 11.sp,
                                    )
                                }
                                Tag("★${weapon.star}", color = if (weapon.star >= 5) Rarity5 else Rarity4)
                            }
                            weapon.effect?.takeIf { it.isNotBlank() }?.let {
                                Text(it, color = TextSub, style = MaterialTheme.typography.bodySmall, maxLines = 3, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
                if (detail.echoes.any { it != null }) {
                    item {
                        PanelCard(title = "声骸", en = "ECHO LOADOUT", modifier = Modifier.padding(horizontal = 16.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                detail.echoes.forEachIndexed { index, echo ->
                                    EchoSlotTile(index + 1, echo, Modifier.weight(1f))
                                }
                            }
                            detail.echoes.forEachIndexed { index, echo ->
                                if (echo != null) EchoStats(index + 1, echo)
                            }
                        }
                    }
                }
                if (detail.chains.isNotEmpty()) {
                    item {
                        PanelCard(
                            title = "共鸣链",
                            en = "RESONANCE CHAIN",
                            modifier = Modifier.padding(horizontal = 16.dp),
                            trailing = { Tag("${detail.chainCount}/${detail.chains.size}", color = Gold) },
                        ) {
                            detail.chains.forEach { ChainRow(it) }
                        }
                    }
                }
                if (detail.skills.isNotEmpty()) {
                    item {
                        PanelCard(title = "技能", en = "SKILLS", modifier = Modifier.padding(horizontal = 16.dp)) {
                            detail.skills.forEach { SkillRow(it) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Hero(detail: RoleDetail) {
    val shape = CutCornerShape(topEnd = 22.dp)
    Box(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .height(210.dp)
            .clip(shape)
            .background(Tile)
            .border(1.dp, Stroke, shape),
    ) {
        if (detail.icon != null) {
            AsyncImage(
                model = detail.icon,
                contentDescription = detail.name,
                contentScale = ContentScale.Crop,
                alignment = Alignment.TopCenter,
                modifier = Modifier.fillMaxSize(),
            )
        }
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.3f to Color.Transparent,
                        0.72f to Color(0xC4070A0F),
                        1f to Color(0xFF070A0F),
                    ),
                ),
        )
        Tag(
            "★${detail.star}",
            color = if (detail.star >= 5) Rarity5 else Rarity4,
            modifier = Modifier.align(Alignment.TopStart).padding(10.dp),
        )
        Column(
            Modifier.align(Alignment.BottomStart).padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Text(
                detail.name,
                color = TextMain,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Tag("Lv.${detail.level}", color = Accent)
                Tag(detail.attribute, color = TextSub)
                Tag(detail.weaponType, color = TextSub)
                if (detail.chainCount > 0) Tag("共鸣链 ${detail.chainCount}", color = Gold)
            }
        }
    }
}

@Composable
private fun AttrCell(name: String, value: String, modifier: Modifier = Modifier) {
    val shape = CutCornerShape(topEnd = 8.dp)
    Column(
        modifier
            .clip(shape)
            .background(Tile)
            .border(1.dp, Stroke, shape)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(name, color = TextDim, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(
            value,
            color = TextMain,
            fontFamily = TechFont,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun EchoSlotTile(slot: Int, echo: EchoSlot?, modifier: Modifier = Modifier) {
    val shape = CutCornerShape(topEnd = 8.dp)
    Column(
        modifier
            .clip(shape)
            .background(Tile)
            .border(1.dp, if (echo != null) Stroke else Stroke.copy(alpha = 0.5f), shape)
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Box(Modifier.size(38.dp), contentAlignment = Alignment.Center) {
            if (echo?.icon != null) {
                AsyncImage(
                    model = echo.icon,
                    contentDescription = echo.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize().clip(CutCornerShape(6.dp)),
                )
            } else {
                Text("$slot", color = TextDim, fontFamily = TechFont, fontSize = 16.sp)
            }
        }
        Text(
            echo?.let { "COST ${it.cost}" } ?: "空",
            color = if (echo != null) TextSub else TextDim,
            fontSize = 9.sp,
        )
    }
}

@Composable
private fun EchoStats(slot: Int, echo: EchoSlot) {
    Column(Modifier.fillMaxWidth().padding(top = 4.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("$slot 号位", color = Accent, fontSize = 10.sp, fontFamily = TechFont, modifier = Modifier.width(42.dp))
            Text(
                echo.name,
                color = TextMain,
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text("Lv.${echo.level}", color = TextSub, fontSize = 10.sp)
        }
        Text(
            "套装 ${echo.sonata} ×${echo.sonataNum}",
            color = TextDim,
            fontSize = 10.sp,
        )
        if (echo.mainStats.isNotEmpty()) {
            Text(
                "主 " + echo.mainStats.joinToString(" · ") { "${it.name} ${it.value}" },
                color = Gold,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (echo.subStats.isNotEmpty()) {
            Text(
                "副 " + echo.subStats.joinToString(" · ") { "${it.name} ${it.value}" },
                color = TextSub,
                fontSize = 10.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun ChainRow(chain: ChainInfo) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(CutCornerShape(topEnd = 8.dp))
            .background(Tile.copy(alpha = if (chain.unlocked) 0.9f else 0.4f))
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Text(
            "${chain.order}",
            color = if (chain.unlocked) Gold else TextDim,
            style = MaterialTheme.typography.titleSmall,
            fontFamily = TechFont,
            modifier = Modifier.width(22.dp),
        )
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    chain.name.ifBlank { "共鸣链 ${chain.order}" },
                    color = if (chain.unlocked) TextMain else TextSub,
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.weight(1f),
                )
                if (chain.unlocked) Text("已解锁", color = Success, fontSize = 10.sp)
            }
            if (chain.desc.isNotBlank()) {
                Text(
                    chain.desc,
                    color = if (chain.unlocked) TextSub else TextDim,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun SkillRow(skill: SkillInfo) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(skill.type, color = TextSub, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Text(
            "Lv.${skill.level}",
            color = TextMain,
            fontFamily = TechFont,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
        )
    }
}