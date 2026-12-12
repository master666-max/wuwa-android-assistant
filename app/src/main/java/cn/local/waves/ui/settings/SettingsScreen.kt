package cn.local.waves.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cn.local.waves.core.Graph
import cn.local.waves.data.Settings
import cn.local.waves.ui.common.ChoiceChip
import cn.local.waves.ui.common.GhostButton
import cn.local.waves.ui.common.PanelCard
import cn.local.waves.ui.common.Tag
import cn.local.waves.ui.common.WavesBackdrop
import cn.local.waves.ui.common.WavesTopBar
import cn.local.waves.ui.theme.Accent
import cn.local.waves.ui.theme.TextMain
import cn.local.waves.ui.theme.TextSub
import cn.local.waves.worker.Workers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel : ViewModel() {
    private val store = Graph.settings

    val settings = store.settings.stateIn(viewModelScope, SharingStarted.Eagerly, Settings())

    fun setSignIn(value: Boolean) = viewModelScope.launch { store.setSignIn(value); resync() }
    fun setEnergy(value: Boolean) = viewModelScope.launch { store.setEnergy(value); resync() }
    fun setKeepAlive(value: Boolean) = viewModelScope.launch { store.setKeepAlive(value); resync() }
    fun setSeason(value: Boolean) = viewModelScope.launch { store.setSeason(value); resync() }
    fun setThreshold(minutes: Int) = viewModelScope.launch { store.setThreshold(minutes); resync() }
    fun setMask(value: Boolean) = viewModelScope.launch { store.setMaskFeatureCode(value) }

    private suspend fun resync() {
        Workers.sync(Graph.appContext, store.settings.first())
    }

    fun clearCache() = viewModelScope.launch { Graph.cache.clearAllSnapshots() }
}

@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    vm: SettingsViewModel = androidx.lifecycle.viewmodel.compose.viewModel(),
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val settings by vm.settings.collectAsState()
    var notice by remember { mutableStateOf<String?>(null) }

    WavesBackdrop {
        Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
            WavesTopBar(title = "设置", en = "PREFERENCES", onBack = onBack)
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 32.dp),
            ) {
                item {
                    PanelCard(title = "后台任务", en = "BACKGROUND") {
                        notice?.let { Text(it, color = Accent, fontSize = 11.sp) }
                        ToggleRow("每日自动签到", settings.bgSignIn) { on ->
                            if (on && !RomGuide.hasNotificationPermission(context)) {
                                notice = "请先在系统里允许通知，再打开后台开关"
                                RomGuide.openAppDetails(context)
                            }
                            vm.setSignIn(on)
                        }
                        ToggleRow("体力回满提醒", settings.bgEnergy) { vm.setEnergy(it) }
                        ToggleRow("登录探活 + 赛季提醒", settings.bgKeepAlive) { vm.setKeepAlive(it) }
                        ToggleRow("赛季结束提醒", settings.bgSeason) { vm.setSeason(it) }
                        Text(
                            "体力提醒阈值（回满前 ${settings.energyThresholdMin} 分钟）",
                            color = TextSub,
                            fontSize = 11.sp,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 2.dp)) {
                            listOf(15, 30, 60).forEach { m ->
                                ChoiceChip("$m", selected = m == settings.energyThresholdMin, onClick = { vm.setThreshold(m) })
                            }
                        }
                    }
                }
                item {
                    PanelCard(title = "隐私", en = "PRIVACY") {
                        ToggleRow("导出时打码特征码", settings.maskFeatureCode) { vm.setMask(it) }
                        Tag("Keystore", color = Accent)
                        Text(
                            "token / did / b-at 只进系统 Keystore，不进日志与导出。",
                            color = TextSub,
                            fontSize = 11.sp,
                        )
                    }
                }
                item {
                    PanelCard(title = "ROM 保活引导", en = "KEEP ALIVE") {
                        RomGuide.steps().forEach { step ->
                            Column(Modifier.padding(vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(step.title, color = TextMain, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    step.desc,
                                    color = TextSub,
                                    fontSize = 11.sp,
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 4.dp)) {
                            GhostButton("电池优化", { RomGuide.openBatterySettings(context) }, Modifier.weight(1f))
                            GhostButton("应用详情", { RomGuide.openAppDetails(context) }, Modifier.weight(1f))
                        }
                    }
                }
                item {
                    PanelCard(title = "数据", en = "DATA") {
                        GhostButton(
                            "清除快照缓存",
                            { scope.launch { vm.clearCache() } },
                            Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
    ) {
        Text(label, color = TextMain, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}