package cn.local.waves.ui.account

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role as ClickRole
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import cn.local.waves.core.Graph
import cn.local.waves.data.GenericView
import cn.local.waves.data.Role
import cn.local.waves.ui.common.ErrorBanner
import cn.local.waves.ui.common.Metric
import cn.local.waves.ui.common.NavRow
import cn.local.waves.ui.common.PanelCard
import cn.local.waves.ui.common.RefreshAction
import cn.local.waves.ui.common.StatRow
import cn.local.waves.ui.common.StatTile
import cn.local.waves.ui.common.Tag
import cn.local.waves.ui.common.WavesBackdrop
import cn.local.waves.ui.common.WavesTopBar
import cn.local.waves.ui.common.maskTail
import cn.local.waves.ui.theme.Accent
import cn.local.waves.ui.theme.Danger
import cn.local.waves.ui.theme.StrokeStrong
import cn.local.waves.ui.theme.TextDim
import cn.local.waves.ui.theme.TextMain
import cn.local.waves.ui.theme.TextSub
import cn.local.waves.ui.theme.Tile
import coil3.compose.AsyncImage
import kotlinx.coroutines.launch

@Composable
fun AccountScreen(
    roles: List<Role>,
    current: Role,
    onOpenDiag: () -> Unit,
    onOpenTools: () -> Unit,
    onOpenSettings: () -> Unit,
    vm: AccountViewModel = viewModel(),
) {
    LaunchedEffect(current.roleId) { vm.load() }
    val ui = vm.ui
    val scope = rememberCoroutineScope()

    WavesBackdrop {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            WavesTopBar(
                title = "我的",
                en = "PROFILE · ${maskTail(current.roleId, 4)}",
                actions = { RefreshAction(busy = ui.loading, onRefresh = { vm.load() }) },
            )

            ui.error?.let { ErrorBanner(it, { vm.load() }) }

            PanelCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val shape = CutCornerShape(topEnd = 16.dp)
                    Box(
                        Modifier
                            .size(64.dp)
                            .clip(shape)
                            .background(Tile)
                            .border(1.dp, StrokeStrong, shape),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (current.iconUrl != null) {
                            AsyncImage(
                                model = current.iconUrl,
                                contentDescription = current.roleName,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        } else {
                            Text(current.roleName.take(1), color = Accent, style = MaterialTheme.typography.headlineSmall)
                        }
                    }
                    Column(Modifier.weight(1f).padding(start = 14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            ui.base?.name ?: current.roleName,
                            color = TextMain,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            val level = ui.base?.level ?: current.level
                            Tag("Lv.$level", color = Accent)
                            ui.base?.let { Tag("世界 ${it.worldLevel}", color = TextSub) }
                        }
                        Text(
                            "UID " + maskTail(current.roleId, 4),
                            color = TextDim,
                            fontSize = 10.sp,
                            fontFamily = cn.local.waves.ui.theme.TechFont,
                        )
                    }
                }
                ui.base?.let { base ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StatTile("活跃天数", "${base.activeDays}", unit = "天", modifier = Modifier.weight(1f), en = "DAYS")
                        StatTile("解锁角色", "${base.roleNum}", modifier = Modifier.weight(1f), en = "ROLES")
                        StatTile("成就", "${base.achievementCount}", modifier = Modifier.weight(1f), en = "ACHIEVE")
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("资料与工具", color = TextDim, fontSize = 10.sp, letterSpacing = 1.2.sp)
                NavRow(
                    "工具与资料",
                    onClick = onOpenTools,
                    subtitle = "公告 / Wiki / 培养 / 简报 / 兑换码",
                )
                NavRow(
                    "设置",
                    onClick = onOpenSettings,
                    subtitle = "后台刷新 / 通知 / 隐私",
                )
                NavRow(
                    "诊断与原始响应",
                    onClick = onOpenDiag,
                    subtitle = "已脱敏的接口响应",
                )
            }

            if (roles.size > 1) {
                PanelCard(title = "切换角色", en = "ROLES") {
                    roles.forEach { role ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(CutCornerShape(topEnd = 8.dp))
                                .clickable(role = ClickRole.Button) { scope.launch { Graph.auth.selectRole(role) } }
                                .padding(vertical = 4.dp, horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(
                                selected = role.roleId == current.roleId,
                                onClick = { scope.launch { Graph.auth.selectRole(role) } },
                            )
                            Column(Modifier.weight(1f)) {
                                Text(
                                    role.roleName,
                                    color = if (role.roleId == current.roleId) TextMain else TextSub,
                                    style = MaterialTheme.typography.titleSmall,
                                )
                                Text("UID ${role.roleId}", color = TextDim, fontSize = 10.sp)
                            }
                            Tag("Lv.${role.level}", color = if (role.roleId == current.roleId) Accent else TextDim)
                        }
                    }
                }
            }

            ui.mine?.let { GenericCard(title = "社区账号", en = "MINEV2", view = it) }

            ui.review?.let { GenericCard(title = "数据回顾", en = "REVIEW", view = it) }

            PanelCard(title = "设备与凭据", en = "SECURITY") {
                StatRow("设备 ID", maskTail(Graph.store.deviceId, 6))
                StatRow("区服", current.serverId.take(10) + "…")
                Text(
                    "token / b-at 只存在 Keystore，不进日志与导出",
                    color = TextDim,
                    fontSize = 11.sp,
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                NavRow("清空接口缓存", onClick = { Graph.cache.clearAllSnapshots(); vm.load() }, subtitle = "下次进入重新拉取")
                NavRow("退出登录", onClick = { Graph.auth.logout() }, subtitle = "token 将从本机移除")
            }

            Text(
                "非官方工具，仅调用游戏官方 App 接口，账号风控风险自负。",
                color = TextDim,
                fontSize = 10.sp,
                modifier = Modifier.padding(bottom = 24.dp, start = 2.dp),
            )
        }
    }
}

@Composable
private fun GenericCard(title: String, en: String, view: GenericView) {
    val shown = view.stats.filter { it.name !in MINE_HIDDEN_KEYS }.take(12)
    PanelCard(title = title, en = en) {
        if (shown.isEmpty()) {
            Text("没有可展示的字段", color = TextSub)
        } else {
            shown.forEach { StatRow(MINE_LABELS[it.name] ?: it.name, it.value) }
        }
    }
}

/** 社区账号里不想展示的身份/设备字段（手机号、IP 归属、设备型号、用户 ID 等）。 */
private val MINE_HIDDEN_KEYS = setOf(
    "mobile", "phone", "ipRegion", "userId", "headUrl", "headId",
    "lastLoginModelType", "lastLoginTime", "gender", "isLoginUser", "isFollow",
    "isMute", "signature", "signatureReviewStatus", "status", "hiddenFans",
    "fansNewCount", "goldNum", "collectCount", "likeCount", "commentCount",
)

private val MINE_LABELS = mapOf(
    "userName" to "社区昵称",
    "followCount" to "关注",
    "fansCount" to "粉丝",
    "postCount" to "帖子",
    "registerTime" to "注册时间",
)