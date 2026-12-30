package dev.halim.shelfdroid.core.data.sync

import dev.halim.shelfdroid.core.data.prefs.PrefsRepository
import dev.halim.shelfdroid.core.prefs.UserPrefs
import javax.inject.Inject
import kotlinx.coroutines.flow.firstOrNull

/**
 * Listening stats are not refreshed here: only the user-info screen reads them, and it fetches its
 * own user's stats when opened, so a launch-time fetch for every user was unused traffic.
 */
class SyncCoordinator
internal constructor(
  private val refreshCurrentUser: suspend () -> Unit,
  private val readUserPrefs: suspend () -> UserPrefs?,
  private val refreshAdminData: (Boolean) -> Unit,
) {

  @Inject
  constructor(
    currentUserSynchronizer: CurrentUserSynchronizer,
    adminDataSynchronizer: AdminDataSynchronizer,
    prefsRepository: PrefsRepository,
  ) : this(
    refreshCurrentUser = { currentUserSynchronizer.synchronize() },
    readUserPrefs = { prefsRepository.userPrefs.firstOrNull() },
    refreshAdminData = adminDataSynchronizer::refreshIfAdmin,
  )

  suspend fun prepareSync(event: SyncEvent) {
    if (event == SyncEvent.UserRequested) {
      refreshCurrentUser()
    }
  }

  suspend fun syncBackgroundData() {
    val userPrefs = readUserPrefs()
    refreshAdminData(userPrefs?.isAdmin == true)
  }
}
