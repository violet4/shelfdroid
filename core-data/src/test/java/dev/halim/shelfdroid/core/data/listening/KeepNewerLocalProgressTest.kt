package dev.halim.shelfdroid.core.data.listening

import dev.halim.shelfdroid.core.database.ProgressEntity
import org.junit.Assert.assertEquals
import org.junit.Test

class KeepNewerLocalProgressTest {

  private fun row(item: String, episode: String?, currentTime: Double, lastUpdate: Long) =
    ProgressEntity(
      id = "$item-$episode",
      libraryItemId = item,
      episodeId = episode,
      mediaItemType = "podcastEpisode",
      progress = 0.0,
      duration = 7000.0,
      currentTime = currentTime,
      isFinished = 0,
      lastUpdate = lastUpdate,
    )

  @Test
  fun localPosition_survives_whenItIsNewerThanTheServers() {
    val server = listOf(row("i", "e", 4353.0, lastUpdate = 100))
    val local = listOf(row("i", "e", 6373.0, lastUpdate = 200))

    assertEquals(local, keepNewerLocal(server, local))
  }

  @Test
  fun serverPosition_wins_whenItIsNewerOrEqual() {
    val server = listOf(row("i", "e", 5000.0, lastUpdate = 300), row("i", "f", 1.0, lastUpdate = 50))
    val local = listOf(row("i", "e", 6373.0, lastUpdate = 200), row("i", "f", 2.0, lastUpdate = 50))

    assertEquals(server, keepNewerLocal(server, local))
  }

  @Test
  fun rowsMissingOnTheServer_areDropped_asBefore() {
    val server = listOf(row("i", "e", 1.0, lastUpdate = 10))
    val local = listOf(row("x", null, 9.0, lastUpdate = 999))

    assertEquals(server, keepNewerLocal(server, local))
  }
}
