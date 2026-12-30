package dev.halim.shelfdroid.core.data.screen.home

import dev.halim.core.network.ApiService
import dev.halim.shelfdroid.core.data.library.LibraryItemRepository
import dev.halim.shelfdroid.core.data.library.LibraryRepository
import dev.halim.shelfdroid.core.data.library.PodcastEpisodeRepository
import dev.halim.shelfdroid.core.data.listening.ProgressRepository
import dev.halim.shelfdroid.core.extensions.toBoolean
import dev.halim.shelfdroid.download.DownloadRepo
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn

class HomeRepository
@Inject
constructor(
  private val api: ApiService,
  private val libraryItemRepo: LibraryItemRepository,
  private val podcastEpisodeRepo: PodcastEpisodeRepository,
  private val progressRepo: ProgressRepository,
  private val libraryRepo: LibraryRepository,
  private val mapper: HomeMapper,
  private val downloadRepo: DownloadRepo,
) {

  fun item(): Flow<List<LibraryUiState>> {
    val libraries = libraryRepo.observeLibraries()
    val libraryItems = libraryItemRepo.observeLibraryItemCatalog()
    val progresses = progressRepo.observeAllProgress()
    val downloads = downloadRepo.completedDownloads
    val downloadSignals = combine(downloads, downloadRepo.durableDownloads) { _, _ -> Unit }

    return combine(libraries, libraryItems, progresses, downloadSignals) {
        libraries,
        libraryItems,
        _,
        _ ->
        val checker = downloadRepo.downloadChecker()
        val bookTracks = libraryItemRepo.bookTrackFilenamesByItemId()
        val episodeFilenames = podcastEpisodeRepo.allFilenamesByLibraryItemId()
        libraries.map { (id, name, _, isBookLibrary) ->
          val items = libraryItems.getOrDefault(id, emptyList())
          if (isBookLibrary.toBoolean()) {
            val books = items.map { item ->
              val isDownloaded =
                checker.isBookDownloaded(item.title, item.author, bookTracks[item.id].orEmpty())
              mapper.toBookUiState(item, isDownloaded)
            }
            LibraryUiState(id, name, true, books = books)
          } else {
            val podcasts = items.map { item ->
              val downloadedEpisodeIds =
                checker.downloadedEpisodeIds(item.title, episodeFilenames[item.id].orEmpty())
              mapper.toPodcastUiState(item, downloadedEpisodeIds)
            }
            LibraryUiState(id, name, false, podcasts = podcasts)
          }
        }
      }
      // The mapping reads catalogs and tables: keep it off the main thread, and skip an
      // emission equal to the last one (the sources re-emit on every sync write).
      .flowOn(Dispatchers.Default)
      .distinctUntilChanged()
  }

  suspend fun deleteItem(
    state: HomeUiState,
    libraryId: String,
    itemId: String,
    isBook: Boolean,
    hardDelete: Boolean,
  ): HomeUiState {
    val hard = if (hardDelete) 1 else 0
    val result = api.deleteItem(itemId = itemId, hard = hard)

    if (!result.isSuccess) {
      return state
    }

    val updatedLibraries =
      state.librariesUiState.map { library ->
        if (library.id != libraryId) return@map library

        if (isBook) {
          library.copy(books = library.books.filterNot { it.id == itemId })
        } else {
          library.copy(podcasts = library.podcasts.filterNot { it.id == itemId })
        }
      }

    libraryItemRepo.cleanupItem(itemId)
    return state.copy(catalog = HomeCatalogState.Ready(updatedLibraries))
  }
}
