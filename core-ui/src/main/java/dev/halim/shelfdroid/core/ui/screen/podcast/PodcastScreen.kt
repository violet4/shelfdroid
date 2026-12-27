@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package dev.halim.shelfdroid.core.ui.screen.podcast

import android.content.ClipData
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import dev.halim.shelfdroid.core.ui.components.MySegmentedButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.toClipEntry
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.halim.shelfdroid.core.data.GenericState
import dev.halim.shelfdroid.core.data.screen.podcast.Episode
import dev.halim.shelfdroid.core.data.screen.podcast.PodcastApiState
import dev.halim.shelfdroid.core.data.screen.podcast.PodcastUiState
import dev.halim.shelfdroid.core.ui.Animations
import dev.halim.shelfdroid.core.ui.OnScreenResume
import dev.halim.shelfdroid.core.ui.R
import dev.halim.shelfdroid.core.ui.components.CheckboxRow
import dev.halim.shelfdroid.core.ui.components.ExpandShrinkText
import dev.halim.shelfdroid.core.ui.components.ListDeleteButton
import dev.halim.shelfdroid.core.ui.components.MyAlertDialogWithCheckbox
import dev.halim.shelfdroid.core.ui.components.VisibilityCircular
import dev.halim.shelfdroid.core.ui.components.showErrorSnackbar
import dev.halim.shelfdroid.core.ui.components.showSuccessSnackbar
import dev.halim.shelfdroid.core.ui.mySharedBound
import dev.halim.shelfdroid.core.ui.navigation.Podcast
import dev.halim.shelfdroid.core.ui.player.PlayerController
import dev.halim.shelfdroid.core.ui.player.PlayerEvent
import dev.halim.shelfdroid.core.ui.preview.AnimatedPreviewWrapper
import dev.halim.shelfdroid.core.ui.preview.Defaults
import dev.halim.shelfdroid.core.ui.preview.ShelfDroidPreview
import dev.halim.shelfdroid.core.ui.screen.home.item.ItemDetail
import dev.halim.shelfdroid.core.ui.screen.rssfeeds.ItemGeneratedRssFeedSheet
import kotlin.math.abs
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun PodcastScreen(
  navKey: Podcast,
  viewModel: PodcastViewModel =
    hiltViewModel<PodcastViewModel, PodcastViewModel.Factory> { factory ->
      factory.create(navKey)
    },
  playerController: PlayerController,
  snackbarHostState: SnackbarHostState,
  onResume: () -> Unit,
  onEpisodeClicked: (String, String) -> Unit,
  onEditEpisodeClicked: (String, String) -> Unit,
  onFetchEpisodeSuccess: (String) -> Unit,
) {
  OnScreenResume(onResume)
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val scope = rememberCoroutineScope()
  val context = LocalContext.current
  val clipboardManager = LocalClipboard.current
  val publicFeedLabel = stringResource(R.string.public_feed_url)
  val copiedMessage = stringResource(R.string.rss_url_copied)
  val openSuccessMessage = stringResource(R.string.generated_rss_feed_opened)
  val closeSuccessMessage = stringResource(R.string.rss_feed_closed)
  val openFailureMessage = stringResource(R.string.failed_to_open_generated_rss_feed)
  val closeFailureMessage = stringResource(R.string.failed_to_close_rss_feed)
  var showRssFeedSheet by rememberSaveable { mutableStateOf(false) }
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

  LaunchedEffect(uiState.apiState) {
    when (val state = uiState.apiState) {
      is PodcastApiState.AddSuccess -> {
        viewModel.onEvent(PodcastEvent.ResetApiState)
        onFetchEpisodeSuccess(viewModel.id)
      }
      is PodcastApiState.AddFailure -> {
        scope.launch { snackbarHostState.showErrorSnackbar(state.message) }
        viewModel.onEvent(PodcastEvent.ResetApiState)
      }
      is PodcastApiState.DeleteFailure -> {
        scope.launch { snackbarHostState.showErrorSnackbar(state.message) }
        viewModel.onEvent(PodcastEvent.SelectionMode(false, ""))
        viewModel.onEvent(PodcastEvent.ResetApiState)
      }
      is PodcastApiState.DeleteSuccess -> {
        val message =
          context.resources.getQuantityString(
            R.plurals.success_delete_episode_count,
            state.size,
            state.size,
          )
        scope.launch { snackbarHostState.showSuccessSnackbar(message) }
        viewModel.onEvent(PodcastEvent.SelectionMode(false, ""))
        viewModel.onEvent(PodcastEvent.ResetApiState)
      }
      is PodcastApiState.OpenRssFeedFailure -> {
        scope.launch {
          snackbarHostState.showErrorSnackbar(state.message.ifBlank { openFailureMessage })
        }
        viewModel.onEvent(PodcastEvent.ResetApiState)
      }
      PodcastApiState.OpenRssFeedSuccess -> {
        scope.launch { snackbarHostState.showSuccessSnackbar(openSuccessMessage) }
        viewModel.onEvent(PodcastEvent.ResetApiState)
      }
      is PodcastApiState.CloseRssFeedFailure -> {
        scope.launch {
          snackbarHostState.showErrorSnackbar(state.message.ifBlank { closeFailureMessage })
        }
        viewModel.onEvent(PodcastEvent.ResetApiState)
      }
      PodcastApiState.CloseRssFeedSuccess -> {
        showRssFeedSheet = false
        scope.launch { snackbarHostState.showSuccessSnackbar(closeSuccessMessage) }
        viewModel.onEvent(PodcastEvent.ResetApiState)
      }
      is PodcastApiState.RefreshFailure -> {
        scope.launch { snackbarHostState.showErrorSnackbar(state.message) }
        viewModel.onEvent(PodcastEvent.ResetApiState)
      }
      else -> Unit
    }
  }

  if (showRssFeedSheet && uiState.generatedRssFeed.isVisible) {
    ItemGeneratedRssFeedSheet(
      sheetState = sheetState,
      title = uiState.title,
      rssFeed = uiState.generatedRssFeed,
      isProcessing =
        uiState.apiState == PodcastApiState.OpenRssFeedLoading ||
          uiState.apiState == PodcastApiState.CloseRssFeedLoading,
      onDismiss = { showRssFeedSheet = false },
      onCopyUrl = { value ->
        scope.launch {
          clipboardManager.setClipEntry(ClipData.newPlainText(publicFeedLabel, value).toClipEntry())
          snackbarHostState.showSuccessSnackbar(copiedMessage)
        }
      },
      onOpenFeed = { details -> viewModel.onEvent(PodcastEvent.OpenGeneratedRssFeed(details)) },
      onCloseFeed = { feedId -> viewModel.onEvent(PodcastEvent.CloseGeneratedRssFeed(feedId)) },
      onShowMessage = { message ->
        scope.launch { snackbarHostState.showErrorSnackbar(message) }
      },
    )
  }

  if (uiState.state == GenericState.Success) {
    PodcastScreenContent(
      uiState = uiState,
      id = viewModel.id,
      snackbarHostState = snackbarHostState,
      onEvent = viewModel::onEvent,
      onGeneratedRssFeedClicked = {
        showRssFeedSheet = true
        scope.launch { sheetState.show() }
      },
      onEpisodeClicked = onEpisodeClicked,
      onEditEpisodeClicked = onEditEpisodeClicked,
      onPlayClicked = { itemId, episodeId, _ ->
        playerController.onEvent(PlayerEvent.PlayPodcast(itemId, episodeId))
      },
    )
  }
}

