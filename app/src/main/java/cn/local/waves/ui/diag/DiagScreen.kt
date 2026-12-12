package cn.local.waves.ui.diag

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.viewmodel.compose.viewModel
import cn.local.waves.data.RawRow
import cn.local.waves.ui.common.EmptyPane
import cn.local.waves.ui.common.GhostButton
import cn.local.waves.ui.common.PanelCard
import cn.local.waves.ui.common.Tag
import cn.local.waves.ui.common.WavesBackdrop
import cn.local.waves.ui.common.WavesTopBar
import cn.local.waves.ui.theme.Accent
import cn.local.waves.ui.theme.Stroke
import cn.local.waves.ui.theme.TextDim
import cn.local.waves.ui.theme.TextMain
import cn.local.waves.ui.theme.TextSub
import cn.local.waves.ui.theme.Tile
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun DiagScreen(onBack: () -> Unit, vm: DiagViewModel = viewModel()) {
    LaunchedEffect(Unit) { vm.refresh() }
    val ui = vm.ui

    WavesBackdrop {
        Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
            WavesTopBar(
                title = "诊断",
                en = "RAW RESPONSES",
                onBack = onBack,
                actions = {
                    IconButton(onClick = { vm.refresh() }) {
                        Icon(Icons.Filled.Refresh, contentDescription = "刷新", tint = Accent)
                    }
                    IconButton(onClick = { vm.clear() }) {
                        Icon(Icons.Filled.Delete, contentDescription = "清空", tint = TextSub)
                    }
                },
            )
            Text(
                "接口原始响应（已脱敏），用于修正字段猜测",
                color = TextDim,
                fontSize = 11.sp,
                modifier = Modifier.padding(start = 2.dp, bottom = 8.dp),
            )

            if (ui.endpoints.isEmpty()) {
                EmptyPane("还没有记录。任何一次接口调用都会在这里留下脱敏后的原始响应。")
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    contentPadding = PaddingValues(bottom = 28.dp),
                ) {
                    items(ui.endpoints, key = { it.first }) { (endpoint, count) ->
                        val selected = ui.selected == endpoint
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(CutCornerShape(topEnd = 10.dp))
                                .background(if (selected) Tile else Tile.copy(alpha = 0.5f))
                                .then(
                                    if (selected) Modifier.background(Accent.copy(alpha = 0.06f))
                                    else Modifier,
                                )
                                .clickable(role = Role.Button) { vm.select(endpoint) }
                                .padding(12.dp),
                        ) {
                            Text(
                                endpoint,
                                color = if (selected) Accent else TextMain,
                                fontSize = 12.sp,
                                modifier = Modifier.weight(1f),
                                maxLines = 2,
                            )
                            Text("$count 条", color = TextDim, fontSize = 10.sp)
                        }
                    }

                    ui.selected?.let { endpoint ->
                        item {
                            Text(
                                "$endpoint 的记录",
                                color = Accent,
                                fontSize = 10.sp,
                                letterSpacing = 1.sp,
                                modifier = Modifier.padding(top = 10.dp, start = 2.dp),
                            )
                        }
                        items(ui.rows, key = { it.id }) { row ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(role = Role.Button) { vm.open(row) }
                                    .padding(vertical = 9.dp, horizontal = 2.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    SimpleDateFormat("MM-dd HH:mm:ss", Locale.getDefault()).format(Date(row.ts)),
                                    color = TextDim,
                                    fontSize = 11.sp,
                                    fontFamily = cn.local.waves.ui.theme.MonoFont,
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Tag("HTTP ${row.httpStatus}", color = if (row.httpStatus == 200) TextSub else Accent)
                                    Tag("code ${row.code}", color = if (row.code == 0 || row.code == 200) TextSub else Accent)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    ui.detail?.let { row ->
        val context = androidx.compose.ui.platform.LocalContext.current
        DetailDialog(
            row = row,
            onDismiss = { vm.closeDetail() },
            onExport = { vm.export(context, row) },
        )
    }
}

@Composable
private fun DetailDialog(row: RawRow, onDismiss: () -> Unit, onExport: () -> Unit) {
    Dialog(onDismissRequest = onDismiss) {
        PanelCard(title = row.endpoint, en = "PAYLOAD") {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Tag("HTTP ${row.httpStatus}", color = TextSub)
                    Tag("code ${row.code}", color = TextSub)
                }
                Text(
                    row.payload,
                    color = TextMain,
                    fontSize = 11.sp,
                    fontFamily = cn.local.waves.ui.theme.MonoFont,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GhostButton("关闭", onDismiss, Modifier.weight(1f))
                GhostButton("导出", onExport, Modifier.weight(1f))
            }
        }
    }
}