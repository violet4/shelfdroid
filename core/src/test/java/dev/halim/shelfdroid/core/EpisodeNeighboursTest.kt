package dev.halim.shelfdroid.core

import dev.halim.shelfdroid.core.playback.NumberedEpisode
import dev.halim.shelfdroid.core.playback.episodeNeighbours
import dev.halim.shelfdroid.core.playback.parseEpisodeNumber
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class EpisodeNeighboursTest {
  private val episodes = listOf(1, 2, 4, 7).map { NumberedEpisode("e$it", it) }

  @Test
  fun forwardSkipsMissingNumbers() {
    val n = episodeNeighbours(episodes, "e2")
    assertEquals("e1", n.previous?.id)
    assertEquals("e4", n.next?.id)
    assertEquals("e7", episodeNeighbours(episodes, "e4").next?.id)
  }

  @Test
  fun backwardsSwapsPreviousAndNext() {
    val n = episodeNeighbours(episodes, "e4", backwards = true)
    assertEquals("e7", n.previous?.id)
    assertEquals("e2", n.next?.id)
  }

  @Test
  fun noNeighbourAtTheEnds() {
    assertNull(episodeNeighbours(episodes, "e1").previous)
    assertNull(episodeNeighbours(episodes, "e7").next)
    assertNull(episodeNeighbours(episodes, "e7", backwards = true).previous)
  }

  @Test
  fun unknownEpisodeHasNoNeighbours() {
    val n = episodeNeighbours(episodes, "missing")
    assertNull(n.current)
    assertNull(n.next)
  }

  @Test
  fun parsesOnlyNumbers() {
    assertEquals(735, parseEpisodeNumber(" 735 "))
    assertNull(parseEpisodeNumber("S01E05"))
    assertNull(parseEpisodeNumber(null))
  }
}
