package cn.local.waves.ui.wiki

import android.view.View
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import cn.local.waves.core.WikiCategories
import cn.local.waves.data.WikiEntryItem
import cn.local.waves.ui.common.EmptyState
import cn.local.waves.ui.common.ErrorBanner
import cn.local.waves.ui.common.PanelCard
import cn.local.waves.ui.common.RefreshAction
import cn.local.waves.ui.common.Refreshable
import cn.local.waves.ui.common.SkeletonList
import cn.local.waves.ui.common.StatRow
import cn.local.waves.ui.common.Tag
import cn.local.waves.ui.common.WavesBackdrop
import cn.local.waves.ui.common.WavesSearchField
import cn.local.waves.ui.common.WavesTopBar
import cn.local.waves.ui.theme.Accent
import cn.local.waves.ui.theme.Gold
import cn.local.waves.ui.theme.Rarity4
import cn.local.waves.ui.theme.Rarity5
import cn.local.waves.ui.theme.Stroke
import cn.local.waves.ui.theme.TechFont
import cn.local.waves.ui.theme.TextDim
import cn.local.waves.ui.theme.TextMain
import cn.local.waves.ui.theme.TextSub
import cn.local.waves.ui.theme.Tile
import coil3.compose.AsyncImage

@Composable
fun WikiScreen(onBack: () -> Unit, onOpenNode: (String) -> Unit, vm: WikiViewModel = viewModel()) {
    LaunchedEffect(Unit) { if (vm.ui.tree.isEmpty() && vm.ui.error == null) vm.loadTree() }
    val ui = vm.ui
    val extra = ui.tree.filter { node -> WikiCategories.all.none { it.id == node.id } }

    WavesBackdrop {
        Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
            WavesTopBar(
                title = "图鉴 Wiki",
                en = "OFFICIAL DATABASE",
                onBack = onBack,
                actions = { RefreshAction(busy = ui.loading, onRefresh = { vm.loadTree(force = true) }) },
            )

            Refreshable(
                refreshing = ui.loading && ui.tree.isEmpty(),
                onRefresh = { vm.loadTree(force = true) },
                modifier = Modifier.fillMaxSize(),
            ) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(top = 6.dp, bottom = 28.dp),
                ) {
                    if (ui.error != null && ui.tree.isEmpty()) {
                        item { ErrorBanner(ui.error!!, { vm.loadTree(force = true) }) }
                    }
                    items(WikiCategories.all.chunked(2), key = { "row-" + it.firstOrNull()?.id }) { rowCategories ->
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            rowCategories.forEachIndexed { index, category ->
                                val number = WikiCategories.all.indexOf(category) + 1
                                CategoryCard(
                                    name = category.name,
                                    number = number,
                                    modifier = Modifier.weight(1f),
                                    onClick = { onOpenNode(category.id) },
                                )
                            }
                            if (rowCategories.size == 1) {
                                Column(Modifier.weight(1f)) {}
                            }
                        }
                    }
                    if (extra.isNotEmpty()) {
                        item {
                            Text(
                                "其他目录",
                                color = TextDim,
                                fontSize = 10.sp,
                                letterSpacing = 1.2.sp,
                                modifier = Modifier.padding(top = 6.dp, start = 2.dp),
                            )
                        }
                        items(extra, key = { "node-" + it.id }) { node ->
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .clip(CutCornerShape(topEnd = 10.dp))
                                    .background(Tile)
                                    .clickable(role = Role.Button) { onOpenNode(node.id) }
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(node.name, color = TextMain, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                                if (node.childCount > 0) Text("${node.childCount} 个子目录", color = TextDim, fontSize = 10.sp)
                            }
                        }
                    }
                    item {
                        Text(
                            "数据来自库街区官方图鉴，游客可读",
                            color = TextDim,
                            fontSize = 10.sp,
                            modifier = Modifier.padding(start = 2.dp, top = 4.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CategoryCard(name: String, number: Int, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val shape = CutCornerShape(topEnd = 16.dp)
    Column(
        modifier
            .clip(shape)
            .background(Tile)
            .border(1.dp, Stroke, shape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            "%02d".format(number),
            color = Accent.copy(alpha = 0.7f),
            fontFamily = TechFont,
            fontSize = 18.sp,
            fontWeight = FontWeight.SemiBold,
        )
        Text(
            name,
            color = TextMain,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun WikiListScreen(
    nodeId: String,
    onOpenEntry: (String) -> Unit,
    onBack: () -> Unit,
    vm: WikiViewModel = viewModel(),
) {
    LaunchedEffect(nodeId) { vm.loadPage(nodeId) }
    val ui = vm.ui
    var query by rememberSaveable { mutableStateOf("") }
    val shown = rememberFiltered(ui.page, query)

    WavesBackdrop {
        Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
            WavesTopBar(
                title = WikiCategories.name(nodeId),
                en = "CATALOG · ${ui.page.size}",
                onBack = onBack,
                actions = { RefreshAction(busy = ui.loading, onRefresh = { vm.loadPage(nodeId, force = true) }) },
            )

            if (ui.page.size > 8) {
                WavesSearchField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = "搜索条目",
                    modifier = Modifier.padding(top = 6.dp, bottom = 4.dp),
                )
            }

            Refreshable(
                refreshing = ui.loading && ui.page.isEmpty(),
                onRefresh = { vm.loadPage(nodeId, force = true) },
                modifier = Modifier.fillMaxSize(),
            ) {
                when {
                    ui.loading && ui.page.isEmpty() -> SkeletonList(rows = 4, modifier = Modifier.padding(top = 8.dp))
                    ui.error != null && ui.page.isEmpty() -> ErrorBanner(ui.error!!, { vm.loadPage(nodeId, force = true) })
                    ui.page.isEmpty() -> EmptyState(
                        "该目录暂无条目",
                        actionLabel = "重新加载",
                        onAction = { vm.loadPage(nodeId, force = true) },
                    )

                    shown.isEmpty() -> EmptyState("没有匹配「$query」的条目")
                    else -> LazyVerticalGrid(
                        columns = GridCells.Fixed(3),
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(top = 6.dp, bottom = 28.dp),
                    ) {
                        items(shown, key = { it.id }) { entry ->
                            EntryCard(entry = entry, onClick = { onOpenEntry(entry.id) })
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun rememberFiltered(items: List<WikiEntryItem>, query: String): List<WikiEntryItem> {
    val key = items.size.toString() + "|" + query
    return remember(key) {
        if (query.isBlank()) items else items.filter { it.name.contains(query.trim(), ignoreCase = true) }
    }
}

@Composable
private fun EntryCard(entry: WikiEntryItem, onClick: () -> Unit) {
    val shape = CutCornerShape(topEnd = 12.dp)
    Box(
        Modifier
            .fillMaxWidth()
            .aspectRatio(0.78f)
            .clip(shape)
            .background(Tile)
            .border(1.dp, Stroke, shape)
            .clickable(role = Role.Button, onClick = onClick),
    ) {
        if (entry.icon != null) {
            AsyncImage(
                model = entry.icon,
                contentDescription = entry.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Text(
                entry.name.take(1),
                color = TextDim,
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.align(Alignment.Center),
            )
        }
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(0.55f to Color.Transparent, 1f to Color(0xE6070A0F)),
            ),
        )
        if (entry.star > 0) {
            Tag(
                "★${entry.star}",
                color = if (entry.star >= 5) Rarity5 else Rarity4,
                modifier = Modifier.align(Alignment.TopStart).padding(5.dp),
            )
        }
        Text(
            entry.name,
            color = TextMain,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.align(Alignment.BottomStart).padding(horizontal = 7.dp, vertical = 6.dp),
        )
    }
}

@Composable
fun WikiEntryScreen(entryId: String, onBack: () -> Unit, vm: WikiViewModel = viewModel()) {
    LaunchedEffect(entryId) { vm.loadEntry(entryId) }
    val ui = vm.ui
    val entry = ui.entry

    WavesBackdrop {
        Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
            WavesTopBar(
                title = entry?.title ?: "图鉴条目",
                en = entry?.org ?: "DATABASE ENTRY",
                onBack = onBack,
                actions = { RefreshAction(busy = ui.loading, onRefresh = { vm.loadEntry(entryId) }) },
            )

            when {
                ui.loading && entry == null -> SkeletonList(rows = 4, modifier = Modifier.padding(top = 8.dp))
                ui.error != null && entry == null -> ErrorBanner(ui.error!!, { vm.loadEntry(entryId) })
                entry != null -> WikiArticle(entry.html, Modifier.weight(1f).fillMaxWidth())
            }
        }
    }
}

@Composable
private fun WikiArticle(html: String, modifier: Modifier = Modifier) {
    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            WebView(ctx).apply {
                setBackgroundColor(android.graphics.Color.TRANSPARENT)
                settings.javaScriptEnabled = false
                settings.allowFileAccess = false
                settings.allowContentAccess = false
                settings.loadsImagesAutomatically = true
                settings.blockNetworkImage = false
                isVerticalScrollBarEnabled = false
                overScrollMode = View.OVER_SCROLL_NEVER
                webViewClient = object : WebViewClient() {
                    override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean = true
                }
            }
        },
        update = { web ->
            web.loadDataWithBaseURL(
                "https://prod-alicdn-community.kurobbs.com/",
                html,
                "text/html",
                "utf-8",
                null,
            )
        },
    )
}