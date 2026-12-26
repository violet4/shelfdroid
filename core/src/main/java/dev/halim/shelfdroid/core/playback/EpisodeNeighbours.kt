package dev.halim.shelfdroid.core.playback

/** A podcast episode with a numeric episode number; episodes without one are never neighbours. */
data class NumberedEpisode(val id: String, val number: Int, val title: String = "")

/**
 * The episodes before and after the current one in listening order. [previous] and [next] are null
 * at the start or end of the podcast.
 */
data class EpisodeNeighbours(
  val previous: NumberedEpisode?,
  val current: NumberedEpisode?,
  val next: NumberedEpisode?,
)

/** The episode number written in an episode's `episode` field, or null when it is not a number. */
fun parseEpisodeNumber(raw: String?): Int? = raw?.trim()?.toIntOrNull()

/**
 * The neighbours of the episode [currentId] by episode number, skipping numbers that are missing.
 * With [backwards] false, next is the smallest higher number; with it true, next is the largest
 * lower number and previous the smallest higher one.
 */
fun episodeNeighbours(
  episodes: List<NumberedEpisode>,
  currentId: String,
  backwards: Boolean = false,
): EpisodeNeighbours {
  val current = episodes.firstOrNull { it.id == currentId }
  val number = current?.number ?: return EpisodeNeighbours(null, null, null)
  val lower = episodes.filter { it.number < number }.maxByOrNull { it.number }
  val higher = episodes.filter { it.number > number }.minByOrNull { it.number }
  return if (backwards) EpisodeNeighbours(previous = higher, current = current, next = lower)
  else EpisodeNeighbours(previous = lower, current = current, next = higher)
}