@Composable
fun PodcastScreenContent(
  uiState: PodcastUiState =
    PodcastUiState(
      state = GenericState.Success,
      title = Defaults.TITLE,
      author = Defaults.AUTHOR_NAME,
      cover = Defaults.IMAGE_URL,
      description = Defaults.DESCRIPTION,
      episodes = Defaults.EPISODES,
      isSelectionMode = true,
    ),
  id: String = Defaults.BOOK_ID,
  snackbarHostState: SnackbarHostState = SnackbarHostState(),
  onEvent: (PodcastEvent) -> Unit = {},
  onGeneratedRssFeedClicked: () -> Unit = {},
  onEpisodeClicked: (String, String) -> Unit = { _, _ -> },
  onEditEpisodeClicked: (String, String) -> Unit = { _, _ -> },
  onPlayClicked: (String, String, Boolean) -> Unit = { _, _, _ -> },
) {
  BackHandler(enabled = uiState.isSelectionMode) { onEvent(PodcastEvent.SelectionMode(false, "")) }
  // Episode list controls live here, next to the list they change. The filter starts from the
  // library's "show only downloaded" preference.
  var onlyDownloaded by rememberSaveable {
    mutableStateOf(uiState.prefs.displayPrefs.filter.isDownloaded())
  }
  var listenFilter by rememberSaveable { mutableStateOf(EpisodeListenFilter.All) }
  var sortField by rememberSaveable { mutableStateOf(EpisodeSortField.Date) }
  var descending by rememberSaveable { mutableStateOf(false) }
  // The field shows [input] at once; the list filters by [query], which follows it after a pause.
  var input by rememberSaveable { mutableStateOf("") }
  var query by rememberSaveable { mutableStateOf("") }
  LaunchedEffect(input) {
    if (input != query) {
      delay(300)
      query = input
    }
  }
  val filtered =
    (if (onlyDownloaded) uiState.episodes.filter { it.download.state.isDownloaded() }
      else uiState.episodes)
      .filter { listenFilter.matches(it) }
      .filter { matchesEpisodeSearch(it, query) }
  // The mapper delivers newest first. The list is laid out in reverse, so the first element is
  // shown at the bottom: pass the top-to-bottom order reversed.
  val episodes = sortedForDisplay(filtered, sortField, descending).asReversed()
  val count = uiState.selectedEpisodeIds.size
  val selectedActionEpisode = uiState.episodes.find { it.episodeId == uiState.actionSheetEpisodeId }
  val listState = rememberLazyListState()
  val scope = rememberCoroutineScope()
  val thresholdPx = with(LocalDensity.current) { 72.dp.toPx() }
  val currentOnEvent by rememberUpdatedState(onEvent)
  // The list is reversed: index 0 is the bottom (newest) and the last index is the top.
  val pullRefresh =
    remember(thresholdPx) {
      EdgePullRefresh(thresholdPx) { currentOnEvent(PodcastEvent.Refresh) }
    }
  // The header (Episodes bar, description, artwork) is the last item of the reversed list. While
  // any of it shows, the bar's own arrow jumps to the bottom and a floating button would cover the
  // artwork; once it scrolls away, the floating button jumps back to it.
  val headerVisible by remember {
    derivedStateOf { listState.layoutInfo.visibleItemsInfo.any { it.key == "header" } }
  }
  val canJumpToTop = !headerVisible
  // The list is anchored at its bottom item, so when the filter or the search changes the number of
  // episodes, a header that was in view drifts out of it (and the search field loses its focus and
  // keyboard). The composition that sees the new count still reads the previous layout, so it
  // records whether the header was in view; the effect then puts the header back.
  val countChange = remember { CountChange(episodes.size) }
  countChange.observe(episodes.size, headerVisible)
  LaunchedEffect(episodes.size) {
    if (countChange.headerWasVisible) {
      listState.scrollToItem(listState.layoutInfo.totalItemsCount - 1)
    }
  }

  // Reversing the order moves the keyed item the list is anchored to, which jumps the page. The
  // list has as many items afterwards, so restoring the same index and offset keeps the scroll at
  // the same distance from the top.
  var directionAnchor by remember { mutableStateOf<Pair<Int, Int>?>(null) }
  LaunchedEffect(descending) {
    directionAnchor?.let { (index, offset) -> listState.scrollToItem(index, offset) }
    directionAnchor = null
  }

  Column(modifier = Modifier.fillMaxSize()) {
    EpisodeSearchField(
      input = input,
      onInputChange = { input = it },
      matches = if (query.isBlank()) null else episodes,
    )
    Box(modifier = Modifier.weight(1f)) {
      LazyColumn(
        modifier =
          Modifier.fillMaxSize()
            .nestedScroll(pullRefresh)
            .mySharedBound(Animations.containerKey(id)),
        state = listState,
        reverseLayout = true,
      ) {
        item(key = "bottom-spacer") { Spacer(modifier = Modifier.height(12.dp)) }
        // Stable keys keep the header, and the search field's focus, in place while the list
        // shrinks and grows under the typed query.
        items(episodes, key = { it.episodeId }) { episode ->
          val isSelected = uiState.selectedEpisodeIds.contains(episode.episodeId)
          HorizontalDivider()
          EpisodeItem(
            id,
            uiState.title,
            episode,
            isSelected,
            uiState.canEditEpisode || uiState.canDeleteEpisode,
            onEvent,
            onEpisodeClicked,
            onPlayClicked,
            snackbarHostState,
            uiState.isSelectionMode,
          )
        }
        if (uiState.episodesLoading) {
          item(key = "episodes-loading") {
            Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
              CircularProgressIndicator()
            }
          }
        }
        item(key = "header") {
          Header(
            canAddEpisode = uiState.canAddEpisode,
            showGeneratedRssFeed = uiState.generatedRssFeed.isVisible,
            onlyDownloaded = onlyDownloaded,
            onToggleOnlyDownloaded = { onlyDownloaded = !onlyDownloaded },
            listenFilter = listenFilter,
            onListenFilterChange = { listenFilter = it },
            sortField = sortField,
            onSortFieldChange = { sortField = it },
            descending = descending,
            onToggleDirection = {
              directionAnchor =
                listState.firstVisibleItemIndex to listState.firstVisibleItemScrollOffset
              descending = !descending
            },
            state = uiState.apiState,
            onGeneratedRssFeedClicked = onGeneratedRssFeedClicked,
            onEvent = onEvent,
            showJumpToBottom = !canJumpToTop,
            onJumpToBottom = { scope.launch { listState.scrollToItem(0) } },
          )
          Spacer(modifier = Modifier.height(16.dp))

          ExpandShrinkText(Modifier.padding(horizontal = 16.dp), uiState.description)

          ItemDetail(
            id,
            uiState.cover,
            uiState.title,
            uiState.author,
            modifier = Modifier.padding(horizontal = 16.dp),
          )
        }
      }
      if (uiState.apiState == PodcastApiState.RefreshLoading) {
        LinearProgressIndicator(modifier = Modifier.fillMaxWidth().align(Alignment.TopCenter))
      }
      // Top right, clear of the play buttons at the bottom of each row.
      if (canJumpToTop) {
        SmallFloatingActionButton(
          onClick = { scope.launch { listState.scrollToItem(episodes.size + 1) } },
          modifier = Modifier.align(Alignment.TopEnd).padding(12.dp),
        ) {
          Icon(
            painter = painterResource(id = R.drawable.arrow_upward),
            contentDescription = stringResource(R.string.jump_to_top),
          )
        }
      }
    }
    AnimatedVisibility(uiState.isSelectionMode) {
      DeleteSection(
        count = count,
        initialHardDelete = uiState.prefs.crudPrefs.episodeHardDelete,
        autoSelectFinished = uiState.prefs.crudPrefs.episodeAutoSelectFinished,
        onDeleteClick = { onEvent(PodcastEvent.DeleteEpisode(it)) },
        onAutoSelectFinishedChange = { onEvent(PodcastEvent.SwitchAutoSelectFinished(it)) },
      )
    }
  }

  selectedActionEpisode?.let { episode ->
    EpisodeActionSheet(
      title = episode.title,
      podcastTitle = uiState.title,
      publishedAt = episode.publishedAt,
      canEdit = uiState.canEditEpisode,
      canDelete = uiState.canDeleteEpisode,
      onDismiss = { onEvent(PodcastEvent.DismissEpisodeActions) },
      onEdit = {
        onEvent(PodcastEvent.DismissEpisodeActions)
        onEditEpisodeClicked(id, episode.episodeId)
      },
      onDelete = { onEvent(PodcastEvent.StartDeleteSelection(episode.episodeId)) },
    )
  }
}

