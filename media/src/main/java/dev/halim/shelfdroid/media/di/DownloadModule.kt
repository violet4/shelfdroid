package dev.halim.shelfdroid.media.di

import android.content.Context
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.database.DatabaseProvider
import androidx.media3.database.StandaloneDatabaseProvider
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.cache.Cache
import androidx.media3.datasource.cache.NoOpCacheEvictor
import androidx.media3.datasource.cache.SimpleCache
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.offline.DownloadManager
import androidx.media3.exoplayer.offline.DownloadNotificationHelper
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import dev.halim.core.network.client.NetworkTag
import dev.halim.core.network.client.RequestTagInterceptor
import dev.halim.core.network.client.TaggedSocketFactory
import dev.halim.shelfdroid.core.datastore.DataStoreManager
import dev.halim.shelfdroid.download.DownloadNetworkPolicy
import dev.halim.shelfdroid.download.service.ShelfDownloadService.Companion.DOWNLOAD_NOTIFICATION_CHANNEL_ID
import dev.halim.shelfdroid.download.storage.book.BookDurableDownloadExporter
import dev.halim.shelfdroid.download.storage.podcast.PodcastDurableDownloadExporter
import dev.halim.shelfdroid.media.download.TerminalStateNotificationHelper
import java.io.File
import java.util.concurrent.Executors
import javax.inject.Singleton
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import okhttp3.ConnectionPool
import okhttp3.OkHttpClient

@OptIn(UnstableApi::class)
@Module
@InstallIn(SingletonComponent::class)
object DownloadModule {

  private const val DOWNLOAD_DIR = "downloads"

  @Provides
  @Singleton
  fun provideDatabaseProvider(@ApplicationContext context: Context): DatabaseProvider {
    return StandaloneDatabaseProvider(context)
  }

  @Provides
  @Singleton
  fun provideFileDirectory(@ApplicationContext context: Context): File {
    return context.getExternalFilesDir(null) ?: context.filesDir
  }

  @Provides
  @Singleton
  fun provideCache(databaseProvider: DatabaseProvider, fileDir: File): Cache {
    val cache = SimpleCache(File(fileDir, DOWNLOAD_DIR), NoOpCacheEvictor(), databaseProvider)

    return cache
  }

  @Provides
  @Singleton
  fun provideOkHttpDataSourceFactory(okHttpClient: OkHttpClient): DataSource.Factory {
    // Audio bytes (downloads and streaming) get their own tag and connection pool, so netstats
    // separates them from API calls and a tagged connection is never reused for the other kind.
    val audioClient =
      okHttpClient
        .newBuilder()
        .apply {
          // The API client's per-request tagger would re-tag audio sockets as SYNC.
          networkInterceptors().removeAll { it is RequestTagInterceptor }
        }
        .socketFactory(TaggedSocketFactory(NetworkTag.AUDIO))
        .connectionPool(ConnectionPool())
        .build()
    return OkHttpDataSource.Factory(audioClient)
  }

  @Provides
  @Singleton
  fun provideDownloadNotificationHelper(@ApplicationContext context: Context) =
    DownloadNotificationHelper(context, DOWNLOAD_NOTIFICATION_CHANNEL_ID)

  @Provides
  @Singleton
  fun provideDownloadManager(
    @ApplicationContext context: Context,
    databaseProvider: DatabaseProvider,
    cache: Cache,
    okhttpDataSourceFactory: DataSource.Factory,
    terminalStateNotificationHelper: TerminalStateNotificationHelper,
    bookDurableDownloadExporter: BookDurableDownloadExporter,
    podcastDurableDownloadExporter: PodcastDurableDownloadExporter,
    dataStoreManager: DataStoreManager,
  ): DownloadManager {
    val downloadManager =
      DownloadManager(
        context,
        databaseProvider,
        cache,
        okhttpDataSourceFactory,
        Executors.newFixedThreadPool(6),
      )
    // Set before any download can start, so a service the scheduler wakes without the UI still
    // honors the setting.
    val network = runBlocking { dataStoreManager.downloadPrefs.first().network }
    downloadManager.requirements = DownloadNetworkPolicy.requirements(network, false)
    downloadManager.addListener(terminalStateNotificationHelper)
    downloadManager.addListener(bookDurableDownloadExporter)
    downloadManager.addListener(podcastDurableDownloadExporter)
    return downloadManager
  }
}
