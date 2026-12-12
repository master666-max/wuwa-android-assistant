package cn.local.waves.ui.diag

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cn.local.waves.core.Graph
import cn.local.waves.core.Share
import cn.local.waves.data.RawRow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class DiagUi(
    val loading: Boolean = false,
    val endpoints: List<Pair<String, Int>> = emptyList(),
    val selected: String? = null,
    val rows: List<RawRow> = emptyList(),
    val detail: RawRow? = null,
)

class DiagViewModel : ViewModel() {
    var ui by mutableStateOf(DiagUi())
        private set

    fun refresh() {
        viewModelScope.launch {
            ui = ui.copy(loading = true)
            val endpoints = withContext(Dispatchers.IO) { Graph.raw.endpoints() }
            ui = ui.copy(loading = false, endpoints = endpoints)
        }
    }

    fun select(endpoint: String) {
        viewModelScope.launch {
            val rows = withContext(Dispatchers.IO) { Graph.raw.forEndpoint(endpoint) }
            ui = ui.copy(selected = endpoint, rows = rows, detail = null)
        }
    }

    fun open(row: RawRow) {
        ui = ui.copy(detail = row)
    }

    fun closeDetail() {
        ui = ui.copy(detail = null)
    }

    fun export(context: Context, row: RawRow) {
        viewModelScope.launch {
            val file = withContext(Dispatchers.IO) {
                val dir = Share.shareDir(context)
                val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.getDefault()).format(Date(row.ts))
                val name = "diag_${stamp}_${row.endpoint.substringAfterLast('/').replace('/', '_')}.json"
                File(dir, name).apply { writeText(Graph.raw.export(row)) }
            }
            Share.shareText(context, file, "接口原始响应")
        }
    }

    fun clear() {
        viewModelScope.launch {
            withContext(Dispatchers.IO) { Graph.raw.clear() }
            ui = DiagUi()
        }
    }
}