@Composable
private fun Header(
  canAddEpisode: Boolean,
  showGeneratedRssFeed: Boolean,
  onlyDownloaded: Boolean,
  onToggleOnlyDownloaded: () -> Unit,
  listenFilter: EpisodeListenFilter,
  onListenFilterChange: (EpisodeListenFilter) -> Unit,
  sortField: EpisodeSortField,
  onSortFieldChange: (EpisodeSortField) -> Unit,
  descending: Boolean,
  onToggleDirection: () -> Unit,
  state: PodcastApiState,
  onGeneratedRssFeedClicked: () -> Unit,
  onEvent: (PodcastEvent) -> Unit,
  showJumpToBottom: Boolean,
  onJumpToBottom: () -> Unit,
) {
  Row(
    modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(
      modifier = Modifier.weight(1f),
      text = stringResource(R.string.episodes),
      style = MaterialTheme.typography.headlineMedium,
      textAlign = TextAlign.Left,
    )

    if (showJumpToBottom) {
      // Same look as the jump-to-top button.
      SmallFloatingActionButton(
        onClick = onJumpToBottom,
        modifier = Modifier.padding(end = 12.dp),
      ) {
        Icon(
          painter = painterResource(id = R.drawable.arrow_downward),
          contentDescription = stringResource(R.string.jump_to_bottom),
        )
      }
    }

    if (showGeneratedRssFeed) {
      Icon(
        painter = painterResource(id = R.drawable.rss),
        contentDescription = stringResource(R.string.generated_rss_feed),
        modifier = Modifier.padding(end = 12.dp).clickable(onClick = onGeneratedRssFeedClicked),
      )
    }

    if (canAddEpisode) {
      VisibilityCircular(state == PodcastApiState.AddLoading) {
        Icon(
          painter = painterResource(id = R.drawable.search),
          contentDescription = stringResource(R.string.search_podcast),
          modifier = Modifier.clickable { onEvent(PodcastEvent.AddEpisode) },
        )
      }
    }
  }
  EpisodeListControls(
    onlyDownloaded = onlyDownloaded,
    onToggleOnlyDownloaded = onToggleOnlyDownloaded,
    listenFilter = listenFilter,
    onListenFilterChange = onListenFilterChange,
    sortField = sortField,
    onSortFieldChange = onSortFieldChange,
    descending = descending,
    onToggleDirection = onToggleDirection,
  )
}

