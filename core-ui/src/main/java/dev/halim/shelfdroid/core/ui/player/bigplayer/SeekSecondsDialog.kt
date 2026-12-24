package dev.halim.shelfdroid.core.ui.player.bigplayer

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.ui.unit.dp
import dev.halim.shelfdroid.core.ui.R

/** Edits both seek intervals, opened by a long press on either jump arrow. */
@Composable
fun SeekSecondsDialog(
  backSeconds: Int,
  forwardSeconds: Int,
  onConfirm: (back: Int, forward: Int) -> Unit,
  onDismiss: () -> Unit,
) {
  var back by remember(backSeconds) { mutableStateOf(backSeconds.toString()) }
  var forward by remember(forwardSeconds) { mutableStateOf(forwardSeconds.toString()) }
  val backValue = back.toIntOrNull() ?: 0
  val forwardValue = forward.toIntOrNull() ?: 0
  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(stringResource(R.string.seek_seconds)) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SecondsField(stringResource(R.string.seek_back_interval), back, ImeAction.Next) {
          back = it
        }
        SecondsField(stringResource(R.string.seek_forward_interval), forward, ImeAction.Done) {
          forward = it
        }
      }
    },
    confirmButton = {
      TextButton(
        enabled = backValue > 0 && forwardValue > 0,
        onClick = { onConfirm(backValue, forwardValue) },
      ) {
        Text(stringResource(R.string.save))
      }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
  )
}

@Composable
private fun SecondsField(
  label: String,
  value: String,
  imeAction: ImeAction,
  onChange: (String) -> Unit,
) {
  OutlinedTextField(
    value = value,
    onValueChange = { onChange(it.filter(Char::isDigit).take(3)) },
    label = { Text(label) },
    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = imeAction),
    singleLine = true,
  )
}
