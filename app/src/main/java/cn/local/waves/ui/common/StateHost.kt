package cn.local.waves.ui.common

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import cn.local.waves.ui.theme.Accent
import cn.local.waves.ui.theme.Danger
import cn.local.waves.ui.theme.TextSub
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data object Empty : UiState<Nothing>
    data class Error(val message: String, val diagnostic: String? = null) : UiState<Nothing>
    data class Data<T>(val value: T, val fetchedAt: Long = 0L, val stale: Boolean = false) : UiState<T>
}

@Composable
fun <T> StateHost(
    state: UiState<T>,
    onRetry: () -> Unit,
    onOpenDiag: ((String) -> Unit)? = null,
    modifier: Modifier = Modifier,
    content: @Composable (T) -> Unit,
) {
    when (state) {
        UiState.Loading -> Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = Accent)
        }

        UiState.Empty -> PanelCard(modifier = modifier.padding(16.dp)) {
            Text("暂无数据", color = TextSub)
            TextButton(onClick = onRetry) { Text("重新加载") }
        }

        is UiState.Error -> PanelCard(title = "加载失败", modifier = modifier.padding(16.dp)) {
            Text(state.message, color = Danger)
            Button(onClick = onRetry, modifier = Modifier.padding(top = 8.dp)) { Text("重试") }
            if (state.diagnostic != null && onOpenDiag != null) {
                TextButton(onClick = { state.diagnostic?.let(onOpenDiag) }) {
                    Text("查看原始响应")
                }
            }
        }

        is UiState.Data -> {
            if (state.stale && state.fetchedAt > 0) {
                Text(
                    "缓存于 " + SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(state.fetchedAt)) +
                        "，数据可能已过期",
                    color = TextSub,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                )
            }
            content(state.value)
        }
    }
}