/**
 * The search field sits outside the lazy list, so rebuilding the list (loading finishes, the filter
 * or the query changes the episode count) never disposes it: it keeps its focus and the keyboard.
 */
@Composable
private fun EpisodeSearchField(
  input: String,
  onInputChange: (String) -> Unit,
  matches: List<Episode>?,
) {
  // The matches are announced above the field: the list is below it, hidden by the keyboard.
  matches?.let {
    Text(
      modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 4.dp),
      text =
        if (it.size == 1) {
          val episode = it.single()
          if (episode.number.isBlank()) episode.title else "#${episode.number} · ${episode.title}"
        } else pluralStringResource(R.plurals.search_match_count, it.size, it.size),
      style = MaterialTheme.typography.bodyMedium,
    )
  }
  val focusManager = LocalFocusManager.current
  OutlinedTextField(
    value = input,
    onValueChange = onInputChange,
    modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
    singleLine = true,
    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
    keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
    placeholder = { Text(stringResource(R.string.search_episodes)) },
    leadingIcon = {
      Icon(painter = painterResource(id = R.drawable.search), contentDescription = null)
    },
    trailingIcon = {
      // Always shown: clears the text, and with no text left dismisses the keyboard.
      IconButton(
        onClick = {
          if (input.isEmpty()) focusManager.clearFocus() else onInputChange("")
        },
      ) {
        Icon(
          painter = painterResource(id = R.drawable.close),
          contentDescription = stringResource(R.string.clear_search),
        )
      }
    },
  )
}

