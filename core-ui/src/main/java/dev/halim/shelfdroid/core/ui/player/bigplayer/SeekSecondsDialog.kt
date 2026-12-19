package dev.halim.shelfdroid.core.ui.player.bigplayer

import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import dev.halim.shelfdroid.core.ui.R

/** Edits the seek back or forward interval, opened by a long press on the jump arrow. */
@Composable
fun SeekSecondsDialog(
  forward: Boolean,
  current: Int,
  onConfirm: (Int) -> Unit,
  onDismiss: () -> Unit,
) {
  var text by remember(current) { mutableStateOf(current.toString()) }
  val title = stringResource(
      if (forward) R.string.seek_forward_interval else R.string.seek_back_interval
    )
  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(title) },
    text = {
      OutlinedTextField(
        value = text,
        onValueChange = { value -> text = value.filter { it.isDigit() }.take(3) },
        label = { Text(stringResource(R.string.seek_seconds)) },
        keyboardOptions =
          KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
        singleLine = true,
      )
    },
    confirmButton = {
      TextButton(
        enabled = (text.toIntOrNull() ?: 0) > 0,
        onClick = { text.toIntOrNull()?.let(onConfirm) },
      ) {
        Text(stringResource(R.string.save))
      }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
  )
}
