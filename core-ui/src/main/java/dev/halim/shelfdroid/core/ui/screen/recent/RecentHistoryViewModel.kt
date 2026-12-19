package dev.halim.shelfdroid.core.ui.screen.recent

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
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
)

/** Loads the listening history once when the screen opens; no polling. */
@HiltViewModel
class RecentHistoryViewModel @Inject constructor(private val repository: RecentHistoryRepository) :
  ViewModel() {

  private val _uiState = MutableStateFlow(RecentHistoryUiState())
  val uiState: StateFlow<RecentHistoryUiState> = _uiState

  init {
    viewModelScope.launch {
      val items = withContext(Dispatchers.IO) { repository.recent() }
      _uiState.value = RecentHistoryUiState(loading = false, items = items)
    }
  }
}
