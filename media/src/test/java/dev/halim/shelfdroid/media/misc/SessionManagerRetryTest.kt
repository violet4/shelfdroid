package dev.halim.shelfdroid.media.misc

import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import org.junit.Assert.assertEquals
import org.junit.Test

class SessionManagerRetryTest {

  @Test
  fun retryDelay_doubles_fromThirtySeconds() {
    assertEquals(30.seconds, INITIAL_RETRY_DELAY)
    assertEquals(60.seconds, nextRetryDelay(30.seconds))
    assertEquals(120.seconds, nextRetryDelay(60.seconds))
  }

  @Test
  fun retryDelay_isCappedAtFifteenMinutes() {
    assertEquals(15.minutes, nextRetryDelay(10.minutes))
    assertEquals(15.minutes, nextRetryDelay(15.minutes))
  }
}
