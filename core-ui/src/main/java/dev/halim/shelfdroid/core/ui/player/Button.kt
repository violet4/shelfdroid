package dev.halim.shelfdroid.core.ui.player

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.halim.shelfdroid.core.PlayPauseControlState
import dev.halim.shelfdroid.core.R as CoreR
import dev.halim.shelfdroid.core.SeekControlsState
import dev.halim.shelfdroid.core.ui.Animations
import dev.halim.shelfdroid.core.ui.R
import dev.halim.shelfdroid.core.ui.components.MyIconButton
import dev.halim.shelfdroid.core.ui.mySharedBound
import dev.halim.shelfdroid.core.ui.preview.AnimatedPreviewWrapper
import dev.halim.shelfdroid.core.ui.preview.ShelfDroidPreview

@Composable
fun PlayPauseButton(
  onClick: () -> Unit,
  playPause: PlayPauseControlState,
  id: String,
  size: Int = 48,
) {
  val icon =
    if (playPause.showPlayIcon) painterResource(CoreR.drawable.play_arrow)
    else painterResource(CoreR.drawable.pause)
  val contentDescription =
    if (playPause.showPlayIcon) stringResource(CoreR.string.play)
    else stringResource(CoreR.string.pause)
  val contentSize = (size - 2 * (size / 6)).dp
  FilledTonalIconButton(
    modifier = Modifier.size(size.dp).mySharedBound(Animations.Companion.Player.playKey(id)),
    enabled = playPause.enabled,
    onClick = onClick,
  ) {
    Box(
      modifier = Modifier.size(contentSize),
      contentAlignment = Alignment.Center,
    ) {
      if (playPause.showLoadingIndicator) {
        CircularProgressIndicator(
          modifier = Modifier.size(contentSize).padding(6.dp),
          color = LocalContentColor.current,
        )
      } else {
        Icon(
          modifier = Modifier.size(contentSize),
          painter = icon,
          contentDescription = contentDescription,
        )
      }
    }
  }
}

/** A circular jump arrow with the number of seconds on it; a long press edits the interval. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun JumpButton(
  painter: Painter,
  seconds: Int,
  contentDescription: String,
  enabled: Boolean,
  size: Int,
  modifier: Modifier = Modifier,
  tonal: Boolean = false,
  onLongClick: (() -> Unit)? = null,
  onLongClickLabel: String? = null,
  onClick: () -> Unit,
) {
  Box(
    modifier =
      modifier
        .size(size.dp)
        .clip(CircleShape)
        .then(
          if (tonal) Modifier.background(MaterialTheme.colorScheme.secondaryContainer)
          else Modifier,
        )
        .alpha(if (enabled) 1f else 0.38f)
        .combinedClickable(
          enabled = enabled || onLongClick != null,
          role = Role.Button,
          onClickLabel = contentDescription,
          onLongClickLabel = onLongClickLabel,
          onLongClick = onLongClick,
          onClick = { if (enabled) onClick() },
        ),
    contentAlignment = Alignment.Center,
  ) {
    CompositionLocalProvider(
      LocalContentColor provides
        if (tonal) MaterialTheme.colorScheme.onSecondaryContainer else LocalContentColor.current,
    ) {
      Icon(
        painter = painter,
        contentDescription = contentDescription,
        modifier = Modifier.size((size * 2 / 3).dp),
      )
      if (seconds > 0)
        Text(text = seconds.toString(), fontSize = 10.sp, fontWeight = FontWeight.Bold)
    }
  }
}

/** A small tonal circle for next/previous; a long press runs [onLongClick] when given. */
@Composable
fun SideButton(
  painter: Painter,
  contentDescription: String,
  enabled: Boolean = true,
  onLongClick: (() -> Unit)? = null,
  onLongClickLabel: String? = null,
  onClick: () -> Unit,
) {
  JumpButton(
    painter = painter,
    seconds = 0,
    contentDescription = contentDescription,
    enabled = enabled,
    size = 48,
    tonal = true,
    onLongClick = onLongClick,
    onLongClickLabel = onLongClickLabel,
    onClick = onClick,
  )
}

@Composable
fun SeekBackButton(
  onClick: () -> Unit,
  state: SeekControlsState,
  id: String,
  size: Int = 48,
  seconds: Int = 0,
  tonal: Boolean = false,
  onLongClick: (() -> Unit)? = null,
) {
  if (seconds > 0 || tonal) {
    JumpButton(
      painter =
        painterResource(if (seconds > 0) R.drawable.jump_back else CoreR.drawable.fast_rewind),
      seconds = seconds,
      contentDescription = stringResource(CoreR.string.seek_back),
      enabled = state.seekBackEnabled,
      size = size,
      tonal = tonal,
      modifier = Modifier.mySharedBound(Animations.Companion.Player.seekBackKey(id)),
      onLongClick = onLongClick,
      onClick = onClick,
    )
    return
  }
  MyIconButton(
    modifier = Modifier.mySharedBound(Animations.Companion.Player.seekBackKey(id)),
    painter = painterResource(CoreR.drawable.fast_rewind),
    size = size,
    contentDescription = stringResource(CoreR.string.seek_back),
    onClick = { onClick() },
    enabled = state.seekBackEnabled,
  )
}

@Composable
fun SeekForwardButton(
  onClick: () -> Unit,
  state: SeekControlsState,
  id: String,
  size: Int = 48,
  seconds: Int = 0,
  tonal: Boolean = false,
  onLongClick: (() -> Unit)? = null,
) {
  if (seconds > 0 || tonal) {
    JumpButton(
      painter =
        painterResource(if (seconds > 0) R.drawable.jump_forward else CoreR.drawable.fast_forward),
      seconds = seconds,
      contentDescription = stringResource(CoreR.string.seek_forward),
      enabled = state.seekForwardEnabled,
      size = size,
      tonal = tonal,
      modifier = Modifier.mySharedBound(Animations.Companion.Player.seekForwardKey(id)),
      onLongClick = onLongClick,
      onClick = onClick,
    )
    return
  }
  MyIconButton(
    modifier = Modifier.mySharedBound(Animations.Companion.Player.seekForwardKey(id)),
    painter = painterResource(CoreR.drawable.fast_forward),
    size = size,
    contentDescription = stringResource(CoreR.string.seek_forward),
    onClick = { onClick() },
    enabled = state.seekForwardEnabled,
  )
}

@ShelfDroidPreview
@Composable
fun PlayPauseButtonLargePreview() {
  AnimatedPreviewWrapper(
    dynamicColor = false,
    content = {
      Column {
        Row {
          PlayPauseButton({}, PlayPauseControlState(enabled = true), "1", 72)
          PlayPauseButton(
            {},
            PlayPauseControlState(enabled = true, showPlayIcon = false),
            "2",
            72,
          )
          PlayPauseButton(
            {},
            PlayPauseControlState(enabled = false, showPlayIcon = true),
            "3",
            72,
          )
          PlayPauseButton(
            {},
            PlayPauseControlState(
              enabled = true,
              showPlayIcon = false,
              showLoadingIndicator = true,
            ),
            "4",
            72,
          )
        }
        Row {
          PlayPauseButton({}, PlayPauseControlState(enabled = true), "5")
          PlayPauseButton({}, PlayPauseControlState(enabled = true, showPlayIcon = false), "6")
          PlayPauseButton({}, PlayPauseControlState(enabled = false, showPlayIcon = true), "7")
          PlayPauseButton(
            {},
            PlayPauseControlState(
              enabled = true,
              showPlayIcon = false,
              showLoadingIndicator = true,
            ),
            "8",
          )
        }
      }
    },
  )
}
