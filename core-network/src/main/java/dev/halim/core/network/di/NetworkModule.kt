package dev.halim.core.network.di

import android.content.Context
import com.skydoves.retrofit.adapters.result.ResultCallAdapterFactory
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import dev.halim.core.network.ApiService
import dev.halim.core.network.client.HostSelectionInterceptor
import dev.halim.core.network.client.SessionCookieJar
import dev.halim.core.network.client.TokenAuthenticator
import dev.halim.core.network.client.UserCertificateTrustManager
import dev.halim.core.network.connectivity.NetworkMonitor
import dev.halim.shelfdroid.core.AudiobookshelfBaseUrl
import dev.halim.shelfdroid.core.connectivity.ConnectivityObserver
import dev.halim.shelfdroid.core.datastore.DataStoreManager
import java.io.File
import javax.inject.Singleton
import javax.net.ssl.SSLContext
import kotlinx.serialization.json.Json
import okhttp3.Cache
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {
  private const val API_CACHE_DIR = "http-api"
  private const val API_CACHE_BYTES = 10L * 1024 * 1024

  @Provides
  fun providesConnectivityObserver(networkMonitor: NetworkMonitor): ConnectivityObserver =
    networkMonitor

  @Singleton
  @Provides
  fun providesJson(): Json {
    return Json {
      coerceInputValues = true
      ignoreUnknownKeys = true
      isLenient = true
      prettyPrint = true
      explicitNulls = false
    }
  }

  @Singleton
  @Provides
  fun providesOkHttpClient(
    dataStoreManager: DataStoreManager,
    tokenAuthenticator: TokenAuthenticator,
    sessionCookieJar: SessionCookieJar,
  ): OkHttpClient {
    val trustManager = UserCertificateTrustManager(dataStoreManager::currentTrustUserCertificates)
    val sslContext = SSLContext.getInstance("TLS").apply { init(null, arrayOf(trustManager), null) }
    return OkHttpClient.Builder()
      .sslSocketFactory(sslContext.socketFactory, trustManager)
      .addInterceptor(HostSelectionInterceptor(dataStoreManager))
      .cookieJar(sessionCookieJar)
      .authenticator(tokenAuthenticator)
      .build()
  }

  @Singleton
  @Provides
  fun providesRetrofit(
    json: Json,
    okHttpClient: OkHttpClient,
    @ApplicationContext context: Context,
  ): Retrofit {
    // API responses only: Audiobookshelf sends an ETag on JSON replies, so a list that did not
    // change comes back as an empty 304. Covers use the uncached client (Coil has its own cache).
    val apiClient =
      okHttpClient
        .newBuilder()
        .cache(Cache(File(context.cacheDir, API_CACHE_DIR), API_CACHE_BYTES))
        .build()
    return Retrofit.Builder()
      .baseUrl(AudiobookshelfBaseUrl.DEFAULT_VALUE)
      .client(apiClient)
      .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
      .addCallAdapterFactory(ResultCallAdapterFactory.create())
      .build()
  }

  @Singleton
  @Provides
  fun providesApiService(retrofit: Retrofit): ApiService {
    return retrofit.create(ApiService::class.java)
  }
}
