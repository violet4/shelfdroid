package dev.halim.shelfdroid.core.ui.screen.recent

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.halim.shelfdroid.core.DownloadState
import dev.halim.shelfdroid.core.data.screen.recent.RecentItem
import dev.halim.shelfdroid.core.ui.R
import dev.halim.shelfdroid.core.ui.components.CoverNoAnimation
import dev.halim.shelfdroid.core.ui.components.DownloadButton

/** Books and episodes in the order they were last listened to; tap one to pick it back up. */
@Composable
fun RecentHistoryScreen(
  onPlay: (RecentItem) -> Unit,
  viewModel: RecentHistoryViewModel = hiltViewModel(),
) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val snackbarHostState = remember { SnackbarHostState() }
  Column(modifier = Modifier.fillMaxSize()) {
    Text(
      text = stringResource(R.string.recent_history),
      style = MaterialTheme.typography.headlineMedium,
      modifier = Modifier.padding(16.dp),
    )
    if (!uiState.loading && uiState.items.isEmpty()) {
      Text(stringResource(R.string.recent_history_empty), modifier = Modifier.padding(16.dp))
    }
    LazyColumn(modifier = Modifier.weight(1f)) {
      items(uiState.items, key = { it.historyKey() }) { item ->
        RecentRow(
          item = item,
          downloadState = uiState.downloads[item.historyKey()]?.state,
          snackbarHostState = snackbarHostState,
          onClick = { onPlay(item) },
          onDownload = { viewModel.download(item) },
          onDeleteDownload = { viewModel.deleteDownload(item) },
        )
        HorizontalDivider()
      }
    }
    SnackbarHost(hostState = snackbarHostState)
  }
}

@Composable
private fun RecentRow(
  item: RecentItem,
  downloadState: DownloadState?,
  snackbarHostState: SnackbarHostState,
  onClick: () -> Unit,
  onDownload: () -> Unit,
  onDeleteDownload: () -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(12.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    CoverNoAnimation(modifier = Modifier.height(56.dp), coverUrl = item.cover)
    Column(modifier = Modifier.weight(1f).padding(start = 12.dp)) {
      Text(
        item.title,
        style = MaterialTheme.typography.titleMedium,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
      )
      Text(
        item.subtitle,
        style = MaterialTheme.typography.bodySmall,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      if (!item.isFinished) {
        LinearProgressIndicator(
          progress = { item.progress.coerceIn(0f, 1f) },
          modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
        )
      }
    }
    if (downloadState != null) {
      DownloadButton(
        downloadState = downloadState,
        snackbarHostState = snackbarHostState,
        onDownloadClicked = onDownload,
        onDeleteDownloadClicked = onDeleteDownload,
      )
    }
  }
}
