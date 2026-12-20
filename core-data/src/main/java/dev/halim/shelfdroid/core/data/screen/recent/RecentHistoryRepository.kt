package dev.halim.shelfdroid.core.data.screen.recent

import dev.halim.shelfdroid.core.data.library.LibraryItemRepository
import dev.halim.shelfdroid.core.data.library.PodcastEpisodeRepository
import dev.halim.shelfdroid.core.data.listening.ProgressRepository
import javax.inject.Inject

/** One book or podcast episode the user listened to, for the Recent history list. */
data class RecentItem(
  val itemId: String,
  /** Null for a book. */
  val episodeId: String?,
  val title: String,
  /** The author of a book, or the podcast of an episode. */
  val subtitle: String,
  val cover: String,
  val progress: Float,
  val isFinished: Boolean,
  val lastUpdate: Long,
)

/** What was listened to, newest first, from the progress the server and this device keep. */
class RecentHistoryRepository
@Inject
constructor(
  private val progressRepo: ProgressRepository,
  private val libraryItemRepo: LibraryItemRepository,
  private val episodeRepo: PodcastEpisodeRepository,
) {

  /** Hides the entry until the item is listened to again; progress and downloads are untouched. */
  fun hide(item: RecentItem) {
    progressRepo.hideFromHistory(item.itemId, item.episodeId, item.lastUpdate)
  }

  fun recent(limit: Long = 50): List<RecentItem> =
    progressRepo.recent(limit).mapNotNull { progress ->
      val item = libraryItemRepo.byId(progress.libraryItemId) ?: return@mapNotNull null
      val episodeId = progress.episodeId?.takeIf(String::isNotBlank)
      val title =
        if (episodeId == null) item.title
        else episodeRepo.byId(episodeId)?.title ?: return@mapNotNull null
      RecentItem(
        itemId = item.id,
        episodeId = episodeId,
        title = title,
        subtitle = if (episodeId == null) item.author else item.title,
        cover = item.cover,
        progress = progress.progress.toFloat(),
        isFinished = progress.isFinished != 0L,
        lastUpdate = progress.lastUpdate,
      )
    }
}
