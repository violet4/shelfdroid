package dev.halim.shelfdroid.core.data.screen.podcast

import dev.halim.core.network.ApiService
import dev.halim.core.network.request.ProgressRequest
import dev.halim.core.network.response.libraryitem.Podcast
import dev.halim.core.network.response.libraryitem.PodcastEpisode
import dev.halim.shelfdroid.core.data.GenericState
import dev.halim.shelfdroid.core.data.library.LibraryItemRepository
import dev.halim.shelfdroid.core.data.library.PodcastEpisodeRepository
import dev.halim.shelfdroid.core.data.listening.ProgressRepository
import dev.halim.shelfdroid.core.data.podcastsourcefeed.PodcastSourceFeedRepository
import dev.halim.shelfdroid.core.data.prefs.PrefsRepository
import dev.halim.shelfdroid.core.data.screen.rssfeeds.GeneratedRssFeedDetails
import dev.halim.shelfdroid.core.data.screen.rssfeeds.GeneratedRssFeedMapper
import dev.halim.shelfdroid.core.database.LibraryItemEntity
import dev.halim.shelfdroid.core.database.ProgressEntity
import dev.halim.shelfdroid.core.prefs.Prefs
import dev.halim.shelfdroid.download.DownloadRepo
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json

class PodcastRepository
@Inject
constructor(
  private val libraryItemRepo: LibraryItemRepository,
  private val progressRepo: ProgressRepository,
  private val downloadRepo: DownloadRepo,
  private val prefsRepository: PrefsRepository,
  private val api: ApiService,
  private val podcastEpisodeRepo: PodcastEpisodeRepository,
  private val podcastFeedRepo: PodcastSourceFeedRepository,
  private val mapper: PodcastMapper,
) {
  private val repositoryScope = CoroutineScope(Dispatchers.IO)

  @OptIn(FlowPreview::class)
  fun observePodcast(id: String): Flow<PodcastUiState> {
    val start = android.os.SystemClock.elapsedRealtime()
    fun <T> Flow<T>.timed(name: String): Flow<T> = onEach {
      android.util.Log.d(
        "PodcastPerf",
        "$name emitted at +${android.os.SystemClock.elapsedRealtime() - start} ms",
      )
    }
    val entity = libraryItemRepo.flowById(id).distinctUntilChanged().timed("entity")
    val episodes = podcastEpisodeRepo.flowByLibraryItemId(id).timed("episodes")
    val progresses = progressRepo.flowByLibraryItemId(id).timed("progresses")
    val downloadSignal =
      combine(
        downloadRepo.downloads.timed("downloads"),
        downloadRepo.durableDownloads.timed("durable"),
      ) { _, _ ->
      }
    val prefs = prefsRepository.prefsFlow().timed("prefs")

    // The sources report in a burst while the screen opens. Each full mapping of ~1,100 episodes
    // takes seconds, so wait for the burst to settle and drop a mapping a newer input obsoletes.
    return combine(
        entity,
        episodes,
        progresses,
        downloadSignal,
        prefs,
      ) { entity, episodes, progresses, _, prefs ->
        PodcastInputs(entity, episodes, progresses, prefs)
      }
      .debounce(100)
      .mapLatest { (entity, episodes, progresses, prefs) ->
        entity?.let {
          val t0 = System.currentTimeMillis()
          val mappedEpisodes = mapper.mapEpisodes(it.title, episodes, progresses)
          android.util.Log.d(
            "PodcastPerf",
            "map ${episodes.size} episodes, ${progresses.size} progresses: ${System.currentTimeMillis() - t0} ms",
          )
          val generatedRssFeed =
            GeneratedRssFeedMapper.map(
              itemId = id,
              feed = it.rssFeed?.let { rssFeed -> Json.decodeFromString(rssFeed) },
              webBaseUrl = currentWebBaseUrl(),
              canManage = prefs.userPrefs.isAdmin,
              hasAudioContent = episodes.isNotEmpty(),
              hasEpisodesWithoutPubDate = episodes.any { episode -> episode.pubDate == null },
            )

          PodcastUiState(
            state = GenericState.Success,
            author = it.author,
            title = it.title,
            cover = it.cover,
            description = it.description,
            canAddEpisode = prefs.userPrefs.isAdmin,
            canEditEpisode = prefs.userPrefs.isAdmin || prefs.userPrefs.update,
            canDeleteEpisode = prefs.userPrefs.isAdmin || prefs.userPrefs.delete,
            generatedRssFeed = generatedRssFeed,
            episodes = mappedEpisodes,
            prefs = prefs,
          )
        } ?: PodcastUiState(state = GenericState.Failure("Failed to fetch podcast"))
      }
      // Decoding and mapping hundreds of episodes must not run on the main thread.
      .flowOn(Dispatchers.Default)
  }

  private data class PodcastInputs(
    val entity: LibraryItemEntity?,
    val episodes: List<PodcastEpisode>,
    val progresses: List<ProgressEntity>,
    val prefs: Prefs,
  )

  suspend fun toggleIsFinished(itemId: String, episode: Episode): Boolean {
    val request = ProgressRequest(episode.isFinished.not())
    val result = api.patchPodcastProgress(itemId, episode.episodeId, request)

    if (result.isSuccess) {
      repositoryScope.launch {
        val entity = progressRepo.episodeById(episode.episodeId)
        if (entity != null) {
          progressRepo.toggleIsFinishedByEpisodeId(episode.episodeId)
        } else {
          progressRepo.markEpisodeFinished(itemId, episode.episodeId)
        }
      }
    }
    return result.isSuccess
  }

  suspend fun markIsFinished(itemId: String, episodeId: String): Boolean {
    val request = ProgressRequest(true)
    val result = api.patchPodcastProgress(itemId, episodeId, request)

    if (result.isSuccess) {
      repositoryScope.launch { progressRepo.markEpisodeFinished(itemId, episodeId) }
    }
    return result.isSuccess
  }

  suspend fun fetchPodcastSourceFeed(itemId: String): PodcastApiState {
    val feedUrl =
      libraryItemRepo.podcastById(itemId)?.metadata?.feedUrl?.takeIf { it.isNotBlank() }
        ?: refreshFeedUrl(itemId)
        ?: return failureState("Podcast source feed not found")

    val result = podcastFeedRepo.fetch(feedUrl)
    return if (result is GenericState.Success) {
      PodcastApiState.AddSuccess
    } else failureState("Failed to fetch podcast feed")
  }

  /** Refetches the podcast and its episode list from the server into the local database. */
  suspend fun refreshEpisodes(itemId: String): Result<Unit> =
    libraryItemRepo.refreshItem(itemId).map {}

  suspend fun deleteEpisode(
    itemId: String,
    hardDelete: Boolean,
    episodeIds: Set<String>,
  ): Set<String> = coroutineScope {
    val hard = if (hardDelete) 1 else 0
    val failureIds =
      episodeIds
        .map { episodeId -> async { episodeId to api.deleteEpisode(itemId, episodeId, hard) } }
        .awaitAll()
        .filterNot { (_, result) -> result.isSuccess }
        .map { (episodeId, _) -> episodeId }
        .toSet()
    val toDeleteIds = episodeIds - failureIds
    libraryItemRepo.deleteEpisodes(itemId, toDeleteIds)
    failureIds
  }

  suspend fun openGeneratedRssFeed(
    itemId: String,
    details: GeneratedRssFeedDetails,
  ): Result<Unit> {
    return libraryItemRepo.openGeneratedRssFeedForItem(itemId = itemId, details = details).map {}
  }

  suspend fun closeGeneratedRssFeed(itemId: String, feedId: String): Result<Unit> {
    return libraryItemRepo.closeGeneratedRssFeedForItem(itemId = itemId, feedId = feedId)
  }

  private suspend fun refreshFeedUrl(itemId: String): String? {
    val item = api.item(itemId).getOrNull() ?: return null
    libraryItemRepo.updateItem(item)
    return (item.media as? Podcast)?.metadata?.feedUrl?.takeIf { it.isNotBlank() }
  }

  private fun failureState(message: String) = PodcastApiState.AddFailure(message)

  private fun currentWebBaseUrl(): String = libraryItemRepo.currentWebBaseUrlForUi()
}
