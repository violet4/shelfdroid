package dev.halim.shelfdroid.core.ui.screen.downloads

import android.text.format.Formatter
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.halim.shelfdroid.core.ui.R
import dev.halim.shelfdroid.download.storage.DownloadedFile

/** Every file ShelfDroid saved on this device, grouped by book or podcast, with sizes. */
@Composable
fun DownloadsScreen(viewModel: DownloadsViewModel = hiltViewModel()) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val context = LocalContext.current
  fun size(bytes: Long) = Formatter.formatShortFileSize(context, bytes)
  var pendingDelete by remember { mutableStateOf<List<DownloadedFile>?>(null) }

  Column(modifier = Modifier.fillMaxSize()) {
    Text(
      text = stringResource(R.string.downloads),
      style = MaterialTheme.typography.headlineMedium,
      modifier = Modifier.padding(16.dp),
    )
    Text(
      text =
        if (uiState.loading) stringResource(R.string.loading)
        else stringResource(R.string.downloads_summary, uiState.fileCount, size(uiState.totalBytes)),
      style = MaterialTheme.typography.bodyMedium,
      modifier = Modifier.padding(horizontal = 16.dp),
    )
    if (!uiState.loading && uiState.groups.isEmpty()) {
      Text(
        text = stringResource(R.string.downloads_empty),
        modifier = Modifier.padding(16.dp),
      )
    }
    LazyColumn(modifier = Modifier.weight(1f)) {
      uiState.groups.forEach { group ->
        item(key = "group-${group.isBook}-${group.name}") {
          HorizontalDivider()
          Row(
            modifier = Modifier.fillMaxWidth().padding(start = 16.dp, top = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(group.name, style = MaterialTheme.typography.titleMedium)
              Text(
                stringResource(
                  if (group.isBook) R.string.downloads_book_summary
                  else R.string.downloads_podcast_summary,
                  group.files.size,
                  size(group.sizeBytes),
                ),
                style = MaterialTheme.typography.bodySmall,
              )
            }
            IconButton(onClick = { pendingDelete = group.files }) {
              Icon(
                painterResource(R.drawable.delete),
                contentDescription = stringResource(R.string.downloads_delete_all, group.name),
              )
            }
          }
        }
        items(group.files, key = { it.uri.toString() }) { file ->
          Row(
            modifier = Modifier.fillMaxWidth().padding(start = 32.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = file.filename,
              style = MaterialTheme.typography.bodyMedium,
              modifier = Modifier.weight(1f),
            )
            Text(size(file.sizeBytes), style = MaterialTheme.typography.bodySmall)
            IconButton(onClick = { pendingDelete = listOf(file) }) {
              Icon(
                painterResource(R.drawable.delete),
                contentDescription = stringResource(R.string.downloads_delete_one, file.filename),
              )
            }
          }
        }
      }
    }
  }

  pendingDelete?.let { files ->
    AlertDialog(
      onDismissRequest = { pendingDelete = null },
      title = { Text(stringResource(R.string.downloads_delete_title, files.size)) },
      text = { Text(stringResource(R.string.downloads_delete_text, size(files.sumOf { it.sizeBytes }))) },
      confirmButton = {
        TextButton(
          onClick = {
            viewModel.delete(files)
            pendingDelete = null
          }
        ) {
          Text(stringResource(R.string.delete))
        }
      },
      dismissButton = {
        TextButton(onClick = { pendingDelete = null }) { Text(stringResource(R.string.cancel)) }
      },
    )
  }
}
