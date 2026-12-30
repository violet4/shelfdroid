package dev.halim.shelfdroid.download.storage

import android.content.ContentResolver
import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.provider.MediaStore
import dagger.hilt.android.qualifiers.ApplicationContext
import dev.halim.shelfdroid.download.storage.book.BookDurableDownloadCatalog
import dev.halim.shelfdroid.download.storage.podcast.PodcastDurableDownloadCatalog
import javax.inject.Inject
import javax.inject.Named
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext

/** One audio file ShelfDroid saved on this device. */
data class DownloadedFile(
  val uri: Uri,
  val isBook: Boolean,
  /** Folder name below the books or podcasts root: a book or a podcast. */
  val folder: String,
  val filename: String,
  val sizeBytes: Long,
)

/** Lists and deletes every downloaded file, for the downloads page. */
@Singleton
class DownloadedFilesCatalog
@Inject
constructor(
  @ApplicationContext context: Context,
  private val storagePolicy: ReadableStoragePolicy,
  private val bookCatalog: BookDurableDownloadCatalog,
  private val podcastCatalog: PodcastDurableDownloadCatalog,
  @Named("ioDispatcher") private val ioDispatcher: CoroutineDispatcher,
) {
  private val resolver: ContentResolver = context.contentResolver

  suspend fun list(): List<DownloadedFile> =
    withContext(ioDispatcher) {
      query(storagePolicy.booksRootRelativePath(), isBook = true) +
        query(storagePolicy.podcastsRootRelativePath(), isBook = false)
    }

  suspend fun delete(files: List<DownloadedFile>) {
    withContext(ioDispatcher) { files.forEach { resolver.delete(it.uri, null, null) } }
    bookCatalog.refresh()
    podcastCatalog.refresh()
  }

  private fun query(root: String, isBook: Boolean): List<DownloadedFile> {
    val projection =
      arrayOf(
        MediaStore.Audio.Media._ID,
        MediaStore.MediaColumns.RELATIVE_PATH,
        MediaStore.MediaColumns.DISPLAY_NAME,
        MediaStore.MediaColumns.SIZE,
      )
    val files = mutableListOf<DownloadedFile>()
    resolver
      .query(
        MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
        projection,
        "${MediaStore.MediaColumns.RELATIVE_PATH} LIKE ?",
        arrayOf("$root%"),
        null,
      )
      ?.use { cursor ->
        val id = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
        val path = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.RELATIVE_PATH)
        val name = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.DISPLAY_NAME)
        val size = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.SIZE)
        while (cursor.moveToNext()) {
          files +=
            DownloadedFile(
              uri =
                ContentUris.withAppendedId(
                  MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                  cursor.getLong(id),
                ),
              isBook = isBook,
              folder = cursor.getString(path).removePrefix(root).trimEnd('/'),
              filename = cursor.getString(name),
              sizeBytes = cursor.getLong(size),
            )
        }
      }
    return files
  }
}