/** Remembers, per change of the episode count, whether the header was in view just before it. */
private class CountChange(private var count: Int) {
  var headerWasVisible = false
    private set

  fun observe(newCount: Int, headerVisible: Boolean) {
    if (newCount == count) return
    count = newCount
    headerWasVisible = headerVisible
  }
}

/** True when the episode's title contains [query], or its number starts with or equals it. */
internal fun matchesEpisodeSearch(episode: Episode, query: String): Boolean {
  val q = query.trim()
  if (q.isEmpty()) return true
  return episode.title.contains(q, ignoreCase = true) || episode.number.startsWith(q)
}

/**
 * Asks for a refresh when a drag ends after pushing past either end of the list: [onPostScroll]
 * sees only the part of the drag the list could not use, summed over one uninterrupted drag.
 */
private class EdgePullRefresh(private val thresholdPx: Float, private val onRefresh: () -> Unit) :
  NestedScrollConnection {
  private var pulled = 0f

  override fun onPostScroll(
    consumed: Offset,
    available: Offset,
    source: NestedScrollSource,
  ): Offset {
    if (source == NestedScrollSource.UserInput) {
      pulled = if (available.y == 0f) 0f else pulled + available.y
    }
    return Offset.Zero
  }

  override suspend fun onPreFling(available: Velocity): Velocity {
    if (abs(pulled) > thresholdPx) onRefresh()
    pulled = 0f
    return Velocity.Zero
  }
}

