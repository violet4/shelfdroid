package dev.halim.shelfdroid.core.data.sync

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
   * Progress, bookmarks and permissions come from `GET /api/me`: the API client revalidates it by
   * ETag, so an unchanged user costs an empty 304. `POST /api/authorize` returns the same user plus
   * the server settings (version, log level) and cannot be revalidated, so a sync never calls it.
   * The version is stored at login, and the log level is read when the Logs screen opens.
   */
  suspend fun synchronize(): Result<Unit> {
    val response = userRepository.me()
    val user =
      response.getOrNull() ?: return Result.failure(requireNotNull(response.exceptionOrNull()))
    return try {
      progressRepository.replaceUserProgress(user)
      bookmarkRepository.replaceUserBookmarks(user)
      updateUserPrefs(user)
      Result.success(Unit)
    } catch (error: Throwable) {
      if (error is CancellationException) throw error
      Result.failure(error)
    }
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
}
