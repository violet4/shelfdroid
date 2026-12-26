package dev.halim.shelfdroid.core.ui.screen.podcast

import dev.halim.shelfdroid.core.data.screen.podcast.Episode
import org.junit.Assert.assertEquals
import org.junit.Test

class EpisodeListenFilterTest {

  private val episodes =
    listOf(
      Episode(episodeId = "never"),
      Episode(episodeId = "partway", progress = 0.4f, lastPlayed = 10L),
      Episode(episodeId = "finished", progress = 1f, isFinished = true, lastPlayed = 20L),
      Episode(episodeId = "reset", progress = 0f, lastPlayed = 30L),
    )

  private fun ids(filter: EpisodeListenFilter) =
    episodes.filter { filter.matches(it) }.map(Episode::episodeId)

  @Test
  fun all_showsEveryEpisode() {
    assertEquals(listOf("never", "partway", "finished", "reset"), ids(EpisodeListenFilter.All))
  }

  @Test
  fun listened_showsEveryEpisodePlayedAtAll() {
    assertEquals(listOf("partway", "finished", "reset"), ids(EpisodeListenFilter.Listened))
  }

  @Test
  fun hasPosition_leavesOutFinishedAndResetEpisodes() {
    assertEquals(listOf("partway"), ids(EpisodeListenFilter.HasPosition))
  }
}