/** What the episode list is sorted by. */
enum class EpisodeSortField(val label: Int) {
  Date(R.string.sort_field_date),
  Title(R.string.sort_field_title),
  LastPlayed(R.string.sort_field_last_played),
  /** The saved playback position as an absolute time. */
  Position(R.string.sort_field_position),
  /** The saved playback position as a share of the episode's length. */
  Percent(R.string.sort_field_percent),
}

/**
 * Which episodes the list shows by listening state; the choices are mutually exclusive.
 * [HasPosition] leaves out episodes that were finished or reset, which keep no playback position.
 */
enum class EpisodeListenFilter(val label: Int) {
  All(R.string.listen_filter_all),
  HasPosition(R.string.listen_filter_has_position),
  Listened(R.string.listen_filter_listened);

  fun matches(episode: Episode): Boolean =
    when (this) {
      All -> true
      HasPosition -> !episode.isFinished && episode.progress > 0f
      Listened -> episode.lastPlayed > 0L
    }
}

/** The episodes in the order they should read from top to bottom. */
internal fun sortedForDisplay(
  newestFirst: List<Episode>,
  field: EpisodeSortField,
  descending: Boolean,
): List<Episode> {
  val ascending =
    when (field) {
      EpisodeSortField.Date -> newestFirst.asReversed()
      EpisodeSortField.Title -> newestFirst.sortedBy { it.title.lowercase() }
      EpisodeSortField.LastPlayed -> newestFirst.sortedBy { it.lastPlayed }
      EpisodeSortField.Position -> newestFirst.sortedBy { it.position }
      EpisodeSortField.Percent -> newestFirst.sortedBy { it.progress }
    }
  val hasValue: ((Episode) -> Boolean)? =
    when (field) {
      EpisodeSortField.LastPlayed -> { it -> it.lastPlayed > 0L }
      EpisodeSortField.Position -> { it -> it.position > 0.0 }
      EpisodeSortField.Percent -> { it -> it.progress > 0f }
      else -> null
    }
  if (hasValue != null) {
    // Episodes without a value follow every episode with one, whichever way the list runs.
    val (with, without) = ascending.partition(hasValue)
    return if (descending) with.asReversed() + without else with + without
  }
  return if (descending) ascending.asReversed() else ascending
}

