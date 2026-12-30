package dev.halim.shelfdroid.download.storage

import android.os.Environment
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ReadableStoragePolicy @Inject constructor() {

  fun bookRelativePath(bookTitle: String, author: String?): String {
    val titleSegment = sanitizePathSegment(bookTitle)
    val authorSegment = sanitizePathSegment(author.orEmpty())
    return "${booksRootRelativePath()}${titleSegment}_${authorSegment}/"
  }

  fun podcastRelativePath(podcastTitle: String): String {
    return "${podcastsRootRelativePath()}${sanitizePathSegment(podcastTitle)}/"
  }

  fun booksRootRelativePath(): String {
    return "${Environment.DIRECTORY_DOWNLOADS}/ShelfDroid/books/"
  }

  fun podcastsRootRelativePath(): String {
    return "${Environment.DIRECTORY_DOWNLOADS}/ShelfDroid/podcasts/"
  }

  fun sanitizePathSegment(value: String): String {
    val sanitized =
      value
        .trim()
        .replace(RESERVED_CHARACTERS, "_")
        .replace(CONTROL_CHARACTERS, "")
        .replace(WHITESPACE_RUNS, " ")
        .trim()
        .trim('.')

    return sanitized.ifBlank { "untitled" }
  }

  private companion object {
    // Compiled once: a podcast list sanitizes the same title for each of its episodes.
    val RESERVED_CHARACTERS = Regex("""[\\/:*?"<>|]""")
    val CONTROL_CHARACTERS = Regex("""[\u0000-\u001f]""")
    val WHITESPACE_RUNS = Regex("""\s+""")
  }
}
