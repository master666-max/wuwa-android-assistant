package cn.local.waves.ui.rank

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import cn.local.waves.ui.common.EmptyPane
import cn.local.waves.ui.common.PanelCard
import cn.local.waves.ui.common.WavesBackdrop
import cn.local.waves.ui.common.WavesTopBar
import cn.local.waves.ui.theme.TextSub

/**
 * 单个子榜。当前一律锁定态：接口未实测 + 无 WavesToken。
 * 保留 boardId 分支是为了将来实测后按能力填充真实列表，而不是再改路由。
 */
@Composable
fun RankBoardScreen(boardId: String, onBack: () -> Unit) {
    WavesBackdrop {
        Column(Modifier.fillMaxSize().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            WavesTopBar(title = titleOf(boardId), en = "RANK BOARD", onBack = onBack)
            PanelCard(title = "锁定中", en = "LOCKED") {
                Text(
                    "该榜单依赖第三方排行接口，鉴权形态尚未实测。" +
                        "配置 WavesToken 后仍不可用属正常——请配合诊断页核对原始响应再适配。",
                    color = TextSub,
                )
            }
            EmptyPane(
                when (boardId) {
                    "pool", "appear" -> "匿名数据待接入"
                    else -> "需 WavesToken"
                },
            )
        }
    }
}

@Composable
fun OneCharScreen(onBack: () -> Unit) {
    WavesBackdrop {
        Column(Modifier.fillMaxSize().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            WavesTopBar(title = "单人查询", en = "SINGLE CHARACTER", onBack = onBack)
            PanelCard(title = "锁定中", en = "LOCKED") {
                Text("按鸣潮 ID 查询单人对榜，需 WavesToken 且接口未实测。", color = TextSub)
            }
        }
    }
}

private fun titleOf(boardId: String): String = when (boardId) {
    "char" -> "角色排行"
    "total" -> "总排行"
    "one" -> "单人排行"
    "pool" -> "卡池 / 持有率"
    "appear" -> "出场率"
    else -> "排行"
}