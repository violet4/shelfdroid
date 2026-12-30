package dev.halim.shelfdroid.core.data.library

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToOneOrNull
import dev.halim.core.network.response.libraryitem.Book
import dev.halim.shelfdroid.core.database.BookEntity
import dev.halim.shelfdroid.core.database.MyDatabase
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.Json

class BookLocalDataSource @Inject constructor(db: MyDatabase, private val json: Json) {

  private val queries = db.bookEntityQueries

  fun byId(libraryItemId: String): Book? {
    return queries.byLibraryItemId(libraryItemId).executeAsOneOrNull()?.let { entity ->
      json.decodeFromString(entity.media)
    }
  }

  fun flowById(libraryItemId: String): Flow<Book?> {
    return queries.byLibraryItemId(libraryItemId).asFlow().mapToOneOrNull(Dispatchers.IO).map {
      entity ->
      entity?.let { json.decodeFromString(it.media) }
    }
  }

  fun insert(libraryItemId: String, book: Book) {
    queries.insert(
      BookEntity(
        libraryItemId = libraryItemId,
        media = json.encodeToString(book),
        trackFilenames =
          book.audioTracks
            .map { it.metadata.filename }
            .filter { it.isNotBlank() }
            .joinToString("\n"),
      ),
    )
  }

  /** Library item id to its track filenames, read without decoding any Book JSON. */
  fun trackFilenamesByItemId(): Map<String, List<String>> =
    queries.allTrackFilenames().executeAsList().associate { row ->
      row.libraryItemId to row.trackFilenames.split('\n').filter { it.isNotEmpty() }
    }

  fun deleteById(libraryItemId: String) {
    queries.deleteByLibraryItemId(libraryItemId)
  }
}
