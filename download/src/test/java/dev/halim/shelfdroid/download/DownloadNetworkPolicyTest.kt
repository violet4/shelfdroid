package dev.halim.shelfdroid.download

import androidx.media3.exoplayer.scheduler.Requirements
import dev.halim.shelfdroid.core.prefs.DownloadNetwork
import org.junit.Assert.assertEquals
import org.junit.Test

class DownloadNetworkPolicyTest {
  private val mb = 1024L * 1024

  @Test
  fun `wifi only waits for an unmetered network unless overridden`() {
    // Media3 adds the NETWORK flag to NETWORK_UNMETERED, so compare whole Requirements.
    assertEquals(
      Requirements(Requirements.NETWORK_UNMETERED),
      DownloadNetworkPolicy.requirements(DownloadNetwork.WIFI_ONLY, false),
    )
    assertEquals(
      Requirements.NETWORK,
      DownloadNetworkPolicy.requirements(DownloadNetwork.WIFI_ONLY, true).requirements,
    )
  }

  @Test
  fun `ask and always allow any network`() {
    for (network in listOf(DownloadNetwork.ASK, DownloadNetwork.ALWAYS)) {
      assertEquals(
        Requirements.NETWORK,
        DownloadNetworkPolicy.requirements(network, false).requirements,
      )
    }
  }

  @Test
  fun `an unmetered network never asks`() {
    for (network in DownloadNetwork.entries) {
      assertEquals(NetworkDecision.Start, DownloadNetworkPolicy.decide(network, false, 900 * mb))
    }
  }

  @Test
  fun `always never asks on mobile data`() {
    assertEquals(
      NetworkDecision.Start,
      DownloadNetworkPolicy.decide(DownloadNetwork.ALWAYS, true, 900 * mb),
    )
  }

  @Test
  fun `wifi only asks on mobile data whatever the size and waits for wifi`() {
    assertEquals(
      NetworkDecision.Ask(waitsForWifi = true),
      DownloadNetworkPolicy.decide(DownloadNetwork.WIFI_ONLY, true, 1 * mb),
    )
  }

  @Test
  fun `ask mode asks only for a large or unknown size on mobile data`() {
    assertEquals(
      NetworkDecision.Start,
      DownloadNetworkPolicy.decide(DownloadNetwork.ASK, true, 5 * mb),
    )
    val ask = NetworkDecision.Ask(waitsForWifi = false)
    assertEquals(ask, DownloadNetworkPolicy.decide(DownloadNetwork.ASK, true, 20 * mb))
    assertEquals(ask, DownloadNetworkPolicy.decide(DownloadNetwork.ASK, true, 0))
  }
}
