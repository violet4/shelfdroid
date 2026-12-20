package dev.halim.shelfdroid.core.ui.screen.recent

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.halim.shelfdroid.core.data.download.ItemDownload
import dev.halim.shelfdroid.core.data.download.ItemDownloadRepository
import dev.halim.shelfdroid.core.data.screen.recent.RecentHistoryRepository
import dev.halim.shelfdroid.core.data.screen.recent.RecentItem
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class RecentHistoryUiState(
  val loading: Boolean = true,
  val items: List<RecentItem> = emptyList(),
  /** Download state per row, keyed by [historyKey]. */
  val downloads: Map<String, ItemDownload> = emptyMap(),
)

fun RecentItem.historyKey(): String = "$itemId/${episodeId.orEmpty()}"

/**
 * Loads the listening history once when the screen opens, then re-reads each row's download state
 * only when a download changes; no polling.
 */
@HiltViewModel
class RecentHistoryViewModel
@Inject
constructor(
  private val repository: RecentHistoryRepository,
  private val itemDownloads: ItemDownloadRepository,
) : ViewModel() {

  private val _uiState = MutableStateFlow(RecentHistoryUiState())
  val uiState: StateFlow<RecentHistoryUiState> = _uiState

  init {
    viewModelScope.launch {
      val items = withContext(Dispatchers.IO) { repository.recent() }
      _uiState.value = RecentHistoryUiState(loading = false, items = items)
      itemDownloads.changes.collect { refreshDownloads() }
    }
  }

  fun download(item: RecentItem) = act(item) { itemDownloads.download(it) }

  fun deleteDownload(item: RecentItem) = act(item) { itemDownloads.delete(it) }

  /** Removes the row from the list only; progress and downloaded files stay. */
  fun hide(item: RecentItem) {
    _uiState.value = _uiState.value.copy(items = _uiState.value.items - item)
    viewModelScope.launch(Dispatchers.IO) { repository.hide(item) }
  }

  private fun act(item: RecentItem, action: suspend (ItemDownload) -> Unit) {
    val download = _uiState.value.downloads[item.historyKey()] ?: return
    viewModelScope.launch(Dispatchers.IO) { action(download) }
  }

  private suspend fun refreshDownloads() {
    val items = _uiState.value.items
    val downloads =
      withContext(Dispatchers.IO) {
        items
          .mapNotNull { item ->
            itemDownloads.state(item.itemId, item.episodeId)?.let { item.historyKey() to it }
          }
          .toMap()
      }
    _uiState.value = _uiState.value.copy(downloads = downloads)
  }
}
