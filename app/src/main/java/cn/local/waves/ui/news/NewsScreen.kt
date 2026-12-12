package cn.local.waves.ui.news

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import cn.local.waves.ui.common.ChoiceChip
import cn.local.waves.ui.common.EmptyState
import cn.local.waves.ui.common.ErrorBanner
import cn.local.waves.ui.common.HtmlArticle
import cn.local.waves.ui.common.PanelCard
import cn.local.waves.ui.common.wrapArticleDocument
import cn.local.waves.ui.common.RefreshAction
import cn.local.waves.ui.common.Refreshable
import cn.local.waves.ui.common.SkeletonList
import cn.local.waves.ui.common.Tag
import cn.local.waves.ui.common.WavesBackdrop
import cn.local.waves.ui.common.WavesTopBar
import cn.local.waves.ui.theme.Accent
import cn.local.waves.ui.theme.Danger
import cn.local.waves.ui.theme.TextDim
import cn.local.waves.ui.theme.TextMain
import cn.local.waves.ui.theme.TextSub
import cn.local.waves.ui.theme.Tile
import coil3.compose.AsyncImage

@Composable
fun NewsScreen(onBack: () -> Unit, onOpen: (String) -> Unit, vm: NewsViewModel = viewModel()) {
    LaunchedEffect(Unit) { vm.load() }
    val ui = vm.ui

    WavesBackdrop {
        Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
            WavesTopBar(
                title = "公告与资讯",
                en = "COMMUNITY FEED",
                onBack = onBack,
                actions = { RefreshAction(busy = ui.loading, onRefresh = { vm.load(ui.tab, force = true) }) },
            )

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(vertical = 8.dp)) {
                NewsTab.entries.forEach { tab ->
                    ChoiceChip(tab.label, selected = ui.tab == tab, onClick = { vm.load(tab) })
                }
            }

            Refreshable(
                refreshing = ui.loading && ui.items.isEmpty(),
                onRefresh = { vm.load(ui.tab, force = true) },
                modifier = Modifier.weight(1f).fillMaxWidth(),
            ) {
                when {
                    ui.loading && ui.items.isEmpty() -> SkeletonList(rows = 5, modifier = Modifier.padding(top = 4.dp))

                    ui.error != null && ui.items.isEmpty() -> Column {
                        ErrorBanner(ui.error!!, { vm.load(ui.tab, force = true) })
                        Text(
                            "社区接口偶发拒绝属正常，稍后重试",
                            color = TextDim,
                            fontSize = 11.sp,
                            modifier = Modifier.padding(top = 6.dp, start = 2.dp),
                        )
                    }

                    ui.items.isEmpty() -> EmptyState(
                        "该分类暂无内容",
                        actionLabel = "重新加载",
                        onAction = { vm.load(ui.tab, force = true) },
                    )

                    else -> LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(bottom = 28.dp),
                    ) {
                        if (ui.error != null) {
                            item { Text("刷新失败：${ui.error}", color = Danger, style = MaterialTheme.typography.bodySmall) }
                        }
                        items(ui.items, key = { it.id }) { item ->
                            NewsRow(item, onClick = { onOpen(item.id) })
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NewsRow(item: cn.local.waves.data.NewsItem, onClick: () -> Unit) {
    val shape = CutCornerShape(topEnd = 12.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Tile)
            .clickable(role = Role.Button, enabled = item.id.isNotBlank(), onClick = onClick)
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(width = 84.dp, height = 54.dp)
                .clip(CutCornerShape(topEnd = 8.dp))
                .background(cn.local.waves.ui.theme.Bg),
        ) {
            if (item.cover != null) {
                AsyncImage(
                    model = item.cover,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                item.title,
                color = TextMain,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Tag(tabLabel(item.eventType), color = Accent)
                Text(
                    item.time,
                    color = TextDim,
                    fontSize = 10.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
fun NewsDetailScreen(postId: String, onBack: () -> Unit, vm: NewsDetailViewModel = viewModel()) {
    LaunchedEffect(postId) { vm.load(postId) }
    val ui = vm.ui

    WavesBackdrop {
        Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
            WavesTopBar(title = "公告详情", en = "ARTICLE", onBack = onBack)

            when {
                ui.loading -> SkeletonList(rows = 4)

                ui.error != null -> ErrorBanner(ui.error!!, { vm.load(postId) })

                ui.detail != null -> Column(Modifier.fillMaxSize()) {
                    Column(
                        Modifier.fillMaxWidth().padding(bottom = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            ui.detail!!.title,
                            color = TextMain,
                            style = MaterialTheme.typography.headlineSmall,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(ui.detail!!.time, color = TextDim, style = MaterialTheme.typography.bodySmall)
                        if (ui.detail!!.headCodeUrl != null) {
                            Box(
                                Modifier
                                    .fillMaxWidth()
                                    .height(170.dp)
                                    .clip(CutCornerShape(topEnd = 16.dp))
                                    .background(Tile),
                            ) {
                                AsyncImage(
                                    model = ui.detail!!.headCodeUrl,
                                    contentDescription = null,
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Crop,
                                )
                                Box(
                                    Modifier.fillMaxSize().background(
                                        Brush.verticalGradient(0.6f to Color.Transparent, 1f to Color(0x88000000)),
                                    ),
                                )
                            }
                        }
                    }
                    HtmlArticle(
                        wrapArticleDocument(ui.detail!!.html),
                        Modifier.weight(1f).fillMaxWidth(),
                    )
                }
            }
        }
    }
}

private fun tabLabel(eventType: Int): String = when (eventType) {
    1 -> "活动"
    2 -> "资讯"
    3 -> "公告"
    4 -> "官方社区"
    else -> "其他"
}

private fun stripHtml(html: String): String = html
    .replace(Regex("<br\\s*/?>"), "\n")
    .replace(Regex("</p>"), "\n")
    .replace(Regex("<[^>]+>"), "")
    .replace("&nbsp;", " ")
    .replace("&amp;", "&")
    .replace("&lt;", "<")
    .replace("&gt;", ">")
    .trim()