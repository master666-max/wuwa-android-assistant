package cn.local.waves.ui.tools

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Create
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import cn.local.waves.core.Flags
import cn.local.waves.core.Graph
import cn.local.waves.data.RedeemCodes
import cn.local.waves.ui.common.PanelCard
import cn.local.waves.ui.common.RefreshAction
import cn.local.waves.ui.common.Tag
import cn.local.waves.ui.common.WavesBackdrop
import cn.local.waves.ui.common.WavesTopBar
import cn.local.waves.ui.nav.Routes
import cn.local.waves.ui.theme.Accent
import cn.local.waves.ui.theme.Success
import cn.local.waves.ui.theme.TextDim
import cn.local.waves.ui.theme.TextMain
import cn.local.waves.ui.theme.TextSub
import cn.local.waves.ui.theme.Tile

private data class ToolEntry(
    val label: String,
    val route: String,
    val hint: String,
    val icon: ImageVector,
)

@Composable
fun ToolsHubScreen(onBack: () -> Unit, onOpen: (String) -> Unit) {
    val entries = buildList {
        add(ToolEntry("公告与资讯", Routes.NEWS, "活动 / 资讯 / 公告 / 官方", Icons.Filled.Notifications))
        add(ToolEntry("图鉴 Wiki", Routes.WIKI, "共鸣者、武器、声骸图鉴", Icons.AutoMirrored.Filled.List))
        add(ToolEntry("资源简报", Routes.RESOURCE, "周 / 月 / 版本资源", Icons.Filled.DateRange))
        add(ToolEntry("培养计算", Routes.CALCULATOR, "培养材料缺口", Icons.Filled.Create))
        add(ToolEntry("兑换码", Routes.REDEEM, "本地可用兑换码", Icons.Filled.ShoppingCart))
        if (Flags.ECHO_ENGINE) add(ToolEntry("声骸评分工具", Routes.ECHO_TOOL, "离线声骸加权评分", Icons.Filled.Star))
        if (Flags.SCORE_ECHO) add(ToolEntry("识图评分", Routes.ECHO_SCORE, "截图识别声骸", Icons.Filled.Search))
        if (Flags.RANK) add(ToolEntry("排行", Routes.RANK, "排行榜与卡片排名", Icons.Filled.ThumbUp))
        add(ToolEntry("诊断与原始响应", Routes.DIAG, "接口原始响应（已脱敏）", Icons.Filled.Build))
    }

    WavesBackdrop {
        Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
            WavesTopBar(title = "工具", en = "TOOLKIT", onBack = onBack)
            Text(
                "单人可用的资料与计算入口",
                color = TextSub,
                fontSize = 12.sp,
                modifier = Modifier.padding(start = 2.dp, bottom = 10.dp),
            )
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 28.dp),
            ) {
                items(entries) { entry ->
                    ToolCard(entry) { onOpen(entry.route) }
                }
            }
        }
    }
}

@Composable
private fun ToolCard(entry: ToolEntry, onClick: () -> Unit) {
    val shape = CutCornerShape(topEnd = 16.dp)
    Column(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Tile)
            .border(1.dp, cn.local.waves.ui.theme.Stroke, shape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            Modifier
                .size(34.dp)
                .clip(CutCornerShape(topEnd = 8.dp))
                .background(Accent.copy(alpha = 0.10f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(entry.icon, contentDescription = null, tint = Accent, modifier = Modifier.size(19.dp))
        }
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                entry.label,
                color = TextMain,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                entry.hint,
                color = TextDim,
                fontSize = 10.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun RedeemScreen(onBack: () -> Unit, onOpenNews: () -> Unit, vm: RedeemViewModel = viewModel()) {
    LaunchedEffect(Unit) { vm.load() }
    val ui = vm.ui
    val clipboard = LocalClipboardManager.current

    WavesBackdrop {
        Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
            WavesTopBar(title = "兑换码", en = "REDEEM CODES", onBack = onBack)

            PanelCard(title = "来源说明", en = "SOURCE", modifier = Modifier.padding(bottom = 10.dp)) {
                Text(
                    "bot 侧兑换码走第三方清单（需 WavesToken）。当前未配置 WavesToken，只显示本地清单；" +
                        "公告里出现的码可在公告页复制。",
                    color = TextSub,
                    fontSize = 12.sp,
                )
                Tag("本地清单", color = Accent)
            }

            if (ui.codes.isEmpty()) {
                Text("本地清单为空", color = TextSub, modifier = Modifier.padding(8.dp))
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ui.codes.forEach { code ->
                        var copied by rememberSaveable(code) { mutableStateOf(false) }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(CutCornerShape(topEnd = 10.dp))
                                .background(Tile)
                                .clickable(role = Role.Button) {
                                    clipboard.setText(AnnotatedString(code))
                                    copied = true
                                }
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                code,
                                color = TextMain,
                                fontFamily = cn.local.waves.ui.theme.TechFont,
                                fontSize = 13.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                if (copied) "已复制" else "点击复制",
                                color = if (copied) Success else TextDim,
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                    }
                }
            }
        }
    }
}

class RedeemViewModel : ViewModel() {
    data class RedeemUi(val codes: List<String> = emptyList())

    var ui by mutableStateOf(RedeemUi())
        private set

    fun load() {
        ui = RedeemUi(codes = RedeemCodes.load(Graph.appContext))
    }
}