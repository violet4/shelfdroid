package dev.halim.shelfdroid.core.data.sync

import dev.halim.core.network.response.login.LoginResponse
import dev.halim.core.network.response.login.User
import dev.halim.core.network.response.login.UserType as NetworkUserType
import dev.halim.shelfdroid.core.UserType
import dev.halim.shelfdroid.core.data.listening.BookmarkRepository
import dev.halim.shelfdroid.core.data.listening.ProgressRepository
import dev.halim.shelfdroid.core.data.prefs.PrefsRepository
import dev.halim.shelfdroid.core.data.users.UserRepository
import dev.halim.shelfdroid.core.prefs.UserPrefs
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.firstOrNull

class CurrentUserSynchronizer
@Inject
constructor(
  private val userRepository: UserRepository,
  private val progressRepository: ProgressRepository,
  private val bookmarkRepository: BookmarkRepository,
  private val prefsRepository: PrefsRepository,
) {

  /**
   * Progress and bookmarks come from `GET /api/me` on every sync: the API client revalidates it by
   * ETag, so an unchanged user costs an empty 304. `POST /api/authorize` carries the same user plus
   * the server settings and cannot be revalidated, so it runs only when the stored settings are
   * older than [AUTHORIZE_INTERVAL_MS] (or were never read), and as the fallback when `/api/me`
   * fails.
   */
  suspend fun synchronize(now: Long = System.currentTimeMillis()): Result<Unit> {
    val authorizedAt = prefsRepository.serverPrefs.firstOrNull()?.authorizedAt ?: 0L
    if (now - authorizedAt < AUTHORIZE_INTERVAL_MS) {
      val me = userRepository.me().getOrNull()
      if (me != null) return replaceFromUser(me)
    }
    return authorizeAndReplace(now)
  }

  private suspend fun authorizeAndReplace(now: Long): Result<Unit> {
    val response = userRepository.authorize()
    val loginResponse =
      response.getOrNull() ?: return Result.failure(requireNotNull(response.exceptionOrNull()))
    return replaceFromUser(loginResponse.user) {
      updateDataStore(loginResponse, now)
    }
  }

  private suspend fun replaceFromUser(
    user: User,
    after: suspend () -> Unit = { updateUserPrefs(user) },
  ): Result<Unit> =
    try {
      progressRepository.replaceUserProgress(user)
      bookmarkRepository.replaceUserBookmarks(user)
      after()
      Result.success(Unit)
    } catch (error: Throwable) {
      if (error is CancellationException) throw error
      Result.failure(error)
    }

  private suspend fun updateDataStore(loginResponse: LoginResponse, now: Long) {
    updateUserPrefs(loginResponse.user)
    prefsRepository.updateServerPrefs(loginResponse.serverSettings, authorizedAt = now)
  }

  private suspend fun updateUserPrefs(user: User) {
    val old = prefsRepository.userPrefs.firstOrNull()?.copy()
    old?.let {
      val userPrefs =
        UserPrefs(
          id = user.id,
          username = user.username,
          type = UserType.toUserType(user.type.name),
          isAdmin = user.type == NetworkUserType.ADMIN || user.type == NetworkUserType.ROOT,
          download = user.permissions.download,
          upload = user.permissions.upload,
          delete = user.permissions.delete,
          update = user.permissions.update,
          accessToken = old.accessToken,
          refreshToken = old.refreshToken,
        )
      prefsRepository.updateUserPrefs(userPrefs)
    }
  }

  private companion object {
    /** How long server settings (version, log level) may be cached before authorize runs again. */
    const val AUTHORIZE_INTERVAL_MS = 24L * 60 * 60 * 1000
  }
}
