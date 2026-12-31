package dev.halim.shelfdroid.core.data.sync

import dev.halim.shelfdroid.core.data.tags.TagRepository
import dev.halim.shelfdroid.core.data.users.UserRepository
import dev.halim.shelfdroid.core.datastore.DataStoreManager
import javax.inject.Inject
import javax.inject.Named
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class AdminDataSynchronizer
@Inject
constructor(
  private val userRepository: UserRepository,
  private val tagRepository: TagRepository,
  private val dataStoreManager: DataStoreManager,
  @Named("io") private val ioScope: CoroutineScope,
) {

  /**
   * The users and tags lists change rarely, so a launch refreshes them at most once per
   * [REFRESH_INTERVAL_MS], counted from the last time both succeeded. The screens that show them
   * keep their own refresh.
   */
  fun refreshIfAdmin(isAdmin: Boolean, now: Long = System.currentTimeMillis()) {
    if (!isAdmin) return
    ioScope.launch {
      val refreshedAt = dataStoreManager.adminDataRefreshedAt.first()
      if (now - refreshedAt in 0 until REFRESH_INTERVAL_MS) return@launch
      val users = async { userRepository.refreshUsers() }
      val tags = async { tagRepository.refreshTags() }
      if (users.await().isSuccess && tags.await().isSuccess) {
        dataStoreManager.updateAdminDataRefreshedAt(now)
      }
    }
  }

  private companion object {
    const val REFRESH_INTERVAL_MS = 24L * 60 * 60 * 1000
  }
}
