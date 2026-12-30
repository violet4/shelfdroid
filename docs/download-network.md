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

## Verification on the PDA (2026-12-30)

- Settings shows "Download over" with Wi-Fi only selected by default (`docs/scratch/shots/download-net/3-client-settings.png`).
- `pda netstats --measure dev.halim.shelfdroid.dev` over a cold launch and opening the podcast list: wifi rx 5,633,404 B, tx 60,117 B.
- Mobile-data dialog seen on the PDA with Wi-Fi off (2026-12-30): "Not on Wi-Fi ... Download over mobile data (unknown) / Wait for Wi-Fi".

![mobile-data dialog](scratch/shots/download-net/4-mobile-data-dialog.png)
- Tag history before the connect fix (`TrafficStats.tagSocket` on a descriptor-less `Socket()` logs errno-9 and tags nothing): not confirmed. `dumpsys netstats --full --uid --tag` lists uid 10207 under tag `0x0` and `0xffffff82` only, never `0x4150` or `0x4155`, and `TaggedSocketFactory` logged no failure. The PDA has a VPN (`tun1`) active, which may take the accounting for app traffic; the check needs a run with the VPN off.
- After tagging inside `connect`: `dumpsys netstats --full --uid --tag` lists uid 10207 under tag `0x4150` (API). The audio tag `0x4155` is not yet seen: it needs an audio transfer (a download on Wi-Fi is silent but stores an episode). `pda netstats --start/--stop` for a cold launch plus the Security Now list: wifi rx 5,630,327 B, tx 56,022 B.
- Audio tag confirmed: a Wi-Fi download of an episode for 45 s moved rx 25,873,148 B; `dumpsys netstats` lists 25,864,250 B under tag `0x4155` (audio) for uid 10207. The API tag `0x4150` carried the rest.
