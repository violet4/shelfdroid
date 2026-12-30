package dev.halim.shelfdroid.core.ui.screen.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import dev.halim.shelfdroid.core.ui.R
import dev.halim.shelfdroid.core.ui.components.MyTextButton
import dev.halim.shelfdroid.core.ui.components.TextHeadlineSmall
import dev.halim.shelfdroid.core.ui.preview.AnimatedPreviewWrapper
import dev.halim.shelfdroid.core.ui.preview.ShelfDroidPreview

@Composable
fun MiscScreen(
  modifier: Modifier = Modifier,
  isAdmin: Boolean = false,
  onSettingsClicked: () -> Unit = {},
  onListeningSessionClicked: () -> Unit = {},
  onOpenSessionClicked: () -> Unit = {},
  onUsersClicked: () -> Unit,
  onLibrariesClicked: () -> Unit,
  onApiKeysClicked: () -> Unit,
  onServerSettingsClicked: () -> Unit,
  onEmailManagementClicked: () -> Unit,
  onAppriseNotificationSettingsClicked: () -> Unit,
  onRssFeedsClicked: () -> Unit,
  onLogsClicked: () -> Unit,
  onBackupsClicked: () -> Unit,
  onMetadataUtilitiesClicked: () -> Unit = {},
  onAuthenticationSettingsClicked: () -> Unit = {},
) {
  MiscScreenContent(
    modifier = modifier,
    isAdmin = isAdmin,
    onSettingsClicked = onSettingsClicked,
    onListeningSessionClicked = onListeningSessionClicked,
    onOpenSessionClicked = onOpenSessionClicked,
    onUsersClicked = onUsersClicked,
    onLibrariesClicked = onLibrariesClicked,
    onApiKeysClicked = onApiKeysClicked,
    onServerSettingsClicked = onServerSettingsClicked,
    onAuthenticationSettingsClicked = onAuthenticationSettingsClicked,
    onEmailManagementClicked = onEmailManagementClicked,
    onAppriseNotificationSettingsClicked = onAppriseNotificationSettingsClicked,
    onRssFeedsClicked = onRssFeedsClicked,
    onLogsClicked = onLogsClicked,
    onBackupsClicked = onBackupsClicked,
    onMetadataUtilitiesClicked = onMetadataUtilitiesClicked,
  )
}

fun shouldShowServerSection(isAdmin: Boolean): Boolean = isAdmin

@Composable
private fun MiscScreenContent(
  modifier: Modifier = Modifier,
  isAdmin: Boolean = false,
  onOpenSessionClicked: () -> Unit = {},
  onListeningSessionClicked: () -> Unit = {},
  onSettingsClicked: () -> Unit = {},
  onUsersClicked: () -> Unit = {},
  onLibrariesClicked: () -> Unit = {},
  onApiKeysClicked: () -> Unit = {},
  onServerSettingsClicked: () -> Unit = {},
  onAuthenticationSettingsClicked: () -> Unit = {},
  onEmailManagementClicked: () -> Unit = {},
  onAppriseNotificationSettingsClicked: () -> Unit = {},
  onRssFeedsClicked: () -> Unit = {},
  onLogsClicked: () -> Unit = {},
  onBackupsClicked: () -> Unit = {},
  onMetadataUtilitiesClicked: () -> Unit = {},
) {
  val buttonModifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
  Column(
    modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()),
    verticalArrangement = Arrangement.Top,
  ) {
    TextHeadlineSmall(
      buttonModifier.padding(top = 16.dp),
      text = stringResource(R.string.client),
      textAlign = TextAlign.Center,
    )
    MyTextButton(
      onClick = onSettingsClicked,
      modifier = buttonModifier,
      text = stringResource(R.string.settings),
    )
    if (shouldShowServerSection(isAdmin)) {
      var serverOpen by rememberSaveable { mutableStateOf(false) }
      TextHeadlineSmall(
        buttonModifier.padding(top = 32.dp),
        text = stringResource(R.string.server_management),
        textAlign = TextAlign.Center,
      )
      Text(
        text = stringResource(R.string.server_management_description),
        style = MaterialTheme.typography.bodySmall,
        textAlign = TextAlign.Center,
        modifier = buttonModifier,
      )
      MyTextButton(
        onClick = { serverOpen = !serverOpen },
        modifier = buttonModifier,
        text =
          stringResource(
            if (serverOpen) R.string.hide_server_management else R.string.show_server_management
          ),
      )
      if (serverOpen) {

      MyTextButton(
        onClick = onRssFeedsClicked,
        modifier = buttonModifier,
        text = stringResource(R.string.rss_feeds),
      )

      MyTextButton(
        onClick = onBackupsClicked,
        modifier = buttonModifier,
        text = stringResource(R.string.backups),
      )

      MyTextButton(
        onClick = onLogsClicked,
        modifier = buttonModifier,
        text = stringResource(R.string.logs),
      )

      MyTextButton(
        onClick = onApiKeysClicked,
        modifier = buttonModifier,
        text = stringResource(R.string.api_keys),
      )

      MyTextButton(
        onClick = onUsersClicked,
        modifier = buttonModifier,
        text = stringResource(R.string.users),
      )

      MyTextButton(
        onClick = onServerSettingsClicked,
        modifier = buttonModifier,
        text = stringResource(R.string.server_settings),
      )

      MyTextButton(
        onClick = onAuthenticationSettingsClicked,
        modifier = buttonModifier,
        text = stringResource(R.string.authentication_settings),
      )

      MyTextButton(
        onClick = onEmailManagementClicked,
        modifier = buttonModifier,
        text = stringResource(R.string.email_management),
      )

      MyTextButton(
        onClick = onAppriseNotificationSettingsClicked,
        modifier = buttonModifier,
        text = stringResource(R.string.apprise_notification_settings),
      )

      MyTextButton(
        onClick = onMetadataUtilitiesClicked,
        modifier = buttonModifier,
        text = stringResource(R.string.library_item_metadata_utilities),
      )
      Text(
        text = stringResource(R.string.metadata_utilities_description),
        style = MaterialTheme.typography.bodySmall,
        textAlign = TextAlign.Center,
        modifier = buttonModifier,
      )

      MyTextButton(
        onClick = onLibrariesClicked,
        modifier = buttonModifier,
        text = stringResource(R.string.libraries),
      )

      MyTextButton(
        onClick = onOpenSessionClicked,
        modifier = buttonModifier,
        text = stringResource(R.string.open_sessions),
      )

      MyTextButton(
        onClick = onListeningSessionClicked,
        modifier = buttonModifier,
        text = stringResource(R.string.listening_sessions),
      )
      }
    }
    Spacer(Modifier.height(16.dp))
  }
}

@ShelfDroidPreview
@Composable
fun MiscScreenContentPreview() {
  AnimatedPreviewWrapper(dynamicColor = false) { MiscScreenContent() }
}

@ShelfDroidPreview
@Composable
fun MiscScreenContentAdminPreview() {
  AnimatedPreviewWrapper(dynamicColor = false) { MiscScreenContent(isAdmin = true) }
}
