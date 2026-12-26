@file:OptIn(ExperimentalMaterial3Api::class)

package dev.halim.shelfdroid.core.ui.player.bigplayer

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberSliderState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.input.pointer.util.addPointerInputChange
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import dev.halim.shelfdroid.core.AdvancedControl
import dev.halim.shelfdroid.core.ChapterPosition
import dev.halim.shelfdroid.core.EpisodeChoices
import dev.halim.shelfdroid.core.PlayPauseControlState
import dev.halim.shelfdroid.core.PlaybackProgress
import dev.halim.shelfdroid.core.PlayerBookmark
import dev.halim.shelfdroid.core.PlayerChapter
import dev.halim.shelfdroid.core.R as CoreR
import dev.halim.shelfdroid.core.SeekControlsState
import dev.halim.shelfdroid.core.extensions.formatChapterTime
import dev.halim.shelfdroid.core.prefs.ChapterTimeDisplay
import dev.halim.shelfdroid.core.ui.Animations
import dev.halim.shelfdroid.core.ui.R
import dev.halim.shelfdroid.core.ui.components.AutoSizeText
import dev.halim.shelfdroid.core.ui.components.Cover
import dev.halim.shelfdroid.core.ui.components.MyIconButton
import dev.halim.shelfdroid.core.ui.extensions.toSpeedText
import dev.halim.shelfdroid.core.ui.mySharedBound
import dev.halim.shelfdroid.core.ui.player.PlayPauseButton
import dev.halim.shelfdroid.core.ui.player.PlayerEvent
import dev.halim.shelfdroid.core.ui.player.SeekBackButton
import dev.halim.shelfdroid.core.ui.player.SeekForwardButton
import dev.halim.shelfdroid.core.ui.player.SideButton
import dev.halim.shelfdroid.core.ui.preview.AnimatedPreviewWrapper
import dev.halim.shelfdroid.core.ui.preview.Defaults
import dev.halim.shelfdroid.core.ui.preview.ShelfDroidPreview
import kotlinx.coroutines.launch

