package dev.halim.shelfdroid.media.exoplayer

import androidx.annotation.OptIn
import androidx.media3.common.Player
import androidx.media3.common.listen
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import dagger.Lazy
import dev.halim.shelfdroid.core.ChapterPosition
import dev.halim.shelfdroid.core.PlayerUiState
import dev.halim.shelfdroid.core.data.screen.podcast.PodcastRepository
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

class PlayerEventListener
@Inject
constructor(
  private val playerManager: Lazy<ExoPlayerManager>,
  private val podcastRepository: PodcastRepository,
) {
  @OptIn(UnstableApi::class)
  fun listen(
    uiState: PlayerUiState,
    changeChapterEvent: () -> Unit,
    onEpisodeEnded: () -> Unit,
    onEvents: Player.(Player.Events) -> Unit,
  ): Job {
    return CoroutineScope(Dispatchers.Default).launch {
      playerManager.get().player.get().apply {
        var episodeEndHandled = false
        listen { event ->
          val ended = playbackState == Player.STATE_ENDED
          if (!ended) episodeEndHandled = false
          val firstEnd = ended && !episodeEndHandled
          if (firstEnd && uiState.episodeId.isNotBlank()) episodeEndHandled = true
          goToNextChapterLogic(this@apply, uiState, changeChapterEvent, onEpisodeEnded, firstEnd)
          onEvents(event)
        }
      }
    }
  }

  private fun goToNextChapterLogic(
    player: ExoPlayer,
    uiState: PlayerUiState,
    changeChapterEvent: () -> Unit,
    onEpisodeEnded: () -> Unit,
    firstEnd: Boolean,
  ) {
    player.apply {
      val isEnded = this.playbackState == Player.STATE_ENDED
      if (isEnded) {
        if (uiState.episodeId.isBlank()) {
          val start = uiState.currentChapter?.startTimeSeconds ?: 0.0
          val end = uiState.currentChapter?.endTimeSeconds?.minus(start)?.toLong() ?: 0
          val isReachEndChapter = (currentPosition / 1000) >= end
          val isNotLastChapter = uiState.currentChapter?.chapterPosition != ChapterPosition.Last
          if (isReachEndChapter && isNotLastChapter) {
            changeChapterEvent()
          }
        } else if (firstEnd) {
          CoroutineScope(Dispatchers.IO).launch {
            podcastRepository.markIsFinished(uiState.id, uiState.episodeId)
          }
          onEpisodeEnded()
        }
      }
    }
  }
}
