package cn.local.waves.ui.character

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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import cn.local.waves.data.RoleSummary
import cn.local.waves.data.WeaponBrief
import cn.local.waves.ui.common.ChoiceChip
import cn.local.waves.ui.common.EmptyState
import cn.local.waves.ui.common.ErrorBanner
import cn.local.waves.ui.common.RefreshAction
import cn.local.waves.ui.common.Refreshable
import cn.local.waves.ui.common.SkeletonList
import cn.local.waves.ui.common.Tag
import cn.local.waves.ui.common.WavesBackdrop
import cn.local.waves.ui.common.WavesSearchField
import cn.local.waves.ui.common.WavesTopBar
import cn.local.waves.ui.theme.Accent
import cn.local.waves.ui.theme.Danger
import cn.local.waves.ui.theme.Gold
import cn.local.waves.ui.theme.Rarity4
import cn.local.waves.ui.theme.Rarity5
import cn.local.waves.ui.theme.Stroke
import cn.local.waves.ui.theme.TextDim
import cn.local.waves.ui.theme.TextMain
import cn.local.waves.ui.theme.TextSub
import cn.local.waves.ui.theme.Tile
import coil3.compose.AsyncImage

private enum class SortMode(val label: String) {
    LEVEL("等级"), STAR("星级"), CHAIN("共鸣链")
}

@Composable
fun CharacterListScreen(
    roleId: String,
    onOpen: (String) -> Unit,
    vm: CharacterListViewModel = viewModel(),
) {
    LaunchedEffect(roleId) { vm.load() }
    val ui = vm.ui
    var query by rememberSaveable { mutableStateOf("") }
    var sort by rememberSaveable { mutableStateOf(SortMode.LEVEL) }

    val roles = remember(ui.roles, query, sort) {
        ui.roles
            .filter { it.name.contains(query.trim(), ignoreCase = true) }
            .sortedWith(
                when (sort) {
                    SortMode.LEVEL -> compareByDescending<RoleSummary> { it.level }.thenByDescending { it.star }
                    SortMode.STAR -> compareByDescending<RoleSummary> { it.star }.thenByDescending { it.level }
                    SortMode.CHAIN -> compareByDescending<RoleSummary> { it.chain }.thenByDescending { it.level }
                },
            )
    }

    WavesBackdrop {
        Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
            WavesTopBar(
                title = "角色",
                en = "RESONATORS · ${ui.roles.size}",
                actions = { RefreshAction(busy = ui.loading, onRefresh = { vm.load() }) },
            )

            WavesSearchField(
                value = query,
                onValueChange = { query = it },
                placeholder = "搜索共鸣者",
                modifier = Modifier.padding(top = 6.dp),
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(vertical = 10.dp),
            ) {
                SortMode.entries.forEach { mode ->
                    ChoiceChip(mode.label, selected = sort == mode, onClick = { sort = mode })
                }
            }

            ui.weaponStatus?.let { status ->
                Text(
                    status,
                    color = TextDim,
                    fontSize = 10.sp,
                    modifier = Modifier.padding(bottom = 6.dp),
                )
            }

            Refreshable(
                refreshing = ui.loading && ui.roles.isEmpty(),
                onRefresh = { vm.load() },
                modifier = Modifier.fillMaxSize(),
            ) {
                when {
                    ui.loading && ui.roles.isEmpty() -> SkeletonList(rows = 5, modifier = Modifier.padding(top = 4.dp))
                    ui.error != null && ui.roles.isEmpty() -> ErrorBanner(ui.error!!, { vm.load() })
                    ui.roles.isEmpty() -> EmptyState(
                        "还没有读到角色数据",
                        actionLabel = "重新加载",
                        onAction = { vm.load() },
                    )

                    roles.isEmpty() -> EmptyState(
                        "没有匹配「$query」的角色",
                        actionLabel = "清空搜索",
                        onAction = { query = "" },
                    )

                    else -> {
                        if (ui.error != null) {
                            Text("刷新失败：${ui.error}", color = Danger, style = MaterialTheme.typography.bodySmall)
                        }
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(3),
                            modifier = Modifier.fillMaxSize(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            contentPadding = PaddingValues(top = 2.dp, bottom = 28.dp),
                        ) {
                            items(roles, key = { it.roleId }) { role ->
                                RoleCard(role = role, weapon = ui.weapons[role.roleId], onClick = { onOpen(role.roleId) })
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RoleCard(role: RoleSummary, weapon: WeaponBrief?, onClick: () -> Unit) {
    val shape = CutCornerShape(topEnd = 14.dp)
    val starColor = when {
        role.star >= 5 -> Rarity5
        role.star == 4 -> Rarity4
        else -> TextSub
    }
    Box(
        Modifier
            .fillMaxWidth()
            .aspectRatio(0.72f)
            .clip(shape)
            .background(Tile)
            .border(1.dp, Stroke, shape)
            .clickable(role = Role.Button, onClick = onClick),
    ) {
        if (role.icon != null) {
            AsyncImage(
                model = role.icon,
                contentDescription = role.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Text(
                role.name.take(1),
                color = Accent,
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.align(Alignment.Center),
            )
        }
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.45f to Color.Transparent,
                        0.78f to Color(0xB3070A0F),
                        1f to Color(0xF2070A0F),
                    ),
                ),
        )
        if (role.isMainRole) {
            Tag("主角", color = Accent, modifier = Modifier.align(Alignment.TopEnd).padding(6.dp))
        }
        Column(
            Modifier.align(Alignment.BottomStart).padding(horizontal = 8.dp, vertical = 7.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    role.name,
                    color = TextMain,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                Text(
                    " ★${role.star}",
                    color = starColor,
                    fontSize = 10.sp,
                    fontFamily = cn.local.waves.ui.theme.TechFont,
                )
            }
            Row {
                Text("Lv.${role.level}", color = TextSub, fontSize = 10.sp, fontFamily = cn.local.waves.ui.theme.TechFont)
                Text(" · ${role.chain}链", color = Accent.copy(alpha = 0.85f), fontSize = 10.sp)
            }
            weapon?.let { w ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        w.name,
                        color = TextSub,
                        fontSize = 9.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    Text(" 精${w.reson}", color = Gold, fontSize = 9.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}