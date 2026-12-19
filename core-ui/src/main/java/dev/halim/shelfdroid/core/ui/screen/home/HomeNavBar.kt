package dev.halim.shelfdroid.core.ui.screen.home

import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import dev.halim.shelfdroid.core.ui.R

data class BarLibrary(val name: String, val isBook: Boolean)

sealed interface HomeCommand {
  data class ShowLibrary(val index: Int) : HomeCommand

  data object ShowSettings : HomeCommand
}

/** Shared between HomeScreen (pager) and the app-wide bottom bar. */
@Stable
class HomeBarState {
  var libraries by mutableStateOf<List<BarLibrary>>(emptyList())
  var page by mutableIntStateOf(0)
  var command by mutableStateOf<HomeCommand?>(null)

  val onSettingsPage: Boolean
    get() = page >= libraries.size
}

enum class BarDestination {
  Home,
  Downloads,
  History,
  Other,
}

/**
 * Bottom bar shown on every screen after login: Library (re-tap on Home opens the library picker),
 * Current (opens the player; disabled while nothing is loaded), Downloads and Settings.
 */
@Composable
fun HomeNavBar(
  state: HomeBarState,
  destination: BarDestination,
  currentAvailable: Boolean,
  onShowHome: () -> Unit,
  onShowDownloads: () -> Unit,
  onShowHistory: () -> Unit,
  onCurrentClicked: () -> Unit,
  /** Called first on every tab except Current, so an expanded player never covers the new page. */
  onTabSelected: () -> Unit = {},
) {
  val libraries = state.libraries
  var lastLibraryPage by remember { mutableIntStateOf(0) }
  if (!state.onSettingsPage) lastLibraryPage = state.page
  var pickerOpen by remember { mutableStateOf(false) }
  val onHome = destination == BarDestination.Home
  val library = libraries.getOrNull(lastLibraryPage)

  NavigationBar {
    NavigationBarItem(
      selected = onHome && !state.onSettingsPage,
      onClick = {
        onTabSelected()
        if (!onHome) {
          onShowHome()
          state.command = HomeCommand.ShowLibrary(lastLibraryPage)
        } else if (state.onSettingsPage) {
          state.command = HomeCommand.ShowLibrary(lastLibraryPage)
        } else if (libraries.size > 1) {
          pickerOpen = true
        }
      },
      icon = { Icon(painterResource(libraryIcon(library)), contentDescription = null) },
      label = {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Text(
            library?.name ?: stringResource(R.string.nav_library),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false),
          )
          if (libraries.size > 1) {
            Icon(painterResource(R.drawable.arrow_drop_down), contentDescription = null)
          }
        }
      },
    )
    DropdownMenu(expanded = pickerOpen, onDismissRequest = { pickerOpen = false }) {
      libraries.forEachIndexed { index, item ->
        DropdownMenuItem(
          leadingIcon = { Icon(painterResource(libraryIcon(item)), contentDescription = null) },
          text = { Text(item.name) },
          onClick = {
            pickerOpen = false
            onTabSelected()
            state.command = HomeCommand.ShowLibrary(index)
          },
        )
      }
    }
    NavigationBarItem(
      selected = false,
      enabled = currentAvailable,
      onClick = onCurrentClicked,
      icon = {
        // A dot marks that something is loaded and ready to open.
        BadgedBox(badge = { if (currentAvailable) Badge() }) {
          Icon(painterResource(R.drawable.play_circle), contentDescription = null)
        }
      },
      label = { Text(stringResource(R.string.nav_current)) },
    )
    NavigationBarItem(
      selected = destination == BarDestination.History,
      onClick = {
        onTabSelected()
        onShowHistory()
      },
      icon = { Icon(painterResource(R.drawable.history), contentDescription = null) },
      label = { Text(stringResource(R.string.nav_history)) },
    )
    NavigationBarItem(
      selected = destination == BarDestination.Downloads,
      onClick = {
        onTabSelected()
        onShowDownloads()
      },
      icon = { Icon(painterResource(R.drawable.download), contentDescription = null) },
      label = { Text(stringResource(R.string.downloads)) },
    )
    NavigationBarItem(
      selected = onHome && state.onSettingsPage,
      onClick = {
        onTabSelected()
        if (!onHome) onShowHome()
        state.command = HomeCommand.ShowSettings
      },
      icon = { Icon(painterResource(R.drawable.settings), contentDescription = null) },
      label = { Text(stringResource(R.string.settings)) },
    )
  }
}

private fun libraryIcon(library: BarLibrary?): Int =
  if (library?.isBook == false) R.drawable.podcasts else R.drawable.menu_book
