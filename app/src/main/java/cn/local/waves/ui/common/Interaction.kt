package cn.local.waves.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import cn.local.waves.ui.theme.Accent
import cn.local.waves.ui.theme.Bg
import cn.local.waves.ui.theme.Danger
import cn.local.waves.ui.theme.Stroke
import cn.local.waves.ui.theme.TextMain
import cn.local.waves.ui.theme.TextSub
import cn.local.waves.ui.theme.Tile

/** 进入下一屏的行：切角砖块、按压反馈、语义角色、箭头提示、标题不撑破布局。 */
@Composable
fun NavRow(
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    leading: (@Composable () -> Unit)? = null,
) {
    val shape = CutCornerShape(topEnd = 10.dp)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Tile)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (leading != null) {
            Box(Modifier.padding(end = 12.dp), contentAlignment = Alignment.Center) { leading() }
        }
        Column(Modifier.weight(1f)) {
            Text(
                title,
                color = TextMain,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (subtitle != null) {
                Text(
                    subtitle,
                    color = TextSub,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Icon(
            Icons.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = Accent.copy(alpha = 0.5f),
            modifier = Modifier.size(20.dp),
        )
    }
}

/** 失败态必须给出口：重试，可选跳诊断。 */
@Composable
fun ErrorBanner(
    message: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenDiag: (() -> Unit)? = null,
) {
    PanelCard(title = "加载失败", en = "ERROR", accent = Danger, modifier = modifier) {
        Text(message, color = Danger, maxLines = 4, overflow = TextOverflow.Ellipsis)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            WavesButton("重试", onRetry, modifier = Modifier.weight(1f))
            if (onOpenDiag != null) {
                GhostButton("查看原始响应", onOpenDiag, modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
fun EmptyState(
    text: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    PanelCard(modifier = modifier) {
        Text(text, color = TextSub)
        if (actionLabel != null && onAction != null) {
            GhostButton(actionLabel, onAction, modifier = Modifier.fillMaxWidth())
        }
    }
}

/** 首屏加载用骨架而不是转圈，避免「点了没反应」的错觉。 */
@Composable
fun SkeletonList(rows: Int = 5, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxWidth().padding(top = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        repeat(rows) { index ->
            val shape = CutCornerShape(topEnd = 14.dp)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (index % 3 == 0) 86.dp else 64.dp)
                    .clip(shape)
                    .background(Tile.copy(alpha = 0.55f))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    Modifier
                        .fillMaxWidth(if (index % 3 == 0) 0.42f else 0.6f)
                        .height(14.dp)
                        .clip(CutCornerShape(3.dp))
                        .background(Stroke),
                )
                Box(
                    Modifier
                        .fillMaxWidth(0.3f)
                        .height(11.dp)
                        .clip(CutCornerShape(3.dp))
                        .background(Stroke),
                )
            }
        }
    }
}

@Composable
fun InlineLoading(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().padding(vertical = 32.dp), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(color = Accent, strokeWidth = 2.dp, modifier = Modifier.size(26.dp))
    }
}

/** 顶栏刷新动作：进行中就地变转圈，避免重复触发。 */
@Composable
fun RefreshAction(
    busy: Boolean,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (busy) {
        Box(modifier.size(48.dp), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = Accent, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
        }
    } else {
        IconButton(onClick = onRefresh, modifier = modifier.size(48.dp)) {
            Icon(Icons.Filled.Refresh, contentDescription = "强制刷新（跳过缓存）", tint = Accent)
        }
    }
}

@Composable
fun ScreenTitle(title: String, subtitle: String?, modifier: Modifier = Modifier) {
    WavesTopBar(title = title, en = subtitle, modifier = modifier)
}

/**
 * 列表页三态统一：骨架 / 可重试错误 / 空态 / 内容。
 * 已有数据时刷新失败只在顶部提示，不清空用户正在看的内容。
 */
@Composable
fun <T> ListScaffold(
    loading: Boolean,
    error: String?,
    items: List<T>,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    emptyText: String = "暂无数据",
    rowKey: ((T) -> Any)? = null,
    row: @Composable (T) -> Unit,
) {
    Column(modifier) {
        val busy = loading && items.isEmpty()
        when {
            busy -> SkeletonList()
            error != null && items.isEmpty() -> ErrorBanner(error, onRetry, modifier = Modifier.padding(top = 8.dp))
            items.isEmpty() -> EmptyState(emptyText, modifier = Modifier.padding(top = 8.dp))
            else -> {
                if (error != null) {
                    Text("刷新失败：$error", color = Danger, style = MaterialTheme.typography.bodySmall)
                }
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(top = 8.dp, bottom = 24.dp),
                ) {
                    items(items, key = rowKey) { row(it) }
                }
            }
        }
    }
}

/** 下拉刷新：所有数据页统一手势。 */
@Composable
fun Refreshable(
    refreshing: Boolean,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    PullToRefreshBox(
        isRefreshing = refreshing,
        onRefresh = onRefresh,
        modifier = modifier,
    ) { content() }
}

@Composable
fun BusyOverlay(busy: Boolean) {
    if (!busy) return
    Box(
        Modifier.fillMaxSize().background(Bg.copy(alpha = 0.45f)),
        contentAlignment = Alignment.Center,
    ) {
        CircularProgressIndicator(color = Accent)
    }
}
