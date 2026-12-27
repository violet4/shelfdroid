package dev.halim.shelfdroid.core.data.screen.podcast

import dev.halim.shelfdroid.core.data.library.PodcastEpisodeSummary
import dev.halim.shelfdroid.core.database.ProgressEntity
import dev.halim.shelfdroid.core.extensions.toBoolean
import dev.halim.shelfdroid.download.DownloadRepo
import dev.halim.shelfdroid.helper.Helper
import javax.inject.Inject

class PodcastMapper
@Inject
constructor(private val helper: Helper, private val downloadRepository: DownloadRepo) {

  suspend fun mapEpisodes(
    podcastTitle: String,
    episodes: List<PodcastEpisodeSummary>,
    progresses: List<ProgressEntity>,
  ): List<Episode> {
    val contentUrl = helper.contentUrlResolver()
    val sorted = episodes.sortedByDescending { it.publishedAt }
    val progressByEpisodeId = progresses.associateBy { it.episodeId }
    val items = downloadRepository.podcastEpisodeItems()
    return sorted.map { podcastEpisode ->
      val progress = progressByEpisodeId[podcastEpisode.id]

      val downloadUiState =
        items.item(
          itemId = podcastEpisode.libraryItemId,
          episodeId = podcastEpisode.id,
          url = podcastEpisode.contentUrl,
          title = podcastEpisode.title,
          secondaryLabel = podcastTitle,
          filename = podcastEpisode.filename,
          contentUrlResolver = { contentUrl(it) },
        )
      Episode(
        episodeId = podcastEpisode.id,
        title = podcastEpisode.title,
        number = podcastEpisode.episode.orEmpty(),
        publishedAt = podcastEpisode.publishedAt?.let { helper.toReadableDate(it) } ?: "",
        progress = progress?.progress?.toFloat() ?: 0f,
        isFinished = progress?.isFinished?.toBoolean() == true,
        download = downloadUiState,
        lastPlayed = progress?.lastUpdate ?: 0L,
        position = progress?.currentTime ?: 0.0,
      )
    }
  }
}
