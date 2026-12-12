package cn.local.waves.ui.wiki

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cn.local.waves.core.Graph
import cn.local.waves.data.KuroException
import cn.local.waves.data.WikiEntryDetail
import cn.local.waves.data.WikiEntryItem
import cn.local.waves.data.WikiNode
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

data class WikiUi(
    val loading: Boolean = false,
    val error: String? = null,
    val tree: List<WikiNode> = emptyList(),
    val page: List<WikiEntryItem> = emptyList(),
    val entry: WikiEntryDetail? = null,
)

class WikiViewModel : ViewModel() {
    var ui by mutableStateOf(WikiUi())
        private set

    fun loadTree(force: Boolean = false) {
        viewModelScope.launch {
            ui = ui.copy(loading = true, error = null)
            try {
                ui = ui.copy(loading = false, tree = Graph.kuro.wikiTree(force))
            } catch (e: CancellationException) {
                throw e
            } catch (e: KuroException) {
                ui = ui.copy(loading = false, error = e.message)
            }
        }
    }

    fun loadPage(nodeId: String, force: Boolean = false) {
        viewModelScope.launch {
            ui = ui.copy(loading = true, error = null, page = emptyList())
            try {
                ui = ui.copy(loading = false, page = Graph.kuro.wikiPage(nodeId, force))
            } catch (e: CancellationException) {
                throw e
            } catch (e: KuroException) {
                ui = ui.copy(loading = false, error = e.message)
            }
        }
    }

    fun loadEntry(entryId: String) {
        viewModelScope.launch {
            ui = ui.copy(loading = true, error = null, entry = null)
            try {
                ui = ui.copy(loading = false, entry = Graph.kuro.wikiEntry(entryId))
            } catch (e: CancellationException) {
                throw e
            } catch (e: KuroException) {
                ui = ui.copy(loading = false, error = e.message)
            }
        }
    }
}
