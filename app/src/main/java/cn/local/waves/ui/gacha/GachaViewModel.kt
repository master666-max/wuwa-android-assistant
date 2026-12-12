package cn.local.waves.ui.gacha

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cn.local.waves.core.Graph
import cn.local.waves.data.GachaRecord
import cn.local.waves.data.GachaStats
import cn.local.waves.data.GachaStatsCalculator
import cn.local.waves.data.GachaUrlParser
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val PAGE_SIZE = 500

data class GachaUi(
    val records: List<GachaRecord> = emptyList(),
    val stats: GachaStats? = null,
    val loading: Boolean = false,
    val error: String? = null,
    val progress: String? = null,
    val message: String? = null,
    val hasMore: Boolean = false,
)

class GachaViewModel : ViewModel() {
    var ui by mutableStateOf(GachaUi())
        private set

    fun reload(uid: String) {
        viewModelScope.launch {
            val records = withContext(Dispatchers.IO) { Graph.gachaStore.load(uid, PAGE_SIZE, 0) }
            val total = withContext(Dispatchers.IO) { Graph.gachaStore.count(uid) }
            ui = ui.copy(
                records = records,
                stats = withContext(Dispatchers.Default) { GachaStatsCalculator.compute(records) },
                loading = false,
                progress = null,
                hasMore = total > records.size,
            )
        }
    }

    fun loadMore(uid: String) {
        if (ui.loading) return
        viewModelScope.launch {
            ui = ui.copy(loading = true)
            val next = withContext(Dispatchers.IO) {
                Graph.gachaStore.load(uid, PAGE_SIZE, ui.records.size)
            }
            val merged = ui.records + next
            ui = ui.copy(
                records = merged,
                stats = withContext(Dispatchers.Default) { GachaStatsCalculator.compute(merged) },
                loading = false,
                hasMore = next.size == PAGE_SIZE,
            )
        }
    }

    fun import(raw: String, uid: String) {
        if (ui.loading) return
        val params = GachaUrlParser.parse(raw, fallbackPlayerId = uid)
        if (params == null) {
            ui = ui.copy(error = "链接里缺少 player_id 或 record_id", progress = null)
            return
        }
        ui = ui.copy(loading = true, error = null, message = null, progress = "准备抓取…")
        viewModelScope.launch {
            try {
                val result = Graph.gachaApi.fetch(params) { done, pool ->
                    viewModelScope.launch(Dispatchers.Main) {
                        ui = ui.copy(progress = "抓取 $done/13 · ${pool.displayName}")
                    }
                }
                if (result.records.isEmpty()) {
                    ui = ui.copy(
                        loading = false,
                        progress = null,
                        error = result.error ?: "没有拿到抽卡记录",
                    )
                    return@launch
                }
                val outcome = withContext(Dispatchers.IO) { Graph.gachaStore.insertAll(uid, result.records) }
                reload(uid)
                val parts = buildList {
                    add("新增 ${outcome.inserted} 条")
                    if (outcome.skipped > 0) add("重复 ${outcome.skipped} 条已忽略")
                    if (result.failedPools.isNotEmpty()) add("失败卡池 ${result.failedPools.size} 个")
                }
                ui = ui.copy(
                    loading = false,
                    progress = null,
                    message = parts.joinToString("，"),
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                ui = ui.copy(loading = false, progress = null, error = e.message ?: "抓取失败")
            }
        }
    }

    fun clear(uid: String) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) { Graph.gachaStore.clear(uid) }
            ui = GachaUi()
        }
    }
}
