package dev.halim.shelfdroid.core.prefs

import kotlinx.serialization.Serializable

/** Which networks a download may use. */
@Serializable
enum class DownloadNetwork {
  /** Only unmetered networks; a download started on mobile data waits for Wi-Fi. */
  WIFI_ONLY,
  /** Any network, but a large download on a metered one asks first. */
  ASK,
  /** Any network, never asks. */
  ALWAYS,
}

@Serializable data class DownloadPrefs(val network: DownloadNetwork = DownloadNetwork.WIFI_ONLY)
