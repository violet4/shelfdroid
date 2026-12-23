package dev.halim.shelfdroid.core.data.screen.podcast

import dev.halim.core.network.response.libraryitem.PodcastEpisode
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
    episodes: List<PodcastEpisode>,
    progresses: List<ProgressEntity>,
  ): List<Episode> {
    val tStart = System.currentTimeMillis()
    val contentUrl = helper.contentUrlResolver()
    val tUrl = System.currentTimeMillis()
    var itemMs = 0L
    val sorted = episodes.sortedByDescending { it.publishedAt }
    val tSort = System.currentTimeMillis()
    val progressByEpisodeId = progresses.associateBy { it.episodeId }
    val items = downloadRepository.podcastEpisodeItems()
    return sorted
      .map { podcastEpisode ->
        val tItem = System.currentTimeMillis()
        val progress = progressByEpisodeId[podcastEpisode.id]

        val downloadUiState =
          items.item(
            itemId = podcastEpisode.libraryItemId,
            episodeId = podcastEpisode.id,
            url = podcastEpisode.audioTrack.contentUrl,
            title = podcastEpisode.title,
            secondaryLabel = podcastTitle,
            filename = podcastEpisode.audioTrack.metadata.filename,
            contentUrlResolver = { contentUrl(it) },
          )
        itemMs += System.currentTimeMillis() - tItem
        Episode(
          episodeId = podcastEpisode.id,
          title = podcastEpisode.title,
          number = podcastEpisode.episode.orEmpty(),
          publishedAt = podcastEpisode.publishedAt?.let { helper.toReadableDate(it) } ?: "",
          progress = progress?.progress?.toFloat() ?: 0f,
          isFinished = progress?.isFinished?.toBoolean() == true,
          download = downloadUiState,
        )
      }
      .also {
        android.util.Log.d(
          "PodcastPerf",
          "mapper: url ${tUrl - tStart} ms, sort ${tSort - tUrl} ms, item() total $itemMs ms, all ${System.currentTimeMillis() - tStart} ms",
        )
      }
  }
}
