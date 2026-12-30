package dev.halim.shelfdroid.core.ui.player

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.halim.shelfdroid.core.data.download.ItemDownload
import dev.halim.shelfdroid.core.data.download.ItemDownloadRepository
import dev.halim.shelfdroid.core.ui.components.DownloadButton
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Download control for the book or episode on the Current page. */
@Composable
fun ItemDownloadButton(
  itemId: String,
  episodeId: String,
  snackbarHostState: SnackbarHostState,
  viewModel: ItemDownloadViewModel = hiltViewModel(),
) {
  LaunchedEffect(itemId, episodeId) { viewModel.show(itemId, episodeId.takeIf { it.isNotBlank() }) }
  val download by viewModel.download.collectAsStateWithLifecycle()
  download?.let {
    DownloadButton(
      downloadState = it.state,
      snackbarHostState = snackbarHostState,
      onDownloadClicked = viewModel::download,
      onDeleteDownloadClicked = viewModel::deleteDownload,
    )
  }
}

/** Tracks the download state of one item, re-reading it only when a download changes. */
@HiltViewModel
class ItemDownloadViewModel @Inject constructor(private val repository: ItemDownloadRepository) :
  ViewModel() {

  private val target = MutableStateFlow<Pair<String, String?>?>(null)

  @OptIn(ExperimentalCoroutinesApi::class)
  val download: StateFlow<ItemDownload?> =
    target
      .flatMapLatest { target ->
        if (target == null) flowOf(null)
        else
          repository.changes.map {
            withContext(Dispatchers.IO) { repository.state(target.first, target.second) }
          }
      }
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

  fun show(itemId: String, episodeId: String?) {
    target.value = itemId to episodeId
  }

  fun download() = act { repository.download(it) }

  fun deleteDownload() = act { repository.delete(it) }

  private fun act(action: suspend (ItemDownload) -> Unit) {
    val current = download.value ?: return
    viewModelScope.launch(Dispatchers.IO) { action(current) }
  }
}
