package cn.local.waves.ui.news

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cn.local.waves.core.Graph
import cn.local.waves.data.KuroException
import cn.local.waves.data.NewsDetail
import cn.local.waves.data.NewsItem
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

enum class NewsTab(val label: String, val eventType: String?) {
    EVENT("活动", "1"),
    INFO("资讯", "2"),
    NOTICE("公告", "3"),
    BBS("官方", null),
}

data class NewsUi(
    val loading: Boolean = false,
    val error: String? = null,
    val tab: NewsTab = NewsTab.NOTICE,
    val items: List<NewsItem> = emptyList(),
)

class NewsViewModel : ViewModel() {
    var ui by mutableStateOf(NewsUi())
        private set

    fun load(tab: NewsTab = ui.tab, force: Boolean = false) {
        viewModelScope.launch {
            ui = ui.copy(loading = true, error = null, tab = tab)
            try {
                val items = if (tab == NewsTab.BBS) {
                    Graph.kuro.officialBbs(force)
                } else {
                    Graph.kuro.newsList(tab.eventType, force)
                }
                ui = ui.copy(loading = false, items = items)
            } catch (e: CancellationException) {
                throw e
            } catch (e: KuroException) {
                ui = ui.copy(loading = false, error = e.message)
            } catch (e: Exception) {
                ui = ui.copy(loading = false, error = e.message ?: "加载失败")
            }
        }
    }
}

data class NewsDetailUi(
    val loading: Boolean = false,
    val error: String? = null,
    val detail: NewsDetail? = null,
)

class NewsDetailViewModel : ViewModel() {
    var ui by mutableStateOf(NewsDetailUi())
        private set

    fun load(postId: String) {
        viewModelScope.launch {
            ui = NewsDetailUi(loading = true)
            try {
                ui = NewsDetailUi(detail = Graph.kuro.newsDetail(postId))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                ui = NewsDetailUi(error = e.message ?: "加载失败")
            }
        }
    }
}
