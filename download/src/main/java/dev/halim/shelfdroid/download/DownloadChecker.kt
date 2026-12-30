package dev.halim.shelfdroid.download

/** Answers "is it downloaded" for many books and episodes from one catalog snapshot. */
class DownloadChecker(
  val isBookDownloaded:
    suspend (title: String, author: String?, filenames: List<String>) -> Boolean,
  val downloadedEpisodeIds:
    suspend (podcastTitle: String, filenameByEpisodeId: Map<String, String>) -> Set<String>,
)
