package dev.halim.shelfdroid.download

import androidx.media3.exoplayer.scheduler.Requirements
import dev.halim.shelfdroid.core.prefs.DownloadNetwork

/** What to do when a download is started on the current network. */
sealed interface NetworkDecision {
  /** Enqueue it now. */
  data object Start : NetworkDecision

  /**
   * Ask first. [waitsForWifi] is true when declining still enqueues it to run on Wi-Fi, false when
   * declining cancels it.
   */
  data class Ask(val waitsForWifi: Boolean) : NetworkDecision
}

/** The network rules for downloads, kept free of Android state so they can be tested. */
object DownloadNetworkPolicy {
  /** In [DownloadNetwork.ASK] mode, a download of this size or more asks on a metered network. */
  const val LARGE_BYTES: Long = 20L * 1024 * 1024

  /** The Media3 requirements that let a queued download progress. */
  fun requirements(network: DownloadNetwork, cellularOverride: Boolean): Requirements =
    Requirements(
      if (network == DownloadNetwork.WIFI_ONLY && !cellularOverride) Requirements.NETWORK_UNMETERED
      else Requirements.NETWORK,
    )

  /** An unknown size (0) counts as large, so it asks rather than guessing small. */
  fun decide(network: DownloadNetwork, isMetered: Boolean, totalBytes: Long): NetworkDecision =
    when {
      network == DownloadNetwork.ALWAYS || !isMetered -> NetworkDecision.Start
      network == DownloadNetwork.WIFI_ONLY -> NetworkDecision.Ask(waitsForWifi = true)
      totalBytes in 1 until LARGE_BYTES -> NetworkDecision.Start
      else -> NetworkDecision.Ask(waitsForWifi = false)
    }
}
