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

  // "short" is further in by share, "long" is further in by absolute time.
  private val byPosition =
    listOf(
      Episode(episodeId = "none"),
      Episode(episodeId = "short", position = 600.0, progress = 0.9f),
      Episode(episodeId = "long", position = 3000.0, progress = 0.4f),
    )

  @Test
  fun position_descending_ordersByAbsoluteTimeAndPutsEpisodesWithoutOneLast() {
    val ids =
      sortedForDisplay(byPosition, EpisodeSortField.Position, descending = true)
        .map(Episode::episodeId)

    assertEquals(listOf("long", "short", "none"), ids)
  }

  @Test
  fun percent_descending_ordersByShareAndPutsEpisodesWithoutOneLast() {
    val ids =
      sortedForDisplay(byPosition, EpisodeSortField.Percent, descending = true)
        .map(Episode::episodeId)

    assertEquals(listOf("short", "long", "none"), ids)
  }

  @Test
  fun percent_ascending_keepsEpisodesWithoutOneLast() {
    val ids =
      sortedForDisplay(byPosition, EpisodeSortField.Percent, descending = false)
        .map(Episode::episodeId)

    assertEquals(listOf("long", "short", "none"), ids)
  }
}