@Composable
fun BigPlayerContent(
  id: String = "",
  isBook: Boolean = true,
  author: String = Defaults.BOOK_AUTHOR,
  title: String = Defaults.BOOK_TITLE,
  episodeNumber: String = "",
  cover: String = "",
  onCoverClick: (() -> Unit)? = null,
  progress: PlaybackProgress = PlaybackProgress(),
  advancedControl: AdvancedControl = AdvancedControl(),
  chapters: List<PlayerChapter> = emptyList(),
  chapterTitleLine: Int = 2,
  chapterTimeDisplay: ChapterTimeDisplay = ChapterTimeDisplay.TimeRange,
  currentChapter: PlayerChapter? = PlayerChapter(),
  bookmarks: List<PlayerBookmark> = emptyList(),
  newBookmarkTime: PlayerBookmark = PlayerBookmark(),
  playPause: PlayPauseControlState = PlayPauseControlState(),
  seekControls: SeekControlsState = SeekControlsState(),
  seekBackSeconds: Int = 0,
  seekForwardSeconds: Int = 0,
  episodeChoices: EpisodeChoices? = null,
  download: @Composable () -> Unit = {},
  onSwipeUp: () -> Unit = {},
  onSwipeDownProgress: (Float) -> Unit = {},
  onSwipeDownEnd: (Float, Float) -> Unit = { _, _ -> },
  onSwipeDownCancel: () -> Unit = {},
  onEvent: (PlayerEvent) -> Unit = {},
) {
  var containerHeight by remember { mutableIntStateOf(0) }
  Column(
    modifier =
      Modifier.mySharedBound(Animations.Companion.Player.containerKey(id))
        .fillMaxSize()
        .onSizeChanged { containerHeight = it.height }
        .padding(16.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(4.dp, alignment = Alignment.Bottom),
  ) {
    Column(
      modifier =
        Modifier.fillMaxWidth().pointerInput(containerHeight) {
          val velocityTracker = VelocityTracker()
          fun progressForDistance(distance: Float): Float =
            if (containerHeight == 0) 0f else (distance / containerHeight).coerceIn(0f, 1f)

          var dragDistance = 0f
          var isDownwardDrag = false
          detectVerticalDragGestures(
            onDragStart = {
              dragDistance = 0f
              isDownwardDrag = false
              velocityTracker.resetTracking()
            },
            onDragEnd = {
              if (isDownwardDrag) {
                onSwipeDownEnd(
                  progressForDistance(dragDistance),
                  velocityTracker.calculateVelocity().y,
                )
              }
            },
            onDragCancel = {
              if (isDownwardDrag) onSwipeDownCancel()
            },
          ) { change, dragAmount ->
            velocityTracker.addPointerInputChange(change)
            if (isDownwardDrag) {
              dragDistance = (dragDistance + dragAmount).coerceAtLeast(0f)
              onSwipeDownProgress(progressForDistance(dragDistance))
            } else if (dragAmount > 0f) {
              isDownwardDrag = true
              dragDistance = dragAmount
              onSwipeDownProgress(progressForDistance(dragDistance))
            } else {
              onSwipeUp()
            }
            change.consume()
          }
        },
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      BasicPlayerContent(id, author, title, cover, episodeNumber, onCoverClick)
    }

    BookmarkAndChapter(
      isBook,
      chapters,
      currentChapter,
      chapterTitleLine,
      chapterTimeDisplay,
      bookmarks,
      newBookmarkTime,
      onEvent,
      advancedControl,
      download,
    )

    PlayerProgress(id, progress, seekControls, onEvent)
    BasicPlayerControl(
      playPause,
      seekControls,
      id,
      currentChapter,
      seekBackSeconds,
      seekForwardSeconds,
      canChooseEpisode = !isBook,
      onEvent = onEvent,
    )
    if (episodeChoices != null) {
      EpisodeChoicesDialog(
        choices = episodeChoices,
        onPlay = { onEvent(PlayerEvent.PlayEpisode(it)) },
        onToggleOrder = { onEvent(PlayerEvent.ToggleListenOrder) },
        onDismiss = { onEvent(PlayerEvent.HideEpisodeChoices) },
      )
    }

    Spacer(modifier = Modifier.height(16.dp))
  }
}

@Composable
fun BasicPlayerContent(
  id: String,
  author: String,
  title: String,
  cover: String,
  episodeNumber: String = "",
  onCoverClick: (() -> Unit)? = null,
) {
  Cover(
    Modifier.fillMaxWidth()
      .then(if (onCoverClick != null) Modifier.clickable(onClick = onCoverClick) else Modifier),
    cover = cover,
    animationKey = Animations.Companion.Player.coverKey(id),
    shape = RoundedCornerShape(8.dp),
  )

  Spacer(modifier = Modifier.height(16.dp))
  if (episodeNumber.isNotBlank()) {
    Text(
      text = stringResource(R.string.episode_number, episodeNumber),
      style = MaterialTheme.typography.labelLarge,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
  }
  AutoSizeText(
    Modifier.fillMaxWidth().mySharedBound(Animations.Companion.Player.titleKey(title)),
    text = title,
    maxLines = 2,
    textAlign = TextAlign.Center,
    style = MaterialTheme.typography.titleLarge,
  )

  Text(
    modifier = Modifier.mySharedBound(Animations.Companion.Player.authorKey(author)),
    text = author,
    style = MaterialTheme.typography.bodyMedium,
    color = MaterialTheme.colorScheme.onSurfaceVariant,
    textAlign = TextAlign.Center,
  )
}

/** A duration in words for a screen reader, such as "1 hour 12 minutes". */
@Composable
private fun spokenDuration(totalSeconds: Long): String {
  val hours = (totalSeconds / 3600).toInt()
  val minutes = ((totalSeconds % 3600) / 60).toInt()
  return when {
    hours > 0 && minutes > 0 ->
      pluralStringResource(R.plurals.spoken_hours, hours, hours) +
        " " +
        pluralStringResource(R.plurals.spoken_minutes, minutes, minutes)
    hours > 0 -> pluralStringResource(R.plurals.spoken_hours, hours, hours)
    else -> pluralStringResource(R.plurals.spoken_minutes, minutes, minutes)
  }
}

@Composable
fun PlayerProgress(
  id: String = "",
  progress: PlaybackProgress = PlaybackProgress(),
  seekControls: SeekControlsState,
  onEvent: (PlayerEvent) -> Unit,
) {
  var isDragging by remember { mutableStateOf(false) }
  var target by remember { mutableFloatStateOf(0f) }

  val sliderValue = if (isDragging) target else progress.progress
  val sliderState = rememberSliderState()
  sliderState.value = sliderValue
  val positionValue =
    if (isDragging) (target * progress.duration).toDouble().formatChapterTime()
    else progress.position.toDouble().formatChapterTime()
  Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
    Text(
      text = positionValue,
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurface,
    )
    // Remaining media time (not divided by the playback speed) next to the total: "n / m".
    val remaining =
      if (isDragging) (1f - target) * progress.duration
      else progress.duration.toFloat() - progress.position.toFloat()
    val remainingSeconds = remaining.coerceAtLeast(0f).toLong()
    val spokenRemaining = spokenDuration(remainingSeconds)
    val spokenTotal = spokenDuration(progress.duration)
    val remainingOfTotal =
      stringResource(R.string.player_remaining_of_total, spokenRemaining, spokenTotal)
    Text(
      text =
        "${remainingSeconds.toDouble().formatChapterTime()} / " +
          progress.duration.toDouble().formatChapterTime(),
      modifier = Modifier.semantics { contentDescription = remainingOfTotal },
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurface,
    )
  }
  Slider(
    state = sliderState,
    onValueChange = {
      isDragging = true
      target = it
    },
    modifier = Modifier.mySharedBound(Animations.Companion.Player.progressKey(id)).fillMaxWidth(),
    onValueChangeFinished = {
      isDragging = false
      onEvent(PlayerEvent.SeekTo(target))
    },
    enabled = seekControls.seekSliderEnabled,
    track = { sliderState ->
      SliderDefaults.Track(sliderState = sliderState, drawStopIndicator = {})
    },
    colors =
      SliderDefaults.colors(
        thumbColor = MaterialTheme.colorScheme.primary,
        activeTrackColor = MaterialTheme.colorScheme.primary,
      ),
  )
}

@Composable
fun BasicPlayerControl(
  playPause: PlayPauseControlState,
  seekControls: SeekControlsState,
  id: String = "",
  currentChapter: PlayerChapter? = PlayerChapter(),
  seekBackSeconds: Int = 0,
  seekForwardSeconds: Int = 0,
  canChooseEpisode: Boolean = false,
  onEvent: (PlayerEvent) -> Unit,
) {
  var editSeek by remember { mutableStateOf(false) }
  if (editSeek) {
    SeekSecondsDialog(
      backSeconds = seekBackSeconds,
      forwardSeconds = seekForwardSeconds,
      onConfirm = { back, forward ->
        if (back != seekBackSeconds) onEvent(PlayerEvent.SetSeekSeconds(false, back))
        if (forward != seekForwardSeconds) onEvent(PlayerEvent.SetSeekSeconds(true, forward))
        editSeek = false
      },
      onDismiss = { editSeek = false },
    )
  }
  Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceEvenly,
    modifier = Modifier.fillMaxWidth(),
  ) {
    SideButton(
      painter = painterResource(R.drawable.skip_previous),
      contentDescription = stringResource(R.string.previous_chapter),
      onLongClick = if (canChooseEpisode) ({ onEvent(PlayerEvent.ShowEpisodeChoices) }) else null,
      onLongClickLabel = stringResource(R.string.show_episodes),
      onClick = { onEvent(PlayerEvent.SkipPreviousButton) },
    )
    SeekBackButton(
      { onEvent(PlayerEvent.SeekBackButton) },
      seekControls,
      id,
      size = 72,
      seconds = seekBackSeconds,
      tonal = true,
      onLongClick = { editSeek = true },
    )
    PlayPauseButton({ onEvent(PlayerEvent.PlayPauseButton) }, playPause, id, 72)
    SeekForwardButton(
      { onEvent(PlayerEvent.SeekForwardButton) },
      seekControls,
      id,
      size = 72,
      seconds = seekForwardSeconds,
      tonal = true,
      onLongClick = { editSeek = true },
    )

    SideButton(
      painter = painterResource(CoreR.drawable.skip_next),
      contentDescription = stringResource(CoreR.string.next_chapter),
      onLongClick = if (canChooseEpisode) ({ onEvent(PlayerEvent.ShowEpisodeChoices) }) else null,
      onLongClickLabel = stringResource(R.string.show_episodes),
      onClick = { onEvent(PlayerEvent.SkipNextButton) },
      enabled =
        canChooseEpisode ||
          (currentChapter?.chapterPosition != ChapterPosition.Last && currentChapter != null),
    )
  }
}