/** Filter and sort controls for the episode list, shown directly above it. */
@Composable
private fun EpisodeListControls(
  onlyDownloaded: Boolean,
  onToggleOnlyDownloaded: () -> Unit,
  listenFilter: EpisodeListenFilter,
  onListenFilterChange: (EpisodeListenFilter) -> Unit,
  sortField: EpisodeSortField,
  onSortFieldChange: (EpisodeSortField) -> Unit,
  descending: Boolean,
  onToggleDirection: () -> Unit,
) {
  var fieldMenuOpen by remember { mutableStateOf(false) }
  // A stacked group, not a dropdown: the initial filter is one tap, and it stays reachable at the
  // top of the list.
  val listenFilterLabels = EpisodeListenFilter.entries.associateWith { stringResource(it.label) }
  MySegmentedButton(
    modifier = Modifier.padding(start = 16.dp, end = 16.dp),
    options = EpisodeListenFilter.entries,
    selectedValue = listenFilter,
    optionLabel = { listenFilterLabels.getValue(it) },
    onClick = onListenFilterChange,
  )
  // A flow layout: with three controls the sort group no longer fits beside the chips on a
  // narrow screen, and a plain Row squeezed its label into one character per line.
  FlowRow(
    modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
    horizontalArrangement = Arrangement.spacedBy(8.dp),
    verticalArrangement = Arrangement.spacedBy(4.dp),
  ) {
    FilterChip(
      selected = onlyDownloaded,
      onClick = onToggleOnlyDownloaded,
      label = { Text(stringResource(R.string.downloaded)) },
    )
    // One control group: the left half names the field and opens a menu, the right half flips
    // the direction without a menu.
    Row {
      OutlinedButton(
        onClick = { fieldMenuOpen = true },
        shape = RoundedCornerShape(topStart = 8.dp, bottomStart = 8.dp),
      ) {
        Text(stringResource(sortField.label))
        DropdownMenu(expanded = fieldMenuOpen, onDismissRequest = { fieldMenuOpen = false }) {
          EpisodeSortField.entries.forEach { field ->
            DropdownMenuItem(
              text = { Text(stringResource(field.label)) },
              onClick = {
                fieldMenuOpen = false
                onSortFieldChange(field)
              },
            )
          }
        }
      }
      OutlinedButton(
        onClick = onToggleDirection,
        shape = RoundedCornerShape(topEnd = 8.dp, bottomEnd = 8.dp),
      ) {
        Text(
          stringResource(
            when {
              sortField == EpisodeSortField.Date && descending -> R.string.newest_first
              sortField == EpisodeSortField.Date -> R.string.oldest_first
              sortField == EpisodeSortField.LastPlayed && descending -> R.string.most_recent_first
              sortField == EpisodeSortField.LastPlayed -> R.string.least_recent_first
              sortField == EpisodeSortField.Position || sortField == EpisodeSortField.Percent ->
                if (descending) R.string.most_progress_first else R.string.least_progress_first
              descending -> R.string.sort_z_to_a
              else -> R.string.sort_a_to_z
            },
          ),
        )
      }
    }
  }
}

@Composable
private fun DeleteSection(
  count: Int,
  initialHardDelete: Boolean,
  initialShowDeleteDialog: Boolean = false,
  autoSelectFinished: Boolean = false,
  onDeleteClick: (Boolean) -> Unit,
  onAutoSelectFinishedChange: (Boolean) -> Unit,
) {
  var showDeleteDialog by
    remember(initialShowDeleteDialog) { mutableStateOf(initialShowDeleteDialog) }
  var hardDelete by remember { mutableStateOf(initialHardDelete) }

  Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
    CheckboxRow(
      modifier = Modifier.fillMaxWidth(),
      checked = autoSelectFinished,
      text = stringResource(R.string.auto_select_finished_episodes),
      onCheckedChange = onAutoSelectFinishedChange,
      wholeRowClickable = true,
    )
    ListDeleteButton(
      modifier = Modifier.fillMaxWidth(),
      count = count,
      noneText = R.string.no_episodes_selected,
      typeText = R.plurals.plurals_episode,
      onClick = { showDeleteDialog = true },
    )
  }

  val dialogText =
    if (count == 1) stringResource(R.string.dialog_delete_episode)
    else stringResource(R.string.dialog_delete_episodes)
  MyAlertDialogWithCheckbox(
    title = stringResource(R.string.delete),
    text = dialogText,
    showDialog = showDeleteDialog,
    confirmText = stringResource(R.string.delete),
    dismissText = stringResource(R.string.cancel),
    onConfirm = {
      onDeleteClick(hardDelete)
      showDeleteDialog = false
    },
    onDismiss = { showDeleteDialog = false },
    checkboxChecked = hardDelete,
    onCheckboxChange = { hardDelete = it },
    checkboxText = stringResource(R.string.delete_from_file_system),
  )
}

@ShelfDroidPreview
@Composable
fun PodcastScreenContentPreview() {
  AnimatedPreviewWrapper(dynamicColor = false) { PodcastScreenContent() }
}

@ShelfDroidPreview
@Composable
fun PodcastScreenContentDynamicPreview() {
  AnimatedPreviewWrapper(dynamicColor = true) { PodcastScreenContent() }
}

@ShelfDroidPreview
@Composable
private fun DeleteSectionDialogPreview() {
  AnimatedPreviewWrapper(dynamicColor = false) {
    DeleteSection(
      count = 2,
      initialHardDelete = true,
      initialShowDeleteDialog = true,
      autoSelectFinished = true,
      onDeleteClick = {},
      onAutoSelectFinishedChange = {},
    )
  }
}
