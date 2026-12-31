package dev.halim.core.network.client

import org.junit.Assert.assertEquals
import org.junit.Test

class RequestTagInterceptorTest {

  private fun tag(path: String) = RequestTagInterceptor.categoryFor(path)

  @Test
  fun authPaths_areAuth() {
    assertEquals(NetworkTag.AUTH, tag("/login"))
    assertEquals(NetworkTag.AUTH, tag("/auth/refresh"))
    assertEquals(NetworkTag.AUTH, tag("/api/authorize"))
  }

  @Test
  fun progressAndSessions_areProgress() {
    assertEquals(NetworkTag.PROGRESS, tag("/api/me/progress/abc"))
    assertEquals(NetworkTag.PROGRESS, tag("/api/session/abc/sync"))
  }

  @Test
  fun covers_areCover() {
    assertEquals(NetworkTag.COVER, tag("/api/items/abc/cover"))
  }

  @Test
  fun adminLists_areAdmin() {
    assertEquals(NetworkTag.ADMIN, tag("/api/users"))
    assertEquals(NetworkTag.ADMIN, tag("/api/tags"))
  }

  @Test
  fun libraryAndMe_areSync() {
    assertEquals(NetworkTag.SYNC, tag("/api/me"))
    assertEquals(NetworkTag.SYNC, tag("/api/libraries/abc/items"))
    assertEquals(NetworkTag.SYNC, tag("/api/items/abc"))
  }
}