private val SpeedChoices = listOf(0.5f, 0.75f, 1f, 1.25f, 1.5f, 1.75f, 2f, 2.5f, 3f)

/** The icon that shows the speed when one exists for it, else the plain speed icon. */
private fun speedIcon(speed: Float): Int =
  when (speed) {
    0.5f -> CoreR.drawable.speed_0_5x
    0.75f -> CoreR.drawable.speed_0_75
    1.25f -> CoreR.drawable.speed_1_25
    1.5f -> CoreR.drawable.speed_1_5
    1.75f -> CoreR.drawable.speed_1_75
    2f -> CoreR.drawable.speed_2x
    else -> CoreR.drawable.speed
  }

/** The playback speed as an icon button that opens a list of speeds. */
@Composable
fun SpeedSlider(speed: Float, onEvent: (PlayerEvent) -> Unit) {
  var expanded by remember { mutableStateOf(false) }
  Box {
    MyIconButton(
      painter = painterResource(speedIcon(speed)),
      contentDescription = stringResource(R.string.speed, speed.toSpeedText()),
      onClick = { expanded = true },
    )
    DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
      SpeedChoices.forEach { choice ->
        val selected = choice == speed
        DropdownMenuItem(
          modifier =
            Modifier.semantics { this.selected = selected }
              .then(
                if (selected) Modifier.background(MaterialTheme.colorScheme.secondaryContainer)
                else Modifier,
              ),
          text = {
            Text(
              (if (selected) "✓ " else "  ") + stringResource(R.string.speed, choice.toSpeedText()),
              fontWeight = if (selected) FontWeight.Bold else null,
            )
          },
          onClick = {
            expanded = false
            onEvent(PlayerEvent.ChangeSpeed(choice))
          },
        )
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookmarkAndChapter(
  isBook: Boolean,
  chapters: List<PlayerChapter>,
  currentChapter: PlayerChapter?,
  chapterTitleLine: Int = 2,
  chapterTimeDisplay: ChapterTimeDisplay = ChapterTimeDisplay.TimeRange,
  bookmarks: List<PlayerBookmark>,
  newBookmarkTime: PlayerBookmark,
  onEvent: (PlayerEvent) -> Unit,
  advancedControl: AdvancedControl = AdvancedControl(),
  download: @Composable () -> Unit = {},
) {
  val chapterSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  val bookmarkSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  val scope = rememberCoroutineScope()

  var selectedBookmark by remember { mutableStateOf(PlayerBookmark()) }
  var showDeleteDialog by remember { mutableStateOf(false) }
  var showUpdateDialog by remember { mutableStateOf(false) }

  Row(horizontalArrangement = Arrangement.SpaceEvenly, modifier = Modifier.fillMaxWidth()) {
    download()
    MyIconButton(
      painter = painterResource(R.drawable.bookmarks),
      contentDescription = stringResource(R.string.bookmarks),
      enabled = isBook,
      onClick = {
        onEvent(PlayerEvent.NewBookmarkTime)
        scope.launch { bookmarkSheetState.show() }
      },
    )

    MyIconButton(
      painter = painterResource(R.drawable.list),
      contentDescription = stringResource(R.string.chapters),
      enabled = chapters.isNotEmpty(),
      onClick = { scope.launch { chapterSheetState.show() } },
    )

    SpeedSlider(advancedControl.speed, onEvent)
    SleepTimer(advancedControl.sleepTimerLeft, onEvent)
  }
  ChapterBottomSheet(
    chapterSheetState,
    chapters,
    currentChapter,
    chapterTitleLine,
    chapterTimeDisplay,
    onEvent,
  )
  BookmarkBottomSheet(
    bookmarkSheetState,
    bookmarks,
    newBookmarkTime,
    onEvent,
    {
      selectedBookmark = it
      showDeleteDialog = true
    },
    {
      selectedBookmark = it
      showUpdateDialog = true
    },
  )

  DeleteBookmarkDialog(
    showDialog = showDeleteDialog,
    onConfirm = {
      onEvent(PlayerEvent.DeleteBookmark(selectedBookmark))
      showDeleteDialog = false
    },
    onDismiss = { showDeleteDialog = false },
  )

  UpdateBookmarkDialog(
    showDialog = showUpdateDialog,
    title = stringResource(R.string.update_bookmark),
    bookmarkTitle = selectedBookmark.title,
    onConfirm = {
      onEvent(PlayerEvent.UpdateBookmark(selectedBookmark, it))
      showUpdateDialog = false
    },
    onDismiss = { showUpdateDialog = false },
  )
}

@ShelfDroidPreview
@Composable
fun BigPlayerContentPreview() {
  AnimatedPreviewWrapper(dynamicColor = false) { BigPlayerContent() }
}

@ShelfDroidPreview
@Composable
fun BigPlayerContentDynamicPreview() {
  AnimatedPreviewWrapper(dynamicColor = true) { BigPlayerContent() }
}

@ShelfDroidPreview
@Composable
fun BigPlayerContentLoadingPreview() {
  AnimatedPreviewWrapper(dynamicColor = false) {
    BigPlayerContent(
      playPause =
        PlayPauseControlState(
          enabled = true,
          showPlayIcon = false,
          showLoadingIndicator = true,
        ),
      seekControls =
        SeekControlsState(
          seekBackEnabled = true,
          seekForwardEnabled = true,
          seekSliderEnabled = true,
        ),
    )
  }
}
