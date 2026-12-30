package dev.halim.shelfdroid.core.ui.components

import android.text.format.Formatter
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import dev.halim.shelfdroid.core.ui.R
import dev.halim.shelfdroid.download.DownloadRepo

/**
 * Asks whether a download may use mobile data, and says why it was held back. Closing it without a
 * choice queues nothing.
 */
@Composable
fun CellularDownloadDialog(
  prompt: DownloadRepo.CellularPrompt?,
  onDownloadOverMobileData: () -> Unit,
  onDecline: () -> Unit,
  onDismiss: () -> Unit,
) {
  if (prompt == null) return
  val context = LocalContext.current
  val size =
    if (prompt.totalBytes > 0) Formatter.formatShortFileSize(context, prompt.totalBytes) else null
  val text =
    when {
      prompt.waitsForWifi && size != null ->
        stringResource(R.string.mobile_data_wifi_only_text, prompt.title, size)
      prompt.waitsForWifi ->
        stringResource(R.string.mobile_data_wifi_only_text_no_size, prompt.title)
      size != null -> stringResource(R.string.mobile_data_ask_text, prompt.title, size)
      else -> stringResource(R.string.mobile_data_ask_text_no_size, prompt.title)
    }
  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(stringResource(R.string.mobile_data_title)) },
    text = { Text(text) },
    confirmButton = {
      TextButton(onClick = onDownloadOverMobileData) {
        Text(
          if (size != null) stringResource(R.string.mobile_data_download_over, size)
          else stringResource(R.string.mobile_data_download_over_no_size),
        )
      }
    },
    dismissButton = {
      TextButton(onClick = onDecline) {
        Text(
          stringResource(
            if (prompt.waitsForWifi) R.string.mobile_data_wait_for_wifi else R.string.cancel,
          ),
        )
      }
    },
  )
}
