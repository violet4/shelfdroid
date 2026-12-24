package dev.halim.shelfdroid.core.ui.screen.podcast

import dev.halim.shelfdroid.core.data.screen.podcast.Episode
import org.junit.Assert.assertEquals
import org.junit.Test

class EpisodeSortTest {

  private val newestFirst =
    listOf(
      Episode(episodeId = "never"),
      Episode(episodeId = "old", lastPlayed = 10L),
      Episode(episodeId = "recent", lastPlayed = 30L),
      Episode(episodeId = "mid", lastPlayed = 20L),
    )

  @Test
  fun lastPlayed_descending_putsMostRecentFirstAndUnplayedLast() {
    val ids =
      sortedForDisplay(newestFirst, EpisodeSortField.LastPlayed, descending = true)
        .map(Episode::episodeId)

    assertEquals(listOf("recent", "mid", "old", "never"), ids)
  }

  @Test
  fun lastPlayed_ascending_putsOldestFirstAndUnplayedLast() {
    val ids =
      sortedForDisplay(newestFirst, EpisodeSortField.LastPlayed, descending = false)
        .map(Episode::episodeId)

    assertEquals(listOf("old", "mid", "recent", "never"), ids)
  }
}
