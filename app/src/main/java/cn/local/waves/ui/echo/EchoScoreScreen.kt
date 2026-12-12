package cn.local.waves.ui.echo

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewModelScope
import cn.local.waves.core.Flags
import cn.local.waves.ui.common.EmptyPane
import cn.local.waves.ui.common.ErrorBanner
import cn.local.waves.ui.common.PanelCard
import cn.local.waves.ui.common.Tag
import cn.local.waves.ui.common.WavesBackdrop
import cn.local.waves.ui.common.WavesButton
import cn.local.waves.ui.common.WavesTopBar
import cn.local.waves.ui.theme.Danger
import cn.local.waves.ui.theme.TextDim
import cn.local.waves.ui.theme.TextSub
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

data class EchoScoreUi(
    val hasToken: Boolean = false,
    val busy: Boolean = false,
    val result: String? = null,
    val error: String? = null,
)

class EchoScoreViewModel : androidx.lifecycle.ViewModel() {

    private val settings = cn.local.waves.core.Graph.settings
    private val api = cn.local.waves.core.Graph.scoreEcho

    var ui by mutableStateOf(EchoScoreUi())
        private set

    init {
        viewModelScope.launch {
            ui = ui.copy(hasToken = settings.settings.first().wavesToken.isNotBlank())
        }
    }

    fun pick(uri: android.net.Uri) {
        if (!ui.hasToken) {
            ui = ui.copy(error = "未配置 WavesToken，识图评分不可用")
            return
        }
        ui = ui.copy(busy = true, error = null, result = null)
        viewModelScope.launch {
            val bytes = cn.local.waves.core.Graph.appContext.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            if (bytes == null) {
                ui = ui.copy(busy = false, error = "读取图片失败")
                return@launch
            }
            val token = settings.settings.first().wavesToken
            val compressed = runCatching { cn.local.waves.data.ImageCompress.compress(bytes) }.getOrNull()
            if (compressed == null) {
                ui = ui.copy(busy = false, error = "图片压缩失败")
                return@launch
            }
            val res = cn.local.waves.data.ImageCompress.throttled { api.score(token, compressed) }
            ui = if (res.ok) {
                ui.copy(busy = false, result = res.raw.take(4000))
            } else {
                ui.copy(busy = false, error = "评分失败：${res.message}（HTTP ${res.httpStatus}）")
            }
        }
    }
}

@Composable
fun EchoScoreScreen(onBack: () -> Unit, vm: EchoScoreViewModel = viewModel()) {
    val ui = vm.ui
    val scope = rememberCoroutineScope()
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        uri?.let { vm.pick(it) }
    }

    WavesBackdrop {
        Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
            WavesTopBar(title = "识图评分", en = "SCREENSHOT SCORING", onBack = onBack)

            if (!Flags.SCORE_ECHO) {
                EmptyPane("识图评分功能未开启")
                return@Column
            }

            Column(
                modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                PanelCard(title = "上传截图", en = "UPLOAD") {
                    Text(
                        "scoreecho.loping151.site，接口未实测。识图依赖第三方服务，默认不上传任何数据，由你手动选择图片。",
                        color = TextSub,
                        fontSize = 12.sp,
                    )
                    WavesButton(
                        text = if (ui.busy) "评分中…" else "选择声骸截图",
                        onClick = { scope.launch { picker.launch("image/*") } },
                        enabled = ui.hasToken && !ui.busy,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Tag(if (ui.hasToken) "WavesToken 已配置" else "WavesToken 未配置", color = if (ui.hasToken) cn.local.waves.ui.theme.Success else Danger)
                }

                if (!ui.hasToken) {
                    PanelCard(title = "需要 WavesToken", en = "TOKEN") {
                        Text("识图评分依赖第三方服务，需先在「排行 → 配置 WavesToken」里填写。", color = TextSub, fontSize = 12.sp)
                    }
                }

                ui.error?.let {
                    PanelCard(title = "错误", en = "ERROR", accent = Danger) {
                        Text(it, color = Danger, fontSize = 12.sp)
                    }
                }
                ui.result?.let {
                    PanelCard(title = "结果", en = "RAW RESULT") {
                        Text(
                            it,
                            color = TextSub,
                            fontSize = 11.sp,
                            fontFamily = cn.local.waves.ui.theme.MonoFont,
                        )
                    }
                }
            }
        }
    }
}