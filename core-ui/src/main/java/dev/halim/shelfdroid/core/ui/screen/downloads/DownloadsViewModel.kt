package dev.halim.shelfdroid.core.ui.screen.downloads

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.halim.shelfdroid.download.storage.DownloadedFile
import dev.halim.shelfdroid.download.storage.DownloadedFilesCatalog
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** The files of one book or podcast. */
data class DownloadGroup(val isBook: Boolean, val name: String, val files: List<DownloadedFile>) {
  val sizeBytes: Long = files.sumOf { it.sizeBytes }
}

data class DownloadsUiState(val loading: Boolean = true, val groups: List<DownloadGroup> = emptyList()) {
  val totalBytes: Long = groups.sumOf { it.sizeBytes }
  val fileCount: Int = groups.sumOf { it.files.size }
}

@HiltViewModel
class DownloadsViewModel @Inject constructor(private val catalog: DownloadedFilesCatalog) :
  ViewModel() {

  private val _uiState = MutableStateFlow(DownloadsUiState())
  val uiState: StateFlow<DownloadsUiState> = _uiState

  init {
    refresh()
  }

  fun refresh() {
    viewModelScope.launch {
      val groups =
        catalog
          .list()
          .groupBy { it.isBook to it.folder }
          .map { (key, files) -> DownloadGroup(key.first, key.second, files.sortedBy { it.filename }) }
          .sortedByDescending { it.sizeBytes }
      _uiState.update { DownloadsUiState(loading = false, groups = groups) }
    }
  }

  fun delete(files: List<DownloadedFile>) {
    viewModelScope.launch {
      catalog.delete(files)
      refresh()
    }
  }
}
