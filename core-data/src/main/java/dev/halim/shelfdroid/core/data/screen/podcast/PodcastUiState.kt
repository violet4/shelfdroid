package dev.halim.shelfdroid.core.data.screen.podcast

import dev.halim.shelfdroid.core.DownloadUiState
import dev.halim.shelfdroid.core.PlayPauseControlState
import dev.halim.shelfdroid.core.data.GenericState
import dev.halim.shelfdroid.core.data.screen.rssfeeds.GeneratedRssFeedUiState
import dev.halim.shelfdroid.core.prefs.Prefs

data class PodcastUiState(
  val state: GenericState = GenericState.Loading,
  val apiState: PodcastApiState = PodcastApiState.Idle,
  val isSelectionMode: Boolean = false,
  val selectedEpisodeIds: Set<String> = emptySet(),
  val actionSheetEpisodeId: String? = null,
  val author: String = "",
  val title: String = "",
  val cover: String = "",
  val description: String = "",
  val canAddEpisode: Boolean = false,
  val canEditEpisode: Boolean = false,
  val canDeleteEpisode: Boolean = false,
  val generatedRssFeed: GeneratedRssFeedUiState = GeneratedRssFeedUiState(),
  val episodes: List<Episode> = emptyList(),
  val prefs: Prefs = Prefs(),
  /** True while the episode list is still being built; the header is already complete. */
  val episodesLoading: Boolean = false,
)

data class Episode(
  val episodeId: String = "",
  val title: String = "",
  val publishedAt: String = "",
  val progress: Float = 0f,
  val isFinished: Boolean = false,
  val playPause: PlayPauseControlState = PlayPauseControlState(enabled = true),
  val download: DownloadUiState = DownloadUiState(),
  val number: String = "",
  /** Epoch millis of the last playback update; 0 when the episode was never played. */
  val lastPlayed: Long = 0L,
  /** Saved playback position in seconds; 0 when the episode holds none. */
  val position: Double = 0.0,
)

sealed interface PodcastApiState {
  data object Idle : PodcastApiState

  data object AddSuccess : PodcastApiState

  data class DeleteSuccess(val size: Int) : PodcastApiState

  data class AddFailure(val message: String) : PodcastApiState

  data class DeleteFailure(val message: String) : PodcastApiState

  data object AddLoading : PodcastApiState

  data object RefreshLoading : PodcastApiState

  data class RefreshFailure(val message: String) : PodcastApiState

  data object DeleteLoading : PodcastApiState

  data object OpenRssFeedLoading : PodcastApiState

  data object OpenRssFeedSuccess : PodcastApiState

  data class OpenRssFeedFailure(val message: String) : PodcastApiState

  data object CloseRssFeedLoading : PodcastApiState

  data object CloseRssFeedSuccess : PodcastApiState

  data class CloseRssFeedFailure(val message: String) : PodcastApiState
}
