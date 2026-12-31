package dev.halim.shelfdroid.core.data.sync

import dev.halim.core.network.response.login.User
import dev.halim.shelfdroid.core.data.listening.BookmarkRepository
import dev.halim.shelfdroid.core.data.listening.ProgressRepository
import dev.halim.shelfdroid.core.data.prefs.PrefsRepository
import dev.halim.shelfdroid.core.data.users.UserRepository
import dev.halim.shelfdroid.core.prefs.ServerPrefs
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertTrue
import org.junit.Test
import org.mockito.Mockito.doReturn
import org.mockito.Mockito.mock
import org.mockito.Mockito.never
import org.mockito.Mockito.verify

class CurrentUserSynchronizerTest {

  private val hour = 60L * 60 * 1000
  private val now = 100L * 24 * hour

  private class Fixture(authorizedAt: Long) {
    val users = mock(UserRepository::class.java)
    val prefs = mock(PrefsRepository::class.java)
    val synchronizer =
      CurrentUserSynchronizer(
        users,
        mock(ProgressRepository::class.java),
        mock(BookmarkRepository::class.java),
        prefs,
      )

    init {
      doReturn(flowOf(ServerPrefs(authorizedAt = authorizedAt))).`when`(prefs).serverPrefs
      doReturn(emptyFlow<dev.halim.shelfdroid.core.prefs.UserPrefs?>()).`when`(prefs).userPrefs
    }
  }

  @Test
  fun synchronize_readsMeNotAuthorize_whenAuthorizedLessThan24HoursAgo() = runTest {
    val fixture = Fixture(authorizedAt = now - 23 * hour)
    doReturn(Result.success(mock(User::class.java))).`when`(fixture.users).me()

    val result = fixture.synchronizer.synchronize(now)

    assertTrue(result.isSuccess)
    verify(fixture.users).me()
    verify(fixture.users, never()).authorize()
  }

  @Test
  fun synchronize_authorizes_whenAuthorizedAtLeast24HoursAgo() = runTest {
    val fixture = Fixture(authorizedAt = now - 24 * hour)
    doReturn(Result.failure<Nothing>(IllegalStateException("offline")))
      .`when`(fixture.users)
      .authorize()

    fixture.synchronizer.synchronize(now)

    verify(fixture.users).authorize()
    verify(fixture.users, never()).me()
  }

  @Test
  fun synchronize_authorizes_whenNeverAuthorized() = runTest {
    val fixture = Fixture(authorizedAt = 0L)
    doReturn(Result.failure<Nothing>(IllegalStateException("offline")))
      .`when`(fixture.users)
      .authorize()

    fixture.synchronizer.synchronize(now)

    verify(fixture.users).authorize()
  }
}
