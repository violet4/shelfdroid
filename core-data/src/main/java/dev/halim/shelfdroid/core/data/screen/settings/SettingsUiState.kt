package dev.halim.shelfdroid.core.data.screen.settings

import dev.halim.shelfdroid.core.prefs.DownloadNetwork

data class SettingsUiState(
  val settingsState: SettingsState = SettingsState.NotLoggedOut,
  val isDarkMode: Boolean = true,
  val isDynamicTheme: Boolean = false,
  val downloadNetwork: DownloadNetwork = DownloadNetwork.WIFI_ONLY,
  val isAdmin: Boolean = false,
  val canDelete: Boolean = false,
  val username: String = "",
)

sealed interface SettingsState {
  data object NotLoggedOut : SettingsState

  data object Loading : SettingsState

  data object Success : SettingsState

  data class Failure(val errorMessage: String?) : SettingsState
}
