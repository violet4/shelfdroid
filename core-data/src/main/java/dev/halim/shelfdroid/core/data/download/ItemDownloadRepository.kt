package dev.halim.shelfdroid.core.data.download

import dev.halim.shelfdroid.core.DownloadState
import dev.halim.shelfdroid.core.DownloadUiState
import dev.halim.shelfdroid.core.data.library.LibraryItemRepository
import dev.halim.shelfdroid.core.data.library.PodcastEpisodeRepository
import dev.halim.shelfdroid.download.DownloadRepo
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

/** The download state of one book or podcast episode and the files it covers. */
data class ItemDownload(
  val state: DownloadState = DownloadState.Unknown,
  /** One entry for an episode or a single-track book, one per track for a multi-track book. */
  val tracks: List<DownloadUiState> = emptyList(),
  val title: String = "",
  val author: String? = null,
  val itemId: String = "",
  val episodeId: String? = null,
)

/**
 * Per-item download state and actions shared by every screen that offers a download control, so
 * each reads and changes a book or an episode the same way the Book and Podcast screens do.
 */
class ItemDownloadRepository
@Inject
constructor(
  private val libraryItemRepo: LibraryItemRepository,
  private val episodeRepo: PodcastEpisodeRepository,
  private val downloadRepo: DownloadRepo,
) {

  /** Emits whenever any download starts, progresses to a new state, finishes or is removed. */
  val changes: Flow<Unit> =
    combine(downloadRepo.downloads, downloadRepo.durableDownloads) { _, _ -> }

  /** Null when the item or episode is not in the local library or has no audio to download. */
  suspend fun state(itemId: String, episodeId: String?): ItemDownload? {
    val item = libraryItemRepo.byId(itemId) ?: return null
    if (episodeId.isNullOrBlank()) {
      val tracks = libraryItemRepo.bookById(itemId)?.audioTracks.orEmpty()
      if (tracks.isEmpty()) return null
      if (tracks.size == 1) {
        val download =
          downloadRepo.bookItem(
            itemId = itemId,
            bookTitle = item.title,
            author = item.author,
            track = tracks.first(),
          )
        return ItemDownload(
          state = download.state,
          tracks = listOf(download),
          title = item.title,
          author = item.author,
          itemId = itemId,
        )
      }
      val multiple =
        downloadRepo.multipleTrackItem(
          itemId = itemId,
          title = item.title,
          author = item.author,
          tracks = tracks,
        )
      return ItemDownload(
        state = multiple.state,
        tracks = multiple.items,
        title = item.title,
        author = item.author,
        itemId = itemId,
      )
    }
    val episode = episodeRepo.byId(episodeId) ?: return null
    val download =
      downloadRepo.item(
        itemId = itemId,
        episodeId = episodeId,
        url = episode.audioTrack.contentUrl,
        title = episode.title,
        secondaryLabel = item.title,
        filename = episode.audioTrack.metadata.filename,
      )
    return ItemDownload(
      state = download.state,
      tracks = listOf(download),
      title = episode.title,
      author = item.title,
      itemId = itemId,
      episodeId = episodeId,
    )
  }

  suspend fun download(download: ItemDownload) {
    if (download.episodeId != null) {
      download.tracks.firstOrNull()?.let { downloadRepo.downloadPodcastEpisode(it) }
    } else {
      downloadRepo.downloadBook(download.itemId, download.title, download.author, download.tracks)
    }
  }

  suspend fun delete(download: ItemDownload) {
    if (download.episodeId != null) {
      download.tracks.firstOrNull()?.let { downloadRepo.deletePodcastEpisode(it) }
    } else {
      downloadRepo.deleteBook(download.title, download.author, download.tracks)
    }
  }
}
