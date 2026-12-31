package dev.halim.shelfdroid.core.data.sync

import dev.halim.core.network.response.login.User
import dev.halim.shelfdroid.core.data.listening.BookmarkRepository
import dev.halim.shelfdroid.core.data.listening.ProgressRepository
import dev.halim.shelfdroid.core.data.prefs.PrefsRepository
import dev.halim.shelfdroid.core.data.users.UserRepository
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertTrue
import org.junit.Test
import org.mockito.Mockito.doReturn
import org.mockito.Mockito.mock
import org.mockito.Mockito.never
import org.mockito.Mockito.verify

class CurrentUserSynchronizerTest {

  private class Fixture {
    val users = mock(UserRepository::class.java)
    val progress = mock(ProgressRepository::class.java)
    val prefs = mock(PrefsRepository::class.java)
    val synchronizer =
      CurrentUserSynchronizer(users, progress, mock(BookmarkRepository::class.java), prefs)

    init {
      doReturn(emptyFlow<dev.halim.shelfdroid.core.prefs.UserPrefs?>()).`when`(prefs).userPrefs
    }
  }

  @Test
  fun synchronize_readsMe_andNeverAuthorizes() = runTest {
    val fixture = Fixture()
    val user = mock(User::class.java)
    doReturn(Result.success(user)).`when`(fixture.users).me()

    val result = fixture.synchronizer.synchronize()

    assertTrue(result.isSuccess)
    verify(fixture.progress).replaceUserProgress(user)
    verify(fixture.users, never()).authorize()
  }

  @Test
  fun synchronize_fails_whenMeFails_withoutAuthorizing() = runTest {
    val fixture = Fixture()
    doReturn(Result.failure<User>(IllegalStateException("offline"))).`when`(fixture.users).me()

    val result = fixture.synchronizer.synchronize()

    assertTrue(result.isFailure)
    verify(fixture.users, never()).authorize()
  }
}
