package cn.local.waves.ui.rank

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cn.local.waves.core.Flags
import cn.local.waves.core.Graph
import cn.local.waves.ui.common.EmptyPane
import cn.local.waves.ui.common.GhostButton
import cn.local.waves.ui.common.PanelCard
import cn.local.waves.ui.common.RefreshAction
import cn.local.waves.ui.common.SkeletonList
import cn.local.waves.ui.common.Tag
import cn.local.waves.ui.common.WavesBackdrop
import cn.local.waves.ui.common.WavesButton
import cn.local.waves.ui.common.WavesTopBar
import cn.local.waves.ui.theme.Accent
import cn.local.waves.ui.theme.Cyan
import cn.local.waves.ui.theme.Danger
import cn.local.waves.ui.theme.Stroke
import cn.local.waves.ui.theme.Success
import cn.local.waves.ui.theme.TextDim
import cn.local.waves.ui.theme.TextSub
import cn.local.waves.ui.theme.Tile
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

data class RankHubUi(
    val probing: Boolean = false,
    val hasToken: Boolean = false,
    val boards: List<RankBoard> = emptyList(),
    val message: String? = null,
)

class RankHubViewModel : ViewModel() {

    private val settings = Graph.settings
    private val api = Graph.waves

    var ui by mutableStateOf(RankHubUi())
        private set

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            val token = settings.settings.first().wavesToken
            ui = ui.copy(hasToken = token.isNotBlank())
            if (!Flags.RANK) {
                ui = ui.copy(boards = emptyList(), message = "排行功能未开启")
                return@launch
            }
            ui = ui.copy(probing = true, message = null)
            val boards = RankCaps.probe(api, token.isNotBlank())
            ui = ui.copy(probing = false, boards = boards)
        }
    }

    fun saveToken(token: String) {
        viewModelScope.launch {
            settings.setWavesToken(token)
            ui = ui.copy(message = if (token.isBlank()) "已清除 WavesToken" else "已保存 WavesToken（本地）")
            refresh()
        }
    }
}

@Composable
fun RankHubScreen(
    onBack: () -> Unit,
    onOpenBoard: (String) -> Unit,
    onOpenAuth: () -> Unit,
    vm: RankHubViewModel = androidx.lifecycle.viewmodel.compose.viewModel(),
) {
    val ui = vm.ui

    WavesBackdrop {
        Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
            WavesTopBar(
                title = "排行 / 资料",
                en = "THIRD-PARTY RANKS",
                onBack = onBack,
                actions = { RefreshAction(busy = ui.probing, onRefresh = { vm.refresh() }) },
            )
            Text(
                "第三方 wh.loping151.site，接口未实测；无 WavesToken 时仅锁定态",
                color = TextDim,
                fontSize = 11.sp,
                modifier = Modifier.padding(start = 2.dp, bottom = 8.dp),
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(bottom = 10.dp),
            ) {
                Tag(if (ui.hasToken) "WavesToken 已配置" else "WavesToken 未配置", color = if (ui.hasToken) Success else Accent)
                GhostButton(
                    if (ui.hasToken) "管理 Token" else "配置 WavesToken",
                    onOpenAuth,
                    Modifier.weight(1f),
                )
            }
            ui.message?.let {
                Text(it, color = Cyan, fontSize = 11.sp, modifier = Modifier.padding(bottom = 8.dp, start = 2.dp))
            }

            if (ui.probing) {
                SkeletonList(rows = 4)
            } else if (ui.boards.isEmpty()) {
                EmptyPane("无可用能力")
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 28.dp),
                ) {
                    ui.boards.forEach { board ->
                        item {
                            PanelCard(
                                title = board.title,
                                en = "RANK BOARD",
                                trailing = { Tag(board.state.label, color = stateColor(board.state)) },
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        board.state.label,
                                        color = stateColor(board.state),
                                        fontSize = 12.sp,
                                        modifier = Modifier.weight(1f),
                                    )
                                    if (board.state == CapState.AVAILABLE || board.state == CapState.UNVERIFIED) {
                                        GhostButton("查看", { onOpenBoard(board.id) })
                                    } else {
                                        GhostButton("去配置", onOpenAuth)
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
fun RankAuthScreen(onBack: () -> Unit) {
    var input by rememberSaveable { mutableStateOf("") }
    var saved by rememberSaveable { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(Unit) {
        input = Graph.settings.settings.first().wavesToken
    }

    WavesBackdrop {
        Column(
            Modifier.fillMaxSize().padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            WavesTopBar(title = "WavesToken", en = "THIRD-PARTY ACCESS", onBack = onBack)

            PanelCard {
                Text(
                    "用于第三方排行/识图。仅存本机（DataStore），不进日志与导出。" +
                        "接口鉴权形态未实测，配置后如仍不可用请去诊断页看原始响应。",
                    color = TextSub,
                    fontSize = 12.sp,
                )
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    placeholder = { Text("粘贴 WavesToken", color = TextDim, fontSize = 13.sp) },
                    singleLine = true,
                    shape = CutCornerShape(topEnd = 10.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Accent.copy(alpha = 0.6f),
                        unfocusedBorderColor = Stroke,
                        focusedContainerColor = Tile,
                        unfocusedContainerColor = Tile,
                        cursorColor = Accent,
                        focusedTextColor = cn.local.waves.ui.theme.TextMain,
                        unfocusedTextColor = cn.local.waves.ui.theme.TextMain,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
                WavesButton(
                    text = "保存",
                    onClick = {
                        val value = input.trim()
                        scope.launch { Graph.settings.setWavesToken(value) }
                        saved = if (value.isBlank()) "已清除" else "已保存（本地）"
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
                saved?.let { Text(it, color = Success, fontSize = 12.sp) }
            }
        }
    }
}

private fun stateColor(state: CapState) = when (state) {
    CapState.AVAILABLE -> Success
    CapState.NEEDS_TOKEN -> Accent
    CapState.UNVERIFIED -> TextSub
    CapState.UNAVAILABLE -> Danger
}