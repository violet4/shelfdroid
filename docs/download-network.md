# Download network rules and traffic tags

Fork feature `feature/DownloadOverWifi` (Todo:12032).

## Rules

Setting **Download over** (Settings, Downloads section; `DownloadPrefs.network`):

| Mode | Media3 requirement | On mobile data |
|---|---|---|
| Wi-Fi only (default) | unmetered network | every download asks: "Download over mobile data (N MB)" or "Wait for Wi-Fi" (queued, resumes on Wi-Fi by itself) |
| Ask | any network | asks when the size is 20 MB or more, or unknown |
| Always | any network | never asks |

The rules are in [DownloadNetworkPolicy](../download/src/main/java/dev/halim/shelfdroid/download/DownloadNetworkPolicy.kt) with unit tests. `DownloadRepo` gates `downloadBook` and `downloadPodcastEpisode` and exposes `cellularPrompt`; `MainActivity` shows the dialog. The initial requirement is set in `DownloadModule` so a service woken by the scheduler honors the setting without the UI.

Limit: Media3 has no per-download requirement. "Download over mobile data" lifts the Wi-Fi rule for the whole queue until the manager goes idle.

Limit: the podcast episode list (`feature/EpisodeListNavigation`) carries no file size, so a download from it shows "unknown" size. The episode and player paths carry `sizeBytes`.

## Traffic tags

`TaggedSocketFactory` tags sockets through `TrafficStats`: API `0x4150`, audio `0x4155` (`NetworkTag`). Audio, both downloads and streaming, uses its own OkHttp client and connection pool (`DownloadModule`). `pda netstats` still sums untagged buckets only; splitting by tag is a change in `~/mobile/src/mobile/netstats.py`.

## Integration

This branch conflicts with `EpisodeListNavigation` and `HomeInstant` in `PodcastMapper`, `DownloadRepo` and `Datastore.kt`; `rerere` holds the resolutions.
