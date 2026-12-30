package dev.halim.shelfdroid.core.data.sync

import dev.halim.shelfdroid.core.prefs.UserPrefs
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class SyncCoordinatorTest {

  @Test
  fun prepareSync_skipsCurrentUserAfterLogin_andSyncsItWhenUserRequested() = runTest {
    val events = mutableListOf<SyncEvent>()
    val coordinator =
      SyncCoordinator(
        refreshCurrentUser = { events += SyncEvent.UserRequested },
        readUserPrefs = { null },
        refreshAdminData = {},
      )

    coordinator.prepareSync(SyncEvent.AfterLogin)
    coordinator.prepareSync(SyncEvent.UserRequested)

    assertEquals(listOf(SyncEvent.UserRequested), events)
  }

  @Test
  fun syncBackgroundData_refreshesAdminDataForAdmin() = runTest {
    var adminRefresh: Boolean? = null
    val coordinator =
      SyncCoordinator(
        refreshCurrentUser = {},
        readUserPrefs = { UserPrefs(id = "admin", isAdmin = true) },
        refreshAdminData = { adminRefresh = it },
      )

    coordinator.syncBackgroundData()

    assertEquals(true, adminRefresh)
  }

  @Test
  fun syncBackgroundData_skipsAdminDataForNonAdmin() = runTest {
    var adminRefresh: Boolean? = null
    val coordinator =
      SyncCoordinator(
        refreshCurrentUser = {},
        readUserPrefs = { UserPrefs(id = "listener") },
        refreshAdminData = { adminRefresh = it },
      )

    coordinator.syncBackgroundData()

    assertEquals(false, adminRefresh)
  }
}
