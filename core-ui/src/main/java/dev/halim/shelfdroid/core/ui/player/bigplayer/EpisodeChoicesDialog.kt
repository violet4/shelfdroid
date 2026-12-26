package dev.halim.shelfdroid.core.ui.player.bigplayer

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.halim.shelfdroid.core.EpisodeChoices
import dev.halim.shelfdroid.core.R as CoreR
import dev.halim.shelfdroid.core.playback.NumberedEpisode
import dev.halim.shelfdroid.core.ui.R

/**
 * Opened by a long press on next or previous: the episode that would play before, now and after, in
 * ascending episode number, and the setting that reverses the listening order. With the order
 * reversed, next is the lower episode, so the rows read next, current, previous.
 */
@Composable
fun EpisodeChoicesDialog(
  choices: EpisodeChoices,
  onPlay: (episodeId: String) -> Unit,
  onToggleOrder: () -> Unit,
  onDismiss: () -> Unit,
) {
  val neighbours = choices.neighbours
  val rows =
    if (choices.backwards) {
      listOf(
        R.string.episode_choice_next to neighbours.next,
        R.string.episode_choice_current to neighbours.current,
        R.string.episode_choice_previous to neighbours.previous,
      )
    } else {
      listOf(
        R.string.episode_choice_previous to neighbours.previous,
        R.string.episode_choice_current to neighbours.current,
        R.string.episode_choice_next to neighbours.next,
      )
    }
  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(stringResource(R.string.episode_choices)) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        rows.forEach { (label, episode) ->
          EpisodeRow(
            stringResource(label),
            episode,
            isCurrent = label == R.string.episode_choice_current,
            onPlay,
          )
        }
        Row(
          modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(stringResource(R.string.listen_backwards))
            Text(
              text =
                stringResource(
                  if (choices.backwards) R.string.listen_backwards_on
                  else R.string.listen_backwards_off,
                ),
              style = MaterialTheme.typography.bodySmall,
            )
          }
          Switch(checked = choices.backwards, onCheckedChange = { onToggleOrder() })
        }
      }
    },
    confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.close)) } },
  )
}

@Composable
private fun EpisodeRow(
  label: String,
  episode: NumberedEpisode?,
  isCurrent: Boolean,
  onPlay: (String) -> Unit,
) {
  val playable = episode != null && !isCurrent
  Row(
    modifier =
      Modifier.fillMaxWidth().let {
        if (playable) it.clickable(role = Role.Button) { onPlay(episode!!.id) } else it
      },
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Column(modifier = Modifier.weight(1f)) {
      Text(label, style = MaterialTheme.typography.labelMedium)
      Text(
        text =
          episode?.let { "${it.number}  ${it.title}" } ?: stringResource(R.string.episode_none),
        style = MaterialTheme.typography.bodyMedium,
        fontWeight = if (isCurrent) FontWeight.Bold else null,
      )
    }
    // A playable row shows the play arrow, so it reads as a button and not as plain text.
    if (playable) {
      Icon(
        painter = painterResource(CoreR.drawable.play_arrow),
        contentDescription = stringResource(CoreR.string.play),
      )
    }
  }
}
