package dev.halim.shelfdroid.core.data.library

import org.junit.Assert.assertEquals
import org.junit.Test

class ChangedItemIdsTest {
  @Test
  fun `nothing changed fetches nothing`() {
    assertEquals(
      emptyList<String>(),
      changedItemIds(mapOf("a" to 1L, "b" to 2L), mapOf("a" to 1L, "b" to 2L)),
    )
  }

  @Test
  fun `a new item and a newer item are fetched`() {
    assertEquals(
      listOf("b", "c"),
      changedItemIds(mapOf("a" to 1L, "b" to 3L, "c" to 1L), mapOf("a" to 1L, "b" to 2L)),
    )
  }

  @Test
  fun `an item only stored locally is not fetched`() {
    assertEquals(emptyList<String>(), changedItemIds(mapOf("a" to 1L), mapOf("a" to 1L, "z" to 5L)))
  }
}
