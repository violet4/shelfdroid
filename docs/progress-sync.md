# Progress sync and launch transfer

Fork branches `feature/MeInsteadOfAuthorize`, `feature/KeepNewerLocalProgress`, `feature/RetryPendingProgressUpload` and `feature/RefreshOnlyChangedItems` (Todo:12077). Network tags are in [download-network](download-network.md).

## What a refresh requests

A user refresh from Podcasts, with the API response cache (`feature/ApiResponseCache`), makes seven requests that all return 304 with empty bodies: `/api/me`, `/api/libraries`, three `/items?minified=1`, two `listening-stats`. The PDA measured about 5 KB received and 3.3 KB sent per refresh (2026-12-30). Without the cache the same refresh receives 42 KB; without changed-items-only refresh it receives 749 KB. A cold launch onto the Current page sends no request.

- The user, progress and bookmarks come from `GET /api/me`. `POST /api/authorize` (42 KB, cannot be revalidated) is not called by a sync: its only used fields, `version` and `logLevel`, come from login and from the Logs screen, which reads them when it opens.
- An admin's `/api/users` and `/api/tags` refresh at most once per 24 h at launch (`admin_data_refreshed_at` in DataStore); the screens that show them refresh on open.

## Position upload and refresh

- Playback writes the position to the local progress row and to an unsynced `LocalSessionEntity`. `SessionManager` uploads unsynced sessions with `POST /api/session/local` when the network or the pending flag changes, and retries a failed upload after 30 s, doubling to a 15 minute cap. Losing the network cancels the retry and regaining it starts a new one.
- A refresh replaces local progress with the server's, except a device row whose `lastUpdate` is later (`keepNewerLocal`). Without that rule a refresh from an older server copy overwrote a position played offline: upstream `main` behaves that way. Rows the server lacks are still dropped, because a server-side delete looks the same as a row never uploaded.

## Save interval and force-stop

`SessionManager` saves the position on pause and every 60 s on a metered network or every 15 s on an unmetered one (`SYNC_LONG_INTERVAL`, `SYNC_SHORT_INTERVAL` in `core-data/.../screen/Constant.kt`). A force-stop between saves loses up to that interval: a streamed episode played 19 s and 64 s and then force-stopped came back at 0 s, with no `progress` traffic in the `pda netstats` window (2026-12-30, Todo:12107). A play past 60 s before a force-stop is untested.

## Gotcha

`cmd media_session volume --set` does nothing on the PDA. For a silent playback test, press `KEYCODE_VOLUME_DOWN` 26 times and confirm the speaker index is 0 with `dumpsys audio`; volume-up then stops at 21, the safe-volume cap, not at the earlier 23 (verified 2026-12-30).
