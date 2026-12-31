# Library refresh traffic

Fork feature `feature/RefreshOnlyChangedItems` (Todo:12032).

`LibraryItemRepository.refreshLibrary` reads the minified item list (`minified=1`: id and `updatedAt` per item), compares each `updatedAt` with the stored `LibraryItemEntity.updatedAt` (`changedItemIds`), and batch-fetches only the changed or new items. Book cleanup compares the stored books with the full remote id set; podcast episode cleanup looks only at the refetched podcasts.

Before this, every refresh downloaded the full non-minified list and then every item in full. Measured on the PDA with `pda netstats --start/--stop` (force-quit, launch, open the Security Now episode list, Wi-Fi):

| | rx | tx |
|---|---|---|
| before | 5,630,327 B | 56,022 B |
| after | 169,438 B and 169,403 B (two runs) | 21,348 B and 19,514 B |

## The remaining traffic, per request

A temporary network interceptor logged each request's `Content-Length` (not committed). Force-quit, then launch, on the PDA over Wi-Fi:

| Request | Bytes |
|---|---|
| `POST /api/authorize` | 42,414 |
| `GET /api/libraries/{id}/items?minified=1` (3 libraries) | 43,457 + 31,327 + 2,660 |
| `GET /api/users/{id}/listening-stats` (2 users) | 16,703 + 81 |
| `GET /api/libraries` | 2,371 |
| `GET /api/users` | 1,402 |
| `GET /api/tags` | 11 |
| Total | 140,441 |

No response carried a `Content-Encoding` header at the network interceptor, so the server sent them uncompressed. Compressing responses on the server or its reverse proxy would shrink these JSON bodies more than any app change; that is outside this repository and not measured.

The launch-time listening-stats fetch moved data only the user-info screen reads, and that screen fetches its own user's stats when opened. `feature/NoBackgroundListeningStats` removes it: launch requests 140,441 B to 123,642 B. Integrated build, force-quit, launch and the Security Now list: 147,939 B rx (was 169,438 B).

The authorize call and the minified item lists remain: the first carries the progress sync and the second is the change detection `changedItemIds` needs. Covers go through the API client, so a separate image tag would split them; the log above shows no cover request at launch.

## Response cache: unchanged lists as 304

`feature/ApiResponseCache` puts an OkHttp disk cache (10 MB, `cacheDir/http-api`) on the Retrofit client only, not on the image client (Coil keeps its own cache). Audiobookshelf answers JSON `GET`s with an ETag, so a repeat request for an unchanged list returns an empty 304.

Measured on the PDA (Wi-Fi, force-quit, launch, open the Security Now list), build with the cache, listening-stats removal and changed-items refresh:

| Cache state | rx | tx |
|---|---|---|
| emptied (`run-as ... rm -rf cache/http-api`) | 150,874 B | 19,287 B |
| warm, run 1 | 64,903 B | 17,524 B |
| warm, run 2 | 61,812 B | 14,207 B |

What remains with a warm cache is mostly `POST /api/authorize` (42,414 B), which a POST cannot revalidate. It replaces progress and bookmarks from the server at each launch; a cacheable `GET /api/me` could take its place only if `serverSettings` (carried by authorize alone) is fetched separately.

Compressing responses on the server would shrink the cold-cache and authorize numbers too: nginx on hecate has no `gzip` directive (`~/infra/hosts/hecate/containers/stacks/nginx/config/conf.d/audiobookshelf.conf`).

## User sync: `GET /api/me`, authorize once a day

`feature/MeInsteadOfAuthorize` replaces the launch-time `POST /api/authorize` (42,414 B, not revalidatable) with `GET /api/me`, which the response cache revalidates by ETag. `CurrentUserSynchronizer.synchronize` still replaces the local progress and bookmark rows from the server user at every sync, so cross-device progress sync is unchanged: when progress changes on the server the `/api/me` body, and so its ETag, changes, and the full body comes back.

Authorize still runs when `ServerPrefs.authorizedAt` is older than 24 hours or was never set, because only its response carries the server settings (version, log level), and as the fallback when `/api/me` fails. Login stamps `authorizedAt`; the settings PATCH keeps it.

Measured on the PDA (Wi-Fi, force-quit, launch, Security Now list), build with all four network changes:

| State | rx | tx |
|---|---|---|
| response cache emptied, authorize runs | 149,710 B | 19,189 B |
| warm cache, `/api/me` | 17,194 B | 13,481 B |

Cumulative: 5,633,404 B rx before the refresh-only change, 17,194 B after it and the three changes that followed.
